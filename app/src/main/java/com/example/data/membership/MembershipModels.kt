package com.example.data.membership

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val emailVerified: Boolean = false,
    val displayName: String = "",
    val profession: String = "",
    val company: String = "",
    val membershipTier: String = MEMBERSHIP_TIER_FREE_ALL_ACCESS,
    val accountStatus: String = ACCOUNT_STATUS_ACTIVE,
    val role: String = ROLE_MEMBER,
    val calculationCount: Long = 0L,
    val aiUsageCount: Long = 0L,
    val deletionRequested: Boolean = false,
    val deletionReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val lastLoginAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isSuspended: Boolean
        get() = accountStatus == ACCOUNT_STATUS_SUSPENDED

    val isActive: Boolean
        get() = accountStatus == ACCOUNT_STATUS_ACTIVE

    companion object {
        const val MEMBERSHIP_TIER_FREE_ALL_ACCESS = "FREE_ALL_ACCESS"
        const val ACCOUNT_STATUS_ACTIVE = "active"
        const val ACCOUNT_STATUS_SUSPENDED = "suspended"
        const val ROLE_MEMBER = "member"
        const val ROLE_ADMIN = "admin"
    }
}

@IgnoreExtraProperties
data class AiUsageLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val feature: String = FEATURE_CHAT,
    val status: String = STATUS_SUCCESS,
    val latencyMs: Long = 0L,
    val summary: String = "",
    val errorMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    companion object {
        const val FEATURE_CHAT = "chat"
        const val FEATURE_PART_RECOGNITION = "part_recognition"
        const val FEATURE_PDF_ANALYSIS = "pdf_analysis"
        const val FEATURE_DRAWING_ANALYSIS = "drawing_analysis"

        const val STATUS_SUCCESS = "success"
        const val STATUS_ERROR = "error"
        const val STATUS_CAPACITY_NOTICE = "capacity_notice"
    }
}

@IgnoreExtraProperties
data class SystemErrorLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val module: String = "",
    val errorCode: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class AiCapacityConfig(
    @DocumentId val id: String = DOC_AI_CAPACITY,
    val providerName: String = "Gemini (Firebase AI Logic)",
    val aiServiceEnabled: Boolean = true,
    val dailySoftLimitInfo: String = "Sağlayıcı API günlük ve dakikalık kullanım kotalarına tabidir.",
    val monthlyCapacityNote: String = "KAPLAN AI tüm aktif üyelere ücretsiz açıktır; sağlayıcı kapasitesi ortak havuzdur.",
    val providerStatusNote: String = "Servis aktif. Yoğunluk dönemlerinde sağlayıcı kaynaklı hız sınırı uygulanabilir.",
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val DOC_AI_CAPACITY = "ai_capacity"
    }
}

object AdminAccessConfig {
    const val BOOTSTRAP_ADMIN_EMAIL = "kaplansefik468@gmail.com"

    fun isBootstrapAdmin(email: String?, isEmailVerified: Boolean): Boolean {
        return !email.isNullOrBlank() &&
            isEmailVerified &&
            email.trim().equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
    }
}

data class EngineeringModuleAccessInfo(
    val key: String,
    val title: String,
    val offlineSupported: Boolean,
    val isFreeUnlocked: Boolean = true
)

