package com.example.domain.ai

import com.example.domain.platform.EngineeringDiscipline

data class DisciplineDetectionResult(
    val discipline: EngineeringDiscipline,
    val confidenceScore: Double,
    val matchedKeywords: List<String>,
    val reasonTr: String
)

/**
 * Kullanıcı sorusunu analiz ederek KAPLAN MEKANİK PRO içindeki 8 mühendislik
 * disiplininden en uygun olanını otomatik belirler.
 */
object KaplanAiDisciplineDetector {

    val supportedEngineeringDisciplines: List<EngineeringDiscipline> = listOf(
        EngineeringDiscipline.MECHANICAL,
        EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
        EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
        EngineeringDiscipline.AUTOMATION_CONTROL,
        EngineeringDiscipline.MANUFACTURING_PRODUCTION,
        EngineeringDiscipline.MAINTENANCE_RELIABILITY,
        EngineeringDiscipline.CIVIL_STRUCTURAL,
        EngineeringDiscipline.SHARED_ENGINEERING_TOOLS
    )

    private data class WeightedRule(
        val discipline: EngineeringDiscipline,
        val highWeightTerms: List<String>,
        val mediumWeightTerms: List<String>,
        val regexHints: List<Regex> = emptyList()
    )

    private val rules: List<WeightedRule> = listOf(
        WeightedRule(
            discipline = EngineeringDiscipline.MECHANICAL,
            highWeightTerms = listOf(
                "rulman", "l10h", "iso 281", "skf", "fag", "timken", "dişli", "modül",
                "redüktör", "kasnak", "v kayış", "triger", "kama", "din 6885",
                "keçe", "simmerring", "mil çapı", "şaft", "burulma", "von mises",
                "tolerans", "iso 286", "geçme", "gd&t", "iso 1101", "tork"
            ),
            mediumWeightTerms = listOf(
                "eğilme", "gerilme", "atalet momenti", "devir", "rulman ömrü", "kaplin",
                "dişli kırılması", "mil salgı", "kama boşluğu"
            ),
            regexHints = listOf(
                Regex("""[A-Z]{1,2}\d{1,2}/[a-z]{1,2}\d{1,2}"""),
                Regex("""\b6[0-3]\d{2}\b""")
            )
        ),
        WeightedRule(
            discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
            highWeightTerms = listOf(
                "kablo kesiti", "gerilim düşümü", "iec 60364", "cosφ", "cos fi", "güç faktörü",
                "kompanzasyon", "transformatör", "sigorta", "mcb", "mccb", "şalter",
                "üç faz", "3 faz", "400v", "230v", "ohm kanunu", "akım taşıma",
                "reaktif güç", "kvar", "kva", "direnç devresi", "sigorta atıyor",
                "kontaktör çekmiyor", "kaçak akım", "elektrik panosu"
            ),
            mediumWeightTerms = listOf(
                "gerilim", "akım", "amper", "volt", "elektrik", "direnç", "empedans", "watt",
                "kısa devre", "faz hatası", "pano"
            ),
            regexHints = listOf(
                Regex("""\b\d+(?:[.,]\d+)?\s*(?:v|kv|a|ma|ohm|Ω|kva|kvar)\b""", RegexOption.IGNORE_CASE)
            )
        ),
        WeightedRule(
            discipline = EngineeringDiscipline.AUTOMATION_CONTROL,
            highWeightTerms = listOf(
                "plc", "i/o modül", "4-20 ma", "4–20 ma", "0-10 v", "0–10 v",
                "pid", "pıd", "ziegler-nichols", "sensör ölçek", "vfd", "frekans sürücü",
                "encoder", "ppr", "kuadratür", "kontaktör", "ac-3", "modbus", "profinet",
                "tarama süresi", "iec 61131", "adc", "s7-1200", "s7-1500", "haberleşme hatası"
            ),
            mediumWeightTerms = listOf(
                "sensör", "otomasyon", "otomasyon zamanlama", "scada", "hmi", "transdüser",
                "analog giriş", "sinyal kararsız", "sürücü hata"
            ),
            regexHints = listOf(
                Regex("""\b4\s*[-–]\s*20\s*ma\b""", RegexOption.IGNORE_CASE),
                Regex("""\b0\s*[-–]\s*10\s*v\b""", RegexOption.IGNORE_CASE)
            )
        ),
        WeightedRule(
            discipline = EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
            highWeightTerms = listOf(
                "hidrolik", "pnömatik", "silindir kuvvet", "piston kuvvet", "itme kuvvet",
                "çekme kuvvet", "akümülatör", "din 24552", "darcy-weisbach", "reynolds",
                "manometrik", "basma yüksekliği", "pompa gücü", "debi", "boru basınç kaybı",
                "anr", "serbest hava", "bar basınç", "iso 4413", "iso 4414",
                "oransal valf", "akış katsayısı", "hava tüketimi", "pnömatik hava", "boğulmuş akış",
                "kompresör kapasitesi", "iec 60534", "vdi 2173", "iso 8778", "nl/min", "scfm",
                "kavitasyon", "basınç tutmuyor", "hidrolik yağ"
            ),
            mediumWeightTerms = listOf(
                "silindir", "piston", "pompa", "valf", "boru", "akış", "basınç kaybı", "viskozite",
                "kv", "cv", "kompresör", "çevrim", "strok", "sızıntı", "hava kaçağı"
            ),
            regexHints = listOf(
                Regex("""\b\d+(?:[.,]\d+)?\s*(?:bar|m3/h|m³/h|nm3/h|nm³/h|l/dk|l/min|nl/min|scfm)\b""", RegexOption.IGNORE_CASE),
                Regex("""\b(?:kv|cv)\s*=?\s*\d+""", RegexOption.IGNORE_CASE)
            )
        ),
        WeightedRule(
            discipline = EngineeringDiscipline.MANUFACTURING_PRODUCTION,
            highWeightTerms = listOf(
                "cnc", "torna", "freze", "kesme hızı", "vc", "diş başına ilerleme", "fz",
                "mrr", "talaş kaldırma", "talaş derinliği", "iş mili devri", "matkap",
                "taylor", "takım ömrü", "kaplama", "tialn", "iso 1832", "karbür uç",
                "sac açınım", "büküm payı", "büküm düzeltme", "k faktörü", "abkant",
                "kaynak dikiş", "köşe kaynağı", "din en iso 5817", "çevrim süresi", "üretim maliyeti",
                "tırlama", "kaynak gözenek", "kaynak çatlağı"
            ),
            mediumWeightTerms = listOf(
                "talaş", "imalat", "kesici takım", "sac büküm", "kaynak", "paso", "işleme süresi",
                "yüzey bozukluğu", "takım kırılması"
            ),
            regexHints = listOf(
                Regex("""\bvc\s*=?\s*\d+""", RegexOption.IGNORE_CASE),
                Regex("""\bfz\s*=?\s*\d+""", RegexOption.IGNORE_CASE)
            )
        ),
        WeightedRule(
            discipline = EngineeringDiscipline.MAINTENANCE_RELIABILITY,
            highWeightTerms = listOf(
                "mtbf", "mttr", "mttf", "weibull", "oee", "kullanılabilirlik", "arıza oranı",
                "kestirimci bakım", "titreşim", "iso 10816", "iso 20816", "crest factor",
                "rms titreşim", "fft", "bpfo", "bpfi", "bsf", "ftf", "yağ analizi",
                "yağlama aralığı", "gres miktarı", "bakım plan", "iş emri", "kök neden"
            ),
            mediumWeightTerms = listOf(
                "bakım", "güvenilirlik", "arıza", "rulman arıza frekans", "periyodik bakım",
                "aşırı ısınma", "anormal ses", "arıza tespiti"
            )
        ),
        WeightedRule(
            discipline = EngineeringDiscipline.CIVIL_STRUCTURAL,
            highWeightTerms = listOf(
                "kiriş sehim", "mesnet tepkisi", "ankastre kiriş", "basit mesnet", "yayılı yük",
                "tekil yük", "eğilme momenti", "kesme kuvveti", "kesit modülü",
                "betonarme", "kolon kesit", "döşeme kalınlığı", "donatı alanı", "ts 500",
                "ipe", "hea", "heb", "upn", "çelik profil", "bulon bağlantısı",
                "zemin taşıma", "temel taban", "metraj", "tbdy", "c25", "c30", "b420c"
            ),
            mediumWeightTerms = listOf(
                "kiriş", "kolon", "döşeme", "donatı", "temel", "zemin", "çelik konstrüksiyon", "beton"
            ),
            regexHints = listOf(
                Regex("""\b(?:ipe|hea|heb|upn)\s*\d{2,3}\b""", RegexOption.IGNORE_CASE),
                Regex("""\bkn/m\b""", RegexOption.IGNORE_CASE)
            )
        ),
        WeightedRule(
            discipline = EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
            highWeightTerms = listOf(
                "birim dönüşüm", "birim çevir", "psi", "fahrenheit", "kelvin", "rad/s",
                "malzeme kütüphanesi", "malzeme karşılaştır", "4140", "42crmo4", "c45", "304", "316",
                "s355", "s235", "enterpolasyon", "lineer enterpolasyon", "ağırlıklı ortalama",
                "emniyet katsayısı", "birim ağırlık", "hacim hesabı"
            ),
            mediumWeightTerms = listOf(
                "yoğunluk", "akma dayanımı", "çekme dayanımı", "dönüştür", "kaç bar", "kaç mm"
            ),
            regexHints = listOf(
                Regex("""\b\d+(?:[.,]\d+)?\s*(?:bar|psi|mpa|kpa|kw|hp|°c|°f|mm|inch)\s*(?:->|to|kaç)\b""", RegexOption.IGNORE_CASE)
            )
        )
    )

