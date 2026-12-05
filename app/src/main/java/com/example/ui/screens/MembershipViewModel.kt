package com.example.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.membership.AdminAccessConfig
import com.example.data.membership.AiCapacityConfig
import com.example.data.membership.AiUsageLog
import com.example.data.membership.MembershipRepository
import com.example.data.membership.UserProfile
import com.example.data.membership.authStateFlow
import com.example.data.membership.unwrapFirestoreException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MembershipUiState(
    val isSignedIn: Boolean = false,
    val currentUid: String? = null,
    val authEmail: String = "",
    val authDisplayName: String = "",
    val isEmailVerified: Boolean = false,
    val isAdmin: Boolean = false,
    val isLoadingProfile: Boolean = false,
    val isSavingAction: Boolean = false,
    val profile: UserProfile? = null,
    val aiCapacityConfig: AiCapacityConfig = AiCapacityConfig(),
    val recentAiLogs: List<AiUsageLog> = emptyList(),
    val errorMessage: String? = null,
    val statusMessage: String? = null
) {
    val isSuspended: Boolean
        get() = profile?.isSuspended == true

    val isAllEngineeringToolsFreeUnlocked: Boolean
        get() = true
}

class MembershipViewModel(
    private val repository: MembershipRepository,
    private val auth: FirebaseAuth = Firebase.auth
) : ViewModel() {

    private val _uiState = MutableStateFlow(MembershipUiState())
    val uiState: StateFlow<MembershipUiState> = _uiState.asStateFlow()

    private var userSessionJobs: List<Job> = emptyList()

    init {
        observeAuthSession()
    }

    private fun observeAuthSession() {
        viewModelScope.launch {
            handleAuthUserChange(auth.currentUser)
            auth.authStateFlow().collectLatest { user ->
                handleAuthUserChange(user)
            }
        }
    }

    private fun cancelSessionObservers() {
        userSessionJobs.forEach { it.cancel() }
        userSessionJobs = emptyList()
    }

    private fun handleAuthUserChange(user: FirebaseUser?) {
        cancelSessionObservers()
        if (user == null) {
            _uiState.value = MembershipUiState(
                isSignedIn = false,
                currentUid = null,
                isAdmin = false
            )
            return
        }

        val uid = user.uid
        val bootstrapAdmin = AdminAccessConfig.isBootstrapAdmin(user.email, user.isEmailVerified)
        _uiState.update {
            it.copy(
                isSignedIn = true,
                currentUid = uid,
                authEmail = user.email.orEmpty(),
                authDisplayName = user.displayName.orEmpty(),
                isEmailVerified = user.isEmailVerified,
                isAdmin = bootstrapAdmin,
                isLoadingProfile = true,
                errorMessage = null
            )
        }

        val syncJob = viewModelScope.launch {
            val syncResult = repository.ensureOrSyncUserProfile(firebaseUser = user)
            val adminDocExists = repository.isUserAdminRecordPresent(uid)
            syncResult.onSuccess { syncedProfile ->
                val isAdminResolved = bootstrapAdmin ||
                    adminDocExists ||
                    syncedProfile.role == UserProfile.ROLE_ADMIN
                _uiState.update {
                    it.copy(
                        profile = syncedProfile,
                        isAdmin = isAdminResolved,
                        isLoadingProfile = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingProfile = false,
                        isAdmin = bootstrapAdmin || adminDocExists,
                        errorMessage = err.localizedMessage ?: "Profil bilgileri senkronize edilemedi."
                    )
                }
            }
        }

        val profileObserverJob = viewModelScope.launch {
            repository.observeUserProfile(uid)
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val root = fsErr ?: error
                    _uiState.update {
                        it.copy(
                            isLoadingProfile = false,
                            errorMessage = root.localizedMessage ?: "Profil akışı okunamadı."
                        )
                    }
                }
                .collect { liveProfile ->
                    if (liveProfile != null) {
                        _uiState.update {
                            it.copy(
                                profile = liveProfile,
                                isAdmin = it.isAdmin || liveProfile.role == UserProfile.ROLE_ADMIN,
                                isLoadingProfile = false
                            )
                        }
                    }
                }
        }

        val capacityObserverJob = viewModelScope.launch {
            repository.observeAiCapacityConfig()
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { config ->
                    _uiState.update { it.copy(aiCapacityConfig = config) }
                }
        }

        val ownLogsObserverJob = viewModelScope.launch {
            repository.observeOwnAiUsageLogs(uid, limit = 15L)
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { logs ->
                    _uiState.update { it.copy(recentAiLogs = logs) }
                }
        }

        userSessionJobs = listOf(syncJob, profileObserverJob, capacityObserverJob, ownLogsObserverJob)
    }

    fun updateProfile(displayName: String, profession: String, company: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingAction = true, errorMessage = null, statusMessage = null) }
            val result = repository.updateProfileDetails(displayName, profession, company)
            _uiState.update {
                if (result.isSuccess) {
                    it.copy(
                        isSavingAction = false,
                        statusMessage = "Profil bilgileriniz güncellendi."
                    )
                } else {
                    it.copy(
                        isSavingAction = false,
                        errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Profil güncellenemedi."
                    )
                }
            }
        }
    }

    fun requestAccountDeletion(reason: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingAction = true, errorMessage = null, statusMessage = null) }
            val result = repository.requestAccountDeletion(reason)
            _uiState.update {
                if (result.isSuccess) {
                    it.copy(
                        isSavingAction = false,
                        statusMessage = "Hesap silme talebiniz yönetici onayına iletildi."
                    )
                } else {
                    it.copy(
                        isSavingAction = false,
                        errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Talep gönderilemedi."
                    )
                }
            }
        }
    }

    fun cancelAccountDeletionRequest() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingAction = true, errorMessage = null, statusMessage = null) }
            val result = repository.cancelAccountDeletionRequest()
            _uiState.update {
                if (result.isSuccess) {
                    it.copy(
                        isSavingAction = false,
                        statusMessage = "Hesap silme talebiniz iptal edildi."
                    )
                } else {
                    it.copy(
                        isSavingAction = false,
                        errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Talep iptal edilemedi."
                    )
                }
            }
        }
    }

    fun recordCalculationIfSignedIn() {
        if (auth.currentUser == null) return
        viewModelScope.launch {
            repository.incrementCalculationCountIfSignedIn()
        }
    }

    fun logAiInteractionIfSignedIn(
        feature: String,
        status: String,
        latencyMs: Long,
        summary: String,
        errorMessage: String? = null,
        moduleForError: String? = null,
        errorCode: String? = null
    ) {
        if (auth.currentUser == null) return
        viewModelScope.launch {
            repository.logAiUsage(
                feature = feature,
                status = status,
                latencyMs = latencyMs,
                summary = summary,
                errorMessage = errorMessage
            )
            if (status == AiUsageLog.STATUS_ERROR && !errorMessage.isNullOrBlank()) {
                repository.logSystemError(
                    module = moduleForError ?: "kaplan_ai",
                    errorCode = errorCode ?: "AI_ERROR",
                    message = errorMessage
                )
            }
        }
    }

    fun setStatusOrError(status: String? = null, error: String? = null) {
        _uiState.update {
            it.copy(statusMessage = status, errorMessage = error)
        }
    }

    fun clearFeedbackMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    override fun onCleared() {
        cancelSessionObservers()
        super.onCleared()
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MembershipViewModel(
                repository = MembershipRepository(context.applicationContext),
                auth = Firebase.auth
            ) as T
        }
    }
}
