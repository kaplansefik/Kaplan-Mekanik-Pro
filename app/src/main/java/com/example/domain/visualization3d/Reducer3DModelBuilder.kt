package com.example.domain.visualization3d

import com.example.domain.calculations.ReducerResult
import com.example.domain.calculations.ReducerType
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

data class Reducer3DParams(
    val type: ReducerType,
    val stageCount: Int,
    val totalRatio: Double,
    val motorPowerKw: Double,
    val inputRpm: Double,
    val outputRpm: Double,
    val inputTorqueNm: Double,
    val outputTorqueNm: Double,
    val serviceFactor: Double
) {
    companion object {
        fun fromResult(res: ReducerResult): Reducer3DParams = Reducer3DParams(
            type = res.type,
            stageCount = res.stageCount,
            totalRatio = res.totalRatio,
            motorPowerKw = res.motorPowerKw,
            inputRpm = res.motorRpm,
            outputRpm = res.actualOutputRpm,
            inputTorqueNm = res.inputTorqueNm,
            outputTorqueNm = res.outputTorqueNm,
            serviceFactor = res.serviceFactor
        )
    }
}

object Reducer3DModelBuilder {

    private const val COLOR_HOUSING = 0xFF2D3139.toInt()
    private const val COLOR_HOUSING_FLANGE = 0xFF3C414D.toInt()
    private const val COLOR_COVER = 0xFF1D2028.toInt()
    private const val COLOR_SHAFT = 0xFFD4D8DF.toInt()
    private const val COLOR_PINION = 0xFFFF8A00.toInt()
    private const val COLOR_PINION_TEETH = 0xFFFFB74D.toInt()
    private const val COLOR_WHEEL = 0xFF525866.toInt()
    private const val COLOR_WHEEL_TEETH = 0xFFE5E7EB.toInt()
    private const val COLOR_BEARING_RACE = 0xFF9CA3AF.toInt()
    private const val COLOR_BEARING_BALL = 0xFFF59E0B.toInt()
    private const val COLOR_FASTENER = 0xFFFBBF24.toInt()

    /**
     * Builds a complete 3D reducer assembly (Housing, Shafts, Gear sets, Bearings, Covers, Fasteners)
     * with real exploded-view offset vectors and rotation animation.
     */
    fun buildReducerAssembly(
        params: Reducer3DParams,
        animAngleDeg: Double = 0.0,
        showHousing: Boolean = true,
        cutawayHousing: Boolean = true
    ): List<MeshPart> {
        return when (params.type) {
            ReducerType.WORM -> buildWormReducer(params, animAngleDeg, showHousing, cutawayHousing)
            ReducerType.PLANETARY -> buildPlanetaryReducer(params, animAngleDeg, showHousing, cutawayHousing)
            else -> buildGearboxStagesReducer(params, animAngleDeg, showHousing, cutawayHousing)
        }
    }

