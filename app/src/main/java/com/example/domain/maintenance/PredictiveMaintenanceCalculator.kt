package com.example.domain.maintenance

import com.example.domain.platform.EngineeringFormulaInfo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Kestirimci Bakım Hesaplama ve Sinyal Değerlendirme Motoru:
 * 1) ISO 10816-3 / 20816-3 Titreşim Şiddeti (RMS), Tepe Değer ve Crest Factor
 * 2) Rulman Kinematik Arıza Frekansları: BPFO, BPFI, BSF, FTF
 * 3) FFT Zaman Serisi Spektrum Analizi (Gerçek DFT, DC kaldırma + Nyquist & harmonik eşleştirme)
 * 4) Yatak Sıcaklığı & Yağ Analizi Değerlendirmesi
 *
 * NOT: Cihazda harici fiziksel titreşim/sıcaklık sensörü yoktur; kullanıcı tarafından girilen
 * ölçümler işlenir, asla sensörden geliyormuş gibi otomatik sahte veri üretilmez.
 */
object PredictiveMaintenanceCalculator {

    const val SENSOR_HONESTY_DISCLOSURE =
        "Gerçek zamanlı fiziksel titreşim veya sıcaklık sensör verisi alınmıyor; yalnızca elle girdiğiniz ölçüm verileri değerlendirilir. Sensör okuması yapılmış gibi sahte veri üretilmez."

    data class VibrationSeverityRequest(
        val equipmentName: String = "Ana Fan / Pompa Grubu",
        val machineGroup: IsoMachineGroup = IsoMachineGroup.GROUP_2_MEDIUM_15_300KW,
        val supportType: MachineSupportType = MachineSupportType.RIGID,
        val rmsVelocityMmS: Double = 2.1,
        val peakValue: Double? = 6.8,
        val speedRpm: Double = 1480.0
    )

    data class BearingFaultFrequencyRequest(
        val shaftRpm: Double = 1480.0,
        val rollingElementCountNb: Int = 9,
        val ballDiameterBdMm: Double = 7.938,
        val pitchDiameterPdMm: Double = 39.04,
        val contactAngleDeg: Double = 0.0
    )

    data class FftAnalysisRequest(
        val samplingRateHz: Double = 2560.0,
        val rawSamplesCsv: String = "",
        val shaftRpm: Double? = 1480.0,
        val targetBpfoHz: Double? = null,
        val targetBpfiHz: Double? = null,
        val isSimulatedInput: Boolean = false
    )

    data class TempAndOilRequest(
        val bearingTempCelsius: Double = 64.0,
        val ambientTempCelsius: Double = 24.0,
        val alarmTempCelsius: Double = 80.0,
        val tripTempCelsius: Double = 95.0,
        val measuredViscosityCst40: Double = 46.5,
        val nominalIsoVg: Double = 46.0,
        val waterContentPpm: Double = 120.0,
        val wearDebrisNormal: Boolean = true
    )

