package com.wazir.engineers.nativeapp.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.wazir.engineers.nativeapp.BuildConfig
import com.wazir.engineers.nativeapp.auth.GoogleAuthHelper
import com.wazir.engineers.nativeapp.data.FirebaseProvider
import com.wazir.engineers.nativeapp.data.FirestoreRepository
import com.wazir.engineers.nativeapp.model.CustomerInquiry
import com.wazir.engineers.nativeapp.model.DeviceRecord
import com.wazir.engineers.nativeapp.model.DeviceStatus
import com.wazir.engineers.nativeapp.model.InspectionMode
import com.wazir.engineers.nativeapp.model.InternalNotification
import com.wazir.engineers.nativeapp.model.NotificationLogEntry
import com.wazir.engineers.nativeapp.model.NotificationRequest
import com.wazir.engineers.nativeapp.model.SearchEvent
import com.wazir.engineers.nativeapp.model.ShopSettings
import com.wazir.engineers.nativeapp.model.StaffInvite
import com.wazir.engineers.nativeapp.model.StaffPermissions
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WazirUiState(
    val authReady: Boolean = false,
    val user: FirebaseUser? = null,
    val roleLoading: Boolean = false,
    val authorized: Boolean = false,
    val role: String? = null,
    val displayName: String = "",
    val permissions: StaffPermissions = StaffPermissions(),
    val blockedFromOwnerApp: Boolean = false,
    val loginBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val devices: List<DeviceRecord> = emptyList(),
    val inquiries: List<CustomerInquiry> = emptyList(),
    val notifications: List<InternalNotification> = emptyList(),
    val searchEvents: List<SearchEvent> = emptyList(),
    val notificationRequests: List<NotificationRequest> = emptyList(),
    val staffList: List<StaffInvite> = emptyList(),
    val settings: ShopSettings = ShopSettings(),
    val busyAction: Boolean = false
) {
    val isOwnerFlavor: Boolean get() = BuildConfig.APP_ROLE == "owner"
    val isOwnerAccount: Boolean get() = role == "owner"
}

class WazirViewModel : ViewModel() {
    private val repo = FirestoreRepository()
    private val _uiState = MutableStateFlow(WazirUiState())
    val uiState: StateFlow<WazirUiState> = _uiState.asStateFlow()

    private var listenerJobs: List<Job> = emptyList()

    private val authListener = FirebaseAuth.AuthStateListener { auth ->
        val current = auth.currentUser
        stopListeners()
        if (current == null) {
            _uiState.update {
                it.copy(
                    authReady = true,
                    user = null,
                    authorized = false,
                    role = null,
                    displayName = "",
                    blockedFromOwnerApp = false,
                    devices = emptyList(),
                    inquiries = emptyList(),
                    notifications = emptyList(),
                    searchEvents = emptyList(),
                    notificationRequests = emptyList(),
                    staffList = emptyList()
                )
            }
        } else {
            verifyRoleAndStartSync(current)
        }
    }

    init {
        FirebaseProvider.auth.addAuthStateListener(authListener)
    }

    override fun onCleared() {
        super.onCleared()
        FirebaseProvider.auth.removeAuthStateListener(authListener)
        stopListeners()
    }

    private fun stopListeners() {
        listenerJobs.forEach { it.cancel() }
        listenerJobs = emptyList()
    }

