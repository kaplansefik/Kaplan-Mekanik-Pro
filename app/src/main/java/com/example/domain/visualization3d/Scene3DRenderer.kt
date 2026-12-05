package com.example.domain.visualization3d

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Software 3D Triangle-Mesh Renderer for Android Canvas + PNG/PDF/STL Exporter.
 */
object Scene3DRenderer {

    private data class ProjectedTriangle(
        val x1: Float, val y1: Float,
        val x2: Float, val y2: Float,
        val x3: Float, val y3: Float,
        val avgZ: Float,
        val fillColor: Int,
        val edgeColor: Int
    )

    fun renderScene(
        canvas: Canvas,
        width: Float,
        height: Float,
        parts: List<MeshPart>,
        cameraYawDeg: Float,
        cameraPitchDeg: Float,
        zoomFactor: Float = 1.0f,
        isPerspective: Boolean = true,
        explodeFactor: Float = 0f,
        highlightedPartId: String? = null,
        drawAssemblyLines: Boolean = false
    ) {
        if (width <= 10f || height <= 10f) return

        val yawRad = Math.toRadians(cameraYawDeg.toDouble()).toFloat()
        val pitchRad = Math.toRadians(cameraPitchDeg.toDouble()).toFloat()

        fun transformPoint(p: Vec3): Vec3 {
            // Yaw around Y, then Pitch around X
            return p.rotateY(yawRad).rotateX(pitchRad)
        }

        // Compute bounding radius in un-exploded state for consistent camera framing
        var maxExtent = 30f
        for (part in parts) {
            for (tri in part.triangles) {
                for (v in listOf(tri.v1, tri.v2, tri.v3)) {
                    maxExtent = max(maxExtent, abs(v.x))
                    maxExtent = max(maxExtent, abs(v.y))
                    maxExtent = max(maxExtent, abs(v.z))
                }
            }
        }

        val cx = width / 2f
        val cy = height / 2f
        val baseScale = (min(width, height) * 0.36f / maxExtent) * zoomFactor.coerceIn(0.35f, 4.5f)
        val cameraDist = maxExtent * 4.2f

        fun projectPoint(camP: Vec3): Pair<Float, Float> {
            return if (isPerspective) {
                val denom = (cameraDist - camP.z).coerceAtLeast(maxExtent * 0.6f)
                val pScale = cameraDist / denom
                Pair(cx + camP.x * baseScale * pScale, cy - camP.y * baseScale * pScale)
            } else {
                Pair(cx + camP.x * baseScale, cy - camP.y * baseScale)
            }
        }

        // Light vector (key light top-front-right)
        val lightDir = Vec3(0.45f, 0.72f, 0.55f).normalized()
        val projectedList = ArrayList<ProjectedTriangle>(parts.sumOf { it.triangles.size })

        for (part in parts) {
            val offset = part.explodeOffset * explodeFactor
            val isHighlighted = highlightedPartId != null && part.id == highlightedPartId
            val isDimmed = highlightedPartId != null && part.id != highlightedPartId
            val alphaMul = when {
                isDimmed -> (part.opacity * 0.25f)
                else -> part.opacity
            }.coerceIn(0.12f, 1.0f)

            for (tri in part.triangles) {
                val p1 = transformPoint(tri.v1 + offset)
                val p2 = transformPoint(tri.v2 + offset)
                val p3 = transformPoint(tri.v3 + offset)
                val n = Triangle3D.computeNormal(p1, p2, p3)

                // Back-face culling for solid opaque parts (skip if semi-transparent cutaway)
                if (alphaMul >= 0.99f && n.z < -0.15f) continue

                val (sx1, sy1) = projectPoint(p1)
                val (sx2, sy2) = projectPoint(p2)
                val (sx3, sy3) = projectPoint(p3)

                // Lambertian + ambient shading
                val diff = abs(n.dot(lightDir))
                val intensity = (0.34f + 0.66f * diff).coerceIn(0.22f, 1.0f)

                val baseColor = if (isHighlighted) Color.rgb(255, 138, 0) else tri.colorArgb
                val r = ((Color.red(baseColor) * intensity)).toInt().coerceIn(0, 255)
                val g = ((Color.green(baseColor) * intensity)).toInt().coerceIn(0, 255)
                val b = ((Color.blue(baseColor) * intensity)).toInt().coerceIn(0, 255)
                val a = (255 * alphaMul).toInt().coerceIn(25, 255)

                val shadedFill = Color.argb(a, r, g, b)
                val shadedEdge = Color.argb((a * 0.45f).toInt().coerceIn(15, 200), (r * 0.6f).toInt(), (g * 0.6f).toInt(), (b * 0.6f).toInt())

                projectedList.add(
                    ProjectedTriangle(
                        sx1, sy1, sx2, sy2, sx3, sy3,
                        (p1.z + p2.z + p3.z) / 3f,
                        shadedFill,
                        shadedEdge
                    )
                )
            }
        }

        // Painter's algorithm sort (far to near)
        projectedList.sortBy { it.avgZ }

        val fillPaint = Paint().apply {
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val edgePaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.75f
            isAntiAlias = true
        }

        val path = Path()
        for (pt in projectedList) {
            path.reset()
            path.moveTo(pt.x1, pt.y1)
            path.lineTo(pt.x2, pt.y2)
            path.lineTo(pt.x3, pt.y3)
            path.close()
            fillPaint.color = pt.fillColor
            canvas.drawPath(path, fillPaint)
            edgePaint.color = pt.edgeColor
            canvas.drawPath(path, edgePaint)
        }

        // Dashed assembly guide lines when Exploded View is active
        if (drawAssemblyLines && explodeFactor > 0.05f) {
            val guidePaint = Paint().apply {
                color = Color.argb(180, 255, 138, 0)
                style = Paint.Style.STROKE
                strokeWidth = 2f
                pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
                isAntiAlias = true
            }
            for (part in parts) {
                val off = part.explodeOffset * explodeFactor
                if (off.x != 0f || off.y != 0f || off.z != 0f) {
                    val startP = projectPoint(transformPoint(part.assemblyOrigin))
                    val endP = projectPoint(transformPoint(part.assemblyOrigin + off))
                    canvas.drawLine(startP.first, startP.second, endP.first, endP.second, guidePaint)
                }
            }
        }
    }

