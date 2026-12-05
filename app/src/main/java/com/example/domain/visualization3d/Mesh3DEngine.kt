package com.example.domain.visualization3d

import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)

    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )

    fun normalized(): Vec3 {
        val len = sqrt(x * x + y * y + z * z)
        return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 0f, 1f)
    }

    fun rotateZ(angleRad: Float): Vec3 {
        val c = cos(angleRad)
        val s = sin(angleRad)
        return Vec3(x * c - y * s, x * s + y * c, z)
    }

    fun rotateY(angleRad: Float): Vec3 {
        val c = cos(angleRad)
        val s = sin(angleRad)
        return Vec3(x * c + z * s, y, -x * s + z * c)
    }

    fun rotateX(angleRad: Float): Vec3 {
        val c = cos(angleRad)
        val s = sin(angleRad)
        return Vec3(x, y * c - z * s, y * s + z * c)
    }
}

data class Triangle3D(
    val v1: Vec3,
    val v2: Vec3,
    val v3: Vec3,
    val colorArgb: Int,
    val normal: Vec3 = computeNormal(v1, v2, v3)
) {
    fun translated(offset: Vec3): Triangle3D {
        return Triangle3D(v1 + offset, v2 + offset, v3 + offset, colorArgb, normal)
    }

    companion object {
        fun computeNormal(v1: Vec3, v2: Vec3, v3: Vec3): Vec3 {
            val e1 = v2 - v1
            val e2 = v3 - v1
            return e1.cross(e2).normalized()
        }
    }
}

enum class PartCategory(val label: String) {
    HOUSING("Gövde"),
    SHAFT("Miller"),
    GEAR("Dişli Takımları"),
    BEARING("Rulmanlar"),
    COVER("Kapaklar"),
    FASTENER("Kama & Bağlantı")
}

data class MeshPart(
    val id: String,
    val name: String,
    val category: PartCategory,
    val description: String,
    val triangles: List<Triangle3D>,
    val explodeOffset: Vec3 = Vec3(0f, 0f, 0f),
    val assemblyOrigin: Vec3 = Vec3(0f, 0f, 0f),
    val opacity: Float = 1.0f
)

enum class CameraPreset(val label: String, val yawDeg: Float, val pitchDeg: Float) {
    ISOMETRIC("İzometrik", -38f, 26f),
    FRONT("Ön", 0f, 0f),
    SIDE("Yan", 90f, 0f),
    TOP("Üst", 0f, 88f)
}

object Mesh3DEngine {

