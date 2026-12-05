package com.example.domain.platform

enum class StandardVerificationStatus(val labelTr: String) {
    VERIFIED_STANDARD_REFERENCE("Doğrulanmış Standart Referansı"),
    PLANNING_SCOPE_ONLY("Faz Planı Kapsamı – Detay Tablo Eksik"),
    COMMERCIAL_CATALOG_UNAVAILABLE("Ticari Katalog Verisi Mevcut Değil")
}

data class TechnicalStandardReference(
    val id: String,
    val organization: String,
    val standardNumber: String,
    val titleTr: String,
    val versionOrRevision: String,
    val dataDate: String,
    val scopeTr: String,
    val source: String,
    val disciplines: Set<EngineeringDiscipline>,
    val verificationStatus: StandardVerificationStatus
)

enum class StandardBody(val code: String, val displayTr: String) {
    ISO("ISO", "ISO (Uluslararası)"),
    DIN("DIN", "DIN (Alman Normu)"),
    EN("EN", "EN (Avrupa Normu)"),
    TS("TS", "TS / TSE (Türk Standardı)"),
    IEC("IEC", "IEC (Elektroteknik)"),
    ASTM("ASTM", "ASTM (Amerikan Test/Malzeme)"),
    OTHER("Diğer", "Diğer Kurumlar (NAMUR / TIA / TBDY)")
}

/**
 * Standartlar ve Teknik Veri Altyapısı (Merkezi Kayıt).
 * Kural: Kaynak, standart numarası, sürüm/revizyon, veri tarihi ve kapsamı zorunlu tutulur.
 * Eksik katalog veya doğrulanmamış ticari veriler için asla uydurma değer üretilmez;
 * açık uyarı döndürülür. Telifli standartların tam metinleri uygulamaya dahil edilmez.
 */
object TechnicalStandardsRegistry {

    const val COPYRIGHT_TRANSPARENCY_NOTICE_TR: String =
        "Telif Hakkı Bilgilendirmesi: Bu kütüphane yalnızca standart numarası, kapsam özeti, sürüm/revizyon bilgisi ve doğrulama durumu referanslarını içerir. Telif hakkıyla korunan tam standart metinleri uygulamaya dahil değildir."

