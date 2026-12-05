package com.example.data.membership

import android.content.Context

data class LocalProfileExtras(
    val username: String = "",
    val phone: String = "",
    val photoUri: String = "",
    val avatarIndex: Int = 0,
    val twoFaEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val faceUnlockEnabled: Boolean = false
)

class ProfilePreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun key(uid: String?, field: String): String {
        val scope = uid?.takeIf { it.isNotBlank() } ?: "guest"
        return "${scope}_$field"
    }

    fun load(uid: String?, defaultHasFingerprint: Boolean = false): LocalProfileExtras {
        return LocalProfileExtras(
            username = prefs.getString(key(uid, "username"), "").orEmpty(),
            phone = prefs.getString(key(uid, "phone"), "").orEmpty(),
            photoUri = prefs.getString(key(uid, "photo_uri"), "").orEmpty(),
            avatarIndex = prefs.getInt(key(uid, "avatar_index"), 0),
            twoFaEnabled = prefs.getBoolean(key(uid, "two_fa"), false),
            biometricEnabled = prefs.getBoolean(key(uid, "biometric"), defaultHasFingerprint),
            faceUnlockEnabled = prefs.getBoolean(key(uid, "face_unlock"), false)
        )
    }

    fun saveProfileExtras(uid: String?, username: String, phone: String) {
        prefs.edit()
            .putString(key(uid, "username"), username.trim().removePrefix("@").take(40))
            .putString(key(uid, "phone"), phone.trim().take(32))
            .apply()
    }

    fun savePhoto(uid: String?, photoUri: String, avatarIndex: Int) {
        prefs.edit()
            .putString(key(uid, "photo_uri"), photoUri.trim())
            .putInt(key(uid, "avatar_index"), avatarIndex.coerceIn(0, 3))
            .apply()
    }

    fun saveSecurityToggles(
        uid: String?,
        twoFaEnabled: Boolean,
        biometricEnabled: Boolean,
        faceUnlockEnabled: Boolean
    ) {
        prefs.edit()
            .putBoolean(key(uid, "two_fa"), twoFaEnabled)
            .putBoolean(key(uid, "biometric"), biometricEnabled)
            .putBoolean(key(uid, "face_unlock"), faceUnlockEnabled)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "kaplan_profile_extras"
    }
}
