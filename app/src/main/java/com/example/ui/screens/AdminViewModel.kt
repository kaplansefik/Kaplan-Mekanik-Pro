package com.example.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.membership.AdminRepository
import com.example.data.membership.AiCapacityConfig
import com.example.data.membership.AiUsageLog
import com.example.data.membership.MembershipRepository
import com.example.data.membership.SystemErrorLog
import com.example.data.membership.UserProfile
import com.example.data.membership.unwrapFirestoreException
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AdminUserFilter(val label: String) {
    ALL("Tümü"),
    NEWEST("En Yeni"),
    ACTIVE("Aktif"),
    SUSPENDED("Askıda"),
    DELETION_REQUESTED("Silme Talebi")
}

data class AdminPanelUiState(
    val isLoading: Boolean = true,
    val users: List<UserProfile> = emptyList(),
    val aiLogs: List<AiUsageLog> = emptyList(),
    val errorLogs: List<SystemErrorLog> = emptyList(),
    val capacityConfig: AiCapacityConfig = AiCapacityConfig(),
    val searchQuery: String = "",
    val selectedFilter: AdminUserFilter = AdminUserFilter.ALL,
    val isSavingAction: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class AdminViewModel(
    private val adminRepository: AdminRepository,
    private val membershipRepository: MembershipRepository,
    private val isAuthorizedAdmin: Boolean
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminPanelUiState(isLoading = isAuthorizedAdmin))
    val uiState: StateFlow<AdminPanelUiState> = _uiState.asStateFlow()

    init {
        if (isAuthorizedAdmin) {
            startAdminStreams()
        } else {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Bu ekran yalnızca doğrulanmış yönetici hesaplarına açıktır."
                )
            }
        }
    }

    private fun startAdminStreams() {
        viewModelScope.launch {
            adminRepository.observeAllUsers()
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val root = fsErr ?: error
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = root.localizedMessage ?: "Kullanıcı listesi yüklenemedi."
                        )
                    }
                }
                .collect { userList ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            users = userList
                        )
                    }
                }
        }

        viewModelScope.launch {
            adminRepository.observeAllAiUsageLogs(limit = 100L)
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { logs ->
                    _uiState.update { it.copy(aiLogs = logs) }
                }
        }

        viewModelScope.launch {
            adminRepository.observeSystemErrorLogs(limit = 100L)
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { errLogs ->
                    _uiState.update { it.copy(errorLogs = errLogs) }
                }
        }

        viewModelScope.launch {
            membershipRepository.observeAiCapacityConfig()
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { config ->
                    _uiState.update { it.copy(capacityConfig = config) }
                }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateUserFilter(filter: AdminUserFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun toggleUserStatus(user: UserProfile) {
        val nextStatus = if (user.isSuspended) {
            UserProfile.ACCOUNT_STATUS_ACTIVE
        } else {
            UserProfile.ACCOUNT_STATUS_SUSPENDED
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingAction = true, errorMessage = null, statusMessage = null) }
            val result = adminRepository.updateUserAccountStatus(user.userId, nextStatus)
            _uiState.update {
                if (result.isSuccess) {
                    val label = if (nextStatus == UserProfile.ACCOUNT_STATUS_ACTIVE) "aktifleştirildi" else "askıya alındı"
                    it.copy(
                        isSavingAction = false,
                        statusMessage = "${user.displayName.ifBlank { user.email }} $label."
                    )
                } else {
                    it.copy(
                        isSavingAction = false,
                        errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Kullanıcı durumu güncellenemedi."
                    )
                }
            }
        }
    }

    fun saveCapacityConfig(
        providerName: String,
        aiServiceEnabled: Boolean,
        dailySoftLimitInfo: String,
        monthlyCapacityNote: String,
        providerStatusNote: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingAction = true, errorMessage = null, statusMessage = null) }
            val result = adminRepository.saveAiCapacityConfig(
                providerName = providerName,
                aiServiceEnabled = aiServiceEnabled,
                dailySoftLimitInfo = dailySoftLimitInfo,
                monthlyCapacityNote = monthlyCapacityNote,
                providerStatusNote = providerStatusNote
            )
            _uiState.update {
                if (result.isSuccess) {
                    it.copy(
                        isSavingAction = false,
                        statusMessage = "AI kapasite ve sağlayıcı ayarları kaydedildi."
                    )
                } else {
                    it.copy(
                        isSavingAction = false,
                        errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Ayarlar kaydedilemedi."
                    )
                }
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    class Factory(
        private val context: Context,
        private val isAuthorizedAdmin: Boolean
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appCtx = context.applicationContext
            return AdminViewModel(
                adminRepository = AdminRepository(appCtx),
                membershipRepository = MembershipRepository(appCtx),
                isAuthorizedAdmin = isAuthorizedAdmin
            ) as T
        }
    }
}
