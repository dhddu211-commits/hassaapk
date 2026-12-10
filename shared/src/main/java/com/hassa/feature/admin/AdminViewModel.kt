package com.hassa.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hassa.shared.core.ApprovalStatus
import com.hassa.shared.core.HassaRbacEngine
import com.hassa.shared.core.HassaRole
import com.hassa.shared.core.OrderStatus
import com.hassa.shared.core.UiState
import com.hassa.shared.core.formatSettlementStatus
import com.hassa.shared.core.formatTicketStatus
import com.hassa.shared.core.unwrapFirestoreMessage
import com.hassa.shared.models.AdminMember
import com.hassa.shared.models.AuditLogEntry
import com.hassa.shared.models.CaptainProfile
import com.hassa.shared.models.CustomRequest
import com.hassa.shared.models.HassaOrder
import com.hassa.shared.models.MerchantStore
import com.hassa.shared.models.PlatformSettings
import com.hassa.shared.models.SettlementRecord
import com.hassa.shared.models.SupportTicket
import com.hassa.shared.models.ZoneConfig
import com.hassa.shared.network.HassaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TimeRangeFilter(val labelAr: String, val labelEn: String, val windowSeconds: Long?) {
  TODAY("اليوم", "Today", 86_400L),
  WEEK("أسبوع", "Week", 604_800L),
  MONTH("شهر", "Month", 2_592_000L),
  ALL("الكل", "All", null),
}

