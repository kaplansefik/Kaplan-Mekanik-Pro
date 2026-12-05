package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.drawing.GearDrawingParams
import com.example.domain.drawing.GearTechnicalDrawingGenerator
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary

@Composable
fun GearDrawingScreen(
    params: GearDrawingParams,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val layoutInfo = LocalKaplanLayoutInfo.current

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    val state = rememberTransformableState { zoomChange, offsetChange, _ ->
        scale = (scale * zoomChange).coerceIn(0.6f, 5.0f)
        offset += offsetChange
    }

    val drawingBitmap = remember(params) {
        GearTechnicalDrawingGenerator.createTechnicalDrawingBitmap(params)
    }

    val zoomControlsStrip: @Composable () -> Unit = {
        KaplanMetallicCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ölçek: %${(scale * 100).toInt()}",
                    color = KaplanOrangePrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = { scale = (scale + 0.25f).coerceAtMost(5.0f) },
                        modifier = Modifier.size(48.dp).testTag("btn_zoom_in")
                    ) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Yakınlaştır", tint = Color.White)
                    }
                    IconButton(
                        onClick = { scale = (scale - 0.25f).coerceAtLeast(0.6f) },
                        modifier = Modifier.size(48.dp).testTag("btn_zoom_out")
                    ) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Uzaklaştır", tint = Color.White)
                    }
                    IconButton(
                        onClick = { scale = 1f; offset = Offset.Zero },
                        modifier = Modifier.size(48.dp).testTag("btn_zoom_reset")
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = "Sıfırla", tint = KaplanOrangePrimary)
                    }
                }
            }
        }
    }

    val drawingViewportCard: @Composable (Modifier) -> Unit = { boxMod ->
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF08090C)),
            border = BorderStroke(1.2.dp, KaplanBorderGray),
            modifier = boxMod
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .testTag("gear_drawing_viewport")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .transformable(state = state),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = drawingBitmap.asImageBitmap(),
                    contentDescription = "2D Dişli Teknik Çizimi",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                )
            }
        }
    }

    val exportActions: @Composable () -> Unit = {
        ResponsiveTwoColumnPair(
            first = { m ->
                Button(
                    onClick = {
                        val file = GearTechnicalDrawingGenerator.saveAndSharePng(context, params)
                        if (file != null) {
                            Toast.makeText(context, "PNG Teknik Çizimi Paylaşılıyor", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Çizim kaydedilemedi", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF23262E)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = m.defaultMinSize(minHeight = 48.dp).testTag("btn_export_png")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PNG Olarak Paylaş", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, textAlign = TextAlign.Center, maxLines = 2)
                }
            },
            second = { m ->
                KaplanOrangeActionButton(
                    text = "PDF Raporu Oluştur",
                    onClick = {
                        val file = GearTechnicalDrawingGenerator.generateTechnicalDrawingPdf(context, params)
                        if (file != null) {
                            Toast.makeText(context, "Teknik Çizim PDF Raporu Hazırlandı", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "PDF oluşturulamadı", Toast.LENGTH_SHORT).show()
                        }
                    },
                    icon = Icons.Default.PictureAsPdf,
                    modifier = m.testTag("btn_export_pdf_drawing")
                )
            }
        )
    }

    val specsAndNotice: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KaplanMetallicCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Teknik Çizim Ölçülendirme ve Tolerans Verileri",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    DrawingSpecRow("Modül (m / mn)", "${params.moduleMm} mm")
                    DrawingSpecRow("Pinyon Diş Sayısı (Z1)", "${params.z1}")
                    DrawingSpecRow("Çark Diş Sayısı (Z2)", "${params.z2}")
                    DrawingSpecRow("Çevrim Oranı (i)", String.format("%.3f", params.gearRatio))
                    DrawingSpecRow("Eksen / Merkez Mesafesi (a)", "${String.format("%.2f", params.centerDistanceMm)} mm")
                    DrawingSpecRow("Pinyon Hatve Çapı (d1)", "${String.format("%.2f", params.pitchDiameter1Mm)} mm")
                    DrawingSpecRow("Çark Hatve Çapı (d2)", "${String.format("%.2f", params.pitchDiameter2Mm)} mm")
                    DrawingSpecRow("Pinyon Dış Çapı (da1)", "${String.format("%.2f", params.tipDiameter1Mm)} mm")
                    DrawingSpecRow("Çark Dış Çapı (da2)", "${String.format("%.2f", params.tipDiameter2Mm)} mm")
                    DrawingSpecRow("Diş Genişliği (b)", "${params.faceWidthMm.toInt()} mm")
                    DrawingSpecRow("Tahmini Mil Deliği (d_mil)", "~${params.boreDiameter1Mm.toInt()} mm / ~${params.boreDiameter2Mm.toInt()} mm")
                    if (params.isHelical) {
                        DrawingSpecRow("Helis Açısı (β)", "${params.helixAngleDeg}°")
                    }
                    DrawingSpecRow("Kavrama Basınç Açısı (α)", "${params.pressureAngleDeg}°")
                }
            }

            KaplanMetallicCard(
                accentColor = KaplanOrangePrimary,
                cornerRadius = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "MÜHENDİSLİK İMALAT BİLGİLENDİRMESİ",
                        color = KaplanOrangePrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Bu 2D teknik çizim, hesaplanan nominal geometrik parametrelere dayalı parametrik mühendislik ön çizimidir. İmalat ve montajda DIN 3962 / ISO 1328 dişli kalite sınıfı, profil kaydırma katsayısı (+x), diş boşluğu (backlash) ve ısıl işlem toleransları uygulanmalıdır.",
                        color = KaplanMetallicSilver,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = "2D Dişli Teknik Çizimi",
            subtitle = if (params.isHelical) "HELİSEL DİŞLİ KAVRAMA & KESİT GÖRÜNÜŞÜ" else "DÜZ DİŞLİ KAVRAMA & KESİT GÖRÜNÜŞÜ",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        if (layoutInfo.isTwoPane) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = layoutInfo.wideContentMaxWidth)
                        .fillMaxWidth()
                        .padding(horizontal = layoutInfo.horizontalPadding, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1.1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        zoomControlsStrip()
                        drawingViewportCard(Modifier.weight(1f))
                        Text(
                            text = "İpucu: İki parmakla kıstırarak yakınlaştırabilir, sürükleyerek gezinebilirsiniz.",
                            color = KaplanMetallicGray,
                            fontSize = 11.sp
                        )
                        exportActions()
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        specsAndNotice()
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = layoutInfo.horizontalPadding, vertical = 14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                zoomControlsStrip()
                drawingViewportCard(Modifier.height(layoutInfo.viewportHeight))
                Text(
                    text = "İpucu: İki parmakla kıstırarak yakınlaştırabilir, sürükleyerek çizim içinde serbestçe gezinebilirsiniz.",
                    color = KaplanMetallicGray,
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                exportActions()
                specsAndNotice()
            }
        }
        }
    }
}

@Composable
fun DrawingSpecRow(label: String, value: String) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    if (layoutInfo.isUltraNarrowPhone || (layoutInfo.isNarrowPhone && layoutInfo.isLargeFont)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, color = KaplanMetallicGray, fontSize = 11.5.sp)
            Text(value, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = KaplanMetallicGray, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(8.dp))
            Text(value, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
        }
    }
}