    fun captureSnapshotBitmap(
        parts: List<MeshPart>,
        title: String,
        subtitle: String,
        cameraYawDeg: Float,
        cameraPitchDeg: Float,
        zoomFactor: Float,
        isPerspective: Boolean,
        explodeFactor: Float
    ): Bitmap {
        val w = 1280
        val h = 840
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(8, 10, 14))

        // Subtle grid
        val gridPaint = Paint().apply { color = Color.argb(24, 156, 163, 175); strokeWidth = 1f }
        for (gx in 40 until w step 40) canvas.drawLine(gx.toFloat(), 0f, gx.toFloat(), h.toFloat(), gridPaint)
        for (gy in 40 until h step 40) canvas.drawLine(0f, gy.toFloat(), w.toFloat(), gy.toFloat(), gridPaint)

        renderScene(
            canvas = canvas,
            width = w.toFloat(),
            height = h.toFloat() - 70f,
            parts = parts,
            cameraYawDeg = cameraYawDeg,
            cameraPitchDeg = cameraPitchDeg,
            zoomFactor = zoomFactor,
            isPerspective = isPerspective,
            explodeFactor = explodeFactor,
            drawAssemblyLines = explodeFactor > 0.05f
        )

        val titlePaint = Paint().apply { color = Color.WHITE; textSize = 24f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val subPaint = Paint().apply { color = Color.rgb(255, 138, 0); textSize = 17f; isAntiAlias = true }
        val warnPaint = Paint().apply { color = Color.rgb(156, 163, 175); textSize = 14f; isAntiAlias = true }

        canvas.drawText(title, 30f, 40f, titlePaint)
        canvas.drawText(subtitle, 30f, 66f, subPaint)
        canvas.drawText(
            "3D Mühendislik Görselleştirme Modelidir (İmalat CAD/CAM yerine geçmez) | KAPLAN MEKANİK PRO | Developer: Sefikking",
            30f,
            h - 22f,
            warnPaint
        )
        return bmp
    }