class AdminViewModel(
  private val repository: HassaRepository,
  val currentUserId: String,
  val currentUserEmail: String,
) : ViewModel() {

  private val _timeFilter = MutableStateFlow(TimeRangeFilter.ALL)
  val timeFilter: StateFlow<TimeRangeFilter> = _timeFilter.asStateFlow()

  private val _actionMessage = MutableStateFlow<String?>(null)
  val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  val adminMemberState: StateFlow<UiState<AdminMember?>> = repository.observeAdminMember(currentUserId)
    .map<AdminMember?, UiState<AdminMember?>> { UiState.Success(it) }
    .catch { emit(UiState.Error(it.unwrapFirestoreMessage("تعذر التحقق من صلاحيات الإدارة"))) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

  val allAdminsState: StateFlow<UiState<List<AdminMember>>> = repository.observeAllAdminsForStaff()
    .map<List<AdminMember>, UiState<List<AdminMember>>> { UiState.Success(it) }
    .catch { emit(UiState.Error(it.unwrapFirestoreMessage("لا تملك صلاحية عرض الطاقم الإداري"))) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

  val allZonesState: StateFlow<UiState<List<ZoneConfig>>> = repository.observeAllZonesForStaff()
    .map<List<ZoneConfig>, UiState<List<ZoneConfig>>> { UiState.Success(it) }
    .catch { emit(UiState.Error(it.unwrapFirestoreMessage("تعذر تحميل مناطق نينوى"))) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

  val allMerchantsState: StateFlow<UiState<List<MerchantStore>>> = repository.observeAllMerchantsForStaff()
    .map<List<MerchantStore>, UiState<List<MerchantStore>>> { UiState.Success(it) }
    .catch { emit(UiState.Error(it.unwrapFirestoreMessage("تعذر تحميل المتاجر"))) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

  val allCaptainsState: StateFlow<UiState<List<CaptainProfile>>> = repository.observeAllCaptainsForStaff()
    .map<List<CaptainProfile>, UiState<List<CaptainProfile>>> { UiState.Success(it) }
    .catch { emit(UiState.Error(it.unwrapFirestoreMessage("تعذر تحميل الكباتن"))) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

  val allOrdersState: StateFlow<UiState<List<HassaOrder>>> = repository.observeAllOrdersForStaff()
    .map<List<HassaOrder>, UiState<List<HassaOrder>>> { UiState.Success(it) }
    .catch { emit(UiState.Error(it.unwrapFirestoreMessage("تعذر تحميل الطلبات"))) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

  val allCustomRequestsState: StateFlow<UiState<List<CustomRequest>>> = repository.observeAllCustomRequestsForStaff()
    .map<List<CustomRequest>, UiState<List<CustomRequest>>> { UiState.Success(it) }
    .catch { emit(UiState.Error(it.unwrapFirestoreMessage("تعذر تحميل الطلبات الخاصة"))) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

  val allSettlementsState: StateFlow<UiState<List<SettlementRecord>>> = repository.observeAllSettlementsForStaff()
    .map<List<SettlementRecord>, UiState<List<SettlementRecord>>> { UiState.Success(it) }
    .catch { emit(UiState.Error(it.unwrapFirestoreMessage("تعذر تحميل التسويات المالية"))) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

  val allSupportTicketsState: StateFlow<UiState<List<SupportTicket>>> = repository.observeAllSupportTicketsForStaff()
    .map<List<SupportTicket>, UiState<List<SupportTicket>>> { UiState.Success(it) }
    .catch { emit(UiState.Error(it.unwrapFirestoreMessage("تعذر تحميل تذاكر الدعم"))) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

  val auditLogsState: StateFlow<UiState<List<AuditLogEntry>>> = repository.observeAuditLogsForStaff()
    .map<List<AuditLogEntry>, UiState<List<AuditLogEntry>>> { UiState.Success(it) }
    .catch { emit(UiState.Error(it.unwrapFirestoreMessage("تعذر تحميل سجل العمليات"))) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

  val platformConfigState: StateFlow<PlatformSettings?> = repository.observePlatformConfig()
    .catch { emit(null) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

  val isBootstrapOwner: Boolean
    get() = currentUserEmail.equals(HassaRbacEngine.BOOTSTRAP_SUPER_ADMIN_EMAIL, ignoreCase = true)

  fun setTimeFilter(filter: TimeRangeFilter) {
    _timeFilter.value = filter
  }

  fun clearActionMessage() {
    _actionMessage.value = null
  }

  fun initializeSuperAdminOnce() {
    runAction("تم تفعيل حساب الإدارة وتجهيز مناطق نينوى") {
      repository.initializeSuperAdminOnce()
    }
  }

  fun upsertStaffAccount(
    targetUid: String,
    email: String,
    displayName: String,
    role: HassaRole,
    allowedZones: List<String>,
    permissions: List<String>,
    active: Boolean,
  ) {
    runAction("تم حفظ صلاحيات الموظف بنجاح") {
      repository.upsertStaffAccount(
        targetUid = targetUid,
        email = email,
        displayName = displayName,
        role = role,
        allowedZones = allowedZones,
        permissions = permissions,
        active = active,
      )
    }
  }

  fun approveMerchant(merchantId: String, status: ApprovalStatus, commissionPercent: Double?) {
    runAction("تم تحديث حالة المتجر (${status.labelAr})") {
      repository.updateMerchantApproval(merchantId, status, commissionPercent)
    }
  }

  fun approveCaptain(captainUid: String, status: ApprovalStatus, vehicleApproved: Boolean) {
    runAction("تم تحديث حالة الكابتن والمركبة (${status.labelAr})") {
      repository.updateCaptainApproval(captainUid, status, vehicleApproved)
    }
  }

  fun quoteCustomRequest(requestId: String, priceIqd: Long, deliveryFeeIqd: Long, adminNotes: String) {
    runAction("تم إرسال عرض السعر للزبون بنجاح") {
      repository.sendCustomRequestQuote(requestId, priceIqd, deliveryFeeIqd, adminNotes)
    }
  }

  fun createSettlement(
    targetUid: String,
    targetName: String,
    targetRole: String,
    zoneId: String,
    grossIqd: Long,
    commissionIqd: Long,
    notes: String,
  ) {
    runAction("تم إنشاء تسوية مالية جديدة") {
      repository.createSettlement(targetUid, targetName, targetRole, zoneId, grossIqd, commissionIqd, notes)
    }
  }

  fun updateSettlementStatus(settlementId: String, status: String) {
    runAction("تم تحديث حالة التسوية (${formatSettlementStatus(status, true)})") {
      repository.updateSettlementStatus(settlementId, status)
    }
  }

  fun saveZone(
    zoneId: String,
    nameAr: String,
    nameEn: String,
    deliveryFeeIqd: Long,
    perKmFeeIqd: Long,
    active: Boolean,
    launchZone: Boolean,
  ) {
    runAction("تم حفظ إعدادات المنطقة ($nameAr)") {
      repository.saveZone(zoneId, nameAr, nameEn, deliveryFeeIqd, perKmFeeIqd, active, launchZone)
    }
  }

  fun resolveSupportTicket(ticketId: String, status: String, resolutionNote: String) {
    runAction("تم تحديث تذكرة الدعم (${formatTicketStatus(status, true)})") {
      repository.resolveSupportTicket(ticketId, status, resolutionNote)
    }
  }

  fun updatePlatformSettings(
    serviceEnabled: Boolean,
    maintenanceMessageAr: String,
    minCustomerVersion: String,
    minCaptainVersion: String,
    minMerchantVersion: String,
    minAdminVersion: String,
    commissionPercent: Double,
    captainSharePercent: Double,
  ) {
    runAction("تم تحديث إعدادات المنصة") {
      repository.updatePlatformSettings(
        serviceEnabled = serviceEnabled,
        maintenanceMessageAr = maintenanceMessageAr,
        minCustomerVersion = minCustomerVersion,
        minCaptainVersion = minCaptainVersion,
        minMerchantVersion = minMerchantVersion,
        minAdminVersion = minAdminVersion,
        commissionPercent = commissionPercent,
        captainSharePercent = captainSharePercent,
      )
    }
  }

  private fun runAction(successMsg: String, block: suspend () -> Result<Unit>) {
    viewModelScope.launch {
      _isBusy.value = true
      block()
        .onSuccess { _actionMessage.value = successMsg }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("حدث خطأ أثناء تنفيذ العملية") }
      _isBusy.value = false
    }
  }

  fun filterOrdersByTime(orders: List<HassaOrder>, filter: TimeRangeFilter): List<HassaOrder> {
    val window = filter.windowSeconds ?: return orders
    val cutoff = (System.currentTimeMillis() / 1000L) - window
    return orders.filter { (it.createdAt?.seconds ?: Long.MAX_VALUE) >= cutoff }
  }

  fun countActiveOrders(orders: List<HassaOrder>): Int {
    val terminal = setOf(OrderStatus.DELIVERED.name, OrderStatus.CANCELLED.name, OrderStatus.REJECTED.name)
    return orders.count { it.status !in terminal }
  }
}
