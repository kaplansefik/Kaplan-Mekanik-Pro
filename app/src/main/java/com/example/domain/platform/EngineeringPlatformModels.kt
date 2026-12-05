package com.example.domain.platform

import androidx.compose.ui.graphics.Color

/**
 * Faz takibi: P1 yalnızca ana mimariyi kurar; P2-P8 modülleri geliştirme fazına kadar
 * PLANNED_PHASE olarak kalır ve asla tamamlanmış gibi gösterilmez.
 */
enum class PlatformPhase(
    val code: String,
    val titleTr: String
) {
    CORE_P1("P1", "Ana Mimari ve Modüler Sistem"),
    ELECTRICAL_P2("P2", "Elektrik ve Elektronik"),
    AUTOMATION_P3("P3", "Otomasyon ve Kontrol"),
    HYDRAULIC_PNEUMATIC_P4("P4", "Hidrolik ve Pnömatik Genişleme"),
    MANUFACTURING_P5("P5", "İmalat ve Üretim"),
    MAINTENANCE_P6("P6", "Bakım ve Güvenilirlik"),
    CIVIL_STRUCTURAL_P7("P7", "İnşaat ve Yapı Mühendisliği"),
    SHARED_TOOLS_P8("P8", "Ortak Mühendislik Araçları Genişleme"),
    AI_P9("P9", "KAPLAN AI Çok Disiplinli Genişleme")
}

/**
 * KAPLAN MEKANİK PRO Çok Disiplinli Mühendislik Platformu – 9 Ana Disiplin.
 */
enum class EngineeringDiscipline(
    val id: String,
    val orderNumber: Int,
    val titleTr: String,
    val shortTitleTr: String,
    val descriptionTr: String,
    val targetPhase: PlatformPhase,
    val accentColor: Color,
    val unitScopeTr: String
) {
    MECHANICAL(
        id = "discipline_mechanical",
        orderNumber = 1,
        titleTr = "Makine ve Mekanik Sistemler",
        shortTitleTr = "Makine",
        descriptionTr = "Dişli, redüktör, rulman, mil/şaft, kama, keçe, kasnak-kayış, ISO 286 ve GD&T.",
        targetPhase = PlatformPhase.CORE_P1,
        accentColor = Color(0xFF38BDF8),
        unitScopeTr = "mm, m, N, kN, Nm, MPa, bar, kW, rpm"
    ),
    ELECTRICAL_ELECTRONICS(
        id = "discipline_electrical",
        orderNumber = 2,
        titleTr = "Elektrik ve Elektronik",
        shortTitleTr = "Elektrik",
        descriptionTr = "Ohm, kablo kesiti, gerilim düşümü, elektrik motoru, 3 faz, trafo, sigorta/şalter, kompanzasyon ve devre hesaplamaları.",
        targetPhase = PlatformPhase.ELECTRICAL_P2,
        accentColor = Color(0xFFFACC15),
        unitScopeTr = "V, A, Ω, W, kW, kVA, Hz"
    ),
    HYDRAULIC_PNEUMATIC(
        id = "discipline_hydraulic",
        orderNumber = 3,
        titleTr = "Akışkan Sistemleri (Hidrolik ve Pnömatik)",
        shortTitleTr = "Akışkan",
        descriptionTr = "Pompa, boru basınç kaybı, piston-silindir, akümülatör, oransal valf (Kv/Cv) ve pnömatik hava tüketimi.",
        targetPhase = PlatformPhase.HYDRAULIC_PNEUMATIC_P4,
        accentColor = Color(0xFF22D3EE),
        unitScopeTr = "bar, kPa, psi, L/min, Nl/min, m³/h, kN, kW, mm"
    ),
    AUTOMATION_CONTROL(
        id = "discipline_automation",
        orderNumber = 4,
        titleTr = "Otomasyon ve Kontrol",
        shortTitleTr = "Otomasyon",
        descriptionTr = "PLC I/O, 4-20 mA, 0-10 V, PID simülasyonu, sensör/encoder, motor sürücü (VFD), röle/kontaktör, haberleşme ve zamanlama.",
        targetPhase = PlatformPhase.AUTOMATION_P3,
        accentColor = Color(0xFF22E666),
        unitScopeTr = "mA, V, ms, s, Hz, rpm, A, kW"
    ),
    MANUFACTURING_PRODUCTION(
        id = "discipline_manufacturing",
        orderNumber = 5,
        titleTr = "İmalat ve Üretim",
        shortTitleTr = "İmalat",
        descriptionTr = "CNC torna/freze kesme parametreleri, kesici takım & ISO 1832, sac açınım/abkant, kaynak tüketimi ve üretim maliyeti.",
        targetPhase = PlatformPhase.MANUFACTURING_P5,
        accentColor = Color(0xFFFF8A00),
        unitScopeTr = "mm, in, m/dak, SFM, rpm, cm³/dak, kN, tonf, kg"
    ),
    MAINTENANCE_RELIABILITY(
        id = "discipline_maintenance",
        orderNumber = 6,
        titleTr = "Bakım ve Güvenilirlik",
        shortTitleTr = "Bakım",
        descriptionTr = "MTBF, MTTR, OEE, titreşim şiddet sınırları, yağlama aralığı ve kestirimci bakım altyapısı.",
        targetPhase = PlatformPhase.MAINTENANCE_P6,
        accentColor = Color(0xFFFF6B4A),
        unitScopeTr = "saat, %, mm/s, °C, rpm, bar"
    ),
    CIVIL_STRUCTURAL(
        id = "discipline_civil",
        orderNumber = 7,
        titleTr = "İnşaat ve Yapı Mühendisliği",
        shortTitleTr = "İnşaat",
        descriptionTr = "Kiriş statik & sehim, betonarme kiriş/kolon/döşeme, çelik IPE/HEA/HEB/UPN profiller, temel/zemin ve metraj-maliyet.",
        targetPhase = PlatformPhase.CIVIL_STRUCTURAL_P7,
        accentColor = Color(0xFFFFB703),
        unitScopeTr = "mm, m, cm², cm⁴, m², m³, kN, kN·m, MPa, kPa, ton"
    ),
    SHARED_ENGINEERING_TOOLS(
        id = "discipline_shared_tools",
        orderNumber = 8,
        titleTr = "Ortak Mühendislik Araçları",
        shortTitleTr = "Ortak Araçlar",
        descriptionTr = "Birim dönüşümü, malzeme & standart kütüphanesi, diyagramlar, termal, raporlar ve not defteri.",
        targetPhase = PlatformPhase.SHARED_TOOLS_P8,
        accentColor = Color(0xFF2DD4BF),
        unitScopeTr = "Tüm SI ve Endüstriyel Birimler"
    ),
    KAPLAN_AI(
        id = "discipline_kaplan_ai",
        orderNumber = 9,
        titleTr = "KAPLAN AI",
        shortTitleTr = "KAPLAN AI",
        descriptionTr = "Çok disiplinli mühendislik asistanı, fotoğraftan parça tanıma ve teknik PDF/çizim analizi.",
        targetPhase = PlatformPhase.AI_P9,
        accentColor = Color(0xFFA78BFA),
        unitScopeTr = "Doğrulanmış Motor + AI Ön Analiz"
    )
}

