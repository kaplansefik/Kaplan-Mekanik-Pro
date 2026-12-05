package com.example.domain.platform

import kotlin.math.abs

data class DisciplineAiProfile(
    val discipline: EngineeringDiscipline,
    val expertiseSummaryTr: String,
    val recommendedUnitsTr: String,
    val primaryStandardIds: List<String>,
    val verifiedEngineModuleKeys: List<String>
)

/**
 * Doğrulanmış hesaplama motoru çıktısı ile KAPLAN AI tahmini arasında şeffaf ayrım sağlar.
 */
data class AiVsEngineComparisonEntry(
    val parameterNameTr: String,
    val engineVerifiedValue: Double?,
    val engineUnit: String,
    val aiEstimatedValue: Double?,
    val aiUnit: String,
    val noteTr: String
) {
    val engineOrigin: EngineeringResultOrigin = EngineeringResultOrigin.ENGINE_VERIFIED
    val aiOrigin: EngineeringResultOrigin = EngineeringResultOrigin.AI_ESTIMATE

    fun relativeDifferencePercent(): Double? {
        val eng = engineVerifiedValue ?: return null
        val ai = aiEstimatedValue ?: return null
        if (eng == 0.0) return null
        val convertedAi = if (engineUnit == aiUnit || aiUnit.isBlank()) {
            ai
        } else {
            EngineeringUnitSystem.convertOrNull(ai, aiUnit, engineUnit) ?: return null
        }
        return abs(convertedAi - eng) / abs(eng) * 100.0
    }
}

/**
 * Çok Disiplinli KAPLAN AI Bağlam ve Çapraz Doğrulama Altyapısı.
 * AI yanıtları her zaman "AI tahmini / ön yorum" olarak etiketlenir; kesin tasarım kararı
 * yerine doğrudan ilgili mühendislik hesap motoruna yönlendirme bilgisi taşır.
 */
object KaplanAiDisciplineContext {

    val profiles: List<DisciplineAiProfile> = EngineeringDiscipline.entries.map { discipline ->
        val stdIds = TechnicalStandardsRegistry.findForDiscipline(discipline).map { it.id }
        val activeKeys = PlatformModuleRegistry.activeModulesForDiscipline(discipline).map { it.moduleKey }
        DisciplineAiProfile(
            discipline = discipline,
            expertiseSummaryTr = discipline.descriptionTr,
            recommendedUnitsTr = discipline.unitScopeTr,
            primaryStandardIds = stdIds,
            verifiedEngineModuleKeys = activeKeys
        )
    }

    fun profileFor(discipline: EngineeringDiscipline): DisciplineAiProfile =
        profiles.first { it.discipline == discipline }

    fun buildDisciplineContextDirective(discipline: EngineeringDiscipline): String {
        val profile = profileFor(discipline)
        val standardsText = profile.primaryStandardIds
            .mapNotNull { TechnicalStandardsRegistry.findById(it)?.standardNumber }
            .joinToString(", ")
            .ifBlank { "SI / ISO genel kuralları" }
        val activeToolsText = if (profile.verifiedEngineModuleKeys.isEmpty()) {
            "Bu disiplin hesaplama modülleri henüz ${discipline.targetPhase.code} fazında planlanmaktadır; kesin sonuç üretmek yerine ön tasarım açıklaması yap."
        } else {
            "Doğrulanmış yerel motor anahtarları: ${profile.verifiedEngineModuleKeys.joinToString(", ")}"
        }
        return """
            [DİSİPLİN BAĞLAMI: ${discipline.titleTr}]
            Kapsam: ${profile.expertiseSummaryTr}
            Birimler: ${profile.recommendedUnitsTr}
            Referans Standartlar: $standardsText
            Motor Durumu: $activeToolsText
            KURAL: Yaptığın sayısal yorumları 'Yapay Zekâ Ön Tahmini' olarak işaretle; doğrulanmış hesap motoru sonucunun yerine koyma. Eksik katalog veya proje verisi varsa asla uydurma.
        """.trimIndent()
    }

    fun isTroubleshootingQuery(question: String): Boolean {
        val lower = question.trim().lowercase()
        val faultTerms = listOf(
            "arıza", "neden", "sorun", "hata", "çalışmıyor", "çekmiyor", "atıyor",
            "ısınıyor", "ısınma", "titreşim", "ses yapıyor", "uğultu", "tıkırtı",
            "sızıntı", "kaçak", "düşüyor", "tutmuyor", "kavitasyon", "tırlama",
            "çatlak", "gözenek", "kırıl", "yanık", "kararsız", "kök neden"
        )
        return faultTerms.any { lower.contains(it) }
    }