    /**
     * Generates a closed 3D spur or helical gear triangle mesh with real pitch/tip/root/bore diameters,
     * face width, tooth count, and helix twist across axial slices.
     */
    fun buildGearMesh(
        teethCount: Int,
        pitchDiameterMm: Double,
        tipDiameterMm: Double,
        rootDiameterMm: Double,
        boreDiameterMm: Double,
        faceWidthMm: Double,
        helixAngleDeg: Double = 0.0,
        center: Vec3 = Vec3(0f, 0f, 0f),
        rotationZDeg: Double = 0.0,
        colorArgb: Int,
        toothHighlightArgb: Int = colorArgb,
        axialSlices: Int = if (kotlin.math.abs(helixAngleDeg) > 0.5) 5 else 1
    ): List<Triangle3D> {
        val z = teethCount.coerceIn(8, 120)
        val rTip = (tipDiameterMm / 2.0).toFloat().coerceAtLeast(4f)
        val rRoot = (rootDiameterMm / 2.0).toFloat().coerceIn(2f, rTip - 0.5f)
        val rBore = (boreDiameterMm / 2.0).toFloat().coerceIn(1f, rRoot * 0.85f)
        val width = faceWidthMm.toFloat().coerceAtLeast(3f)
        val halfW = width / 2f
        val rPitch = (pitchDiameterMm / 2.0).toFloat().coerceAtLeast(rRoot)

        // Twist across face width for helical gears: dTheta = b * tan(beta) / rPitch
        val helixRad = Math.toRadians(helixAngleDeg)
        val totalTwistRad = if (kotlin.math.abs(helixAngleDeg) > 0.1 && rPitch > 1f) {
            (width * tan(helixRad) / rPitch).toFloat()
        } else 0f

        val baseRotRad = Math.toRadians(rotationZDeg).toFloat()
        val tris = ArrayList<Triangle3D>(z * 24 * axialSlices)

        // Each tooth occupies angular span = 2*PI / z, divided into 4 angular segments:
        // [rootStart, flankUp, tipEnd, flankDown]
        val sector = (2.0 * PI / z).toFloat()
        val halfRootGap = sector * 0.24f
        val halfTipSpan = sector * 0.13f

        fun profileRadiusAndAngle(toothIndex: Int, sliceRatio: Float): List<Pair<Float, Float>> {
            val twist = (sliceRatio - 0.5f) * totalTwistRad
            val baseAngle = baseRotRad + toothIndex * sector + twist
            return listOf(
                Pair(rRoot, baseAngle - sector * 0.5f),
                Pair(rRoot, baseAngle - halfRootGap),
                Pair(rTip, baseAngle - halfTipSpan),
                Pair(rTip, baseAngle + halfTipSpan),
                Pair(rRoot, baseAngle + halfRootGap)
            )
        }

        // Build rim outer profile per slice and bore inner ring
        val slicePoints = ArrayList<List<Pair<Vec3, Boolean>>>(axialSlices + 1)
        val borePoints = ArrayList<List<Vec3>>(axialSlices + 1)

        for (s in 0..axialSlices) {
            val ratio = s.toFloat() / axialSlices.toFloat()
            val zPos = -halfW + ratio * width
            val ring = ArrayList<Pair<Vec3, Boolean>>(z * 5)
            val bore = ArrayList<Vec3>(z * 5)

            for (i in 0 until z) {
                val pts = profileRadiusAndAngle(i, ratio)
                for (pIdx in pts.indices) {
                    val (rad, ang) = pts[pIdx]
                    val isTipOrFlank = pIdx == 2 || pIdx == 3
                    ring.add(
                        Pair(
                            center + Vec3(rad * cos(ang), rad * sin(ang), zPos),
                            isTipOrFlank
                        )
                    )
                    bore.add(center + Vec3(rBore * cos(ang), rBore * sin(ang), zPos))
                }
            }
            slicePoints.add(ring)
            borePoints.add(bore)
        }

        val count = slicePoints[0].size

        // Front & Back Web Faces (connecting bore to tooth root/tip ring)
        val frontRing = slicePoints.last()
        val frontBore = borePoints.last()
        val backRing = slicePoints.first()
        val backBore = borePoints.first()

        for (i in 0 until count) {
            val next = (i + 1) % count
            // Front (+Z)
            val fo1 = frontRing[i].first
            val fo2 = frontRing[next].first
            val fi1 = frontBore[i]
            val fi2 = frontBore[next]
            tris.add(Triangle3D(fi1, fo1, fo2, colorArgb))
            tris.add(Triangle3D(fi1, fo2, fi2, colorArgb))

            // Back (-Z)
            val bo1 = backRing[i].first
            val bo2 = backRing[next].first
            val bi1 = backBore[i]
            val bi2 = backBore[next]
            tris.add(Triangle3D(bi1, bo2, bo1, colorArgb))
            tris.add(Triangle3D(bi1, bi2, bo2, colorArgb))

            // Inner Bore Wall (spans entire width)
            tris.add(Triangle3D(bi1, fi1, fi2, colorArgb))
            tris.add(Triangle3D(bi1, fi2, bi2, colorArgb))
        }

        // Outer Tooth Flanks & Tips across axial slices
        for (s in 0 until axialSlices) {
            val r0 = slicePoints[s]
            val r1 = slicePoints[s + 1]
            for (i in 0 until count) {
                val next = (i + 1) % count
                val a0 = r0[i].first
                val b0 = r0[next].first
                val a1 = r1[i].first
                val b1 = r1[next].first
                val c = if (r0[i].second || r0[next].second) toothHighlightArgb else colorArgb
                tris.add(Triangle3D(a0, b0, b1, c))
                tris.add(Triangle3D(a0, b1, a1, c))
            }
        }

        return tris
    }

    /**
     * Generates a closed cylinder along local Z axis, optionally rotated to X or Y axis.
     */
    fun buildCylinderMesh(
        radiusMm: Float,
        lengthMm: Float,
        center: Vec3,
        axis: Char = 'Z',
        segments: Int = 20,
        colorArgb: Int
    ): List<Triangle3D> {
        val seg = segments.coerceIn(8, 48)
        val halfL = lengthMm / 2f
        val r = radiusMm.coerceAtLeast(0.5f)
        val tris = ArrayList<Triangle3D>(seg * 4)

        fun orient(v: Vec3): Vec3 = when (axis) {
            'X' -> Vec3(v.z, v.y, -v.x) + center
            'Y' -> Vec3(v.x, v.z, -v.y) + center
            else -> v + center
        }

        val cFront = orient(Vec3(0f, 0f, halfL))
        val cBack = orient(Vec3(0f, 0f, -halfL))

        for (i in 0 until seg) {
            val a0 = (2.0 * PI * i / seg).toFloat()
            val a1 = (2.0 * PI * (i + 1) / seg).toFloat()

            val f0 = orient(Vec3(r * cos(a0), r * sin(a0), halfL))
            val f1 = orient(Vec3(r * cos(a1), r * sin(a1), halfL))
            val b0 = orient(Vec3(r * cos(a0), r * sin(a0), -halfL))
            val b1 = orient(Vec3(r * cos(a1), r * sin(a1), -halfL))

            tris.add(Triangle3D(cFront, f0, f1, colorArgb))
            tris.add(Triangle3D(cBack, b1, b0, colorArgb))
            tris.add(Triangle3D(b0, f0, f1, colorArgb))
            tris.add(Triangle3D(b0, f1, b1, colorArgb))
        }
        return tris
    }