    fun evaluateVibrationSeverity(req: VibrationSeverityRequest): MaintenanceCalculationResult {
        val errors = mutableListOf<String>()
        if (!req.rmsVelocityMmS.isFinite() || req.rmsVelocityMmS <= 0.0) {
            errors.add("RMS titreşim hızı (v_rms) 0'dan büyük olmalıdır.")
        }
        if (req.peakValue != null && (!req.peakValue.isFinite() || req.peakValue < req.rmsVelocityMmS)) {
            errors.add("Tepe değer (Peak) girildiyse RMS değerden küçük olamaz (Crest Factor ≥ 1.0).")
        }
        if (!req.speedRpm.isFinite() || req.speedRpm <= 0.0) {
            errors.add("Mil devri (n) 0'dan büyük olmalıdır.")
        }

        if (errors.isNotEmpty()) {
            return invalidMaintenanceResult(
                moduleKey = "maint_vibration_iso10816",
                titleTr = "ISO 10816 Titreşim ve Crest Factor Değerlendirmesi",
                categoryTr = "Kestirimci Bakım",
                errors = errors,
                standards = listOf("ISO_10816", "ISO_13373_1")
            )
        }

        val (limAB, limBC, limCD) = if (req.supportType == MachineSupportType.RIGID) {
            req.machineGroup.rigidLimitsMmS
        } else {
            req.machineGroup.flexibleLimitsMmS
        }

        val zone = when {
            req.rmsVelocityMmS <= limAB -> "Bölge A — Yeni / Çok İyi"
            req.rmsVelocityMmS <= limBC -> "Bölge B — Sürekli İşletmeye Uygun"
            req.rmsVelocityMmS <= limCD -> "Bölge C — Kısıtlı İşletme (Bakım Planla)"
            else -> "Bölge D — Tehlikeli (Acil Durdurma & İnceleme)"
        }

        val crestFactor = req.peakValue?.let { it / req.rmsVelocityMmS }
        val shaftFreqHz = req.speedRpm / 60.0
        val warnings = mutableListOf(SENSOR_HONESTY_DISCLOSURE)

        if (crestFactor != null) {
            when {
                crestFactor > 6.0 -> warnings.add("Yüksek Crest Factor (${fmtMaint(crestFactor, 2)} > 6.0): RMS normal görünse dahi erken aşama rulman/dişli darbeli kusur işareti olabilir!")
                crestFactor > 3.5 -> warnings.add("Orta-yüksek Crest Factor (${fmtMaint(crestFactor, 2)} > 3.5): Yüksek frekanslı darbe ve FFT spektrum kontrolü önerilir.")
            }
        }
        if (req.rmsVelocityMmS > limBC) {
            warnings.add("Titreşim $zone sınırında: 1X ($shaftFreqHz Hz) balanssızlık, 2X kaplin eksen kaçıklığı ve gevşeklik kontrol edilmelidir.")
        }

        val inputs = buildList {
            add(maintTextParam("eq", "Ekipman", req.equipmentName.ifBlank { "Döner Ekipman" }))
            add(maintTextParam("grp", "Makine Sınıfı", req.machineGroup.labelTr))
            add(maintTextParam("sup", "Temel / Mesnet", req.supportType.labelTr))
            add(maintParam("rms", "Ölçülen RMS Hız", req.rmsVelocityMmS, 2, "mm/s"))
            req.peakValue?.let { add(maintParam("peak", "Ölçülen Tepe Değer", it, 2, "mm/s")) }
            add(maintParam("rpm", "Mil Devri (n)", req.speedRpm, 0, "rpm"))
        }

        val results = buildList {
            add(maintTextParam("zone", "ISO 10816-3 Bölge", zone))
            add(maintParam("fr", "1X Temel Şaft Frekansı", shaftFreqHz, 2, "Hz"))
            add(maintParam("lim_ab", "A/B Sınırı", limAB, 2, "mm/s"))
            add(maintParam("lim_bc", "B/C Uyarı Sınırı", limBC, 2, "mm/s"))
            add(maintParam("lim_cd", "C/D Kritik Sınırı", limCD, 2, "mm/s"))
            if (crestFactor != null) {
                add(maintParam("cf", "Crest Factor (Peak / RMS)", crestFactor, 2, ""))
            }
        }

        return MaintenanceCalculationResult(
            moduleKey = "maint_vibration_iso10816",
            titleTr = "ISO 10816 Titreşim ve Crest Factor Değerlendirmesi",
            calculationCategoryTr = "Kestirimci Bakım",
            isValid = true,
            primaryLabel = "Titreşim RMS",
            primaryValue = fmtMaint(req.rmsVelocityMmS, 2),
            primaryUnit = "mm/s",
            inputs = inputs,
            results = results,
            formulas = listOf(
                EngineeringFormulaInfo("Crest Factor", "CF = Peak / RMS", "Darbe & erken rulman kusuru göstergesi"),
                EngineeringFormulaInfo("1X Şaft Frekansı", "f_r = n / 60", "Balanssızlık ana bileşeni"),
                EngineeringFormulaInfo("ISO 10816-3 Bölgeleri", "A ≤ $limAB ; B ≤ $limBC ; C ≤ $limCD ; D > $limCD mm/s", req.machineGroup.labelTr)
            ),
            steps = listOf(
                "1. Seçilen makine sınıfı (${req.machineGroup.labelTr}, ${req.supportType.labelTr}) sınırları: $limAB / $limBC / $limCD mm/s",
                "2. Ölçülen v_rms = ${fmtMaint(req.rmsVelocityMmS, 2)} mm/s -> $zone",
                crestFactor?.let { "3. Crest Factor = ${fmtMaint(req.peakValue!!, 2)} / ${fmtMaint(req.rmsVelocityMmS, 2)} = ${fmtMaint(it, 2)}" }
                    ?: "3. Tepe değer girilmediği için Crest Factor hesaplanmadı.",
                "4. 1X Dönüş Frekansı f_r = ${fmtMaint(req.speedRpm, 0)} / 60 = ${fmtMaint(shaftFreqHz, 2)} Hz"
            ),
            technicalExplanationTr = "Dönen makine RMS titreşim şiddeti ISO 10816-3 / ISO 20816-3 sınırlarıyla değerlendirildi.",
            assumptionsAndWarnings = warnings,
            standardReferences = listOf("ISO_10816", "ISO_13373_1"),
            safetyOrHonestyNoticeTr = SENSOR_HONESTY_DISCLOSURE,
            zoneStatusLabelTr = zone
        )
    }

