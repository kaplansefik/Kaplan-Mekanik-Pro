package com.example.data.model

data class GdtCharacteristic(
    val id: String,
    val nameTr: String,
    val nameEn: String,
    val category: GdtCategory,
    val symbolChar: String,
    val datumRequired: Boolean,
    val shortSummary: String,
    val technicalDescription: String,
    val toleranceZone: String,
    val measurementMethod: String,
    val practicalExample: String
)

enum class GdtCategory(val titleTr: String) {
    FORM("Form Toleransları"),
    ORIENTATION("Yön / Oryantasyon"),
    LOCATION("Konum Toleransları"),
    RUNOUT("Salgı Toleransları")
}

object GdtRepository {
    val items = listOf(
        GdtCharacteristic(
            id = "flatness",
            nameTr = "Düzlemsellik",
            nameEn = "Flatness",
            category = GdtCategory.FORM,
            symbolChar = "⏥",
            datumRequired = false,
            shortSummary = "Yüzeyin tüm noktalarının iki paralel düzlem arasında bulunması koşuludur.",
            technicalDescription = "Bir yüzeyin nominal düzlemden sapmasını sınırlar. Yüzeydeki her noktanın belirtilen 't' mesafesi kadar ayrılmış iki teorik paralel düzlem arasında yer almasını garanti eder.",
            toleranceZone = "Tolerans değeri 't' mesafesi kadar ayrılmış iki paralel düzlem arasındaki 3B bölge.",
            measurementMethod = "Pleyt üzerinde komparatör saati ile tarama, hassas kılcal mastar ve sentil çakısı veya 3B Koordinat Ölçüm Cihazı (CMM) ile yüzey taraması.",
            practicalExample = "Silindir kapağı veya hidrolik valf bloklarının sızdırmazlık yüzeyleri (örneğin ⏥ 0.02 mm)."
        ),
        GdtCharacteristic(
            id = "straightness",
            nameTr = "Doğrusallık",
            nameEn = "Straightness",
            category = GdtCategory.FORM,
            symbolChar = "―",
            datumRequired = false,
            shortSummary = "Bir çizginin veya mil ekseninin kusursuz bir doğru üzerinde kalması şartıdır.",
            technicalDescription = "Bir yüzey elemanının veya bir silindirin türetilmiş medyan hattının (ekseninin) doğru hat üzerinde kalma sınırıdır. Çap sembolü (Ø) ile birlikte verilirse tolerans bölgesi bir silindirdir.",
            toleranceZone = "Yüzeyde: 't' mesafesinde iki paralel doğru; Eksende (Øt): t çapında silindirik hacim.",
            measurementMethod = "Hassas pleyt ve cetvel, optik profiler veya CMM ile eksen boyunca çok noktalı temas.",
            practicalExample = "Hidrolik silindir piston mili, lineer ray kılavuz mili veya uzun transmisyon milleri."
        ),
        GdtCharacteristic(
            id = "circularity",
            nameTr = "Dairesellik (Yuvarlaklık)",
            nameEn = "Circularity / Roundness",
            category = GdtCategory.FORM,
            symbolChar = "○",
            datumRequired = false,
            shortSummary = "Eksene dik herhangi bir kesitteki çevrenin iki eşmerkezli daire arasında kalmasıdır.",
            technicalDescription = "Bir silindir, koni veya kürenin eksene dik herhangi bir düzlemdeki kesit profilinin dairesel formdan sapma toleransıdır.",
            toleranceZone = "Radyal farkı 't' olan iki eşmerkezli daire arasındaki 2B halka bölgesi.",
            measurementMethod = "Hassas yuvarlaklık ölçüm cihazı (Talyrond), V-yatak üzerinde mikrometre veya CMM.",
            practicalExample = "Rulman yuvaları, krank mili yatak muyluları, hassas enjektör iğneleri."
        ),
        GdtCharacteristic(
            id = "cylindricity",
            nameTr = "Silindiriklik",
            nameEn = "Cylindricity",
            category = GdtCategory.FORM,
            symbolChar = "⌭",
            datumRequired = false,
            shortSummary = "Tüm silindirik yüzeyin eş eksenli iki silindir arasında bulunması koşuludur.",
            technicalDescription = "Aynı anda dairesellik, doğrusallık ve koniklik/fıçılaşma hatalarını denetler. 3 boyutlu tam silindir yüzeyinin tamamını sınırlar.",
            toleranceZone = "Yarıçap farkı 't' olan iki koaksiyel silindir arasındaki 3B hacim.",
            measurementMethod = "3B CMM veya özel dairesellik-silindiriklik ölçüm tezgahı.",
            practicalExample = "Motor piston gömleği, hidrolik silindir borusu iç çapı."
        ),
        GdtCharacteristic(
            id = "parallelism",
            nameTr = "Paralellik",
            nameEn = "Parallelism",
            category = GdtCategory.ORIENTATION,
            symbolChar = "∥",
            datumRequired = true,
            shortSummary = "Bir yüzey veya eksenin, referans bir datuma tam paralel kalması şartıdır.",
            technicalDescription = "Belirtilen yüzey veya eksenin, referans alınan Datum düzlemine/eksenine paralel ve tolerans değeri kadar ayrılmış iki düzlem/silindir arasında yer almasıdır.",
            toleranceZone = "Datum düzlemine paralel ve 't' mesafeli iki düzlem; veya eksen için 'Øt' silindiri.",
            measurementMethod = "Datum yüzeyi pleyte oturtulur, üst yüzey komparatör saati ile taranarak salgı okunur.",
            practicalExample = "Kalıp üst ve alt plakaları, redüktör gövdesi montaj flanşları."
        ),
        GdtCharacteristic(
            id = "perpendicularity",
            nameTr = "Diklik",
            nameEn = "Perpendicularity",
            category = GdtCategory.ORIENTATION,
            symbolChar = "⊥",
            datumRequired = true,
            shortSummary = "Bir yüzey, eksen veya doğrunun referans datuma tam 90° dik olma toleransıdır.",
            technicalDescription = "Bir elemanın referans düzleme veya eksene teorik 90° dik açıdan sapmasını sınırlar.",
            toleranceZone = "Datuma tam 90° dik olan iki paralel düzlem veya eksen için dik silindirik bölge.",
            measurementMethod = "Hassas gönye pleytine dayama ve komparatör saati veya dikey CMM ölçümü.",
            practicalExample = "Mil omzuna oturan rulman dayama yüzeyi, kolon delikleri flanş dikliği."
        ),
        GdtCharacteristic(
            id = "angularity",
            nameTr = "Açısallık",
            nameEn = "Angularity",
            category = GdtCategory.ORIENTATION,
            symbolChar = "∠",
            datumRequired = true,
            shortSummary = "Bir yüzeyin datuma göre belirli bir temel açıda (örn. 30°, 45°, 60°) bulunmasıdır.",
            technicalDescription = "90° dışındaki herhangi bir teorik temel açıda (Basic Angle) konumlanan yüzey veya eksenin oryantasyon toleransıdır.",
            toleranceZone = "Datuma teorik temel açıda yerleştirilmiş ve 't' mesafeli iki paralel düzlem.",
            measurementMethod = "Sinüs pleyti ve komparatör saati, açıölçer mastar veya CMM.",
            practicalExample = "Kırlangıç kuyruğu kızaklar, konik kavrama yüzeyleri, pahlı valf yuvaları."
        ),
        GdtCharacteristic(
            id = "position",
            nameTr = "Konum Toleransı",
            nameEn = "Position / True Position",
            category = GdtCategory.LOCATION,
            symbolChar = "⌖",
            datumRequired = true,
            shortSummary = "Bir deliğin, pimin veya kanalın teorik tam koordinat merkezinden sapma sınırıdır.",
            technicalDescription = "Tasarımcının belirlediği teorik temel ölçülere (kutu içindeki koordinatlara) göre deliğin veya unsurun merkez ekseninin izin verilen sapma bölgesidir.",
            toleranceZone = "Teorik merkez ekseninde 'Øt' çapında silindirik tolerans bölgesi (MMC / LMC bonus tolerans uygulanabilir).",
            measurementMethod = "CMM ile X/Y/Z delik koordinat ölçümü veya 'Go / No-Go' geçmez mastarları.",
            practicalExample = "Cıvata delik dizileri, flanş bağlantı delikleri, kama kanalları."
        ),
        GdtCharacteristic(
            id = "concentricity",
            nameTr = "Eş Merkezlilik",
            nameEn = "Concentricity",
            category = GdtCategory.LOCATION,
            symbolChar = "◎",
            datumRequired = true,
            shortSummary = "İki veya daha fazla silindirik formun merkez noktalarının ortak eksende çakışmasıdır.",
            technicalDescription = "Tüm zıt nokta çiftlerinin orta noktalarından oluşan medyan eksenin, datum ekseni etrafındaki silindirik hacim içinde kalması durumudur.",
            toleranceZone = "Datum ekseni ile eş eksenli 'Øt' çapında silindirik hacim.",
            measurementMethod = "CMM ile zıt nokta çiftlerinin analizi (yüksek hassasiyet gerektirir).",
            practicalExample = "Kademeli transmisyon milleri, dişli çark göbekleri, rulman yuvaları."
        ),
        GdtCharacteristic(
            id = "symmetry",
            nameTr = "Simetri",
            nameEn = "Symmetry",
            category = GdtCategory.LOCATION,
            symbolChar = "⌯",
            datumRequired = true,
            shortSummary = "Bir unsurun medyan düzleminin, referans datum düzlemine göre simetrik kalmasıdır.",
            technicalDescription = "Unsurun karşılıklı yüzeylerinin orta noktalarından oluşan orta düzlemin, datum düzlemi ile çakışma toleransıdır.",
            toleranceZone = "Datum eksenine/düzlemine simetrik 't' genişliğinde iki paralel düzlem.",
            measurementMethod = "Komparatör saati ile parçayı 180° çevirerek fark okuma veya CMM taraması.",
            practicalExample = "Miller üzerindeki kama kanalları, t-kanallı freze tablaları."
        ),
        GdtCharacteristic(
            id = "circular_runout",
            nameTr = "Dairesel Salgı",
            nameEn = "Circular Runout",
            category = GdtCategory.RUNOUT,
            symbolChar = "↗",
            datumRequired = true,
            shortSummary = "Parça datum ekseninde 360° dönerken komparatör saatinin gösterdiği maksimum sapmadır.",
            technicalDescription = "Parçanın datum ekseni etrafında tam bir devir (360°) dönmesi sırasında, sabit bir ölçüm noktasında radyal veya eksenel form ve konum bileşik hatasıdır.",
            toleranceZone = "Dönme eksenine dik düzlemde 't' radyal genişliğinde dairesel bant.",
            measurementMethod = "Parça punta arasına veya V-yatağa alınır, komparatör ibresi değdirilir ve parça elle 1 tur çevrilir.",
            practicalExample = "Fren diski yüzeyi, kayış kasnağı flanşı, mil omuzları."
        ),
        GdtCharacteristic(
            id = "total_runout",
            nameTr = "Toplam Salgı",
            nameEn = "Total Runout",
            category = GdtCategory.RUNOUT,
            symbolChar = "⇗",
            datumRequired = true,
            shortSummary = "Parça dönerken komparatör tüm yüzey boyunca boydan boya kaydırıldığındaki toplam ibre farkıdır.",
            technicalDescription = "Parça datum etrafında dönerken komparatör sensörü boyuna hareket ettirilir. Hem dairesellik, doğrusallık, eşmerkezlilik hem de koniklik hatalarını aynı anda denetler.",
            toleranceZone = "Datum ekseni etrafında 't' radyal kalınlığında iki silindirik zarf arasındaki 3B bölge.",
            measurementMethod = "Punta arasında döndürülürken gösterge komparatör boydan boya eksenel olarak hareket ettirilir.",
            practicalExample = "Türbin milleri, yüksek devirli takım tezgahı fener milleri, elektrik motor rotorları."
        )
    )
}
