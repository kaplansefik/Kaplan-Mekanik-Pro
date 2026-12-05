package com.example.domain.visualization3d

import com.example.domain.drawing.GearDrawingParams

enum class Gear3DViewMode(val label: String) {
    PAIR("Dişli Çifti"),
    PINION_ONLY("Pinyon (Z₁)"),
    GEAR_ONLY("Çark (Z₂)"),
    ON_SHAFT("Mil & Kama Üzerinde")
}

object Gear3DModelBuilder {

    // Argb int constants (pure JVM compatible, no android.graphics.Color dependency)
    private const val COLOR_PINION_BODY = 0xFFFF8A00.toInt()
    private const val COLOR_PINION_TEETH = 0xFFFFB74D.toInt()
    private const val COLOR_WHEEL_BODY = 0xFF525866.toInt()
    private const val COLOR_WHEEL_TEETH = 0xFFD4D8DF.toInt()
    private const val COLOR_SHAFT = 0xFF9CA3AF.toInt()
    private const val COLOR_KEY = 0xFFF59E0B.toInt()

    /**
     * Computes exact counter-rotation wheel angle in degrees from pinion angle and tooth ratio:
     * n2 = n1 / i  =>  theta2 = -theta1 * (Z1 / Z2) + meshPhaseDeg
     */
    fun computeWheelAngleDeg(
        pinionAngleDeg: Double,
        z1: Int,
        z2: Int
    ): Double {
        val ratio = z1.toDouble() / z2.coerceAtLeast(1).toDouble()
        val halfToothPhase = 180.0 / z2.coerceAtLeast(1).toDouble()
        val meshPhaseDeg = 180.0 + halfToothPhase
        return meshPhaseDeg - pinionAngleDeg * ratio
    }

