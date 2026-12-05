package com.example.domain.civil

/**
 * EN 10365 / DIN 1025 / DIN 1026 standartlarına göre doğrulanmış çelik profil kesit tabloları.
 * Tabloda bulunmayan özel/ticari üretici kesitleri için uydurma değer üretilmez.
 */
data class SteelSectionProfile(
    val designation: String,
    val family: CivilSteelFamily,
    val heightMm: Double,          // h
    val widthMm: Double,           // b
    val webThicknessMm: Double,    // tw
    val flangeThicknessMm: Double, // tf
    val rootRadiusMm: Double,      // r
    val massKgPerM: Double,        // G (kg/m)
    val areaCm2: Double,           // A (cm²)
    val iyCm4: Double,             // Iy (cm⁴)
    val wyElCm3: Double,           // Wel,y (cm³)
    val izCm4: Double,             // Iz (cm⁴)
    val wzElCm3: Double            // Wel,z (cm³)
)

object CivilSteelSectionsCatalog {

    val ipeProfiles: List<SteelSectionProfile> = listOf(
        SteelSectionProfile("IPE 80", CivilSteelFamily.IPE, 80.0, 46.0, 3.8, 5.2, 5.0, 6.00, 7.64, 80.1, 20.0, 8.49, 3.69),
        SteelSectionProfile("IPE 100", CivilSteelFamily.IPE, 100.0, 55.0, 4.1, 5.7, 7.0, 8.10, 10.3, 171.0, 34.2, 15.9, 5.79),
        SteelSectionProfile("IPE 120", CivilSteelFamily.IPE, 120.0, 64.0, 4.4, 6.3, 7.0, 10.4, 13.2, 318.0, 53.0, 27.7, 8.65),
        SteelSectionProfile("IPE 140", CivilSteelFamily.IPE, 140.0, 73.0, 4.7, 6.9, 7.0, 12.9, 16.4, 541.0, 77.3, 44.9, 12.3),
        SteelSectionProfile("IPE 160", CivilSteelFamily.IPE, 160.0, 82.0, 5.0, 7.4, 9.0, 15.8, 20.1, 869.0, 109.0, 68.3, 16.7),
        SteelSectionProfile("IPE 180", CivilSteelFamily.IPE, 180.0, 91.0, 5.3, 8.0, 9.0, 18.8, 23.9, 1317.0, 146.0, 101.0, 22.2),
        SteelSectionProfile("IPE 200", CivilSteelFamily.IPE, 200.0, 100.0, 5.6, 8.5, 12.0, 22.4, 28.5, 1943.0, 194.0, 142.0, 28.5),
        SteelSectionProfile("IPE 220", CivilSteelFamily.IPE, 220.0, 110.0, 5.9, 9.2, 12.0, 26.2, 33.4, 2772.0, 252.0, 205.0, 37.3),
        SteelSectionProfile("IPE 240", CivilSteelFamily.IPE, 240.0, 120.0, 6.2, 9.8, 15.0, 30.7, 39.1, 3892.0, 324.0, 284.0, 47.3),
        SteelSectionProfile("IPE 270", CivilSteelFamily.IPE, 270.0, 135.0, 6.6, 10.2, 15.0, 36.1, 45.9, 5790.0, 429.0, 420.0, 62.2),
        SteelSectionProfile("IPE 300", CivilSteelFamily.IPE, 300.0, 150.0, 7.1, 10.7, 15.0, 42.2, 53.8, 8356.0, 557.0, 604.0, 80.5),
        SteelSectionProfile("IPE 330", CivilSteelFamily.IPE, 330.0, 160.0, 7.5, 11.5, 18.0, 49.1, 62.6, 11770.0, 713.0, 788.0, 98.5),
        SteelSectionProfile("IPE 360", CivilSteelFamily.IPE, 360.0, 170.0, 8.0, 12.7, 18.0, 57.1, 72.7, 16270.0, 904.0, 1043.0, 123.0),
        SteelSectionProfile("IPE 400", CivilSteelFamily.IPE, 400.0, 180.0, 8.6, 13.5, 21.0, 66.3, 84.5, 23130.0, 1160.0, 1318.0, 146.0),
        SteelSectionProfile("IPE 450", CivilSteelFamily.IPE, 450.0, 190.0, 9.4, 14.6, 21.0, 77.6, 98.8, 33740.0, 1500.0, 1676.0, 176.0),
        SteelSectionProfile("IPE 500", CivilSteelFamily.IPE, 500.0, 200.0, 10.2, 16.0, 21.0, 90.7, 116.0, 48200.0, 1930.0, 2142.0, 214.0),
        SteelSectionProfile("IPE 550", CivilSteelFamily.IPE, 550.0, 210.0, 11.1, 17.2, 24.0, 106.0, 134.0, 67120.0, 2440.0, 2668.0, 254.0),
        SteelSectionProfile("IPE 600", CivilSteelFamily.IPE, 600.0, 220.0, 12.0, 19.0, 24.0, 122.0, 156.0, 92080.0, 3070.0, 3387.0, 308.0)
    )

