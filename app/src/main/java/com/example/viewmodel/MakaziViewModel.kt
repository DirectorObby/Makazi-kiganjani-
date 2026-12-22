package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLang
import com.example.core.SelcomPaymentConfig
import com.example.core.friendlyErrorMessage
import com.example.data.AdminSettings
import com.example.data.AdminSubscriptionRepository
import com.example.data.AuditLog
import com.example.data.ChatMessage
import com.example.data.LandlordSubscription
import com.example.data.Lease
import com.example.data.MaintenanceRequest
import com.example.data.MakaziRepository
import com.example.data.NotificationItem
import com.example.data.Property
import com.example.data.PropertyReview
import com.example.data.RentInvoice
import com.example.data.RentPayment
import com.example.data.RentalApplication
import com.example.data.Room
import com.example.data.SubscriptionPlan
import com.example.data.SubscriptionTransaction
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class MakaziViewModel(
    val repo: MakaziRepository,
    val adminRepo: AdminSubscriptionRepository,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String,
    val isEmailVerified: Boolean,
) : ViewModel() {

    private companion object {
        const val TAG = "MakaziVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    val isVerifiedBootstrapAdmin: Boolean =
        isEmailVerified && userEmail.equals(SelcomPaymentConfig.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)

    private val _lang = MutableStateFlow(AppLang.SW)
    val lang: StateFlow<AppLang> = _lang.asStateFlow()

    // Lets the verified Admin inspect Tenant / Landlord / Admin dashboards cleanly
    private val _activeRoleView = MutableStateFlow<String?>(null)
    val activeRoleView: StateFlow<String?> = _activeRoleView.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private fun <T> Flow<T>.toSafeUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(friendlyErrorMessage(rootError, _lang.value)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repo.observeMyProfile(currentUserId).toSafeUiState("profile")

    val platformSettings: StateFlow<AdminSettings?> =
        adminRepo.observePlatformSettings()
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing settings", fsErr ?: error)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    // Tenant + Shared feeds
    val approvedProperties: StateFlow<UiState<List<Property>>> =
        repo.observeApprovedProperties().toSafeUiState("approved_properties")

    val publicReviews: StateFlow<UiState<List<PropertyReview>>> =
        repo.observePublicReviews().toSafeUiState("reviews")

    val tenantApplications: StateFlow<UiState<List<RentalApplication>>> =
        repo.observeTenantApplications(currentUserId).toSafeUiState("tenant_apps")

    val tenantLeases: StateFlow<UiState<List<Lease>>> =
        repo.observeTenantLeases(currentUserId).toSafeUiState("tenant_leases")

    val tenantInvoices: StateFlow<UiState<List<RentInvoice>>> =
        repo.observeTenantInvoices(currentUserId).toSafeUiState("tenant_invoices")

    val tenantPayments: StateFlow<UiState<List<RentPayment>>> =
        repo.observeTenantPayments(currentUserId).toSafeUiState("tenant_payments")

    val tenantMaintenance: StateFlow<UiState<List<MaintenanceRequest>>> =
        repo.observeTenantMaintenance(currentUserId).toSafeUiState("tenant_maintenance")

    // Landlord feeds
    val landlordProperties: StateFlow<UiState<List<Property>>> =
        repo.observeLandlordProperties(currentUserId).toSafeUiState("landlord_properties")

    val landlordApplications: StateFlow<UiState<List<RentalApplication>>> =
        repo.observeLandlordApplications(currentUserId).toSafeUiState("landlord_apps")

    val landlordLeases: StateFlow<UiState<List<Lease>>> =
        repo.observeLandlordLeases(currentUserId).toSafeUiState("landlord_leases")

    val landlordInvoices: StateFlow<UiState<List<RentInvoice>>> =
        repo.observeLandlordInvoices(currentUserId).toSafeUiState("landlord_invoices")

    val landlordPayments: StateFlow<UiState<List<RentPayment>>> =
        repo.observeLandlordPayments(currentUserId).toSafeUiState("landlord_payments")

    val landlordMaintenance: StateFlow<UiState<List<MaintenanceRequest>>> =
        repo.observeLandlordMaintenance(currentUserId).toSafeUiState("landlord_maintenance")

    val mySubscription: StateFlow<UiState<LandlordSubscription?>> =
        adminRepo.observeMySubscription(currentUserId).toSafeUiState("my_subscription")

    val activePlans: StateFlow<UiState<List<SubscriptionPlan>>> =
        adminRepo.observeActivePlans().toSafeUiState("active_plans")

    val mySubTransactions: StateFlow<UiState<List<SubscriptionTransaction>>> =
        adminRepo.observeMySubTransactions(currentUserId).toSafeUiState("my_sub_tx")

    // Shared Inbox & Notifications
    val messages: StateFlow<UiState<List<ChatMessage>>> =
        repo.observeMessages(currentUserId).toSafeUiState("messages")

    val notifications: StateFlow<UiState<List<NotificationItem>>> =
        repo.observeNotifications(currentUserId).toSafeUiState("notifications")

    // Lazy Admin Streams (only collected inside AdminDashboardScreen)
    val adminUsers: StateFlow<UiState<List<UserProfile>>> by lazy {
        adminRepo.observeAllUsers().toSafeUiState("admin_users")
    }
    val adminProperties: StateFlow<UiState<List<Property>>> by lazy {
        adminRepo.observeAllPropertiesAdmin().toSafeUiState("admin_properties")
    }
    val adminRentPayments: StateFlow<UiState<List<RentPayment>>> by lazy {
        adminRepo.observeAllRentPaymentsAdmin().toSafeUiState("admin_rent_payments")
    }
    val adminSubTransactions: StateFlow<UiState<List<SubscriptionTransaction>>> by lazy {
        adminRepo.observeAllSubTransactionsAdmin().toSafeUiState("admin_sub_tx")
    }
    val adminPlans: StateFlow<UiState<List<SubscriptionPlan>>> by lazy {
        adminRepo.observeAllPlansAdmin().toSafeUiState("admin_plans")
    }
    val adminSubscriptions: StateFlow<UiState<List<LandlordSubscription>>> by lazy {
        adminRepo.observeAllSubscriptionsAdmin().toSafeUiState("admin_subs")
    }
    val adminAuditLogs: StateFlow<UiState<List<AuditLog>>> by lazy {
        adminRepo.observeAuditLogsAdmin().toSafeUiState("admin_audit")
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun toggleLanguage() {
        val next = if (_lang.value == AppLang.SW) AppLang.EN else AppLang.SW
        _lang.value = next
        viewModelScope.launch {
            repo.updateLanguage(next.code)
        }
    }

    fun syncLanguageFromProfile(code: String?) {
        if (code == "sw" || code == "en") {
            _lang.value = AppLang.fromCode(code)
        }
    }

    fun setRoleView(role: String) {
        _activeRoleView.value = role
    }

    fun observeRooms(propertyId: String, isOwnerOrAdmin: Boolean): Flow<List<Room>> =
        repo.observeRoomsForProperty(propertyId, isOwnerOrAdmin, currentUserId)
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun runAction(successMsg: String, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val res = block()
                res.onSuccess {
                    if (successMsg.isNotBlank()) _toastMessage.value = successMsg
                }.onFailure { err ->
                    _toastMessage.value = friendlyErrorMessage(err, _lang.value)
                }
            } finally {
                _busy.value = false
            }
        }
    }

    fun isSubscriptionActive(sub: LandlordSubscription?): Boolean {
        if (sub == null) return true // Brief loading grace before trial creation
        if (sub.status == "expired" || sub.status == "suspended") return false
        val expiryMillis = sub.expiresAt?.toDate()?.time ?: return false
        return expiryMillis > System.currentTimeMillis()
    }
}
