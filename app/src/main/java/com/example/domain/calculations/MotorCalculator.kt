package com.example.domain.calculations

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sqrt

enum class MotorPhaseMode(val label: String, val shortLabel: String) {
    THREE_PHASE("Üç Fazlı (3~)", "3 Faz"),
    SINGLE_PHASE("Tek Fazlı (1~)", "1 Faz")
}

enum class MotorConnectionType(val label: String, val shortLabel: String) {
    STAR("Yıldız (Y)", "Y (Yıldız)"),
    DELTA("Üçgen (Δ)", "Δ (Üçgen)"),
    SINGLE_PHASE("Tek Faz (L-N)", "1~ (L-N)")
}

data class MotorResult(
    val mechanicalPowerKw: Double,
    val mechanicalPowerHp: Double,
    val ratedRpm: Double,
    val syncRpm: Double,
    val poleCount: Int,
    val slipPercent: Double,
    val motorTorqueNm: Double,
    val angularVelocityRadS: Double,
    val voltageVolts: Double,
    val currentAmps: Double,
    val powerFactorCosPhi: Double,
    val motorEfficiency: Double,
    val electricalActivePowerKw: Double,
    val gearboxRatio: Double,
    val gearboxEfficiency: Double,
    val outputRpm: Double,
    val outputTorqueNm: Double,
    val formulaSteps: String,
    val frequencyHz: Double = 50.0,
    val phaseMode: MotorPhaseMode = MotorPhaseMode.THREE_PHASE,
    val connectionType: MotorConnectionType = MotorConnectionType.STAR,
    val phaseVoltageVolts: Double = 0.0,
    val phaseCurrentAmps: Double = 0.0,
    val apparentPowerKva: Double = 0.0,
    val reactivePowerKvar: Double = 0.0,
    val motorLossKw: Double = 0.0,
    val gearboxOutputPowerKw: Double = 0.0,
    val gearboxLossKw: Double = 0.0,
    val totalSystemEfficiency: Double = 0.0,
    val isValid: Boolean = true,
    val validationErrors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val assumptions: List<String> = emptyList()
)

object MotorCalculator {

    private fun isFinitePositive(v: Double): Boolean = !v.isNaN() && !v.isInfinite() && v > 0.0

    /**
     * Parses efficiency supplied either as a decimal ratio (0 < v <= 1.0) or percentage (1.0 < v <= 100.0).
     * Returns null if out of physical bounds (<= 0 or > 100 or non-finite).
     */
    internal fun normalizeEfficiencyRatio(value: Double): Pair<Double, Boolean>? {
        if (value.isNaN() || value.isInfinite() || value <= 0.0 || value > 100.0) return null
        return if (value <= 1.0) {
            value to true // interpreted as decimal ratio
        } else {
            (value / 100.0) to false // interpreted as percentage
        }
    }

    fun calculateMotor(
        powerKw: Double,
        ratedRpm: Double,
        poleCount: Int = 4,
        frequencyHz: Double = 50.0,
        voltageVolts: Double = 400.0,
        powerFactorCosPhi: Double = 0.85,
        motorEfficiencyPercent: Double = 90.0,
        gearboxRatio: Double = 1.0,
        gearboxEfficiencyPercent: Double = 95.0,
        phaseMode: MotorPhaseMode = MotorPhaseMode.THREE_PHASE,
        connectionType: MotorConnectionType = MotorConnectionType.STAR
    ): MotorResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val assumptions = mutableListOf<String>()