    fun exportSnapshotPng(
        context: Context,
        parts: List<MeshPart>,
        fileNamePrefix: String,
        title: String,
        subtitle: String,
        cameraYawDeg: Float,
        cameraPitchDeg: Float,
        zoomFactor: Float,
        isPerspective: Boolean,
        explodeFactor: Float
    ): File? {
        val bmp = captureSnapshotBitmap(parts, title, subtitle, cameraYawDeg, cameraPitchDeg, zoomFactor, isPerspective, explodeFactor)
        val dir = File(context.cacheDir, "models3d")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "${fileNamePrefix}_${System.currentTimeMillis()}.png")
        return try {
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "3D Görseli Paylaş (PNG)")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun exportStlFile(
        context: Context,
        parts: List<MeshPart>,
        solidName: String,
        explodeFactor: Float = 0f
    ): File? {
        val stlText = Mesh3DEngine.generateAsciiStl(solidName, parts, explodeFactor)
        val dir = File(context.cacheDir, "models3d")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "${solidName}_${System.currentTimeMillis()}.stl")
        return try {
            file.writeText(stlText)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "KAPLAN MEKANİK PRO - 3D STL Mesh Modeli ($solidName)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "3D STL Modelini Paylaş")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun generate3DPdfReport(
        context: Context,
        parts: List<MeshPart>,
        reportTitle: String,
        subtitle: String,
        specs: List<Pair<String, String>>,
        cameraYawDeg: Float,
        cameraPitchDeg: Float,
        zoomFactor: Float,
        isPerspective: Boolean,
        explodeFactor: Float
    ): File? {
        val snapshot = captureSnapshotBitmap(parts, reportTitle, subtitle, cameraYawDeg, cameraPitchDeg, zoomFactor, isPerspective, explodeFactor)
        val pdfDoc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(842, 595, 1).create()
        val page = pdfDoc.startPage(pageInfo)
        val canvas = page.canvas

        val headerPaint = Paint().apply { color = Color.rgb(11, 13, 17) }
        canvas.drawRect(0f, 0f, 842f, 56f, headerPaint)

        val titlePaint = Paint().apply { color = Color.WHITE; textSize = 15f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val subPaint = Paint().apply { color = Color.rgb(255, 138, 0); textSize = 9.5f; isAntiAlias = true }
        canvas.drawText("KAPLAN MEKANİK PRO – $reportTitle", 28f, 26f, titlePaint)
        canvas.drawText("$subtitle | DEVELOPER: SEFIKKING", 28f, 44f, subPaint)

        val dateStr = SimpleDateFormat("dd.MM.yyyy - HH:mm", Locale.getDefault()).format(Date())
        canvas.drawText("Tarih: $dateStr", 695f, 26f, subPaint)

        // Left: 3D Snapshot
        val destRect = RectF(28f, 70f, 540f, 430f)
        canvas.drawBitmap(snapshot, null, destRect, null)

        // Right: Technical Specs Table
        val specHeaderPaint = Paint().apply { color = Color.rgb(17, 19, 23); textSize = 12f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val specLabelPaint = Paint().apply { color = Color.rgb(82, 88, 102); textSize = 10f; isAntiAlias = true }
        val specValPaint = Paint().apply { color = Color.rgb(17, 19, 23); textSize = 10f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }

        canvas.drawText("3D MODEL TEKNİK PARAMETRELERİ", 558f, 88f, specHeaderPaint)
        var y = 112f
        for ((k, v) in specs.take(14)) {
            canvas.drawText(k, 558f, y, specLabelPaint)
            canvas.drawText(v, 700f, y, specValPaint)
            y += 22f
        }

        // Bottom Disclaimer
        val footerPaint = Paint().apply { color = Color.rgb(107, 114, 128); textSize = 8.5f; isAntiAlias = true }
        canvas.drawText(
            "BİLGİ NOTU: Bu 3D model yalnızca mühendislik görselleştirme ve montaj kontrolü amaçlıdır; üretim CNC/CAM tolerans çizimi yerine geçmez.",
            28f,
            565f,
            footerPaint
        )

        pdfDoc.finishPage(page)

        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "3D_Model_Rapor_${System.currentTimeMillis()}.pdf")

        return try {
            FileOutputStream(file).use { pdfDoc.writeTo(it) }
            pdfDoc.close()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "KAPLAN MEKANİK PRO - 3D Model PDF Raporu")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "3D Model PDF Raporunu Paylaş")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDoc.close()
            null
        }
    }
}
