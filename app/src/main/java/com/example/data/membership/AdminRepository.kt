package com.example.data.membership

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = Firebase.auth
    )

    private fun requireSignedInAdminUid(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Yönetici işlemi için oturum açılmalıdır.")
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val callerUid = requireSignedInAdminUid()
        val query = db.collection(MembershipRepository.USERS_COLLECTION)
            .orderBy("createdAt", Query.Direction.DESCENDING)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == callerUid) {
                        handleFirestoreError(
                            exceptionToLog,
                            OperationType.LIST,
                            MembershipRepository.USERS_COLLECTION,
                            auth
                        )
                    }
                    throw error
                }
        )
    }

    suspend fun getAllUsersOnce(): Result<List<UserProfile>> {
        return try {
            requireSignedInAdminUid()
            val snap = db.collection(MembershipRepository.USERS_COLLECTION)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
            val list = snap.toObjects(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, MembershipRepository.USERS_COLLECTION, auth)
            Result.failure(e)
        }
    }

    suspend fun updateUserAccountStatus(targetUserId: String, newStatus: String): Result<Unit> {
        require(
            newStatus == UserProfile.ACCOUNT_STATUS_ACTIVE ||
                newStatus == UserProfile.ACCOUNT_STATUS_SUSPENDED
        ) {
            "Geçersiz hesap durumu: $newStatus"
        }
        val docRef = db.collection(MembershipRepository.USERS_COLLECTION).document(targetUserId)
        return try {
            requireSignedInAdminUid()
            docRef.update(
                mapOf(
                    "accountStatus" to newStatus,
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

    fun observeAllAiUsageLogs(limit: Long = 100L): Flow<List<AiUsageLog>> = flow {
        val callerUid = requireSignedInAdminUid()
        val query = db.collection(MembershipRepository.AI_USAGE_LOGS_COLLECTION)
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
                    if (exceptionToLog != null && auth.currentUser?.uid == callerUid) {
                        handleFirestoreError(
                            exceptionToLog,
                            OperationType.LIST,
                            MembershipRepository.AI_USAGE_LOGS_COLLECTION,
                            auth
                        )
                    }
                    throw error
                }
        )
    }

    fun observeSystemErrorLogs(limit: Long = 100L): Flow<List<SystemErrorLog>> = flow {
        val callerUid = requireSignedInAdminUid()
        val query = db.collection(MembershipRepository.SYSTEM_ERROR_LOGS_COLLECTION)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SystemErrorLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == callerUid) {
                        handleFirestoreError(
                            exceptionToLog,
                            OperationType.LIST,
                            MembershipRepository.SYSTEM_ERROR_LOGS_COLLECTION,
                            auth
                        )
                    }
                    throw error
                }
        )
    }

    suspend fun saveAiCapacityConfig(
        providerName: String,
        aiServiceEnabled: Boolean,
        dailySoftLimitInfo: String,
        monthlyCapacityNote: String,
        providerStatusNote: String
    ): Result<Unit> {
        val adminUid = try {
            requireSignedInAdminUid()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection(MembershipRepository.SYSTEM_CONFIG_COLLECTION)
            .document(AiCapacityConfig.DOC_AI_CAPACITY)
        val payload = mapOf(
            "providerName" to providerName.trim().ifBlank { "Gemini (Firebase AI Logic)" }.take(80),
            "aiServiceEnabled" to aiServiceEnabled,
            "dailySoftLimitInfo" to dailySoftLimitInfo.trim().take(160),
            "monthlyCapacityNote" to monthlyCapacityNote.trim().take(240),
            "providerStatusNote" to providerStatusNote.trim().take(300),
            "updatedByUid" to adminUid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
            Result.failure(e)
        }
    }
}