    val heaProfiles: List<SteelSectionProfile> = listOf(
        SteelSectionProfile("HEA 100", CivilSteelFamily.HEA, 96.0, 100.0, 5.0, 8.0, 12.0, 16.7, 21.2, 349.0, 72.8, 134.0, 26.8),
        SteelSectionProfile("HEA 120", CivilSteelFamily.HEA, 114.0, 120.0, 5.0, 8.0, 12.0, 19.9, 25.3, 606.0, 106.0, 231.0, 38.5),
        SteelSectionProfile("HEA 140", CivilSteelFamily.HEA, 133.0, 140.0, 5.5, 8.5, 12.0, 24.7, 31.4, 1033.0, 155.0, 389.0, 55.6),
        SteelSectionProfile("HEA 160", CivilSteelFamily.HEA, 152.0, 160.0, 6.0, 9.0, 15.0, 30.4, 38.8, 1673.0, 220.0, 616.0, 76.9),
        SteelSectionProfile("HEA 180", CivilSteelFamily.HEA, 171.0, 180.0, 6.0, 9.5, 15.0, 35.5, 45.3, 2510.0, 294.0, 925.0, 103.0),
        SteelSectionProfile("HEA 200", CivilSteelFamily.HEA, 190.0, 200.0, 6.5, 10.0, 18.0, 42.3, 53.8, 3692.0, 389.0, 1336.0, 134.0),
        SteelSectionProfile("HEA 220", CivilSteelFamily.HEA, 210.0, 220.0, 7.0, 11.0, 18.0, 50.5, 64.3, 5410.0, 515.0, 1955.0, 178.0),
        SteelSectionProfile("HEA 240", CivilSteelFamily.HEA, 230.0, 240.0, 7.5, 12.0, 21.0, 60.3, 76.8, 7763.0, 675.0, 2769.0, 231.0),
        SteelSectionProfile("HEA 260", CivilSteelFamily.HEA, 250.0, 260.0, 7.5, 12.5, 24.0, 68.2, 86.8, 10450.0, 836.0, 3668.0, 282.0),
        SteelSectionProfile("HEA 280", CivilSteelFamily.HEA, 270.0, 280.0, 8.0, 13.0, 24.0, 76.4, 97.3, 13670.0, 1013.0, 4763.0, 340.0),
        SteelSectionProfile("HEA 300", CivilSteelFamily.HEA, 290.0, 300.0, 8.5, 14.0, 27.0, 88.3, 113.0, 18260.0, 1260.0, 6310.0, 421.0),
        SteelSectionProfile("HEA 320", CivilSteelFamily.HEA, 310.0, 300.0, 9.0, 15.5, 27.0, 97.6, 124.0, 22930.0, 1479.0, 6985.0, 466.0),
        SteelSectionProfile("HEA 340", CivilSteelFamily.HEA, 330.0, 300.0, 9.5, 16.5, 27.0, 105.0, 133.0, 27690.0, 1678.0, 7436.0, 496.0),
        SteelSectionProfile("HEA 360", CivilSteelFamily.HEA, 350.0, 300.0, 10.0, 17.5, 27.0, 112.0, 143.0, 33090.0, 1891.0, 7887.0, 526.0),
        SteelSectionProfile("HEA 400", CivilSteelFamily.HEA, 390.0, 300.0, 11.0, 19.0, 27.0, 125.0, 159.0, 45070.0, 2311.0, 8564.0, 571.0),
        SteelSectionProfile("HEA 450", CivilSteelFamily.HEA, 440.0, 300.0, 11.5, 21.0, 27.0, 140.0, 178.0, 63720.0, 2896.0, 9465.0, 631.0),
        SteelSectionProfile("HEA 500", CivilSteelFamily.HEA, 490.0, 300.0, 12.0, 23.0, 27.0, 155.0, 198.0, 86970.0, 3550.0, 10370.0, 691.0),
        SteelSectionProfile("HEA 550", CivilSteelFamily.HEA, 540.0, 300.0, 12.5, 24.0, 27.0, 166.0, 212.0, 111900.0, 4146.0, 10820.0, 721.0),
        SteelSectionProfile("HEA 600", CivilSteelFamily.HEA, 590.0, 300.0, 13.0, 25.0, 27.0, 178.0, 226.0, 141200.0, 4787.0, 11270.0, 751.0)
    )