object FreeAccessRegistry {
    val allModules: List<EngineeringModuleAccessInfo> = listOf(
        EngineeringModuleAccessInfo("gear", "Dişli Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("reducer", "Redüktör Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("bearing", "Rulman Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("bearing_catalog", "Rulman Kataloğu", offlineSupported = true),
        EngineeringModuleAccessInfo("seal_catalog", "Keçe Kataloğu", offlineSupported = true),
        EngineeringModuleAccessInfo("mechanics", "Mil ve Şaft Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("keyway", "Kama ve Mil Bağlantıları", offlineSupported = true),
        EngineeringModuleAccessInfo("pulley_belt", "Kasnak ve Kayış Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("pump", "Pompa Hesaplamaları", offlineSupported = true),
        EngineeringModuleAccessInfo("pipe", "Boru & Basınç Kaybı", offlineSupported = true),
        EngineeringModuleAccessInfo("cylinder", "Piston ve Silindir", offlineSupported = true),
        EngineeringModuleAccessInfo("accumulator", "Akümülatör", offlineSupported = true),
        EngineeringModuleAccessInfo("hyd_valve_orifice_sizing", "Oransal Valf (Kv/Cv) & Pnömatik Hava Tüketimi", offlineSupported = true),
        EngineeringModuleAccessInfo("motor", "Motor ve Enerji Hesaplamaları", offlineSupported = true),
        EngineeringModuleAccessInfo("elec_fundamentals", "Elektriksel Temel Hesaplamalar", offlineSupported = true),
        EngineeringModuleAccessInfo("elec_cable_sizing", "Kablo Kesiti Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("elec_voltage_drop", "Gerilim Düşümü Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("elec_motor", "Elektrik Motoru Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("elec_three_phase", "Üç Fazlı Sistem Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("elec_transformer", "Transformatör Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("elec_breaker_selection", "Sigorta ve Şalter Seçimi", offlineSupported = true),
        EngineeringModuleAccessInfo("elec_power_factor", "Güç Faktörü ve Kompanzasyon", offlineSupported = true),
        EngineeringModuleAccessInfo("elec_power_energy", "Elektriksel Güç ve Enerji Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("elec_resistor_circuit", "Direnç ve Devre Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("auto_plc_io", "PLC Giriş / Çıkış Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("auto_4_20_ma", "4-20 mA Sinyal Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("auto_0_10_v", "0-10 V Sinyal Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("auto_pid_control", "PID Kontrol Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("auto_sensor_scaling", "Sensör Ölçeklendirme", offlineSupported = true),
        EngineeringModuleAccessInfo("auto_motor_drive", "Motor Sürücü (VFD) Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("auto_encoder_rpm", "Encoder ve Devir Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("auto_relay_contactor", "Röle ve Kontaktör Seçim Yardımcısı", offlineSupported = true),
        EngineeringModuleAccessInfo("auto_industrial_comm", "Endüstriyel Haberleşme Araçları", offlineSupported = true),
        EngineeringModuleAccessInfo("auto_timing", "Otomasyon Zamanlama Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("mfg_machining_cutting", "CNC ve Talaşlı İmalat Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("mfg_cutting_tools", "Kesici Takım ve Takım Seçimi", offlineSupported = true),
        EngineeringModuleAccessInfo("mfg_sheet_bending", "Sac İşleme ve Büküm Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("mfg_welding_strength", "Kaynak Mühendisliği", offlineSupported = true),
        EngineeringModuleAccessInfo("mfg_production_cost", "Üretim ve Maliyet Hesaplama", offlineSupported = true),
        EngineeringModuleAccessInfo("maint_oee_mtbf", "Güvenilirlik (MTBF/MTTR/Weibull) & OEE", offlineSupported = true),
        EngineeringModuleAccessInfo("maint_vibration_iso10816", "Kestirimci Bakım (Titreşim, FFT, Rulman Arıza Frekansları)", offlineSupported = true),
        EngineeringModuleAccessInfo("maint_lubrication_equipment", "Yağlama Hesaplama & Ekipman Takibi", offlineSupported = true),
        EngineeringModuleAccessInfo("maint_planning_calendar", "Periyodik Bakım Planlama & Kontrol Listeleri", offlineSupported = true),
        EngineeringModuleAccessInfo("maint_reports_workorders", "Bakım Raporları ve İş Emirleri", offlineSupported = true),
        EngineeringModuleAccessInfo("civil_beam_column_statics", "Statik ve Mukavemet Hesaplamaları", offlineSupported = true),
        EngineeringModuleAccessInfo("civil_concrete_rebar", "Betonarme Hesaplamaları", offlineSupported = true),
        EngineeringModuleAccessInfo("civil_steel_profile", "Çelik Konstrüksiyon & Profil Kataloğu", offlineSupported = true),
        EngineeringModuleAccessInfo("civil_foundation_soil", "Temel ve Zemin Hesaplamaları", offlineSupported = true),
        EngineeringModuleAccessInfo("civil_materials_quantity", "Yapı Malzemesi ve Metraj", offlineSupported = true),
        EngineeringModuleAccessInfo("tolerance", "ISO 286 Tolerans & Geçme Hesaplayıcı", offlineSupported = true),
        EngineeringModuleAccessInfo("gdt", "Teknik Çizim & GD&T Araçları", offlineSupported = true),
        EngineeringModuleAccessInfo("materials", "Malzeme ve Standartlar", offlineSupported = true),
        EngineeringModuleAccessInfo("shared_technical_calcs", "Ortak Teknik Hesaplamalar", offlineSupported = true),
        EngineeringModuleAccessInfo("diagrams", "Teknik Diyagramlar", offlineSupported = true),
        EngineeringModuleAccessInfo("unit_converter", "Birim Dönüşümleri", offlineSupported = true),
        EngineeringModuleAccessInfo("heat", "Sıcaklık ve Isı", offlineSupported = true),
        EngineeringModuleAccessInfo("history", "Raporlar ve Hesaplama Geçmişi", offlineSupported = true),
        EngineeringModuleAccessInfo("favorites", "Favoriler", offlineSupported = true),
        EngineeringModuleAccessInfo("notes", "Not Defterim", offlineSupported = true),
        EngineeringModuleAccessInfo("shared_formula_audit_pack", "Proje Klasörleri & Çoklu Rapor Birleştirme", offlineSupported = true),
        EngineeringModuleAccessInfo("pdf_export", "PDF Rapor Oluşturma ve Dışa Aktarma", offlineSupported = true),
        EngineeringModuleAccessInfo("assistant", "KAPLAN AI Mühendislik Asistanı", offlineSupported = false),
        EngineeringModuleAccessInfo("part_recognition", "Fotoğraftan Mekanik Parça Tanıma", offlineSupported = false),
        EngineeringModuleAccessInfo("pdf_drawing_ai", "Teknik PDF ve Çizim Analizi", offlineSupported = false),
        EngineeringModuleAccessInfo("ai_engine_verification_bridge", "Çok Disiplinli AI & Hesap Motoru Köprüsü", offlineSupported = false)
    )

    val aiHubModules: List<EngineeringModuleAccessInfo>
        get() = allModules.filter { !it.offlineSupported }

    fun findByKey(key: String): EngineeringModuleAccessInfo? =
        allModules.firstOrNull { it.key == key }

    fun resolveAccessBadge(
        moduleKey: String,
        isSuspended: Boolean,
        aiServiceEnabled: Boolean
    ): String {
        val mod = findByKey(moduleKey) ?: return "ÜCRETSİZ"
        if (mod.offlineSupported) return "ÜCRETSİZ"
        return when {
            isSuspended -> "ASKIDA"
            !aiServiceEnabled -> "BAKIMDA"
            else -> "ÜCRETSİZ"
        }
    }

    /**
     * P1 Kuralı: Hiçbir mevcut veya gelecek mühendislik modülü ücretli duvar arkasında kilitlenmez.
     */
    fun isAnyFeaturePaywalled(): Boolean = false

    fun isModuleFreeForMember(moduleKey: String): Boolean =
        findByKey(moduleKey)?.isFreeUnlocked ?: true
}