/**
 * Modül olgunluk durumu.
 * P1'de mevcut çalışan modüller ACTIVE_READY, gelecekteki P2-P8 modülleri PLANNED_PHASE olur.
 */
enum class ModuleAvailabilityStatus(val badgeText: String) {
    ACTIVE_READY("AKTİF"),
    PLANNED_PHASE("PLANLANDI")
}

/**
 * Hesaplama sonucu kaynağı: Doğrulanmış mühendislik motoru ile AI tahmini her zaman ayrılır.
 */
enum class EngineeringResultOrigin(val labelTr: String) {
    ENGINE_VERIFIED("Doğrulanmış Hesaplama Motoru"),
    AI_ESTIMATE("Yapay Zekâ Tahmini / Ön Analiz"),
    STANDARD_REFERENCE("Standart Tablo Referansı")
}

data class EngineeringParameterValue(
    val key: String,
    val labelTr: String,
    val numericValue: Double? = null,
    val displayValue: String,
    val unitSymbol: String = "",
    val unitCategoryId: String? = null
) {
    fun formattedWithUnit(): String =
        if (unitSymbol.isBlank()) displayValue else "$displayValue $unitSymbol"
}

data class EngineeringFormulaInfo(
    val nameTr: String,
    val equation: String,
    val descriptionTr: String = "",
    val standardReferenceId: String? = null
)

data class EngineeringInputModel(
    val moduleKey: String,
    val titleTr: String,
    val discipline: EngineeringDiscipline,
    val parameters: List<EngineeringParameterValue>,
    val userNotes: String = ""
)

data class EngineeringOutputModel(
    val moduleKey: String,
    val titleTr: String,
    val discipline: EngineeringDiscipline,
    val primaryLabel: String,
    val primaryValue: String,
    val primaryUnit: String = "",
    val items: List<EngineeringParameterValue>,
    val formulasUsed: List<EngineeringFormulaInfo> = emptyList(),
    val steps: List<String> = emptyList(),
    val standardReferenceIds: List<String> = emptyList(),
    val technicalNotes: String = "",
    val origin: EngineeringResultOrigin = EngineeringResultOrigin.ENGINE_VERIFIED
)

sealed class EngineeringCalculationResult {
    data class Success(val output: EngineeringOutputModel) : EngineeringCalculationResult()
    data class ValidationError(
        val moduleKey: String,
        val missingOrInvalidFields: List<String>,
        val messageTr: String
    ) : EngineeringCalculationResult()

    data class MissingStandardData(
        val moduleKey: String,
        val missingScopeTr: String,
        val standardId: String? = null
    ) : EngineeringCalculationResult()
}

data class EngineeringModuleDescriptor(
    val moduleKey: String,
    val route: String?,
    val discipline: EngineeringDiscipline,
    val status: ModuleAvailabilityStatus,
    val targetPhase: PlatformPhase,
    val titleTr: String,
    val subtitleTr: String,
    val offlineSupported: Boolean = true,
    val isFreeUnlocked: Boolean = true,
    val standardIds: List<String> = emptyList(),
    val requiredUnitSymbols: List<String> = emptyList()
) {
    val isNavigableRoute: Boolean
        get() = status == ModuleAvailabilityStatus.ACTIVE_READY && !route.isNullOrBlank()
}

/**
 * Ortak hesaplama modülü sözleşmesi.
 * P2-P8 fazlarında eklenecek tüm yeni modüller bu sözleşmeyi implemente edecektir.
 */
interface EngineeringModuleContract {
    val descriptor: EngineeringModuleDescriptor
    fun validate(input: EngineeringInputModel): List<String>
    fun execute(input: EngineeringInputModel): EngineeringCalculationResult
}

/**
 * 9 Disiplin ve mevcut/planlı tüm modüllerin merkezi platform kaydı.
 * Hiçbir modül ücretli değildir ve hiçbir geliştirilmemiş P2-P8 modülü AKTİF işaretlenmez.
 */
object PlatformModuleRegistry {

