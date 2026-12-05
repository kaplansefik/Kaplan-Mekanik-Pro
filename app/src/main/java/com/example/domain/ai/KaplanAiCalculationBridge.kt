package com.example.domain.ai

import com.example.data.db.CalculationEntity
import com.example.data.repository.MaterialRepository
import com.example.domain.automation.AnalogDirection
import com.example.domain.automation.AutomationCalculatorsCore
import com.example.domain.automation.AutomationCalculatorsMotionComm
import com.example.domain.calculations.BearingCalculator
import com.example.domain.calculations.GearCalculator
import com.example.domain.calculations.HydraulicCalculator
import com.example.domain.calculations.MechanicsCalculator
import com.example.domain.calculations.PipeFlowCalculator
import com.example.domain.calculations.ToleranceCalculator
import com.example.domain.calculations.UnitConverterEngine
import com.example.domain.civil.CivilBeamSupportType
import com.example.domain.civil.CivilLoadType
import com.example.domain.civil.CivilSectionShape
import com.example.domain.civil.CivilStaticsCalculator
import com.example.domain.civil.CivilSteelCalculator
import com.example.domain.civil.CivilSteelGrade
import com.example.domain.civil.CivilSteelSectionsCatalog
import com.example.domain.electrical.CableInstallationMethod
import com.example.domain.electrical.ConductorMaterial
import com.example.domain.electrical.ElectricalCalculatorsCore
import com.example.domain.electrical.ElectricalPhaseSystem
import com.example.domain.electrical.FundamentalsSolveMode
import com.example.domain.electrical.InsulationType
import com.example.domain.fluid.FluidFlowUnit
import com.example.domain.fluid.FluidPressureUnit
import com.example.domain.fluid.FluidTemperatureUnit
import com.example.domain.fluid.PneumaticCylinderSpec
import com.example.domain.fluid.ProportionalValveInput
import com.example.domain.fluid.ValveAndPneumaticAirCalculator
import com.example.domain.fluid.ValveCoefficientUnit
import com.example.domain.fluid.ValveServiceType
import com.example.domain.fluid.ValveSolveMode
import com.example.domain.maintenance.ReliabilityWeibullOeeCalculator
import com.example.domain.manufacturing.CncMachiningCalculator
import com.example.domain.manufacturing.CuttingToolCalculator
import com.example.domain.manufacturing.MachiningOperationMode
import com.example.domain.manufacturing.MachiningSolveTarget
import com.example.domain.manufacturing.ProductionCostCalculator
import com.example.domain.manufacturing.SheetMetalBendingCalculator
import com.example.domain.manufacturing.SheetMetalMaterialPreset
import com.example.domain.manufacturing.WeldMaterialPreset
import com.example.domain.manufacturing.WeldingEngineeringCalculator
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringResultOrigin
import com.example.domain.shared.CommonCalcOutcome
import com.example.domain.shared.CommonEngineeringCalculators
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.PI

/**
 * Gerçek mevcut mühendislik hesaplama motorlarından dönen doğrulanmış çıktı paketi.
 * Yapay zekâ yorumundan ve tahminlerinden kesin olarak ayrıştırılır.
 */
data class VerifiedEngineCalculationBundle(
    val discipline: EngineeringDiscipline,
    val moduleKey: String,
    val moduleTitleTr: String,
    val targetRoute: String,
    val origin: EngineeringResultOrigin = EngineeringResultOrigin.ENGINE_VERIFIED,
    val inputs: List<Pair<String, String>>,
    val formulasUsed: List<String>,
    val calculationSteps: List<String>,
    val results: List<Pair<String, String>>,
    val primarySummaryTr: String,
    val technicalExplanationTr: String,
    val standardsUsed: List<String>,
    val assumptions: List<String>,
    val usesExplicitUserInputsOnly: Boolean = true
) {
    fun toAiPromptContext(): String = buildString {
        appendLine("[DOĞRULANMIŞ HESAPLAMA MOTORU ÇIKTISI - DEĞİŞTİRME / ÇELİŞME]")
        appendLine("Modül: $moduleTitleTr ($moduleKey) | Disiplin: ${discipline.titleTr}")
        appendLine("Girdiler: ${inputs.joinToString(", ") { "${it.first}=${it.second}" }}")
        appendLine("Formüller: ${formulasUsed.joinToString("; ")}")
        appendLine("Sonuçlar: ${results.joinToString(", ") { "${it.first}=${it.second}" }}")
        if (standardsUsed.isNotEmpty()) {
            appendLine("Standartlar: ${standardsUsed.joinToString(", ")}")
        }
        if (assumptions.isNotEmpty()) {
            appendLine("Varsayımlar: ${assumptions.joinToString("; ")}")
        }
    }

    fun toCalculationEntity(questionTitle: String): CalculationEntity {
        val cleanTitle = "$moduleTitleTr (${questionTitle.take(36).ifBlank { "KAPLAN AI" }})"
        return CalculationEntity(
            category = discipline.titleTr,
            title = cleanTitle,
            inputSummary = inputs.joinToString(" | ") { "${it.first}: ${it.second}" },
            resultSummary = primarySummaryTr,
            formulaUsed = formulasUsed.joinToString(" ; "),
            calculationSteps = calculationSteps.joinToString("\n"),
            isFavorite = false
        )
    }

    fun serializeJson(): String {
        val root = JSONObject()
        root.put("disciplineId", discipline.id)
        root.put("moduleKey", moduleKey)
        root.put("moduleTitleTr", moduleTitleTr)
        root.put("targetRoute", targetRoute)
        root.put("primarySummaryTr", primarySummaryTr)
        root.put("technicalExplanationTr", technicalExplanationTr)
        root.put("usesExplicitUserInputsOnly", usesExplicitUserInputsOnly)
        root.put("inputs", JSONArray().apply {
            inputs.forEach { (k, v) -> put(JSONObject().put("k", k).put("v", v)) }
        })
        root.put("results", JSONArray().apply {
            results.forEach { (k, v) -> put(JSONObject().put("k", k).put("v", v)) }
        })
        root.put("formulas", JSONArray(formulasUsed))
        root.put("steps", JSONArray(calculationSteps))
        root.put("standards", JSONArray(standardsUsed))
        root.put("assumptions", JSONArray(assumptions))
        return root.toString()
    }

    companion object {
        fun deserializeJson(raw: String): VerifiedEngineCalculationBundle? {
            if (raw.isBlank()) return null
            return runCatching {
                val root = JSONObject(raw)
                val discId = root.optString("disciplineId", EngineeringDiscipline.MECHANICAL.id)
                val discipline = EngineeringDiscipline.entries.firstOrNull { it.id == discId }
                    ?: EngineeringDiscipline.MECHANICAL
                val inputsArr = root.optJSONArray("inputs") ?: JSONArray()
                val inputs = buildList {
                    for (i in 0 until inputsArr.length()) {
                        val o = inputsArr.optJSONObject(i) ?: continue
                        add(o.optString("k") to o.optString("v"))
                    }
                }
                val resArr = root.optJSONArray("results") ?: JSONArray()
                val results = buildList {
                    for (i in 0 until resArr.length()) {
                        val o = resArr.optJSONObject(i) ?: continue
                        add(o.optString("k") to o.optString("v"))
                    }
                }
                fun strList(key: String): List<String> {
                    val a = root.optJSONArray(key) ?: return emptyList()
                    return List(a.length()) { idx -> a.optString(idx) }.filter { it.isNotBlank() }
                }
                VerifiedEngineCalculationBundle(
                    discipline = discipline,
                    moduleKey = root.optString("moduleKey", ""),
                    moduleTitleTr = root.optString("moduleTitleTr", "Hesaplama Motoru"),
                    targetRoute = root.optString("targetRoute", "mechanics"),
                    origin = EngineeringResultOrigin.ENGINE_VERIFIED,
                    inputs = inputs,
                    formulasUsed = strList("formulas"),
                    calculationSteps = strList("steps"),
                    results = results,
                    primarySummaryTr = root.optString("primarySummaryTr", ""),
                    technicalExplanationTr = root.optString("technicalExplanationTr", ""),
                    standardsUsed = strList("standards"),
                    assumptions = strList("assumptions"),
                    usesExplicitUserInputsOnly = root.optBoolean("usesExplicitUserInputsOnly", true)
                )
            }.getOrNull()
        }
    }
}

data class MissingParameterGuidance(
    val discipline: EngineeringDiscipline,
    val moduleKey: String,
    val moduleTitleTr: String,
    val targetRoute: String,
    val missingParameters: List<String>,
    val examplePrompt: String
) {
    fun toPromptNote(): String = buildString {
        appendLine("İlgili Doğrulanmış Modül: $moduleTitleTr ($targetRoute)")
        appendLine("Eksik Sayısal Parametreler: ${missingParameters.joinToString(", ")}")
        append("Örnek Soru Biçimi: \"$examplePrompt\"")
    }

    fun toUserGuidanceText(): String = buildString {
        appendLine("[$moduleTitleTr — Eksik Parametreler]")
        appendLine("Kesin mühendislik hesaplaması için şu değerler eksiktir:")
        missingParameters.forEach { appendLine("• $it") }
        appendLine()
        append("Örnek: \"$examplePrompt\" veya doğrudan '$moduleTitleTr' modülünü açabilirsiniz.")
    }
}

/**
 * Doğal dil sorularındaki sayısal teknik parametreleri mevcut P1-P8 hesaplama motorlarına
 * bağlayan gerçek hesaplama köprüsü.
 * KURAL: Hiçbir formülü burada yeniden yazmaz; doğrudan gerçek domain hesaplayıcılarını çağırır.
 */
object KaplanAiCalculationBridge {

    fun tryEvaluate(
        question: String,
        discipline: EngineeringDiscipline
    ): VerifiedEngineCalculationBundle? {
        val trimmed = question.trim()
        if (trimmed.isBlank()) return null

        // Disiplin spesifik köprüler; ilgili alanda yeterli girdi yoksa null döner
        return when (discipline) {
            EngineeringDiscipline.MECHANICAL -> evaluateMechanical(trimmed)
            EngineeringDiscipline.ELECTRICAL_ELECTRONICS -> evaluateElectrical(trimmed)
            EngineeringDiscipline.HYDRAULIC_PNEUMATIC -> evaluateHydraulicPneumatic(trimmed)
            EngineeringDiscipline.AUTOMATION_CONTROL -> evaluateAutomation(trimmed)
            EngineeringDiscipline.MANUFACTURING_PRODUCTION -> evaluateManufacturing(trimmed)
            EngineeringDiscipline.MAINTENANCE_RELIABILITY -> evaluateMaintenance(trimmed)
            EngineeringDiscipline.CIVIL_STRUCTURAL -> evaluateCivil(trimmed)
            EngineeringDiscipline.SHARED_ENGINEERING_TOOLS -> evaluateSharedTools(trimmed)
            EngineeringDiscipline.KAPLAN_AI -> null
        }
    }