    val references: List<TechnicalStandardReference> = listOf(
        TechnicalStandardReference(
            id = "ISO_286_1",
            organization = "ISO",
            standardNumber = "ISO 286-1 / ISO 286-2",
            titleTr = "Geometrik Ürün Özellikleri (GPS) – Doğrusal Boyut Toleransları ve Geçmeler",
            versionOrRevision = "Rev. 2010 (Cor. 2013)",
            dataDate = "2024-01",
            scopeTr = "IT kaliteleri, temel sapmalar (H, h, g, f, js, k, m, n, p), delik/mil geçme tabloları.",
            source = "International Organization for Standardization (ISO)",
            disciplines = setOf(
                EngineeringDiscipline.MECHANICAL,
                EngineeringDiscipline.MANUFACTURING_PRODUCTION,
                EngineeringDiscipline.SHARED_ENGINEERING_TOOLS
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_281",
            organization = "ISO",
            standardNumber = "ISO 281",
            titleTr = "Rulmanlar – Dinamik Yük Kapasitesi ve Anma Ömrü",
            versionOrRevision = "Ed. 2 (2007)",
            dataDate = "2024-01",
            scopeTr = "L10, L10h nominal rulman ömrü, X/Y eşdeğer dinamik yük katsayıları ve bilyalı/makaralı üs p.",
            source = "International Organization for Standardization (ISO)",
            disciplines = setOf(
                EngineeringDiscipline.MECHANICAL,
                EngineeringDiscipline.MAINTENANCE_RELIABILITY
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_76",
            organization = "ISO",
            standardNumber = "ISO 76",
            titleTr = "Rulmanlar – Statik Yük Kapasitesi (C0 ve s0)",
            versionOrRevision = "Ed. 3 (2006)",
            dataDate = "2024-01",
            scopeTr = "Statik eşdeğer yük P0 ve statik emniyet faktörü s0 = C0 / P0 doğrulaması.",
            source = "International Organization for Standardization (ISO)",
            disciplines = setOf(EngineeringDiscipline.MECHANICAL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_15",
            organization = "ISO",
            standardNumber = "ISO 15",
            titleTr = "Radyal Rulmanlar – Sınır Ölçü Planı",
            versionOrRevision = "Ed. 4 (2017)",
            dataDate = "2024-01",
            scopeTr = "Rulman d x D x B anma ölçü serileri (SKF/FAG/NSK/NTN/TIMKEN/KOYO referans katalogları ile birlikte).",
            source = "ISO + Üretici Katalog Referansları (AppDatabase)",
            disciplines = setOf(EngineeringDiscipline.MECHANICAL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "DIN_3960",
            organization = "DIN",
            standardNumber = "DIN 3960 / ISO 1328",
            titleTr = "Silindirik Evolvent Dişli Çark Geometrisi ve Dişli Kalite Esasları",
            versionOrRevision = "DIN 3960 (1987) / ISO 1328-1 (2013)",
            dataDate = "2024-01",
            scopeTr = "Modül, taksimat çapı, diş başı/dibi çapları, eksen mesafesi ve helisel dişli kuvvetleri.",
            source = "Deutsches Institut für Normung / ISO",
            disciplines = setOf(EngineeringDiscipline.MECHANICAL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_1328",
            organization = "ISO",
            standardNumber = "ISO 1328-1",
            titleTr = "Silindirik Dişliler – ISO Yan Yüzey Tolerans Sınıflandırması",
            versionOrRevision = "Ed. 2 (2013)",
            dataDate = "2024-01",
            scopeTr = "Dişli imalat hassasiyet sınıfları ve modül eşleştirme kapsamı.",
            source = "ISO",
            disciplines = setOf(EngineeringDiscipline.MECHANICAL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "DIN_6885_1",
            organization = "DIN",
            standardNumber = "DIN 6885-1 / ISO 773",
            titleTr = "Paralel Kamalar – Yüksek Tip (b x h, t1, t2 ve Standart Boylar)",
            versionOrRevision = "DIN 6885-1 (1968)",
            dataDate = "2024-01",
            scopeTr = "Mil çapına bağlı kama kesitleri, kanal derinlikleri t1/t2, kesme ve ezilme kontrolü.",
            source = "Deutsches Institut für Normung / AppDatabase",
            disciplines = setOf(EngineeringDiscipline.MECHANICAL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "DIN_3760",
            organization = "DIN",
            standardNumber = "DIN 3760 / ISO 6194",
            titleTr = "Döner Mil Dudaklı Yağ Keçeleri",
            versionOrRevision = "DIN 3760 (1996)",
            dataDate = "2024-01",
            scopeTr = "Döner mil keçesi ölçüleri, NBR/FKM sıcaklık ve hız limitleri.",
            source = "DIN / SealDatabase",
            disciplines = setOf(EngineeringDiscipline.MECHANICAL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_4183",
            organization = "ISO",
            standardNumber = "ISO 4183 / DIN 2215",
            titleTr = "Klasik ve Dar V-Kayış & Kasnak Tahrikleri",
            versionOrRevision = "ISO 4183 (1995)",
            dataDate = "2024-01",
            scopeTr = "Kayış çevre hızı, merkez mesafesi ve kayış boyu referansları.",
            source = "ISO / DIN",
            disciplines = setOf(EngineeringDiscipline.MECHANICAL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_1101",
            organization = "ISO",
            standardNumber = "ISO 1101 / ASME Y14.5",
            titleTr = "Geometrik Boyutlandırma ve Toleranslandırma (GD&T)",
            versionOrRevision = "ISO 1101 (2017)",
            dataDate = "2024-01",
            scopeTr = "Doğrusallık, düzlük, dairesellik, silindiriklik, eşeksenlilik, paralellik, diklik ve konum toleransları.",
            source = "ISO",
            disciplines = setOf(
                EngineeringDiscipline.MECHANICAL,
                EngineeringDiscipline.MANUFACTURING_PRODUCTION
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "EN_10025",
            organization = "EN",
            standardNumber = "EN 10025 / EN 10083",
            titleTr = "Yapı Çelikleri ve Islah Çelikleri Mekanik Özellikleri",
            versionOrRevision = "EN 10025-2 (2019)",
            dataDate = "2024-01",
            scopeTr = "Akma, çekme, elastisite modülü ve yoğunluk kütüphanesi (MaterialRepository).",
            source = "European Committee for Standardization (CEN)",
            disciplines = setOf(
                EngineeringDiscipline.MECHANICAL,
                EngineeringDiscipline.CIVIL_STRUCTURAL,
                EngineeringDiscipline.MANUFACTURING_PRODUCTION,
                EngineeringDiscipline.SHARED_ENGINEERING_TOOLS
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_80000",
            organization = "ISO",
            standardNumber = "ISO 80000-1..10",
            titleTr = "Uluslararası Büyüklükler ve SI Birim Sistemi",
            versionOrRevision = "ISO 80000-1 (2022)",
            dataDate = "2024-01",
            scopeTr = "Uzunluk, kütle, kuvvet, moment, basınç, güç, elektrik, sıcaklık ve debi birim dönüşümleri.",
            source = "ISO / IEC",
            disciplines = setOf(
                EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
                EngineeringDiscipline.MECHANICAL,
                EngineeringDiscipline.ELECTRICAL_ELECTRONICS
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_4413",
            organization = "ISO",
            standardNumber = "ISO 4413",
            titleTr = "Akışkan Gücü – Hidrolik Sistemler İçin Genel Kurallar ve Güvenlik Şartları",
            versionOrRevision = "Ed. 2 (2010)",
            dataDate = "2024-01",
            scopeTr = "Hidrolik pompa, silindir, akümülatör ve boru basınç kaybı ön hesap kapsamı.",
            source = "ISO",
            disciplines = setOf(EngineeringDiscipline.HYDRAULIC_PNEUMATIC),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_4414",
            organization = "ISO",
            standardNumber = "ISO 4414",
            titleTr = "Akışkan Gücü – Pnömatik Sistemler İçin Genel Kurallar ve Güvenlik Şartları",
            versionOrRevision = "Ed. 2 (2010)",
            dataDate = "2024-01",
            scopeTr = "Pnömatik aktüatör kuvveti, basınçlı hava devre tasarımı ve hava tüketim esasları.",
            source = "ISO",
            disciplines = setOf(EngineeringDiscipline.HYDRAULIC_PNEUMATIC),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "IEC_60534",
            organization = "IEC",
            standardNumber = "IEC 60534-2-1 / VDI 2173",
            titleTr = "Endüstriyel Proses Kontrol Vanaları – Akış Kapasitesi (Kv / Cv) Boyutlandırma Denklemleri",
            versionOrRevision = "IEC 60534-2-1 Ed. 2 (2011) / VDI 2173",
            dataDate = "2024-01",
            scopeTr = "Sıvı ve sıkıştırılabilir gaz akışında Kv/Cv akış katsayısı, kritik/boğulmuş akış kontrolü ve genleşme faktörü Y ön hesabı.",
            source = "International Electrotechnical Commission (IEC) / VDI",
            disciplines = setOf(EngineeringDiscipline.HYDRAULIC_PNEUMATIC),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_8778",
            organization = "ISO",
            standardNumber = "ISO 8778",
            titleTr = "Pnömatik Akışkan Gücü – Standart Referans Atmosferi (ANR) ve Normal Şartlar",
            versionOrRevision = "ISO 8778 (2003)",
            dataDate = "2024-01",
            scopeTr = "Serbest hava debisi (Nl/min, ANR), mutlak atmosfer basıncı (1.01325 bar) ve Boyle-Mariotte hacim dönüşümü.",
            source = "International Organization for Standardization (ISO)",
            disciplines = setOf(EngineeringDiscipline.HYDRAULIC_PNEUMATIC),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        // Gelecek Faz Standart Planlama Kayıtları (Henüz detay tablo verisi gömülmedi; açıkça PLANNING_SCOPE_ONLY işaretli)
        TechnicalStandardReference(
            id = "IEC_60034",
            organization = "IEC",
            standardNumber = "IEC 60034-1",
            titleTr = "Döner Elektrik Makineleri – Anma Değerleri ve Performans",
            versionOrRevision = "Ed. 14 (2022) – Kapsam Kaydı",
            dataDate = "2024-01",
            scopeTr = "3 faz asenkron motor güç, tork ve akım ilişkileri.",
            source = "International Electrotechnical Commission (IEC)",
            disciplines = setOf(
                EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
                EngineeringDiscipline.MECHANICAL
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "IEC_60364",
            organization = "IEC",
            standardNumber = "IEC 60364-5-52 / 60364-4-43",
            titleTr = "Alçak Gerilim Elektrik Tesisatları – Kablo Kesiti, Akım Kapasitesi ve Aşırı Akım Koruması",
            versionOrRevision = "IEC 60364-5-52 Ed. 3 (2009) / 60364-4-43",
            dataDate = "2024-01",
            scopeTr = "Döşeme yöntemleri (A1, B1, C, E), ortam sıcaklığı k_T, gruplama k_G, gerilim düşümü ve Ib ≤ In ≤ Iz koordinasyonu.",
            source = "International Electrotechnical Commission (IEC) / TS HD 60364",
            disciplines = setOf(EngineeringDiscipline.ELECTRICAL_ELECTRONICS),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "IEC_60909",
            organization = "IEC",
            standardNumber = "IEC 60909-0",
            titleTr = "Üç Fazlı AC Sistemlerde Kısa Devre Akımları",
            versionOrRevision = "Ed. 2 (2016)",
            dataDate = "2024-01",
            scopeTr = "Kısa devre empedans/kesme kapasitesi doğrulaması (Ik ve Icu girişleri sağlandığında).",
            source = "International Electrotechnical Commission (IEC)",
            disciplines = setOf(EngineeringDiscipline.ELECTRICAL_ELECTRONICS),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "IEC_60038",
            organization = "IEC",
            standardNumber = "IEC 60038",
            titleTr = "IEC Standart Gerilimleri (230/400 V AC ve Orta Gerilim)",
            versionOrRevision = "Ed. 7 (2009)",
            dataDate = "2024-01",
            scopeTr = "Tek faz 230 V, üç faz 400 V hat/faz ilişkisi ve anma sistem gerilimleri.",
            source = "International Electrotechnical Commission (IEC)",
            disciplines = setOf(EngineeringDiscipline.ELECTRICAL_ELECTRONICS),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "IEC_60076",
            organization = "IEC",
            standardNumber = "IEC 60076-1",
            titleTr = "Güç Transformatörleri – Genel Esaslar, Dönüşüm Oranı ve Verim",
            versionOrRevision = "Ed. 3 (2011)",
            dataDate = "2024-01",
            scopeTr = "Primer/sekonder anma akımları, boşta (P0) ve yükte (Pcu) kayıplar, kısa devre empedansı uk%.",
            source = "International Electrotechnical Commission (IEC)",
            disciplines = setOf(EngineeringDiscipline.ELECTRICAL_ELECTRONICS),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "IEC_60898",
            organization = "IEC",
            standardNumber = "IEC 60898-1",
            titleTr = "Ev ve Benzeri Tesisatlar İçin Aşırı Akım Koruma Devre Kesicileri (MCB)",
            versionOrRevision = "Ed. 2 (2015)",
            dataDate = "2024-01",
            scopeTr = "B, C, D açma karakteristikleri, anma akımları (6–125 A) ve konvansiyonel açma akımı I2 ≤ 1.45·In.",
            source = "International Electrotechnical Commission (IEC)",
            disciplines = setOf(EngineeringDiscipline.ELECTRICAL_ELECTRONICS),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "IEC_60947_2",
            organization = "IEC",
            standardNumber = "IEC 60947-2",
            titleTr = "Alçak Gerilim Şalt Cihazları – Devre Kesiciler (MCCB / ACB)",
            versionOrRevision = "Ed. 5 (2016)",
            dataDate = "2024-01",
            scopeTr = "Endüstriyel devre kesici anma akımları (16–630 A), Icu/Ics kesme kapasitesi doğrulaması.",
            source = "International Electrotechnical Commission (IEC)",
            disciplines = setOf(EngineeringDiscipline.ELECTRICAL_ELECTRONICS),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "IEC_61921",
            organization = "IEC",
            standardNumber = "IEC 61921",
            titleTr = "Güç Kondansatörleri – Alçak Gerilim Reaktif Güç Kompanzasyon Panoları",
            versionOrRevision = "Ed. 2 (2017)",
            dataDate = "2024-01",
            scopeTr = "cosφ1 → cosφ2 kVAr ihtiyacı, ΔI akım kazancı ve harmonik filtre reaktör uyarı kapsamı.",
            source = "International Electrotechnical Commission (IEC)",
            disciplines = setOf(EngineeringDiscipline.ELECTRICAL_ELECTRONICS),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "IEC_61131_3",
            organization = "IEC",
            standardNumber = "IEC 61131-3 / IEC 61131-2",
            titleTr = "Programlanabilir Lojik Kontrolörler (PLC) – Donanım I/O, Ölçekleme ve Zamanlayıcı Yapısı",
            versionOrRevision = "IEC 61131-3 Ed. 3 (2013) / 61131-2",
            dataDate = "2024-01",
            scopeTr = "PLC DI/DO/AI/AO kanal planlaması, 0-27648/12-bit ölçekleme, TON/TOF zamanlama ve ayrık PID kontrol denklemi.",
            source = "International Electrotechnical Commission (IEC)",
            disciplines = setOf(EngineeringDiscipline.AUTOMATION_CONTROL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "NAMUR_NE43",
            organization = "NAMUR",
            standardNumber = "NAMUR NE 43",
            titleTr = "4–20 mA Analog Sinyal Arıza ve Teşhis Seviyeleri Standardizasyonu",
            versionOrRevision = "NE 43 (2003)",
            dataDate = "2024-01",
            scopeTr = "4–20 mA normal ölçüm bandı, < 3.6 mA hat kopması ve > 20.5 mA sensör arıza/doyum eşik tanımları.",
            source = "NAMUR – User Association of Automation Technology",
            disciplines = setOf(EngineeringDiscipline.AUTOMATION_CONTROL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "IEC_61800",
            organization = "IEC",
            standardNumber = "IEC 61800-2 / IEC 61800-5-1",
            titleTr = "Ayarlanabilir Hızlı Elektrik Güç Tahrik Sistemleri (VFD / İnvertör)",
            versionOrRevision = "IEC 61800-2 Ed. 2 (2015)",
            dataDate = "2024-01",
            scopeTr = "Değişken/sabit/ağır yük akım emniyeti, ortam sıcaklığı (>40°C) ve rakım (>1000 m) derating, V/f kontrol bölgesi.",
            source = "International Electrotechnical Commission (IEC)",
            disciplines = setOf(
                EngineeringDiscipline.AUTOMATION_CONTROL,
                EngineeringDiscipline.ELECTRICAL_ELECTRONICS
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "IEC_60947_4_1",
            organization = "IEC",
            standardNumber = "IEC 60947-4-1",
            titleTr = "Alçak Gerilim Şalt Cihazları – Kontaktörler ve Motor Yolvericiler (AC-1, AC-3, AC-15, DC-1, DC-13)",
            versionOrRevision = "Ed. 4 (2018)",
            dataDate = "2024-01",
            scopeTr = "Kullanım kategorilerine göre güvenlik katsayısı, standart Ie çerçeve seçimi ve bobin ark söndürme kuralları.",
            source = "International Electrotechnical Commission (IEC)",
            disciplines = setOf(
                EngineeringDiscipline.AUTOMATION_CONTROL,
                EngineeringDiscipline.ELECTRICAL_ELECTRONICS
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "IEC_61158",
            organization = "IEC",
            standardNumber = "IEC 61158 / IEC 61784",
            titleTr = "Endüstriyel Haberleşme Ağları – Saha Veriyolu (Modbus RTU/TCP, PROFINET, EtherNet/IP)",
            versionOrRevision = "IEC 61158 Ed. 6 (2019)",
            dataDate = "2024-01",
            scopeTr = "Çevrimdışı Modbus CRC-16 (0xA001), MBAP Port 502, PROFINET watchdog ve CIP RPI protokol çerçeve referansları.",
            source = "International Electrotechnical Commission (IEC) / ODVA / PI",
            disciplines = setOf(EngineeringDiscipline.AUTOMATION_CONTROL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "TIA_EIA_485",
            organization = "TIA/EIA",
            standardNumber = "TIA/EIA-485-A",
            titleTr = "Dengeli Çok Noktalı Diferansiyel Veri İletim Hattı (RS-485)",
            versionOrRevision = "Rev. A (1998, Reaffirmed 2012)",
            dataDate = "2024-01",
            scopeTr = "120 Ω karakteristik empedans, sonlandırma dirençleri, fail-safe polarizasyon ve baud/mesafe sınırları.",
            source = "Telecommunications Industry Association (TIA)",
            disciplines = setOf(EngineeringDiscipline.AUTOMATION_CONTROL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "DIN_6935",
            organization = "DIN",
            standardNumber = "DIN 6935",
            titleTr = "Çelik Sacların Soğuk Bükülmesi – Açınım Boyu ve Düzeltme Faktörü",
            versionOrRevision = "DIN 6935:2010-01",
            dataDate = "2024-01",
            scopeTr = "Sac kalınlığı t, iç büküm yarıçapı ri ve K-faktörüne bağlı BA, OSSB, BD açınım boyu ve hava bükümü V-kalıp esasları.",
            source = "Deutsches Institut für Normung (DIN)",
            disciplines = setOf(EngineeringDiscipline.MANUFACTURING_PRODUCTION),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "DIN_6580",
            organization = "DIN / ISO",
            standardNumber = "DIN 6580 / ISO 3002-1",
            titleTr = "Talaşlı İmalat Kinematik Büyüklükleri ve Kesme Parametreleri",
            versionOrRevision = "DIN 6580 (1985) / ISO 3002-1 (1982)",
            dataDate = "2024-01",
            scopeTr = "Torna, freze ve matkap operasyonlarında Vc, n, Vf, fz, ap, ae, MRR (Q) ve takım yolu formülasyonu.",
            source = "DIN / ISO",
            disciplines = setOf(EngineeringDiscipline.MANUFACTURING_PRODUCTION),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_1832",
            organization = "ISO",
            standardNumber = "ISO 1832",
            titleTr = "Değiştirilebilir Kesici Uçlar – Kodlama ve Geometri Gösterimi",
            versionOrRevision = "Ed. 6 (2017)",
            dataDate = "2024-01",
            scopeTr = "Torna/freze değiştirilebilir uç harf-rakam kodları (şekil, boşluk açısı, tolerans, sıkma/talaş kırıcı, köşe radyüsü rε).",
            source = "International Organization for Standardization (ISO)",
            disciplines = setOf(EngineeringDiscipline.MANUFACTURING_PRODUCTION),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_3685",
            organization = "ISO",
            standardNumber = "ISO 3685",
            titleTr = "Tek Noktalı Torna Takımları – Taylor Takım Ömrü Testi",
            versionOrRevision = "Ed. 2 (1993)",
            dataDate = "2024-01",
            scopeTr = "Vc · T^n = C ampirik Taylor takım ömrü denklemi ve yanak/krater aşınma ömür ölçütleri.",
            source = "International Organization for Standardization (ISO)",
            disciplines = setOf(EngineeringDiscipline.MANUFACTURING_PRODUCTION),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_13399",
            organization = "ISO",
            standardNumber = "ISO 13399-1 / ISO 13399-2/3/4",
            titleTr = "Kesici Takım Verilerinin Gösterimi ve Değişimi (Parametre Sözlüğü)",
            versionOrRevision = "ISO 13399-1:2006 (Sözlük Serisi)",
            dataDate = "2024-01",
            scopeTr = "Kesici takım geometrik ve tanımlayıcı özelliklerinin (DC kesme çapı, DCONMS bağlantı çapı, APMX maks. kesme derinliği, LF fonksiyonel boy, RE köşe radyüsü, ZEFP efektif ağız sayısı) standart CAD/CAM veri değişim sözlüğüdür. Kesme hızı/ilerleme ticari katalog değerleri içermez.",
            source = "International Organization for Standardization (ISO)",
            disciplines = setOf(EngineeringDiscipline.MANUFACTURING_PRODUCTION),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "EN_1993_1_8",
            organization = "EN",
            standardNumber = "EN 1993-1-8 (Eurocode 3)",
            titleTr = "Çelik Yapıların Tasarımı – Birleşimlerin ve Kaynakların Tasarımı",
            versionOrRevision = "EN 1993-1-8 (2005) + AC (2009)",
            dataDate = "2024-01",
            scopeTr = "Köşe kaynak boğaz kalınlığı a, tasarım kayma dayanımı fvw,d = (fu/√3)/(βw·γM2); eksiksiz yük ve malzeme verisi şarttır.",
            source = "European Committee for Standardization (CEN)",
            disciplines = setOf(
                EngineeringDiscipline.MANUFACTURING_PRODUCTION,
                EngineeringDiscipline.CIVIL_STRUCTURAL
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_5817",
            organization = "ISO",
            standardNumber = "ISO 5817",
            titleTr = "Çelik, Nikel ve Titanyumda Ergitme Kaynağı – Kusur Kalite Seviyeleri",
            versionOrRevision = "Ed. 4 (2023)",
            dataDate = "2024-01",
            scopeTr = "B, C ve D kalite seviyelerine göre kaynak dikişi geometrisi, krater, nüfuziyet ve kabul ölçütleri.",
            source = "International Organization for Standardization (ISO)",
            disciplines = setOf(EngineeringDiscipline.MANUFACTURING_PRODUCTION),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_3834",
            organization = "ISO",
            standardNumber = "ISO 3834-2 / ISO 15614",
            titleTr = "Metalik Malzemelerin Ergitme Kaynağı Kalite Şartları ve WPS",
            versionOrRevision = "ISO 3834-2 (2021)",
            dataDate = "2024-01",
            scopeTr = "Kaynak prosedür şartnamesi (WPS), sarf malzemesi döşeme verimi ve kaynak kalite yönetimi.",
            source = "International Organization for Standardization (ISO)",
            disciplines = setOf(EngineeringDiscipline.MANUFACTURING_PRODUCTION),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_22400_2",
            organization = "ISO",
            standardNumber = "ISO 22400-2",
            titleTr = "Üretim Operasyonları Yönetimi – Çevrim Süresi, Kapasite ve Verimlilik KPI'ları",
            versionOrRevision = "Ed. 1 (2014)",
            dataDate = "2024-01",
            scopeTr = "Setup süresi, parça çevrim süresi, fire/hurda oranı, makine doluluk ve maliyet esasları.",
            source = "International Organization for Standardization (ISO)",
            disciplines = setOf(
                EngineeringDiscipline.MANUFACTURING_PRODUCTION,
                EngineeringDiscipline.MAINTENANCE_RELIABILITY
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "MFG_TOOL_CATALOG_GAP",
            organization = "Ticari Takım Üreticileri",
            standardNumber = "Üretici Uç / Kalite Katalog Verisi",
            titleTr = "Marka Özel Kesici Uç ve Sertmetal Grade Katalogları",
            versionOrRevision = "Çevrimdışı Paket Dışı",
            dataDate = "2024-01",
            scopeTr = "Özel ticari üretici grade ve talaş kırıcı kesin Vc/fz tabloları çevrimdışı veritabanına dahil değildir; yalnızca genel ISO başlangıç rehberi sunulur.",
            source = "Ticari Katalog Şeffaflık Bildirimi",
            disciplines = setOf(EngineeringDiscipline.MANUFACTURING_PRODUCTION),
            verificationStatus = StandardVerificationStatus.COMMERCIAL_CATALOG_UNAVAILABLE
        ),
        TechnicalStandardReference(
            id = "ISO_14224",
            organization = "ISO",
            standardNumber = "ISO 14224",
            titleTr = "Ekipman Güvenilirlik ve Bakım Verisi (MTBF / MTTR / Arıza Oranı)",
            versionOrRevision = "Ed. 3 (2016)",
            dataDate = "2024-01",
            scopeTr = "Ekipman güvenilirlik ve bakım verilerinin toplanması, MTBF, MTTR, MTTF ve kullanılabilirlik esasları.",
            source = "International Organization for Standardization (ISO)",
            disciplines = setOf(EngineeringDiscipline.MAINTENANCE_RELIABILITY),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "IEC_60300_3_5",
            organization = "IEC",
            standardNumber = "IEC 60300-3-5 / IEC 61649",
            titleTr = "Güvenilirlik Testleri & Weibull Dağılımı Analizi",
            versionOrRevision = "IEC 61649 (2008)",
            dataDate = "2024-01",
            scopeTr = "Weibull güvenilirlik fonksiyonu R(t), kümülatif arıza F(t), tehlike oranı h(t) ve B10/B50 ömür analizi.",
            source = "International Electrotechnical Commission (IEC)",
            disciplines = setOf(EngineeringDiscipline.MAINTENANCE_RELIABILITY),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_10816",
            organization = "ISO",
            standardNumber = "ISO 10816-3 / ISO 20816-3",
            titleTr = "Mekanik Titreşim – Endüstriyel Makinelerin Şiddet Değerlendirmesi",
            versionOrRevision = "ISO 20816-3 (2022)",
            dataDate = "2024-01",
            scopeTr = "Dönen makine RMS titreşim hızı (mm/s), Grup 1–4 ve Rijit/Esnek temel A/B/C/D bölge sınırları.",
            source = "International Organization for Standardization (ISO)",
            disciplines = setOf(EngineeringDiscipline.MAINTENANCE_RELIABILITY),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_13373_1",
            organization = "ISO",
            standardNumber = "ISO 13373-1 / ISO 18436-2",
            titleTr = "Durum İzleme ve Teşhis – Titreşim, FFT Spektrumu & Rulman Arıza Frekansları",
            versionOrRevision = "ISO 13373-1 (2002)",
            dataDate = "2024-01",
            scopeTr = "Crest Factor, DFT/FFT örnekleme (Nyquist) ve rulman kinematik arıza frekansları (BPFO, BPFI, BSF, FTF).",
            source = "International Organization for Standardization (ISO)",
            disciplines = setOf(EngineeringDiscipline.MAINTENANCE_RELIABILITY),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "DIN_51519_LUBRICATION",
            organization = "ISO / DIN",
            standardNumber = "ISO 3448 / DIN 51519 & Rulman Yağlama Kılavuzu",
            titleTr = "Endüstriyel Yağ Viskozite Sınıfları & Rulman Gres Dozaj / Aralık Esasları",
            versionOrRevision = "ISO 3448 (1992)",
            dataDate = "2024-01",
            scopeTr = "ISO VG sınıfları, G = 0.005·D·B gres miktarı ve sıcaklık/devir düzeltmeli yeniden yağlama aralığı yaklaşımı.",
            source = "ISO / DIN / Genel Rulman Yağlama Literatürü",
            disciplines = setOf(EngineeringDiscipline.MAINTENANCE_RELIABILITY),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "MAINT_LUBRICANT_CATALOG_GAP",
            organization = "Yağ & Rulman Üreticileri",
            standardNumber = "Marka Özel Yağ / Gres TDS Verisi",
            titleTr = "Ticari Marka Yağ/Gres Veri Sayfaları & Özel Makine Kılavuzları",
            versionOrRevision = "Çevrimdışı Paket Dışı",
            dataDate = "2024-01",
            scopeTr = "Markaya özel yağ katkı paketleri ve kesin üretici relubrikasyon tabloları çevrimdışı pakette yer almaz; üretici TDS belgesi esas alınmalıdır.",
            source = "Ticari Katalog Şeffaflık Bildirimi",
            disciplines = setOf(EngineeringDiscipline.MAINTENANCE_RELIABILITY),
            verificationStatus = StandardVerificationStatus.COMMERCIAL_CATALOG_UNAVAILABLE
        ),
        TechnicalStandardReference(
            id = "TS_500",
            organization = "TSE",
            standardNumber = "TS 500",
            titleTr = "Betonarme Yapıların Tasarım ve Yapım Kuralları",
            versionOrRevision = "TS 500:2000 (T1/T2)",
            dataDate = "2024-01",
            scopeTr = "Beton/çelik tasarım dayanımları (fcd, fctd, fyd), kiriş/kolon/döşeme ön boyutlandırma ve minimum donatı oranları.",
            source = "Türk Standardları Enstitüsü (TSE)",
            disciplines = setOf(EngineeringDiscipline.CIVIL_STRUCTURAL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "TBDY_2018",
            organization = "AFAD / Resmî Gazete",
            standardNumber = "TBDY 2018",
            titleTr = "Türkiye Bina Deprem Yönetmeliği",
            versionOrRevision = "TBDY 2018 (RG 18.03.2018 / 30364 — yürürlükteki güncel güncellemeler kontrol edilmelidir)",
            dataDate = "2024-01",
            scopeTr = "Kolon/kiriş minimum kesit boyutları (≥300 mm, b_w ≥250 mm), eksenel yük oranı (≤0.40) ve maksimum donatı oranı ön kontrolleri.",
            source = "AFAD – Türkiye Bina Deprem Yönetmeliği",
            disciplines = setOf(EngineeringDiscipline.CIVIL_STRUCTURAL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "EN_1990",
            organization = "TS / CEN",
            standardNumber = "TS EN 1990 (Eurocode 0)",
            titleTr = "Yapısal Tasarım Esasları ve Yük Kombinasyonları",
            versionOrRevision = "TS EN 1990:2002 + A1",
            dataDate = "2024-01",
            scopeTr = "ULS/SLS temel prensipleri, mesnet tepkisi, sehim sınır değerleri (L/250, L/300) ve güvenlik yaklaşımı.",
            source = "TSE / CEN Eurocode 0",
            disciplines = setOf(EngineeringDiscipline.CIVIL_STRUCTURAL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "TS_EN_1991",
            organization = "TS / CEN",
            standardNumber = "TS EN 1991-1-1 (Eurocode 1)",
            titleTr = "Yapılar Üzerindeki Etkiler – Yoğunluklar, Zatî ve Hareketli Yükler",
            versionOrRevision = "TS EN 1991-1-1:2007",
            dataDate = "2024-01",
            scopeTr = "Yayılı yük (q), tekil yük (P), betonarme zatî ağırlığı (25 kN/m³) ve metraj esasları.",
            source = "TSE / CEN Eurocode 1",
            disciplines = setOf(EngineeringDiscipline.CIVIL_STRUCTURAL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "EN_1992",
            organization = "TS / CEN",
            standardNumber = "TS EN 1992-1-1 (Eurocode 2)",
            titleTr = "Beton Yapıların Tasarımı – Genel Kurallar ve Binalar",
            versionOrRevision = "TS EN 1992-1-1:2009",
            dataDate = "2024-01",
            scopeTr = "Beton sınıfları (C20/25–C40/50), eğilme/basınç donatısı ve paspayı ön boyutlandırma referansları.",
            source = "TSE / CEN Eurocode 2",
            disciplines = setOf(EngineeringDiscipline.CIVIL_STRUCTURAL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "EN_1993",
            organization = "TS / CEN",
            standardNumber = "TS EN 1993-1-1 (Eurocode 3)",
            titleTr = "Çelik Yapıların Tasarımı – IPE / HEA / HEB / UPN Profiller & Burkulma",
            versionOrRevision = "TS EN 1993-1-1:2005 / EN 10365 / DIN 1025",
            dataDate = "2024-01",
            scopeTr = "Doğrulanmış standart profil kesit özellikleri (A, G, Iy, Wy, Iz, Wz), çekme/basınç gerilmesi, profil karşılaştırması ve Euler/EC3 burkulma kontrolü.",
            source = "TSE / CEN Eurocode 3 / EN 10365",
            disciplines = setOf(
                EngineeringDiscipline.CIVIL_STRUCTURAL,
                EngineeringDiscipline.MANUFACTURING_PRODUCTION
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "EN_1997",
            organization = "TS / CEN",
            standardNumber = "TS EN 1997-1 (Eurocode 7)",
            titleTr = "Geoteknik Tasarım – Bölüm 1: Genel Kurallar ve Temel Zemin Kontrolleri",
            versionOrRevision = "TS EN 1997-1:2008 + A1",
            dataDate = "2024-01",
            scopeTr = "Temel taban basıncı, taşıma gücü güvenlik oranı, eksantrisite sınırı (e ≤ L/6), yeraltı suyu ve saha zemin etüdü zorunlulukları.",
            source = "TSE / CEN Eurocode 7",
            disciplines = setOf(EngineeringDiscipline.CIVIL_STRUCTURAL),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "CIVIL_GEOTECH_DATA_GAP",
            organization = "Jeoteknik Saha Etüdü",
            standardNumber = "Saha Zemin Etüdü & Taşıma Gücü Verisi",
            titleTr = "Zemin Etüt Parametreleri Olmadan Kesin Temel Güvenliği Kilidi",
            versionOrRevision = "Proje Bazlı Zorunlu Girdi",
            dataDate = "2024-01",
            scopeTr = "Zemin emniyet gerilmesi (q_em), yatak katsayısı ve yeraltı suyu seviyesi saha zemin etüt raporuyla doğrulanmadan kesin taşıma gücü onayı verilmez.",
            source = "Jeoteknik Güvenlik Şeffaflık İlkesi",
            disciplines = setOf(EngineeringDiscipline.CIVIL_STRUCTURAL),
            verificationStatus = StandardVerificationStatus.COMMERCIAL_CATALOG_UNAVAILABLE
        ),
        // P8 Standartlar Kütüphanesi ASTM & Ortak Mühendislik Standart Referansları
        TechnicalStandardReference(
            id = "ASTM_A36",
            organization = "ASTM",
            standardNumber = "ASTM A36 / A36M",
            titleTr = "Karbonlu Yapı Çeliği Plaka, Profil ve Çubuk Standardı",
            versionOrRevision = "ASTM A36/A36M-19",
            dataDate = "2024-01",
            scopeTr = "Minimum 250 MPa (36 ksi) akma, 400–550 MPa çekme dayanımı ve kimyasal sınır referansları.",
            source = "ASTM International",
            disciplines = setOf(
                EngineeringDiscipline.CIVIL_STRUCTURAL,
                EngineeringDiscipline.MECHANICAL,
                EngineeringDiscipline.SHARED_ENGINEERING_TOOLS
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ASTM_A240",
            organization = "ASTM",
            standardNumber = "ASTM A240 / A240M",
            titleTr = "Krom ve Krom-Nikel Paslanmaz Çelik Sac ve Şeritler (304 / 316L)",
            versionOrRevision = "ASTM A240/A240M-23",
            dataDate = "2024-01",
            scopeTr = "Basınçlı kaplar ve genel mühendislik uygulamaları için ostenitik/ferritik paslanmaz çelik sac sınır değerleri.",
            source = "ASTM International",
            disciplines = setOf(
                EngineeringDiscipline.MANUFACTURING_PRODUCTION,
                EngineeringDiscipline.SHARED_ENGINEERING_TOOLS
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ASTM_B209",
            organization = "ASTM",
            standardNumber = "ASTM B209 / EN 485",
            titleTr = "Alüminyum ve Alüminyum Alaşımı Sac ve Levhalar (6061-T6 / 7075-T6)",
            versionOrRevision = "ASTM B209-14 / EN 485-2",
            dataDate = "2024-01",
            scopeTr = "Alüminyum alaşım temper durumları (O, T4, T6) ve mekanik dayanım referansları.",
            source = "ASTM International / CEN",
            disciplines = setOf(
                EngineeringDiscipline.MANUFACTURING_PRODUCTION,
                EngineeringDiscipline.MECHANICAL,
                EngineeringDiscipline.SHARED_ENGINEERING_TOOLS
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ASTM_E8",
            organization = "ASTM",
            standardNumber = "ASTM E8 / ISO 6892-1",
            titleTr = "Metalik Malzemelerin Çekme Deneyi Metotları",
            versionOrRevision = "ASTM E8/E8M-22 / ISO 6892-1:2019",
            dataDate = "2024-01",
            scopeTr = "Akma dayanımı (Rp0.2), çekme dayanımı (Rm), kopma uzaması ve E modülü deney esasları.",
            source = "ASTM International / ISO",
            disciplines = setOf(
                EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
                EngineeringDiscipline.MECHANICAL,
                EngineeringDiscipline.CIVIL_STRUCTURAL
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ASTM_D638",
            organization = "ASTM",
            standardNumber = "ASTM D638 / ISO 527-1",
            titleTr = "Plastiklerin ve Teknik Polimerlerin Çekme Özellikleri Test Metodu",
            versionOrRevision = "ASTM D638-22 / ISO 527-1:2019",
            dataDate = "2024-01",
            scopeTr = "Termoplastik ve polimer malzemelerde çekme gerilmesi, elastisite modülü ve uzama ölçüm esasları.",
            source = "ASTM International / ISO",
            disciplines = setOf(EngineeringDiscipline.SHARED_ENGINEERING_TOOLS),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "ISO_898_1",
            organization = "ISO / DIN / TS",
            standardNumber = "ISO 898-1 / TS EN ISO 898-1",
            titleTr = "Karbon Çeliği ve Alaşımlı Çelik Bağlantı Elemanları – Cıvata Kalite Sınıfları (8.8, 10.9, 12.9)",
            versionOrRevision = "ISO 898-1:2013",
            dataDate = "2024-01",
            scopeTr = "Cıvata kalite sınıfları için nominal çekme ve akma dayanımı referansları.",
            source = "ISO / TSE",
            disciplines = setOf(
                EngineeringDiscipline.MECHANICAL,
                EngineeringDiscipline.CIVIL_STRUCTURAL,
                EngineeringDiscipline.SHARED_ENGINEERING_TOOLS
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "DIN_EN_1561",
            organization = "DIN / EN",
            standardNumber = "DIN EN 1561",
            titleTr = "Döküm Malzemeleri – Lamel Grafitli Kır Dökme Demirler (EN-GJL-200 / 250)",
            versionOrRevision = "DIN EN 1561:2012",
            dataDate = "2024-01",
            scopeTr = "Kır dökme demir sınıfları, çekme dayanımı ve titreşim sönümleme özellikleri referansı.",
            source = "Deutsches Institut für Normung / CEN",
            disciplines = setOf(
                EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
                EngineeringDiscipline.MECHANICAL
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        ),
        TechnicalStandardReference(
            id = "TS_EN_ISO_12100",
            organization = "TS / EN / ISO",
            standardNumber = "TS EN ISO 12100",
            titleTr = "Makinalarda Güvenlik – Tasarım İçin Genel Prensipler, Risk Değerlendirmesi ve Risk Azaltma",
            versionOrRevision = "TS EN ISO 12100:2011",
            dataDate = "2024-01",
            scopeTr = "Mühendislik tasarımında emniyet katsayısı ve tehlike önleme temel ilkeleri.",
            source = "TSE / CEN / ISO",
            disciplines = setOf(
                EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
                EngineeringDiscipline.AUTOMATION_CONTROL,
                EngineeringDiscipline.MANUFACTURING_PRODUCTION
            ),
            verificationStatus = StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE
        )
    )

    fun resolveBodies(ref: TechnicalStandardReference): Set<StandardBody> {
        val combined = "${ref.organization} ${ref.standardNumber}".uppercase()
        val bodies = mutableSetOf<StandardBody>()
        if ("ISO" in combined) bodies.add(StandardBody.ISO)
        if ("DIN" in combined) bodies.add(StandardBody.DIN)
        if (Regex("""\bEN\b|EUROCODE""").containsMatchIn(combined)) bodies.add(StandardBody.EN)
        if (Regex("""\bTS\b|TSE""").containsMatchIn(combined)) bodies.add(StandardBody.TS)
        if ("IEC" in combined) bodies.add(StandardBody.IEC)
        if ("ASTM" in combined) bodies.add(StandardBody.ASTM)
        if (bodies.isEmpty()) bodies.add(StandardBody.OTHER)
        return bodies
    }

    fun standardsByBody(body: StandardBody): List<TechnicalStandardReference> =
        references.filter { body in resolveBodies(it) }

    fun filterStandards(
        query: String = "",
        discipline: EngineeringDiscipline? = null,
        body: StandardBody? = null
    ): List<TechnicalStandardReference> {
        val q = query.trim().lowercase()
        return references.filter { ref ->
            val matchesDisc = discipline == null || discipline in ref.disciplines
            val matchesBody = body == null || body in resolveBodies(ref)
            val matchesQuery = q.isEmpty() ||
                ref.standardNumber.lowercase().contains(q) ||
                ref.titleTr.lowercase().contains(q) ||
                ref.organization.lowercase().contains(q) ||
                ref.scopeTr.lowercase().contains(q) ||
                ref.source.lowercase().contains(q)
            matchesDisc && matchesBody && matchesQuery
        }
    }

    fun findById(id: String): TechnicalStandardReference? =
        references.firstOrNull { it.id == id }

    fun findForDiscipline(discipline: EngineeringDiscipline): List<TechnicalStandardReference> =
        references.filter { discipline in it.disciplines }

    /**
     * Eksik ticari katalog veya tablo verisi istendiğinde uydurma sayı döndürmek yerine
     * şeffaf ve standart uyumlu uyarı döndürür.
     */
    fun buildMissingCatalogDataNotice(catalogScopeTr: String): String {
        return "Veri Eksik: '$catalogScopeTr' için doğrulanmış üretici/standart tablo verisi henüz platforma yüklenmemiştir. Uydurma değer üretilmedi."
    }
}