    val hebProfiles: List<SteelSectionProfile> = listOf(
        SteelSectionProfile("HEB 100", CivilSteelFamily.HEB, 100.0, 100.0, 6.0, 10.0, 12.0, 20.4, 26.0, 450.0, 89.9, 167.0, 33.5),
        SteelSectionProfile("HEB 120", CivilSteelFamily.HEB, 120.0, 120.0, 6.5, 11.0, 12.0, 26.7, 34.0, 864.0, 144.0, 318.0, 52.9),
        SteelSectionProfile("HEB 140", CivilSteelFamily.HEB, 140.0, 140.0, 7.0, 12.0, 12.0, 33.7, 43.0, 1509.0, 216.0, 550.0, 78.5),
        SteelSectionProfile("HEB 160", CivilSteelFamily.HEB, 160.0, 160.0, 8.0, 13.0, 15.0, 42.6, 54.3, 2492.0, 311.0, 889.0, 111.0),
        SteelSectionProfile("HEB 180", CivilSteelFamily.HEB, 180.0, 180.0, 8.5, 14.0, 15.0, 51.2, 65.3, 3831.0, 426.0, 1363.0, 151.0),
        SteelSectionProfile("HEB 200", CivilSteelFamily.HEB, 200.0, 200.0, 9.0, 15.0, 18.0, 61.3, 78.1, 5696.0, 570.0, 2003.0, 200.0),
        SteelSectionProfile("HEB 220", CivilSteelFamily.HEB, 220.0, 220.0, 9.5, 16.0, 18.0, 71.5, 91.0, 8091.0, 736.0, 2843.0, 258.0),
        SteelSectionProfile("HEB 240", CivilSteelFamily.HEB, 240.0, 240.0, 10.0, 17.0, 21.0, 83.2, 106.0, 11260.0, 938.0, 3923.0, 327.0),
        SteelSectionProfile("HEB 260", CivilSteelFamily.HEB, 260.0, 260.0, 10.0, 17.5, 24.0, 93.0, 118.0, 14920.0, 1148.0, 5135.0, 395.0),
        SteelSectionProfile("HEB 280", CivilSteelFamily.HEB, 280.0, 280.0, 10.5, 18.0, 24.0, 103.0, 131.0, 19270.0, 1376.0, 6595.0, 471.0),
        SteelSectionProfile("HEB 300", CivilSteelFamily.HEB, 300.0, 300.0, 11.0, 19.0, 27.0, 117.0, 149.0, 25170.0, 1678.0, 8563.0, 571.0),
        SteelSectionProfile("HEB 320", CivilSteelFamily.HEB, 320.0, 300.0, 11.5, 20.5, 27.0, 127.0, 161.0, 30820.0, 1926.0, 9239.0, 616.0),
        SteelSectionProfile("HEB 340", CivilSteelFamily.HEB, 340.0, 300.0, 12.0, 21.5, 27.0, 134.0, 171.0, 36660.0, 2156.0, 9690.0, 646.0),
        SteelSectionProfile("HEB 360", CivilSteelFamily.HEB, 360.0, 300.0, 12.5, 22.5, 27.0, 142.0, 181.0, 43190.0, 2400.0, 10140.0, 676.0),
        SteelSectionProfile("HEB 400", CivilSteelFamily.HEB, 400.0, 300.0, 13.5, 24.0, 27.0, 155.0, 198.0, 57680.0, 2884.0, 10820.0, 721.0),
        SteelSectionProfile("HEB 450", CivilSteelFamily.HEB, 450.0, 300.0, 14.0, 26.0, 27.0, 171.0, 218.0, 79890.0, 3551.0, 11720.0, 781.0),
        SteelSectionProfile("HEB 500", CivilSteelFamily.HEB, 500.0, 300.0, 14.5, 28.0, 27.0, 187.0, 239.0, 107200.0, 4287.0, 12620.0, 842.0),
        SteelSectionProfile("HEB 550", CivilSteelFamily.HEB, 550.0, 300.0, 15.0, 29.0, 27.0, 199.0, 254.0, 136700.0, 4971.0, 13080.0, 872.0),
        SteelSectionProfile("HEB 600", CivilSteelFamily.HEB, 600.0, 300.0, 15.5, 30.0, 27.0, 212.0, 270.0, 171000.0, 5701.0, 13530.0, 902.0)
    )