    /**
     * Generates a hollow tube / bearing ring mesh along specified axis.
     */
    fun buildTubeMesh(
        innerRadiusMm: Float,
        outerRadiusMm: Float,
        lengthMm: Float,
        center: Vec3,
        axis: Char = 'Z',
        segments: Int = 20,
        colorArgb: Int
    ): List<Triangle3D> {
        val seg = segments.coerceIn(8, 48)
        val halfL = lengthMm / 2f
        val rIn = innerRadiusMm.coerceAtLeast(0.5f)
        val rOut = outerRadiusMm.coerceAtLeast(rIn + 0.5f)
        val tris = ArrayList<Triangle3D>(seg * 8)

        fun orient(v: Vec3): Vec3 = when (axis) {
            'X' -> Vec3(v.z, v.y, -v.x) + center
            'Y' -> Vec3(v.x, v.z, -v.y) + center
            else -> v + center
        }

        for (i in 0 until seg) {
            val a0 = (2.0 * PI * i / seg).toFloat()
            val a1 = (2.0 * PI * (i + 1) / seg).toFloat()

            val fo0 = orient(Vec3(rOut * cos(a0), rOut * sin(a0), halfL))
            val fo1 = orient(Vec3(rOut * cos(a1), rOut * sin(a1), halfL))
            val fi0 = orient(Vec3(rIn * cos(a0), rIn * sin(a0), halfL))
            val fi1 = orient(Vec3(rIn * cos(a1), rIn * sin(a1), halfL))

            val bo0 = orient(Vec3(rOut * cos(a0), rOut * sin(a0), -halfL))
            val bo1 = orient(Vec3(rOut * cos(a1), rOut * sin(a1), -halfL))
            val bi0 = orient(Vec3(rIn * cos(a0), rIn * sin(a0), -halfL))
            val bi1 = orient(Vec3(rIn * cos(a1), rIn * sin(a1), -halfL))

            // Front & back caps
            tris.add(Triangle3D(fi0, fo0, fo1, colorArgb))
            tris.add(Triangle3D(fi0, fo1, fi1, colorArgb))
            tris.add(Triangle3D(bi0, bo1, bo0, colorArgb))
            tris.add(Triangle3D(bi0, bi1, bo1, colorArgb))
            // Outer & inner walls
            tris.add(Triangle3D(bo0, fo0, fo1, colorArgb))
            tris.add(Triangle3D(bo0, fo1, bo1, colorArgb))
            tris.add(Triangle3D(bi0, fi1, fi0, colorArgb))
            tris.add(Triangle3D(bi0, bi1, fi1, colorArgb))
        }
        return tris
    }

    /**
     * Generates a rolling bearing schematic (outer race, inner race, and rolling elements).
     */
    fun buildBearingMesh(
        innerRadiusMm: Float,
        outerRadiusMm: Float,
        widthMm: Float,
        center: Vec3,
        axis: Char = 'Z',
        raceColorArgb: Int,
        ballColorArgb: Int
    ): List<Triangle3D> {
        val midR = (innerRadiusMm + outerRadiusMm) / 2f
        val raceThickness = ((outerRadiusMm - innerRadiusMm) * 0.25f).coerceAtLeast(1.5f)
        val tris = ArrayList<Triangle3D>()
        tris.addAll(buildTubeMesh(innerRadiusMm, innerRadiusMm + raceThickness, widthMm, center, axis, 18, raceColorArgb))
        tris.addAll(buildTubeMesh(outerRadiusMm - raceThickness, outerRadiusMm, widthMm, center, axis, 18, raceColorArgb))

        val ballRadius = ((outerRadiusMm - innerRadiusMm) * 0.22f).coerceAtLeast(1.5f)
        val ballCount = 8
        for (i in 0 until ballCount) {
            val a = (2.0 * PI * i / ballCount).toFloat()
            val localPos = when (axis) {
                'X' -> Vec3(0f, midR * sin(a), -midR * cos(a))
                'Y' -> Vec3(midR * cos(a), 0f, -midR * sin(a))
                else -> Vec3(midR * cos(a), midR * sin(a), 0f)
            }
            tris.addAll(buildCylinderMesh(ballRadius, widthMm * 0.72f, center + localPos, axis, 10, ballColorArgb))
        }
        return tris
    }