    val modules: List<EngineeringModuleDescriptor> = listOf(
        // =========================================================================
        // 1. MAKİNE MÜHENDİSLİĞİ (Mevcut çalışan modüller korunur + AKTİF)
        // =========================================================================
        EngineeringModuleDescriptor(
            moduleKey = "gear",
            route = "gear",
            discipline = EngineeringDiscipline.MECHANICAL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "Dişli Hesaplama",
            subtitleTr = "Düz ve helisel dişli geometrisi, tork, 2D CAD ve 3D STL",
            standardIds = listOf("DIN_3960", "ISO_1328"),
            requiredUnitSymbols = listOf("mm", "Nm", "kW", "rpm", "N")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "reducer",
            route = "reducer",
            discipline = EngineeringDiscipline.MECHANICAL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "Redüktör Hesaplama",
            subtitleTr = "Çok kademeli tahvil, tork, emniyet faktörü fs, verim ve 3D montaj",
            standardIds = listOf("DIN_3960", "ISO_281"),
            requiredUnitSymbols = listOf("kW", "rpm", "Nm")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "bearing",
            route = "bearing",
            discipline = EngineeringDiscipline.MECHANICAL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "Rulman Ömür Hesaplama",
            subtitleTr = "ISO 281 L10 / L10h dinamik ömür, statik emniyet s0 ve hız kontrolü",
            standardIds = listOf("ISO_281", "ISO_76"),
            requiredUnitSymbols = listOf("kN", "rpm")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "bearing_catalog",
            route = "bearing_catalog",
            discipline = EngineeringDiscipline.MECHANICAL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "Rulman Kataloğu (6 Marka)",
            subtitleTr = "SKF, FAG, NSK, NTN, TIMKEN, KOYO ölçü ve karşılaştırma kataloğu",
            standardIds = listOf("ISO_281", "ISO_15"),
            requiredUnitSymbols = listOf("mm", "kN", "rpm")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "seal_catalog",
            route = "seal_catalog",
            discipline = EngineeringDiscipline.MECHANICAL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "Keçe Kataloğu",
            subtitleTr = "SKF, Simrit, NOK, Trelleborg, Corteco, Dichtomatik yağ keçesi kataloğu",
            standardIds = listOf("DIN_3760"),
            requiredUnitSymbols = listOf("mm", "bar", "°C")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "mechanics",
            route = "mechanics",
            discipline = EngineeringDiscipline.MECHANICAL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "Mil, Şaft ve Kama Bağlantıları",
            subtitleTr = "Eğilme, burulma, çekme gerilmesi ve DIN 6885 kama hesabı",
            standardIds = listOf("DIN_6885_1", "EN_10025"),
            requiredUnitSymbols = listOf("mm", "N", "Nm", "MPa")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "pulley_belt",
            route = "pulley_belt",
            discipline = EngineeringDiscipline.MECHANICAL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "Kasnak ve Kayış Hesaplama",
            subtitleTr = "V-kayış, triger, Poly-V ve düz kayış çevre hızı, boy ve eksen hesabı",
            standardIds = listOf("ISO_4183"),
            requiredUnitSymbols = listOf("mm", "kW", "rpm", "N")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "tolerance",
            route = "tolerance",
            discipline = EngineeringDiscipline.MECHANICAL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "ISO 286 Tolerans & Geçme Hesaplayıcı",
            subtitleTr = "Delik/mil bazlı boşluklu, ara ve sıkı geçme tolerans analizi",
            standardIds = listOf("ISO_286_1"),
            requiredUnitSymbols = listOf("mm")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "gdt",
            route = "gdt",
            discipline = EngineeringDiscipline.MECHANICAL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "Teknik Çizim & GD&T Araçları",
            subtitleTr = "Geometrik tolerans sembolleri, datum ve yorum referansı",
            standardIds = listOf("ISO_1101"),
            requiredUnitSymbols = listOf("mm")
        ),

        // =========================================================================
        // 2. ELEKTRİK VE ELEKTRONİK (P2 – 10 Aktif Mühendislik Aracı + Motor/Redüktör Köprüsü)
        // =========================================================================
        EngineeringModuleDescriptor(
            moduleKey = "elec_fundamentals",
            route = "elec_fundamentals",
            discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.ELECTRICAL_P2,
            titleTr = "1. Elektriksel Temel Hesaplamalar",
            subtitleTr = "Ohm kanunu (V, I, R), aktif güç (W/kW) ve enerji (kWh/MJ) hesabı",
            standardIds = listOf("ISO_80000"),
            requiredUnitSymbols = listOf("V", "A", "Ω", "W", "kW")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "elec_cable_sizing",
            route = "elec_cable_sizing",
            discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.ELECTRICAL_P2,
            titleTr = "2. Kablo Kesiti Hesaplama",
            subtitleTr = "Bakır/Alüminyum, 1~/3~, döşeme yöntemi, ortam sıcaklığı, gruplama ve ΔU kontrolü",
            standardIds = listOf("IEC_60364", "IEC_60038"),
            requiredUnitSymbols = listOf("mm", "m", "V", "A", "kW", "°C")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "elec_voltage_drop",
            route = "elec_voltage_drop",
            discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.ELECTRICAL_P2,
            titleTr = "3. Gerilim Düşümü Hesaplama",
            subtitleTr = "Tek faz / üç faz ΔU, %ΔU, R/X empedansı ve yük ucu gerilimi",
            standardIds = listOf("IEC_60364", "IEC_60038"),
            requiredUnitSymbols = listOf("V", "A", "m", "Ω", "°C")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "elec_motor",
            route = "elec_motor",
            discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.ELECTRICAL_P2,
            titleTr = "4. Elektrik Motoru Hesaplama",
            subtitleTr = "1~/3~ motor akımı, güç, tork, devir, kayma, verim ve güç faktörü (cosφ)",
            standardIds = listOf("IEC_60034", "IEC_60038"),
            requiredUnitSymbols = listOf("W", "kW", "HP", "V", "A", "Nm", "rpm")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "elec_three_phase",
            route = "elec_three_phase",
            discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.ELECTRICAL_P2,
            titleTr = "5. Üç Fazlı Sistem Hesaplama",
            subtitleTr = "Yıldız/Üçgen hat ve faz gerilimi, P (kW), Q (kVAr), S (kVA) ve cosφ",
            standardIds = listOf("IEC_60038", "ISO_80000"),
            requiredUnitSymbols = listOf("V", "A", "kW")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "elec_transformer",
            route = "elec_transformer",
            discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.ELECTRICAL_P2,
            titleTr = "6. Transformatör Hesaplama",
            subtitleTr = "Primer/sekonder gerilim ve akım, dönüşüm oranı k, P0/Pcu verimi ve uk%",
            standardIds = listOf("IEC_60076", "IEC_60909"),
            requiredUnitSymbols = listOf("V", "A", "W", "kW")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "elec_breaker_selection",
            route = "elec_breaker_selection",
            discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.ELECTRICAL_P2,
            titleTr = "7. Sigorta ve Şalter Seçimi",
            subtitleTr = "Ib ≤ In ≤ Iz kablo koruması, kısa devre Icu ≥ Ik ve koruma koordinasyonu",
            standardIds = listOf("IEC_60364", "IEC_60898", "IEC_60947_2", "IEC_60909"),
            requiredUnitSymbols = listOf("A")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "elec_power_factor",
            route = "elec_power_factor",
            discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.ELECTRICAL_P2,
            titleTr = "8. Güç Faktörü ve Kompanzasyon",
            subtitleTr = "Mevcut cosφ1 → hedef cosφ2 için kVAr kondansatör gücü, ΔI ve C (μF)",
            standardIds = listOf("IEC_61921", "IEC_60038"),
            requiredUnitSymbols = listOf("kW", "V", "A")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "elec_power_energy",
            route = "elec_power_energy",
            discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.ELECTRICAL_P2,
            titleTr = "9. Elektriksel Güç ve Enerji Hesaplama",
            subtitleTr = "DC / 1~ / 3~ aktif-reaktif-görünür güç, kWh tüketim ve tarife hesabı",
            standardIds = listOf("ISO_80000", "IEC_60038"),
            requiredUnitSymbols = listOf("V", "A", "W", "kW")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "elec_resistor_circuit",
            route = "elec_resistor_circuit",
            discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.ELECTRICAL_P2,
            titleTr = "10. Direnç ve Devre Hesaplama",
            subtitleTr = "Seri/paralel eşdeğer direnç, gerilim bölücü ve sıcaklık düzeltmeli iletken direnci",
            standardIds = listOf("ISO_80000"),
            requiredUnitSymbols = listOf("Ω", "V", "A", "m", "°C")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "motor",
            route = "motor",
            discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "Motor & Redüktör Kombine (Mevcut)",
            subtitleTr = "Mevcut elektromekanik motor + redüktör çıkış torku ve devir hesabı",
            standardIds = listOf("IEC_60034"),
            requiredUnitSymbols = listOf("kW", "V", "A", "Nm", "rpm")
        ),

        // =========================================================================
        // 7. İNŞAAT VE YAPI MÜHENDİSLİĞİ (P7 AKTİF modüller – 5 modül)
        // =========================================================================
        EngineeringModuleDescriptor(
            moduleKey = "civil_beam_column_statics",
            route = "civil_beam_column_statics",
            discipline = EngineeringDiscipline.CIVIL_STRUCTURAL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CIVIL_STRUCTURAL_P7,
            titleTr = "1. Statik ve Mukavemet Hesaplamaları",
            subtitleTr = "Kiriş tepkileri, V(x)/M(x) diyagramı, sehim, I_y, W_y, ağırlık merkezi (y_c) ve emniyet katsayısı",
            standardIds = listOf("EN_1990", "TS_EN_1991", "EN_1993"),
            requiredUnitSymbols = listOf("m", "mm", "kN", "kN·m", "MPa", "cm⁴")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "civil_concrete_rebar",
            route = "civil_concrete_rebar",
            discipline = EngineeringDiscipline.CIVIL_STRUCTURAL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CIVIL_STRUCTURAL_P7,
            titleTr = "2. Betonarme Hesaplamaları",
            subtitleTr = "Kiriş/kolon/döşeme ön boyutlandırma, donatı çap/adet/aralık, beton hacmi & çelik ağırlığı",
            standardIds = listOf("TS_500", "TBDY_2018", "EN_1992"),
            requiredUnitSymbols = listOf("mm", "m", "m³", "kg", "kN", "kN·m", "MPa")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "civil_steel_profile",
            route = "civil_steel_profile",
            discipline = EngineeringDiscipline.CIVIL_STRUCTURAL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CIVIL_STRUCTURAL_P7,
            titleTr = "3. Çelik Konstrüksiyon & Profil Kataloğu",
            subtitleTr = "IPE/HEA/HEB/UPN katalog, çekme/basınç/burkulma, profil karşılaştırması ve bulon & kaynak",
            standardIds = listOf("EN_1993", "EN_1993_1_8", "EN_10025"),
            requiredUnitSymbols = listOf("mm", "cm⁴", "kN", "kN·m", "MPa", "kg")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "civil_foundation_soil",
            route = "civil_foundation_soil",
            discipline = EngineeringDiscipline.CIVIL_STRUCTURAL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CIVIL_STRUCTURAL_P7,
            titleTr = "4. Temel ve Zemin Hesaplamaları",
            subtitleTr = "Tekil/sürekli temel alanı, taban basıncı, kalıp/donatı/kazı/dolgu metrajı ve etüt doğrulama kilidi",
            standardIds = listOf("CIVIL_GEOTECH_DATA_GAP", "EN_1997", "TS_500", "TBDY_2018"),
            requiredUnitSymbols = listOf("m", "m²", "m³", "kN", "kN·m", "kPa")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "civil_materials_quantity",
            route = "civil_materials_quantity",
            discipline = EngineeringDiscipline.CIVIL_STRUCTURAL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CIVIL_STRUCTURAL_P7,
            titleTr = "5. Yapı Malzemesi ve Metraj",
            subtitleTr = "Beton, kalıp, donatı, duvar, sıva/boya, şap, seramik/kaplama, fire oranı & toplam keşif özeti",
            standardIds = listOf("TS_500", "TS_EN_1991"),
            requiredUnitSymbols = listOf("m²", "m³", "kg", "ton")
        ),

        // =========================================================================
        // 4. OTOMASYON VE KONTROL (P3 – 10 Modül AKTİF)
        // =========================================================================
        EngineeringModuleDescriptor(
            moduleKey = "auto_plc_io",
            route = "auto_plc_io",
            discipline = EngineeringDiscipline.AUTOMATION_CONTROL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.AUTOMATION_P3,
            titleTr = "PLC Giriş / Çıkış Hesaplama",
            subtitleTr = "DI/DO/AI/AO nokta sayımı, yedek kanal (%) ve modül kapasite özeti",
            standardIds = listOf("IEC_61131_3"),
            requiredUnitSymbols = listOf("mA", "V")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "auto_4_20_ma",
            route = "auto_4_20_ma",
            discipline = EngineeringDiscipline.AUTOMATION_CONTROL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.AUTOMATION_P3,
            titleTr = "4-20 mA Sinyal Hesaplama",
            subtitleTr = "Çift yönlü mA ↔ fiziksel değer, % ölçekleme, döngü direnci & NAMUR NE 43 teşhisi",
            standardIds = listOf("NAMUR_NE43", "IEC_61131_3"),
            requiredUnitSymbols = listOf("mA", "A", "V", "Ω", "bar", "°C")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "auto_0_10_v",
            route = "auto_0_10_v",
            discipline = EngineeringDiscipline.AUTOMATION_CONTROL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.AUTOMATION_P3,
            titleTr = "0-10 V Sinyal Hesaplama",
            subtitleTr = "Giriş gerilimi ↔ fiziksel değer, % skala, 0..27648 ve 12-bit ADC eşdeğeri",
            standardIds = listOf("IEC_61131_3"),
            requiredUnitSymbols = listOf("V", "rpm", "Hz", "°C")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "auto_pid_control",
            route = "auto_pid_control",
            discipline = EngineeringDiscipline.AUTOMATION_CONTROL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.AUTOMATION_P3,
            titleTr = "PID Kontrol Hesaplama (Simülasyon)",
            subtitleTr = "Çevrimdışı ayrık P/I/D çıkışı & 5 adımlı simülasyon (gerçek zamanlı kontrolcü değildir)",
            standardIds = listOf("IEC_61131_3")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "auto_sensor_scaling",
            route = "auto_sensor_scaling",
            discipline = EngineeringDiscipline.AUTOMATION_CONTROL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.AUTOMATION_P3,
            titleTr = "Sensör Ölçeklendirme",
            subtitleTr = "PNP/NPN dijital bağlantı + Nyquist tarama kontrolü ve analog ham ADC ölçekleme",
            standardIds = listOf("IEC_61131_3"),
            requiredUnitSymbols = listOf("mm", "Hz", "V", "mA")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "auto_motor_drive",
            route = "auto_motor_drive",
            discipline = EngineeringDiscipline.AUTOMATION_CONTROL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.AUTOMATION_P3,
            titleTr = "Motor Sürücü (VFD) Hesaplama",
            subtitleTr = "Yük rejimi, ortam/rakım derating, kVA, V/f oranı & alan zayıflama uyarısı",
            standardIds = listOf("IEC_61800", "IEC_60034"),
            requiredUnitSymbols = listOf("kW", "V", "A", "Hz", "rpm", "°C", "m")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "auto_encoder_rpm",
            route = "auto_encoder_rpm",
            discipline = EngineeringDiscipline.AUTOMATION_CONTROL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.AUTOMATION_P3,
            titleTr = "Encoder ve Devir Hesaplama",
            subtitleTr = "PPR, RPM ↔ Hz, 1×/2×/4× kuadratür hızı, açısal & lineer çözünürlük",
            standardIds = listOf("IEC_61131_3"),
            requiredUnitSymbols = listOf("rpm", "Hz", "mm")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "auto_relay_contactor",
            route = "auto_relay_contactor",
            discipline = EngineeringDiscipline.AUTOMATION_CONTROL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.AUTOMATION_P3,
            titleTr = "Röle ve Kontaktör Seçim Yardımcısı",
            subtitleTr = "IEC AC-1/AC-3/AC-15/DC-1/DC-13 kullanım kategorileri, çerçeve & ark koruması",
            standardIds = listOf("IEC_60947_4_1"),
            requiredUnitSymbols = listOf("A", "V")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "auto_industrial_comm",
            route = "auto_industrial_comm",
            discipline = EngineeringDiscipline.AUTOMATION_CONTROL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.AUTOMATION_P3,
            titleTr = "Endüstriyel Haberleşme Araçları",
            subtitleTr = "Çevrimdışı Modbus RTU CRC-16, Modbus TCP, RS-485, PROFINET & EtherNet/IP yardımcısı",
            standardIds = listOf("IEC_61158", "TIA_EIA_485")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "auto_timing",
            route = "auto_timing",
            discipline = EngineeringDiscipline.AUTOMATION_CONTROL,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.AUTOMATION_P3,
            titleTr = "Otomasyon Zamanlama Hesaplama",
            subtitleTr = "En kötü durum PLC tepki süresi, konveyör parça penceresi, kayma ve IEC TON/TOF",
            standardIds = listOf("IEC_61131_3"),
            requiredUnitSymbols = listOf("mm")
        ),

        // =========================================================================
        // 5. HİDROLİK VE PNÖMATİK (Mevcut akışkan modülleri AKTİF + P4 planlı)
        // =========================================================================
        EngineeringModuleDescriptor(
            moduleKey = "pump",
            route = "pump",
            discipline = EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "Pompa Hesaplamaları",
            subtitleTr = "Debi, basma yüksekliği, hidrolik ve mil gücü hesapları",
            standardIds = listOf("ISO_4413"),
            requiredUnitSymbols = listOf("L/min", "m³/h", "bar", "kW")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "pipe",
            route = "pipe",
            discipline = EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "Boru & Basınç Kaybı",
            subtitleTr = "Darcy-Weisbach, Reynolds sayısı, akış rejimi ve kayıp düşümü",
            standardIds = listOf("ISO_4413"),
            requiredUnitSymbols = listOf("mm", "m", "m³/h", "bar", "Pa")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "cylinder",
            route = "cylinder",
            discipline = EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "Piston ve Silindir",
            subtitleTr = "İtme/çekme kuvveti, kurs hacmi, hız ve gereken debi hesabı",
            standardIds = listOf("ISO_4413", "ISO_4414"),
            requiredUnitSymbols = listOf("mm", "bar", "kN", "L/min")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "accumulator",
            route = "accumulator",
            discipline = EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "Hidrolik Akümülatör",
            subtitleTr = "İzotermik ve adyabatik gaz hacmi, P0/P1/P2 basınç sizing",
            standardIds = listOf("ISO_4413"),
            requiredUnitSymbols = listOf("bar", "m³", "°C")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "hyd_valve_orifice_sizing",
            route = "hyd_valve_orifice_sizing",
            discipline = EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.HYDRAULIC_PNEUMATIC_P4,
            titleTr = "Oransal Valf (Kv/Cv) & Pnömatik Hava Tüketimi",
            subtitleTr = "Sıvı/sıkıştırılabilir gaz Kv↔Cv, kritik akış kontrolü, çoklu silindir hava tüketimi ve kompresör ön boyutlandırma",
            standardIds = listOf("IEC_60534", "ISO_4413", "ISO_4414", "ISO_8778"),
            requiredUnitSymbols = listOf("L/min", "m³/h", "bar", "kPa", "°C")
        ),

        // =========================================================================
        // 5. İMALAT VE ÜRETİM (P5 aktif modüller – 5 modül)
        // =========================================================================
        EngineeringModuleDescriptor(
            moduleKey = "mfg_machining_cutting",
            route = "mfg_machining_cutting",
            discipline = EngineeringDiscipline.MANUFACTURING_PRODUCTION,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.MANUFACTURING_P5,
            titleTr = "1. CNC ve Talaşlı İmalat Hesaplama",
            subtitleTr = "Torna & freze kesme hızı (Vc), RPM, Vf, fz, ap/ae, MRR, takım yolu ve işleme süresi",
            standardIds = listOf("DIN_6580", "ISO_286_1"),
            requiredUnitSymbols = listOf("mm", "rpm", "kW")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "mfg_cutting_tools",
            route = "mfg_cutting_tools",
            discipline = EngineeringDiscipline.MANUFACTURING_PRODUCTION,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.MANUFACTURING_P5,
            titleTr = "2. Kesici Takım ve Takım Seçimi",
            subtitleTr = "Matkap Vc/konik giriş, freze ae/D, ISO 1832/13399 parametreleri, malzeme/kaplama ve Taylor takım ömrü/kalibrasyonu",
            standardIds = listOf("ISO_1832", "ISO_13399", "ISO_3685", "DIN_6580", "MFG_TOOL_CATALOG_GAP"),
            requiredUnitSymbols = listOf("mm", "rpm")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "mfg_sheet_bending",
            route = "mfg_sheet_bending",
            discipline = EngineeringDiscipline.MANUFACTURING_PRODUCTION,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.MANUFACTURING_P5,
            titleTr = "3. Sac İşleme ve Büküm Hesaplama",
            subtitleTr = "DIN 6935 açınım boyu (BA/BD/OSSB), K-faktörü, V-kalıp, abkant tonajı ve sac kesim ağırlığı",
            standardIds = listOf("DIN_6935", "EN_10025"),
            requiredUnitSymbols = listOf("mm", "ton", "kN", "MPa", "kg")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "mfg_welding_strength",
            route = "mfg_welding_strength",
            discipline = EngineeringDiscipline.MANUFACTURING_PRODUCTION,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.MANUFACTURING_P5,
            titleTr = "4. Kaynak Mühendisliği",
            subtitleTr = "Köşe/alın kaynak metrajı, boğaz a, malzeme & birim ağırlık (kg/m), dolgu/gaz tüketimi, maliyet & EN 1993-1-8",
            standardIds = listOf("EN_1993_1_8", "ISO_5817", "ISO_3834"),
            requiredUnitSymbols = listOf("mm", "kN", "MPa", "kg", "L/min")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "mfg_production_cost",
            route = "mfg_production_cost",
            discipline = EngineeringDiscipline.MANUFACTURING_PRODUCTION,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.MANUFACTURING_P5,
            titleTr = "5. Üretim ve Maliyet Hesaplama",
            subtitleTr = "Parça başı & toplam süre, fire etkisi, birim/seri maliyet, kapasite ve verimlilik (OEE) analizi",
            standardIds = listOf("ISO_22400_2"),
            requiredUnitSymbols = listOf("kg")
        ),

        // =========================================================================
        // 6. BAKIM VE GÜVENİLİRLİK (P6 AKTİF modüller: 5 aktif araç)
        // =========================================================================
        EngineeringModuleDescriptor(
            moduleKey = "maint_oee_mtbf",
            route = "maint_oee_mtbf",
            discipline = EngineeringDiscipline.MAINTENANCE_RELIABILITY,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.MAINTENANCE_P6,
            titleTr = "1. MTBF, MTTR, Weibull & OEE Analizi",
            subtitleTr = "MTBF, MTTR, MTTF, Kullanılabilirlik, arıza oranı, Weibull R(t)/B10 ve vardiya OEE performansı",
            standardIds = listOf("ISO_14224", "IEC_60300_3_5", "ISO_22400_2"),
            requiredUnitSymbols = listOf("rpm", "h")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "maint_vibration_iso10816",
            route = "maint_vibration_iso10816",
            discipline = EngineeringDiscipline.MAINTENANCE_RELIABILITY,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.MAINTENANCE_P6,
            titleTr = "2. Kestirimci Bakım (Titreşim, FFT & Yağ/Sıcaklık)",
            subtitleTr = "ISO 10816 RMS & Crest Factor, FFT spektrum, BPFO/BPFI/BSF/FTF frekansları, sıcaklık & yağ trendi",
            standardIds = listOf("ISO_10816", "ISO_13373_1", "DIN_51519_LUBRICATION"),
            requiredUnitSymbols = listOf("mm", "mm/s", "Hz", "rpm", "°C", "cSt")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "maint_lubrication_equipment",
            route = "maint_lubrication_equipment",
            discipline = EngineeringDiscipline.MAINTENANCE_RELIABILITY,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.MAINTENANCE_P6,
            titleTr = "3. Yağlama ve Ekipman Takibi",
            subtitleTr = "Rulman gres miktarı & aralığı, yağ türü, çalışma saati takibi, ekipman kartı & yedek parça kayıtları",
            standardIds = listOf("DIN_51519_LUBRICATION", "MAINT_LUBRICANT_CATALOG_GAP"),
            requiredUnitSymbols = listOf("mm", "rpm", "g", "°C", "h")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "maint_planning_calendar",
            route = "maint_planning_calendar",
            discipline = EngineeringDiscipline.MAINTENANCE_RELIABILITY,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.MAINTENANCE_P6,
            titleTr = "4. Bakım Planlama, Kontrol Listeleri & Bildirim",
            subtitleTr = "Günlük/Haftalık/Aylık/Yıllık takvim, kontrol listeleri, bakım geçmişi ve Android hatırlatıcılar",
            standardIds = listOf("ISO_14224"),
            requiredUnitSymbols = listOf("h")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "maint_reports_workorders",
            route = "maint_reports_workorders",
            discipline = EngineeringDiscipline.MAINTENANCE_RELIABILITY,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.MAINTENANCE_P6,
            titleTr = "5. Bakım İş Emirleri, Arıza & PDF Raporları",
            subtitleTr = "Arıza raporu, bakım iş emri, ekipman geçmişi, MTBF/MTTR/OEE özetleri ve PDF dışa aktarma",
            standardIds = listOf("ISO_14224", "ISO_22400_2"),
            requiredUnitSymbols = listOf("h")
        ),

        // =========================================================================
        // 8. ORTAK MÜHENDİSLİK ARAÇLARI (P8 – 8 Aktif Ortak Araç Modülü)
        // =========================================================================
        EngineeringModuleDescriptor(
            moduleKey = "unit_converter",
            route = "unit_converter",
            discipline = EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.SHARED_TOOLS_P8,
            titleTr = "1. Birim Dönüşüm Merkezi",
            subtitleTr = "Uzunluk, alan, hacim (mm³/cm³/L/m³), kütle, kuvvet, tork (Nm/Nmm), basınç/gerilme (Pa..GPa), güç, enerji (Wh/kWh), sıcaklık (°C/°F/K), devir, hız ve debi",
            standardIds = listOf("ISO_80000"),
            requiredUnitSymbols = listOf("mm", "cm", "m", "km", "inch", "feet", "mm²", "cm²", "m²", "mm³", "cm³", "L", "m³", "mg", "g", "kg", "ton", "N", "kN", "kgf", "Nm", "kNm", "Nmm", "Pa", "kPa", "MPa", "GPa", "bar", "psi", "W", "kW", "HP", "J", "kJ", "Wh", "kWh", "°C", "°F", "K", "rpm", "rad/s", "mm/s", "m/s", "km/h", "L/min", "m³/h", "m³/s")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "materials",
            route = "materials",
            discipline = EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.SHARED_TOOLS_P8,
            titleTr = "2. Malzeme ve Standartlar Kütüphanesi",
            subtitleTr = "9 malzeme grubu (84 malzeme) + ISO, DIN, EN, TS, IEC, ASTM standart rehberi & telif şeffaflığı",
            standardIds = listOf("EN_10025", "ISO_286_1", "ISO_898_1", "ASTM_A36", "ASTM_A240", "DIN_EN_1561"),
            requiredUnitSymbols = listOf("MPa", "GPa", "kg", "m³", "°C")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "shared_technical_calcs",
            route = "shared_technical_calcs",
            discipline = EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.SHARED_TOOLS_P8,
            titleTr = "3. Ortak Teknik Hesaplamalar",
            subtitleTr = "Doğrusal enterpolasyon, eğim/oran, yüzde, ağırlıklı ortalama, birim ağırlık, 2D/3D geometri, tolerans farkı, FOS & termal/ISO 286 köprüsü",
            standardIds = listOf("ISO_80000", "ISO_286_1", "EN_1990"),
            requiredUnitSymbols = listOf("mm", "cm²", "cm³", "kg", "MPa", "kN")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "diagrams",
            route = "diagrams",
            discipline = EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.SHARED_TOOLS_P8,
            titleTr = "4. Teknik Çizim ve Diyagramlar",
            subtitleTr = "Fe-C, σ-ε, Young/Sıcaklık grafikleri + Geometrik şekiller, ISO 129 ölçülendirme, ISO 128 kesit & hesap sonuç diyagramları",
            standardIds = listOf("EN_10025", "ISO_1101"),
            requiredUnitSymbols = listOf("mm", "MPa", "°C")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "heat",
            route = "heat",
            discipline = EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "5. Sıcaklık, Isı ve Isıl Genleşme (ΔL)",
            subtitleTr = "Q=mcΔT, doğrusal ısıl genleşme (ΔL = α·L₀·ΔT), Fourier iletimi ve Newton taşınımı",
            standardIds = listOf("ISO_80000"),
            requiredUnitSymbols = listOf("°C", "K", "W", "kW")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "history",
            route = "history",
            discipline = EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "6. Raporlar, PDF Dışa Aktarma ve Geçmiş",
            subtitleTr = "Kayıtlı hesaplamalar, favori filtreleme ve tekil A4 mühendislik PDF çıktıları",
            standardIds = listOf("ISO_80000")
        ),
        EngineeringModuleDescriptor(
            moduleKey = "notes",
            route = "notes",
            discipline = EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "7. Not Defterim",
            subtitleTr = "Teknik saha notları, malzeme/hesap aktarımı, arama, sabitleme ve PDF dışa aktarım"
        ),
        EngineeringModuleDescriptor(
            moduleKey = "shared_formula_audit_pack",
            route = "shared_formula_audit_pack",
            discipline = EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.SHARED_TOOLS_P8,
            titleTr = "8. Proje Klasörleri & Çoklu Rapor Birleştirme",
            subtitleTr = "Kayıtlı hesaplamaları seçip çoklu A4 PDF proje paketi oluşturma, formül denetimi ve Not Defterim'e aktarım",
            standardIds = listOf("ISO_80000")
        ),

        // =========================================================================
        // 9. KAPLAN AI (Mevcut 3 AI modülü AKTİF + çok disiplinli bağlam)
        // =========================================================================
        EngineeringModuleDescriptor(
            moduleKey = "assistant",
            route = "assistant",
            discipline = EngineeringDiscipline.KAPLAN_AI,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "KAPLAN AI Mühendislik Asistanı",
            subtitleTr = "9 disipline uyumlu teknik soru-cevap ve formül rehberi (motor sonucu ile ayrıştırılmış)",
            offlineSupported = false
        ),
        EngineeringModuleDescriptor(
            moduleKey = "part_recognition",
            route = "part_recognition",
            discipline = EngineeringDiscipline.KAPLAN_AI,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "Fotoğraftan Mekanik Parça Tanıma",
            subtitleTr = "Görsel parça analizi ve katalog eşleştirme akışı",
            offlineSupported = false
        ),
        EngineeringModuleDescriptor(
            moduleKey = "pdf_drawing_ai",
            route = "pdf_drawing_ai",
            discipline = EngineeringDiscipline.KAPLAN_AI,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.CORE_P1,
            titleTr = "Teknik PDF ve Çizim Analizi",
            subtitleTr = "Teknik resim, ölçü, tolerans ve belge okuma (OCR + AI)",
            offlineSupported = false
        ),
        EngineeringModuleDescriptor(
            moduleKey = "ai_engine_verification_bridge",
            route = "ai_engine_bridge",
            discipline = EngineeringDiscipline.KAPLAN_AI,
            status = ModuleAvailabilityStatus.ACTIVE_READY,
            targetPhase = PlatformPhase.AI_P9,
            titleTr = "Çok Disiplinli AI & Hesap Motoru Köprüsü",
            subtitleTr = "8 mühendislik disiplininde otomatik algılama, gerçek hesap motoru doğrulaması ve A4 PDF raporlama",
            offlineSupported = false
        )
    )