    fun detectMissingParametersHint(
        question: String,
        discipline: EngineeringDiscipline
    ): MissingParameterGuidance? {
        val q = question.trim()
        if (q.isBlank()) return null
        // Sayısal motor zaten tam hesaplama ürettiyse eksik parametre yok
        if (tryEvaluate(q, discipline) != null) return null
        val lower = q.lowercase()
        val asksCalculation = lower.contains("hesap") || lower.contains("bul") || lower.contains("kaç") ||
            lower.contains("boyut") || lower.contains("seçim") || lower.contains("ne olur")

        if (!asksCalculation) return null

        return when (discipline) {
            EngineeringDiscipline.MECHANICAL -> when {
                lower.contains("rulman") || lower.contains("l10") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "bearing",
                    moduleTitleTr = "Rulman Ömür Hesaplama (ISO 281)",
                    targetRoute = "bearing",
                    missingParameters = listOf("Dinamik yük kapasitesi C (kN)", "Radyal yük Fr (kN)", "Çalışma devri n (rpm)"),
                    examplePrompt = "Rulman C=25.5 kN Fr=4.2 kN 1450 rpm L10h hesapla"
                )
                lower.contains("tork") || lower.contains("şaft") || lower.contains("mil") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "mechanics",
                    moduleTitleTr = "Mil Güç & Tork Hesaplama",
                    targetRoute = "mechanics",
                    missingParameters = listOf("Motor/Mil gücü P (kW)", "Çalışma devri n (rpm)"),
                    examplePrompt = "15 kW 1450 rpm mil torku hesapla"
                )
                lower.contains("dişli") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "gear",
                    moduleTitleTr = "Düz Dişli Geometri Hesaplama",
                    targetRoute = "gear",
                    missingParameters = listOf("Modül m (mm)", "Pinyon diş sayısı z1", "Çark diş sayısı z2"),
                    examplePrompt = "Dişli m=3 z1=20 z2=60 5.5 kW 1450 rpm hesapla"
                )
                lower.contains("tolerans") || lower.contains("geçme") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "tolerance",
                    moduleTitleTr = "ISO 286 Tolerans & Geçme Hesaplayıcı",
                    targetRoute = "tolerance",
                    missingParameters = listOf("Nominal çap D (mm)", "Delik/mil sınıfı (ör. H7/g6)"),
                    examplePrompt = "50 mm H7/g6 geçme toleransı hesapla"
                )
                else -> null
            }
            EngineeringDiscipline.ELECTRICAL_ELECTRONICS -> when {
                lower.contains("kablo") || lower.contains("kesit") || lower.contains("gerilim düşüm") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "elec_cable_sizing",
                    moduleTitleTr = "Kablo Kesiti & Gerilim Düşümü",
                    targetRoute = "elec_cable_sizing",
                    missingParameters = listOf("Yük gücü (kW) veya akımı (A)", "Hat uzunluğu L (m)", "Sistem gerilimi (230V / 400V) ve faz sayısı"),
                    examplePrompt = "22 kW 3 faz 400V 45 metre kablo kesiti hesapla"
                )
                lower.contains("ohm") || lower.contains("akım") || lower.contains("güç") || lower.contains("direnç") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "elec_fundamentals",
                    moduleTitleTr = "Elektriksel Temel Hesaplamalar",
                    targetRoute = "elec_fundamentals",
                    missingParameters = listOf("Gerilim U (V)", "Direnç R (Ω) veya Akım I (A)"),
                    examplePrompt = "230V 10 ohm akım ve güç hesapla"
                )
                else -> null
            }
            EngineeringDiscipline.HYDRAULIC_PNEUMATIC -> when {
                lower.contains("valf") || lower.contains("kv") || lower.contains("cv") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "hyd_valve_orifice_sizing",
                    moduleTitleTr = "Oransal Valf (Kv/Cv) Hesaplama",
                    targetRoute = "hyd_valve_orifice_sizing",
                    missingParameters = listOf("Akışkan türü (sıvı/gaz)", "Debi Q (m³/h, L/dk veya Nm³/h)", "Giriş basıncı P1 ve çıkış basıncı P2 (bar)"),
                    examplePrompt = "10 m3/h su P1=6 bar P2=2 bar oransal valf Kv hesapla"
                )
                lower.contains("hava tüketim") || lower.contains("kompresör") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "hyd_valve_orifice_sizing",
                    moduleTitleTr = "Pnömatik Hava Tüketimi",
                    targetRoute = "hyd_valve_orifice_sizing",
                    missingParameters = listOf("Piston çapı D (mm)", "Strok s (mm)", "Çalışma basıncı P (bar)", "Çevrim hızı (çevrim/dk)"),
                    examplePrompt = "63 mm silindir 200 mm strok 6 bar 15 çevrim hava tüketimi hesapla"
                )
                lower.contains("silindir") || lower.contains("piston") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "cylinder",
                    moduleTitleTr = "Silindir Kuvvet Hesaplama",
                    targetRoute = "cylinder",
                    missingParameters = listOf("Piston çapı D (mm)", "Çalışma basıncı P (bar)", "Varsa mil çapı d (mm)"),
                    examplePrompt = "100 mm silindir 40 mm mil 160 bar itme ve çekme hesapla"
                )
                lower.contains("pompa") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "pump",
                    moduleTitleTr = "Pompa Gücü Hesaplama",
                    targetRoute = "pump",
                    missingParameters = listOf("Debi Q (m³/h)", "Manometrik basma yüksekliği H (mss)"),
                    examplePrompt = "25 m3/h debi 45 mss pompa gücü hesapla"
                )
                else -> null
            }
            EngineeringDiscipline.AUTOMATION_CONTROL -> when {
                lower.contains("4-20") || lower.contains("4–20") || lower.contains("0-10") || lower.contains("0–10") || lower.contains("ölçek") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "auto_4_20_ma",
                    moduleTitleTr = "Analog Sinyal (4-20 mA / 0-10 V) Ölçekleme",
                    targetRoute = "auto_4_20_ma",
                    missingParameters = listOf("Okunan sinyal (mA veya V)", "Sensör alt/üst ölçüm aralığı (ör. 0-10 bar)"),
                    examplePrompt = "12 mA 0-10 bar sensör değeri kaç bar?"
                )
                lower.contains("encoder") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "auto_encoder_rpm",
                    moduleTitleTr = "Encoder & Devir Hesaplama",
                    targetRoute = "auto_encoder_rpm",
                    missingParameters = listOf("Encoder çözünürlüğü (PPR)", "Mil devri (rpm)"),
                    examplePrompt = "1024 PPR encoder 1500 rpm frekansı hesapla"
                )
                else -> null
            }
            EngineeringDiscipline.MANUFACTURING_PRODUCTION -> when {
                lower.contains("cnc") || lower.contains("freze") || lower.contains("torna") || lower.contains("kesme hızı") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "mfg_machining_cutting",
                    moduleTitleTr = "CNC & Talaşlı İmalat Hesaplama",
                    targetRoute = "mfg_machining_cutting",
                    missingParameters = listOf("Takım/iş parçası çapı D (mm)", "Kesme hızı Vc (m/dk)", "Varsa ağız sayısı z ve fz (mm/diş)"),
                    examplePrompt = "CNC freze 20 mm Vc=180 m/dk 4 ağız fz=0.08 hesapla"
                )
                lower.contains("taylor") || lower.contains("takım ömrü") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "mfg_cutting_tools",
                    moduleTitleTr = "Kesici Takım & Taylor Ömrü",
                    targetRoute = "mfg_cutting_tools",
                    missingParameters = listOf("Kesme hızı Vc (m/dk)", "Taylor sabiti C", "Taylor üssü n (ör. 0.25)"),
                    examplePrompt = "Taylor takım ömrü Vc=200 m/dk C=350 n=0.25 hesapla"
                )
                lower.contains("sac") || lower.contains("büküm") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "mfg_sheet_bending",
                    moduleTitleTr = "Sac Büküm & Açınım",
                    targetRoute = "mfg_sheet_bending",
                    missingParameters = listOf("Sac kalınlığı t (mm)", "Büküm genişliği (mm)", "Malzeme türü (S235 / 304 / Alüminyum)"),
                    examplePrompt = "3 mm S235 sac büküm 1000 mm genişlik hesapla"
                )
                lower.contains("kaynak") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "mfg_welding_strength",
                    moduleTitleTr = "Kaynak Mühendisliği",
                    targetRoute = "mfg_welding_strength",
                    missingParameters = listOf("Kaynak dikiş uzunluğu (mm)", "Boğaz kalınlığı a veya bacak ölçüsü z (mm)"),
                    examplePrompt = "500 mm boyunda a=4 mm kaynak boğaz ve dolgu hesabı"
                )
                else -> null
            }
            EngineeringDiscipline.MAINTENANCE_RELIABILITY -> when {
                lower.contains("oee") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "maint_oee_mtbf",
                    moduleTitleTr = "OEE & Üretim Verimliliği",
                    targetRoute = "maint_oee_mtbf",
                    missingParameters = listOf("Planlı üretim süresi (dk)", "Plansız duruş (dk)", "İdeal çevrim süresi (sn/adet)", "Toplam üretim adedi"),
                    examplePrompt = "OEE 480 dk vardiya 30 dk duruş 20 sn çevrim 1100 adet"
                )
                lower.contains("mtbf") || lower.contains("mttr") || lower.contains("weibull") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "maint_oee_mtbf",
                    moduleTitleTr = "MTBF / MTTR / Güvenilirlik",
                    targetRoute = "maint_oee_mtbf",
                    missingParameters = listOf("Toplam çalışma süresi (saat)", "Arıza adedi", "Toplam onarım süresi (saat)"),
                    examplePrompt = "2000 saat çalışma 4 arıza 8 saat onarım MTBF hesapla"
                )
                lower.contains("titreşim") || lower.contains("rms") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "maint_vibration_iso10816",
                    moduleTitleTr = "Kestirimci Bakım (ISO 10816 Titreşim)",
                    targetRoute = "maint_vibration_iso10816",
                    missingParameters = listOf("RMS titreşim hızı (mm/s)", "Makine devri (rpm)"),
                    examplePrompt = "3.4 mm/s RMS titreşim 1480 rpm ISO 10816 değerlendir"
                )
                else -> null
            }
            EngineeringDiscipline.CIVIL_STRUCTURAL -> when {
                lower.contains("kiriş") || lower.contains("sehim") || lower.contains("moment") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "civil_beam_column_statics",
                    moduleTitleTr = "Statik & Kiriş Hesaplama",
                    targetRoute = "civil_beam_column_statics",
                    missingParameters = listOf("Kiriş açıklığı L (m)", "Yayılı yük q (kN/m) veya tekil yük P (kN)", "Kesit boyutları (mm)"),
                    examplePrompt = "6 metre basit kiriş 12 kN/m yayılı yük sehim hesapla"
                )
                else -> null
            }
            EngineeringDiscipline.SHARED_ENGINEERING_TOOLS -> when {
                lower.contains("emniyet katsayı") -> MissingParameterGuidance(
                    discipline = discipline,
                    moduleKey = "shared_technical_calcs",
                    moduleTitleTr = "Emniyet Katsayısı Kontrolü",
                    targetRoute = "shared_technical_calcs",
                    missingParameters = listOf("Malzeme akma/sınır dayanımı (MPa)", "Çalışma gerilmesi (MPa)"),
                    examplePrompt = "400 MPa akma 160 MPa çalışma gerilmesi emniyet katsayısı hesapla"
                )
                else -> null
            }
            EngineeringDiscipline.KAPLAN_AI -> null
        }
    }

    private fun evaluateMechanical(q: String): VerifiedEngineCalculationBundle? {
        val lower = q.lowercase()

        // 1. ISO 286 Tolerans & Geçme (ör. "50 mm H7/g6", "Ø40 H7/k6")
        val fitRegex = Regex("""([A-Za-z]{1,2}\d{1,2})\s*/\s*([a-z]{1,2}\d{1,2})""")
        val fitMatch = fitRegex.find(q)
        if (fitMatch != null) {
            val hole = fitMatch.groupValues[1].uppercase(Locale.US)
            val shaft = fitMatch.groupValues[2].lowercase(Locale.US)
            val dia = extractNumberWithUnit(q, listOf("mm", "çap", "d=", "ø")) ?: 50.0
            val usesExplicitDia = extractNumberWithUnit(q, listOf("mm", "çap", "d=", "ø")) != null
            val res = ToleranceCalculator.calculateFit(dia, hole, shaft)
            return VerifiedEngineCalculationBundle(
                discipline = EngineeringDiscipline.MECHANICAL,
                moduleKey = "tolerance",
                moduleTitleTr = "ISO 286 Tolerans & Geçme Hesaplayıcı",
                targetRoute = "tolerance",
                inputs = listOf(
                    "Nominal Çap (D)" to "${fmt(res.nominalDiameter, 1)} mm",
                    "Delik / Mil Geçmesi" to "$hole / $shaft"
                ),
                formulasUsed = listOf(
                    "i = 0.45 · ∛D + 0.001 · D (µm)",
                    "Boşluk = Delik − Mil (Max/Min sınır sapmaları)"
                ),
                calculationSteps = listOf(
                    "1. Delik $hole sapmaları: ES = ${fmt(res.holeEsMicrons, 1)} µm, EI = ${fmt(res.holeEiMicrons, 1)} µm (${fmt(res.holeMinMm, 4)}..${fmt(res.holeMaxMm, 4)} mm)",
                    "2. Mil $shaft sapmaları: es = ${fmt(res.shaftEsMicrons, 1)} µm, ei = ${fmt(res.shaftEiMicrons, 1)} µm (${fmt(res.shaftMinMm, 4)}..${fmt(res.shaftMaxMm, 4)} mm)",
                    "3. Geçme Sınıfı: ${res.fitType.titleTr}"
                ),
                results = buildList {
                    add("Geçme Türü" to res.fitType.titleTr)
                    add("Delik Sınırları" to "${fmt(res.holeMinMm, 4)} .. ${fmt(res.holeMaxMm, 4)} mm")
                    add("Mil Sınırları" to "${fmt(res.shaftMinMm, 4)} .. ${fmt(res.shaftMaxMm, 4)} mm")
                    res.minClearanceMicrons?.let { add("Min / Max Boşluk" to "${fmt(it, 1)} / ${fmt(res.maxClearanceMicrons ?: 0.0, 1)} µm") }
                    res.maxInterferenceMicrons?.let { add("Min / Max Sıkılık" to "${fmt(res.minInterferenceMicrons ?: 0.0, 1)} / ${fmt(it, 1)} µm") }
                },
                primarySummaryTr = "${res.nominalDiameter.toInt()} mm $hole/$shaft → ${res.fitType.titleTr}",
                technicalExplanationTr = res.explanation,
                standardsUsed = listOf("ISO 286-1:2010", "ISO 286-2:2010"),
                assumptions = if (usesExplicitDia) emptyList() else listOf("Çap belirtilmediği için örnek nominal Ø50 mm alındı; gerçek mil çapı için Tolerans modülünden kontrol edin."),
                usesExplicitUserInputsOnly = usesExplicitDia
            )
        }

        // 2. Rulman L10 / L10h (C, Fr veya P, n=RPM)
        if (lower.contains("rulman") || lower.contains("l10")) {
            val cKn = extractNumberWithUnit(q, listOf("c=", "c:", "kn dinamik"))
                ?: extractLabeledNumber(q, "c")
            val frKn = extractNumberWithUnit(q, listOf("fr=", "fr:", "p=", "yük", "kn"))
                ?: extractLabeledNumber(q, "fr")
            val explicitRpm = extractNumberWithUnit(q, listOf("rpm", "d/dk", "devir", "n="))
            val rpm = explicitRpm ?: 1500.0
            if (cKn != null && frKn != null && cKn > 0 && frKn > 0) {
                val res = BearingCalculator.calculateBearingLife(
                    radialLoadFr_kN = frKn,
                    axialLoadFa_kN = 0.0,
                    dynamicRatingC_kN = cKn,
                    staticRatingC0_kN = cKn * 0.65,
                    operatingRpm = rpm
                )
                return VerifiedEngineCalculationBundle(
                    discipline = EngineeringDiscipline.MECHANICAL,
                    moduleKey = "bearing",
                    moduleTitleTr = "Rulman Ömür Hesaplama (ISO 281)",
                    targetRoute = "bearing",
                    inputs = listOf(
                        "Dinamik Yük Kapasitesi (C)" to "${fmt(cKn, 2)} kN",
                        "Radyal Yük (Fr)" to "${fmt(frKn, 2)} kN",
                        "Devir (n)" to "${fmt(rpm, 0)} rpm${if (explicitRpm == null) " (varsayılan)" else ""}"
                    ),
                    formulasUsed = listOf("L₁₀ = (C / P)^p [milyon devir]", "L₁₀h = (10⁶ / (60·n)) · L₁₀ [saat]"),
                    calculationSteps = res.formulaSteps.lines().filter { it.isNotBlank() },
                    results = listOf(
                        "L₁₀ Ömrü" to "${fmt(res.lifeL10RevolutionsMillions, 2)} milyon devir",
                        "L₁₀h Saat Ömrü" to "${fmt(res.lifeL10hHours, 0)} saat",
                        "Eşdeğer Dinamik Yük (P)" to "${fmt(res.equivalentDynamicLoadP_kN, 2)} kN"
                    ),
                    primarySummaryTr = "L₁₀h = ${fmt(res.lifeL10hHours, 0)} saat (${fmt(res.lifeL10RevolutionsMillions, 2)} M dev)",
                    technicalExplanationTr = res.engineeringAdvice,
                    standardsUsed = listOf("ISO 281:2007", "ISO 76:2006"),
                    assumptions = buildList {
                        add("Bilyalı rulman (p = 3.0) ve Fa = 0 kN eksenel yük varsayılmıştır.")
                        if (explicitRpm == null) {
                            add("Devir sayısı belirtilmediği için 1500 rpm örnek değer alındı.")
                        }
                    },
                    usesExplicitUserInputsOnly = (explicitRpm != null)
                )
            }
        }

        // 3. Güç & Tork Hesabı (kW + rpm -> Nm)
        if ((lower.contains("tork") || lower.contains("güç") || lower.contains("mil") || lower.contains("şaft")) &&
            (lower.contains("kw") || lower.contains("rpm") || lower.contains("d/dk"))
        ) {
            val kw = extractNumberWithUnit(q, listOf("kw"))
            val rpm = extractNumberWithUnit(q, listOf("rpm", "d/dk", "devir"))
            if (kw != null && rpm != null && kw > 0 && rpm > 0) {
                val res = MechanicsCalculator.calculatePowerTorque(kw, rpm)
                return VerifiedEngineCalculationBundle(
                    discipline = EngineeringDiscipline.MECHANICAL,
                    moduleKey = "mechanics",
                    moduleTitleTr = "Mil Güç, Tork ve Açısal Hız Hesabı",
                    targetRoute = "mechanics",
                    inputs = listOf(
                        "Güç (P)" to "${fmt(kw, 2)} kW",
                        "Devir (n)" to "${fmt(rpm, 0)} rpm"
                    ),
                    formulasUsed = listOf("ω = 2πn / 60", "T = 9549.3 · P(kW) / n(rpm) [Nm]"),
                    calculationSteps = res.formulaSteps.lines().filter { it.isNotBlank() },
                    results = listOf(
                        "Tork (T)" to "${fmt(res.torqueNm, 2)} Nm (${fmt(res.torqueKgm, 2)} kgf·m)",
                        "Açısal Hız (ω)" to "${fmt(res.angularVelocityRadS, 2)} rad/s",
                        "Metrik Beygir" to "${fmt(res.powerHp, 2)} BG"
                    ),
                    primarySummaryTr = "T = ${fmt(res.torqueNm, 2)} Nm (ω = ${fmt(res.angularVelocityRadS, 2)} rad/s)",
                    technicalExplanationTr = "Sabit güç ve sürekli rejim tork aktarımı için gerçek mil tork değeri hesaplanmıştır.",
                    standardsUsed = listOf("ISO 80000-4", "DIN 743 (Ön yük)"),
                    assumptions = listOf("Darbe/çalışma faktörü KA = 1.0 alınmıştır; dinamik darbeli yüklerde KA uygulayınız.")
                )
            }
        }

        // 4. Düz Dişli Hesabı (modül + z1 + z2)
        if (lower.contains("dişli") && (lower.contains("modül") || lower.contains("m="))) {
            val m = extractNumberWithUnit(q, listOf("modül", "m=", "m:"))
            val z1 = extractNumberWithUnit(q, listOf("z1=", "z1:", "z1"))?.toInt()
            val z2 = extractNumberWithUnit(q, listOf("z2=", "z2:", "z2"))?.toInt()
            if (m != null && z1 != null && z2 != null && m > 0 && z1 >= 6 && z2 >= 6) {
                val powerKw = extractNumberWithUnit(q, listOf("kw")) ?: 5.0
                val rpm = extractNumberWithUnit(q, listOf("rpm", "d/dk")) ?: 1450.0
                val gearRes = GearCalculator.calculateSpurGear(m, z1, z2, rpm, powerKw)
                return VerifiedEngineCalculationBundle(
                    discipline = EngineeringDiscipline.MECHANICAL,
                    moduleKey = "gear",
                    moduleTitleTr = "Düz Dişli Geometri ve Aktarım Hesabı",
                    targetRoute = "gear",
                    inputs = listOf(
                        "Modül (m)" to "${fmt(m, 2)} mm",
                        "Diş Sayıları (z1 / z2)" to "$z1 / $z2",
                        "Giriş (P / n1)" to "${fmt(powerKw, 2)} kW @ ${fmt(rpm, 0)} rpm"
                    ),
                    formulasUsed = listOf("d = m · z", "da = m · (z + 2)", "a = (d1 + d2) / 2", "i = z2 / z1"),
                    calculationSteps = gearRes.formulaSteps.lines().filter { it.isNotBlank() }.take(6),
                    results = listOf(
                        "İletim Oranı (i)" to fmt(gearRes.gearRatio, 3),
                        "Merkez Mesafesi (a)" to "${fmt(gearRes.centerDistanceMm, 2)} mm",
                        "Taksimat Çapları (d1 / d2)" to "${fmt(gearRes.pitchDiameter1Mm, 2)} / ${fmt(gearRes.pitchDiameter2Mm, 2)} mm",
                        "Çıkış Torku (T2)" to "${fmt(gearRes.outputTorqueNm, 2)} Nm"
                    ),
                    primarySummaryTr = "i=${fmt(gearRes.gearRatio, 2)}, a=${fmt(gearRes.centerDistanceMm, 2)} mm, T2=${fmt(gearRes.outputTorqueNm, 1)} Nm",
                    technicalExplanationTr = "ISO 53 standart diş profili (α=20°) esas alınarak hesaplanmıştır.",
                    standardsUsed = listOf("ISO 53", "DIN 3990"),
                    assumptions = listOf("Kavrama açısı α=20°, dişli verimi η=0.98 alınmıştır.")
                )
            }
        }
        return null
    }

    private fun evaluateElectrical(q: String): VerifiedEngineCalculationBundle? {
        val lower = q.lowercase()
        val kw = extractNumberWithUnit(q, listOf("kw"))
        val amps = extractNumberWithUnit(q, listOf("amper", "a)", " a ", "i="))
        val meters = extractNumberWithUnit(q, listOf("metre", " m ", "m,", "l="))
        val volts = extractNumberWithUnit(q, listOf("volt", " v ", "v,", "u="))
        val ohms = extractNumberWithUnit(q, listOf("ohm", "ω", "r="))

        // 1. Kablo Kesiti Hesabı (kW veya A + uzunluk m)
        if ((lower.contains("kablo") || lower.contains("kesit") || lower.contains("gerilim düşüm")) &&
            meters != null && (amps != null || kw != null)
        ) {
            val isThreePhase = lower.contains("3 faz") || lower.contains("üç faz") || (volts ?: 400.0) >= 350.0
            val phase = if (isThreePhase) ElectricalPhaseSystem.THREE_PHASE else ElectricalPhaseSystem.SINGLE_PHASE
            val u = volts ?: phase.defaultVoltageV
            val material = if (lower.contains("alüminyum") || lower.contains("al ")) ConductorMaterial.ALUMINUM else ConductorMaterial.COPPER
            val res = ElectricalCalculatorsCore.calculateCableSizing(
                material = material,
                phaseSystem = phase,
                insulation = InsulationType.PVC_70,
                installationMethod = CableInstallationMethod.B1,
                loadCurrentAmps = amps,
                powerKw = if (amps == null) kw else null,
                voltageVolts = u,
                cosPhi = 0.85,
                lengthMeters = meters,
                maxVoltageDropPercent = 3.0
            )
            if (!res.isValid) return null
            return VerifiedEngineCalculationBundle(
                discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
                moduleKey = res.moduleKey,
                moduleTitleTr = res.titleTr,
                targetRoute = "elec_cable_sizing",
                inputs = res.inputs.map { it.labelTr to it.formattedWithUnit() },
                formulasUsed = res.formulas.map { "${it.nameTr}: ${it.equation}" },
                calculationSteps = res.steps,
                results = res.results.take(6).map { it.labelTr to it.formattedWithUnit() },
                primarySummaryTr = "${res.primaryLabel}: ${res.primaryValue} ${res.primaryUnit}",
                technicalExplanationTr = res.technicalExplanationTr,
                standardsUsed = res.standardReferences,
                assumptions = res.assumptionsAndWarnings
            )
        }

        // 2. Ohm / Temel Güç Hesabı (V & R veya V & I)
        if (volts != null && (ohms != null || amps != null)) {
            val res = if (ohms != null) {
                ElectricalCalculatorsCore.calculateFundamentals(
                    mode = FundamentalsSolveMode.GIVEN_V_AND_R,
                    voltageVolts = volts,
                    resistanceOhms = ohms
                )
            } else {
                ElectricalCalculatorsCore.calculateFundamentals(
                    mode = FundamentalsSolveMode.GIVEN_V_AND_I,
                    voltageVolts = volts,
                    currentAmps = amps
                )
            }
            if (!res.isValid) return null
            return VerifiedEngineCalculationBundle(
                discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
                moduleKey = res.moduleKey,
                moduleTitleTr = res.titleTr,
                targetRoute = "elec_fundamentals",
                inputs = res.inputs.map { it.labelTr to it.formattedWithUnit() },
                formulasUsed = res.formulas.map { "${it.nameTr}: ${it.equation}" },
                calculationSteps = res.steps,
                results = res.results.take(5).map { it.labelTr to it.formattedWithUnit() },
                primarySummaryTr = "${res.primaryLabel}: ${res.primaryValue} ${res.primaryUnit}",
                technicalExplanationTr = res.technicalExplanationTr,
                standardsUsed = res.standardReferences,
                assumptions = res.assumptionsAndWarnings
            )
        }
        return null
    }

    private fun evaluateHydraulicPneumatic(q: String): VerifiedEngineCalculationBundle? {
        val lower = q.lowercase()
        val pressureBar = extractNumberWithUnit(q, listOf("bar"))
        val pistonDia = extractNumberWithUnit(q, listOf("mm", "çap", "d=", "piston"))

        // 0A. Pnömatik Silindir Hava Tüketimi (ISO 8778 / Boyle-Mariotte)
        if ((lower.contains("hava tüketim") || lower.contains("nl/min") || lower.contains("serbest hava") ||
                (lower.contains("çevrim") && lower.contains("silindir"))) &&
            pistonDia != null && pressureBar != null
        ) {
            val stroke = extractNumberWithUnit(q, listOf("strok", "stroke"))
                ?: Regex("""(\d+(?:[.,]\d+)?)\s*mm\s*strok""", RegexOption.IGNORE_CASE).find(q)?.groupValues?.getOrNull(1)?.replace(",", ".")?.toDoubleOrNull()
                ?: 200.0
            val cycles = extractNumberWithUnit(q, listOf("çevrim", "çev/dk", "cycle", "rpm")) ?: 15.0
            val singleActing = lower.contains("tek etkili")
            val rodDia = if (singleActing) 0.0 else (extractNumberWithUnit(q, listOf("mil", "rod")) ?: (pistonDia * 0.32))
            val qty = extractNumberWithUnit(q, listOf("adet"))?.toInt()?.coerceAtLeast(1) ?: 1

            val res = ValveAndPneumaticAirCalculator.calculatePneumaticAirSystem(
                cylinders = listOf(
                    PneumaticCylinderSpec(
                        id = "ai_cyl_1",
                        label = "Silindir #1",
                        isDoubleActing = !singleActing,
                        pistonDiameterMm = pistonDia,
                        rodDiameterMm = rodDia,
                        strokeMm = stroke,
                        cyclesPerMinute = cycles,
                        workingPressure = pressureBar,
                        pressureUnit = FluidPressureUnit.BAR_G,
                        quantity = qty
                    )
                )
            )
            if (res.isValid) {
                return VerifiedEngineCalculationBundle(
                    discipline = EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
                    moduleKey = "hyd_valve_orifice_sizing",
                    moduleTitleTr = "Pnömatik Silindir Hava Tüketimi & Kompresör Ön Hesabı",
                    targetRoute = "hyd_valve_orifice_sizing",
                    inputs = res.inputs.map { it.labelTr to "${it.displayValue} ${it.unitSymbol}".trim() },
                    formulasUsed = res.formulas.map { it.equation },
                    calculationSteps = res.steps,
                    results = res.results.map { it.labelTr to "${it.displayValue} ${it.unitSymbol}".trim() },
                    primarySummaryTr = "${fmt(res.totalNetNlPerMin, 2)} Nl/min (${fmt(res.totalNetNm3PerHour, 3)} Nm³/h) | Kompresör önerisi: ${fmt(res.compressorRequiredNlPerMin, 1)} Nl/min",
                    technicalExplanationTr = res.honestyNoticeTr,
                    standardsUsed = listOf("ISO 4414", "ISO 8778 (ANR)"),
                    assumptions = res.assumptionsAndWarnings
                )
            }
        }

        // 0B. Oransal Valf (Kv / Cv) Hesaplama ve Dönüşüm
        val mentionsValveCoeff = Regex("""\b(?:kv|cv)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower)
        if (lower.contains("oransal valf") || lower.contains("valf") || mentionsValveCoeff) {
            val isGas = lower.contains("hava") || lower.contains("gaz") || lower.contains("azot") ||
                lower.contains("nm3/h") || lower.contains("nm³/h") || lower.contains("nl/min") || lower.contains("scfm")
            val flowNm3h = extractNumberWithUnit(q, listOf("nm3/h", "nm³/h"))
            val flowNlMin = extractNumberWithUnit(q, listOf("nl/min", "nl/dk"))
            val flowScfm = extractNumberWithUnit(q, listOf("scfm"))
            val flowM3hLiquid = extractNumberWithUnit(q, listOf("m3/h", "m³/h"))
            val flowLMinLiquid = extractNumberWithUnit(q, listOf("l/min", "l/dk"))
            val kvNum = extractLabeledNumber(q, "kv") ?: extractNumberWithUnit(q, listOf("kv"))
            val cvNum = extractLabeledNumber(q, "cv") ?: extractNumberWithUnit(q, listOf("cv"))

            val hasFlow = (flowNm3h ?: flowNlMin ?: flowScfm ?: flowM3hLiquid ?: flowLMinLiquid) != null
            if (!hasFlow && (kvNum != null || cvNum != null)) {
                val res = ValveAndPneumaticAirCalculator.calculateProportionalValve(
                    ProportionalValveInput(
                        serviceType = if (isGas) ValveServiceType.GAS else ValveServiceType.LIQUID,
                        solveMode = ValveSolveMode.CONVERT_KV_CV,
                        presetId = if (isGas) "air" else "water",
                        valveCoefficientValue = kvNum ?: cvNum,
                        valveCoefficientUnit = if (kvNum != null) ValveCoefficientUnit.KV else ValveCoefficientUnit.CV
                    )
                )
                if (res.isValid) {
                    return VerifiedEngineCalculationBundle(
                        discipline = EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
                        moduleKey = "hyd_valve_orifice_sizing",
                        moduleTitleTr = "Oransal Valf Kv ↔ Cv Dönüşümü",
                        targetRoute = "hyd_valve_orifice_sizing",
                        inputs = res.inputs.map { it.labelTr to "${it.displayValue} ${it.unitSymbol}".trim() },
                        formulasUsed = res.formulas.map { it.equation },
                        calculationSteps = res.steps,
                        results = res.results.map { it.labelTr to "${it.displayValue} ${it.unitSymbol}".trim() },
                        primarySummaryTr = "Kv = ${fmt(res.kv ?: 0.0, 3)} m³/h | Cv = ${fmt(res.cv ?: 0.0, 3)} US gpm",
                        technicalExplanationTr = res.honestyNoticeTr,
                        standardsUsed = listOf("IEC 60534-2-1 / VDI 2173"),
                        assumptions = res.assumptionsAndWarnings
                    )
                }
            }

            if (hasFlow && pressureBar != null) {
                val p1Extract = extractLabeledNumber(q, "p1") ?: extractNumberWithUnit(q, listOf("p1=", "p1:"))
                val p2Extract = extractLabeledNumber(q, "p2") ?: extractNumberWithUnit(q, listOf("p2=", "p2:"))
                val p1Val = p1Extract ?: pressureBar
                val p2Val = p2Extract ?: if (isGas) 0.0 else 0.0
                val (fVal, fUnit) = when {
                    flowNm3h != null -> flowNm3h to FluidFlowUnit.NM3_H
                    flowNlMin != null -> flowNlMin to FluidFlowUnit.NL_MIN
                    flowScfm != null -> flowScfm to FluidFlowUnit.SCFM
                    flowM3hLiquid != null -> flowM3hLiquid to FluidFlowUnit.M3_H
                    else -> (flowLMinLiquid ?: 0.0) to FluidFlowUnit.L_MIN
                }
                val res = ValveAndPneumaticAirCalculator.calculateProportionalValve(
                    ProportionalValveInput(
                        serviceType = if (isGas) ValveServiceType.GAS else ValveServiceType.LIQUID,
                        solveMode = ValveSolveMode.SOLVE_KV_CV,
                        presetId = if (isGas) "air" else "water",
                        flowValue = fVal,
                        flowUnit = fUnit,
                        inletPressure = p1Val,
                        outletPressure = p2Val,
                        pressureUnit = FluidPressureUnit.BAR_G,
                        temperature = 20.0,
                        temperatureUnit = FluidTemperatureUnit.CELSIUS,
                        densityKgM3 = if (isGas) 1.293 else 1000.0
                    )
                )
                if (res.isValid) {
                    return VerifiedEngineCalculationBundle(
                        discipline = EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
                        moduleKey = "hyd_valve_orifice_sizing",
                        moduleTitleTr = "Oransal Valf (Kv / Cv) Ön Boyutlandırma",
                        targetRoute = "hyd_valve_orifice_sizing",
                        inputs = res.inputs.map { it.labelTr to "${it.displayValue} ${it.unitSymbol}".trim() },
                        formulasUsed = res.formulas.map { it.equation },
                        calculationSteps = res.steps,
                        results = res.results.map { it.labelTr to "${it.displayValue} ${it.unitSymbol}".trim() },
                        primarySummaryTr = "Gerekli Kv = ${fmt(res.kv ?: 0.0, 3)} m³/h (Cv = ${fmt(res.cv ?: 0.0, 3)}) | ${res.statusBadgeTr}",
                        technicalExplanationTr = res.honestyNoticeTr,
                        standardsUsed = listOf("IEC 60534-2-1 / VDI 2173", "ISO 4413 / ISO 4414"),
                        assumptions = res.assumptionsAndWarnings
                    )
                }
            }
        }

        // 1. Silindir itme / çekme kuvveti
        if ((lower.contains("silindir") || lower.contains("piston")) && pressureBar != null && pistonDia != null) {
            val rodDia = extractNumberWithUnit(q, listOf("mil", "rod")) ?: (pistonDia * 0.5)
            val stroke = extractNumberWithUnit(q, listOf("strok", "stroke")) ?: 250.0
            val res = HydraulicCalculator.calculateCylinder(
                pistonDiameterMm = pistonDia,
                rodDiameterMm = rodDia,
                strokeMm = stroke,
                pressureBar = pressureBar,
                isDoubleActing = true
            )
            return VerifiedEngineCalculationBundle(
                discipline = EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
                moduleKey = "cylinder",
                moduleTitleTr = "Hidrolik / Pnömatik Silindir Kuvvet Hesabı",
                targetRoute = "cylinder",
                inputs = listOf(
                    "Piston Çapı (D)" to "${fmt(res.pistonDiameterMm, 1)} mm",
                    "Mil Çapı (d)" to "${fmt(res.rodDiameterMm, 1)} mm",
                    "Basınç (P)" to "${fmt(res.pressureBar, 1)} bar"
                ),
                formulasUsed = listOf("F_itme = P · (π·D²/4)", "F_çekme = P · (π·(D²−d²)/4)"),
                calculationSteps = res.formulaSteps.lines().filter { it.isNotBlank() },
                results = listOf(
                    "İtme Kuvveti" to "${fmt(res.pushForceKn, 2)} kN (${fmt(res.pushForceKg, 0)} kgf)",
                    "Çekme Kuvveti" to "${fmt(res.pullForceKn, 2)} kN (${fmt(res.pullForceKg, 0)} kgf)",
                    "Piston Hızı (t=2s)" to "${fmt(res.speedMPerSec, 2)} m/s"
                ),
                primarySummaryTr = "İtme: ${fmt(res.pushForceKn, 2)} kN | Çekme: ${fmt(res.pullForceKn, 2)} kN",
                technicalExplanationTr = "Teorik basınç alanı üzerinden itme ve mil tarafı çekme kuvvetleri hesaplanmıştır.",
                standardsUsed = listOf("ISO 4413 (Hidrolik)", "ISO 4414 (Pnömatik)"),
                assumptions = listOf("Sürtünme verimi (%90–95) hariç teorik kuvvettir.")
            )
        }

        // 2. Pompa hidrolik & mil gücü (m³/h + m)
        val flowM3h = extractNumberWithUnit(q, listOf("m3/h", "m³/h"))
        val headM = extractNumberWithUnit(q, listOf("mss", "basma", "yükseklik", " h="))
        if ((lower.contains("pompa") || lower.contains("basma")) && flowM3h != null && headM != null) {
            val res = HydraulicCalculator.calculatePump(flowM3PerHour = flowM3h, headMeters = headM)
            return VerifiedEngineCalculationBundle(
                discipline = EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
                moduleKey = "pump",
                moduleTitleTr = "Pompa Hidrolik & Mil Gücü Hesabı",
                targetRoute = "pump",
                inputs = listOf(
                    "Debi (Q)" to "${fmt(res.flowM3PerHour, 2)} m³/h",
                    "Basma Yüksekliği (H)" to "${fmt(res.headMeters, 1)} m"
                ),
                formulasUsed = listOf("P_hid = ρ·g·Q·H", "P_mil = P_hid / η_pompa"),
                calculationSteps = res.formulaSteps.lines().filter { it.isNotBlank() }.take(5),
                results = listOf(
                    "Hidrolik Güç" to "${fmt(res.hydraulicPowerKw, 2)} kW",
                    "Pompa Mil Gücü (η=%75)" to "${fmt(res.shaftPowerKw, 2)} kW",
                    "Motor Giriş Gücü (η=%90)" to "${fmt(res.electricMotorInputKw, 2)} kW",
                    "Basınç Farkı" to "${fmt(res.pressureDiffBar, 2)} bar"
                ),
                primarySummaryTr = "P_mil = ${fmt(res.shaftPowerKw, 2)} kW | P_motor = ${fmt(res.electricMotorInputKw, 2)} kW",
                technicalExplanationTr = res.pumpTypeRecommendation,
                standardsUsed = listOf("ISO 9906"),
                assumptions = listOf("Akışkan su (ρ=1000 kg/m³), η_pompa=%75, η_motor=%90 varsayılmıştır.")
            )
        }

        // 3. Boru basınç kaybı
        if ((lower.contains("boru") || lower.contains("darcy")) && pistonDia != null && flowM3h != null) {
            val lenM = extractNumberWithUnit(q, listOf("metre", "l=")) ?: 50.0
            val res = PipeFlowCalculator.calculatePipeLoss(
                innerDiameterMm = pistonDia,
                lengthMeters = lenM,
                flowRateM3PerHour = flowM3h
            )
            return VerifiedEngineCalculationBundle(
                discipline = EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
                moduleKey = "pipe",
                moduleTitleTr = "Boru Akış & Basınç Kaybı (Darcy-Weisbach)",
                targetRoute = "pipe",
                inputs = listOf(
                    "İç Çap (d)" to "${fmt(res.innerDiameterMm, 1)} mm",
                    "Hat Uzunluğu (L)" to "${fmt(res.lengthMeters, 1)} m",
                    "Debi (Q)" to "${fmt(res.flowRateM3PerHour, 2)} m³/h"
                ),
                formulasUsed = listOf("Re = v·d/ν", "hf = f·(L/d)·(v²/2g)"),
                calculationSteps = res.formulaSteps.lines().filter { it.isNotBlank() }.take(5),
                results = listOf(
                    "Akış Hızı (v)" to "${fmt(res.flowVelocityMPerSec, 2)} m/s",
                    "Reynolds (Re)" to "${fmt(res.reynoldsNumber, 0)} (${res.flowRegime.titleTr})",
                    "Toplam Basınç Kaybı" to "${fmt(res.totalLossBar, 3)} bar (${fmt(res.totalLossMeters, 2)} mSS)"
                ),
                primarySummaryTr = "ΔP = ${fmt(res.totalLossBar, 3)} bar | v = ${fmt(res.flowVelocityMPerSec, 2)} m/s",
                technicalExplanationTr = "Colebrook/Haaland sürtünme faktörü ile hesaplanmıştır.",
                standardsUsed = listOf("ISO 4413", "Darcy-Weisbach"),
                assumptions = listOf("20 °C su (1.0 cSt), ticari çelik boru (ε = 0.045 mm).")
            )
        }
        return null
    }

    private fun evaluateAutomation(q: String): VerifiedEngineCalculationBundle? {
        val lower = q.lowercase()
        // 1. 4-20 mA Sinyal Hesaplama (örn: "12 mA 0-10 bar arası kaç bar?")
        val ma = extractNumberWithUnit(q, listOf("ma"))
        val rangePair = Regex("""(-?\d+(?:[.,]\d+)?)\s*[-–..]\s*(-?\d+(?:[.,]\d+)?)""").find(q)
        if ((lower.contains("4-20") || lower.contains("4–20") || ma != null) && ma != null && ma in 0.0..24.0) {
            val minRange = rangePair?.groupValues?.getOrNull(1)?.replace(",", ".")?.toDoubleOrNull() ?: 0.0
            val maxRange = rangePair?.groupValues?.getOrNull(2)?.replace(",", ".")?.toDoubleOrNull() ?: 10.0
            val safeMax = if (maxRange <= minRange) minRange + 10.0 else maxRange
            val res = AutomationCalculatorsCore.calculate4To20Ma(
                direction = AnalogDirection.SIGNAL_TO_PHYSICAL,
                inputSignalOrValue = ma,
                rangeMin = minRange,
                rangeMax = safeMax,
                engineeringUnit = if (lower.contains("bar")) "bar" else "birim"
            )
            if (!res.isValid) return null
            return VerifiedEngineCalculationBundle(
                discipline = EngineeringDiscipline.AUTOMATION_CONTROL,
                moduleKey = res.moduleKey,
                moduleTitleTr = res.titleTr,
                targetRoute = "auto_4_20_ma",
                inputs = res.inputs.map { it.labelTr to it.formattedWithUnit() },
                formulasUsed = res.formulas.map { "${it.nameTr}: ${it.equation}" },
                calculationSteps = res.steps,
                results = res.results.take(5).map { it.labelTr to it.formattedWithUnit() },
                primarySummaryTr = "${res.primaryLabel}: ${res.primaryValue} ${res.primaryUnit}",
                technicalExplanationTr = res.technicalExplanationTr,
                standardsUsed = res.standardReferences,
                assumptions = res.assumptionsAndWarnings
            )
        }

        // 1B. 0-10 V Sinyal Hesaplama (örn: "5 V 0-1500 rpm kaç rpm?")
        val voltsSignal = extractNumberWithUnit(q, listOf("volt", " v ", "v,"))
        if ((lower.contains("0-10") || lower.contains("0–10")) && voltsSignal != null && voltsSignal in 0.0..12.0) {
            val minRange = rangePair?.groupValues?.getOrNull(1)?.replace(",", ".")?.toDoubleOrNull() ?: 0.0
            val maxRange = rangePair?.groupValues?.getOrNull(2)?.replace(",", ".")?.toDoubleOrNull() ?: 100.0
            val safeMax = if (maxRange <= minRange) minRange + 100.0 else maxRange
            val res = AutomationCalculatorsCore.calculate0To10V(
                direction = AnalogDirection.SIGNAL_TO_PHYSICAL,
                inputVoltageOrValue = voltsSignal,
                rangeMin = minRange,
                rangeMax = safeMax,
                engineeringUnit = when {
                    lower.contains("rpm") -> "rpm"
                    lower.contains("bar") -> "bar"
                    lower.contains("hz") -> "Hz"
                    else -> "birim"
                }
            )
            if (res.isValid) {
                return VerifiedEngineCalculationBundle(
                    discipline = EngineeringDiscipline.AUTOMATION_CONTROL,
                    moduleKey = res.moduleKey,
                    moduleTitleTr = res.titleTr,
                    targetRoute = "auto_0_10_v",
                    inputs = res.inputs.map { it.labelTr to it.formattedWithUnit() },
                    formulasUsed = res.formulas.map { "${it.nameTr}: ${it.equation}" },
                    calculationSteps = res.steps,
                    results = res.results.take(5).map { it.labelTr to it.formattedWithUnit() },
                    primarySummaryTr = "${res.primaryLabel}: ${res.primaryValue} ${res.primaryUnit}",
                    technicalExplanationTr = res.technicalExplanationTr,
                    standardsUsed = res.standardReferences,
                    assumptions = res.assumptionsAndWarnings,
                    usesExplicitUserInputsOnly = (rangePair != null)
                )
            }
        }

        // 2. Encoder PPR + RPM
        val ppr = extractNumberWithUnit(q, listOf("ppr"))?.toInt()
        val rpm = extractNumberWithUnit(q, listOf("rpm", "d/dk", "devir"))
        if (lower.contains("encoder") && ppr != null && rpm != null && ppr > 0) {
            val res = AutomationCalculatorsMotionComm.calculateEncoderRpm(ppr = ppr, rpmOrFrequencyInput = rpm)
            if (!res.isValid) return null
            return VerifiedEngineCalculationBundle(
                discipline = EngineeringDiscipline.AUTOMATION_CONTROL,
                moduleKey = res.moduleKey,
                moduleTitleTr = res.titleTr,
                targetRoute = "auto_encoder_rpm",
                inputs = res.inputs.map { it.labelTr to it.formattedWithUnit() },
                formulasUsed = res.formulas.map { "${it.nameTr}: ${it.equation}" },
                calculationSteps = res.steps,
                results = res.results.take(5).map { it.labelTr to it.formattedWithUnit() },
                primarySummaryTr = "${res.primaryLabel}: ${res.primaryValue} ${res.primaryUnit}",
                technicalExplanationTr = res.technicalExplanationTr,
                standardsUsed = res.standardReferences,
                assumptions = res.assumptionsAndWarnings
            )
        }
        return null
    }

    private fun evaluateManufacturing(q: String): VerifiedEngineCalculationBundle? {
        val lower = q.lowercase()
        // 1. CNC Kesme Hızı -> RPM & İlerleme
        if (lower.contains("cnc") || lower.contains("freze") || lower.contains("torna") || lower.contains("kesme hızı")) {
            val vc = extractNumberWithUnit(q, listOf("m/dk", "m/min", "vc=", "vc:"))
            val dia = extractNumberWithUnit(q, listOf("mm", "çap", "ø", "d="))
            if (vc != null && dia != null && vc > 0 && dia > 0) {
                val isTurning = lower.contains("torna")
                val flutes = extractNumberWithUnit(q, listOf("ağız", "diş", "z="))?.toInt() ?: 4
                val fz = extractNumberWithUnit(q, listOf("fz=", "mm/diş", "fn=")) ?: 0.08
                val res = CncMachiningCalculator.calculate(
                    CncMachiningCalculator.MachiningRequest(
                        operationMode = if (isTurning) MachiningOperationMode.TURNING else MachiningOperationMode.MILLING,
                        solveTarget = MachiningSolveTarget.SOLVE_RPM_AND_FEED_FROM_VC,
                        diameterInput = dia,
                        cuttingSpeedInput = vc,
                        fluteCount = flutes.coerceAtLeast(1),
                        feedPerToothOrRevInput = fz
                    )
                )
                if (!res.isValid) return null
                return VerifiedEngineCalculationBundle(
                    discipline = EngineeringDiscipline.MANUFACTURING_PRODUCTION,
                    moduleKey = res.moduleKey,
                    moduleTitleTr = res.titleTr,
                    targetRoute = "mfg_machining_cutting",
                    inputs = res.inputs.take(5).map { it.labelTr to it.formattedWithUnit() },
                    formulasUsed = res.formulas.map { "${it.nameTr}: ${it.equation}" },
                    calculationSteps = res.steps.take(5),
                    results = res.results.take(6).map { it.labelTr to it.formattedWithUnit() },
                    primarySummaryTr = "${res.primaryLabel}: ${res.primaryValue} ${res.primaryUnit}",
                    technicalExplanationTr = res.technicalExplanationTr,
                    standardsUsed = res.standardReferences,
                    assumptions = res.assumptionsAndWarnings
                )
            }
        }

        // 2. Taylor Takım Ömrü
        if (lower.contains("taylor") || lower.contains("takım ömrü")) {
            val vc = extractNumberWithUnit(q, listOf("m/dk", "m/min", "vc=", "vc:"))
            val cVal = extractNumberWithUnit(q, listOf("c=", "c:"))
            val nVal = extractNumberWithUnit(q, listOf("n=", "n:")) ?: 0.25
            if (vc != null && cVal != null && vc > 0 && cVal > 0 && nVal > 0 && nVal < 1.0) {
                val res = CuttingToolCalculator.calculateTaylorToolLife(
                    CuttingToolCalculator.TaylorLifeRequest(
                        cuttingSpeedMMin = vc,
                        taylorConstantC = cVal,
                        taylorExponentN = nVal,
                        compareNewCuttingSpeedMMin = null
                    )
                )
                if (!res.isValid) return null
                return VerifiedEngineCalculationBundle(
                    discipline = EngineeringDiscipline.MANUFACTURING_PRODUCTION,
                    moduleKey = res.moduleKey,
                    moduleTitleTr = res.titleTr,
                    targetRoute = "mfg_cutting_tools",
                    inputs = res.inputs.take(5).map { it.labelTr to it.formattedWithUnit() },
                    formulasUsed = res.formulas.map { "${it.nameTr}: ${it.equation}" },
                    calculationSteps = res.steps.take(5),
                    results = res.results.take(6).map { it.labelTr to it.formattedWithUnit() },
                    primarySummaryTr = "${res.primaryLabel}: ${res.primaryValue} ${res.primaryUnit}",
                    technicalExplanationTr = res.technicalExplanationTr,
                    standardsUsed = res.standardReferences,
                    assumptions = res.assumptionsAndWarnings
                )
            }
        }

        // 3. Kaynak Metraj, Birim Ağırlık & Dolgu Tüketimi
        if (lower.contains("kaynak") && (lower.contains("boğaz") || lower.contains("bacak") || lower.contains("dolgu") || lower.contains("birim ağırlık") || lower.contains("tel"))) {
            val lenMm = extractNumberWithUnit(q, listOf("mm", "lw=", "boy"))
            val filletZ = extractNumberWithUnit(q, listOf("z=", "bacak", "a=", "boğaz"))
            if (lenMm != null && filletZ != null && lenMm > 0 && filletZ > 0) {
                val isThroat = lower.contains("a=") || lower.contains("boğaz")
                val matPreset = when {
                    lower.contains("paslanmaz") || lower.contains("308") || lower.contains("316") -> WeldMaterialPreset.STAINLESS_308_316
                    lower.contains("alüminyum") -> WeldMaterialPreset.ALUMINUM_4043_5356
                    else -> WeldMaterialPreset.CARBON_STEEL
                }
                val res = WeldingEngineeringCalculator.calculate(
                    WeldingEngineeringCalculator.WeldingRequest(
                        continuousLengthMm = lenMm,
                        filletInputIsThroatA = isThroat,
                        filletSizeMm = filletZ,
                        materialPreset = matPreset
                    )
                )
                if (!res.isValid) return null
                return VerifiedEngineCalculationBundle(
                    discipline = EngineeringDiscipline.MANUFACTURING_PRODUCTION,
                    moduleKey = res.moduleKey,
                    moduleTitleTr = res.titleTr,
                    targetRoute = "mfg_welding_strength",
                    inputs = res.inputs.take(5).map { it.labelTr to it.formattedWithUnit() },
                    formulasUsed = res.formulas.map { "${it.nameTr}: ${it.equation}" },
                    calculationSteps = res.steps.take(5),
                    results = res.results.take(6).map { it.labelTr to it.formattedWithUnit() },
                    primarySummaryTr = "${res.primaryLabel}: ${res.primaryValue} ${res.primaryUnit}",
                    technicalExplanationTr = res.technicalExplanationTr,
                    standardsUsed = res.standardReferences,
                    assumptions = res.assumptionsAndWarnings
                )
            }
        }

        // 4. Sac Büküm, Açınım & Kesim Ağırlığı
        if (lower.contains("sac") || lower.contains("büküm") || lower.contains("abkant")) {
            val t = extractNumberWithUnit(q, listOf("mm", "kalınlık", "t="))
            if (t != null && t in 0.3..30.0) {
                val widthMm = extractNumberWithUnit(q, listOf("w=", "genişlik", "lb="))
                val mat = when {
                    lower.contains("paslanmaz") || lower.contains("304") -> SheetMetalMaterialPreset.STAINLESS_304
                    lower.contains("alüminyum") || lower.contains("5052") -> SheetMetalMaterialPreset.ALUMINUM_5052_5754
                    else -> SheetMetalMaterialPreset.S235_LOW_CARBON
                }
                val res = SheetMetalBendingCalculator.calculate(
                    SheetMetalBendingCalculator.BendingRequest(
                        materialPreset = mat,
                        thicknessMm = t,
                        insideRadiusMm = t,
                        blankWidthMm = widthMm
                    )
                )
                if (!res.isValid) return null
                return VerifiedEngineCalculationBundle(
                    discipline = EngineeringDiscipline.MANUFACTURING_PRODUCTION,
                    moduleKey = res.moduleKey,
                    moduleTitleTr = res.titleTr,
                    targetRoute = "mfg_sheet_bending",
                    inputs = res.inputs.take(5).map { it.labelTr to it.formattedWithUnit() },
                    formulasUsed = res.formulas.map { "${it.nameTr}: ${it.equation}" },
                    calculationSteps = res.steps.take(5),
                    results = res.results.take(6).map { it.labelTr to it.formattedWithUnit() },
                    primarySummaryTr = "${res.primaryLabel}: ${res.primaryValue} ${res.primaryUnit}",
                    technicalExplanationTr = res.technicalExplanationTr,
                    standardsUsed = res.standardReferences,
                    assumptions = res.assumptionsAndWarnings,
                    usesExplicitUserInputsOnly = false
                )
            }
        }

        // 5. Üretim Planlama, Fire & Verimlilik
        if ((lower.contains("üretim") || lower.contains("çevrim") || lower.contains("fire")) &&
            (lower.contains("adet") || lower.contains("süre") || lower.contains("verimlilik"))
        ) {
            val qty = extractNumberWithUnit(q, listOf("adet", "parça"))?.toInt()
            val cycleSec = extractNumberWithUnit(q, listOf("sn", "saniye", "çevrim"))
            if (qty != null && cycleSec != null && qty > 0 && cycleSec > 0) {
                val scrapPct = extractNumberWithUnit(q, listOf("fire", "%")) ?: 3.0
                val res = ProductionCostCalculator.calculate(
                    ProductionCostCalculator.ProductionCostRequest(
                        lotGoodQuantity = qty,
                        cycleTimeSec = cycleSec,
                        scrapRatePercent = scrapPct.coerceIn(0.0, 95.0)
                    )
                )
                if (!res.isValid) return null
                return VerifiedEngineCalculationBundle(
                    discipline = EngineeringDiscipline.MANUFACTURING_PRODUCTION,
                    moduleKey = res.moduleKey,
                    moduleTitleTr = res.titleTr,
                    targetRoute = "mfg_production_cost",
                    inputs = res.inputs.take(5).map { it.labelTr to it.formattedWithUnit() },
                    formulasUsed = res.formulas.map { "${it.nameTr}: ${it.equation}" },
                    calculationSteps = res.steps.take(5),
                    results = res.results.take(6).map { it.labelTr to it.formattedWithUnit() },
                    primarySummaryTr = "${res.primaryLabel}: ${res.primaryValue} ${res.primaryUnit}",
                    technicalExplanationTr = res.technicalExplanationTr,
                    standardsUsed = res.standardReferences,
                    assumptions = res.assumptionsAndWarnings,
                    usesExplicitUserInputsOnly = false
                )
            }
        }
        return null
    }

    private fun evaluateMaintenance(q: String): VerifiedEngineCalculationBundle? {
        val lower = q.lowercase()

        // 1. OEE Hesaplama (vardiya dk + duruş dk + çevrim sn + adet)
        if (lower.contains("oee")) {
            val planMin = extractNumberWithUnit(q, listOf("dk", "dak", "dakika", "vardiya"))
            val downMin = extractNumberWithUnit(q, listOf("duruş", "arıza")) ?: 30.0
            val cycleSec = extractNumberWithUnit(q, listOf("sn", "saniye", "çevrim"))
            val units = extractNumberWithUnit(q, listOf("adet", "parça", "üretim"))?.toInt()
            val badUnits = extractNumberWithUnit(q, listOf("hatalı", "hurda"))?.toInt() ?: 0
            if (planMin != null && cycleSec != null && units != null && planMin > downMin && units > 0) {
                val res = ReliabilityWeibullOeeCalculator.calculateOee(
                    ReliabilityWeibullOeeCalculator.OeeRequest(
                        plannedProductionMinutes = planMin,
                        unplannedDowntimeMinutes = downMin,
                        idealCycleTimeSecPerUnit = cycleSec,
                        totalProducedUnits = units,
                        defectiveUnits = badUnits.coerceIn(0, units)
                    )
                )
                if (res.isValid) {
                    return VerifiedEngineCalculationBundle(
                        discipline = EngineeringDiscipline.MAINTENANCE_RELIABILITY,
                        moduleKey = res.moduleKey,
                        moduleTitleTr = res.titleTr,
                        targetRoute = "maint_oee_mtbf",
                        inputs = res.inputs.take(6).map { it.labelTr to it.formattedWithUnit() },
                        formulasUsed = res.formulas.map { "${it.nameTr}: ${it.equation}" },
                        calculationSteps = res.steps.take(6),
                        results = res.results.take(8).map { it.labelTr to it.formattedWithUnit() },
                        primarySummaryTr = "${res.primaryLabel}: ${res.primaryValue} ${res.primaryUnit}".trim(),
                        technicalExplanationTr = res.technicalExplanationTr,
                        standardsUsed = res.standardReferences,
                        assumptions = res.assumptionsAndWarnings
                    )
                }
            }
        }

        // 2. ISO 10816 Titreşim Şiddeti Değerlendirmesi (mm/s)
        if (lower.contains("titreşim") || lower.contains("rms") || lower.contains("iso 10816")) {
            val rms = extractNumberWithUnit(q, listOf("mm/s", "rms"))
            val rpm = extractNumberWithUnit(q, listOf("rpm", "d/dk")) ?: 1480.0
            if (rms != null && rms > 0.0) {
                val res = com.example.domain.maintenance.PredictiveMaintenanceCalculator.evaluateVibrationSeverity(
                    com.example.domain.maintenance.PredictiveMaintenanceCalculator.VibrationSeverityRequest(
                        rmsVelocityMmS = rms,
                        peakValue = extractNumberWithUnit(q, listOf("peak", "tepe")),
                        speedRpm = rpm
                    )
                )
                if (res.isValid) {
                    return VerifiedEngineCalculationBundle(
                        discipline = EngineeringDiscipline.MAINTENANCE_RELIABILITY,
                        moduleKey = res.moduleKey,
                        moduleTitleTr = res.titleTr,
                        targetRoute = "maint_vibration_iso10816",
                        inputs = res.inputs.map { it.labelTr to it.formattedWithUnit() },
                        formulasUsed = res.formulas.map { "${it.nameTr}: ${it.equation}" },
                        calculationSteps = res.steps,
                        results = res.results.map { it.labelTr to it.formattedWithUnit() },
                        primarySummaryTr = "${res.primaryLabel}: ${res.primaryValue} ${res.primaryUnit} (${res.zoneStatusLabelTr ?: ""})",
                        technicalExplanationTr = res.technicalExplanationTr,
                        standardsUsed = res.standardReferences,
                        assumptions = res.assumptionsAndWarnings
                    )
                }
            }
        }

        // 3. MTBF / MTTR / MTTF / Weibull Güvenilirlik
        if (lower.contains("mtbf") || lower.contains("mttr") || lower.contains("mttf") || lower.contains("weibull") || lower.contains("kullanılabilirlik")) {
            val opHours = extractNumberWithUnit(q, listOf("saat", "h ", "çalışma"))
            val failures = extractNumberWithUnit(q, listOf("arıza", "adet"))?.toInt()
            val repairHours = extractNumberWithUnit(q, listOf("onarım", "duruş")) ?: 8.0
            val beta = extractLabeledNumber(q, "beta") ?: extractLabeledNumber(q, "β") ?: 1.8
            val eta = extractLabeledNumber(q, "eta") ?: extractLabeledNumber(q, "η") ?: 1200.0
            val missionT = extractLabeledNumber(q, "t") ?: 500.0
            if (opHours != null && failures != null && opHours > 0 && failures > 0) {
                val res = ReliabilityWeibullOeeCalculator.calculateReliabilityAndWeibull(
                    ReliabilityWeibullOeeCalculator.ReliabilityRequest(
                        operatingHours = opHours,
                        failureCount = failures,
                        totalRepairHours = repairHours,
                        plannedProductionHours = opHours + repairHours,
                        missionTimeHours = missionT,
                        weibullBeta = beta,
                        weibullEtaHours = eta
                    )
                )
                if (!res.isValid) return null
                return VerifiedEngineCalculationBundle(
                    discipline = EngineeringDiscipline.MAINTENANCE_RELIABILITY,
                    moduleKey = res.moduleKey,
                    moduleTitleTr = res.titleTr,
                    targetRoute = "maint_oee_mtbf",
                    inputs = res.inputs.take(6).map { it.labelTr to it.formattedWithUnit() },
                    formulasUsed = res.formulas.map { "${it.nameTr}: ${it.equation}" },
                    calculationSteps = res.steps.take(6),
                    results = res.results.take(8).map { it.labelTr to it.formattedWithUnit() },
                    primarySummaryTr = "${res.primaryLabel}: ${res.primaryValue} ${res.primaryUnit}".trim(),
                    technicalExplanationTr = res.technicalExplanationTr,
                    standardsUsed = res.standardReferences,
                    assumptions = res.assumptionsAndWarnings
                )
            }
        }
        return null
    }

    private fun evaluateCivil(q: String): VerifiedEngineCalculationBundle? {
        // 1. Çelik Profil Doğrudan Katalog Sorgusu (örn: "IPE 200 özellikleri", "HEA 240", "HEB 300")
        val profileRegex = Regex("""\b(IPE|HEA|HEB|UPN)\s*(\d{2,3})\b""", RegexOption.IGNORE_CASE)
        val profileMatch = profileRegex.find(q)
        if (profileMatch != null) {
            val designation = "${profileMatch.groupValues[1].uppercase(Locale.US)} ${profileMatch.groupValues[2]}"
            val profile = CivilSteelSectionsCatalog.findByDesignation(designation)
            if (profile != null) {
                val res = CivilSteelCalculator.calculateProfileStrengthAndBuckling(
                    designation = profile.designation,
                    steelGrade = CivilSteelGrade.S275,
                    axialForceKn = 100.0,
                    isCompression = true,
                    bendingMomentYKnM = 25.0,
                    bucklingLengthMeters = 3.0,
                    elementLengthMeters = 3.0
                )
                return VerifiedEngineCalculationBundle(
                    discipline = EngineeringDiscipline.CIVIL_STRUCTURAL,
                    moduleKey = res.moduleKey,
                    moduleTitleTr = "EN 10365 / DIN 1025 Çelik Profil (${profile.designation})",
                    targetRoute = "civil_steel_profile",
                    inputs = listOf(
                        "Profil Kesiti" to profile.designation,
                        "Boyutlar (h × b × tw × tf)" to "${profile.heightMm} × ${profile.widthMm} × ${profile.webThicknessMm} × ${profile.flangeThicknessMm} mm"
                    ),
                    formulasUsed = listOf("EN 10365 / DIN 1025 Doğrulanmış Profil Tablosu", "σ = N/A + M/Wel,y"),
                    calculationSteps = res.steps.take(4),
                    results = listOf(
                        "Birim Ağırlık (G)" to "${fmt(profile.massKgPerM, 2)} kg/m",
                        "Kesit Alanı (A)" to "${fmt(profile.areaCm2, 2)} cm²",
                        "Atalet Momenti (Iy / Iz)" to "${fmt(profile.iyCm4, 1)} / ${fmt(profile.izCm4, 1)} cm⁴",
                        "Elastik Mukavemet Modülü (Wel,y)" to "${fmt(profile.wyElCm3, 1)} cm³"
                    ),
                    primarySummaryTr = "${profile.designation}: ${fmt(profile.massKgPerM, 2)} kg/m, A=${fmt(profile.areaCm2, 1)} cm², Iy=${fmt(profile.iyCm4, 0)} cm⁴",
                    technicalExplanationTr = "EN 10365 standart tablosundan doğrulanmış kesin profil verileridir.",
                    standardsUsed = listOf("EN 10365", "Eurocode 3 (EN 1993-1-1)"),
                    assumptions = listOf("Kesit tablo değerleri kesindir; örnek kontrol yükleri N=100 kN, M=25 kNm içindir."),
                    usesExplicitUserInputsOnly = false
                )
            }
        }

        // 2. Kiriş statik hesabı (açıklık L m + yayılı yük q kN/m veya tekil yük P kN)
        val lower = q.lowercase()
        if (lower.contains("kiriş")) {
            val spanM = extractNumberWithUnit(q, listOf("metre", " m ", "l="))
            val udl = extractNumberWithUnit(q, listOf("kn/m")) ?: 0.0
            val pointLoad = extractNumberWithUnit(q, listOf("kn"))?.takeIf { udl == 0.0 } ?: 0.0
            if (spanM != null && spanM > 0 && (udl > 0 || pointLoad > 0)) {
                val res = CivilStaticsCalculator.calculateBeamAndStrength(
                    supportType = if (lower.contains("ankastre") || lower.contains("konsol")) CivilBeamSupportType.CANTILEVER else CivilBeamSupportType.SIMPLY_SUPPORTED,
                    loadType = if (udl > 0) CivilLoadType.UNIFORM_UDL else CivilLoadType.POINT_LOAD,
                    spanMeters = spanM,
                    udlKnPerM = udl,
                    pointLoadKn = pointLoad,
                    pointLoadDistanceMeters = spanM / 2.0,
                    axialForceKn = 0.0,
                    sectionShape = CivilSectionShape.RECTANGULAR,
                    dim1Mm = 250.0,
                    dim2Mm = 500.0
                )
                if (!res.isValid) return null
                return VerifiedEngineCalculationBundle(
                    discipline = EngineeringDiscipline.CIVIL_STRUCTURAL,
                    moduleKey = res.moduleKey,
                    moduleTitleTr = res.titleTr,
                    targetRoute = "civil_beam_column_statics",
                    inputs = res.inputs.take(5).map { it.labelTr to it.formattedWithUnit() },
                    formulasUsed = res.formulas.map { "${it.nameTr}: ${it.equation}" },
                    calculationSteps = res.steps.take(5),
                    results = res.results.take(5).map { it.labelTr to it.formattedWithUnit() },
                    primarySummaryTr = "${res.primaryLabel}: ${res.primaryValue} ${res.primaryUnit}",
                    technicalExplanationTr = res.technicalExplanationTr,
                    standardsUsed = res.standardReferences,
                    assumptions = res.assumptionsAndWarnings,
                    usesExplicitUserInputsOnly = false
                )
            }
        }
        return null
    }

    private fun evaluateSharedTools(q: String): VerifiedEngineCalculationBundle? {
        val lower = q.lowercase()

        // 1. Birim Dönüşümü (örn: "100 bar kaç psi", "25 °C kaç K", "15 kW kaç HP")
        val convRx = Regex("""(-?\d+(?:[.,]\d+)?)\s*([a-zA-Z°/³²µ]+)\s*(?:kaç|->|to)\s*([a-zA-Z°/³²µ]+)""", RegexOption.IGNORE_CASE)
        val convMatch = convRx.find(q)
        if (convMatch != null) {
            val valNum = convMatch.groupValues[1].replace(",", ".").toDoubleOrNull()
            val fromRaw = normalizeUnitSymbol(convMatch.groupValues[2])
            val toRaw = normalizeUnitSymbol(convMatch.groupValues[3])
            if (valNum != null) {
                val category = UnitConverterEngine.categories.firstOrNull { cat ->
                    cat.units.any { it.symbol.equals(fromRaw, ignoreCase = true) } &&
                        cat.units.any { it.symbol.equals(toRaw, ignoreCase = true) }
                }
                if (category != null) {
                    val fromUnit = category.units.first { it.symbol.equals(fromRaw, ignoreCase = true) }
                    val toUnit = category.units.first { it.symbol.equals(toRaw, ignoreCase = true) }
                    val converted = UnitConverterEngine.convert(valNum, fromUnit, toUnit)
                    val formattedConverted = fmt(converted, 4)
                    return VerifiedEngineCalculationBundle(
                        discipline = EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
                        moduleKey = "unit_converter",
                        moduleTitleTr = "Birim Dönüşüm Merkezi (${category.nameTr})",
                        targetRoute = "unit_converter",
                        inputs = listOf("Değer" to "$valNum ${fromUnit.symbol}", "Hedef Birim" to toUnit.symbol),
                        formulasUsed = listOf("Doğrulanmış SI dönüşüm katsayısı / ofsetli sıcaklık formülü"),
                        calculationSteps = listOf("$valNum ${fromUnit.symbol} = $formattedConverted ${toUnit.symbol}"),
                        results = listOf("Dönüşüm Sonucu" to "$formattedConverted ${toUnit.symbol}"),
                        primarySummaryTr = "$valNum ${fromUnit.symbol} = $formattedConverted ${toUnit.symbol}",
                        technicalExplanationTr = "Uluslararası SI katsayılarına göre birebir birim dönüşümü yapıldı.",
                        standardsUsed = listOf("ISO 80000"),
                        assumptions = emptyList()
                    )
                }
            }
        }

        // 2. Emniyet Katsayısı (s = limit / çalışma)
        if (lower.contains("emniyet katsayı")) {
            val nums = Regex("""\d+(?:[.,]\d+)?""").findAll(q).mapNotNull { it.value.replace(",", ".").toDoubleOrNull() }.toList()
            if (nums.size >= 2) {
                val limitVal = nums.max()
                val actualVal = nums.min()
                if (actualVal > 0.0) {
                    when (val out = CommonEngineeringCalculators.calculateSafetyFactor(limitVal, actualVal)) {
                        is CommonCalcOutcome.Success -> {
                            val d = out.data
                            return VerifiedEngineCalculationBundle(
                                discipline = EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
                                moduleKey = "shared_technical_calcs",
                                moduleTitleTr = "Emniyet Katsayısı Kontrolü",
                                targetRoute = "shared_technical_calcs",
                                inputs = listOf("Akma / Sınır Değer" to "${fmt(limitVal, 2)} MPa", "Çalışma Gerilmesi" to "${fmt(actualVal, 2)} MPa"),
                                formulasUsed = listOf("S = σ_sınır / σ_çalışma"),
                                calculationSteps = listOf("S = ${fmt(limitVal, 2)} / ${fmt(actualVal, 2)} = ${fmt(d.safetyFactor, 2)}"),
                                results = listOf("Emniyet Katsayısı (S)" to fmt(d.safetyFactor, 2), "Durum" to d.assessmentTr),
                                primarySummaryTr = "S = ${fmt(d.safetyFactor, 2)} (${d.assessmentTr})",
                                technicalExplanationTr = "Ortak teknik hesaplama motoru ile doğrulandı.",
                                standardsUsed = listOf("ISO 80000"),
                                assumptions = emptyList()
                            )
                        }
                        is CommonCalcOutcome.ValidationError -> Unit
                    }
                }
            }
        }

        // 3. Malzeme Kütüphanesi araması (ör: "4140", "C45", "S355")
        val matchedMaterial = MaterialRepository.materials.firstOrNull { mat ->
            val key = mat.id.lowercase()
            val name = mat.name.lowercase()
            lower.contains(key) || lower.contains(name.substringBefore(" "))
        }
        if (matchedMaterial != null && (lower.contains("özellik") || lower.contains("akma") || lower.contains("yoğunluk") || lower.contains("malzeme"))) {
            val reText = matchedMaterial.verifiedYieldStrengthOrNull()?.let { "${fmt(it, 1)} MPa" } ?: "Doğrulanmadı"
            val rmText = matchedMaterial.verifiedTensileStrengthOrNull()?.let { "${fmt(it, 1)} MPa" } ?: "Doğrulanmadı"
            val densityText = matchedMaterial.verifiedDensityOrNull()?.let { "${fmt(it, 0)} kg/m³" } ?: "Doğrulanmadı"
            val eModText = matchedMaterial.verifiedElasticModulusOrNull()?.let { "${fmt(it, 1)} GPa" } ?: "Doğrulanmadı"
            val sourceStd = matchedMaterial.dataSourceReference.ifBlank { matchedMaterial.standardSource }
            return VerifiedEngineCalculationBundle(
                discipline = EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
                moduleKey = "materials",
                moduleTitleTr = "Malzeme Kütüphanesi (${matchedMaterial.name})",
                targetRoute = "materials",
                inputs = listOf("Malzeme" to matchedMaterial.name, "Standart" to matchedMaterial.standardNorm),
                formulasUsed = listOf("KAPLAN Malzeme Veritabanı Referans Özellikleri"),
                calculationSteps = listOf("Standart Norm: ${matchedMaterial.standardNorm}", "Durum: ${matchedMaterial.heatTreatmentCondition}"),
                results = listOf(
                    "Akma Dayanımı (Re)" to reText,
                    "Çekme Dayanımı (Rm)" to rmText,
                    "Yoğunluk" to densityText,
                    "Elastisite Modülü (E)" to eModText
                ),
                primarySummaryTr = "${matchedMaterial.name}: Re=$reText, Rm=$rmText",
                technicalExplanationTr = "${matchedMaterial.category.titleTr} • ${matchedMaterial.heatTreatmentCondition}",
                standardsUsed = listOfNotNull(matchedMaterial.standardNorm.takeIf { it.isNotBlank() }, sourceStd.takeIf { it.isNotBlank() }),
                assumptions = listOf("Referans değerler ısıl işlem durumuna (${matchedMaterial.heatTreatmentCondition}) göre değişebilir.")
            )
        }
        return null
    }

    /**
     * Çevrimdışı durumda tüm 8 disiplin için doğrulanmış kısa mühendislik formül rehberi.
     */
    fun matchOfflineHandbookForAllDisciplines(
        prompt: String,
        discipline: EngineeringDiscipline
    ): String? {
        val p = prompt.lowercase()
        return when {
            p.contains("h7") || p.contains("g6") || p.contains("tolerans") || p.contains("geçme") ->
                "ISO 286 H7/g6 Hassas Kayar Geçme:\n• Delik H7: EI = 0, ES = +IT7\n• Mil g6: Boşluklu çalışma; kızak, mil muylusu ve rulman yuvalarında kullanılır."
            p.contains("von mises") || p.contains("eşdeğer gerilme") ->
                "Von Mises Eşdeğer Gerilme:\n• σ_eş = √(σ_b² + 3·τ²)\n• Emniyet şartı: σ_eş ≤ Re / s"
            p.contains("4140") || p.contains("c45") ->
                "4140 (42CrMo4) vs C45 (1.1191):\n• C45: ~370–490 MPa akma, orta yüklü miller ve kamalar.\n• 42CrMo4 (4140): ~750–900 MPa ıslahlı akma, yüksek torklu şaft ve ağır dişliler."
            p.contains("darcy") || p.contains("basınç kaybı") ->
                "Darcy-Weisbach Basınç Kaybı:\n• hf = f × (L / d) × (v² / 2g)\n• Laminer (Re<2300) f=64/Re; Türbülanslı akışta Colebrook/Haaland uygulanır."
            p.contains("oransal valf") || Regex("""\b(?:kv|cv)\b""").containsMatchIn(p) ->
                "Oransal Valf (Kv / Cv) Temelleri (IEC 60534-2-1 / VDI 2173):\n• Kv = 0.865 · Cv  |  Cv = 1.1561 · Kv\n• Sıvı: Kv = Q · √(Gf / ΔP)\n• Gaz (P₂,abs ≤ 0.5·P₁,abs bölgesi boğulmuş akıştır): Üretici x_T ve Fp olmadan çıktı ön boyutlandırmadır."
            p.contains("hava tüketimi") || p.contains("nl/min") ->
                "Pnömatik Silindir Hava Tüketimi (ISO 8778 / Boyle-Mariotte):\n• Çift etkili çevrim hacmi: V_geo = [π·(2D²−d²)/4]·s·10⁻⁶ [L]\n• Normal debi: Q_dk = V_geo · ((P_bar(g)+1.01325)/1.01325) · n [Nl/min]"
            p.contains("silindir") || p.contains("itme") || p.contains("çekme") ->
                "Silindir Kuvvetleri:\n• İtme: F_itme = P × (π·D²/4)\n• Çekme: F_çekme = P × (π·(D²−d²)/4)"
            p.contains("akümülatör") || p.contains("p0") ->
                "DIN 24552 Akümülatör Ön Dolum:\n• Enerji depolama P0 ≈ 0.9·P1; darbe sönümleme 0.6–0.8·P1."
            discipline == EngineeringDiscipline.ELECTRICAL_ELECTRONICS || p.contains("kablo") || p.contains("gerilim düşümü") ->
                "IEC 60364 Elektrik Temelleri:\n• Üç Faz Güç: P = √3 · U · I · cosφ\n• Gerilim Düşümü (%ΔU): 1~ için (2·L·I·cosφ)/(γ·S), 3~ için (√3·L·I·cosφ)/(γ·S)"
            discipline == EngineeringDiscipline.AUTOMATION_CONTROL || p.contains("4-20") || p.contains("pid") || p.contains("plc") ->
                "Otomasyon & Kontrol Temelleri:\n• 4–20 mA Ölçekleme: X = Xmin + ((I_mA − 4) / 16) · (Xmax − Xmin)\n• Siemens S7 Analog Ham Aralık: 0..27648 (NAMUR NE 43 uyumlu)."
            discipline == EngineeringDiscipline.MANUFACTURING_PRODUCTION || p.contains("kesme hızı") || p.contains("mrr") || p.contains("büküm") ->
                "CNC & Sac İmalat Temelleri:\n• İş Mili Devri: n = (1000 · Vc) / (π · D) [rpm]\n• İlerleme Hızı: Vf = n · z · fz [mm/dk]\n• Büküm Payı: BA = (π·α/180)·(ri + K·t)"
            discipline == EngineeringDiscipline.MAINTENANCE_RELIABILITY || p.contains("mtbf") || p.contains("oee") || p.contains("titreşim") ->
                "Bakım & Güvenilirlik Temelleri:\n• MTBF = Toplam Çalışma Süresi / Arıza Adedi\n• Kullanılabilirlik A = MTBF / (MTBF + MTTR)\n• OEE = Kullanılabilirlik × Performans × Kalite"
            discipline == EngineeringDiscipline.CIVIL_STRUCTURAL || p.contains("kiriş") || p.contains("donatı") || p.contains("ipe") ->
                "Statik & Yapı Temelleri:\n• Basit Mesnetli Yayılı Yüklü Kiriş: Mmax = q·L² / 8, δmax = 5·q·L⁴ / (384·E·I)\n• Eğilme Gerilmesi: σ = M / W ≤ fyd"
            else -> null
        }
    }

    private fun extractNumberWithUnit(text: String, unitsOrTokens: List<String>): Double? {
        for (unit in unitsOrTokens) {
            val escaped = Regex.escape(unit)
            val afterNum = Regex("""(\d+(?:[.,]\d+)?)\s*$escaped""", RegexOption.IGNORE_CASE).find(text)
            if (afterNum != null) {
                return afterNum.groupValues[1].replace(",", ".").toDoubleOrNull()
            }
            val beforeNum = Regex("""$escaped\s*[:=]?\s*(\d+(?:[.,]\d+)?)""", RegexOption.IGNORE_CASE).find(text)
            if (beforeNum != null) {
                return beforeNum.groupValues[1].replace(",", ".").toDoubleOrNull()
            }
        }
        return null
    }

    private fun extractLabeledNumber(text: String, label: String): Double? {
        val rx = Regex("""\b${Regex.escape(label)}\s*[:=]?\s*(\d+(?:[.,]\d+)?)""", RegexOption.IGNORE_CASE)
        return rx.find(text)?.groupValues?.getOrNull(1)?.replace(",", ".")?.toDoubleOrNull()
    }

    private fun normalizeUnitSymbol(raw: String): String {
        return when (raw.trim().lowercase()) {
            "c", "°c", "celcius", "santigrat" -> "°C"
            "f", "°f", "fahrenheit" -> "°F"
            "k", "kelvin" -> "K"
            "m3/h", "m³/h" -> "m³/h"
            "m3/s", "m³/s" -> "m³/s"
            "l/dk", "l/min" -> "L/min"
            "mm2", "mm²" -> "mm²"
            "cm2", "cm²" -> "cm²"
            "m2", "m²" -> "m²"
            "inch", "inç", "in" -> "inch"
            else -> raw.trim()
        }
    }

    private fun fmt(v: Double, decimals: Int): String =
        String.format(Locale.US, "%.${decimals}f", v)
}