    val upnProfiles: List<SteelSectionProfile> = listOf(
        SteelSectionProfile("UPN 80", CivilSteelFamily.UPN, 80.0, 45.0, 6.0, 8.0, 8.0, 8.64, 11.0, 106.0, 26.5, 19.4, 6.36),
        SteelSectionProfile("UPN 100", CivilSteelFamily.UPN, 100.0, 50.0, 6.0, 8.5, 8.5, 10.6, 13.5, 206.0, 41.2, 29.3, 8.49),
        SteelSectionProfile("UPN 120", CivilSteelFamily.UPN, 120.0, 55.0, 7.0, 9.0, 9.0, 13.4, 17.0, 364.0, 60.7, 43.2, 11.1),
        SteelSectionProfile("UPN 140", CivilSteelFamily.UPN, 140.0, 60.0, 7.0, 10.0, 10.0, 16.0, 20.4, 605.0, 86.4, 62.7, 14.8),
        SteelSectionProfile("UPN 160", CivilSteelFamily.UPN, 160.0, 65.0, 7.5, 10.5, 10.5, 18.8, 24.0, 925.0, 116.0, 85.3, 18.3),
        SteelSectionProfile("UPN 180", CivilSteelFamily.UPN, 180.0, 70.0, 8.0, 11.0, 11.0, 22.0, 28.0, 1350.0, 150.0, 114.0, 22.4),
        SteelSectionProfile("UPN 200", CivilSteelFamily.UPN, 200.0, 75.0, 8.5, 11.5, 11.5, 25.3, 32.2, 1910.0, 191.0, 148.0, 27.0),
        SteelSectionProfile("UPN 220", CivilSteelFamily.UPN, 220.0, 80.0, 9.0, 12.5, 12.5, 29.4, 37.4, 2690.0, 245.0, 197.0, 33.6),
        SteelSectionProfile("UPN 240", CivilSteelFamily.UPN, 240.0, 85.0, 9.5, 13.0, 13.0, 33.2, 42.3, 3600.0, 300.0, 248.0, 39.6),
        SteelSectionProfile("UPN 260", CivilSteelFamily.UPN, 260.0, 90.0, 10.0, 14.0, 14.0, 37.9, 48.3, 4820.0, 371.0, 317.0, 47.7),
        SteelSectionProfile("UPN 280", CivilSteelFamily.UPN, 280.0, 95.0, 10.0, 15.0, 15.0, 41.8, 53.3, 6280.0, 448.0, 399.0, 57.2),
        SteelSectionProfile("UPN 300", CivilSteelFamily.UPN, 300.0, 100.0, 10.0, 16.0, 16.0, 46.2, 58.8, 8030.0, 535.0, 495.0, 67.8),
        SteelSectionProfile("UPN 320", CivilSteelFamily.UPN, 320.0, 100.0, 14.0, 17.5, 17.5, 59.5, 75.8, 10870.0, 679.0, 597.0, 80.6),
        SteelSectionProfile("UPN 350", CivilSteelFamily.UPN, 350.0, 100.0, 14.0, 16.0, 16.0, 60.6, 77.3, 12840.0, 734.0, 570.0, 75.0),
        SteelSectionProfile("UPN 400", CivilSteelFamily.UPN, 400.0, 110.0, 14.0, 18.0, 18.0, 71.8, 91.5, 20350.0, 1020.0, 846.0, 102.0)
    )

    val allProfiles: List<SteelSectionProfile> =
        ipeProfiles + heaProfiles + hebProfiles + upnProfiles

    fun profilesForFamily(family: CivilSteelFamily): List<SteelSectionProfile> = when (family) {
        CivilSteelFamily.IPE -> ipeProfiles
        CivilSteelFamily.HEA -> heaProfiles
        CivilSteelFamily.HEB -> hebProfiles
        CivilSteelFamily.UPN -> upnProfiles
    }

    fun findByDesignation(designation: String): SteelSectionProfile? {
        val clean = designation.trim().uppercase()
        return allProfiles.firstOrNull { it.designation.uppercase() == clean }
    }
}
