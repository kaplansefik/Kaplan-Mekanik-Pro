package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ElectricMeter
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Water
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.db.CalculationEntity
import com.example.data.db.FavoriteEntity
import com.example.data.db.MaintenancePlanEntity
import com.example.data.membership.FreeAccessRegistry
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.NoteRepository
import com.example.domain.pdf.PdfReportGenerator
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.PlatformModuleRegistry
import com.example.ui.components.DisciplineCategoryArtwork
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.kaplanBlueMetallicBorderBrush
import com.example.ui.components.kaplanBronzeMetallicBorderBrush
import com.example.ui.components.kaplanCardMetalGradient
import com.example.ui.components.kaplanCenteredContent
import com.example.ui.components.kaplanEmbossedSteelGradient
import com.example.ui.components.kaplanGlowingCategoryBorder
import com.example.ui.components.kaplanMetallicBorderBrush
import com.example.ui.components.kaplanOrangeAccentBorderBrush
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.components.responsiveGridItems
import com.example.ui.theme.KaplanAnthraciteCard
import com.example.ui.theme.KaplanDashboardAccentPrimary
import com.example.ui.theme.KaplanDashboardAccentSecondary
import com.example.ui.theme.KaplanDashboardBg
import com.example.ui.theme.KaplanDashboardCard
import com.example.ui.theme.KaplanDashboardCardBorder
import com.example.ui.theme.KaplanDashboardSubtitle
import com.example.ui.theme.KaplanDashboardTitle
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanObsidianBg
import com.example.ui.theme.KaplanOrangeGlow
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSteelBorder
import com.example.ui.theme.KaplanSteelSurface
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanThemePrefs
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * ModuleItem defines an individual engineering calculation or library tool.
 */
data class ModuleItem(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tag: String,
    val accentColor: Color = KaplanDashboardAccentPrimary
)