    fun calculateBearingFaultFrequencies(req: BearingFaultFrequencyRequest): MaintenanceCalculationResult {
        val errors = mutableListOf<String>()
        if (!req.shaftRpm.isFinite() || req.shaftRpm <= 0.0) errors.add("Mil devri 0'dan büyük olmalıdır.")
        if (req.rollingElementCountNb < 3) errors.add("Yuvarlanma elemanı sayısı (N_b) en az 3 olmalıdır.")
        if (!req.ballDiameterBdMm.isFinite() || req.ballDiameterBdMm <= 0.0) errors.add("Yuvarlanma elemanı çapı (B_d) 0'dan büyük olmalıdır.")
        if (!req.pitchDiameterPdMm.isFinite() || req.pitchDiameterPdMm <= req.ballDiameterBdMm) {
            errors.add("Rulman taksimat çapı (P_d), yuvarlanma elemanı çapından (B_d) büyük olmalıdır.")
        }
        if (!req.contactAngleDeg.isFinite() || req.contactAngleDeg < 0.0 || req.contactAngleDeg >= 90.0) {
            errors.add("Temas açısı (α) 0° ile 89° arasında olmalıdır.")
        }

        if (errors.isNotEmpty()) {
            return invalidMaintenanceResult(
                moduleKey = "maint_vibration_iso10816",
                titleTr = "Rulman Arıza Frekansları (BPFO, BPFI, BSF, FTF)",
                categoryTr = "Kestirimci Bakım",
                errors = errors,
                standards = listOf("ISO_13373_1")
            )
        }

        val fr = req.shaftRpm / 60.0
        val ratioCos = (req.ballDiameterBdMm / req.pitchDiameterPdMm) * cos(Math.toRadians(req.contactAngleDeg))
        val nb = req.rollingElementCountNb.toDouble()

        val ftf = 0.5 * fr * (1.0 - ratioCos)
        val bpfo = (nb / 2.0) * fr * (1.0 - ratioCos)
        val bpfi = (nb / 2.0) * fr * (1.0 + ratioCos)
        val bsf = (req.pitchDiameterPdMm / (2.0 * req.ballDiameterBdMm)) * fr * (1.0 - ratioCos * ratioCos)

        val recommendedMinFsHz = bpfi * 3.0 * 2.56 // 3x BPFI * 2.56x Nyquist factor

        return MaintenanceCalculationResult(
            moduleKey = "maint_vibration_iso10816",
            titleTr = "Rulman Arıza Frekansları (BPFO, BPFI, BSF, FTF)",
            calculationCategoryTr = "Kestirimci Bakım",
            isValid = true,
            primaryLabel = "BPFI / BPFO",
            primaryValue = "${fmtMaint(bpfi, 2)} / ${fmtMaint(bpfo, 2)}",
            primaryUnit = "Hz",
            inputs = listOf(
                maintParam("rpm", "Mil Devri (n)", req.shaftRpm, 0, "rpm"),
                maintParam("nb", "Bilya/Makara Adedi (N_b)", nb, 0, "adet"),
                maintParam("bd", "Yuvarlanma Elemanı Çapı (B_d)", req.ballDiameterBdMm, 3, "mm"),
                maintParam("pd", "Taksimat Çapı (P_d)", req.pitchDiameterPdMm, 2, "mm"),
                maintParam("alpha", "Temas Açısı (α)", req.contactAngleDeg, 1, "°")
            ),
            results = listOf(
                maintParam("fr", "Mil Dönüş Frekansı (f_r = 1X)", fr, 2, "Hz"),
                maintParam("bpfo", "BPFO (Dış Bilezik Kusuru)", bpfo, 2, "Hz"),
                maintParam("bpfi", "BPFI (İç Bilezik Kusuru)", bpfi, 2, "Hz"),
                maintParam("bsf", "BSF (Bilya / Makara Kusuru)", bsf, 2, "Hz"),
                maintParam("ftf", "FTF (Kafes / Temel Katar)", ftf, 2, "Hz"),
                maintParam("bpfo_cpm", "BPFO (CPM)", bpfo * 60.0, 0, "CPM"),
                maintParam("bpfi_cpm", "BPFI (CPM)", bpfi * 60.0, 0, "CPM"),
                maintParam("min_fs", "Önerilen Min. Örnekleme (3×BPFI)", recommendedMinFsHz, 0, "Hz")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("FTF (Kafes)", "FTF = (f_r / 2)·(1 − (B_d/P_d)·cosα)", "ISO 13373-1"),
                EngineeringFormulaInfo("BPFO (Dış Bilezik)", "BPFO = (N_b / 2)·f_r·(1 − (B_d/P_d)·cosα)", "ISO 13373-1"),
                EngineeringFormulaInfo("BPFI (İç Bilezik)", "BPFI = (N_b / 2)·f_r·(1 + (B_d/P_d)·cosα)", "ISO 13373-1"),
                EngineeringFormulaInfo("BSF (Yuvarlanma Elemanı)", "BSF = (P_d / (2·B_d))·f_r·(1 − ((B_d/P_d)·cosα)²)", "ISO 13373-1")
            ),
            steps = listOf(
                "1. f_r = ${fmtMaint(req.shaftRpm, 0)} / 60 = ${fmtMaint(fr, 3)} Hz",
                "2. (B_d / P_d)·cos(α) = ${fmtMaint(ratioCos, 4)}",
                "3. BPFO = ${fmtMaint(bpfo, 2)} Hz | BPFI = ${fmtMaint(bpfi, 2)} Hz | BSF = ${fmtMaint(bsf, 2)} Hz | FTF = ${fmtMaint(ftf, 2)} Hz"
            ),
            technicalExplanationTr = "Rulman kinematik geometrisine dayalı teorik arıza karakteristik frekansları hesaplandı. Kayma (slip) nedeniyle gerçek spektrumda ±%1–3 sapma görülebilir.",
            assumptionsAndWarnings = listOf(
                "Saf yuvarlanma (kaymasız) kinematik kabulü uygulanmıştır.",
                "İç/Dış bilezik geometrisi (N_b, B_d, P_d) rulman üreticisi teknik resmine göre girilmelidir; bilinmeyen rulman geometrisi otomatik uydurulmaz."
            ),
            standardReferences = listOf("ISO_13373_1"),
            safetyOrHonestyNoticeTr = SENSOR_HONESTY_DISCLOSURE
        )
    }

