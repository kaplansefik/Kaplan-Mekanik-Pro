package com.example.data.model

data class EngineeringMaterial(
    val id: String,
    val name: String,
    val standardNorm: String, // e.g. "AISI 1045 / DIN 1.1191 / C45"
    val category: MaterialCategory,
    val density: Double, // kg/m³
    val elasticModulus: Double, // GPa
    val shearModulus: Double, // GPa
    val poissonRatio: Double,
    val yieldStrength: Double, // MPa
    val tensileStrength: Double, // MPa
    val hardness: String, // e.g. "170-210 HB" or "58-62 HRC"
    val elongationPercent: Double, // %
    val thermalConductivity: Double, // W/(m·K)
    val specificHeat: Double, // J/(kg·K)
    val meltingPoint: Double, // °C
    val thermalExpansion: Double, // 10⁻⁶ / K
    val fatigueLimit: Double, // MPa
    val shearStrength: Double, // MPa
    val chemicalComposition: String, // % elements
    val heatTreatmentCondition: String, // e.g. "Normalleştirilmiş / Islah Edilmiş"
    val standardSource: String, // e.g. "DIN EN 10083-2, ASM Metals Handbook"
    val dataSourceReference: String = "", // Explicit published standard/handbook reference
    val operatingTempRangeC: String = "-40 °C ile +120 °C arası", // Operating temperature range
    val equivalenceWarningTr: String = "DIN EN / ISO / AISI / ASTM standartları arasındaki eşdeğerlikler yaklaşık karşılıktır; kimyasal ve mekanik toleranslar üretici sertifikasından doğrulanmalıdır.",
    val verificationStatus: String = "Doğrulanmış", // "Doğrulanmış" / "Kısmi / Eksik"
    val lastVerifiedDate: String = "2026-03",
    val dataProvider: String = "DIN EN / ISO / ASM Metals Handbook",
    val unverifiedPropertyKeys: Set<String> = emptySet() // Properties not defined/verified in datasheet (never fabricated)
) {
    fun verifiedDensityOrNull(): Double? =
        if (density > 0.0 && "density" !in unverifiedPropertyKeys) density else null

    fun verifiedElasticModulusOrNull(): Double? =
        if (elasticModulus > 0.0 && "elasticModulus" !in unverifiedPropertyKeys) elasticModulus else null

    fun verifiedShearModulusOrNull(): Double? =
        if (shearModulus > 0.0 && "shearModulus" !in unverifiedPropertyKeys) shearModulus else null

    fun verifiedYieldStrengthOrNull(): Double? =
        if (yieldStrength > 0.0 && "yieldStrength" !in unverifiedPropertyKeys) yieldStrength else null

    fun verifiedTensileStrengthOrNull(): Double? =
        if (tensileStrength > 0.0 && "tensileStrength" !in unverifiedPropertyKeys) tensileStrength else null

    fun verifiedHardnessOrNull(): String? =
        if (hardness.isNotBlank() && "hardness" !in unverifiedPropertyKeys) hardness else null

    fun verifiedThermalExpansionOrNull(): Double? =
        if (thermalExpansion > 0.0 && "thermalExpansion" !in unverifiedPropertyKeys) thermalExpansion else null

    fun verifiedThermalConductivityOrNull(): Double? =
        if (thermalConductivity > 0.0 && "thermalConductivity" !in unverifiedPropertyKeys) thermalConductivity else null

    fun verifiedFatigueLimitOrNull(): Double? =
        if (fatigueLimit > 0.0 && "fatigueLimit" !in unverifiedPropertyKeys) fatigueLimit else null

    fun verifiedMeltingPointOrNull(): Double? =
        if (meltingPoint > 0.0 && "meltingPoint" !in unverifiedPropertyKeys) meltingPoint else null
}

enum class MaterialCategory(val titleTr: String) {
    CARBON_STEEL("Karbon Çelikleri"),
    ALLOY_STEEL("Alaşımlı Çelikler"),
    STAINLESS_STEEL("Paslanmaz Çelikler"),
    TOOL_STEEL("Takım Çelikleri"),
    ALUMINUM("Alüminyum Alaşımları"),
    COPPER("Saf Bakır"),
    BRASS("Pirinç Alaşımları"),
    BRONZE("Bronz Alaşımları"),
    TITANIUM("Titanyum Alaşımları"),
    CAST_IRON("Dökme Demirler"),
    POLYMERS("Polimerler & Kauçuklar"),
    ENGINEERING_PLASTICS("Teknik Plastikler")
}

/**
 * P8 Ortak Malzeme Kütüphanesi Ana Grupları.
 * 9 temel mühendislik grubu + diğer özel alaşımlar.
 */
enum class MaterialP8Group(val titleTr: String) {
    STRUCTURAL_STEELS("Yapı Çelikleri"),
    QUENCHED_TEMPERED_STEELS("Islah Çelikleri"),
    TOOL_STEELS("Takım Çelikleri"),
    STAINLESS_STEELS("Paslanmaz Çelikler"),
    ALUMINUM_ALLOYS("Alüminyum Alaşımları"),
    COPPER_ALLOYS("Bakır Alaşımları"),
    CAST_IRONS("Dökme Demirler"),
    POLYMERS("Polimerler"),
    TECHNICAL_PLASTICS("Teknik Plastikler"),
    SPECIALTY_AND_CARBURIZING("Sementasyon & Titanyum")
}
