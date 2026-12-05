package com.example.domain.calculations

import kotlin.math.pow

enum class ReducerType(val label: String, val typicalEfficiencyPerStage: Double, val defaultStages: Int) {
    HELICAL("Helisel Dişlili Redüktör", 0.97, 2),
    WORM("Sonsuz Vidalı Redüktör", 0.78, 1),
    PLANETARY("Planet Redüktör", 0.96, 2),
    BEVEL_HELICAL("Konik-Helisel Redüktör", 0.96, 2),
    SPUR("Düz Dişlili Redüktör", 0.97, 1)
}

enum class LoadCharacteristic(val label: String, val baseFactor: Double) {
    UNIFORM("Düzgün Yük (Fan, Bant, Jeneratör)", 1.0),
    MODERATE("Orta Şoklu (Karıştırıcı, Vinç, Konveyör)", 1.25),
    HEAVY("Ağır Şoklu (Kırıcı, Pres, Değirmen)", 1.6)
}

enum class DailyOperatingHours(val label: String, val hourMultiplier: Double) {
    SHORT("Hafif (< 2 saat/gün)", 0.85),
    NORMAL("Normal (2 - 8 saat/gün)", 1.0),
    LONG("Sürekli (8 - 16 saat/gün)", 1.15),
    HEAVY_DUTY("Ağır Sürekli (> 16 saat/gün)", 1.3)
}

enum class StartFrequency(val label: String, val startMultiplier: Double) {
    LOW("Düşük (< 10 kalkış/saat)", 1.0),
    MEDIUM("Orta (10 - 60 kalkış/saat)", 1.1),
    HIGH("Yüksek (> 60 kalkış/saat)", 1.25)
}

data class ReducerStage(
    val stageNumber: Int,
    val ratio: Double,
    val inputRpm: Double,
    val outputRpm: Double,
    val torqueInNm: Double,
    val torqueOutNm: Double,
    val stageEfficiency: Double
)

data class ReducerResult(
    val type: ReducerType,
    val motorPowerKw: Double,
    val motorRpm: Double,
    val desiredOutputRpm: Double,
    val stageCount: Int,
    val totalRatio: Double,
    val actualOutputRpm: Double,
    val totalEfficiency: Double,
    val inputTorqueNm: Double,
    val outputPowerKw: Double,
    val powerLossKw: Double,
    val outputTorqueNm: Double,
    val serviceFactor: Double,
    val requiredNominalTorqueNm: Double,
    val stages: List<ReducerStage>,
    val formulaSteps: String
)

object ReducerCalculator {