    private fun buildGearboxStagesReducer(
        params: Reducer3DParams,
        animAngleDeg: Double,
        showHousing: Boolean,
        cutawayHousing: Boolean
    ): List<MeshPart> {
        val parts = mutableListOf<MeshPart>()
        val stages = params.stageCount.coerceIn(1, 4)
        val isHelical = params.type == ReducerType.HELICAL || params.type == ReducerType.BEVEL_HELICAL
        val helixDeg = if (isHelical) 16.0 else 0.0
        val stageRatio = params.totalRatio.coerceAtLeast(1.2).pow(1.0 / stages.toDouble()).coerceIn(1.5, 5.0)

        val module = 3.0
        val zPinion = 16
        val zWheel = (zPinion * stageRatio).toInt().coerceIn(22, 68)
        val dPinion = module * zPinion
        val dWheel = module * zWheel
        val centerDist = ((dPinion + dWheel) / 2.0).toFloat()
        val faceW = 24.0
        val axialSpacing = 52f

        val totalAxialSpan = (stages * axialSpacing) + 50f
        val housingW = centerDist * 1.4f + dWheel.toFloat() * 0.9f
        val housingH = dWheel.toFloat() * 1.35f

        // 1. Housing (Lower + Upper Split Shell)
        if (showHousing) {
            val lowerHousing = Mesh3DEngine.buildBoxMesh(housingW, housingH * 0.45f, totalAxialSpan, Vec3(0f, -housingH * 0.28f, 0f), COLOR_HOUSING)
            val upperOpacity = if (cutawayHousing) 0.35f else 1.0f
            val upperHousing = Mesh3DEngine.buildBoxMesh(housingW, housingH * 0.45f, totalAxialSpan, Vec3(0f, housingH * 0.28f, 0f), COLOR_HOUSING_FLANGE)

            parts.add(
                MeshPart(
                    id = "housing_lower",
                    name = "Alt Gövde (Döküm Karter)",
                    category = PartCategory.HOUSING,
                    description = "${params.type.label} | ${stages} Kademe Alt Karter",
                    triangles = lowerHousing,
                    explodeOffset = Vec3(0f, -housingH * 0.75f, 0f),
                    opacity = if (cutawayHousing) 0.65f else 1.0f
                )
            )
            parts.add(
                MeshPart(
                    id = "housing_upper",
                    name = "Üst Gövde Kapağı",
                    category = PartCategory.HOUSING,
                    description = "Sızdırmazlık ve yağ haznesi üst karter",
                    triangles = upperHousing,
                    explodeOffset = Vec3(0f, housingH * 0.95f, 0f),
                    opacity = upperOpacity
                )
            )
        }

        // 2. Stages (Pinion + Wheel + Intermediate Shafts + Bearings)
        val shaftAxesX = (0..stages).map { idx ->
            val dir = if (idx % 2 == 0) -centerDist * 0.5f else centerDist * 0.5f
            dir
        }

        var currentAngle = animAngleDeg
        var curSign = 1.0
        val startZ = -((stages - 1) * axialSpacing) / 2f

        val gearTriangles = mutableListOf<Triangle3D>()
        val bearingTriangles = mutableListOf<Triangle3D>()

        for (st in 0 until stages) {
            val zStage = startZ + st * axialSpacing
            val xIn = shaftAxesX[st]
            val xOut = shaftAxesX[st + 1]

            // Pinion on input axis of this stage
            gearTriangles.addAll(
                Mesh3DEngine.buildGearMesh(
                    teethCount = zPinion,
                    pitchDiameterMm = dPinion,
                    tipDiameterMm = dPinion + 2 * module,
                    rootDiameterMm = dPinion - 2.5 * module,
                    boreDiameterMm = 18.0,
                    faceWidthMm = faceW,
                    helixAngleDeg = helixDeg * curSign,
                    center = Vec3(xIn, 0f, zStage),
                    rotationZDeg = currentAngle,
                    colorArgb = COLOR_PINION,
                    toothHighlightArgb = COLOR_PINION_TEETH
                )
            )

            // Next shaft angle: counter-rotates by zPinion / zWheel
            val nextAngle = Gear3DModelBuilder.computeWheelAngleDeg(currentAngle, zPinion, zWheel)
            gearTriangles.addAll(
                Mesh3DEngine.buildGearMesh(
                    teethCount = zWheel,
                    pitchDiameterMm = dWheel,
                    tipDiameterMm = dWheel + 2 * module,
                    rootDiameterMm = dWheel - 2.5 * module,
                    boreDiameterMm = 24.0,
                    faceWidthMm = faceW,
                    helixAngleDeg = -helixDeg * curSign,
                    center = Vec3(xOut, 0f, zStage),
                    rotationZDeg = nextAngle,
                    colorArgb = COLOR_WHEEL,
                    toothHighlightArgb = COLOR_WHEEL_TEETH
                )
            )

            currentAngle = nextAngle
            curSign *= -1.0
        }

        parts.add(
            MeshPart(
                id = "gear_sets",
                name = "Dişli Takımları ($stages Kademe)",
                category = PartCategory.GEAR,
                description = "Toplam oran i=${String.format("%.2f", params.totalRatio)} | ${if (isHelical) "Helisel β=$helixDeg°" else "Düz Dişli"}",
                triangles = gearTriangles,
                explodeOffset = Vec3(0f, housingH * 0.22f, 0f)
            )
        )

        // 3. Input Shaft & Output Shaft + Intermediate Shafts
        val inputX = shaftAxesX.first()
        val outputX = shaftAxesX.last()

        parts.add(
            MeshPart(
                id = "input_shaft",
                name = "Giriş Mili (${params.inputRpm.toInt()} RPM)",
                category = PartCategory.SHAFT,
                description = "Giriş Torku: ${String.format("%.1f", params.inputTorqueNm)} N·m",
                triangles = Mesh3DEngine.buildCylinderMesh(9f, totalAxialSpan * 0.95f, Vec3(inputX, 0f, -15f), 'Z', 18, COLOR_SHAFT),
                explodeOffset = Vec3(-centerDist * 0.55f, 0f, -totalAxialSpan * 0.45f)
            )
        )

        parts.add(
            MeshPart(
                id = "output_shaft",
                name = "Çıkış Mili (${String.format("%.1f", params.outputRpm)} RPM)",
                category = PartCategory.SHAFT,
                description = "Çıkış Torku: ${String.format("%.1f", params.outputTorqueNm)} N·m | fs=${String.format("%.2f", params.serviceFactor)}",
                triangles = Mesh3DEngine.buildCylinderMesh(13f, totalAxialSpan * 0.95f, Vec3(outputX, 0f, 15f), 'Z', 18, COLOR_SHAFT),
                explodeOffset = Vec3(centerDist * 0.55f, 0f, totalAxialSpan * 0.45f)
            )
        )

        // 4. Bearings on input & output shafts
        bearingTriangles.addAll(Mesh3DEngine.buildBearingMesh(9f, 20f, 12f, Vec3(inputX, 0f, -totalAxialSpan * 0.44f), 'Z', COLOR_BEARING_RACE, COLOR_BEARING_BALL))
        bearingTriangles.addAll(Mesh3DEngine.buildBearingMesh(9f, 20f, 12f, Vec3(inputX, 0f, totalAxialSpan * 0.44f), 'Z', COLOR_BEARING_RACE, COLOR_BEARING_BALL))
        bearingTriangles.addAll(Mesh3DEngine.buildBearingMesh(13f, 26f, 14f, Vec3(outputX, 0f, -totalAxialSpan * 0.44f), 'Z', COLOR_BEARING_RACE, COLOR_BEARING_BALL))
        bearingTriangles.addAll(Mesh3DEngine.buildBearingMesh(13f, 26f, 14f, Vec3(outputX, 0f, totalAxialSpan * 0.44f), 'Z', COLOR_BEARING_RACE, COLOR_BEARING_BALL))

        parts.add(
            MeshPart(
                id = "bearings",
                name = "Rulman Yatakları (4 Adet)",
                category = PartCategory.BEARING,
                description = "Giriş/çıkış mili sabit ve serbest yatak rulmanları",
                triangles = bearingTriangles,
                explodeOffset = Vec3(0f, 0f, -totalAxialSpan * 0.55f)
            )
        )

        // 5. Bearing End Covers
        val coverTris = mutableListOf<Triangle3D>()
        coverTris.addAll(Mesh3DEngine.buildTubeMesh(10f, 24f, 8f, Vec3(inputX, 0f, -totalAxialSpan * 0.52f), 'Z', 18, COLOR_COVER))
        coverTris.addAll(Mesh3DEngine.buildTubeMesh(14f, 30f, 8f, Vec3(outputX, 0f, totalAxialSpan * 0.52f), 'Z', 18, COLOR_COVER))
        parts.add(
            MeshPart(
                id = "covers",
                name = "Rulman Kapakları & Keçeler",
                category = PartCategory.COVER,
                description = "Mil sızdırmazlık ve eksenel tespit kapakları",
                triangles = coverTris,
                explodeOffset = Vec3(0f, 0f, totalAxialSpan * 0.72f)
            )
        )

        // 6. Fasteners & Keys
        val fastenerTris = mutableListOf<Triangle3D>()
        fastenerTris.addAll(Mesh3DEngine.buildBoxMesh(6f, 6f, 28f, Vec3(inputX, 11f, -totalAxialSpan * 0.45f), COLOR_FASTENER))
        fastenerTris.addAll(Mesh3DEngine.buildBoxMesh(8f, 8f, 34f, Vec3(outputX, 15f, totalAxialSpan * 0.45f), COLOR_FASTENER))
        for (bx in listOf(-housingW * 0.42f, housingW * 0.42f)) {
            for (bz in listOf(-totalAxialSpan * 0.4f, totalAxialSpan * 0.4f)) {
                fastenerTris.addAll(Mesh3DEngine.buildCylinderMesh(4f, 16f, Vec3(bx, 0f, bz), 'Y', 6, COLOR_FASTENER))
            }
        }
        parts.add(
            MeshPart(
                id = "fasteners",
                name = "Kamalar & Gövde Cıvataları",
                category = PartCategory.FASTENER,
                description = "DIN 6885 şaft kamaları ve M10 gövde saplamaları",
                triangles = fastenerTris,
                explodeOffset = Vec3(0f, housingH * 0.65f, 0f)
            )
        )

        return parts
    }