        if (!isFinitePositive(powerKw)) {
            errors.add("Motor anma gücü (P) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (!isFinitePositive(ratedRpm)) {
            errors.add("Motor anma devri (n) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (poleCount <= 0 || poleCount % 2 != 0 || poleCount > 24) {
            errors.add("Kutup sayısı (2p) 2 ile 24 arasında pozitif bir çift tam sayı olmalıdır (Girilen: $poleCount).")
        }
        if (!isFinitePositive(frequencyHz) || frequencyHz > 400.0) {
            errors.add("Şebeke frekansı (f) 0'dan büyük ve en fazla 400 Hz olmalıdır.")
        }
        if (!isFinitePositive(voltageVolts)) {
            errors.add("Besleme gerilimi (V) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (powerFactorCosPhi.isNaN() || powerFactorCosPhi.isInfinite() || powerFactorCosPhi <= 0.0 || powerFactorCosPhi > 1.0) {
            errors.add("Güç faktörü (cos φ) 0 ile 1.0 arasında olmalıdır (0 < cos φ ≤ 1).")
        }

        val parsedEtaM = normalizeEfficiencyRatio(motorEfficiencyPercent)
        if (parsedEtaM == null) {
            errors.add("Motor verimi (η_motor) %0–%100 (veya ondalık 0–1) aralığında olmalıdır.")
        }
        if (!isFinitePositive(gearboxRatio)) {
            errors.add("Redüktör tahvil oranı (i) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        val parsedEtaG = normalizeEfficiencyRatio(gearboxEfficiencyPercent)
        if (parsedEtaG == null) {
            errors.add("Redüktör verimi (η_red) %0–%100 (veya ondalık 0–1) aralığında olmalıdır.")
        }

        val effectiveConn = when (phaseMode) {
            MotorPhaseMode.SINGLE_PHASE -> MotorConnectionType.SINGLE_PHASE
            MotorPhaseMode.THREE_PHASE ->
                if (connectionType == MotorConnectionType.SINGLE_PHASE) MotorConnectionType.STAR else connectionType
        }

        if (errors.isNotEmpty()) {
            val errorText = buildString {
                appendLine("GEÇERSİZ GİRDİ — HESAPLAMA DURDURULDU:")
                errors.forEach { appendLine("• $it") }
            }
            return MotorResult(
                mechanicalPowerKw = 0.0,
                mechanicalPowerHp = 0.0,
                ratedRpm = 0.0,
                syncRpm = 0.0,
                poleCount = poleCount,
                slipPercent = 0.0,
                motorTorqueNm = 0.0,
                angularVelocityRadS = 0.0,
                voltageVolts = 0.0,
                currentAmps = 0.0,
                powerFactorCosPhi = 0.0,
                motorEfficiency = 0.0,
                electricalActivePowerKw = 0.0,
                gearboxRatio = 0.0,
                gearboxEfficiency = 0.0,
                outputRpm = 0.0,
                outputTorqueNm = 0.0,
                formulaSteps = errorText,
                frequencyHz = 0.0,
                phaseMode = phaseMode,
                connectionType = effectiveConn,
                isValid = false,
                validationErrors = errors
            )
        }

        val pMech = powerKw
        val n = ratedRpm
        val p = poleCount
        val f = frequencyHz
        val vLine = voltageVolts
        val cosPhi = powerFactorCosPhi
        val (etaM, motorEffAsDecimal) = parsedEtaM!!
        val ratio = gearboxRatio
        val (etaG, gearEffAsDecimal) = parsedEtaG!!

        if (motorEffAsDecimal && etaM < 0.25) {
            warnings.add("Motor verimi çok düşük (${fmt2(etaM * 100)}%) — ondalık (0.91) yerine % değer girdiyseniz kontrol ediniz.")
        }
        if (gearEffAsDecimal && etaG < 0.25) {
            warnings.add("Redüktör verimi çok düşük (${fmt2(etaG * 100)}%) — ondalık (0.95) yerine % değer girdiyseniz kontrol ediniz.")
        }

        // 1. Senkron Devir: n_s = 120 * f / p
        val syncRpm = (120.0 * f) / p.toDouble()

        // 2. Kayma (Slip): s = (n_s - n) / n_s * 100
        val slip = ((syncRpm - n) / syncRpm) * 100.0
        if (n > syncRpm + 1e-6) {
            warnings.add(
                "Anma devri (${fmt1(n)} d/dk), senkron devri (${fmt1(syncRpm)} d/dk) aşmaktadır (s = ${fmt2(slip)}%). " +
                    "Sabit şebeke frekansında standart asenkron motorda n < n_s olmalıdır; yalnızca VFD yüksek frekans veya rejeneratif frenleme için geçerlidir."
            )
        } else if (abs(n - syncRpm) < 1e-3) {
            assumptions.add("Anma devri senkron devre eşit (s = %0): Senkron veya sabit mıknatıslı (PM) motor çalışma rejimi varsayıldı.")
        } else {
            assumptions.add("Asenkron motor çalışma rejimi: Kayma s = %${fmt2(slip)} (n = ${fmt1(n)} d/dk < n_s = ${fmt1(syncRpm)} d/dk).")
        }
        if (abs(n - syncRpm) > 1e-3 && slip > 15.0) {
            warnings.add("Yüksek kayma değeri (%${fmt2(slip)}): Kutup sayısı (2p=$p) ile motor anma devrinin (${fmt1(n)} d/dk) eşleştiğini doğrulayınız.")
        }

        // 3. Açısal Hız: ω = 2πn / 60
        val omega = (2.0 * PI * n) / 60.0

        // 4. Motor Mili Torku: T = P_watt / ω = (30000 / π) * P_kW / n ≈ 9549.3 * P_kW / n
        val torqueNm = (pMech * 1000.0) / omega

        // 5. Elektriksel Güçler (Aktif, Görünür, Reaktif)
        // P_elek = P_mek / η_motor
        val pElekKw = pMech / etaM
        val motorLossKw = pElekKw - pMech
        val apparentKva = pElekKw / cosPhi
        val reactiveKvar = sqrt((apparentKva * apparentKva - pElekKw * pElekKw).coerceAtLeast(0.0))

        // 6. Hat ve Faz Akım / Gerilim Hesapları
        val currentLine: Double
        val vPhase: Double
        val iPhase: Double
        when (phaseMode) {
            MotorPhaseMode.SINGLE_PHASE -> {
                currentLine = (pElekKw * 1000.0) / (vLine * cosPhi)
                vPhase = vLine
                iPhase = currentLine
                assumptions.add("Tek fazlı besleme (1~): P_elek = V · I · cosφ formülü ve V_faz = V_hat kullanıldı.")
            }
            MotorPhaseMode.THREE_PHASE -> {
                currentLine = (pElekKw * 1000.0) / (sqrt(3.0) * vLine * cosPhi)
                when (effectiveConn) {
                    MotorConnectionType.STAR -> {
                        vPhase = vLine / sqrt(3.0)
                        iPhase = currentLine
                        assumptions.add("Üç fazlı Yıldız (Y) bağlantı: Hat gerilimi V_L = ${fmt1(vLine)} V, sargı faz gerilimi V_faz = V_L/√3 = ${fmt1(vPhase)} V, I_faz = I_hat.")
                    }
                    MotorConnectionType.DELTA -> {
                        vPhase = vLine
                        iPhase = currentLine / sqrt(3.0)
                        assumptions.add("Üç fazlı Üçgen (Δ) bağlantı: Sargı faz gerilimi V_faz = V_L = ${fmt1(vLine)} V, sargı faz akımı I_faz = I_hat/√3 = ${fmt2(iPhase)} A.")
                    }
                    MotorConnectionType.SINGLE_PHASE -> {
                        vPhase = vLine / sqrt(3.0)
                        iPhase = currentLine
                    }
                }
            }
        }

        if (ratio < 1.0) {
            warnings.add("Tahvil oranı i = ${fmt3(ratio)} < 1.0: Hız yükseltici (multiplikatör) kademe olarak değerlendirilmektedir.")
        }
        assumptions.add("Motor gücü mildeki mekanik çıkış gücü (P_mek), şebekeden çekilen güç ise P_elek = P_mek / η_motor olarak ayrıştırılmıştır.")

        // 7. Redüktör Çıkışı
        val nOut = n / ratio
        val tOut = torqueNm * ratio * etaG
        val pGearboxOutKw = pMech * etaG
        val gearboxLossKw = pMech - pGearboxOutKw
        val totalSysEff = etaM * etaG

        val steps = buildString {
            appendLine("1. SENKRON DEVİR VE KAYMA (f = ${fmt1(f)} Hz, 2p = $p Kutup):")
            appendLine("   • Senkron Devir: n_s = 120·f / p = 120 × ${fmt1(f)} / $p = ${fmt1(syncRpm)} d/dk")
            appendLine("   • Kayma Oranı: s = (n_s - n) / n_s × 100 = (${fmt1(syncRpm)} - ${fmt1(n)}) / ${fmt1(syncRpm)} = %${fmt2(slip)}")
            appendLine("2. AÇISAL HIZ VE MOTOR MİLİ TORKU:")
            appendLine("   • Açısal Hız: ω = 2π·n / 60 = ${fmt3(omega)} rad/s")
            appendLine("   • Motor Mili Torku: T = P_mek / ω = 9549.3 × ${fmt2(pMech)} / ${fmt1(n)} = ${fmt2(torqueNm)} N·m")
            appendLine("3. ELEKTRİKSEL GÜÇ ANALİZİ (${phaseMode.label} / ${effectiveConn.label}):")
            appendLine("   • Mekanik Çıkış Gücü: P_mek = ${fmt2(pMech)} kW (${fmt2(pMech * 1.35962)} HP)")
            appendLine("   • Elektriksel Aktif Giriş Gücü: P_elek = P_mek / η_motor = ${fmt2(pMech)} / ${fmt3(etaM)} = ${fmt2(pElekKw)} kW")
            appendLine("   • Motor Güç Kaybı (Isı): P_kayıp,m = P_elek - P_mek = ${fmt2(motorLossKw)} kW")
            appendLine("   • Görünür Güç (S): S = P_elek / cosφ = ${fmt2(apparentKva)} kVA | Reaktif Güç (Q): ${fmt2(reactiveKvar)} kVAr")
            if (phaseMode == MotorPhaseMode.THREE_PHASE) {
                appendLine("   • Hat Akımı: I_L = P_elek / (√3 · V_L · cosφ) = ${fmt2(currentLine)} A (V_L = ${fmt1(vLine)} V, V_faz = ${fmt1(vPhase)} V, I_faz = ${fmt2(iPhase)} A)")
            } else {
                appendLine("   • Tek Faz Akımı: I = P_elek / (V · cosφ) = ${fmt2(currentLine)} A (V = ${fmt1(vLine)} V)")
            }
            appendLine("4. REDÜKTÖR ÇIKIŞI (i = ${fmt2(ratio)}, η_red = %${fmt1(etaG * 100.0)}):")
            appendLine("   • Redüktör Çıkış Devri: n_çıkış = n / i = ${fmt1(n)} / ${fmt2(ratio)} = ${fmt2(nOut)} d/dk")
            appendLine("   • Redüktör Çıkış Gücü: P_çıkış = P_mek × η_red = ${fmt2(pGearboxOutKw)} kW (Kayıp: ${fmt2(gearboxLossKw)} kW)")
            appendLine("   • Redüktör Çıkış Torku: T_çıkış = T_motor × i × η_red = ${fmt2(tOut)} N·m (${fmt2(tOut / 9.80665)} kgf·m)")
            appendLine("   • Toplam Sistem Verimi (Motor × Redüktör): η_toplam = %${fmt1(totalSysEff * 100.0)}")
        }

        return MotorResult(
            mechanicalPowerKw = pMech,
            mechanicalPowerHp = pMech * 1.35962,
            ratedRpm = n,
            syncRpm = syncRpm,
            poleCount = p,
            slipPercent = slip,
            motorTorqueNm = torqueNm,
            angularVelocityRadS = omega,
            voltageVolts = vLine,
            currentAmps = currentLine,
            powerFactorCosPhi = cosPhi,
            motorEfficiency = etaM,
            electricalActivePowerKw = pElekKw,
            gearboxRatio = ratio,
            gearboxEfficiency = etaG,
            outputRpm = nOut,
            outputTorqueNm = tOut,
            formulaSteps = steps,
            frequencyHz = f,
            phaseMode = phaseMode,
            connectionType = effectiveConn,
            phaseVoltageVolts = vPhase,
            phaseCurrentAmps = iPhase,
            apparentPowerKva = apparentKva,
            reactivePowerKvar = reactiveKvar,
            motorLossKw = motorLossKw,
            gearboxOutputPowerKw = pGearboxOutKw,
            gearboxLossKw = gearboxLossKw,
            totalSystemEfficiency = totalSysEff,
            isValid = true,
            validationErrors = emptyList(),
            warnings = warnings,
            assumptions = assumptions
        )
    }

    private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
    private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
    private fun fmt3(v: Double): String = String.format(Locale.US, "%.3f", v)
}