    fun buildGearAssembly(
        params: GearDrawingParams,
        viewMode: Gear3DViewMode = Gear3DViewMode.PAIR,
        pinionAngleDeg: Double = 0.0
    ): List<MeshPart> {
        val parts = mutableListOf<MeshPart>()
        val centerDist = params.centerDistanceMm.toFloat().coerceAtLeast(20f)
        val helixDeg = if (params.isHelical) params.helixAngleDeg else 0.0
        val width = params.faceWidthMm.toFloat().coerceAtLeast(10f)

        val pinionCenter = when (viewMode) {
            Gear3DViewMode.PINION_ONLY -> Vec3(0f, 0f, 0f)
            else -> Vec3(-centerDist / 2f, 0f, 0f)
        }
        val wheelCenter = when (viewMode) {
            Gear3DViewMode.GEAR_ONLY -> Vec3(0f, 0f, 0f)
            else -> Vec3(centerDist / 2f, 0f, 0f)
        }

        val wheelAngleDeg = computeWheelAngleDeg(pinionAngleDeg, params.z1, params.z2)

        if (viewMode != Gear3DViewMode.GEAR_ONLY) {
            val pinionTris = Mesh3DEngine.buildGearMesh(
                teethCount = params.z1,
                pitchDiameterMm = params.pitchDiameter1Mm,
                tipDiameterMm = params.tipDiameter1Mm,
                rootDiameterMm = params.rootDiameter1Mm,
                boreDiameterMm = params.boreDiameter1Mm,
                faceWidthMm = params.faceWidthMm,
                helixAngleDeg = helixDeg,
                center = pinionCenter,
                rotationZDeg = pinionAngleDeg,
                colorArgb = COLOR_PINION_BODY,
                toothHighlightArgb = COLOR_PINION_TEETH
            )
            parts.add(
                MeshPart(
                    id = "pinion",
                    name = "Pinyon Dişli (Z₁=${params.z1})",
                    category = PartCategory.GEAR,
                    description = "d₁=${String.format("%.1f", params.pitchDiameter1Mm)} mm, da₁=${String.format("%.1f", params.tipDiameter1Mm)} mm, b=${params.faceWidthMm.toInt()} mm",
                    triangles = pinionTris,
                    explodeOffset = Vec3(-centerDist * 0.25f, 0f, width * 0.7f),
                    assemblyOrigin = pinionCenter
                )
            )
        }

        if (viewMode != Gear3DViewMode.PINION_ONLY) {
            val wheelTris = Mesh3DEngine.buildGearMesh(
                teethCount = params.z2,
                pitchDiameterMm = params.pitchDiameter2Mm,
                tipDiameterMm = params.tipDiameter2Mm,
                rootDiameterMm = params.rootDiameter2Mm,
                boreDiameterMm = params.boreDiameter2Mm,
                faceWidthMm = params.faceWidthMm,
                helixAngleDeg = -helixDeg, // Opposite hand for external helical gear mesh
                center = wheelCenter,
                rotationZDeg = wheelAngleDeg,
                colorArgb = COLOR_WHEEL_BODY,
                toothHighlightArgb = COLOR_WHEEL_TEETH
            )
            parts.add(
                MeshPart(
                    id = "wheel",
                    name = "Çark Dişli (Z₂=${params.z2})",
                    category = PartCategory.GEAR,
                    description = "d₂=${String.format("%.1f", params.pitchDiameter2Mm)} mm, da₂=${String.format("%.1f", params.tipDiameter2Mm)} mm, i=${String.format("%.2f", params.gearRatio)}",
                    triangles = wheelTris,
                    explodeOffset = Vec3(centerDist * 0.25f, 0f, -width * 0.7f),
                    assemblyOrigin = wheelCenter
                )
            )
        }

        if (viewMode == Gear3DViewMode.ON_SHAFT || viewMode == Gear3DViewMode.PINION_ONLY) {
            val shaftLen = width * 2.8f
            val rShaft1 = (params.boreDiameter1Mm / 2.0).toFloat()
            parts.add(
                MeshPart(
                    id = "pinion_shaft",
                    name = "Pinyon Mili (Ø${params.boreDiameter1Mm.toInt()} mm)",
                    category = PartCategory.SHAFT,
                    description = "Tahrik giriş mili",
                    triangles = Mesh3DEngine.buildCylinderMesh(rShaft1, shaftLen, pinionCenter, 'Z', 20, COLOR_SHAFT),
                    explodeOffset = Vec3(-centerDist * 0.25f, 0f, -width * 1.4f),
                    assemblyOrigin = pinionCenter
                )
            )
            // Key on shaft
            val keyCenter = pinionCenter + Vec3(0f, rShaft1, 0f)
            parts.add(
                MeshPart(
                    id = "pinion_key",
                    name = "Pinyon Kaması (DIN 6885)",
                    category = PartCategory.FASTENER,
                    description = "Paralel kama bağlantısı",
                    triangles = Mesh3DEngine.buildBoxMesh((rShaft1 * 0.35f).coerceAtLeast(3f), (rShaft1 * 0.3f).coerceAtLeast(3f), width * 0.85f, keyCenter, COLOR_KEY),
                    explodeOffset = Vec3(-centerDist * 0.25f, rShaft1 * 1.2f, 0f),
                    assemblyOrigin = keyCenter
                )
            )
        }

        if (viewMode == Gear3DViewMode.ON_SHAFT || viewMode == Gear3DViewMode.GEAR_ONLY) {
            val shaftLen = width * 2.8f
            val rShaft2 = (params.boreDiameter2Mm / 2.0).toFloat()
            parts.add(
                MeshPart(
                    id = "wheel_shaft",
                    name = "Çark Çıkış Mili (Ø${params.boreDiameter2Mm.toInt()} mm)",
                    category = PartCategory.SHAFT,
                    description = "Tahrik çıkış mili",
                    triangles = Mesh3DEngine.buildCylinderMesh(rShaft2, shaftLen, wheelCenter, 'Z', 20, COLOR_SHAFT),
                    explodeOffset = Vec3(centerDist * 0.25f, 0f, width * 1.4f),
                    assemblyOrigin = wheelCenter
                )
            )
        }

        return parts
    }
}
