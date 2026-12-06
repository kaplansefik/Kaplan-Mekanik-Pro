package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.CalculationEntity
import com.example.data.repository.CalculationRepository
import com.example.domain.calculations.GearCalculator
import com.example.domain.calculations.HelicalGearResult
import com.example.domain.calculations.SpurGearResult
import com.example.domain.drawing.GearDrawingParams
import com.example.domain.history.HistoryPrefillBus
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanBrandWordmark
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.ResultCard
import com.example.ui.components.kaplanGlowingCategoryBorder
import com.example.ui.components.kaplanMetallicBorderBrush
import com.example.ui.components.kaplanOrangeAccentBorderBrush
import com.example.ui.theme.KaplanOrangeGlow
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningOrange
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GearScreen(
    repository: CalculationRepository,
    onNavigateBack: () -> Unit,
    onOpenDrawing: ((GearDrawingParams) -> Unit)? = null,
    onOpen3D: ((GearDrawingParams) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val historyPrefill = remember { HistoryPrefillBus.consumeForRoute("gear") }
    val pMap = historyPrefill?.params.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    var isAdvancedMode by remember {
        mutableStateOf(pMap.containsKey("Z2") || pMap.containsKey("z2") || pMap.containsKey("P") || pMap.containsKey("n"))
    }

    var moduleStr by remember { mutableStateOf(pMap["m"] ?: pMap["Modül"] ?: "2.5") }
    var z1Str by remember { mutableStateOf(pMap["z1"] ?: pMap["Z1"] ?: pMap["z"] ?: "24") }
    var z2Str by remember { mutableStateOf(pMap["z2"] ?: pMap["Z2"] ?: "72") }
    var faceWidthStr by remember { mutableStateOf("20") }
    var pressureAngleStr by remember { mutableStateOf("20") }
    var helixAngleStr by remember { mutableStateOf("0") }
    var profileShiftStr by remember { mutableStateOf("0.00") }
    var materialName by remember { mutableStateOf("C45 (1.0503)") }
    var rpmStr by remember { mutableStateOf(pMap["n"] ?: "1450") }
    var powerKwStr by remember { mutableStateOf(pMap["P"] ?: "7.5") }

    var isSaved by remember { mutableStateOf(false) }
    var isFavorited by remember { mutableStateOf(false) }

    var pressureAngleExpanded by remember { mutableStateOf(false) }
    var helixAngleExpanded by remember { mutableStateOf(false) }
    var materialExpanded by remember { mutableStateOf(false) }
    var gearTypeDropdownExpanded by remember { mutableStateOf(false) }

    val parsedM = moduleStr.trim().replace(",", ".").toDoubleOrNull()
    val parsedZ1 = z1Str.trim().toIntOrNull()
    val parsedZ2 = z2Str.trim().toIntOrNull()
    val parsedB = faceWidthStr.trim().replace(",", ".").toDoubleOrNull()
    val parsedAlpha = pressureAngleStr.trim().replace(",", ".").toDoubleOrNull()
    val parsedBeta = helixAngleStr.trim().replace(",", ".").toDoubleOrNull()
    val parsedRpm = rpmStr.trim().replace(",", ".").toDoubleOrNull()
    val parsedPower = powerKwStr.trim().replace(",", ".").toDoubleOrNull()

    val validationError: String? = when {
        moduleStr.trim().isEmpty() -> "Modül (m) boş bırakılamaz."
        parsedM == null || parsedM.isNaN() || parsedM.isInfinite() -> "Modül (m) geçerli bir sayı olmalıdır."
        parsedM <= 0.0 -> "Modül (m) sıfırdan büyük pozitif bir sayı olmalıdır (m > 0)."

        z1Str.trim().isEmpty() -> "Pinyon diş sayısı (Z1) boş bırakılamaz."
        parsedZ1 == null -> "Pinyon diş sayısı (Z1) tam sayı olmalıdır (ondalıklı veya geçersiz karakter kabul edilmez)."
        parsedZ1 < 6 -> "Pinyon diş sayısı (Z1) en az 6 olmalıdır."

        z2Str.trim().isEmpty() -> "Çark diş sayısı (Z2) boş bırakılamaz."
        parsedZ2 == null -> "Çark diş sayısı (Z2) tam sayı olmalıdır (ondalıklı veya geçersiz karakter kabul edilmez)."
        parsedZ2 < 6 -> "Çark diş sayısı (Z2) en az 6 olmalıdır."

        faceWidthStr.trim().isEmpty() -> "Diş genişliği (b) boş bırakılamaz."
        parsedB == null || parsedB.isNaN() || parsedB.isInfinite() -> "Diş genişliği (b) geçerli bir sayı olmalıdır."
        parsedB <= 0.0 -> "Diş genişliği (b) sıfırdan büyük pozitif bir sayı olmalıdır (b > 0)."

        pressureAngleStr.trim().isEmpty() -> "Basınç açısı (α) boş bırakılamaz."
        parsedAlpha == null || parsedAlpha.isNaN() || parsedAlpha.isInfinite() -> "Basınç açısı (α) geçerli bir sayı olmalıdır."
        parsedAlpha < 10.0 || parsedAlpha > 35.0 -> "Basınç açısı (α) 10° ile 35° arasında olmalıdır."

        helixAngleStr.trim().isEmpty() -> "Helis açısı (β) boş bırakılamaz."
        parsedBeta == null || parsedBeta.isNaN() || parsedBeta.isInfinite() -> "Helis açısı (β) geçerli bir sayı olmalıdır."
        parsedBeta < 0.0 || parsedBeta > 45.0 -> "Helis açısı (β) 0° ile 45° arasında olmalıdır."

        isAdvancedMode && rpmStr.trim().isEmpty() -> "Giriş devri (n1) boş bırakılamaz."
        isAdvancedMode && (parsedRpm == null || parsedRpm.isNaN() || parsedRpm.isInfinite() || parsedRpm <= 0.0) ->
            "Giriş devri (n1) sıfırdan büyük pozitif bir sayı olmalıdır (n > 0)."

        isAdvancedMode && powerKwStr.trim().isEmpty() -> "Giriş gücü (P) boş bırakılamaz."
        isAdvancedMode && (parsedPower == null || parsedPower.isNaN() || parsedPower.isInfinite() || parsedPower <= 0.0) ->
            "Giriş gücü (P) sıfırdan büyük pozitif bir sayı olmalıdır (P > 0)."

        !isAdvancedMode && parsedRpm != null && (parsedRpm.isNaN() || parsedRpm.isInfinite() || parsedRpm <= 0.0) ->
            "Giriş devri sıfırdan büyük pozitif bir sayı olmalıdır."
        !isAdvancedMode && parsedPower != null && (parsedPower.isNaN() || parsedPower.isInfinite() || parsedPower <= 0.0) ->
            "Giriş gücü sıfırdan büyük pozitif bir sayı olmalıdır."

        else -> null
    }

    val isInputValid = validationError == null

    val mVal = parsedM ?: 2.5
    val z1Val = parsedZ1 ?: 24
    val z2Val = parsedZ2 ?: 72
    val bVal = parsedB ?: 20.0
    val alphaVal = parsedAlpha ?: 20.0
    val betaVal = parsedBeta ?: 0.0
    val rpmVal = parsedRpm ?: 1450.0
    val powerVal = parsedPower ?: 7.5

    val gearRes = remember(isInputValid, mVal, z1Val, z2Val, bVal, alphaVal, betaVal, rpmVal, powerVal, materialName) {
        if (!isInputValid) {
            null
        } else if (betaVal > 0.1) {
            GearCalculator.calculateHelicalGear(
                normalModule = mVal,
                z1 = z1Val,
                z2 = z2Val,
                helixAngleDeg = betaVal,
                normalPressureAngleDeg = alphaVal,
                faceWidthMm = bVal,
                inputRpm = rpmVal,
                inputPowerKw = powerVal,
                materialName = materialName
            )
        } else {
            GearCalculator.calculateSpurGear(
                module = mVal,
                z1 = z1Val,
                z2 = z2Val,
                inputRpm = rpmVal,
                inputPowerKw = powerVal,
                pressureAngleDeg = alphaVal,
                faceWidthMm = bVal,
                materialName = materialName
            )
        }
    }

    val d1 = when (gearRes) {
        is SpurGearResult -> gearRes.pitchDiameter1Mm
        is HelicalGearResult -> gearRes.pitchDiameter1Mm
        else -> 0.0
    }
    val d2 = when (gearRes) {
        is SpurGearResult -> gearRes.pitchDiameter2Mm
        is HelicalGearResult -> gearRes.pitchDiameter2Mm
        else -> 0.0
    }
    val da1 = when (gearRes) {
        is SpurGearResult -> gearRes.tipDiameter1Mm
        is HelicalGearResult -> gearRes.tipDiameter1Mm
        else -> 0.0
    }
    val da2 = when (gearRes) {
        is SpurGearResult -> gearRes.tipDiameter2Mm
        is HelicalGearResult -> gearRes.tipDiameter2Mm
        else -> 0.0
    }
    val df1 = when (gearRes) {
        is SpurGearResult -> gearRes.rootDiameter1Mm
        is HelicalGearResult -> d1 - 2.5 * mVal
        else -> 0.0
    }
    val df2 = when (gearRes) {
        is SpurGearResult -> gearRes.rootDiameter2Mm
        is HelicalGearResult -> d2 - 2.5 * mVal
        else -> 0.0
    }
    val centerDist = when (gearRes) {
        is SpurGearResult -> gearRes.centerDistanceMm
        is HelicalGearResult -> gearRes.centerDistanceMm
        else -> 0.0
    }
    val toothH = when (gearRes) {
        is SpurGearResult -> gearRes.toothHeightMm
        is HelicalGearResult -> 2.25 * mVal
        else -> 0.0
    }
    val stepStr = when (gearRes) {
        is SpurGearResult -> gearRes.formulaSteps
        is HelicalGearResult -> gearRes.formulaSteps
        else -> "Geçersiz parametre girişi nedeniyle hesaplama adımları oluşturulamadı."
    }

    val currentDrawParams = remember(gearRes, mVal, z1Val, z2Val, alphaVal, betaVal, bVal, d1, d2, da1, df1, centerDist) {
        if (gearRes != null) {
            GearDrawingParams(
                isHelical = betaVal > 0.1,
                moduleMm = mVal,
                z1 = z1Val,
                z2 = z2Val,
                pressureAngleDeg = alphaVal,
                helixAngleDeg = betaVal,
                faceWidthMm = bVal,
                pitchDiameter1Mm = d1,
                pitchDiameter2Mm = d2,
                tipDiameter1Mm = da1,
                tipDiameter2Mm = da2,
                rootDiameter1Mm = df1,
                rootDiameter2Mm = df2,
                centerDistanceMm = centerDist
            )
        } else {
            GearDrawingParams(
                isHelical = false,
                moduleMm = 2.5,
                z1 = 24,
                z2 = 72,
                pressureAngleDeg = 20.0,
                helixAngleDeg = 0.0,
                faceWidthMm = 20.0,
                pitchDiameter1Mm = 60.0,
                pitchDiameter2Mm = 180.0,
                tipDiameter1Mm = 65.0,
                tipDiameter2Mm = 185.0,
                rootDiameter1Mm = 53.75,
                rootDiameter2Mm = 173.75,
                centerDistanceMm = 120.0
            )
        }
    }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. ÜST BAŞLIK (Geri Butonu + Kaplan Mekanik Pro Logosu + Favori Yıldız)
            Surface(
                color = Color(0xFF060709),
                border = BorderStroke(0.8.dp, KaplanOrangePrimary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("btn_navigate_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_kaplan_emblem),
                            contentDescription = "KAPLAN",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        KaplanBrandWordmark(
                            primaryFontSize = 16.sp,
                            secondaryFontSize = 9.sp,
                            stacked = true
                        )
                    }

                    IconButton(
                        onClick = { isFavorited = !isFavorited },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("btn_gear_favorite_header")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Favori",
                            tint = if (isFavorited) Color(0xFFFFC107) else Color(0xFFFFB300),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // 2. MODÜL SEÇİM BAŞLIĞI KARTI ("Dişli Hesaplama / Düz Dişli (Silindirik) v")
            Surface(
                color = Color(0xFF111317),
                border = BorderStroke(1.2.dp, kaplanGlowingCategoryBorder(KaplanOrangePrimary)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .clickable { gearTypeDropdownExpanded = !gearTypeDropdownExpanded }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF17191F),
                            border = BorderStroke(1.dp, KaplanOrangePrimary),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.size(26.dp)) {
                                    val r = size.minDimension * 0.44f
                                    drawCircle(
                                        brush = Brush.linearGradient(listOf(Color(0xFFD4D8DF), Color(0xFF7D8594))),
                                        radius = r,
                                        center = center
                                    )
                                    drawCircle(color = Color(0xFF060709), radius = r * 0.40f, center = center)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Dişli Hesaplama",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = if (betaVal > 0.1) "Helisel Dişli (Silindirik)" else "Düz Dişli (Silindirik)",
                                color = Color(0xFF9CA3AF),
                                fontSize = 11.5.sp
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = "Dişli Tipi Seçimi",
                        tint = KaplanOrangePrimary,
                        modifier = Modifier.size(24.dp)
                    )

                    DropdownMenu(
                        expanded = gearTypeDropdownExpanded,
                        onDismissRequest = { gearTypeDropdownExpanded = false },
                        containerColor = Color(0xFF17191F)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Düz Dişli (Silindirik)", color = Color.White) },
                            onClick = {
                                helixAngleStr = "0"
                                gearTypeDropdownExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Helisel Dişli (Silindirik)", color = Color.White) },
                            onClick = {
                                helixAngleStr = "15"
                                gearTypeDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            // 3. 5 ÜST SEKME (Hesaplama, Sonuç, Çizim, Standart, Rapor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val tabs = listOf(
                    Triple(0, "Hesaplama", Icons.Default.Calculate),
                    Triple(1, "Sonuç", Icons.Default.CheckCircle),
                    Triple(2, "Çizim", Icons.Default.Build),
                    Triple(3, "Standart", Icons.Default.Layers),
                    Triple(4, "Rapor", Icons.Default.PictureAsPdf)
                )

                tabs.forEach { (idx, title, icon) ->
                    val isSelected = selectedTab == idx
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) KaplanOrangePrimary else Color(0xFF17191F),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) KaplanOrangeGlow else Color(0xFF2D3139)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clickable { selectedTab = idx }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = if (isSelected) Color(0xFF060709) else Color(0xFF9CA3AF),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = title,
                                color = if (isSelected) Color(0xFF060709) else Color(0xFF9CA3AF),
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                fontSize = 9.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 4. İÇERİK ALANI
            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
                    ) {
                        // GİRİŞ PARAMETRELERİ KARTI
                        item {
                            KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    // Kart Başlığı + Temel / Gelişmiş Seçimi
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Settings,
                                                contentDescription = null,
                                                tint = KaplanOrangePrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Giriş Parametreleri",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp
                                            )
                                        }

                                        // Temel / Gelişmiş Toggle Pill
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color(0xFF17191F),
                                            border = BorderStroke(1.dp, Color(0xFF2D3139))
                                        ) {
                                            Row(modifier = Modifier.padding(2.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(50))
                                                        .background(if (!isAdvancedMode) KaplanOrangePrimary else Color.Transparent)
                                                        .clickable { isAdvancedMode = false }
                                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        "Temel",
                                                        color = if (!isAdvancedMode) Color(0xFF060709) else Color(0xFF9CA3AF),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.5.sp
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(50))
                                                        .background(if (isAdvancedMode) KaplanOrangePrimary else Color.Transparent)
                                                        .clickable { isAdvancedMode = true }
                                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        "Gelişmiş",
                                                        color = if (isAdvancedMode) Color(0xFF060709) else Color(0xFF9CA3AF),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.5.sp
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Parametre Satırları (Referans görseldeki liste düzeni)
                                    GearParamInputRow(
                                        label = "Modül (m)",
                                        value = moduleStr,
                                        onValueChange = { moduleStr = it },
                                        unit = "mm",
                                        testTag = "input_gear_module"
                                    )

                                    GearParamInputRow(
                                        label = "Diş Sayısı (z)",
                                        value = z1Str,
                                        onValueChange = { z1Str = it },
                                        unit = "",
                                        testTag = "input_gear_z1"
                                    )

                                    // Çark Diş Sayısı (Z2) - Daima erişilebilir ve history transferinde görünür
                                    GearParamInputRow(
                                        label = "Karşı Diş Sayısı (Z2)",
                                        value = z2Str,
                                        onValueChange = { z2Str = it },
                                        unit = "",
                                        testTag = "input_gear_z2"
                                    )

                                    GearParamInputRow(
                                        label = "Diş Genişliği (b)",
                                        value = faceWidthStr,
                                        onValueChange = { faceWidthStr = it },
                                        unit = "mm",
                                        testTag = "input_gear_b"
                                    )

                                    // Basınç Açısı (α) Dropdown
                                    GearParamDropdownRow(
                                        label = "Basınç Açısı (α)",
                                        value = "$pressureAngleStr°",
                                        expanded = pressureAngleExpanded,
                                        onToggle = { pressureAngleExpanded = !pressureAngleExpanded },
                                        options = listOf("14.5°", "20°", "25°"),
                                        onSelect = {
                                            pressureAngleStr = it.removeSuffix("°")
                                            pressureAngleExpanded = false
                                        }
                                    )

                                    // Helis Açısı (β) Dropdown
                                    GearParamDropdownRow(
                                        label = "Helis Açısı (β)",
                                        value = if (betaVal < 0.1) "0° (Düz Dişli)" else "$helixAngleStr° (Helisel)",
                                        expanded = helixAngleExpanded,
                                        onToggle = { helixAngleExpanded = !helixAngleExpanded },
                                        options = listOf("0° (Düz Dişli)", "8° (Helisel)", "12° (Helisel)", "15° (Helisel)", "20° (Helisel)"),
                                        onSelect = { opt ->
                                            helixAngleStr = if (opt.startsWith("0")) "0" else opt.substringBefore("°").trim()
                                            helixAngleExpanded = false
                                        }
                                    )

                                    GearParamInputRow(
                                        label = "Profil Kaydırma (x)",
                                        value = profileShiftStr,
                                        onValueChange = { profileShiftStr = it },
                                        unit = "",
                                        testTag = "input_gear_shift"
                                    )

                                    // Malzeme Dropdown
                                    GearParamDropdownRow(
                                        label = "Malzeme",
                                        value = materialName,
                                        expanded = materialExpanded,
                                        onToggle = { materialExpanded = !materialExpanded },
                                        options = listOf("C45 (1.0503)", "16MnCr5 (1.7131)", "42CrMo4 (1.7225)", "8620 (1.6523)", "Poliamid (PA66)"),
                                        onSelect = {
                                            materialName = it
                                            materialExpanded = false
                                        }
                                    )

                                    // Gelişmiş Mod Alanları (Devir, Güç)
                                    if (isAdvancedMode) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        GearParamInputRow(
                                            label = "Giriş Devri (n1)",
                                            value = rpmStr,
                                            onValueChange = { rpmStr = it },
                                            unit = "RPM",
                                            testTag = "input_gear_rpm"
                                        )
                                        GearParamInputRow(
                                            label = "Giriş Gücü (P)",
                                            value = powerKwStr,
                                            onValueChange = { powerKwStr = it },
                                            unit = "kW",
                                            testTag = "input_gear_power"
                                        )
                                    }
                                }
                            }
                        }

                        // 5. GİRİŞ HATA UYARISI (Varsa Kırmızı Bildirim Kartı)
                        if (validationError != null) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF261010),
                                    border = BorderStroke(1.dp, Color(0xFFEF4444)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "⚠️ $validationError",
                                            color = Color(0xFFFCA5A5),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        // 6. HESAPLA BUTONU (Neon Turuncu, Parlayan Büyük Buton)
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (!isInputValid || gearRes == null) {
                                            Toast.makeText(
                                                context,
                                                validationError ?: "Lütfen girdi parametrelerini kontrol ediniz.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                            return@clickable
                                        }
                                        val calcEntity = CalculationEntity(
                                            title = "Dişli Hesaplama: m=$mVal, z1=$z1Val, z2=$z2Val",
                                            category = "Dişli",
                                            inputSummary = "m=$mVal mm, z1=$z1Val, z2=$z2Val, b=$bVal mm, α=$alphaVal°, β=$betaVal°, Malzeme=$materialName",
                                            resultSummary = "d1=${String.format(Locale.US, "%.2f", d1)} mm, da1=${String.format(Locale.US, "%.2f", da1)} mm, i=${String.format(Locale.US, "%.2f", z2Val.toDouble() / z1Val.toDouble())}",
                                            formulaUsed = "d=m·Z, da=m·(Z+2), a=(d1+d2)/2, Lewis σF, Hertz σH",
                                            calculationSteps = stepStr
                                        )
                                        coroutineScope.launch {
                                            repository.save(calcEntity)
                                            isSaved = true
                                            Toast.makeText(context, "Hesaplama yapıldı ve kaydedildi", Toast.LENGTH_SHORT).show()
                                        }
                                        selectedTab = 1
                                    }
                                    .testTag("btn_gear_calculate")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFFFFA000), Color(0xFFFF6D00), Color(0xFFE65100))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Calculate,
                                            contentDescription = null,
                                            tint = Color(0xFF060709),
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Hesapla",
                                            color = Color(0xFF060709),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp
                                        )
                                    }
                                }
                            }
                        }

                        // 7. HIZLI SONUÇLAR PANELİ (Referans görseldeki yeşil değerler + Dişli Çizimi)
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF111317),
                                border = BorderStroke(
                                    1.2.dp,
                                    if (isInputValid) kaplanOrangeAccentBorderBrush(0.85f) else SolidColor(Color(0xFFEF4444).copy(alpha = 0.5f))
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.ElectricBolt,
                                            contentDescription = null,
                                            tint = if (isInputValid) KaplanOrangePrimary else Color(0xFFEF4444),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isInputValid) "Hızlı Sonuçlar" else "Hesaplama Bekleniyor",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    if (!isInputValid || gearRes == null) {
                                        Text(
                                            text = validationError ?: "Lütfen geçerli giriş değerleri giriniz.",
                                            color = Color(0xFFFCA5A5),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Sol taraf: Ölçüler ve Yeşil Sonuçlar
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                GearResultDetailRow(
                                                    label = "Bölüm Çapı (d)",
                                                    value = String.format(Locale.US, "%.2f", d1).replace(".", ",") + " mm"
                                                )
                                                GearResultDetailRow(
                                                    label = "Diş Üstü Çapı (da)",
                                                    value = String.format(Locale.US, "%.2f", da1).replace(".", ",") + " mm"
                                                )
                                                GearResultDetailRow(
                                                    label = "Diş Dibi Çapı (df)",
                                                    value = String.format(Locale.US, "%.2f", df1).replace(".", ",") + " mm"
                                                )
                                                GearResultDetailRow(
                                                    label = "Adım (p)",
                                                    value = String.format(Locale.US, "%.3f", Math.PI * mVal).replace(".", ",") + " mm"
                                                )
                                                GearResultDetailRow(
                                                    label = "Diş Yüksekliği (h)",
                                                    value = String.format(Locale.US, "%.3f", toothH).replace(".", ",") + " mm"
                                                )
                                                if (z2Val > 0) {
                                                    GearResultDetailRow(
                                                        label = "Çark Diş (Z2: $z2Val)",
                                                        value = "i = " + String.format(Locale.US, "%.2f", z2Val.toDouble() / z1Val.toDouble()).replace(".", ",")
                                                    )
                                                }
                                            }

                                            // Sağ taraf: 3D Dişli Görseli + 2D Teknik Ölçülendirme Şeması
                                            Column(
                                                modifier = Modifier.width(120.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                // 3D Dişli Çizimi
                                                Box(
                                                    modifier = Modifier
                                                        .size(90.dp, 80.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(Color(0xFF08090C))
                                                        .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                                        drawRealisticGearIllustration(mVal = mVal, zVal = z1Val)
                                                    }
                                                }

                                                // 2D Teknik Kesit ve Ölçülendirme Çizimi
                                                Box(
                                                    modifier = Modifier
                                                        .size(90.dp, 60.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color(0xFF08090C))
                                                        .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(6.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                                        drawDimensionedGearSchematic()
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // 8. ALT 3 BUTON (Favorilere Ekle, Paylaş, PDF Rapor)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF17191F),
                                            border = BorderStroke(1.dp, KaplanOrangePrimary),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    isFavorited = !isFavorited
                                                    Toast.makeText(
                                                        context,
                                                        if (isFavorited) "Favorilere eklendi" else "Favorilerden çıkarıldı",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (isFavorited) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                    contentDescription = null,
                                                    tint = KaplanOrangePrimary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (isFavorited) "Favoride" else "Favorilere Ekle",
                                                    color = KaplanOrangePrimary,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF17191F),
                                            border = BorderStroke(1.dp, Color(0xFFD4D8DF)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    if (!isInputValid || gearRes == null) {
                                                        Toast.makeText(context, "Rapor paylaşmak için geçerli parametreler giriniz.", Toast.LENGTH_SHORT).show()
                                                        return@clickable
                                                    }
                                                    val ftVal = if (gearRes is SpurGearResult) gearRes.tangentialForceN else (gearRes as HelicalGearResult).tangentialForceFtN
                                                    val sigFVal = if (gearRes is SpurGearResult) gearRes.estimatedBendingStressMpa else (gearRes as HelicalGearResult).estimatedBendingStressMpa
                                                    val sigHVal = if (gearRes is SpurGearResult) gearRes.estimatedContactStressMpa else (gearRes as HelicalGearResult).estimatedContactStressMpa
                                                    val nfVal = if (gearRes is SpurGearResult) gearRes.bendingSafetyFactorNf else (gearRes as HelicalGearResult).bendingSafetyFactorNf
                                                    val nhVal = if (gearRes is SpurGearResult) gearRes.contactSafetyFactorNh else (gearRes as HelicalGearResult).contactSafetyFactorNh

                                                    PdfReportGenerator.generateAndShareReport(
                                                        context = context,
                                                        calculationTitle = "Dişli Hesaplama Raporu",
                                                        category = "Mekanik",
                                                        inputs = listOf(
                                                            "Modül" to "$mVal mm",
                                                            "Pinyon Diş (Z1)" to "$z1Val",
                                                            "Çark Diş (Z2)" to "$z2Val",
                                                            "Genişlik (b)" to "$bVal mm",
                                                            "Basınç Açısı" to "$alphaVal°",
                                                            "Helis Açısı" to "$betaVal°",
                                                            "Malzeme" to materialName
                                                        ),
                                                        formulas = listOf(
                                                            "d = m × Z",
                                                            "da = m × (Z + 2)",
                                                            "σF = Ft / (b · m · YF)",
                                                            "σH = Ze · √(Ft · (i + 1) / (b · d1 · i · sin(2α)))"
                                                        ),
                                                        steps = stepStr.lines(),
                                                        results = listOf(
                                                            "Pinyon Bölüm Çapı (d1)" to "${String.format(Locale.US, "%.2f", d1)} mm",
                                                            "Çark Bölüm Çapı (d2)" to "${String.format(Locale.US, "%.2f", d2)} mm",
                                                            "Eksen Mesafesi (a)" to "${String.format(Locale.US, "%.2f", centerDist)} mm",
                                                            "Çevresel Kuvvet (Ft)" to "${String.format(Locale.US, "%.1f", ftVal)} N",
                                                            "Diş Dibi Eğilme Gerilmesi (σF)" to "${String.format(Locale.US, "%.1f", sigFVal)} MPa",
                                                            "Yüzey Temas Gerilmesi (σH)" to "${String.format(Locale.US, "%.1f", sigHVal)} MPa",
                                                            "Eğilme Emniyet Katsayısı (nF)" to String.format(Locale.US, "%.2f", nfVal),
                                                            "Temas Emniyet Katsayısı (nH)" to String.format(Locale.US, "%.2f", nhVal)
                                                        ),
                                                        technicalNotes = "DIN 3960 ve ISO 6336-3 / AGMA 2001 ön değerlendirme yaklaşımlarına uygundur."
                                                    )
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Share,
                                                    contentDescription = null,
                                                    tint = Color(0xFFD4D8DF),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Paylaş",
                                                    color = Color(0xFFD4D8DF),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF17191F),
                                            border = BorderStroke(1.dp, Color(0xFFEF4444)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    if (!isInputValid || gearRes == null) {
                                                        Toast.makeText(context, "PDF raporu oluşturmak için geçerli parametreler giriniz.", Toast.LENGTH_SHORT).show()
                                                        return@clickable
                                                    }
                                                    val ftVal = if (gearRes is SpurGearResult) gearRes.tangentialForceN else (gearRes as HelicalGearResult).tangentialForceFtN
                                                    val sigFVal = if (gearRes is SpurGearResult) gearRes.estimatedBendingStressMpa else (gearRes as HelicalGearResult).estimatedBendingStressMpa
                                                    val sigHVal = if (gearRes is SpurGearResult) gearRes.estimatedContactStressMpa else (gearRes as HelicalGearResult).estimatedContactStressMpa
                                                    val nfVal = if (gearRes is SpurGearResult) gearRes.bendingSafetyFactorNf else (gearRes as HelicalGearResult).bendingSafetyFactorNf
                                                    val nhVal = if (gearRes is SpurGearResult) gearRes.contactSafetyFactorNh else (gearRes as HelicalGearResult).contactSafetyFactorNh

                                                    val file = PdfReportGenerator.createPdfFile(
                                                        context = context,
                                                        calculationTitle = "Dişli Hesaplama Raporu",
                                                        category = "Mekanik",
                                                        inputs = listOf(
                                                            "Modül" to "$mVal mm",
                                                            "Pinyon Diş (Z1)" to "$z1Val",
                                                            "Çark Diş (Z2)" to "$z2Val",
                                                            "Genişlik (b)" to "$bVal mm",
                                                            "Basınç Açısı" to "$alphaVal°",
                                                            "Helis Açısı" to "$betaVal°",
                                                            "Malzeme" to materialName
                                                        ),
                                                        formulas = listOf(
                                                            "d = m × Z",
                                                            "da = m × (Z + 2)",
                                                            "σF = Ft / (b · m · YF)",
                                                            "σH = Ze · √(Ft · (i + 1) / (b · d1 · i · sin(2α)))"
                                                        ),
                                                        steps = stepStr.lines(),
                                                        results = listOf(
                                                            "Pinyon Bölüm Çapı (d1)" to "${String.format(Locale.US, "%.2f", d1)} mm",
                                                            "Çark Bölüm Çapı (d2)" to "${String.format(Locale.US, "%.2f", d2)} mm",
                                                            "Eksen Mesafesi (a)" to "${String.format(Locale.US, "%.2f", centerDist)} mm",
                                                            "Çevresel Kuvvet (Ft)" to "${String.format(Locale.US, "%.1f", ftVal)} N",
                                                            "Diş Dibi Eğilme Gerilmesi (σF)" to "${String.format(Locale.US, "%.1f", sigFVal)} MPa",
                                                            "Yüzey Temas Gerilmesi (σH)" to "${String.format(Locale.US, "%.1f", sigHVal)} MPa",
                                                            "Eğilme Emniyet Katsayısı (nF)" to String.format(Locale.US, "%.2f", nfVal),
                                                            "Temas Emniyet Katsayısı (nH)" to String.format(Locale.US, "%.2f", nhVal)
                                                        ),
                                                        technicalNotes = "DIN 3960 ve ISO 6336-3 / AGMA 2001 ön değerlendirme yaklaşımlarına uygundur."
                                                    )
                                                    if (file != null) {
                                                        Toast.makeText(context, "PDF Raporu oluşturuldu: ${file.name}", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PictureAsPdf,
                                                    contentDescription = null,
                                                    tint = Color(0xFFEF4444),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "PDF Rapor",
                                                    color = Color(0xFFEF4444),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // SONUÇ SEKMESİ (Ayrıntılı Geometri, Tork, Kuvvet, Mukavemet ve Güvenlik Analizi)
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            if (!isInputValid || gearRes == null) {
                                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            "Geçersiz Girdi Parametreleri",
                                            color = Color(0xFFEF4444),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            validationError ?: "Lütfen 'Hesaplama' sekmesinden parametreleri düzeltiniz.",
                                            color = Color(0xFFFCA5A5),
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            } else {
                                val t1 = if (gearRes is SpurGearResult) gearRes.inputTorqueNm else (gearRes as HelicalGearResult).inputTorqueNm
                                val t2 = if (gearRes is SpurGearResult) gearRes.outputTorqueNm else (gearRes as HelicalGearResult).outputTorqueNm
                                val ft = if (gearRes is SpurGearResult) gearRes.tangentialForceN else (gearRes as HelicalGearResult).tangentialForceFtN
                                val fr = if (gearRes is SpurGearResult) gearRes.radialForceN else (gearRes as HelicalGearResult).radialForceFrN
                                val fn = if (gearRes is SpurGearResult) gearRes.normalForceN else (gearRes as HelicalGearResult).normalForceFnN
                                val fa = if (gearRes is HelicalGearResult) gearRes.axialForceFaN else 0.0
                                val sigmaF = if (gearRes is SpurGearResult) gearRes.estimatedBendingStressMpa else (gearRes as HelicalGearResult).estimatedBendingStressMpa
                                val sigmaH = if (gearRes is SpurGearResult) gearRes.estimatedContactStressMpa else (gearRes as HelicalGearResult).estimatedContactStressMpa
                                val allowableF = if (gearRes is SpurGearResult) gearRes.allowableBendingStressMpa else (gearRes as HelicalGearResult).allowableBendingStressMpa
                                val allowableH = if (gearRes is SpurGearResult) gearRes.allowableContactStressMpa else (gearRes as HelicalGearResult).allowableContactStressMpa
                                val nf = if (gearRes is SpurGearResult) gearRes.bendingSafetyFactorNf else (gearRes as HelicalGearResult).bendingSafetyFactorNf
                                val nh = if (gearRes is SpurGearResult) gearRes.contactSafetyFactorNh else (gearRes as HelicalGearResult).contactSafetyFactorNh
                                val matWarn = if (gearRes is SpurGearResult) gearRes.materialWarning else (gearRes as HelicalGearResult).materialWarning
                                val evalMethod = if (gearRes is SpurGearResult) gearRes.evaluationMethod else (gearRes as HelicalGearResult).evaluationMethod
                                val isSafe = nf >= 1.3 && nh >= 1.1

                                val itemsList = mutableListOf(
                                    // 1. Geometri
                                    Pair("Pinyon Bölüm Çapı (d₁)", "${String.format(Locale.US, "%.2f", d1)} mm"),
                                    Pair("Çark Bölüm Çapı (d₂)", "${String.format(Locale.US, "%.2f", d2)} mm"),
                                    Pair("Pinyon Diş Üstü Çapı (da₁)", "${String.format(Locale.US, "%.2f", da1)} mm"),
                                    Pair("Çark Diş Üstü Çapı (da₂)", "${String.format(Locale.US, "%.2f", da2)} mm"),
                                    Pair("Pinyon Diş Dibi Çapı (df₁)", "${String.format(Locale.US, "%.2f", df1)} mm"),
                                    Pair("Çark Diş Dibi Çapı (df₂)", "${String.format(Locale.US, "%.2f", df2)} mm"),
                                    Pair("Eksenler Arası Mesafe (a)", "${String.format(Locale.US, "%.2f", centerDist)} mm"),
                                    Pair("Diş Yüksekliği (h)", "${String.format(Locale.US, "%.2f", toothH)} mm"),
                                    Pair("Çevrim Oranı (i)", String.format(Locale.US, "%.3f", z2Val.toDouble() / z1Val.toDouble())),
                                    Pair("Çıkış Devri (n₂)", "${String.format(Locale.US, "%.1f", rpmVal / (z2Val.toDouble() / z1Val.toDouble()))} d/dk"),

                                    // 2. Kuvvet ve Torklar
                                    Pair("Giriş Torku (T₁)", "${String.format(Locale.US, "%.2f", t1)} N·m"),
                                    Pair("Çıkış Torku (T₂)", "${String.format(Locale.US, "%.2f", t2)} N·m"),
                                    Pair("Çevresel Kuvvet (Ft)", "${String.format(Locale.US, "%.1f", ft)} N"),
                                    Pair("Radyal Kuvvet (Fr)", "${String.format(Locale.US, "%.1f", fr)} N"),
                                    Pair("Bileşke Normal Kuvvet (Fn)", "${String.format(Locale.US, "%.1f", fn)} N")
                                )
                                if (betaVal > 0.1) {
                                    itemsList.add(Pair("Eksenel Kuvvet (Fa)", "${String.format(Locale.US, "%.1f", fa)} N"))
                                }

                                // 3. Dayanım, Gerilme ve Emniyet
                                itemsList.addAll(listOf(
                                    Pair("Diş Dibi Eğilme Gerilmesi (σF)", "${String.format(Locale.US, "%.1f", sigmaF)} MPa"),
                                    Pair("Yüzey Temas Gerilmesi (σH)", "${String.format(Locale.US, "%.1f", sigmaH)} MPa"),
                                    Pair("Seçilen Malzeme", materialName),
                                    Pair("İzin Verilen Eğilme Dayanımı (σ_FP)", "${String.format(Locale.US, "%.1f", allowableF)} MPa"),
                                    Pair("İzin Verilen Temas Dayanımı (σ_HP)", "${String.format(Locale.US, "%.1f", allowableH)} MPa"),
                                    Pair("Eğilme Emniyet Katsayısı (n_F)", String.format(Locale.US, "%.2f", nf)),
                                    Pair("Temas Emniyet Katsayısı (n_H)", String.format(Locale.US, "%.2f", nh)),
                                    Pair("Dayanım Değerlendirmesi", if (isSafe) "GÜVENLİ (n_F ≥ 1.3, n_H ≥ 1.1)" else "DİKKAT: Yetersiz Emniyet"),
                                    Pair("Hesaplama Kapsamı", evalMethod)
                                ))
                                if (matWarn != null) {
                                    itemsList.add(Pair("Malzeme Uyarısı", matWarn))
                                }

                                ResultCard(
                                    title = "Dişli Mukavemet ve Dayanım Analiz Raporu",
                                    primaryResultLabel = "Eğilme Emniyeti (n_F) / Temas Emniyeti (n_H)",
                                    primaryResultValue = "${String.format(Locale.US, "%.2f", nf)} / ${String.format(Locale.US, "%.2f", nh)}",
                                    items = itemsList,
                                    formulaSteps = stepStr,
                                    isSaved = isSaved,
                                    favoriteCategory = "Dişli",
                                    onSaveToHistory = {
                                        coroutineScope.launch {
                                            repository.save(
                                                CalculationEntity(
                                                    title = "Dişli Hesaplama Sonucu: m=$mVal, z1=$z1Val, z2=$z2Val",
                                                    category = "Dişli",
                                                    inputSummary = "m=$mVal, Z=$z1Val/$z2Val, Malzeme=$materialName",
                                                    resultSummary = "d1=${String.format(Locale.US, "%.2f", d1)} mm, n_F=${String.format(Locale.US, "%.2f", nf)}, n_H=${String.format(Locale.US, "%.2f", nh)}",
                                                    calculationSteps = stepStr
                                                )
                                            )
                                            isSaved = true
                                            Toast.makeText(context, "Kaydedildi", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                2 -> {
                    // ÇİZİM SEKMESİ
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        KaplanMetallicCard(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    "2D Dişli Teknik Çizim Görünümü",
                                    color = KaplanOrangePrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    "Modül: $mVal mm • Z1: $z1Val • Z2: $z2Val",
                                    color = Color.White,
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                if (onOpenDrawing != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = KaplanOrangePrimary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .clickable { onOpenDrawing(currentDrawParams) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                "Tam Ekran 2D Teknik Çizimi Aç",
                                                color = Color(0xFF060709),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // STANDART SEKMESİ (ISO 6336 & AGMA 2001 Kapsamlı Mühendislik Bilgilendirmesi)
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        "ISO 6336 & AGMA 2001 Mühendislik Standartları",
                                        color = KaplanOrangePrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        "• ISO 6336-1: Temel prensipler ve faktörler. KA uygulama faktörü, Kv dinamik yük faktörü, KHβ/KFβ boyuna yük dağılımı faktörleri ve KHα/KFα enine yük paylaşım faktörlerini tanımlar.",
                                        color = Color.White,
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        "• ISO 6336-2: Yüzey dayanımı (Pitting/Çukurlaşma). Hertz temas teorisine dayanır; ZH bölge faktörü, ZE malzeme elastisite faktörü, Zε temas faktörü ve Zβ helis açısı faktörü ile temas gerilmesini (σH) hesaplar.",
                                        color = Color.White,
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        "• ISO 6336-3: Diş dibi eğilme dayanımı. Diş kökü kırılmasını YF diş formu faktörü, YS gerilme yığılma düzeltmesi ve Yβ helis açısı faktörü ile diş dibi gerilmesini (σF) hesaplar.",
                                        color = Color.White,
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        "• ISO 6336-5: Malzeme mukavemet sınırları. Malzemelerin nominal yorulma sınır değerlerini (σFlim ve σHlim) tanımlar.",
                                        color = Color.White,
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        "• AGMA 2001-D04: Amerikan dişli standardı. J (eğilme) ve I (temas) geometri faktörleri, Ko aşırı yük, Kv dinamik ve Km yük dağılım faktörleri ile boyutlandırma yapar.",
                                        color = Color.White,
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        "⚠️ Yöntem Kapsamı: KAPLAN MEKANİK PRO mobil sürümünde ön boyutlandırma ve Lewis / Hertz analitik denklemleri kullanılır. Nihai sertifikasyonlu redüktör imalatında tam ISO 6336 katsayı hesabı önerilir.",
                                        color = KaplanOrangePrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    // RAPOR SEKMESİ
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        KaplanMetallicCard(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    "A4 Teknik Rapor ve PDF Önizleme",
                                    color = KaplanOrangePrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = KaplanOrangePrimary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clickable {
                                            if (!isInputValid || gearRes == null) {
                                                Toast.makeText(context, "PDF Raporu için lütfen geçerli parametreler giriniz.", Toast.LENGTH_SHORT).show()
                                                return@clickable
                                            }
                                            val ftVal = if (gearRes is SpurGearResult) gearRes.tangentialForceN else (gearRes as HelicalGearResult).tangentialForceFtN
                                            val sigFVal = if (gearRes is SpurGearResult) gearRes.estimatedBendingStressMpa else (gearRes as HelicalGearResult).estimatedBendingStressMpa
                                            val sigHVal = if (gearRes is SpurGearResult) gearRes.estimatedContactStressMpa else (gearRes as HelicalGearResult).estimatedContactStressMpa
                                            val nfVal = if (gearRes is SpurGearResult) gearRes.bendingSafetyFactorNf else (gearRes as HelicalGearResult).bendingSafetyFactorNf
                                            val nhVal = if (gearRes is SpurGearResult) gearRes.contactSafetyFactorNh else (gearRes as HelicalGearResult).contactSafetyFactorNh

                                            val file = PdfReportGenerator.createPdfFile(
                                                context = context,
                                                calculationTitle = "Dişli Hesaplama Raporu",
                                                category = "Mekanik",
                                                inputs = listOf(
                                                    "Modül" to "$mVal mm",
                                                    "Pinyon Diş (Z1)" to "$z1Val",
                                                    "Çark Diş (Z2)" to "$z2Val",
                                                    "Genişlik (b)" to "$bVal mm",
                                                    "Basınç Açısı" to "$alphaVal°",
                                                    "Helis Açısı" to "$betaVal°",
                                                    "Malzeme" to materialName
                                                ),
                                                formulas = listOf(
                                                    "d = m × Z",
                                                    "da = m × (Z + 2)",
                                                    "σF = Ft / (b · m · YF)",
                                                    "σH = Ze · √(Ft · (i + 1) / (b · d1 · i · sin(2α)))"
                                                ),
                                                steps = stepStr.lines(),
                                                results = listOf(
                                                    "Pinyon Bölüm Çapı (d1)" to "${String.format(Locale.US, "%.2f", d1)} mm",
                                                    "Çark Bölüm Çapı (d2)" to "${String.format(Locale.US, "%.2f", d2)} mm",
                                                    "Eksen Mesafesi (a)" to "${String.format(Locale.US, "%.2f", centerDist)} mm",
                                                    "Çevresel Kuvvet (Ft)" to "${String.format(Locale.US, "%.1f", ftVal)} N",
                                                    "Diş Dibi Eğilme Gerilmesi (σF)" to "${String.format(Locale.US, "%.1f", sigFVal)} MPa",
                                                    "Yüzey Temas Gerilmesi (σH)" to "${String.format(Locale.US, "%.1f", sigHVal)} MPa",
                                                    "Eğilme Emniyet Katsayısı (nF)" to String.format(Locale.US, "%.2f", nfVal),
                                                    "Temas Emniyet Katsayısı (nH)" to String.format(Locale.US, "%.2f", nhVal)
                                                ),
                                                technicalNotes = "DIN 3960 ve ISO 6336-3 / AGMA 2001 ön değerlendirme yaklaşımlarına uygundur."
                                            )
                                            if (file != null) {
                                                Toast.makeText(context, "PDF Rapor oluşturuldu: ${file.name}", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            "PDF Rapor Oluştur ve Önizle",
                                            color = Color(0xFF060709),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GearParamInputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    unit: String,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFFD4D8DF),
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal
        )

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFF08090C),
            border = BorderStroke(1.dp, Color(0xFF2D3139)),
            modifier = Modifier.width(180.dp).height(38.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        textAlign = TextAlign.End
                    ),
                    cursorBrush = SolidColor(KaplanOrangePrimary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(testTag)
                )
                if (unit.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unit,
                        color = Color(0xFF9CA3AF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun GearParamDropdownRow(
    label: String,
    value: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFFD4D8DF),
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal
        )

        Box {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF08090C),
                border = BorderStroke(1.dp, Color(0xFF2D3139)),
                modifier = Modifier
                    .width(180.dp)
                    .height(38.dp)
                    .clickable(onClick = onToggle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = value,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = KaplanOrangePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = onToggle,
                containerColor = Color(0xFF17191F)
            ) {
                options.forEach { opt ->
                    DropdownMenuItem(
                        text = { Text(opt, color = Color.White, fontSize = 12.5.sp) },
                        onClick = { onSelect(opt) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GearResultDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFFD4D8DF),
            fontSize = 11.5.sp
        )
        Text(
            text = value,
            color = KaplanSuccessGreen,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRealisticGearIllustration(
    mVal: Double,
    zVal: Int
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val teeth = 14
    val outerR = size.minDimension * 0.44f
    val rootR = outerR * 0.74f

    val gearPath = Path()
    for (i in 0 until teeth) {
        val angle0 = (2.0 * PI * i) / teeth
        val step = (2.0 * PI) / teeth
        val p0 = Offset(cx + (rootR * cos(angle0)).toFloat(), cy + (rootR * sin(angle0)).toFloat())
        val p1 = Offset(cx + (outerR * cos(angle0 + step * 0.25)).toFloat(), cy + (outerR * sin(angle0 + step * 0.25)).toFloat())
        val p2 = Offset(cx + (outerR * cos(angle0 + step * 0.55)).toFloat(), cy + (outerR * sin(angle0 + step * 0.55)).toFloat())
        val p3 = Offset(cx + (rootR * cos(angle0 + step * 0.80)).toFloat(), cy + (rootR * sin(angle0 + step * 0.80)).toFloat())

        if (i == 0) gearPath.moveTo(p0.x, p0.y) else gearPath.lineTo(p0.x, p0.y)
        gearPath.lineTo(p1.x, p1.y)
        gearPath.lineTo(p2.x, p2.y)
        gearPath.lineTo(p3.x, p3.y)
    }
    gearPath.close()

    // 3D metallic chrome finish
    drawPath(
        path = gearPath,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFF3F4F6), Color(0xFF9CA3AF), Color(0xFF3C414D), Color(0xFFD4D8DF)),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height)
        )
    )
    drawPath(path = gearPath, color = Color(0xFFD4D8DF), style = Stroke(width = 1.2f))

    // Inner rim
    drawCircle(
        color = Color(0xFF23262E),
        radius = rootR * 0.65f,
        center = Offset(cx, cy)
    )
    drawCircle(
        brush = Brush.linearGradient(listOf(Color(0xFFD4D8DF), Color(0xFF525866))),
        radius = rootR * 0.45f,
        center = Offset(cx, cy)
    )
    // Bore
    drawCircle(
        color = Color(0xFF08090C),
        radius = rootR * 0.25f,
        center = Offset(cx, cy)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDimensionedGearSchematic() {
    val cx = size.width * 0.45f
    val cy = size.height * 0.50f
    val r = size.height * 0.38f

    // Concentric schematic circles for da, d, df
    drawCircle(color = Color(0xFF7D8594), radius = r, center = Offset(cx, cy), style = Stroke(width = 1f))
    drawCircle(color = KaplanOrangePrimary, radius = r * 0.82f, center = Offset(cx, cy), style = Stroke(width = 1.2f))
    drawCircle(color = Color(0xFF525866), radius = r * 0.64f, center = Offset(cx, cy), style = Stroke(width = 1f))

    // Dimension lines on the left
    val lineX = size.width * 0.08f
    drawLine(
        color = Color(0xFF9CA3AF),
        start = Offset(lineX, cy - r),
        end = Offset(lineX, cy + r),
        strokeWidth = 1f
    )
    // Horizontal ticks
    drawLine(color = Color(0xFF9CA3AF), start = Offset(lineX - 4f, cy - r), end = Offset(lineX + 4f, cy - r), strokeWidth = 1f)
    drawLine(color = Color(0xFF9CA3AF), start = Offset(lineX - 4f, cy + r), end = Offset(lineX + 4f, cy + r), strokeWidth = 1f)

    // Side view representing tooth face width b on the right
    val sideX = size.width * 0.84f
    val sideW = size.width * 0.10f
    val sideH = r * 2f
    drawRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF3C414D), Color(0xFF7D8594), Color(0xFF23262E))),
        topLeft = Offset(sideX, cy - r),
        size = androidx.compose.ui.geometry.Size(sideW, sideH)
    )
    drawRect(
        color = Color(0xFF9CA3AF),
        topLeft = Offset(sideX, cy - r),
        size = androidx.compose.ui.geometry.Size(sideW, sideH),
        style = Stroke(width = 1f)
    )
}
