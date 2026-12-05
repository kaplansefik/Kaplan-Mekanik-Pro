package com.example.data.membership

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MembershipRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = Firebase.auth
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Kullanıcı oturumu bulunamadı. Lütfen Google ile giriş yapın.")
    }

    suspend fun ensureOrSyncUserProfile(
        firebaseUser: FirebaseUser? = auth.currentUser,
        defaultProfession: String = "",
        defaultCompany: String = ""
    ): Result<UserProfile> {
        val user = firebaseUser ?: return Result.failure(
            IllegalStateException("Kullanıcı oturumu bulunamadı.")
        )
        val uid = user.uid
        val docRef = db.collection(USERS_COLLECTION).document(uid)
        val rawEmail = (user.email ?: "").trim().take(254)
        val rawDisplayName = (user.displayName ?: "").trim().ifBlank {
            rawEmail.substringBefore("@").ifBlank { "KAPLAN Üyesi" }
        }.take(80)

        return try {
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "email" to rawEmail,
                    "emailVerified" to user.isEmailVerified,
                    "displayName" to rawDisplayName,
                    "membershipTier" to UserProfile.MEMBERSHIP_TIER_FREE_ALL_ACCESS,
                    "accountStatus" to UserProfile.ACCOUNT_STATUS_ACTIVE,
                    "role" to UserProfile.ROLE_MEMBER,
                    "calculationCount" to 0L,
                    "aiUsageCount" to 0L,
                    "deletionRequested" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val cleanProfession = defaultProfession.trim().take(80)
                val cleanCompany = defaultCompany.trim().take(100)
                if (cleanProfession.isNotEmpty()) {
                    payload["profession"] = cleanProfession
                }
                if (cleanCompany.isNotEmpty()) {
                    payload["company"] = cleanCompany
                }
                docRef.set(payload).await()
            } else {
                val updates = hashMapOf<String, Any>(
                    "emailVerified" to user.isEmailVerified,
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val existingName = snapshot.getString("displayName").orEmpty()
                if (existingName.isBlank() || (existingName == "KAPLAN Üyesi" && rawDisplayName != "KAPLAN Üyesi")) {
                    updates["displayName"] = rawDisplayName
                }
                docRef.update(updates).await()
            }

            val updatedSnap = docRef.get().await()
            val profile = updatedSnap.toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfile(
                id = uid,
                userId = uid,
                email = rawEmail,
                emailVerified = user.isEmailVerified,
                displayName = rawDisplayName
            )
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val currentUid = requireUserId()
        require(currentUid == userId) { "Yetkisiz profil erişimi." }
        val docRef = db.collection(USERS_COLLECTION).document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path, auth)
                    }
                    throw error
                }
        )
    }

    suspend fun getUserProfile(userId: String): Result<UserProfile?> {
        return try {
            requireUserId()
            val docRef = db.collection(USERS_COLLECTION).document(userId)
            val snap = docRef.get().await()
            val profile = if (snap.exists()) {
                snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else null
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "$USERS_COLLECTION/$userId", auth)
            Result.failure(e)
        }
    }

    suspend fun updateProfileDetails(
        displayName: String,
        profession: String,
        company: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanName = displayName.trim().take(80)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Ad soyad alanı boş bırakılamaz."))
        }
        val docRef = db.collection(USERS_COLLECTION).document(uid)
        return try {
            docRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "profession" to profession.trim().take(80),
                    "company" to company.trim().take(100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun requestAccountDeletion(reason: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection(USERS_COLLECTION).document(uid)
        return try {
            docRef.update(
                mapOf(
                    "deletionRequested" to true,
                    "deletionReason" to reason.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun cancelAccountDeletionRequest(): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection(USERS_COLLECTION).document(uid)
        return try {
            docRef.update(
                mapOf(
                    "deletionRequested" to false,
                    "deletionReason" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun incrementCalculationCountIfSignedIn(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val docRef = db.collection(USERS_COLLECTION).document(uid)
        return try {
            docRef.update(
                mapOf(
                    "calculationCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun logAiUsage(
        feature: String,
        status: String,
        latencyMs: Long,
        summary: String,
        errorMessage: String? = null
    ): Result<String> {
        val user = auth.currentUser ?: return Result.failure(
            IllegalStateException("Kullanıcı oturumu bulunamadı.")
        )
        val uid = user.uid
        val docId = UUID.randomUUID().toString()
        val logRef = db.collection(AI_USAGE_LOGS_COLLECTION).document(docId)
        val cleanSummary = summary.trim().take(300)
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "userEmail" to (user.email ?: "").trim().take(254),
            "feature" to feature,
            "status" to status,
            "latencyMs" to latencyMs.coerceIn(0L, 600_000L),
            "summary" to cleanSummary,
            "createdAt" to FieldValue.serverTimestamp()
        )
        val cleanError = errorMessage?.trim()?.take(500)
        if (!cleanError.isNullOrEmpty()) {
            payload["errorMessage"] = cleanError
        }

        return try {
            logRef.set(payload).await()
            val userRef = db.collection(USERS_COLLECTION).document(uid)
            runCatching {
                userRef.update(
                    mapOf(
                        "aiUsageCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, logRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun logSystemError(
        module: String,
        errorCode: String,
        message: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(
            IllegalStateException("Kullanıcı oturumu bulunamadı.")
        )
        val docId = UUID.randomUUID().toString()
        val docRef = db.collection(SYSTEM_ERROR_LOGS_COLLECTION).document(docId)
        val payload = mapOf(
            "userId" to uid,
            "module" to module.trim().ifBlank { "app" }.take(60),
            "errorCode" to errorCode.trim().ifBlank { "UNKNOWN" }.take(60),
            "message" to message.trim().ifBlank { "Bilinmeyen hata" }.take(500),
            "createdAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path, auth)
            Result.failure(e)
        }
    }

    fun observeOwnAiUsageLogs(userId: String, limit: Long = 20L): Flow<List<AiUsageLog>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Başka bir kullanıcının logları görüntülenemez." }
        val query = db.collection(AI_USAGE_LOGS_COLLECTION)
            .whereEqualTo("userId", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AiUsageLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, AI_USAGE_LOGS_COLLECTION, auth)
                    }
                    throw error
                }
        )
    }

    fun observeAiCapacityConfig(): Flow<AiCapacityConfig> = flow {
        requireUserId()
        val docRef = db.collection(SYSTEM_CONFIG_COLLECTION).document(AiCapacityConfig.DOC_AI_CAPACITY)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            AiCapacityConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: AiCapacityConfig()
                    } else {
                        AiCapacityConfig()
                    }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path, auth)
                    }
                    throw error
                }
        )
    }

    suspend fun getAiCapacityConfig(): Result<AiCapacityConfig> {
        return try {
            requireUserId()
            val docRef = db.collection(SYSTEM_CONFIG_COLLECTION).document(AiCapacityConfig.DOC_AI_CAPACITY)
            val snap = docRef.get().await()
            val config = if (snap.exists()) {
                snap.toObject(
                    AiCapacityConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: AiCapacityConfig()
            } else {
                AiCapacityConfig()
            }
            Result.success(config)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                OperationType.GET,
                "$SYSTEM_CONFIG_COLLECTION/${AiCapacityConfig.DOC_AI_CAPACITY}",
                auth
            )
            Result.failure(e)
        }
    }

    suspend fun isUserAdminRecordPresent(userId: String): Boolean {
        val currentUid = auth.currentUser?.uid ?: return false
        if (currentUid != userId) return false
        return try {
            val snap = db.collection(ADMINS_COLLECTION).document(userId).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Normal member checking own admin doc returns exists=false; only log unexpected failures.
            if (unwrapFirestoreException(e)?.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                handleFirestoreError(e, OperationType.GET, "$ADMINS_COLLECTION/$userId", auth)
            }
            false
        }
    }

    companion object {
        const val USERS_COLLECTION = "users"
        const val ADMINS_COLLECTION = "admins"
        const val AI_USAGE_LOGS_COLLECTION = "ai_usage_logs"
        const val SYSTEM_ERROR_LOGS_COLLECTION = "system_error_logs"
        const val SYSTEM_CONFIG_COLLECTION = "system_config"
    }
}