    private fun buildWormReducer(
        params: Reducer3DParams,
        animAngleDeg: Double,
        showHousing: Boolean,
        cutawayHousing: Boolean
    ): List<MeshPart> {
        val parts = mutableListOf<MeshPart>()
        val wheelR = 55.0
        val wormY = -(wheelR.toFloat() + 18f)

        if (showHousing) {
            parts.add(
                MeshPart(
                    id = "worm_housing",
                    name = "Sonsuz Vida Gövdesi",
                    category = PartCategory.HOUSING,
                    description = "90° Dik Eksenli Alüminyum/Döküm Gövde",
                    triangles = Mesh3DEngine.buildBoxMesh(140f, 165f, 110f, Vec3(0f, -12f, 0f), COLOR_HOUSING),
                    explodeOffset = Vec3(0f, -95f, 0f),
                    opacity = if (cutawayHousing) 0.35f else 1.0f
                )
            )
        }

        // Worm Screw (horizontal X axis at bottom)
        val wormTris = Mesh3DEngine.buildWormScrewMesh(
            coreRadiusMm = 12f,
            threadOuterRadiusMm = 20f,
            lengthMm = 135f,
            turns = 5,
            center = Vec3(0f, wormY, 0f),
            rotationDeg = animAngleDeg.toFloat(),
            colorArgb = COLOR_SHAFT,
            threadColorArgb = COLOR_PINION_TEETH
        )
        parts.add(
            MeshPart(
                id = "worm_screw",
                name = "Sonsuz Vida Mili (Giriş - X Ekseni)",
                category = PartCategory.SHAFT,
                description = "Sementasyon çeliği taşlanmış sonsuz vida",
                triangles = wormTris,
                explodeOffset = Vec3(-85f, -35f, 0f)
            )
        )

        // Worm Wheel (Z axis at top)
        val wheelAngle = -animAngleDeg / params.totalRatio.coerceAtLeast(5.0)
        val wheelTris = Mesh3DEngine.buildGearMesh(
            teethCount = 36,
            pitchDiameterMm = wheelR * 2.0,
            tipDiameterMm = wheelR * 2.0 + 6.0,
            rootDiameterMm = wheelR * 2.0 - 7.5,
            boreDiameterMm = 32.0,
            faceWidthMm = 32.0,
            helixAngleDeg = 12.0,
            center = Vec3(0f, 0f, 0f),
            rotationZDeg = wheelAngle,
            colorArgb = COLOR_WHEEL,
            toothHighlightArgb = COLOR_WHEEL_TEETH
        )
        parts.add(
            MeshPart(
                id = "worm_wheel",
                name = "Bronz Karşılık Dişlisi (Çark)",
                category = PartCategory.GEAR,
                description = "i=${String.format("%.1f", params.totalRatio)} | 90° Çıkış Çarkı",
                triangles = wheelTris,
                explodeOffset = Vec3(0f, 80f, 0f)
            )
        )

        // Output Shaft (Z axis)
        parts.add(
            MeshPart(
                id = "worm_out_shaft",
                name = "Çıkış Mili (Z Ekseni)",
                category = PartCategory.SHAFT,
                description = "Çıkış Torku: ${String.format("%.1f", params.outputTorqueNm)} N·m",
                triangles = Mesh3DEngine.buildCylinderMesh(16f, 130f, Vec3(0f, 0f, 0f), 'Z', 20, COLOR_SHAFT),
                explodeOffset = Vec3(0f, 0f, 95f)
            )
        )

        // Bearings (Worm & Wheel)
        val bearings = mutableListOf<Triangle3D>()
        bearings.addAll(Mesh3DEngine.buildBearingMesh(12f, 24f, 12f, Vec3(-62f, wormY, 0f), 'X', COLOR_BEARING_RACE, COLOR_BEARING_BALL))
        bearings.addAll(Mesh3DEngine.buildBearingMesh(12f, 24f, 12f, Vec3(62f, wormY, 0f), 'X', COLOR_BEARING_RACE, COLOR_BEARING_BALL))
        bearings.addAll(Mesh3DEngine.buildBearingMesh(16f, 30f, 14f, Vec3(0f, 0f, -45f), 'Z', COLOR_BEARING_RACE, COLOR_BEARING_BALL))
        bearings.addAll(Mesh3DEngine.buildBearingMesh(16f, 30f, 14f, Vec3(0f, 0f, 45f), 'Z', COLOR_BEARING_RACE, COLOR_BEARING_BALL))
        parts.add(
            MeshPart(
                id = "worm_bearings",
                name = "Konik & Sabit Bilyalı Rulmanlar",
                category = PartCategory.BEARING,
                description = "Sonsuz vida eksenel yük rulmanları",
                triangles = bearings,
                explodeOffset = Vec3(75f, 0f, -75f)
            )
        )

        // End Cover & Key
        parts.add(
            MeshPart(
                id = "worm_covers",
                name = "Yan Rulman Kapakları",
                category = PartCategory.COVER,
                description = "Keçeli yan yatak kapakları",
                triangles = Mesh3DEngine.buildTubeMesh(16f, 34f, 8f, Vec3(0f, 0f, 58f), 'Z', 18, COLOR_COVER),
                explodeOffset = Vec3(0f, 0f, 115f)
            )
        )
        parts.add(
            MeshPart(
                id = "worm_key",
                name = "Çıkış Mili Kaması (DIN 6885)",
                category = PartCategory.FASTENER,
                description = "Çıkış mili tork iletim kaması",
                triangles = Mesh3DEngine.buildBoxMesh(8f, 8f, 36f, Vec3(0f, 18f, 42f), COLOR_FASTENER),
                explodeOffset = Vec3(0f, 55f, 95f)
            )
        )

        return parts
    }