    fun calculateReducer(
        motorPowerKw: Double,
        motorRpm: Double,
        desiredOutputRpm: Double? = null,
        explicitRatio: Double? = null,
        stageCount: Int = 2,
        efficiencyPercent: Double? = null,
        type: ReducerType = ReducerType.HELICAL,
        loadType: LoadCharacteristic = LoadCharacteristic.MODERATE,
        dailyHours: DailyOperatingHours = DailyOperatingHours.NORMAL,
        starts: StartFrequency = StartFrequency.LOW,
        customServiceFactor: Double? = null
    ): ReducerResult {
        val pIn = motorPowerKw.coerceAtLeast(0.01)
        val nIn = motorRpm.coerceAtLeast(1.0)
        val stagesNum = stageCount.coerceIn(1, 4)

        // 1. Oran belirleme
        val ratio = when {
            explicitRatio != null && explicitRatio > 0.0 -> explicitRatio
            desiredOutputRpm != null && desiredOutputRpm > 0.0 -> nIn / desiredOutputRpm
            else -> 10.0
        }.coerceAtLeast(1.0)

        val nOut = nIn / ratio

        // 2. Verim belirleme (kullanıcı girdi veya kademe başına tipik verim)
        val etaTotal = if (efficiencyPercent != null && efficiencyPercent > 0.0) {
            (efficiencyPercent / 100.0).coerceIn(0.1, 0.999)
        } else {
            type.typicalEfficiencyPerStage.pow(stagesNum.toDouble()).coerceIn(0.3, 0.99)
        }

        // 3. Güç ve Torklar:
        // T = 9550 * P / n
        val tIn = (9550.0 * pIn) / nIn
        val pOut = pIn * etaTotal
        val pLoss = pIn - pOut
        val tOut = (9550.0 * pOut) / nOut // = tIn * ratio * etaTotal

        // 4. Servis faktörü:
        val sf = customServiceFactor?.coerceIn(0.8, 3.5)
            ?: (loadType.baseFactor * dailyHours.hourMultiplier * starts.startMultiplier).coerceIn(0.8, 3.5)
        val requiredTorque = tOut * sf

        // 5. Kademe dağılımı (eşit geometric dağılım: i_kademe = i^(1/k))
        val stageRatio = ratio.pow(1.0 / stagesNum.toDouble())
        val stageEta = etaTotal.pow(1.0 / stagesNum.toDouble())

        val stageList = mutableListOf<ReducerStage>()
        var curRpm = nIn
        var curTorque = tIn
        for (st in 1..stagesNum) {
            val nextRpm = curRpm / stageRatio
            val nextTorque = curTorque * stageRatio * stageEta
            stageList.add(
                ReducerStage(
                    stageNumber = st,
                    ratio = stageRatio,
                    inputRpm = curRpm,
                    outputRpm = nextRpm,
                    torqueInNm = curTorque,
                    torqueOutNm = nextTorque,
                    stageEfficiency = stageEta
                )
            )
            curRpm = nextRpm
            curTorque = nextTorque
        }

        val steps = buildString {
            appendLine("1. KİNEMATİK VE ÇEVRİM ORANI:")
            appendLine("   • Motor Devri: n_giriş = $nIn d/dk")
            appendLine("   • İstenen Çıkış Devri: n_çıkış = ${String.format("%.1f", nOut)} d/dk")
            appendLine("   • Toplam Tahvil Oranı: i = n_giriş / n_çıkış = $nIn / ${String.format("%.1f", nOut)} = ${String.format("%.2f", ratio)}")
            appendLine("   • Kademe Sayısı: $stagesNum Kademe (${type.label})")
            appendLine()
            appendLine("2. GÜÇ VE VERİM DENGESİ:")
            appendLine("   • Motor Giriş Gücü: P_giriş = $pIn kW")
            appendLine("   • Toplam Redüktör Verimi: η = %${String.format("%.1f", etaTotal * 100.0)}")
            appendLine("   • Çıkış Gücü: P_çıkış = P_giriş × η = $pIn × ${String.format("%.3f", etaTotal)} = ${String.format("%.2f", pOut)} kW")
            appendLine("   • Termal Güç Kaybı: P_kayıp = P_giriş - P_çıkış = ${String.format("%.2f", pLoss)} kW")
            appendLine()
            appendLine("3. TORK HESAPLAMALARI:")
            appendLine("   • Giriş Torku: T_giriş = 9550 × P_giriş / n_giriş = 9550 × $pIn / $nIn = ${String.format("%.2f", tIn)} N·m")
            appendLine("   • Teorik/Gerçek Çıkış Torku: T_çıkış = T_giriş × i × η = ${String.format("%.1f", tOut)} N·m (${String.format("%.1f", tOut / 9.81)} kgf·m)")
            appendLine()
            appendLine("4. SERVİS FAKTÖRÜ VE REDÜKTÖR SEÇİMİ:")
            appendLine("   • Yük: ${loadType.label} (Temel: ${loadType.baseFactor})")
            appendLine("   • Çalışma Süresi: ${dailyHours.label} (Çarpan: ${dailyHours.hourMultiplier})")
            appendLine("   • Kalkış Sıklığı: ${starts.label} (Çarpan: ${starts.startMultiplier})")
            appendLine("   • Hesaplanan Servis Faktörü (fs): ${String.format("%.2f", sf)}")
            appendLine("   • Seçilecek Redüktörün Min. Anma Torku: T_gerekli = T_çıkış × fs = ${String.format("%.1f", requiredTorque)} N·m")
            appendLine()
            appendLine("5. KADEMELER ARASI DAĞILIM:")
            stageList.forEach { s ->
                appendLine("   • Kademe ${s.stageNumber}: i_${s.stageNumber} = ${String.format("%.2f", s.ratio)} | Giriş: ${String.format("%.1f", s.inputRpm)} d/dk, ${String.format("%.1f", s.torqueInNm)} Nm -> Çıkış: ${String.format("%.1f", s.outputRpm)} d/dk, ${String.format("%.1f", s.torqueOutNm)} Nm")
            }
        }

        return ReducerResult(
            type = type,
            motorPowerKw = pIn,
            motorRpm = nIn,
            desiredOutputRpm = desiredOutputRpm ?: nOut,
            stageCount = stagesNum,
            totalRatio = ratio,
            actualOutputRpm = nOut,
            totalEfficiency = etaTotal,
            inputTorqueNm = tIn,
            outputPowerKw = pOut,
            powerLossKw = pLoss,
            outputTorqueNm = tOut,
            serviceFactor = sf,
            requiredNominalTorqueNm = requiredTorque,
            stages = stageList,
            formulaSteps = steps
        )
    }
}