    private fun verifyRoleAndStartSync(user: FirebaseUser) {
        viewModelScope.launch {
            _uiState.update { it.copy(user = user, roleLoading = true, errorMessage = null) }
            try {
                val res = repo.checkStaffRole(user.email)
                val isOwnerApp = BuildConfig.APP_ROLE == "owner"
                val blocked = res.authorized && isOwnerApp && res.role != "owner"
                _uiState.update {
                    it.copy(
                        authReady = true,
                        roleLoading = false,
                        authorized = res.authorized,
                        role = res.role,
                        displayName = res.displayName,
                        permissions = res.permissions,
                        blockedFromOwnerApp = blocked
                    )
                }
                if (res.authorized && !blocked) {
                    startRealtimeSync(isOwnerAccount = res.role == "owner")
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        authReady = true,
                        roleLoading = false,
                        authorized = false,
                        errorMessage = e.localizedMessage ?: "تعذر التحقق من الصلاحيات"
                    )
                }
            }
        }
    }

    private fun startRealtimeSync(isOwnerAccount: Boolean) {
        stopListeners()
        val jobs = mutableListOf<Job>()
        jobs += viewModelScope.launch {
            repo.observeDevices()
                .catch { e -> _uiState.update { it.copy(errorMessage = e.localizedMessage) } }
                .collect { rows -> _uiState.update { it.copy(devices = rows) } }
        }
        jobs += viewModelScope.launch {
            repo.observeInquiries()
                .catch { }
                .collect { rows -> _uiState.update { it.copy(inquiries = rows) } }
        }
        jobs += viewModelScope.launch {
            repo.observeNotifications()
                .catch { }
                .collect { rows -> _uiState.update { it.copy(notifications = rows) } }
        }
        jobs += viewModelScope.launch {
            repo.observeSearchEvents()
                .catch { }
                .collect { rows -> _uiState.update { it.copy(searchEvents = rows) } }
        }
        jobs += viewModelScope.launch {
            repo.observeNotificationRequests()
                .catch { }
                .collect { rows -> _uiState.update { it.copy(notificationRequests = rows) } }
        }
        jobs += viewModelScope.launch {
            repo.observeShopSettings()
                .collect { s -> _uiState.update { it.copy(settings = s) } }
        }
        if (isOwnerAccount) {
            jobs += viewModelScope.launch {
                runCatching { repo.fetchStaffInvites() }.onSuccess { list ->
                    _uiState.update { it.copy(staffList = list) }
                }
            }
        }
        listenerJobs = jobs
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(loginBusy = true, errorMessage = null) }
            try {
                GoogleAuthHelper.signInWithGoogle(activityContext)
            } catch (e: Exception) {
                val detail = e.localizedMessage ?: "تحقق من بصمة SHA-1 في Firebase"
                _uiState.update {
                    it.copy(
                        errorMessage = "تعذر تسجيل الدخول عبر Google: $detail"
                    )
                }
            } finally {
                _uiState.update { it.copy(loginBusy = false) }
            }
        }
    }

    fun signOut() {
        GoogleAuthHelper.signOut()
    }

    fun clearFeedback() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun createDevice(
        customerName: String,
        phone: String,
        deviceType: String,
        faultDescription: String,
        inspectionMode: InspectionMode,
        internalNotes: String,
        assignedStaffEmail: String = "",
        assignedStaffName: String = ""
    ) {
        val state = _uiState.value
        val email = state.user?.email ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true, errorMessage = null) }
            try {
                repo.createDevice(
                    customerName = customerName,
                    phone = phone,
                    deviceType = deviceType,
                    faultDescription = faultDescription,
                    receivedAtLabel = com.wazir.engineers.nativeapp.util.ArabicNormalizer.nowLabelArabic(),
                    inspectionMode = inspectionMode,
                    internalNotes = internalNotes,
                    actorEmail = email,
                    isOwnerRole = state.isOwnerAccount,
                    assignedStaffEmail = assignedStaffEmail,
                    assignedStaffName = assignedStaffName
                )
                _uiState.update { it.copy(statusMessage = "تم حفظ الجهاز ومزامنته لحظياً") }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "تعذر حفظ الجهاز") }
            } finally {
                _uiState.update { it.copy(busyAction = false) }
            }
        }
    }

    fun updateDevice(
        current: DeviceRecord,
        nextStatus: DeviceStatus,
        timelineNote: String,
        internalNotes: String,
        costSAR: Double,
        costUSD: Double,
        costYER: Double,
        hideCostFromCustomer: Boolean,
        hasExceptionalAddendum: Boolean,
        addendumDescription: String,
        addendumCostImpact: String,
        inspectionMode: InspectionMode,
        deviceType: String,
        faultDescription: String,
        newNotificationLog: NotificationLogEntry? = null,
        assignedStaffEmail: String? = null,
        assignedStaffName: String? = null
    ) {
        val state = _uiState.value
        val email = state.user?.email ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true, errorMessage = null) }
            try {
                repo.updateDevice(
                    current = current,
                    nextStatus = nextStatus,
                    timelineNote = timelineNote,
                    internalNotes = internalNotes,
                    costSAR = costSAR,
                    costUSD = costUSD,
                    costYER = costYER,
                    hideCostFromCustomer = hideCostFromCustomer,
                    hasExceptionalAddendum = hasExceptionalAddendum,
                    addendumDescription = addendumDescription,
                    addendumCostImpact = addendumCostImpact,
                    inspectionMode = inspectionMode,
                    deviceType = deviceType,
                    faultDescription = faultDescription,
                    actorEmail = email,
                    isOwnerRole = state.isOwnerAccount,
                    permissions = state.permissions,
                    newNotificationLog = newNotificationLog,
                    assignedStaffEmail = assignedStaffEmail,
                    assignedStaffName = assignedStaffName
                )
                _uiState.update { it.copy(statusMessage = "تم تحديث الجهاز ومزامنته بنجاح") }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "تعذر تحديث الجهاز") }
            } finally {
                _uiState.update { it.copy(busyAction = false) }
            }
        }
    }

    fun deleteDevice(device: DeviceRecord) {
        if (!_uiState.value.isOwnerAccount) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            runCatching { repo.deleteDevice(device) }
                .onSuccess { _uiState.update { it.copy(statusMessage = "تم حذف السجل") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.localizedMessage) } }
            _uiState.update { it.copy(busyAction = false) }
        }
    }

    fun replyToInquiry(inquiryId: String, replyText: String) {
        val email = _uiState.value.user?.email ?: return
        viewModelScope.launch {
            runCatching { repo.replyToInquiry(inquiryId, replyText, email) }
                .onSuccess { _uiState.update { it.copy(statusMessage = "تم إرسال الرد وحفظه") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.localizedMessage) } }
        }
    }

    fun convertInquiry(inquiry: CustomerInquiry) {
        val state = _uiState.value
        val email = state.user?.email ?: return
        viewModelScope.launch {
            runCatching { repo.convertInquiryToDevice(inquiry, email, state.isOwnerAccount) }
                .onSuccess { _uiState.update { it.copy(statusMessage = "تم تحويل الاستفسار إلى جهاز صيانة") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.localizedMessage) } }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { runCatching { repo.markNotificationRead(id) } }
    }

    fun markSearchEventRead(id: String) {
        viewModelScope.launch { runCatching { repo.markSearchEventRead(id) } }
    }

    fun markNotificationRequestHandled(id: String) {
        viewModelScope.launch { runCatching { repo.markNotificationRequestHandled(id) } }
    }

    fun saveStaffInvite(invite: StaffInvite) {
        if (!_uiState.value.isOwnerAccount) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            runCatching {
                repo.saveStaffInvite(invite)
                repo.fetchStaffInvites()
            }.onSuccess { updated ->
                _uiState.update { it.copy(staffList = updated, statusMessage = "تم حفظ صلاحيات العضو") }
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.localizedMessage) }
            }
            _uiState.update { it.copy(busyAction = false) }
        }
    }

    fun deleteStaffInvite(id: String) {
        if (!_uiState.value.isOwnerAccount) return
        viewModelScope.launch {
            runCatching {
                repo.deleteStaffInvite(id)
                repo.fetchStaffInvites()
            }.onSuccess { updated ->
                _uiState.update { it.copy(staffList = updated, statusMessage = "تم حذف العضو") }
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.localizedMessage) }
            }
        }
    }

    fun saveShopSettings(settings: ShopSettings) {
        if (!_uiState.value.isOwnerAccount) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            runCatching { repo.saveShopSettings(settings) }
                .onSuccess { _uiState.update { it.copy(statusMessage = "تم حفظ إعدادات المحل") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.localizedMessage) } }
            _uiState.update { it.copy(busyAction = false) }
        }
    }
}
