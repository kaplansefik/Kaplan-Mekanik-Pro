package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.domain.recognition.MechanicalPartTaxonomy
import com.example.domain.recognition.PartAnalysisUiState
import com.example.domain.recognition.PartDimensionsInput
import com.example.domain.recognition.PartImageProcessor
import com.example.domain.recognition.PhotoSourceType
import com.example.domain.recognition.SelectedPartPhoto
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanAnthracite
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartRecognitionSection(
    state: PartRecognitionScreenState,
    onAddPickerUris: (List<Uri>, PhotoSourceType, String?) -> Unit,
    onRemovePhoto: (String) -> Unit,
    onClearPhotos: () -> Unit,
    onUserNotesChanged: (String) -> Unit,
    onAnalyzeClick: () -> Unit,
    onDimensionsChanged: (PartDimensionsInput) -> Unit,
    onApplyDimensions: () -> Unit,
    onOpenTargetModule: (String) -> Unit,
    onExportPdf: () -> Unit,
    onAskInChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraPath by remember { mutableStateOf<String?>(null) }
    var permissionDeniedNote by remember { mutableStateOf<String?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedUri = pendingCameraUri
        val capturedPath = pendingCameraPath
        pendingCameraUri = null
        pendingCameraPath = null
        if (success && capturedUri != null) {
            onAddPickerUris(listOf(capturedUri), PhotoSourceType.CAMERA, capturedPath)
        } else if (capturedPath != null) {
            runCatching { File(capturedPath).delete() }
        }
    }

    val launchCameraCapture: () -> Unit = {
        runCatching {
            val (uri, path) = PartImageProcessor.createTempCameraUri(context)
            pendingCameraUri = uri
            pendingCameraPath = path
            takePictureLauncher.launch(uri)
        }.onFailure { err ->
            Toast.makeText(
                context,
                err.localizedMessage ?: "Kamera başlatılamadı.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = null
            launchCameraCapture()
        } else {
            permissionDeniedNote = "Kamera izni verilmedi. Fotoğraf çekmek için izin verebilir veya Galeriden Çoklu Seçim yapabilirsiniz."
        }
    }

    val galleryMultiPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(
            maxItems = PartRecognitionViewModel.MAX_PHOTOS.coerceAtLeast(2)
        )
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddPickerUris(uris, PhotoSourceType.GALLERY, null)
        }
    }

    val isAnalyzing = state.analysisState is PartAnalysisUiState.Analyzing ||
        state.analysisState is PartAnalysisUiState.PreparingImages ||
        state.isPreparingPhotos

    ResponsiveCalculatorLayout(
        modifier = modifier,
        leftWeight = 0.95f,
        rightWeight = 1.15f,
        leftContent = {
            item(key = "p4_step_upload") {
                KaplanMetallicCard(
                    accentColor = KaplanOrangePrimary,
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "P4 – FOTOĞRAFTAN MEKANİK PARÇA TANIMA",
                            color = KaplanOrangePrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "1. Parça Fotoğrafı Yükleyin (En fazla ${PartRecognitionViewModel.MAX_PHOTOS} açı)",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Net tanımlama için parçanın önden/yandan açısını ve varsa ürün kodu etiketini yakın plandan ekleyin.",
                            color = KaplanMetallicGray,
                            fontSize = 11.5.sp
                        )

                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                Button(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            permissionDeniedNote = null
                                            launchCameraCapture()
                                        } else {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    enabled = !isAnalyzing && state.photos.size < PartRecognitionViewModel.MAX_PHOTOS,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = KaplanOrangePrimary,
                                        contentColor = Color(0xFF060709)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = mod
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_p4_camera")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = "Kamera ile fotoğraf çek",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Kamera Çek", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                }
                            },
                            second = { mod ->
                                OutlinedButton(
                                    onClick = {
                                        galleryMultiPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !isAnalyzing && state.photos.size < PartRecognitionViewModel.MAX_PHOTOS,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFF525866)),
                                    modifier = mod
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_p4_gallery")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = "Galeriden fotoğraf seç",
                                        tint = Color(0xFFD4D8DF),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Galeriden Seç (Çoklu)",
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        )

                        permissionDeniedNote?.let { msg ->
                            Text(
                                text = msg,
                                color = KaplanWarningAmber,
                                fontSize = 11.5.sp
                            )
                        }

                        state.photoError?.let { msg ->
                            Text(
                                text = msg,
                                color = KaplanErrorRed,
                                fontSize = 11.5.sp
                            )
                        }

                        if (state.isPreparingPhotos) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = KaplanOrangePrimary
                                )
                                Text(
                                    text = "Fotoğraf analiz için optimize ediliyor...",
                                    color = Color(0xFFD4D8DF),
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        if (state.photos.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Seçilen Fotoğraflar (${state.photos.size}/${PartRecognitionViewModel.MAX_PHOTOS})",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                IconButton(
                                    onClick = onClearPhotos,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("btn_p4_clear_photos")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteSweep,
                                        contentDescription = "Tüm fotoğrafları temizle",
                                        tint = KaplanMetallicGray,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("p4_photo_preview_list")
                            ) {
                                itemsIndexed(state.photos, key = { _, p -> p.id }) { idx, photo ->
                                    PhotoPreviewItem(
                                        index = idx + 1,
                                        photo = photo,
                                        onRemove = { onRemovePhoto(photo.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "p4_step_analyze") {
                KaplanMetallicCard(
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "2. Teknik Not ve Analizi Başlat",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = state.userNotes,
                            onValueChange = onUserNotesChanged,
                            label = { Text("Ek Teknik Not / Bağlam (İsteğe Bağlı)", fontSize = 11.5.sp) },
                            placeholder = {
                                Text(
                                    "Örn: Konveyör tahrik milinden söküldü, üzerinde SKF yazıyor",
                                    fontSize = 11.sp,
                                    color = Color(0xFF9CA3AF)
                                )
                            },
                            singleLine = false,
                            maxLines = 2,
                            shape = RoundedCornerShape(10.dp),
                            colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("p4_input_user_notes")
                        )

                        KaplanOrangeActionButton(
                            text = if (state.analysisState is PartAnalysisUiState.Analyzing) "Yapay Zekâ İle Analiz Ediliyor..." else "Parçayı Analiz Et",
                            onClick = onAnalyzeClick,
                            enabled = state.photos.isNotEmpty() && !isAnalyzing,
                            icon = Icons.Default.AutoAwesome,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_p4_analyze")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(KaplanAnthracite)
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = KaplanOrangePrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Fotoğraflar yalnızca analiz oturumu boyunca geçici önbellekte işlenir; kalıcı olarak saklanmaz.",
                                color = KaplanMetallicGray,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                }
            }

            item(key = "p4_step_taxonomy") {
                SupportedTaxonomyCard()
            }
        },
        rightContent = {
            item {
                when (val s = state.analysisState) {
                    is PartAnalysisUiState.Idle -> {
                        KaplanMetallicCard(
                            cornerRadius = 16.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("p4_idle_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Analiz Hazır",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "1. Kamera veya galeriden bir ya da daha fazla fotoğraf seçin.\n" +
                                        "2. Yanlış seçilen fotoğrafı × simgesiyle kaldırabilirsiniz.\n" +
                                        "3. 'Parçayı Analiz Et' butonuna bastığınızda yapay zekâ parçayı tanır, okunabilen kodları ayıklar, gerekirse kumpas ölçüleri ister ve Rulman/Keçe kataloglarıyla doğrular.",
                                    color = KaplanMetallicGray,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    is PartAnalysisUiState.PreparingImages, is PartAnalysisUiState.Analyzing -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = KaplanDarkSurface),
                            border = BorderStroke(1.dp, KaplanOrangePrimary.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("p4_loading_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = KaplanOrangePrimary)
                                Text(
                                    text = "Multimodal Görsel Analiz Sürüyor...",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Parça tipi, fiziksel özellikler ve okunabilir kodlar değerlendiriliyor.",
                                    color = KaplanMetallicGray,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    is PartAnalysisUiState.Error -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = KaplanDarkSurface),
                            border = BorderStroke(1.2.dp, KaplanErrorRed.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("p4_error_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = "Analiz hatası",
                                        tint = KaplanErrorRed,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (s.isNetworkError) "Bağlantı Hatası" else "Analiz Hatası",
                                        color = KaplanErrorRed,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = s.message,
                                    color = Color(0xFFFECACA),
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                                if (s.canRetry) {
                                    Button(
                                        onClick = onAnalyzeClick,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = KaplanOrangePrimary,
                                            contentColor = Color(0xFF060709)
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("btn_p4_retry")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Tekrar Dene", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    is PartAnalysisUiState.Success -> {
                        PartRecognitionResultView(
                            photos = state.photos,
                            analysis = s.analysis,
                            catalogIntegration = s.catalogIntegration,
                            dimensionsInput = state.dimensionsInput,
                            onDimensionsChanged = onDimensionsChanged,
                            onApplyDimensions = onApplyDimensions,
                            onOpenTargetModule = onOpenTargetModule,
                            onExportPdf = onExportPdf,
                            onAskInChat = onAskInChat
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun PhotoPreviewItem(
    index: Int,
    photo: SelectedPartPhoto,
    onRemove: () -> Unit
) {
    val sizeKb = (photo.compressedBytesCount / 1024).coerceAtLeast(1)
    Box(
        modifier = Modifier
            .width(104.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(KaplanAnthracite)
    ) {
        Column(modifier = Modifier.padding(6.dp)) {
            Image(
                bitmap = photo.bitmap.asImageBitmap(),
                contentDescription = "Seçilen fotoğraf $index",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${photo.sourceType.label} • ${sizeKb} KB",
                color = KaplanMetallicGray,
                fontSize = 10.sp,
                maxLines = 2
            )
        }
        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
                .testTag("btn_remove_photo_${photo.id}")
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(KaplanErrorRed),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Fotoğrafı kaldır",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SupportedTaxonomyCard() {
    KaplanMetallicCard(
        cornerRadius = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "DESTEKLENEN ENDÜSTRİYEL PARÇA KATEGORİLERİ (${MechanicalPartTaxonomy.allSupportedParts.size} Parça)",
                color = KaplanOrangePrimary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
            TaxonomyGroup("Makine Elemanları", MechanicalPartTaxonomy.machineElements)
            TaxonomyGroup("Hidrolik ve Pnömatik", MechanicalPartTaxonomy.hydraulicAndPneumatic)
            TaxonomyGroup("Diğer Endüstriyel Ekipmanlar", MechanicalPartTaxonomy.otherIndustrialParts)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaxonomyGroup(title: String, items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = title, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            items.forEach { name ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(KaplanAnthracite)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(text = name, color = Color(0xFFD4D8DF), fontSize = 10.sp)
                }
            }
        }
    }
}