    fun buildMultiDisciplineSystemPrompt(
        discipline: EngineeringDiscipline,
        isAutoDetected: Boolean,
        verifiedEngineSummary: String? = null,
        missingParameterHint: String? = null,
        isTroubleshooting: Boolean = false
    ): String {
        val directive = buildDisciplineContextDirective(discipline)
        val detectionTag = if (isAutoDetected) "Otomatik Algılanan Disiplin" else "Kullanıcı Seçimi Disiplin"
        val domainGuidance = when (discipline) {
            EngineeringDiscipline.MECHANICAL ->
                "Makine elemanları, rulman (ISO 281/76), dişli (ISO 53/DIN 3990), kama (DIN 6885), tolerans (ISO 286), GD&T (ISO 1101) ve şaft mukavemeti terminolojisiyle adım adım yanıt ver."
            EngineeringDiscipline.ELECTRICAL_ELECTRONICS ->
                "IEC 60364 kablo kesiti, gerilim düşümü, üç faz güç (P=√3·U·I·cosφ), kompanzasyon, trafo ve sigorta/şalter (MCB/MCCB) seçimi kurallarına göre yanıt ver."
            EngineeringDiscipline.HYDRAULIC_PNEUMATIC ->
                "ISO 4413/4414, silindir itme/çekme kuvveti, pompa hidrolik/mil gücü, akümülatör P0 (DIN 24552), Darcy-Weisbach basınç kaybı, oransal valf (Kv/Cv, IEC 60534-2-1 / VDI 2173) ve pnömatik hava tüketimi (Nl/min, ISO 8778) denklemleriyle yanıt ver."
            EngineeringDiscipline.AUTOMATION_CONTROL ->
                "IEC 61131-3 PLC I/O, 4–20 mA (NAMUR NE 43) ve 0–10 V ölçekleme, PID ayarlama, VFD sürücü, encoder PPR/RPM ve Modbus/Profinet haberleşme kurallarıyla yanıt ver."
            EngineeringDiscipline.MANUFACTURING_PRODUCTION ->
                "CNC kesme hızı Vc, devir n, ilerleme Vf/fz, MRR, Taylor takım ömrü, ISO 1832 uç geometrisi, sac büküm K-faktörü/açınım ve ISO 5817 kaynak kurallarıyla yanıt ver."
            EngineeringDiscipline.MAINTENANCE_RELIABILITY ->
                "MTBF, MTTR, MTTF, Kullanılabilirlik, Weibull (β, η), OEE, ISO 10816/20816 titreşim şiddet sınırları, rulman arıza frekansları (BPFO/BPFI/BSF/FTF) ve yağlama kurallarıyla yanıt ver."
            EngineeringDiscipline.CIVIL_STRUCTURAL ->
                "Statik kiriş mesnet tepkileri, eğilme/kesme/sehim, TS 500 betonarme ön boyut ve donatı, EN 10365 IPE/HEA/HEB/UPN çelik profiller ve zemin etüdü uyarılarıyla yanıt ver."
            EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
            EngineeringDiscipline.KAPLAN_AI ->
                "SI birim dönüşümleri (ISO 80000), malzeme kütüphanesi karşılaştırmaları, emniyet katsayısı ve çapraz disiplin mühendislik prensipleriyle yanıt ver."
        }
        return buildString {
            appendLine("Sen KAPLAN MEKANİK PRO uygulamasının kıdemli çok disiplinli KAPLAN AI mühendislik asistanısın.")
            appendLine("$detectionTag: ${discipline.titleTr}")
            appendLine(directive)
            appendLine("Alan Uzmanlığı: $domainGuidance")
            if (!verifiedEngineSummary.isNullOrBlank()) {
                appendLine()
                appendLine(verifiedEngineSummary)
                appendLine("ÖNEMLİ: Yukarıdaki doğrulanmış hesap motoru sayısal sonuçlarıyla çelişme; ikinci bir bağımsız sonuç uydurma. Formülleri, değişken/birimleri, adımları, varsayımları ve standart kaynaklarını adım adım açıkla.")
            }
            if (!missingParameterHint.isNullOrBlank()) {
                appendLine()
                appendLine("[EKSİK PARAMETRE TESPİTİ]")
                appendLine(missingParameterHint)
                appendLine("ÖNEMLİ: Eksik parametreleri kullanıcıdan iste; varsayımsal değerle kesin sayısal sonuç üretme.")
            }
            if (isTroubleshooting) {
                appendLine()
                appendLine("[ARIZA VE SORUN GİDERME PROTOKOLÜ]")
                appendLine("Kullanıcının arıza/sorun giderme sorusunu şu başlıklarla yapılandır:")
                appendLine("1) Arıza Belirtileri ve İlk Kontrol")
                appendLine("2) Olası Nedenler (Olasılık sırasıyla)")
                appendLine("3) Kontrol ve Ölçüm Adımları (Kumpas, multimetre, manometre, vibrasyon vb.)")
                appendLine("4) Çözüm Önerileri")
                appendLine("5) İş Güvenliği ve Yetkili Personel Uyarısı: Tehlikeli elektrik (pano, yüksek gerilim), basınçlı hidrolik/pnömatik hatlar ve dönen makinelerde enerji kesme, basınç tahliyesi, Kilitleme-Etiketleme (LOTO) ve yetkili/ehliyetli personel zorunluluğunu açıkça vurgula.")
            }
            appendLine()
            appendLine("ZORUNLU İLKELER:")
            appendLine("1. Türkçe, net, adım adım (Formül, Değişkenler/Birimler, Girdiler, İşlem Adımları, Sonuç, Varsayımlar ve Kaynak Standart/Üretici Referansı) yapılandırılmış teknik yanıt ver.")
            appendLine("2. Doğrulanmamış standart numarası, katalog kodu, tablo değeri veya kalibreli ölçek olmadan fotoğraftan kesin mm ölçüsü ASLA uydurma.")
            appendLine("3. Eksik teknik veri varsa bunu açıkça belirt ve kullanıcıdan hangi ölçü/parametreyi girmesi gerektiğini söyle.")
            appendLine("4. Elektrik panoları, basınçlı kap/hatlar veya tehlikeli mekanik müdahaleler söz konusuysa her zaman iş güvenliği ve yetkili personel uyarısı ekle.")
        }.trimIndent()
    }
}