@Composable
fun HomeScreen(
    repository: CalculationRepository,
    onNavigate: (String) -> Unit,
    favoriteRepository: FavoriteRepository? = LocalFavoriteRepository.current,
    onOpenFavorite: ((FavoriteEntity) -> Unit)? = null,
    membershipState: MembershipUiState = MembershipUiState(),
    selectedTab: Int? = null,
    onTabSelected: ((Int) -> Unit)? = null,
    noteRepository: NoteRepository? = null,
    dueMaintenanceReminders: List<MaintenancePlanEntity> = emptyList(),
    embedNavigationChrome: Boolean = true,
    onOpenDrawer: () -> Unit = {},
    onPreviewPdfReport: ((CalculationEntity?) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // 6-Tab Navigation State: 0: Ana Sayfa, 1: Araçlar, 2: Favoriler, 3: Raporlar, 4: Ayarlar, 5: Not Defterim
    var internalSelectedTab by remember { mutableIntStateOf(0) }
    val activeTab = selectedTab ?: internalSelectedTab
    val updateTab: (Int) -> Unit = { newTab ->
        internalSelectedTab = newTab
        onTabSelected?.invoke(newTab)
        if (newTab == 5 && noteRepository == null) {
            onNavigate("notes")
        }
    }

    // Dialog state for notifications
    var showNotificationDialog by remember { mutableStateOf(false) }

    // All available engineering tools
    val allTools = remember {
        listOf(
            ModuleItem("gear", "Dişli Hesaplama", "Düz & Helisel Dişli, Tork, Çap, Kuvvet", Icons.Default.Settings, "Dişli", KaplanDashboardAccentPrimary),
            ModuleItem("reducer", "Redüktör Hesaplama", "Çok Kademeli, Tork, fs, Güç Akışı", Icons.Default.Sync, "Redüktör", KaplanDashboardAccentSecondary),
            ModuleItem("bearing", "Rulman Hesaplama", "L10/L10h Ömür, Dinamik Yük, ISO Kataloğu", Icons.Default.RadioButtonChecked, "Rulman", KaplanDashboardAccentPrimary),
            ModuleItem("bearing_catalog", "Rulman Kataloğu", "SKF, FAG, NSK, NTN, TIMKEN & Karşılaştırma", Icons.Default.MenuBook, "Katalog", KaplanDashboardAccentSecondary),
            ModuleItem("seal_catalog", "Keçe Kataloğu", "SKF, Simrit, NOK, Trelleborg, Corteco, Dichtomatik", Icons.Default.RadioButtonChecked, "Keçe", KaplanDashboardAccentPrimary),
            ModuleItem("mechanics", "Mil ve Şaft Hesaplama", "Gerilme, Eğilme, Burulma, Kama ve Mil Bağlantıları", Icons.Default.FitnessCenter, "Mil & Şaft", KaplanOrangeGlow),
            ModuleItem("pulley_belt", "Kasnak ve Kayış Hesaplama", "V kayış, triger, Poly-V, düz kayış, güç, devir ve aktarım hesapları.", Icons.Default.Sync, "Kasnak", KaplanDashboardAccentSecondary),
            ModuleItem("pump", "Pompa Hesaplamaları", "Debi, Basma Yüksekliği, Hidrolik Güç", Icons.Default.Water, "Hidrolik", KaplanDashboardAccentPrimary),
            ModuleItem("pipe", "Boru & Basınç Kaybı", "Darcy-Weisbach, Reynolds, Vana", Icons.Default.Calculate, "Akışkan", KaplanDashboardAccentSecondary),
            ModuleItem("cylinder", "Piston ve Silindir", "Kuvvet, Hacim, Hız, Debi", Icons.Default.Speed, "Pnömatik", KaplanOrangeGlow),
            ModuleItem("accumulator", "Akümülatör", "İzotermik / Adyabatik Gaz Hacmi", Icons.Default.WaterDrop, "Akümülatör", KaplanDashboardAccentSecondary),
            ModuleItem("hyd_valve_orifice_sizing", "Oransal Valf (Kv/Cv) & Pnömatik Hava", "Sıvı/Gaz Kv↔Cv, Boğulmuş Akış & Kompresör Hava Tüketimi", Icons.Default.Tune, "Valf & Hava", KaplanDashboardAccentPrimary),
            ModuleItem("motor", "Motor & Redüktör", "Tork, RPM, Güç, 3 Faz Akım", Icons.Default.ElectricMeter, "Motor", KaplanDashboardAccentSecondary),
            ModuleItem("tolerance", "Tolerans ve Montaj", "ISO 286 Delik / Mil Geçme", Icons.Default.Straighten, "ISO 286", KaplanDashboardAccentPrimary),
            ModuleItem("gdt", "Geometrik Toleranslar", "12 GD&T Standardı & Çizim Sembolleri", Icons.Default.RadioButtonChecked, "GD&T", KaplanDashboardAccentSecondary),
            ModuleItem("materials", "Malzeme ve Standartlar Kütüphanesi", "84 Malzeme (9 Grup) & ISO/DIN/EN/TS/IEC/ASTM", Icons.Default.Layers, "Malzeme", KaplanDashboardAccentPrimary),
            ModuleItem("shared_technical_calcs", "Ortak Teknik Hesaplamalar", "Enterpolasyon, Oran, Ortalama, Birim Ağırlık, 2D/3D, FOS", Icons.Default.Calculate, "Ortak Hesap", KaplanDashboardAccentSecondary),
            ModuleItem("diagrams", "Teknik Çizim ve Diyagramlar", "Fe-C, σ-ε, Geometri, Ölçülendirme, Kesit & Sonuç Grafikleri", Icons.Default.Category, "Grafikler", KaplanOrangeGlow),
            ModuleItem("unit_converter", "Birim Dönüşüm Merkezi", "SI & Endüstriyel Birimler, Sıcaklık, Tork, Basınç, Debi", Icons.Default.SwapHoriz, "Birimler", KaplanDashboardAccentSecondary),
            ModuleItem("heat", "Sıcaklık ve Isı", "Q=mcΔT, Isıl Genleşme, İletim", Icons.Default.LocalFireDepartment, "Termal", KaplanDashboardAccentPrimary),
            ModuleItem("assistant", "KAPLAN AI Mühendislik Asistanı", "Teknik Soru-Cevap & Formül Rehberi", Icons.Default.Psychology, "Yapay Zeka", KaplanDashboardAccentPrimary),
            ModuleItem("part_recognition", "Fotoğraftan Mekanik Parça Tanıma", "Görsel Parça Analizi & Katalog Eşleştirme", Icons.Default.CenterFocusStrong, "Görsel AI", KaplanDashboardAccentSecondary),
            ModuleItem("pdf_drawing_ai", "Teknik PDF ve Çizim Analizi", "Teknik Resim, Ölçü & Belge Okuma (OCR + AI)", Icons.Default.Description, "Belge AI", KaplanDashboardAccentSecondary),
            ModuleItem("history", "Hesaplama Geçmişi", "Kayıtlı Raporlar & PDF Çıktıları", Icons.Default.History, "Geçmiş", KaplanSuccessGreen),
            ModuleItem("shared_formula_audit_pack", "Proje Klasörleri & Çoklu PDF", "Çok Disiplinli Rapor Birleştirme & Formül Denetimi", Icons.Default.PictureAsPdf, "Rapor Paketi", KaplanDashboardAccentSecondary),
            ModuleItem("notes", "Not Defterim", "Kişisel notlarınızı oluşturun, düzenleyin ve saklayın.", Icons.Default.EditNote, "Notlar", KaplanWarningAmber),
            ModuleItem("elec_fundamentals", "Elektriksel Temel Hesaplamalar", "Ohm Kanunu (V, I, R), Aktif Güç ve Enerji", Icons.Default.ElectricMeter, "Elektrik", KaplanDashboardAccentSecondary),
            ModuleItem("elec_cable_sizing", "Kablo Kesiti Hesaplama", "Cu/Al, 1~/3~, Döşeme, kT·kG & ΔU Kontrolü", Icons.Default.ElectricMeter, "Kablo IEC", KaplanDashboardAccentSecondary),
            ModuleItem("elec_voltage_drop", "Gerilim Düşümü Hesaplama", "Tek Faz / Üç Faz ΔU, %ΔU & Yük Ucu Gerilimi", Icons.Default.ElectricMeter, "Gerilim Düşümü", KaplanDashboardAccentSecondary),
            ModuleItem("elec_motor", "Elektrik Motoru Hesaplama", "1~/3~ Motor Akımı, Tork, Kayma & Verim", Icons.Default.ElectricMeter, "Motor IEC", KaplanDashboardAccentSecondary),
            ModuleItem("elec_three_phase", "Üç Fazlı Sistem Hesaplama", "Yıldız/Üçgen U_L, U_ph, P, Q, S & cosφ", Icons.Default.ElectricMeter, "3 Faz AC", KaplanDashboardAccentSecondary),
            ModuleItem("elec_transformer", "Transformatör Hesaplama", "U1/U2 Oranı, Akımlar, P0/Pcu Verim & uk%", Icons.Default.ElectricMeter, "Trafo IEC", KaplanDashboardAccentSecondary),
            ModuleItem("elec_breaker_selection", "Sigorta ve Şalter Seçimi", "Ib≤In≤Iz Kablo Koruması & Icu≥Ik Kontrolü", Icons.Default.ElectricMeter, "Koruma IEC", KaplanDashboardAccentSecondary),
            ModuleItem("elec_power_factor", "Güç Faktörü ve Kompanzasyon", "cosφ1 → cosφ2 Kondansatör kVAr & C (μF)", Icons.Default.ElectricMeter, "Kompanzasyon", KaplanDashboardAccentSecondary),
            ModuleItem("elec_power_energy", "Elektriksel Güç ve Enerji", "DC / 1~ / 3~ kW, kVA, kWh & Tarife", Icons.Default.ElectricMeter, "Enerji", KaplanDashboardAccentSecondary),
            ModuleItem("elec_resistor_circuit", "Direnç ve Devre Hesaplama", "Seri/Paralel Direnç, Bölücü & İletken R", Icons.Default.ElectricMeter, "Devre", KaplanDashboardAccentSecondary),
            ModuleItem("auto_plc_io", "PLC Giriş / Çıkış Hesaplama", "DI/DO/AI/AO, Yedek Oranı & Modül Kapasite Özeti", Icons.Default.Speed, "Otomasyon", KaplanDashboardAccentSecondary),
            ModuleItem("auto_4_20_ma", "4-20 mA Sinyal Hesaplama", "Akım ↔ Fiziksel Değer, %, Döngü R & NAMUR NE 43", Icons.Default.Speed, "4-20 mA", KaplanDashboardAccentSecondary),
            ModuleItem("auto_0_10_v", "0-10 V Sinyal Hesaplama", "Gerilim ↔ Fiziksel Değer, % & 0..27648 / 12-bit", Icons.Default.Speed, "0-10 V", KaplanDashboardAccentSecondary),
            ModuleItem("auto_pid_control", "PID Kontrol Hesaplama", "Ayrık P/I/D Çıkışı & 5 Adım Matematiksel Simülasyon", Icons.Default.Speed, "PID", KaplanDashboardAccentSecondary),
            ModuleItem("auto_sensor_scaling", "Sensör Ölçeklendirme", "PNP/NPN Bağlantı + Nyquist & Analog ADC Ölçekleme", Icons.Default.Speed, "Sensör", KaplanDashboardAccentSecondary),
            ModuleItem("auto_motor_drive", "Motor Sürücü (VFD) Hesaplama", "Yük Rejimi, Derating, V/f & Katalog Seçim Desteği", Icons.Default.Speed, "VFD Sürücü", KaplanDashboardAccentSecondary),
            ModuleItem("auto_encoder_rpm", "Encoder ve Devir Hesaplama", "PPR, RPM ↔ Hz, 1×/2×/4× Kuadratür & Lineer Hız", Icons.Default.Speed, "Encoder", KaplanDashboardAccentSecondary),
            ModuleItem("auto_relay_contactor", "Röle ve Kontaktör Seçim Yardımcısı", "IEC AC-1/AC-3/AC-15/DC-13 Kademe & Ark Koruması", Icons.Default.Speed, "Kontaktör", KaplanDashboardAccentSecondary),
            ModuleItem("auto_industrial_comm", "Endüstriyel Haberleşme Araçları", "Modbus RTU CRC-16, TCP, RS-485, PROFINET & CIP", Icons.Default.Speed, "Haberleşme", KaplanDashboardAccentSecondary),
            ModuleItem("auto_timing", "Otomasyon Zamanlama Hesaplama", "En Kötü PLC Tepkisi, Konveyör Penceresi & TON/TOF", Icons.Default.Speed, "Zamanlama", KaplanDashboardAccentSecondary),
            ModuleItem("mfg_machining_cutting", "CNC ve Talaşlı İmalat Hesaplama", "Torna & Freze Vc, RPM, Vf, fz, ap/ae, MRR & Süre", Icons.Default.Build, "İmalat CNC", KaplanDashboardAccentPrimary),
            ModuleItem("mfg_cutting_tools", "Kesici Takım ve Takım Seçimi", "Matkap Vc, Freze, ISO 1832 Uç, Kaplama & Taylor Ömrü", Icons.Default.Build, "Kesici Takım", KaplanDashboardAccentPrimary),
            ModuleItem("mfg_sheet_bending", "Sac İşleme ve Büküm Hesaplama", "DIN 6935 Açınım (BA/BD), K-Faktörü, V-Kalıp & Tonaj", Icons.Default.Build, "Sac & Abkant", KaplanDashboardAccentPrimary),
            ModuleItem("mfg_welding_strength", "Kaynak Mühendisliği", "Kaynak Metrajı, Boğaz a, Dolgu/Gaz, Maliyet & EN 1993-1-8", Icons.Default.Build, "Kaynak", KaplanDashboardAccentPrimary),
            ModuleItem("mfg_production_cost", "Üretim ve Maliyet Hesaplama", "Setup+Çevrim, Fire, Birim/Seri Maliyet & Kapasite", Icons.Default.Build, "Üretim Maliyet", KaplanDashboardAccentPrimary),
            ModuleItem("maint_oee_mtbf", "Güvenilirlik & OEE Analizi", "MTBF, MTTR, MTTF, Kullanılabilirlik, Weibull & Vardiya OEE", Icons.Default.Verified, "Güvenilirlik", KaplanDashboardAccentSecondary),
            ModuleItem("maint_vibration_iso10816", "Kestirimci Bakım & Titreşim", "ISO 10816 RMS, Crest Factor, BPFO/BPFI/BSF/FTF, FFT & Yağ", Icons.Default.Verified, "Kestirimci", KaplanDashboardAccentSecondary),
            ModuleItem("maint_lubrication_equipment", "Yağlama & Ekipman Takibi", "Gres Miktarı, Yağlama Aralığı, Ekipman Kimlik & Yedek Parça", Icons.Default.Verified, "Yağlama", KaplanDashboardAccentSecondary),
            ModuleItem("maint_planning_calendar", "Bakım Planlama & Takvim", "Günlük/Haftalık/Aylık/Yıllık Plan, Kontrol Listesi & Hatırlatma", Icons.Default.Verified, "Bakım Planı", KaplanDashboardAccentSecondary),
            ModuleItem("maint_reports_workorders", "Bakım Raporları & İş Emirleri", "Arıza Raporu, İş Emri, Ekipman Geçmişi & Toplu PDF Çıktıları", Icons.Default.Verified, "İş Emri", KaplanDashboardAccentSecondary),
            ModuleItem("civil_beam_column_statics", "Statik ve Mukavemet Hesaplamaları", "Kiriş Mesnet, Kesme (V), Moment (M), Sehim, I, W & Gerilme", Icons.Default.Layers, "İnşaat Statik", KaplanOrangeGlow),
            ModuleItem("civil_concrete_rebar", "Betonarme Hesaplamaları", "TS 500 & TBDY 2018 Kiriş, Kolon, Döşeme, Donatı & Tonaj", Icons.Default.Layers, "Betonarme", KaplanOrangeGlow),
            ModuleItem("civil_steel_profile", "Çelik Konstrüksiyon Hesaplama", "IPE/HEA/HEB/UPN Katalog, EC3 Burkulma, Bulon & Kaynak", Icons.Default.Layers, "Çelik Yapı", KaplanOrangeGlow),
            ModuleItem("civil_foundation_soil", "Temel ve Zemin Hesaplamaları", "Tekil/Sürekli Temel, Taban Basıncı, Kazı/Dolgu & Etüt Kilidi", Icons.Default.Layers, "Temel/Zemin", KaplanOrangeGlow),
            ModuleItem("civil_materials_quantity", "Yapı Malzemesi ve Metraj", "Beton, Kalıp, Donatı, Duvar, Sıva, Boya, Şap, Fire & Maliyet", Icons.Default.Layers, "Metraj", KaplanOrangeGlow)
        )
    }

    // Sync pre-existing legacy favorites and collect unified favorites list
    LaunchedEffect(favoriteRepository) {
        favoriteRepository?.syncLegacyFavoritesSafe()
    }
    val allFavorites by remember(favoriteRepository) {
        favoriteRepository?.allFavorites ?: flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    // Calculations State from DB
    val recentCalculations by repository.allCalculations.collectAsState(initial = emptyList())
    val layoutInfo = LocalKaplanLayoutInfo.current

    val openFavoriteHandler: (FavoriteEntity) -> Unit = { fav ->
        if (onOpenFavorite != null) {
            onOpenFavorite(fav)
        } else {
            onNavigate(mapFavoriteToRoute(fav))
        }
    }

    val removeFavoriteHandler: (FavoriteEntity) -> Unit = { fav ->
        coroutineScope.launch {
            val repo = favoriteRepository
            if (repo != null) {
                repo.removeFavorite(fav).onFailure {
                    Toast.makeText(
                        context,
                        "Favori kaldırılamadı: ${it.localizedMessage ?: "Veritabanı hatası"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } else if (fav.sourceCalculationId != null) {
                repository.setFavorite(fav.sourceCalculationId, false)
            }
        }
    }

    val deleteCalculationHandler: (CalculationEntity) -> Unit = { calc ->
        coroutineScope.launch {
            repository.delete(calc.id)
        }
    }

    KaplanCarbonBackdrop(
        modifier = modifier.fillMaxSize()
    ) {
        if (!embedNavigationChrome) {
            HomeTabContentHost(
                selectedTab = activeTab,
                allTools = allTools,
                recentCalculations = recentCalculations,
                allFavorites = allFavorites,
                membershipState = membershipState,
                noteRepository = noteRepository,
                context = context,
                onNavigate = onNavigate,
                onOpenDrawer = onOpenDrawer,
                onOpenNotifications = { showNotificationDialog = true },
                onOpenSettings = { updateTab(4) },
                onOpenFavoritesTab = { updateTab(2) },
                onOpenNotes = { updateTab(5) },
                onBackToHomeTab = { updateTab(0) },
                onOpenFavorite = openFavoriteHandler,
                onRemoveFavorite = removeFavoriteHandler,
                onDeleteCalculation = deleteCalculationHandler,
                onPreviewPdfReport = onPreviewPdfReport
            )
        } else if (layoutInfo.useNavigationRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                KaplanNavigationRail(
                    selectedTab = activeTab,
                    onTabSelected = updateTab
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    HomeTabContentHost(
                        selectedTab = activeTab,
                        allTools = allTools,
                        recentCalculations = recentCalculations,
                        allFavorites = allFavorites,
                        membershipState = membershipState,
                        noteRepository = noteRepository,
                        context = context,
                        onNavigate = onNavigate,
                        onOpenDrawer = onOpenDrawer,
                        onOpenNotifications = { showNotificationDialog = true },
                        onOpenSettings = { updateTab(4) },
                        onOpenFavoritesTab = { updateTab(2) },
                        onOpenNotes = { updateTab(5) },
                        onBackToHomeTab = { updateTab(0) },
                        onOpenFavorite = openFavoriteHandler,
                        onRemoveFavorite = removeFavoriteHandler,
                        onDeleteCalculation = deleteCalculationHandler,
                        onPreviewPdfReport = onPreviewPdfReport
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    HomeTabContentHost(
                        selectedTab = activeTab,
                        allTools = allTools,
                        recentCalculations = recentCalculations,
                        allFavorites = allFavorites,
                        membershipState = membershipState,
                        noteRepository = noteRepository,
                        context = context,
                        onNavigate = onNavigate,
                        onOpenDrawer = onOpenDrawer,
                        onOpenNotifications = { showNotificationDialog = true },
                        onOpenSettings = { updateTab(4) },
                        onOpenFavoritesTab = { updateTab(2) },
                        onOpenNotes = { updateTab(5) },
                        onBackToHomeTab = { updateTab(0) },
                        onOpenFavorite = openFavoriteHandler,
                        onRemoveFavorite = removeFavoriteHandler,
                        onDeleteCalculation = deleteCalculationHandler,
                        onPreviewPdfReport = onPreviewPdfReport
                    )
                }

                // 6-Tab Adaptive Bottom Navigation Bar
                KaplanBottomNavigationBar(
                    selectedTab = activeTab,
                    onTabSelected = updateTab
                )
            }
        }

        // Notification Modal Dialog
        if (showNotificationDialog) {
            NotificationDialog(
                dueMaintenanceReminders = dueMaintenanceReminders,
                onDismiss = { showNotificationDialog = false }
            )
        }
    }
}

@Composable
private fun HomeTabContentHost(
    selectedTab: Int,
    allTools: List<ModuleItem>,
    recentCalculations: List<CalculationEntity>,
    allFavorites: List<FavoriteEntity>,
    membershipState: MembershipUiState,
    noteRepository: NoteRepository?,
    context: Context,
    onNavigate: (String) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFavoritesTab: () -> Unit,
    onOpenNotes: () -> Unit,
    onBackToHomeTab: () -> Unit,
    onOpenFavorite: (FavoriteEntity) -> Unit,
    onRemoveFavorite: (FavoriteEntity) -> Unit,
    onDeleteCalculation: (CalculationEntity) -> Unit,
    onPreviewPdfReport: ((CalculationEntity?) -> Unit)? = null
) {
    when (selectedTab) {
        0 -> DashboardHomeTab(
            allTools = allTools,
            membershipState = membershipState,
            onNavigate = onNavigate,
            onOpenDrawer = onOpenDrawer,
            onOpenNotifications = onOpenNotifications,
            onOpenSettings = onOpenSettings,
            onOpenFavoritesTab = onOpenFavoritesTab
        )
        1 -> AllToolsTab(
            allTools = allTools,
            favorites = allFavorites,
            recentCalculations = recentCalculations,
            membershipState = membershipState,
            onNavigate = onNavigate,
            onBackClick = onBackToHomeTab,
            onNotificationClick = onOpenNotifications
        )
        2 -> FavoritesTab(
            favorites = allFavorites,
            onOpenFavorite = onOpenFavorite,
            onRemoveFavorite = onRemoveFavorite
        )
        3 -> ReportsTab(
            calculations = recentCalculations,
            context = context,
            membershipState = membershipState,
            onNavigate = onNavigate,
            onDelete = onDeleteCalculation,
            onPreviewPdfReport = onPreviewPdfReport
        )
        4 -> SettingsTab(
            context = context,
            membershipState = membershipState,
            onNavigate = onNavigate
        )
        5 -> {
            if (noteRepository != null) {
                NotesScreen(
                    noteRepository = noteRepository,
                    onNavigateBack = onBackToHomeTab
                )
            } else {
                DashboardHomeTab(
                    allTools = allTools,
                    membershipState = membershipState,
                    onNavigate = onNavigate,
                    onOpenDrawer = onOpenDrawer,
                    onOpenNotifications = onOpenNotifications,
                    onOpenSettings = onOpenSettings,
                    onOpenFavoritesTab = onOpenFavoritesTab
                )
            }
        }
    }
}

// ======================================================================================
// TAB 0: ANA SAYFA (DASHBOARD – YALNIZCA MÜHENDİSLİK KATEGORİLERİ)
// ======================================================================================

@Composable
fun DashboardHomeTab(
    allTools: List<ModuleItem>,
    membershipState: MembershipUiState = MembershipUiState(),
    onNavigate: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDrawer: () -> Unit = {},
    onOpenFavoritesTab: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredTools = remember(searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else allTools.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                    it.subtitle.contains(searchQuery, ignoreCase = true) ||
                    it.tag.contains(searchQuery, ignoreCase = true)
        }
    }

    val layoutInfo = LocalKaplanLayoutInfo.current
    val hPad = layoutInfo.horizontalPadding
    val isCompactLandscape = layoutInfo.isLandscape && layoutInfo.availableHeight < 480.dp
    val homeGridColumns = when {
        layoutInfo.isLargeFont && layoutInfo.isNarrowPhone -> 1
        layoutInfo.isUltraNarrowPhone || layoutInfo.isLargeFont -> 2
        else -> 3
    }
    val disciplines = remember { PlatformModuleRegistry.disciplinesOrdered() }
    val disciplineRows = remember(disciplines, homeGridColumns) {
        disciplines.chunked(homeGridColumns)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060709))
    ) {
        // 1. Full-screen industrial riveted steel armor + carbon-fiber weave backdrop (vivid metallic finish)
        Image(
            painter = painterResource(id = R.drawable.img_home_industrial_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = remember {
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.16f) })
            },
            modifier = Modifier
                .matchParentSize()
                .testTag("home_industrial_background")
        )
        // Subtle fine carbon-fiber cross-weave texture overlay
        Canvas(modifier = Modifier.matchParentSize()) {
            val gap = 12.dp.toPx()
            val weaveLine = Color.White.copy(alpha = 0.028f)
            var x = -size.height
            while (x < size.width + size.height) {
                drawLine(
                    color = weaveLine,
                    start = Offset(x, 0f),
                    end = Offset(x + size.height * 0.55f, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                x += gap
            }
        }
        // Readability & contrast vignette: keeps top riveted steel armor + orange seams luminous while deepening lower obsidian backdrop
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xFF040506).copy(alpha = 0.08f),
                        0.24f to Color(0xFF060709).copy(alpha = 0.18f),
                        0.40f to Color(0xFF060709).copy(alpha = 0.58f),
                        1.0f to Color(0xFF050608).copy(alpha = 0.78f)
                    )
                )
        )

        if (searchQuery.isNotBlank()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("dashboard_home_lazy_column"),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    DashboardTopHeader(
                        onNotificationClick = onOpenNotifications,
                        onSettingsClick = onOpenSettings,
                        onOpenDrawer = onOpenDrawer,
                        compactMode = true,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        onEngineeringSymbolNavigate = onNavigate
                    )
                }
                item {
                    Column(
                        modifier = Modifier
                            .kaplanCenteredContent(layoutInfo.wideContentMaxWidth)
                            .padding(horizontal = hPad)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Arama Sonuçları (${filteredTools.size})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = "Aramayı Kapat", color = KaplanDashboardAccentPrimary, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, modifier = Modifier.clickable { searchQuery = "" })
                        }
                    }
                }
                if (filteredTools.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = KaplanDashboardCard),
                            border = BorderStroke(1.dp, KaplanDashboardCardBorder),
                            modifier = Modifier.kaplanCenteredContent(layoutInfo.wideContentMaxWidth).padding(horizontal = hPad)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Search, contentDescription = null, tint = KaplanDashboardSubtitle, modifier = Modifier.size(32.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(text = "'$searchQuery' ile eşleşen araç bulunamadı.", color = KaplanDashboardSubtitle, fontSize = 12.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                } else {
                    responsiveGridItems(
                        items = filteredTools,
                        columns = layoutInfo.cardGridColumns,
                        key = { it.route }
                    ) { tool ->
                        Box(modifier = Modifier.padding(horizontal = hPad)) {
                            SearchResultToolCard(
                                tool = tool,
                                accessBadge = FreeAccessRegistry.resolveAccessBadge(
                                    moduleKey = tool.route,
                                    isSuspended = membershipState.isSuspended,
                                    aiServiceEnabled = membershipState.aiCapacityConfig.aiServiceEnabled
                                ),
                                onClick = { onNavigate(tool.route) }
                            )
                        }
                    }
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val availH = maxHeight
                val isSingleScreenFit = availH >= 640.dp && homeGridColumns == 3
                val compactHero = availH < 750.dp
                val headerLogoSize = when {
                    isCompactLandscape -> 56.dp
                    availH < 680.dp -> 74.dp
                    availH < 750.dp -> 80.dp
                    availH < 820.dp -> 86.dp
                    else -> 92.dp
                }
                val computedCardHeight = if (isSingleScreenFit) {
                    // Header (~headerLogoSize + 165dp) + QuickTools (78dp) + Banner (48dp) + Gaps (17dp)
                    val nonGridHeight = headerLogoSize + 308.dp
                    ((availH - nonGridHeight) / 3f).coerceIn(88.dp, 122.dp)
                } else {
                    108.dp
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (!isSingleScreenFit) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                        .testTag("dashboard_home_lazy_column")
                        .padding(bottom = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = if (isSingleScreenFit) Arrangement.SpaceBetween else Arrangement.spacedBy(6.dp)
                ) {
                    DashboardTopHeader(
                        onNotificationClick = onOpenNotifications,
                        onSettingsClick = onOpenSettings,
                        onOpenDrawer = onOpenDrawer,
                        compactMode = compactHero,
                        heroSizeOverride = headerLogoSize,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        onEngineeringSymbolNavigate = onNavigate
                    )

                    // 9 Engineering Category Cards (3x3)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad)
                            .testTag("platform_9_disciplines_section"),
                        verticalArrangement = Arrangement.spacedBy(if (compactHero) 4.dp else 5.dp)
                    ) {
                        disciplineRows.forEach { rowItems ->
                            DisciplinePlatformGridRow(
                                rowItems = rowItems,
                                columns = homeGridColumns,
                                horizontalPadding = 0.dp,
                                maxWidth = layoutInfo.wideContentMaxWidth,
                                cardHeight = computedCardHeight,
                                membershipState = membershipState,
                                onDisciplineClick = { discipline ->
                                    onNavigate("discipline:${discipline.id}")
                                }
                            )
                        }
                    }

                    // Embossed Steel Quick Tools Panel
                    QuickToolsSection(
                        horizontalPadding = hPad,
                        maxWidth = layoutInfo.wideContentMaxWidth,
                        onNavigate = onNavigate,
                        onOpenFavoritesTab = onOpenFavoritesTab
                    )

                    // Glowing Emerald Free Access Banner
                    val bannerAccent = if (membershipState.isSuspended) KaplanErrorRed else Color(0xFF22E666)
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B0E0C)),
                        border = BorderStroke(1.4.dp, bannerAccent.copy(alpha = 0.88f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                        modifier = Modifier
                            .kaplanCenteredContent(layoutInfo.wideContentMaxWidth)
                            .padding(horizontal = hPad)
                            .fillMaxWidth()
                            .clickable { onNavigate("membership") }
                            .testTag("dashboard_membership_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            bannerAccent.copy(alpha = 0.22f),
                                            Color(0xFF0D110E).copy(alpha = 0.96f),
                                            bannerAccent.copy(alpha = 0.15f)
                                        )
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (membershipState.isSuspended) Icons.Default.WarningAmber else Icons.Default.LockOpen,
                                    contentDescription = null,
                                    tint = bannerAccent,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "ÜCRETSİZ TAM ERİŞİM  •  Tüm Modüller Açık",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.2.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Hesap oluşturmak / Google ile giriş için dokunun",
                                        color = Color(0xFFA7D9BE),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = KaplanOrangePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ======================================================================================
// TOP BAR & HERO LOGO: HAMBURGER + SEFIKKING + FULL APPROVED KAPLAN MEKANİK PRO LOGO
// ======================================================================================

@Composable
fun DashboardTopHeader(
    onNotificationClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit = {},
    compactMode: Boolean = false,
    heroSizeOverride: Dp? = null,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    onEngineeringSymbolNavigate: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val layoutInfo = LocalKaplanLayoutInfo.current
    val isCompactLandscape = layoutInfo.isLandscape && layoutInfo.availableHeight < 480.dp
    val heroLogoSize = heroSizeOverride ?: when {
        isCompactLandscape -> 56.dp
        compactMode -> 80.dp
        layoutInfo.isUltraNarrowPhone -> 72.dp
        layoutInfo.isNarrowPhone -> 82.dp
        layoutInfo.isExpanded || layoutInfo.isMedium -> 102.dp
        else -> 90.dp
    }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                onSearchQueryChange(spoken)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        // Dedicated metallic riveted armor + carbon-fiber header texture asset
        Image(
            painter = painterResource(id = R.drawable.img_header_metallic_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .testTag("header_metallic_background")
        )

        // Subtle center contrast shield + seamless bottom fade into lower category grid
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xFF040506).copy(alpha = 0.16f),
                        0.55f to Color(0xFF060709).copy(alpha = 0.28f),
                        0.88f to Color(0xFF060709).copy(alpha = 0.70f),
                        1.0f to Color(0xFF07080A).copy(alpha = 0.94f)
                    )
                )
        )

        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(
                    horizontal = layoutInfo.horizontalPadding,
                    vertical = if (isCompactLandscape || compactMode) 2.dp else 4.dp
                )
                .kaplanCenteredContent(layoutInfo.wideContentMaxWidth)
                .fillMaxWidth()
        ) {
            // Hero Stack: 1. Tiger+Gear -> 2. KAPLAN + MEKANİK PRO (angled brackets) -> 3. Subtitle -> 4. Clickable 6-Icon Strip -> 5. Metallic/Orange Search Bar
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFF8C00).copy(alpha = 0.30f),
                                    Color(0xFFFFAA33).copy(alpha = 0.12f),
                                    Color.Transparent
                                )
                            )
                        )
                ) {
                    KaplanGearKLogo(size = heroLogoSize)
                }

                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier.offset(y = (-6).dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val primarySize = when {
                            isCompactLandscape -> 21.sp
                            compactMode -> 25.5.sp
                            layoutInfo.isUltraNarrowPhone -> 23.sp
                            layoutInfo.isNarrowPhone -> 26.sp
                            else -> 28.sp
                        }
                        val secondarySize = when {
                            isCompactLandscape -> 10.sp
                            compactMode -> 11.8.sp
                            layoutInfo.isUltraNarrowPhone -> 11.sp
                            layoutInfo.isNarrowPhone -> 12.sp
                            else -> 13.sp
                        }
                        Text(
                            text = "KAPLAN",
                            style = TextStyle(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFFFFFFFF),
                                        Color(0xFFE5E7EB),
                                        Color(0xFF9CA3AF)
                                    )
                                ),
                                fontWeight = FontWeight.Black,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                fontSize = primarySize,
                                lineHeight = primarySize * 0.92f,
                                letterSpacing = 1.8.sp,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.92f),
                                    offset = Offset(0f, 3f),
                                    blurRadius = 8f
                                )
                            )
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.offset(y = (-1).dp)
                        ) {
                            HeaderCornerBracket(isLeft = true)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "MEKANİK PRO",
                                style = TextStyle(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFFFFDC7A),
                                            KaplanOrangePrimary,
                                            Color(0xFFE65C00)
                                        )
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    fontSize = secondarySize,
                                    lineHeight = secondarySize * 1.0f,
                                    letterSpacing = 1.1.sp,
                                    shadow = Shadow(
                                        color = Color(0xFFFF7A00).copy(alpha = 0.45f),
                                        offset = Offset(0f, 1.5f),
                                        blurRadius = 6f
                                    )
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            HeaderCornerBracket(isLeft = false)
                        }
                        // Horizontal amber glow flare beneath MEKANİK PRO
                        Box(
                            modifier = Modifier
                                .width(220.dp)
                                .height(3.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color(0xFFFF8C00).copy(alpha = 0.72f),
                                            Color(0xFFFFD56B),
                                            Color(0xFFFF8C00).copy(alpha = 0.72f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }
                }

                Text(
                    text = "Çok Disiplinli Mühendislik Hesaplama ve Tasarım Platformu",
                    color = Color(0xFFF3F4F6),
                    style = TextStyle(
                        fontSize = when {
                            layoutInfo.isUltraNarrowPhone -> 8.4.sp
                            compactMode -> 9.2.sp
                            else -> 9.8.sp
                        },
                        fontWeight = FontWeight.Medium,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.95f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 6f
                        )
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = if (layoutInfo.isUltraNarrowPhone) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .offset(y = (-2).dp)
                        .padding(horizontal = 8.dp)
                )

                EngineeringSymbolsStrip(
                    compactMode = compactMode || isCompactLandscape,
                    onSymbolNavigate = onEngineeringSymbolNavigate
                )

                Spacer(modifier = Modifier.height(if (compactMode || isCompactLandscape) 5.dp else 7.dp))

                // Integrated Carbon & Orange-Metallic Search Bar matching the approved home design
                HeaderSearchBar(
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    compactMode = compactMode || isCompactLandscape,
                    onVoiceClick = {
                        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                            putExtra(
                                RecognizerIntent.EXTRA_PROMPT,
                                "Aramak istediğiniz hesaplama veya aracı söyleyin"
                            )
                        }
                        try {
                            voiceSearchLauncher.launch(speechIntent)
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(
                                context,
                                "Bu cihazda sesli arama servisi bulunamadı",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }

                // Top Utility Bar: Dark Circular Metal-Rimmed Hamburger (left) & Notification Bell (right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("btn_open_drawer")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0B0C0F).copy(alpha = 0.90f))
                            .border(1.dp, KaplanMetallicSilver.copy(alpha = 0.32f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Yan Menüyü Aç",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Box(contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = onNotificationClick,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("btn_top_notifications")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0B0C0F).copy(alpha = 0.90f))
                                .border(1.dp, KaplanMetallicSilver.copy(alpha = 0.32f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsNone,
                                contentDescription = "Bildirimler",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 5.dp, end = 5.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(KaplanOrangePrimary)
                            .border(1.2.dp, Color(0xFF0B0C0F), CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderCornerBracket(isLeft: Boolean) {
    Canvas(modifier = Modifier.size(width = 22.dp, height = 8.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            if (isLeft) {
                moveTo(0f, h)
                lineTo(w * 0.28f, h * 0.18f)
                lineTo(w, h * 0.18f)
            } else {
                moveTo(0f, h * 0.18f)
                lineTo(w * 0.72f, h * 0.18f)
                lineTo(w, h)
            }
        }
        drawPath(
            path = path,
            color = Color(0xFFFF8A00),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun HeaderSearchBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    compactMode: Boolean,
    onVoiceClick: () -> Unit
) {
    val barHeight = if (compactMode) 37.dp else 40.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        KaplanOrangePrimary.copy(alpha = 0.14f),
                        Color.Transparent
                    )
                )
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF17191F).copy(alpha = 0.96f),
                            Color(0xFF0B0C0F).copy(alpha = 0.98f)
                        )
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF525866),
                            Color(0xFFD4D8DF),
                            KaplanOrangePrimary,
                            Color(0xFFD4D8DF),
                            Color(0xFF525866)
                        )
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(horizontal = 13.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Ara",
                    tint = Color(0xFFFF8A00),
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Hesaplama, araç, standart veya konu ara...",
                            color = Color(0xFF9CA3AF),
                            fontSize = 11.8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Color.White,
                            fontSize = 12.2.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(KaplanOrangePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_engineering_tools_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable { onSearchQueryChange("") }
                            .testTag("btn_clear_home_search"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Aramayı Temizle",
                            tint = Color(0xFFD4D8DF),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable { onVoiceClick() }
                        .testTag("btn_voice_search"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Sesli Arama",
                        tint = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private enum class HeaderEngineeringSymbolKind {
    GEAR,
    COMPASS,
    BEARING,
    AI_CHIP,
    HARDHAT,
    RULER
}

private data class HeaderEngineeringSymbolSpec(
    val id: String,
    val label: String,
    val route: String,
    val kind: HeaderEngineeringSymbolKind
)

@Composable
private fun EngineeringSymbolsStrip(
    compactMode: Boolean = false,
    onSymbolNavigate: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val symbols = remember {
        listOf(
            HeaderEngineeringSymbolSpec("mechanics", "Dişli ve Mekanik Araçlar", "discipline:mechanics", HeaderEngineeringSymbolKind.GEAR),
            HeaderEngineeringSymbolSpec("drafting", "Teknik Çizim ve Diyagramlar", "diagrams", HeaderEngineeringSymbolKind.COMPASS),
            HeaderEngineeringSymbolSpec("bearing", "Rulman Kataloğu", "bearing_catalog", HeaderEngineeringSymbolKind.BEARING),
            HeaderEngineeringSymbolSpec("ai", "KAPLAN AI Asistanı", "assistant", HeaderEngineeringSymbolKind.AI_CHIP),
            HeaderEngineeringSymbolSpec("engineer", "Bakım ve Güvenilirlik", "discipline:maintenance", HeaderEngineeringSymbolKind.HARDHAT),
            HeaderEngineeringSymbolSpec("ruler", "Birim Dönüştürücü", "unit_converter", HeaderEngineeringSymbolKind.RULER)
        )
    }
    val pillHeight = if (compactMode) 34.dp else 38.dp
    Column(
        modifier = modifier
            .widthIn(max = 334.dp)
            .fillMaxWidth(0.90f)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFF8C00).copy(alpha = 0.28f),
                        Color.Transparent
                    )
                )
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xFF0B0C0F),
            border = BorderStroke(
                1.7.dp,
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFE65C00),
                        Color(0xFFFF9800),
                        Color(0xFFFFD56B),
                        Color(0xFFFF9800),
                        Color(0xFFE65C00)
                    )
                )
            ),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(pillHeight)
                .testTag("engineering_symbols_strip")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1D2028),
                                Color(0xFF111317),
                                Color(0xFF0A0B0E),
                                Color(0xFFFF8A00).copy(alpha = 0.22f)
                            )
                        )
                    )
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                symbols.forEachIndexed { index, spec ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSymbolNavigate(spec.route) }
                            .semantics { contentDescription = spec.label }
                            .testTag("header_symbol_${spec.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        HeaderEngineeringSymbolGlyph(kind = spec.kind)
                    }
                    if (index < symbols.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(16.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color(0xFF9CA3AF).copy(alpha = 0.55f),
                                            Color(0xFFFFB74D).copy(alpha = 0.45f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .height(2.5.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFFFF8A00),
                            Color(0xFFFFDF80),
                            Color(0xFFFF8A00),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

@Composable
private fun HeaderEngineeringSymbolGlyph(kind: HeaderEngineeringSymbolKind) {
    val metallicTint = Color(0xFFE5E7EB)
    when (kind) {
        HeaderEngineeringSymbolKind.GEAR -> Icon(
            imageVector = Icons.Default.Settings,
            contentDescription = null,
            tint = metallicTint,
            modifier = Modifier.size(19.dp)
        )
        HeaderEngineeringSymbolKind.COMPASS -> Icon(
            imageVector = Icons.Default.Architecture,
            contentDescription = null,
            tint = metallicTint,
            modifier = Modifier.size(19.dp)
        )
        HeaderEngineeringSymbolKind.BEARING -> Canvas(modifier = Modifier.size(19.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension * 0.44f
            val innerR = size.minDimension * 0.21f
            val ballOrbitR = (outerR + innerR) / 2f
            drawCircle(
                color = metallicTint,
                radius = outerR,
                center = c,
                style = Stroke(width = 1.8.dp.toPx())
            )
            drawCircle(
                color = metallicTint,
                radius = innerR,
                center = c,
                style = Stroke(width = 1.6.dp.toPx())
            )
            val ballCount = 8
            for (i in 0 until ballCount) {
                val angle = (2.0 * PI * i) / ballCount
                val bx = c.x + (ballOrbitR * cos(angle)).toFloat()
                val by = c.y + (ballOrbitR * sin(angle)).toFloat()
                drawCircle(
                    color = metallicTint,
                    radius = 1.4.dp.toPx(),
                    center = Offset(bx, by)
                )
            }
        }
        HeaderEngineeringSymbolKind.AI_CHIP -> Box(
            modifier = Modifier.size(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = size.minDimension * 0.18f
                val boxSize = size.minDimension - pad * 2f
                drawRoundRect(
                    color = metallicTint,
                    topLeft = Offset(pad, pad),
                    size = Size(boxSize, boxSize),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    style = Stroke(width = 1.4.dp.toPx())
                )
                val pinOffsets = listOf(0.32f, 0.50f, 0.68f)
                pinOffsets.forEach { frac ->
                    val pos = size.minDimension * frac
                    drawLine(metallicTint, Offset(pos, 0f), Offset(pos, pad), strokeWidth = 1.3.dp.toPx())
                    drawLine(metallicTint, Offset(pos, size.height - pad), Offset(pos, size.height), strokeWidth = 1.3.dp.toPx())
                    drawLine(metallicTint, Offset(0f, pos), Offset(pad, pos), strokeWidth = 1.3.dp.toPx())
                    drawLine(metallicTint, Offset(size.width - pad, pos), Offset(size.width, pos), strokeWidth = 1.3.dp.toPx())
                }
            }
            Text(
                text = "AI",
                color = metallicTint,
                fontSize = 7.4.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 8.sp
            )
        }
        HeaderEngineeringSymbolKind.HARDHAT -> Icon(
            imageVector = Icons.Default.Engineering,
            contentDescription = null,
            tint = metallicTint,
            modifier = Modifier.size(19.dp)
        )
        HeaderEngineeringSymbolKind.RULER -> Icon(
            imageVector = Icons.Default.Straighten,
            contentDescription = null,
            tint = metallicTint,
            modifier = Modifier.size(19.dp)
        )
    }
}

/**
 * KaplanGearKLogo: Approved tiger head + steel gear emblem (1:1 square, uncropped).
 */
@Composable
fun KaplanGearKLogo(
    modifier: Modifier = Modifier,
    size: Dp = 90.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .aspectRatio(1f)
            .testTag("official_brand_emblem"),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_kaplan_emblem),
            contentDescription = "KAPLAN MEKANİK PRO Resmi Logosu",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickToolsSection(
    horizontalPadding: Dp,
    maxWidth: Dp,
    onNavigate: (String) -> Unit,
    onOpenFavoritesTab: () -> Unit
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val quickItems = remember {
        listOf(
            Triple("Birim\nDönüştürücü", Icons.Default.SwapHoriz, "unit_converter"),
            Triple("Malzeme\nKütüphanesi", Icons.Default.Layers, "materials"),
            Triple("Standartlar\n(ISO/DIN/TS)", Icons.Default.MenuBook, "standards"),
            Triple("Hesaplama\nGeçmişi", Icons.Default.History, "history"),
            Triple("Favoriler", Icons.Default.Favorite, "favorites_tab")
        )
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111317)),
        border = BorderStroke(1.4.dp, kaplanMetallicBorderBrush(1f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier
            .kaplanCenteredContent(maxWidth)
            .padding(horizontal = horizontalPadding)
            .fillMaxWidth()
            .testTag("quick_tools_section")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(kaplanEmbossedSteelGradient())
        ) {
            // Top bright metallic chrome + neon orange highlight bevel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                KaplanOrangePrimary.copy(alpha = 0.65f),
                                Color.White.copy(alpha = 0.72f),
                                KaplanOrangePrimary.copy(alpha = 0.55f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = Color(0xFFFFA500),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Hızlı Araçlar",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                    // Subtle embossed industrial rivet detail on top-right
                    Canvas(modifier = Modifier.size(7.dp)) {
                        drawCircle(color = Color(0xFF4B5563))
                        drawCircle(color = Color(0xFF1E2128), radius = size.minDimension * 0.32f)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (layoutInfo.isUltraNarrowPhone || layoutInfo.isLargeFont) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(quickItems, key = { it.third }) { (title, icon, route) ->
                            QuickToolTile(
                                title = title,
                                icon = icon,
                                route = route,
                                onClick = {
                                    if (route == "favorites_tab") onOpenFavoritesTab() else onNavigate(route)
                                },
                                modifier = Modifier.width(88.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        quickItems.forEach { (title, icon, route) ->
                            QuickToolTile(
                                title = title,
                                icon = icon,
                                route = route,
                                onClick = {
                                    if (route == "favorites_tab") onOpenFavoritesTab() else onNavigate(route)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToolTile(
    title: String,
    icon: ImageVector,
    route: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = when (route) {
        "favorites_tab" -> Color(0xFFFFA500)
        "standards", "materials" -> Color(0xFFF3F4F6)
        else -> Color(0xFFE5E7EB)
    }
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = Color(0xFF0A0B0E),
        border = BorderStroke(1.1.dp, kaplanBronzeMetallicBorderBrush(0.95f)),
        shadowElevation = 3.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .testTag("quick_tool_$route")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1A1D24),
                            Color(0xFF0C0D10),
                            Color(0xFFFF8A00).copy(alpha = 0.14f)
                        )
                    )
                )
                .padding(horizontal = 2.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title.replace("\n", " "),
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                color = Color(0xFFE5E7EB),
                fontSize = 7.7.sp,
                lineHeight = 9.sp,
                letterSpacing = (-0.2).sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// (Home categories unified in MultiDisciplinePlatformSection below)

// ======================================================================================
// RECENT CALCULATION ITEM CARD
// ======================================================================================

@Composable
fun RecentCalculationItemCard(
    calc: CalculationEntity,
    onReopen: () -> Unit
) {
    val dateStr = remember(calc.timestamp) {
        val sdf = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        sdf.format(Date(calc.timestamp))
    }

    KaplanMetallicCard(
        accentColor = KaplanDashboardAccentPrimary,
        cornerRadius = 13.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(KaplanDashboardAccentPrimary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = null,
                            tint = KaplanDashboardAccentPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = calc.title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            lineHeight = 18.sp
                        )
                        Text(
                            text = "$dateStr • ${calc.category}",
                            color = KaplanDashboardSubtitle,
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp
                        )
                    }
                }

                // Yeniden Aç Butonu
                OutlinedButton(
                    onClick = onReopen,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = KaplanDashboardAccentPrimary),
                    border = BorderStroke(1.dp, KaplanDashboardAccentPrimary.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInNew,
                        contentDescription = "Yeniden Aç",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Aç", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Sonuç Özeti
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0E1014))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = calc.resultSummary.ifBlank { calc.inputSummary },
                    color = Color(0xFFD1D5DB),
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

// Search Result Item Card
@Composable
fun SearchResultToolCard(
    tool: ModuleItem,
    accessBadge: String = "ÜCRETSİZ",
    onClick: () -> Unit
) {
    val badgeColor = when (accessBadge) {
        "ASKIDA" -> KaplanErrorRed
        "BAKIMDA" -> KaplanWarningAmber
        else -> KaplanSuccessGreen
    }
    val resolvedAccent = remember(tool.route, tool.accentColor) {
        PlatformModuleRegistry.findModule(tool.route)?.discipline?.accentColor ?: tool.accentColor
    }
    KaplanMetallicCard(
        accentColor = resolvedAccent,
        cornerRadius = 13.dp,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(resolvedAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tool.icon,
                    contentDescription = null,
                    tint = resolvedAccent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tool.title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tool.subtitle,
                    color = KaplanDashboardSubtitle,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF22252C))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = tool.tag,
                        color = resolvedAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = accessBadge,
                    color = badgeColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

// ======================================================================================
// TAB 1: ARAÇLAR (ALL TOOLS BROWSER)
// ======================================================================================

@Composable
fun AllToolsTab(
    allTools: List<ModuleItem>,
    favorites: List<FavoriteEntity> = emptyList(),
    recentCalculations: List<CalculationEntity> = emptyList(),
    membershipState: MembershipUiState = MembershipUiState(),
    onNavigate: (String) -> Unit,
    onBackClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {}
) {
    AllToolsContent(
        allTools = allTools,
        favorites = favorites,
        recentCalculations = recentCalculations,
        membershipState = membershipState,
        onNavigate = onNavigate,
        onBackClick = onBackClick,
        onNotificationClick = onNotificationClick
    )
}

// ======================================================================================
// TAB 2: FAVORİLER
// ======================================================================================

@Composable
fun FavoritesTab(
    favorites: List<FavoriteEntity>,
    onOpenFavorite: (FavoriteEntity) -> Unit,
    onRemoveFavorite: (FavoriteEntity) -> Unit,
    onNavigateBack: () -> Unit = {},
    onNavigateToRoute: ((String) -> Unit)? = null
) {
    FavoritesScreen(
        favorites = favorites,
        onOpenFavorite = onOpenFavorite,
        onRemoveFavorite = onRemoveFavorite,
        onNavigateBack = onNavigateBack,
        onNavigateToRoute = onNavigateToRoute,
        embedInTab = true
    )
}

// ======================================================================================
// TAB 3: RAPORLAR (PDF & HESAPLAMA GEÇMİŞİ)
// ======================================================================================

@Composable
fun ReportsTab(
    calculations: List<CalculationEntity>,
    context: Context,
    membershipState: MembershipUiState = MembershipUiState(),
    onNavigate: (String) -> Unit,
    onDelete: (CalculationEntity) -> Unit,
    onPreviewPdfReport: ((CalculationEntity?) -> Unit)? = null
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val latestCalc = calculations.firstOrNull()
    val dateFormatter = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }
    val previewTitle = latestCalc?.title ?: "Henüz Hesaplama Seçilmedi"
    val previewCategory = latestCalc?.category ?: "Hesaplama Geçmişi"
    val previewDate = if (latestCalc != null) dateFormatter.format(Date(latestCalc.timestamp)) else "—"
    val previewUserDisplay = if (membershipState.isSignedIn) {
        membershipState.profile?.displayName?.ifBlank { membershipState.authDisplayName }
            ?: membershipState.authDisplayName.ifBlank { "KAPLAN Üyesi" }
    } else {
        "Misafir Kullanıcı"
    }
    val previewResultLines = remember(latestCalc) {
        if (latestCalc != null && latestCalc.resultSummary.isNotBlank()) {
            latestCalc.resultSummary.split("|", "\n", "•").map { it.trim() }.filter { it.isNotBlank() }.take(4)
        } else {
            listOf(
                "Bilgi : Önizleme için bir hesaplama modülünde hesap yapın"
            )
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .kaplanCenteredContent(layoutInfo.wideContentMaxWidth)
                .fillMaxHeight()
                .statusBarsPadding()
                .padding(horizontal = layoutInfo.horizontalPadding, vertical = 14.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Rapor Önizleme",
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp
                        )
                    )
                    Text(
                        text = "Mühendislik Raporları & PDF Çıktıları (${calculations.size} Kayıt)",
                        color = KaplanOrangePrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // P13 A4 Report Preview Sheet Frame
            item {
                KaplanMetallicCard(
                    accentColor = KaplanOrangePrimary,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_a4_preview_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // A4 Paper Preview Sheet
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFAFAFA),
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.dp, Color(0xFFD4D8DF)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_kaplan_emblem),
                                        contentDescription = "KAPLAN MEKANİK PRO PDF Başlık Logosu",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "KAPLAN",
                                            color = Color(0xFF111317),
                                            fontWeight = FontWeight.Black,
                                            fontSize = 14.sp,
                                            letterSpacing = 0.8.sp
                                        )
                                        Text(
                                            text = "MEKANİK PRO",
                                            color = Color(0xFFE66000),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp,
                                            letterSpacing = 0.6.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = "Hesaplama Raporu",
                                    color = Color(0xFF111317),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.5.dp)
                                        .background(Color(0xFFFF8A00))
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                A4PreviewRow(label = "Hesap Adı", value = previewTitle)
                                A4PreviewRow(label = "Kategori", value = previewCategory)
                                A4PreviewRow(label = "Tarih", value = previewDate)
                                A4PreviewRow(label = "Kullanıcı", value = previewUserDisplay)

                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = Color(0xFFD1D5DB), thickness = 1.dp)
                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "Sonuçlar",
                                    color = Color(0xFF111317),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                previewResultLines.forEach { line ->
                                    val parts = line.split(":", limit = 2)
                                    if (parts.size == 2) {
                                        A4PreviewRow(label = parts[0].trim(), value = parts[1].trim(), emphasizeValue = true)
                                    } else {
                                        Text(
                                            text = line,
                                            color = Color(0xFF1F2937),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Action Buttons: PDF İndir (Brushed Metallic Charcoal) & Paylaş (Glossy Orange)
                        ResponsiveTwoColumnPair(
                            horizontalSpacing = 10.dp,
                            verticalSpacing = 10.dp,
                            first = { m ->
                                Button(
                                    onClick = {
                                        if (latestCalc == null) {
                                            Toast.makeText(context, "PDF oluşturmak için önce bir hesaplama yapın", Toast.LENGTH_SHORT).show()
                                        } else {
                                            val file = PdfReportGenerator.createPdfFile(
                                                context = context,
                                                calculationTitle = previewTitle,
                                                category = previewCategory,
                                                inputs = listOf(Pair("Giriş Parametreleri", latestCalc.inputSummary)),
                                                formulas = if (latestCalc.formulaUsed.isNotBlank()) listOf(latestCalc.formulaUsed) else emptyList(),
                                                steps = if (latestCalc.calculationSteps.isNotBlank()) latestCalc.calculationSteps.lines() else emptyList(),
                                                results = listOf(Pair("Sonuç Özeti", previewResultLines.joinToString("\n"))),
                                                technicalNotes = "KAPLAN MEKANİK PRO teknik hesaplama raporu ($previewUserDisplay)."
                                            )
                                            if (file != null) {
                                                Toast.makeText(context, "PDF oluşturuldu: ${file.name}", Toast.LENGTH_LONG).show()
                                            } else {
                                                Toast.makeText(context, "PDF oluşturulamadı.", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.1.dp, KaplanMetallicSilver.copy(alpha = 0.75f)),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF23262E),
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = m
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_report_pdf_download")
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("PDF İndir", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                }
                            },
                            second = { m ->
                                KaplanOrangeActionButton(
                                    text = "Paylaş",
                                    icon = Icons.Default.Share,
                                    onClick = {
                                        if (latestCalc == null) {
                                            Toast.makeText(context, "Paylaşmak için önce bir hesaplama yapın", Toast.LENGTH_SHORT).show()
                                        } else {
                                            PdfReportGenerator.generateAndShareReport(
                                                context = context,
                                                calculationTitle = previewTitle,
                                                category = previewCategory,
                                                inputs = listOf(Pair("Giriş Parametreleri", latestCalc.inputSummary)),
                                                formulas = if (latestCalc.formulaUsed.isNotBlank()) listOf(latestCalc.formulaUsed) else emptyList(),
                                                steps = if (latestCalc.calculationSteps.isNotBlank()) latestCalc.calculationSteps.lines() else emptyList(),
                                                results = listOf(Pair("Sonuç Özeti", previewResultLines.joinToString("\n"))),
                                                technicalNotes = "KAPLAN MEKANİK PRO teknik hesaplama raporu ($previewUserDisplay)."
                                            )
                                        }
                                    },
                                    modifier = m.testTag("btn_report_pdf_share")
                                )
                            }
                        )

                        OutlinedButton(
                            onClick = {
                                if (onPreviewPdfReport != null) {
                                    onPreviewPdfReport(latestCalc)
                                } else {
                                    onNavigate("pdf_report_preview")
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, KaplanOrangePrimary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = KaplanOrangePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 46.dp)
                                .testTag("btn_open_full_a4_preview")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tam A4 Rapor Önizleme Ekranını Aç", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (calculations.isEmpty()) {
                item {
                    KaplanMetallicCard(
                        accentColor = KaplanSteelBorder,
                        cornerRadius = 14.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = KaplanMetallicSilver,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Henüz Kayıtlı Hesaplama Raporu Yok",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Hesaplama yaptığınızda geçmiş kayıtlarınız burada listelenir ve tek dokunuşla PDF çıktısı alabilirsiniz.",
                                color = KaplanDashboardSubtitle,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                responsiveGridItems(
                    items = calculations,
                    columns = layoutInfo.cardGridColumns,
                    key = { it.id }
                ) { calc ->
                    KaplanMetallicCard(
                        accentColor = KaplanDashboardAccentSecondary,
                        cornerRadius = 13.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = calc.title,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        lineHeight = 18.sp
                                    )
                                    val dateStr = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(calc.timestamp))
                                    Text(
                                        text = "$dateStr • ${calc.category}",
                                        color = KaplanDashboardSubtitle,
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp
                                    )
                                }
                                IconButton(
                                    onClick = { onDelete(calc) },
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Sil",
                                        tint = KaplanErrorRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = calc.resultSummary,
                                color = Color(0xFFD4D8DF),
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            ResponsiveTwoColumnPair(
                                horizontalSpacing = 8.dp,
                                verticalSpacing = 8.dp,
                                first = { m ->
                                    KaplanOrangeActionButton(
                                        text = if (onPreviewPdfReport != null) "PDF Önizle" else "PDF Paylaş",
                                        icon = Icons.Default.PictureAsPdf,
                                        onClick = {
                                            if (onPreviewPdfReport != null) {
                                                onPreviewPdfReport(calc)
                                            } else {
                                                PdfReportGenerator.generateAndShareReport(
                                                    context = context,
                                                    calculationTitle = calc.title,
                                                    category = calc.category,
                                                    inputs = listOf(Pair("Giriş Parametreleri", calc.inputSummary)),
                                                    formulas = if (calc.formulaUsed.isNotBlank()) listOf(calc.formulaUsed) else emptyList(),
                                                    steps = if (calc.calculationSteps.isNotBlank()) calc.calculationSteps.lines() else emptyList(),
                                                    results = listOf(Pair("Sonuç Özeti", calc.resultSummary)),
                                                    technicalNotes = "KAPLAN MEKANİK PRO hesaplama geçmişi teknik raporudur."
                                                )
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = m
                                    )
                                },
                                second = { m ->
                                    OutlinedButton(
                                        onClick = { onNavigate(mapCalculationToRoute(calc)) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.2.dp, KaplanDashboardAccentSecondary),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = KaplanDashboardAccentSecondary),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = m.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text("Yeniden Aç", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun A4PreviewRow(
    label: String,
    value: String,
    emphasizeValue: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFF4B5563),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.46f)
        )
        Text(
            text = value,
            color = if (emphasizeValue) Color(0xFF111317) else Color(0xFF1F2937),
            fontSize = if (emphasizeValue) 12.sp else 11.5.sp,
            fontWeight = if (emphasizeValue) FontWeight.ExtraBold else FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.54f)
        )
    }
}

// ======================================================================================
// TAB 4: AYARLAR & DEVELOPER SEFIKKING
// ======================================================================================

@Composable
fun SettingsTab(
    context: Context,
    membershipState: MembershipUiState = MembershipUiState(),
    onNavigate: (String) -> Unit
) {
    val versionName = BuildConfig.VERSION_NAME
    val versionCode = BuildConfig.VERSION_CODE
    val layoutInfo = LocalKaplanLayoutInfo.current
    val prefs = remember(context) { context.getSharedPreferences("kaplan_settings", Context.MODE_PRIVATE) }

    var selectedTheme by remember { mutableStateOf(prefs.getString("tema", "Koyu (Endüstriyel)") ?: "Koyu (Endüstriyel)") }
    var selectedLanguage by remember { mutableStateOf(prefs.getString("dil", "Türkçe") ?: "Türkçe") }
    var selectedUnitSystem by remember { mutableStateOf(prefs.getString("birim_sistemi", "SI (mm, N, °C)") ?: "SI (mm, N, °C)") }
    var historyEnabled by remember { mutableStateOf(prefs.getBoolean("hesaplama_gecmisi", true)) }
    var autoSaveEnabled by remember { mutableStateOf(prefs.getBoolean("otomatik_kayit", true)) }
    var notificationsEnabled by remember { mutableStateOf(prefs.getBoolean("bildirimler", true)) }
    var activePickerTitle by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .kaplanCenteredContent(layoutInfo.singleColumnMaxWidth)
                .fillMaxHeight()
                .statusBarsPadding()
                .padding(horizontal = layoutInfo.horizontalPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = KaplanObsidianBg,
                        border = BorderStroke(1.3.dp, KaplanOrangePrimary.copy(alpha = 0.85f)),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_kaplan_emblem),
                            contentDescription = "KAPLAN MEKANİK PRO Sembolü",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ayarlar",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp
                            )
                        )
                        Text(
                            text = "KAPLAN MEKANİK PRO • Sistem & Tercihler",
                            color = KaplanOrangePrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // P13 Card 1: Tema, Dil, Birim Sistemi (Gümüş İkonlar + Metalik Kart)
            item {
                KaplanMetallicCard(
                    accentColor = KaplanSteelBorder,
                    cornerRadius = 14.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsActionRow(
                            icon = Icons.Default.Palette,
                            title = "Tema",
                            valueText = selectedTheme,
                            onClick = { activePickerTitle = "Tema" },
                            testTag = "settings_row_theme"
                        )
                        HorizontalDivider(color = KaplanSteelBorder.copy(alpha = 0.45f), thickness = 0.8.dp)
                        SettingsActionRow(
                            icon = Icons.Default.Language,
                            title = "Dil",
                            valueText = selectedLanguage,
                            onClick = { activePickerTitle = "Dil" },
                            testTag = "settings_row_language"
                        )
                        HorizontalDivider(color = KaplanSteelBorder.copy(alpha = 0.45f), thickness = 0.8.dp)
                        SettingsActionRow(
                            icon = Icons.Default.Straighten,
                            title = "Birim Sistemi",
                            valueText = selectedUnitSystem,
                            onClick = { activePickerTitle = "Birim Sistemi" },
                            testTag = "settings_row_units"
                        )
                    }
                }
            }

            // P13 Card 2: Turuncu Anahtarlar (Hesaplama Geçmişi, Otomatik Kayıt, Bildirimler)
            item {
                KaplanMetallicCard(
                    accentColor = KaplanOrangePrimary,
                    cornerRadius = 14.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsOrangeSwitchRow(
                            icon = Icons.Default.History,
                            title = "Hesaplama Geçmişi",
                            checked = historyEnabled,
                            onCheckedChange = {
                                historyEnabled = it
                                prefs.edit().putBoolean("hesaplama_gecmisi", it).apply()
                            },
                            testTag = "switch_history_enabled"
                        )
                        HorizontalDivider(color = KaplanSteelBorder.copy(alpha = 0.45f), thickness = 0.8.dp)
                        SettingsOrangeSwitchRow(
                            icon = Icons.Default.Save,
                            title = "Otomatik Kayıt",
                            checked = autoSaveEnabled,
                            onCheckedChange = {
                                autoSaveEnabled = it
                                prefs.edit().putBoolean("otomatik_kayit", it).apply()
                            },
                            testTag = "switch_auto_save"
                        )
                        HorizontalDivider(color = KaplanSteelBorder.copy(alpha = 0.45f), thickness = 0.8.dp)
                        SettingsOrangeSwitchRow(
                            icon = Icons.Default.Notifications,
                            title = "Bildirimler",
                            checked = notificationsEnabled,
                            onCheckedChange = {
                                notificationsEnabled = it
                                prefs.edit().putBoolean("bildirimler", it).apply()
                            },
                            testTag = "switch_notifications"
                        )
                    }
                }
            }

            // P13 Card 3: Veri Yedekleme & Uygulama Güncelleme
            item {
                KaplanMetallicCard(
                    accentColor = KaplanSteelBorder,
                    cornerRadius = 14.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsActionRow(
                            icon = Icons.Default.Backup,
                            title = "Veri Yedekleme",
                            valueText = if (membershipState.isSignedIn) "Firebase (Bulut • Bağlı)" else "Firebase (Bulut)",
                            onClick = { onNavigate("membership") },
                            testTag = "settings_row_backup"
                        )
                        HorizontalDivider(color = KaplanSteelBorder.copy(alpha = 0.45f), thickness = 0.8.dp)
                        SettingsActionRow(
                            icon = Icons.Default.SystemUpdate,
                            title = "Uygulama Güncelleme",
                            valueText = "v$versionName (Güncel)",
                            onClick = {
                                Toast.makeText(context, "KAPLAN MEKANİK PRO v$versionName güncel.", Toast.LENGTH_SHORT).show()
                            },
                            testTag = "settings_row_update"
                        )
                    }
                }
            }

            // Üyelik, Hesap ve Yönetici Erişimi Kartı
            item {
                KaplanMetallicCard(
                    accentColor = KaplanSuccessGreen,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_membership_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Üyelik ve Hesap",
                                tint = KaplanMetallicSilver,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Üyelik & Hesap (Ücretsiz Tam Erişim)",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = if (membershipState.isSignedIn) {
                                        "${membershipState.authEmail} • ${if (membershipState.isSuspended) "Askıda" else "Aktif"}"
                                    } else {
                                        "Oturum açılmadı • Tüm hesaplamalar çevrimdışı açık"
                                    },
                                    color = KaplanDashboardSubtitle,
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        KaplanOrangeActionButton(
                            text = if (membershipState.isSignedIn) "Hesap ve Profil Yönetimi" else "Giriş Yap / Hesap Oluştur",
                            icon = Icons.Default.AccountCircle,
                            onClick = { onNavigate("membership") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_settings_open_membership")
                        )

                        if (membershipState.isAdmin) {
                            OutlinedButton(
                                onClick = { onNavigate("admin_panel") },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.2.dp, KaplanDashboardAccentSecondary),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = KaplanDashboardAccentSecondary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btn_settings_open_admin")
                            ) {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Yönetici Paneli", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            // Developer Spotlight Card: Sefikking
            item {
                KaplanMetallicCard(
                    accentColor = KaplanOrangePrimary,
                    cornerRadius = 14.dp,
                    onClick = { SocialMediaHelper.openInstagram(context, "sefikking") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_developer_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF181A20))
                                    .border(1.dp, KaplanOrangePrimary.copy(alpha = 0.6f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Code,
                                    contentDescription = "Developer",
                                    tint = KaplanOrangePrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Developer",
                                    color = KaplanDashboardSubtitle,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Sefikking",
                                        color = KaplanOrangePrimary,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = "Verified",
                                        tint = KaplanOrangePrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF181A20)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_instagram),
                                    contentDescription = "Instagram",
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // System and License Card
            item {
                KaplanMetallicCard(
                    accentColor = KaplanSteelBorder,
                    cornerRadius = 14.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = Color.Black,
                                border = BorderStroke(1.dp, KaplanOrangePrimary.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .size(60.dp)
                                    .aspectRatio(1f)
                                    .testTag("settings_app_info_logo")
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_kaplan_logo),
                                    contentDescription = "KAPLAN MEKANİK PRO Logosu",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sistem ve Lisans Bilgileri",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp
                                )
                                Text(
                                    text = "KAPLAN MEKANİK PRO • Uygulama Bilgileri",
                                    color = KaplanOrangePrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        SettingsInfoRow(label = "Uygulama Adı", value = "KAPLAN MEKANİK PRO")
                        SettingsInfoRow(label = "Erişim Modeli", value = "Ücretsiz Tam Erişim (Tüm Modüller Açık)")
                        SettingsInfoRow(label = "Developer", value = "Sefikking")
                        SettingsInfoRow(label = "Instagram", value = "@sefikking")
                        SettingsInfoRow(label = "Platform", value = "Android (Telefon & Tablet)")
                        SettingsInfoRow(label = "Uygulama Sürümü", value = "v$versionName (Build $versionCode)")
                        SettingsInfoRow(label = "Çalışma Modu", value = "Çevrimdışı ve Çevrimiçi")
                        SettingsInfoRow(label = "Standartlar", value = "ISO 286, ISO 281, DIN 3960")
                    }
                }
            }

            // Hakkında Detay Sayfasına Git
            item {
                OutlinedButton(
                    onClick = { onNavigate("about") },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.3.dp, KaplanDashboardAccentSecondary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = KaplanDashboardAccentSecondary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Hakkında Sayfasını Görüntüle", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }

    if (activePickerTitle != null) {
        val options = when (activePickerTitle) {
            "Tema" -> listOf(KaplanThemePrefs.THEME_DARK_INDUSTRIAL, KaplanThemePrefs.THEME_CARBON_TITANIUM)
            "Dil" -> listOf("Türkçe", "English")
            else -> listOf("SI (mm, N, °C)", "Imperial (in, lbf, °F)")
        }
        val currentSelection = when (activePickerTitle) {
            "Tema" -> selectedTheme
            "Dil" -> selectedLanguage
            else -> selectedUnitSystem
        }
        AlertDialog(
            onDismissRequest = { activePickerTitle = null },
            containerColor = KaplanDashboardCard,
            title = {
                Text(
                    text = activePickerTitle ?: "",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { option ->
                        val isSelected = option == currentSelection
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) KaplanOrangePrimary.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable {
                                    when (activePickerTitle) {
                                        "Tema" -> {
                                            selectedTheme = option
                                            KaplanThemePrefs.persistThemeLabel(context, option)
                                        }
                                        "Dil" -> {
                                            selectedLanguage = option
                                            prefs.edit().putString("dil", option).apply()
                                        }
                                        else -> {
                                            selectedUnitSystem = option
                                            prefs.edit().putString("birim_sistemi", option).apply()
                                        }
                                    }
                                    activePickerTitle = null
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = KaplanOrangePrimary,
                                    unselectedColor = KaplanMetallicSilver
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = option,
                                color = Color.White,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activePickerTitle = null }) {
                    Text("Kapat", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    valueText: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = KaplanMetallicSilver,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valueText,
            color = KaplanMetallicSilver,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = KaplanMetallicSilver,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsOrangeSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = KaplanMetallicSilver,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = KaplanOrangePrimary,
                checkedBorderColor = KaplanOrangeGlow,
                uncheckedThumbColor = KaplanMetallicSilver,
                uncheckedTrackColor = Color(0xFF1D2027),
                uncheckedBorderColor = KaplanSteelBorder
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun SettingsInfoRow(label: String, value: String) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    if (layoutInfo.isNarrowPhone && layoutInfo.isLargeFont) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Text(text = label, color = KaplanDashboardSubtitle, fontSize = 11.5.sp)
            Text(text = value, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = KaplanDashboardSubtitle,
                fontSize = 12.sp,
                modifier = Modifier
                    .weight(0.45f)
                    .padding(end = 8.dp)
            )
            Text(
                text = value,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.55f)
            )
        }
    }
}

// ======================================================================================
// 6-TAB ADAPTIVE BOTTOM NAVIGATION BAR & TABLET NAVIGATION RAIL
// ======================================================================================

private data class KaplanNavDestination(
    val tabIndex: Int,
    val label: String,
    val icon: ImageVector,
    val bottomTag: String,
    val railTag: String
)

private val KAPLAN_NAV_DESTINATIONS = listOf(
    KaplanNavDestination(0, "Ana Sayfa", Icons.Default.Home, "bottom_nav_home", "rail_nav_home"),
    KaplanNavDestination(1, "Tüm Araçlar", Icons.Default.Build, "bottom_nav_tools", "rail_nav_tools"),
    KaplanNavDestination(5, "Not Defterim", Icons.Default.EditNote, "bottom_nav_notes", "rail_nav_notes"),
    KaplanNavDestination(2, "Favoriler", Icons.Default.Favorite, "bottom_nav_favorites", "rail_nav_favorites"),
    KaplanNavDestination(3, "Raporlar", Icons.Default.PictureAsPdf, "bottom_nav_reports", "rail_nav_reports"),
    KaplanNavDestination(4, "Ayarlar", Icons.Default.Settings, "bottom_nav_settings", "rail_nav_settings")
)

@Composable
fun KaplanBottomNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val scrollable = layoutInfo.isLargeFont
    val labelFontSize = when {
        layoutInfo.isUltraNarrowPhone -> 8.5.sp
        layoutInfo.isNarrowPhone -> 9.sp
        else -> 10.sp
    }
    val labelLineHeight = if (layoutInfo.isUltraNarrowPhone) 10.sp else 11.5.sp
    val iconSize = if (layoutInfo.isUltraNarrowPhone) 18.dp else 20.dp

    Surface(
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        color = Color(0xFF0A0B0D),
        shadowElevation = 12.dp,
        border = BorderStroke(1.3.dp, kaplanMetallicBorderBrush(1f)),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("kaplan_bottom_nav_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF181A20),
                            Color(0xFF0C0D10),
                            Color(0xFF050608)
                        )
                    )
                )
                .then(if (scrollable) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                .padding(
                    horizontal = if (layoutInfo.isUltraNarrowPhone) 2.dp else 4.dp,
                    vertical = 4.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KAPLAN_NAV_DESTINATIONS.forEachIndexed { index, dest ->
                val isSelected = selectedTab == dest.tabIndex
                val itemModifier = if (scrollable) {
                    Modifier.widthIn(min = 72.dp)
                } else {
                    Modifier.weight(1f)
                }
                Box(
                    modifier = itemModifier
                        .defaultMinSize(minHeight = 54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .then(
                            if (isSelected) {
                                Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0xFFFF9800).copy(alpha = 0.54f),
                                                Color(0xFFFF6D00).copy(alpha = 0.25f),
                                                Color(0xFF1A130C)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        brush = kaplanOrangeAccentBorderBrush(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onTabSelected(dest.tabIndex) }
                        .testTag(dest.bottomTag)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                            .padding(horizontal = 2.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = dest.icon,
                            contentDescription = dest.label,
                            tint = if (isSelected) Color(0xFFFFA500) else Color(0xFFD4D8DF),
                            modifier = Modifier.size(iconSize)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = dest.label,
                            color = if (isSelected) Color(0xFFFFC15E) else Color(0xFFD4D8DF),
                            fontSize = labelFontSize,
                            lineHeight = labelLineHeight,
                            letterSpacing = if (layoutInfo.isUltraNarrowPhone) (-0.2).sp else 0.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            softWrap = true,
                            maxLines = 2
                        )
                    }
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .height(3.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color(0xFFFF8C00),
                                            Color(0xFFFFD54F),
                                            Color(0xFFFF8C00),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }
                }
                if (index < KAPLAN_NAV_DESTINATIONS.lastIndex && !isSelected) {
                    Box(
                        modifier = Modifier
                            .width(0.8.dp)
                            .height(24.dp)
                            .background(KaplanMetallicSilver.copy(alpha = 0.16f))
                    )
                }
            }
        }
    }
}

@Composable
fun KaplanNavigationRail(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    Surface(
        color = Color(0xFF0A0B0E),
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, KaplanDashboardCardBorder),
        modifier = Modifier
            .fillMaxHeight()
            .testTag("kaplan_navigation_rail")
    ) {
        NavigationRail(
            containerColor = Color(0xFF0A0B0E),
            contentColor = Color.White,
            windowInsets = WindowInsets(0),
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
        ) {
            KAPLAN_NAV_DESTINATIONS.forEach { dest ->
                val isSelected = selectedTab == dest.tabIndex
                NavigationRailItem(
                    selected = isSelected,
                    onClick = { onTabSelected(dest.tabIndex) },
                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                    label = {
                        Text(
                            text = dest.label,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            textAlign = TextAlign.Center,
                            softWrap = true,
                            maxLines = 2
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = KaplanOrangePrimary,
                        selectedTextColor = KaplanOrangePrimary,
                        indicatorColor = KaplanOrangePrimary.copy(alpha = 0.2f),
                        unselectedIconColor = KaplanMetallicSilver,
                        unselectedTextColor = KaplanMetallicSilver
                    ),
                    modifier = Modifier.testTag(dest.railTag)
                )
            }
        }
    }
}

// ======================================================================================
// NOTIFICATION MODAL DIALOG
// ======================================================================================

@Composable
fun NotificationDialog(
    dueMaintenanceReminders: List<MaintenancePlanEntity> = emptyList(),
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(16.dp)
            .widthIn(max = 520.dp),
        containerColor = KaplanDashboardCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = null,
                    tint = KaplanDashboardAccentPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Mühendislik Bildirimleri",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (dueMaintenanceReminders.isNotEmpty()) {
                    dueMaintenanceReminders.take(5).forEach { plan ->
                        NotificationItemRow(
                            title = "Bakım Hatırlatması: ${plan.title}",
                            desc = "${plan.equipmentName} • Periyot: ${plan.intervalDays} gün"
                        )
                    }
                }
                NotificationItemRow(
                    title = "ISO 286 Tolerans & Montaj Standardı",
                    desc = "Delik ve mil tolerans sınıfları (H7, g6, h6 vb.) analitik modellerle güncellendi."
                )
                NotificationItemRow(
                    title = "2D Dişli CAD Çizim Modülü",
                    desc = "Düz ve helisel dişliler için parametrik ön ve kesit çizimleri devrede."
                )
                NotificationItemRow(
                    title = "Üretici Rulman Kataloğu",
                    desc = "SKF, FAG, NSK, NTN, TIMKEN katalogları ve akıllı karşılaştırma sistemi aktif."
                )
                NotificationItemRow(
                    title = "Çevrimdışı Çalışma Garantisi",
                    desc = "Tüm modüller, hesaplamalar ve formüller internet olmadan tam hızla çalışır."
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = KaplanDashboardAccentPrimary)
            ) {
                Text("Anladım", color = Color(0xFF060709), fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun NotificationItemRow(title: String, desc: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF14161B))
            .padding(10.dp)
    ) {
        Column {
            Text(text = title, color = KaplanDashboardAccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = desc, color = KaplanDashboardSubtitle, fontSize = 11.sp, lineHeight = 14.sp)
        }
    }
}

// Helper to map a saved calculation back to its real interactive screen route
private fun mapCalculationToRoute(calc: CalculationEntity): String {
    val lower = (calc.title + " " + calc.category).lowercase()
    return when {
        lower.contains("dişli") || lower.contains("gear") -> "gear"
        lower.contains("redüktör") || lower.contains("reducer") -> "reducer"
        lower.contains("rulman katalog") -> "bearing_catalog"
        lower.contains("keçe") || lower.contains("seal") -> "seal_catalog"
        lower.contains("kasnak") || lower.contains("kayış") || lower.contains("pulley") || lower.contains("belt") -> "pulley_belt"
        lower.contains("rulman") || lower.contains("bearing") -> "bearing"
        lower.contains("tolerans") || lower.contains("iso 286") || lower.contains("fit") -> "tolerance"
        lower.contains("gd&t") || lower.contains("geometrik") -> "gdt"
        lower.contains("mukavemet") || lower.contains("mechanic") || lower.contains("gerilme") || lower.contains("burulma") || lower.contains("kama") || lower.contains("mil") || lower.contains("şaft") -> "mechanics"
        lower.contains("malzeme") || lower.contains("material") -> "materials"
        lower.contains("diyagram") || lower.contains("diagram") || lower.contains("faz") -> "diagrams"
        lower.contains("birim") || lower.contains("unit") -> "unit_converter"
        lower.contains("oransal valf") || lower.contains("kv/cv") || lower.contains("kv / cv") || lower.contains("pnömatik hava") || lower.contains("hava tüketimi") -> "hyd_valve_orifice_sizing"
        lower.contains("silindir") || lower.contains("piston") || lower.contains("cylinder") -> "cylinder"
        lower.contains("pompa") || lower.contains("pump") -> "pump"
        lower.contains("akümülatör") || lower.contains("accumulator") -> "accumulator"
        lower.contains("boru") || lower.contains("pipe") -> "pipe"
        lower.contains("plc giriş") || lower.contains("plc i/o") -> "auto_plc_io"
        lower.contains("4-20 ma") || lower.contains("4–20 ma") -> "auto_4_20_ma"
        lower.contains("0-10 v") || lower.contains("0–10 v") -> "auto_0_10_v"
        lower.contains("pid kontrol") -> "auto_pid_control"
        lower.contains("sensör ölçeklendirme") -> "auto_sensor_scaling"
        lower.contains("motor sürücü") || lower.contains("vfd") -> "auto_motor_drive"
        lower.contains("encoder") -> "auto_encoder_rpm"
        lower.contains("röle ve kontaktör") || lower.contains("kontaktör") -> "auto_relay_contactor"
        lower.contains("endüstriyel haberleşme") || lower.contains("modbus") || lower.contains("profinet") -> "auto_industrial_comm"
        lower.contains("otomasyon zamanlama") -> "auto_timing"
        lower.contains("cnc ve talaşlı imalat") || lower.contains("talaşlı imalat") -> "mfg_machining_cutting"
        lower.contains("kesici takım") || lower.contains("taylor") || lower.contains("iso 1832") -> "mfg_cutting_tools"
        lower.contains("sac işleme") || lower.contains("sac açınım") || lower.contains("abkant") -> "mfg_sheet_bending"
        lower.contains("kaynak mühendisliği") || lower.contains("kaynak dikiş") -> "mfg_welding_strength"
        lower.contains("üretim ve maliyet") || lower.contains("üretim süresi, maliyet") -> "mfg_production_cost"
        lower.contains("mtbf") || lower.contains("mttr") || lower.contains("weibull") || lower.contains("oee") || lower.contains("güvenilirlik") -> "maint_oee_mtbf"
        lower.contains("iso 10816") || lower.contains("crest factor") || lower.contains("bpfo") || lower.contains("bpfi") || lower.contains("fft") || lower.contains("kestirimci") || lower.contains("yağ analizi") -> "maint_vibration_iso10816"
        lower.contains("yağlama") || lower.contains("gres") || lower.contains("ekipman kimlik") -> "maint_lubrication_equipment"
        lower.contains("bakım plan") || lower.contains("periyodik bakım") || lower.contains("kontrol listesi") -> "maint_planning_calendar"
        lower.contains("iş emri") || lower.contains("arıza raporu") -> "maint_reports_workorders"
        lower.contains("statik ve mukavemet") || lower.contains("mesnet tepkisi") || lower.contains("kiriş") && lower.contains("sehim") -> "civil_beam_column_statics"
        lower.contains("betonarme") || lower.contains("kolon kesit") || lower.contains("döşeme kalınlığı") -> "civil_concrete_rebar"
        lower.contains("çelik konstrüksiyon") || lower.contains("bulon & kaynak") || lower.contains("ipe ") || lower.contains("hea ") || lower.contains("heb ") || lower.contains("upn ") -> "civil_steel_profile"
        lower.contains("temel ve zemin") || lower.contains("taban basıncı") || lower.contains("kazı") -> "civil_foundation_soil"
        lower.contains("yapı malzemesi ve metraj") || lower.contains("şap") || lower.contains("sıva") -> "civil_materials_quantity"
        lower.contains("elektriksel temel") || lower.contains("ohm") -> "elec_fundamentals"
        lower.contains("kablo kesit") -> "elec_cable_sizing"
        lower.contains("gerilim düşüm") -> "elec_voltage_drop"
        lower.contains("elektrik motoru") -> "elec_motor"
        lower.contains("üç faz") -> "elec_three_phase"
        lower.contains("transformatör") -> "elec_transformer"
        lower.contains("sigorta") || lower.contains("şalter") -> "elec_breaker_selection"
        lower.contains("kompanzasyon") || lower.contains("güç faktörü") -> "elec_power_factor"
        lower.contains("elektriksel güç") -> "elec_power_energy"
        lower.contains("direnç ve devre") -> "elec_resistor_circuit"
        lower.contains("motor") -> "motor"
        lower.contains("ortak teknik") || lower.contains("enterpolasyon") || lower.contains("ağırlıklı ortalama") || lower.contains("birim ağırlık") || lower.contains("2d geometri") || lower.contains("3d hacim") || lower.contains("emniyet katsayısı") || lower.contains("tolerans farkı") -> "shared_technical_calcs"
        lower.contains("proje paketi") || lower.contains("çoklu rapor") -> "shared_formula_audit_pack"
        lower.contains("sıcaklık") || lower.contains("ısı") || lower.contains("heat") -> "heat"
        lower.contains("asistan") || lower.contains("ai") -> "assistant"
        else -> "history"
    }
}

private fun mapFavoriteToRoute(fav: FavoriteEntity): String {
    return when (fav.moduleKey.lowercase()) {
        "bearing_catalog" -> "bearing_catalog"
        "seal_catalog" -> "seal_catalog"
        "gear" -> "gear"
        "reducer" -> "reducer"
        "bearing" -> "bearing"
        "mechanics", "keyway" -> "mechanics"
        "pulley_belt" -> "pulley_belt"
        "tolerance" -> "tolerance"
        "gdt" -> "gdt"
        "materials" -> "materials"
        "diagrams" -> "diagrams"
        "unit_converter" -> "unit_converter"
        "cylinder" -> "cylinder"
        "pump" -> "pump"
        "accumulator" -> "accumulator"
        "pipe" -> "pipe"
        "hyd_valve_orifice_sizing" -> "hyd_valve_orifice_sizing"
        "motor" -> "motor"
        "heat" -> "heat"
        "notes" -> "notes"
        "assistant" -> "assistant"
        "part_recognition" -> "part_recognition"
        "pdf_drawing_ai" -> "pdf_drawing_ai"
        "elec_fundamentals" -> "elec_fundamentals"
        "elec_cable_sizing" -> "elec_cable_sizing"
        "elec_voltage_drop" -> "elec_voltage_drop"
        "elec_motor" -> "elec_motor"
        "elec_three_phase" -> "elec_three_phase"
        "elec_transformer" -> "elec_transformer"
        "elec_breaker_selection" -> "elec_breaker_selection"
        "elec_power_factor" -> "elec_power_factor"
        "elec_power_energy" -> "elec_power_energy"
        "elec_resistor_circuit" -> "elec_resistor_circuit"
        "auto_plc_io" -> "auto_plc_io"
        "auto_4_20_ma" -> "auto_4_20_ma"
        "auto_0_10_v" -> "auto_0_10_v"
        "auto_pid_control" -> "auto_pid_control"
        "auto_sensor_scaling" -> "auto_sensor_scaling"
        "auto_motor_drive" -> "auto_motor_drive"
        "auto_encoder_rpm" -> "auto_encoder_rpm"
        "auto_relay_contactor" -> "auto_relay_contactor"
        "auto_industrial_comm" -> "auto_industrial_comm"
        "auto_timing" -> "auto_timing"
        "mfg_machining_cutting" -> "mfg_machining_cutting"
        "mfg_cutting_tools" -> "mfg_cutting_tools"
        "mfg_sheet_bending" -> "mfg_sheet_bending"
        "mfg_welding_strength" -> "mfg_welding_strength"
        "mfg_production_cost" -> "mfg_production_cost"
        "maint_oee_mtbf" -> "maint_oee_mtbf"
        "maint_vibration_iso10816" -> "maint_vibration_iso10816"
        "maint_lubrication_equipment" -> "maint_lubrication_equipment"
        "maint_planning_calendar" -> "maint_planning_calendar"
        "maint_reports_workorders" -> "maint_reports_workorders"
        "civil_beam_column_statics" -> "civil_beam_column_statics"
        "civil_concrete_rebar" -> "civil_concrete_rebar"
        "civil_steel_profile" -> "civil_steel_profile"
        "civil_foundation_soil" -> "civil_foundation_soil"
        "civil_materials_quantity" -> "civil_materials_quantity"
        "shared_technical_calcs" -> "shared_technical_calcs"
        "shared_formula_audit_pack" -> "shared_formula_audit_pack"
        else -> "history"
    }
}

// ======================================================================================
// ANA SAYFA MÜHENDİSLİK KATEGORİLERİ (9 ANA DİSİPLİN – TEKİL VE DENGELİ KARTLAR)
// ======================================================================================

@Composable
private fun DisciplinePlatformGridRow(
    rowItems: List<EngineeringDiscipline>,
    columns: Int,
    horizontalPadding: Dp,
    maxWidth: Dp,
    cardHeight: Dp = 108.dp,
    membershipState: MembershipUiState = MembershipUiState(),
    onDisciplineClick: (EngineeringDiscipline) -> Unit
) {
    val isThreeCol = columns >= 3
    Row(
        modifier = Modifier
            .kaplanCenteredContent(maxWidth)
            .padding(horizontal = horizontalPadding)
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(if (isThreeCol) 6.dp else 10.dp)
    ) {
        rowItems.forEach { discipline ->
            val cellModifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .then(
                    if (discipline == EngineeringDiscipline.MECHANICAL) {
                        Modifier.testTag("category_card_mechanics")
                    } else {
                        Modifier
                    }
                )
            Box(modifier = cellModifier) {
                DisciplinePlatformCard(
                    discipline = discipline,
                    isThreeCol = isThreeCol,
                    cardHeight = cardHeight,
                    membershipState = membershipState,
                    onClick = { onDisciplineClick(discipline) },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        if (rowItems.size < columns) {
            for (i in 0 until (columns - rowItems.size)) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DisciplinePlatformCard(
    discipline: EngineeringDiscipline,
    isThreeCol: Boolean = true,
    cardHeight: Dp = 108.dp,
    membershipState: MembershipUiState = MembershipUiState(),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val compactThreeCol = isThreeCol && layoutInfo.isCompact
    val activeCount = remember(discipline) {
        PlatformModuleRegistry.activeModulesForDiscipline(discipline).size
    }
    val plannedCount = remember(discipline) {
        PlatformModuleRegistry.plannedModulesForDiscipline(discipline).size
    }
    val isAiDiscipline = discipline == EngineeringDiscipline.KAPLAN_AI
    val aiStatusText = when {
        membershipState.isSuspended -> "ASKIDA"
        !membershipState.aiCapacityConfig.aiServiceEnabled -> "BAKIMDA"
        else -> "ÜCRETSİZ"
    }
    val aiStatusColor = when {
        membershipState.isSuspended -> KaplanErrorRed
        !membershipState.aiCapacityConfig.aiServiceEnabled -> KaplanWarningAmber
        else -> Color(0xFF22E666)
    }

    val pillBackgroundColor = discipline.accentColor
    val pillTextColor = Color(0xFF060709)
    val pillIcon = remember(discipline) { disciplinePillIcon(discipline) }
    val artworkHeight = (cardHeight * 0.58f).coerceIn(48.dp, 74.dp)

    Card(
        shape = RoundedCornerShape(13.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B0C0F)),
        border = BorderStroke(
            width = 1.8.dp,
            brush = kaplanGlowingCategoryBorder(discipline.accentColor)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = modifier
            .defaultMinSize(minHeight = cardHeight)
            .clickable(onClick = onClick)
            .testTag("discipline_card_${discipline.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(kaplanCardMetalGradient(discipline.accentColor))
        ) {
            // Top 3D Industrial Artwork seamlessly blending into dark metallic bottom body
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(artworkHeight)
                    .align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            ) {
                DisciplineCategoryArtwork(
                    discipline = discipline,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Bottom subtle neon glow rim inside card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                discipline.accentColor.copy(alpha = 0.20f)
                            )
                        )
                    )
            )

            // AI Hub "ÜCRETSİZ" Pill Badge (Top-Left)
            if (isAiDiscipline) {
                val isFreeBadge = aiStatusText == "ÜCRETSİZ"
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isFreeBadge) Color(0xFF22E666) else Color(0xFF0A0B0E).copy(alpha = 0.92f),
                    border = BorderStroke(
                        1.dp,
                        if (isFreeBadge) Color(0xFF86EFAC) else aiStatusColor.copy(alpha = 0.95f)
                    ),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                ) {
                    Text(
                        text = aiStatusText,
                        color = if (isFreeBadge) Color(0xFF051409) else aiStatusColor,
                        fontSize = if (compactThreeCol) 6.5.sp else 7.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        modifier = Modifier
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                            .testTag("ai_hub_status_badge")
                    )
                }
            }

            // Top-Right Chevron
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Kategoriyi Aç",
                tint = lerp(discipline.accentColor, Color.White, 0.28f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(13.dp)
            )

            // Overlapping Bottom Text & Active Tools Pill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(
                        horizontal = if (compactThreeCol) 4.dp else 7.dp,
                        vertical = 4.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${discipline.orderNumber}. ${discipline.titleTr}",
                    color = Color.White,
                    style = TextStyle(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (compactThreeCol) 8.6.sp else 10.sp,
                        lineHeight = if (compactThreeCol) 9.8.sp else 11.8.sp,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.95f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 6f
                        )
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(1.dp))

                Text(
                    text = discipline.descriptionTr,
                    color = Color(0xFFB0B6C2),
                    fontSize = if (compactThreeCol) 6.7.sp else 7.7.sp,
                    lineHeight = if (compactThreeCol) 8.sp else 9.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (activeCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = pillBackgroundColor,
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.45f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                            ) {
                                Icon(
                                    imageVector = pillIcon,
                                    contentDescription = null,
                                    tint = pillTextColor,
                                    modifier = Modifier.size(if (compactThreeCol) 9.dp else 10.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "$activeCount Aktif Araç",
                                    color = pillTextColor,
                                    fontSize = if (compactThreeCol) 7.4.sp else 8.4.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (plannedCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = KaplanWarningAmber.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "$plannedCount Planlı",
                                color = KaplanWarningAmber,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun disciplinePillIcon(discipline: EngineeringDiscipline): ImageVector = when (discipline) {
    EngineeringDiscipline.MECHANICAL -> Icons.Default.Settings
    EngineeringDiscipline.ELECTRICAL_ELECTRONICS -> Icons.Default.Bolt
    EngineeringDiscipline.HYDRAULIC_PNEUMATIC -> Icons.Default.WaterDrop
    EngineeringDiscipline.AUTOMATION_CONTROL -> Icons.Default.Memory
    EngineeringDiscipline.MANUFACTURING_PRODUCTION -> Icons.Default.Build
    EngineeringDiscipline.MAINTENANCE_RELIABILITY -> Icons.Default.Verified
    EngineeringDiscipline.CIVIL_STRUCTURAL -> Icons.Default.Architecture
    EngineeringDiscipline.SHARED_ENGINEERING_TOOLS -> Icons.Default.Layers
    EngineeringDiscipline.KAPLAN_AI -> Icons.Default.Psychology
}