    fun detect(
        question: String,
        fallbackDiscipline: EngineeringDiscipline = EngineeringDiscipline.MECHANICAL
    ): DisciplineDetectionResult {
        val text = question.trim()
        if (text.isBlank()) {
            return DisciplineDetectionResult(
                discipline = fallbackDiscipline,
                confidenceScore = 0.0,
                matchedKeywords = emptyList(),
                reasonTr = "Varsayılan disiplin kullanıldı."
            )
        }
        val lower = text.lowercase()

        var bestDiscipline = fallbackDiscipline
        var bestScore = 0.0
        var bestMatches = emptyList<String>()

        for (rule in rules) {
            var score = 0.0
            val matches = mutableListOf<String>()

            rule.highWeightTerms.forEach { term ->
                if (lower.contains(term)) {
                    score += 3.0
                    matches.add(term)
                }
            }
            rule.mediumWeightTerms.forEach { term ->
                if (lower.contains(term)) {
                    score += 1.4
                    matches.add(term)
                }
            }
            rule.regexHints.forEach { rx ->
                if (rx.containsMatchIn(text)) {
                    score += 2.2
                }
            }

            if (score > bestScore) {
                bestScore = score
                bestDiscipline = rule.discipline
                bestMatches = matches.distinct()
            }
        }

        if (bestScore <= 0.0) {
            return DisciplineDetectionResult(
                discipline = fallbackDiscipline,
                confidenceScore = 0.25,
                matchedKeywords = emptyList(),
                reasonTr = "Belirgin anahtar kelime bulunamadı; ${fallbackDiscipline.titleTr} seçildi."
            )
        }

        val confidence = (bestScore / (bestScore + 4.0)).coerceIn(0.45, 0.98)
        val matchedSummary = if (bestMatches.isEmpty()) {
            "birim/kalıp eşleşmesi"
        } else {
            bestMatches.take(4).joinToString(", ")
        }
        return DisciplineDetectionResult(
            discipline = bestDiscipline,
            confidenceScore = confidence,
            matchedKeywords = bestMatches,
            reasonTr = "Algılanan sinyaller ($matchedSummary) → ${bestDiscipline.titleTr}"
        )
    }
}
