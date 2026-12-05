package com.example.domain.docanalysis

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

interface DocumentOcrService {
    suspend fun extractText(bitmap: Bitmap): Pair<String, String>
}

class MlKitDocumentOcrService : DocumentOcrService {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    override suspend fun extractText(bitmap: Bitmap): Pair<String, String> {
        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            suspendCancellableCoroutine { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        val text = visionText.text.trim()
                        val note = if (text.isBlank()) {
                            "ML Kit OCR çalıştırıldı (metin tespit edilmedi)"
                        } else {
                            "ML Kit OCR (${visionText.textBlocks.size} blok okundu)"
                        }
                        if (cont.isActive) cont.resume(text to note)
                    }
                    .addOnFailureListener { err ->
                        val note = "ML Kit OCR hatası: ${err.localizedMessage ?: "Bilinmeyen hata"}"
                        if (cont.isActive) cont.resume("" to note)
                    }
            }
        } catch (t: Throwable) {
            "" to "ML Kit OCR kullanılamadı (${t.javaClass.simpleName})"
        }
    }
}

sealed interface DocumentLoadOutcome {
    data class Success(val document: LoadedTechDocument) : DocumentLoadOutcome
    data class Rejected(
        val message: String,
        val isUnsupportedFormat: Boolean
    ) : DocumentLoadOutcome
}

object TechDocumentProcessor {
    private const val TEMP_DIR_NAME = "tech_docs"
    private const val MAX_RENDER_SIDE_PX = 1400

    @Volatile
    private var pdfBoxInitialized = false

    private fun ensurePdfBoxInitialized(context: Context) {
        if (!pdfBoxInitialized) {
            runCatching {
                PDFBoxResourceLoader.init(context.applicationContext)
                pdfBoxInitialized = true
            }
        }
    }