    fun disciplinesOrdered(): List<EngineeringDiscipline> =
        EngineeringDiscipline.entries.sortedBy { it.orderNumber }

    fun findDisciplineById(id: String): EngineeringDiscipline? =
        EngineeringDiscipline.entries.firstOrNull { it.id == id }

    fun findModule(moduleKey: String): EngineeringModuleDescriptor? =
        modules.firstOrNull { it.moduleKey == moduleKey }

    fun modulesForDiscipline(discipline: EngineeringDiscipline): List<EngineeringModuleDescriptor> =
        modules.filter { it.discipline == discipline }

    fun activeModulesForDiscipline(discipline: EngineeringDiscipline): List<EngineeringModuleDescriptor> =
        modules.filter { it.discipline == discipline && it.status == ModuleAvailabilityStatus.ACTIVE_READY }

    fun plannedModulesForDiscipline(discipline: EngineeringDiscipline): List<EngineeringModuleDescriptor> =
        modules.filter { it.discipline == discipline && it.status == ModuleAvailabilityStatus.PLANNED_PHASE }

    fun allActiveModules(): List<EngineeringModuleDescriptor> =
        modules.filter { it.status == ModuleAvailabilityStatus.ACTIVE_READY }

    fun allPlannedModules(): List<EngineeringModuleDescriptor> =
        modules.filter { it.status == ModuleAvailabilityStatus.PLANNED_PHASE }
}