    private fun buildPlanetaryReducer(
        params: Reducer3DParams,
        animAngleDeg: Double,
        showHousing: Boolean,
        cutawayHousing: Boolean
    ): List<MeshPart> {
        val parts = mutableListOf<MeshPart>()
        val rSun = 20.0
        val rPlanet = 22.0
        val orbitR = (rSun + rPlanet).toFloat()
        val rRingInner = (rSun + 2.0 * rPlanet).toFloat()

        if (showHousing) {
            parts.add(
                MeshPart(
                    id = "planetary_ring_housing",
                    name = "Çember Dişli & Dış Gövde (Ring)",
                    category = PartCategory.HOUSING,
                    description = "Planet redüktör dış çember dişli gövdesi",
                    triangles = Mesh3DEngine.buildTubeMesh(rRingInner, rRingInner + 14f, 68f, Vec3(0f, 0f, 0f), 'Z', 28, COLOR_HOUSING),
                    explodeOffset = Vec3(0f, 75f, 0f),
                    opacity = if (cutawayHousing) 0.4f else 1.0f
                )
            )
        }

        // Sun Gear
        parts.add(
            MeshPart(
                id = "sun_gear",
                name = "Güneş Dişli (Sun - Giriş)",
                category = PartCategory.GEAR,
                description = "Yüksek devirli merkez güneş dişlisi",
                triangles = Mesh3DEngine.buildGearMesh(
                    teethCount = 16,
                    pitchDiameterMm = rSun * 2.0,
                    tipDiameterMm = rSun * 2.0 + 5.0,
                    rootDiameterMm = rSun * 2.0 - 6.0,
                    boreDiameterMm = 14.0,
                    faceWidthMm = 32.0,
                    center = Vec3(0f, 0f, 0f),
                    rotationZDeg = animAngleDeg,
                    colorArgb = COLOR_PINION,
                    toothHighlightArgb = COLOR_PINION_TEETH
                ),
                explodeOffset = Vec3(0f, 0f, -85f)
            )
        )

        // 3 Planet Gears orbiting
        val carrierAngleDeg = animAngleDeg / params.totalRatio.coerceAtLeast(3.0)
        val planetSpinDeg = -animAngleDeg * 0.75
        val planetTris = mutableListOf<Triangle3D>()
        for (k in 0 until 3) {
            val orbitAngRad = Math.toRadians(carrierAngleDeg + k * 120.0)
            val px = (orbitR * cos(orbitAngRad)).toFloat()
            val py = (orbitR * sin(orbitAngRad)).toFloat()
            planetTris.addAll(
                Mesh3DEngine.buildGearMesh(
                    teethCount = 18,
                    pitchDiameterMm = rPlanet * 2.0,
                    tipDiameterMm = rPlanet * 2.0 + 5.0,
                    rootDiameterMm = rPlanet * 2.0 - 6.0,
                    boreDiameterMm = 12.0,
                    faceWidthMm = 30.0,
                    center = Vec3(px, py, 0f),
                    rotationZDeg = planetSpinDeg,
                    colorArgb = COLOR_WHEEL,
                    toothHighlightArgb = COLOR_WHEEL_TEETH
                )
            )
        }
        parts.add(
            MeshPart(
                id = "planet_gears",
                name = "Planet Dişli Grubu (3 Adet)",
                category = PartCategory.GEAR,
                description = "Eşit yük paylaşımlı 3 adet uydu dişli",
                triangles = planetTris,
                explodeOffset = Vec3(0f, 0f, 0f)
            )
        )

        // Input Shaft, Output Carrier Shaft, Bearings, Cover, Key
        parts.add(
            MeshPart(
                id = "planetary_input_shaft",
                name = "Giriş Mili (${params.inputRpm.toInt()} RPM)",
                category = PartCategory.SHAFT,
                description = "Güneş dişli tahrik mili",
                triangles = Mesh3DEngine.buildCylinderMesh(7f, 70f, Vec3(0f, 0f, -45f), 'Z', 16, COLOR_SHAFT),
                explodeOffset = Vec3(0f, 0f, -120f)
            )
        )
        parts.add(
            MeshPart(
                id = "planetary_output_shaft",
                name = "Planet Taşıyıcı Çıkış Mili",
                category = PartCategory.SHAFT,
                description = "Çıkış Torku: ${String.format("%.1f", params.outputTorqueNm)} N·m",
                triangles = Mesh3DEngine.buildCylinderMesh(15f, 75f, Vec3(0f, 0f, 48f), 'Z', 18, COLOR_SHAFT),
                explodeOffset = Vec3(0f, 0f, 110f)
            )
        )
        parts.add(
            MeshPart(
                id = "planetary_bearings",
                name = "Taşıyıcı & Giriş Rulmanları",
                category = PartCategory.BEARING,
                description = "Eksenel ve radyal taşıyıcı rulmanlar",
                triangles = Mesh3DEngine.buildBearingMesh(15f, 32f, 14f, Vec3(0f, 0f, 38f), 'Z', COLOR_BEARING_RACE, COLOR_BEARING_BALL),
                explodeOffset = Vec3(0f, 0f, 75f)
            )
        )
        parts.add(
            MeshPart(
                id = "planetary_cover",
                name = "Ön Flanş & Kapak",
                category = PartCategory.COVER,
                description = "ISO çıkış montaj flanşı",
                triangles = Mesh3DEngine.buildTubeMesh(16f, rRingInner + 12f, 10f, Vec3(0f, 0f, 42f), 'Z', 24, COLOR_COVER),
                explodeOffset = Vec3(0f, 0f, 135f)
            )
        )
        parts.add(
            MeshPart(
                id = "planetary_key",
                name = "Çıkış Kaması (DIN 6885)",
                category = PartCategory.FASTENER,
                description = "Çıkış şaft kaması",
                triangles = Mesh3DEngine.buildBoxMesh(8f, 8f, 32f, Vec3(0f, 16f, 65f), COLOR_FASTENER),
                explodeOffset = Vec3(0f, 55f, 110f)
            )
        )

        return parts
    }
}