    data class FftPeakInfo(val frequencyHz: Double, val amplitude: Double, val matchLabel: String?)

    data class FftEvaluationOutput(
        val calculationResult: MaintenanceCalculationResult,
        val spectrumBinsHzAndAmp: List<Pair<Double, Double>>,
        val topPeaks: List<FftPeakInfo>
    )

    fun evaluateFftSamples(req: FftAnalysisRequest): FftEvaluationOutput {
        val samples = req.rawSamplesCsv
            .split(",", ";", " ", "\n", "\t")
            .mapNotNull { it.trim().replace(',', '.').takeIf(String::isNotEmpty)?.toDoubleOrNull() }

        val errors = mutableListOf<String>()
        if (!req.samplingRateHz.isFinite() || req.samplingRateHz <= 0.0) {
            errors.add("Örnekleme frekansı (f_s) 0'dan büyük olmalıdır.")
        }
        if (samples.size < 8) {
            errors.add("FFT analizi için en az 8 adet geçerli sayısal ölçüm örneği gereklidir (girilen: ${samples.size}).")
        }
        if (samples.any { !it.isFinite() }) {
            errors.add("Ölçüm vektörü sonlu olmayan değerler içeriyor.")
        }

        if (errors.isNotEmpty()) {
            return FftEvaluationOutput(
                calculationResult = invalidMaintenanceResult(
                    moduleKey = "maint_vibration_iso10816",
                    titleTr = "FFT Spektrum Veri Değerlendirmesi",
                    categoryTr = "Kestirimci Bakım",
                    errors = errors,
                    standards = listOf("ISO_13373_1")
                ),
                spectrumBinsHzAndAmp = emptyList(),
                topPeaks = emptyList()
            )
        }

        val n = samples.size
        val mean = samples.average()
        val zeroMean = samples.map { it - mean }

        // Time-domain RMS, Peak, Crest Factor
        val rms = sqrt(zeroMean.sumOf { it * it } / n.toDouble())
        val peak = zeroMean.maxOfOrNull { abs(it) } ?: 0.0
        val cf = if (rms > 1e-12) peak / rms else 0.0

        // Single-sided DFT up to Nyquist (bin 1 .. N/2)
        val halfN = n / 2
        val df = req.samplingRateHz / n.toDouble()
        val nyquistHz = req.samplingRateHz / 2.0

        val spectrum = (1..halfN).map { k ->
            var re = 0.0
            var im = 0.0
            for (t in 0 until n) {
                val angle = 2.0 * PI * k * t / n.toDouble()
                re += zeroMean[t] * cos(angle)
                im -= zeroMean[t] * sin(angle)
            }
            val mag = sqrt(re * re + im * im)
            val singleSidedAmp = if (k == halfN && n % 2 == 0) mag / n.toDouble() else (2.0 * mag) / n.toDouble()
            (k * df) to singleSidedAmp
        }

        val targets = buildList {
            req.shaftRpm?.takeIf { it > 0.0 }?.let { rpm ->
                val fr = rpm / 60.0
                add("1X (Balanssızlık)" to fr)
                add("2X (Eksen Kaçıklığı)" to fr * 2.0)
                add("3X" to fr * 3.0)
            }
            req.targetBpfoHz?.takeIf { it > 0.0 }?.let { add("BPFO" to it) }
            req.targetBpfiHz?.takeIf { it > 0.0 }?.let { add("BPFI" to it) }
        }

        val topPeaks = spectrum
            .sortedByDescending { it.second }
            .take(5)
            .map { (freq, amp) ->
                val matched = targets.firstOrNull { (_, targetF) ->
                    abs(freq - targetF) <= max(df * 1.1, targetF * 0.06)
                }?.first
                FftPeakInfo(freq, amp, matched)
            }

        val dominant = topPeaks.firstOrNull()
        val dataSourceLabel = if (req.isSimulatedInput) {
            "SİMÜLASYON / EĞİTİM ÖRNEK SİNYALİ (Gerçek sensör verisi değildir)"
        } else {
            "MANUEL VERİ GİRİŞİ (Kullanıcı tarafından girilen zaman serisi)"
        }
        val honestyNotice = if (req.isSimulatedInput) {
            "BU ÇIKTI EĞİTİM / SİMÜLASYON AMAÇLI ÖRNEK DALGA FORMU ÜZERİNDEN ÜRETİLDİ. Cihazda canlı titreşim sensörü bağlı değildir."
        } else {
            SENSOR_HONESTY_DISCLOSURE
        }
        val warnings = mutableListOf(
            honestyNotice,
            "Veri Kaynağı Modu: $dataSourceLabel",
            "Frekans çözünürlüğü Δf = f_s / N = ${fmtMaint(df, 2)} Hz; Nyquist sınırı = ${fmtMaint(nyquistHz, 1)} Hz."
        )
        if (n < 32) {
            warnings.add("Örnek sayısı N=$n dar olduğu için Δf=${fmtMaint(df, 2)} Hz kabadır; saha FFT analizinde genelde N ≥ 1024 önerilir.")
        }
        req.targetBpfiHz?.takeIf { it * 3.0 > nyquistHz }?.let {
            warnings.add("UYARI: 3×BPFI (${fmtMaint(it * 3.0, 1)} Hz) Nyquist sınırını (${fmtMaint(nyquistHz, 1)} Hz) aşıyor — örnekleme frekansı f_s yetersiz!")
        }

        val resItems = buildList {
            add(maintTextParam("source_mode", "Veri Kaynağı Modu", if (req.isSimulatedInput) "Simülasyon Örneği" else "Manuel Ölçüm Girişi"))
            add(maintParam("samples_n", "Örnek Sayısı (N)", n.toDouble(), 0, "örnek"))
            add(maintParam("nyquist", "Nyquist Üst Frekansı", nyquistHz, 1, "Hz"))
            add(maintParam("df", "Frekans Çözünürlüğü (Δf)", df, 2, "Hz"))
            add(maintParam("time_rms", "Zaman Domeni RMS", rms, 3, "birim"))
            add(maintParam("time_peak", "Zaman Domeni Tepe (Peak)", peak, 3, "birim"))
            add(maintParam("time_cf", "Crest Factor (Peak/RMS)", cf, 2, ""))
            topPeaks.forEachIndexed { idx, p ->
                val tag = p.matchLabel?.let { " [$it]" } ?: ""
                add(
                    maintParam(
                        key = "peak_${idx + 1}",
                        labelTr = "Baskın Tepe #${idx + 1}$tag",
                        value = p.frequencyHz,
                        decimals = 2,
                        unit = "Hz (Genlik=${fmtMaint(p.amplitude, 3)})"
                    )
                )
            }
        }

        val calcRes = MaintenanceCalculationResult(
            moduleKey = "maint_vibration_iso10816",
            titleTr = "FFT Spektrum Veri Değerlendirmesi",
            calculationCategoryTr = "Kestirimci Bakım",
            isValid = true,
            primaryLabel = "Baskın Frekans",
            primaryValue = dominant?.let { fmtMaint(it.frequencyHz, 2) } ?: "0.00",
            primaryUnit = "Hz",
            inputs = listOf(
                maintParam("fs", "Örnekleme Frekansı (f_s)", req.samplingRateHz, 1, "Hz"),
                maintParam("n", "Örnek Uzunluğu", n.toDouble(), 0, "nokta"),
                maintTextParam("input_mode", "Veri Giriş Modu", if (req.isSimulatedInput) "Simülasyon Sinyali" else "Manuel Giriş")
            ),
            results = resItems,
            formulas = listOf(
                EngineeringFormulaInfo("Nyquist Teoremi", "f_max = f_s / 2 ; Δf = f_s / N", "ISO 13373-1"),
                EngineeringFormulaInfo("Ayrık Fourier Dönüşümü", "X[k] = Σ x[t]·e^(-i·2πkt/N) (DC ort. düşülmüş)", "Spektrum Genliği")
            ),
            steps = listOf(
                "1. Veri Kaynağı: $dataSourceLabel",
                "2. Girilen $n zaman örneğinden DC ofset (${fmtMaint(mean, 4)}) çıkarıldı.",
                "3. Zaman domeni RMS = ${fmtMaint(rms, 3)}, Peak = ${fmtMaint(peak, 3)}, CF = ${fmtMaint(cf, 2)}",
                "4. DFT ile ${spectrum.size} spektrum kutusu hesaplandı (Δf = ${fmtMaint(df, 2)} Hz, f_nyq = ${fmtMaint(nyquistHz, 1)} Hz)."
            ),
            technicalExplanationTr = "${if (req.isSimulatedInput) "[SİMÜLASYON ÖRNEK VERİSİ] " else "[MANUEL ÖLÇÜM GİRİŞİ] "}$n noktalı zaman serisi Ayrık Fourier Dönüşümü (DFT) ile frekans domenine çevrildi ve baskın tepeler belirlendi.",
            assumptionsAndWarnings = warnings,
            standardReferences = listOf("ISO_13373_1", "ISO_10816"),
            safetyOrHonestyNoticeTr = honestyNotice,
            zoneStatusLabelTr = buildString {
                if (req.isSimulatedInput) append("Simülasyon Örneği • ")
                append(dominant?.matchLabel ?: "Spektrum Hesaplandı")
            }
        )

        return FftEvaluationOutput(
            calculationResult = calcRes,
            spectrumBinsHzAndAmp = spectrum,
            topPeaks = topPeaks
        )
    }