    /**
     * Generates a closed rectangular box mesh centered at [center].
     */
    fun buildBoxMesh(
        sizeX: Float,
        sizeY: Float,
        sizeZ: Float,
        center: Vec3,
        colorArgb: Int
    ): List<Triangle3D> {
        val hx = sizeX / 2f
        val hy = sizeY / 2f
        val hz = sizeZ / 2f

        val p000 = center + Vec3(-hx, -hy, -hz)
        val p100 = center + Vec3(hx, -hy, -hz)
        val p110 = center + Vec3(hx, hy, -hz)
        val p010 = center + Vec3(-hx, hy, -hz)
        val p001 = center + Vec3(-hx, -hy, hz)
        val p101 = center + Vec3(hx, -hy, hz)
        val p111 = center + Vec3(hx, hy, hz)
        val p011 = center + Vec3(-hx, hy, hz)

        return listOf(
            // Front (+Z)
            Triangle3D(p001, p101, p111, colorArgb), Triangle3D(p001, p111, p011, colorArgb),
            // Back (-Z)
            Triangle3D(p100, p000, p010, colorArgb), Triangle3D(p100, p010, p110, colorArgb),
            // Right (+X)
            Triangle3D(p101, p100, p110, colorArgb), Triangle3D(p101, p110, p111, colorArgb),
            // Left (-X)
            Triangle3D(p000, p001, p011, colorArgb), Triangle3D(p000, p011, p010, colorArgb),
            // Top (+Y)
            Triangle3D(p011, p111, p110, colorArgb), Triangle3D(p011, p110, p010, colorArgb),
            // Bottom (-Y)
            Triangle3D(p000, p100, p101, colorArgb), Triangle3D(p000, p101, p001, colorArgb)
        )
    }

    /**
     * Generates a helical worm screw mesh along axis X (used in 90° Worm Reducers).
     */
    fun buildWormScrewMesh(
        coreRadiusMm: Float,
        threadOuterRadiusMm: Float,
        lengthMm: Float,
        turns: Int,
        center: Vec3,
        rotationDeg: Float,
        colorArgb: Int,
        threadColorArgb: Int
    ): List<Triangle3D> {
        val tris = ArrayList<Triangle3D>()
        tris.addAll(buildCylinderMesh(coreRadiusMm, lengthMm, center, 'X', 16, colorArgb))
        val stepCount = turns * 10
        val rotRad = Math.toRadians(rotationDeg.toDouble()).toFloat()
        for (i in 0 until stepCount) {
            val t = i.toFloat() / stepCount.toFloat()
            val x = -lengthMm * 0.42f + t * (lengthMm * 0.84f)
            val ang = rotRad + t * turns * (2.0 * PI).toFloat()
            val y = ((coreRadiusMm + threadOuterRadiusMm) * 0.52f) * cos(ang)
            val z = ((coreRadiusMm + threadOuterRadiusMm) * 0.52f) * sin(ang)
            tris.addAll(
                buildBoxMesh(
                    sizeX = (lengthMm / stepCount) * 1.4f,
                    sizeY = (threadOuterRadiusMm - coreRadiusMm) * 1.1f,
                    sizeZ = (threadOuterRadiusMm - coreRadiusMm) * 1.1f,
                    center = center + Vec3(x, y, z),
                    colorArgb = threadColorArgb
                )
            )
        }
        return tris
    }

    /**
     * Builds a valid ASCII STL string from all active 3D MeshParts (respecting explodeFactor).
     */
    fun generateAsciiStl(
        solidName: String,
        parts: List<MeshPart>,
        explodeFactor: Float = 0f
    ): String {
        val cleanName = solidName.replace(Regex("[^A-Za-z0-9_]"), "_")
        val sb = StringBuilder(parts.sumOf { it.triangles.size } * 160 + 64)
        sb.append("solid ").append(cleanName).append('\n')

        for (part in parts) {
            val offset = part.explodeOffset * explodeFactor
            for (tri in part.triangles) {
                val v1 = tri.v1 + offset
                val v2 = tri.v2 + offset
                val v3 = tri.v3 + offset
                val n = Triangle3D.computeNormal(v1, v2, v3)
                sb.append(String.format(Locale.US, "  facet normal %.5f %.5f %.5f\n", n.x, n.y, n.z))
                sb.append("    outer loop\n")
                sb.append(String.format(Locale.US, "      vertex %.4f %.4f %.4f\n", v1.x, v1.y, v1.z))
                sb.append(String.format(Locale.US, "      vertex %.4f %.4f %.4f\n", v2.x, v2.y, v2.z))
                sb.append(String.format(Locale.US, "      vertex %.4f %.4f %.4f\n", v3.x, v3.y, v3.z))
                sb.append("    endloop\n")
                sb.append("  endfacet\n")
            }
        }
        sb.append("endsolid ").append(cleanName).append('\n')
        return sb.toString()
    }
}