    suspend fun loadDocumentFromUri(
        context: Context,
        uri: Uri,
        startPage: Int = 1,
        ocrService: DocumentOcrService = MlKitDocumentOcrService()
    ): DocumentLoadOutcome = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            var displayName = uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "belge"
            var reportedSize = -1L

            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0) {
                            displayName = cursor.getString(nameIdx)?.trim().orEmpty().ifBlank { displayName }
                        }
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            reportedSize = cursor.getLong(sizeIdx)
                        }
                    }
                }

            val mimeType = resolver.getType(uri)

            // Pre-check format before streaming large CAD/unsupported files
            val preCheck = TechDocumentLimits.validateFileMeta(
                fileName = displayName,
                mimeType = mimeType,
                sizeBytes = if (reportedSize > 0) reportedSize else 1L
            )
            when (preCheck) {
                is TechDocumentLimits.ValidationOutcome.UnsupportedCad ->
                    return@withContext DocumentLoadOutcome.Rejected(preCheck.message, isUnsupportedFormat = true)
                is TechDocumentLimits.ValidationOutcome.InvalidFile ->
                    return@withContext DocumentLoadOutcome.Rejected(preCheck.message, isUnsupportedFormat = false)
                is TechDocumentLimits.ValidationOutcome.Supported -> Unit
            }

            // Copy safely into private cache with strict byte limit enforcement
            val cacheDir = File(context.cacheDir, TEMP_DIR_NAME).apply { mkdirs() }
            val ext = displayName.substringAfterLast('.', "tmp").lowercase()
            val cacheFile = File(cacheDir, "doc_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$ext")

            var actualBytes = 0L
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(cacheFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        actualBytes += read
                        if (actualBytes > TechDocumentLimits.MAX_FILE_SIZE_BYTES) {
                            output.flush()
                            runCatching { cacheFile.delete() }
                            return@withContext DocumentLoadOutcome.Rejected(
                                message = "Dosya boyutu 20 MB güvenlik sınırını aşıyor. Lütfen daha küçük boyutlu bir PDF veya görsel yükleyin.",
                                isUnsupportedFormat = false
                            )
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return@withContext DocumentLoadOutcome.Rejected(
                message = "Seçilen dosya okunamadı. Lütfen geçerli bir PDF veya PNG/JPG dosyası seçin.",
                isUnsupportedFormat = false
            )

            val postValidation = TechDocumentLimits.validateFileMeta(displayName, mimeType, actualBytes)
            if (postValidation !is TechDocumentLimits.ValidationOutcome.Supported) {
                runCatching { cacheFile.delete() }
                return@withContext when (postValidation) {
                    is TechDocumentLimits.ValidationOutcome.UnsupportedCad ->
                        DocumentLoadOutcome.Rejected(postValidation.message, isUnsupportedFormat = true)
                    is TechDocumentLimits.ValidationOutcome.InvalidFile ->
                        DocumentLoadOutcome.Rejected(postValidation.message, isUnsupportedFormat = false)
                    else -> DocumentLoadOutcome.Rejected("Geçersiz dosya", isUnsupportedFormat = false)
                }
            }

            when (postValidation.format) {
                DocFileFormat.PDF -> loadPdfFile(
                    context = context,
                    pdfFile = cacheFile,
                    fileName = displayName,
                    mimeType = mimeType ?: "application/pdf",
                    fileSizeBytes = actualBytes,
                    startPage = startPage,
                    ocrService = ocrService
                )
                DocFileFormat.PNG, DocFileFormat.JPG -> loadImageFile(
                    imageFile = cacheFile,
                    fileName = displayName,
                    format = postValidation.format,
                    mimeType = mimeType ?: "image/jpeg",
                    fileSizeBytes = actualBytes,
                    ocrService = ocrService
                )
            }
        } catch (t: Throwable) {
            DocumentLoadOutcome.Rejected(
                message = "Belge işlenirken hata oluştu: ${t.localizedMessage ?: "Dosya bozuk veya şifreli olabilir."}",
                isUnsupportedFormat = false
            )
        }
    }

    suspend fun loadPdfFile(
        context: Context,
        pdfFile: File,
        fileName: String = pdfFile.name,
        mimeType: String = "application/pdf",
        fileSizeBytes: Long = pdfFile.length(),
        startPage: Int = 1,
        ocrService: DocumentOcrService = MlKitDocumentOcrService()
    ): DocumentLoadOutcome = withContext(Dispatchers.IO) {
        if (fileSizeBytes > TechDocumentLimits.MAX_FILE_SIZE_BYTES) {
            return@withContext DocumentLoadOutcome.Rejected(
                message = "PDF dosya boyutu 20 MB sınırını aşıyor.",
                isUnsupportedFormat = false
            )
        }

        ensurePdfBoxInitialized(context)

        var pdDoc: PDDocument? = null
        var pfd: ParcelFileDescriptor? = null
        var pdfRenderer: PdfRenderer? = null

        try {
            pdDoc = PDDocument.load(pdfFile)
            val totalPages = pdDoc.numberOfPages
            if (totalPages <= 0) {
                return@withContext DocumentLoadOutcome.Rejected(
                    message = "PDF belgesinde okunabilir sayfa bulunamadı.",
                    isUnsupportedFormat = false
                )
            }

            val safeStart = startPage.coerceIn(1, totalPages)
            val safeEnd = minOf(totalPages, safeStart + TechDocumentLimits.MAX_ANALYZED_PDF_PAGES - 1)
            val isTruncated = totalPages > TechDocumentLimits.MAX_ANALYZED_PDF_PAGES

            // Native PdfRenderer for visual bitmaps (optional if host JVM lacks libpdfium)
            runCatching {
                pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
                pdfRenderer = PdfRenderer(pfd!!)
            }

            val pageArtifacts = mutableListOf<TechDocPageArtifact>()
            for (pageNum in safeStart..safeEnd) {
                val embeddedText = runCatching {
                    val stripper = PDFTextStripper().apply {
                        this.startPage = pageNum
                        this.endPage = pageNum
                    }
                    stripper.getText(pdDoc).trim()
                }.getOrDefault("")

                var pageBitmap: Bitmap? = null
                var imgW = 0
                var imgH = 0
                runCatching {
                    val renderer = pdfRenderer
                    if (renderer != null && (pageNum - 1) < renderer.pageCount) {
                        renderer.openPage(pageNum - 1).use { page ->
                            val maxSide = max(page.width, page.height).coerceAtLeast(1)
                            val scale = (MAX_RENDER_SIDE_PX.toFloat() / maxSide.toFloat()).coerceIn(1.0f, 2.5f)
                            val targetW = (page.width * scale).roundToInt().coerceIn(300, MAX_RENDER_SIDE_PX)
                            val targetH = (page.height * scale).roundToInt().coerceIn(300, MAX_RENDER_SIDE_PX)
                            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            pageBitmap = bmp
                            imgW = bmp.width
                            imgH = bmp.height
                        }
                    }
                }

                val (ocrText, ocrNote) = if (pageBitmap != null) {
                    ocrService.extractText(pageBitmap!!)
                } else {
                    "" to if (embeddedText.isNotBlank()) {
                        "PDF vektörel metin katmanı doğrudan okundu"
                    } else {
                        "Sayfa görseli oluşturulamadı"
                    }
                }

                val lowRes = pageBitmap != null &&
                    min(imgW, imgH) < TechDocumentLimits.MIN_CLEAR_IMAGE_SIDE_PX

                pageArtifacts.add(
                    TechDocPageArtifact(
                        pageNumber = pageNum,
                        embeddedPdfText = embeddedText,
                        ocrRawText = ocrText,
                        ocrEngineNote = ocrNote,
                        bitmap = pageBitmap,
                        imageWidthPx = imgW,
                        imageHeightPx = imgH,
                        isLowResolution = lowRes,
                        lowResolutionWarning = if (lowRes) {
                            "Sayfa $pageNum düşük çözünürlüklü (${imgW}×${imgH} px); küçük ölçüler veya GD&T sembolleri belirsiz olabilir."
                        } else null
                    )
                )
            }

            DocumentLoadOutcome.Success(
                LoadedTechDocument(
                    fileName = fileName,
                    mimeType = mimeType,
                    format = DocFileFormat.PDF,
                    fileSizeBytes = fileSizeBytes,
                    totalPageCount = totalPages,
                    analyzedStartPage = safeStart,
                    analyzedEndPage = safeEnd,
                    isPageTruncated = isTruncated,
                    pages = pageArtifacts,
                    cacheFilePath = pdfFile.absolutePath
                )
            )
        } catch (t: Throwable) {
            DocumentLoadOutcome.Rejected(
                message = "PDF belgesi açılamadı veya şifre korumalı (${t.localizedMessage ?: "Bilinmeyen hata"}).",
                isUnsupportedFormat = false
            )
        } finally {
            runCatching { pdfRenderer?.close() }
            runCatching { pfd?.close() }
            runCatching { pdDoc?.close() }
        }
    }

    suspend fun loadImageFile(
        imageFile: File,
        fileName: String = imageFile.name,
        format: DocFileFormat = DocFileFormat.PNG,
        mimeType: String = "image/png",
        fileSizeBytes: Long = imageFile.length(),
        ocrService: DocumentOcrService = MlKitDocumentOcrService()
    ): DocumentLoadOutcome = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(imageFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext DocumentLoadOutcome.Rejected(
                    message = "Seçilen görsel dosya çözümlenemedi.",
                    isUnsupportedFormat = false
                )
            }

            val sample = calculateSampleSize(bounds.outWidth, bounds.outHeight, MAX_RENDER_SIDE_PX)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBmp = BitmapFactory.decodeFile(imageFile.absolutePath, decodeOpts)
                ?: return@withContext DocumentLoadOutcome.Rejected(
                    message = "Görsel bellek çözümlenmesi başarısız oldu.",
                    isUnsupportedFormat = false
                )

            val rotated = rotateByExif(imageFile, rawBmp)
            val lowRes = min(rotated.width, rotated.height) < TechDocumentLimits.MIN_CLEAR_IMAGE_SIDE_PX
            val (ocrText, ocrNote) = ocrService.extractText(rotated)

            val page = TechDocPageArtifact(
                pageNumber = 1,
                embeddedPdfText = "",
                ocrRawText = ocrText,
                ocrEngineNote = ocrNote,
                bitmap = rotated,
                imageWidthPx = rotated.width,
                imageHeightPx = rotated.height,
                isLowResolution = lowRes,
                lowResolutionWarning = if (lowRes) {
                    "Sayfa 1 (Görsel) düşük çözünürlüklü (${rotated.width}×${rotated.height} px); küçük ölçü ve toleranslar net okunamayabilir."
                } else null
            )

            DocumentLoadOutcome.Success(
                LoadedTechDocument(
                    fileName = fileName,
                    mimeType = mimeType,
                    format = format,
                    fileSizeBytes = fileSizeBytes,
                    totalPageCount = 1,
                    analyzedStartPage = 1,
                    analyzedEndPage = 1,
                    isPageTruncated = false,
                    pages = listOf(page),
                    cacheFilePath = imageFile.absolutePath
                )
            )
        } catch (t: Throwable) {
            DocumentLoadOutcome.Rejected(
                message = "Teknik resim görseli yüklenemedi: ${t.localizedMessage ?: "Hata"}",
                isUnsupportedFormat = false
            )
        }
    }

    fun deleteDocumentCache(doc: LoadedTechDocument?) {
        val path = doc?.cacheFilePath ?: return
        runCatching { File(path).delete() }
    }

    fun clearAllTempDocFiles(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, TEMP_DIR_NAME)
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    private fun calculateSampleSize(width: Int, height: Int, maxSide: Int): Int {
        var inSample = 1
        val largest = max(width, height)
        while (largest / inSample > maxSide * 2) {
            inSample *= 2
        }
        return inSample
    }

    private fun rotateByExif(file: File, bmp: Bitmap): Bitmap {
        return try {
            val orientation = ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees == 0f) {
                bmp
            } else {
                val matrix = Matrix().apply { postRotate(degrees) }
                val out = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
                if (out !== bmp) bmp.recycle()
                out
            }
        } catch (_: Throwable) {
            bmp
        }
    }
}