    fun evaluateTemperatureAndOil(req: TempAndOilRequest): MaintenanceCalculationResult {
        val errors = mutableListOf<String>()
        if (!req.bearingTempCelsius.isFinite() || !req.ambientTempCelsius.isFinite()) errors.add("Sıcaklık değerleri geçersiz.")
        if (!req.alarmTempCelsius.isFinite() || !req.tripTempCelsius.isFinite() || req.tripTempCelsius <= req.alarmTempCelsius) {
            errors.add("Durdurma (Trip) sınırı Alarm sınırından büyük olmalıdır.")
        }
        if (!req.measuredViscosityCst40.isFinite() || req.measuredViscosityCst40 <= 0.0 ||
            !req.nominalIsoVg.isFinite() || req.nominalIsoVg <= 0.0
        ) {
            errors.add("Ölçülen ve nominal yağ viskozitesi 0'dan büyük olmalıdır.")
        }
        if (!req.waterContentPpm.isFinite() || req.waterContentPpm < 0.0) {
            errors.add("Su içeriği (ppm) negatif olamaz.")
        }
        if (errors.isNotEmpty()) {
            return invalidMaintenanceResult(
                moduleKey = "maint_vibration_iso10816",
                titleTr = "Sıcaklık ve Yağ Analizi Değerlendirmesi",
                categoryTr = "Kestirimci Bakım",
                errors = errors,
                standards = listOf("DIN_51519_LUBRICATION")
            )
        }

        val deltaT = req.bearingTempCelsius - req.ambientTempCelsius
        val tempStatus = when {
            req.bearingTempCelsius >= req.tripTempCelsius -> "KRİTİK (Trip Sınırı Aşıldı)"
            req.bearingTempCelsius >= req.alarmTempCelsius -> "UYARI (Alarm Sınırında)"
            else -> "NORMAL"
        }
        val viscChangePct = ((req.measuredViscosityCst40 - req.nominalIsoVg) / req.nominalIsoVg) * 100.0
        val viscOk = abs(viscChangePct) <= 10.0
        val waterStatus = when {
            req.waterContentPpm > 500.0 -> "KRİTİK Su Kontaminasyonu (>500 ppm)"
            req.waterContentPpm > 200.0 -> "İZLEME Gerekli (200–500 ppm)"
            else -> "NORMAL (≤200 ppm)"
        }
        val overallOk = tempStatus == "NORMAL" && viscOk && req.waterContentPpm <= 200.0 && req.wearDebrisNormal

        val warnings = mutableListOf(SENSOR_HONESTY_DISCLOSURE)
        if (!viscOk) warnings.add("Yağ viskozitesi nominal ISO VG ${fmtMaint(req.nominalIsoVg, 0)} değerinden %${fmtMaint(viscChangePct, 1)} sapmış (±%10 sınırı aşıldı) — yağ değişimi/numune kontrolü önerilir.")
        if (!req.wearDebrisNormal) warnings.add("Aşınma metali/partikül uyarısı işaretli: Filtre kontrolü ve ferrografik analiz önerilir.")

        return MaintenanceCalculationResult(
            moduleKey = "maint_vibration_iso10816",
            titleTr = "Sıcaklık ve Yağ Analizi Değerlendirmesi",
            calculationCategoryTr = "Kestirimci Bakım",
            isValid = true,
            primaryLabel = "Yatak Sıcaklığı / Yağ",
            primaryValue = "${fmtMaint(req.bearingTempCelsius, 1)} °C | ${if (overallOk) "Normal" else "Aksiyon Gerekli"}",
            primaryUnit = "",
            inputs = listOf(
                maintParam("t_bear", "Yatak / Gövde Sıcaklığı", req.bearingTempCelsius, 1, "°C"),
                maintParam("t_amb", "Ortam Sıcaklığı", req.ambientTempCelsius, 1, "°C"),
                maintParam("visc", "Ölçülen Yağ Viskozitesi (40°C)", req.measuredViscosityCst40, 1, "cSt"),
                maintParam("iso_vg", "Nominal ISO VG Sınıfı", req.nominalIsoVg, 0, "cSt"),
                maintParam("h2o", "Yağ Su İçeriği", req.waterContentPpm, 0, "ppm")
            ),
            results = listOf(
                maintParam("dt", "Ortam Üzeri Sıcaklık Artışı (ΔT)", deltaT, 1, "°C"),
                maintTextParam("t_stat", "Sıcaklık Durumu", tempStatus),
                maintParam("visc_pct", "Viskozite Sapması", viscChangePct, 1, "%"),
                maintTextParam("h2o_stat", "Su İçeriği Durumu", waterStatus),
                maintTextParam("wear_stat", "Aşınma Partikül Kaydı", if (req.wearDebrisNormal) "Normal" else "Anormal / Metalik Partikül")
            ),
            formulas = listOf(
                EngineeringFormulaInfo("Viskozite Sapması", "%Δν = ((ν_ölçülen − ISO_VG) / ISO_VG) × 100", "Genel kabul ±%10"),
                EngineeringFormulaInfo("Termal Artış", "ΔT = T_yatak − T_ortam", "Termal stabilite takibi")
            ),
            technicalExplanationTr = "Elle girilen yatak sıcaklığı, ISO VG viskozite değişimi ve yağ su/aşınma kayıtları değerlendirildi.",
            assumptionsAndWarnings = warnings,
            standardReferences = listOf("DIN_51519_LUBRICATION"),
            safetyOrHonestyNoticeTr = SENSOR_HONESTY_DISCLOSURE,
            zoneStatusLabelTr = if (overallOk) "Normal" else "İzleme / Bakım Gerekli"
        )
    }
}
