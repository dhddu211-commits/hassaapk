package com.hassa.feature.admin

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import com.hassa.shared.core.ApprovalStatus
import com.hassa.shared.core.HassaRbacEngine
import com.hassa.shared.core.HassaRole
import com.hassa.shared.core.HassaSubscriptionEngine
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
import com.hassa.shared.models.MerchantSubscriptionPayment
import com.hassa.shared.models.PlatformSettings
import com.hassa.shared.models.SettlementRecord
import com.hassa.shared.models.SupportTicket
import com.hassa.shared.models.ZoneConfig
import com.hassa.shared.network.HassaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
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

  private val refreshTrigger = MutableStateFlow(0)
  private val _timeFilter = MutableStateFlow(TimeRangeFilter.ALL)
  val timeFilter: StateFlow<TimeRangeFilter> = _timeFilter.asStateFlow()

  private val _actionMessage = MutableStateFlow<String?>(null)
  val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  val isBootstrapOwner: Boolean
    get() = currentUserEmail.equals(HassaRbacEngine.BOOTSTRAP_SUPER_ADMIN_EMAIL, ignoreCase = true)

  @OptIn(ExperimentalCoroutinesApi::class)
  val adminMemberState: StateFlow<UiState<AdminMember?>> = refreshTrigger
    .flatMapLatest { repository.observeAdminMember(currentUserId) }
    .map<AdminMember?, UiState<AdminMember?>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      Log.w("AdminVM", "admin_member stream error", firestoreError ?: error)
      emit(UiState.Error(error.unwrapFirestoreMessage("تعذر التحقق من صلاحيات الإدارة")))
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

  @OptIn(ExperimentalCoroutinesApi::class)
  private fun <T> observeStaffList(
    tag: String,
    fallback: String,
    source: () -> Flow<List<T>>,
  ): StateFlow<UiState<List<T>>> =
    combine(adminMemberState, refreshTrigger) { memberState, _ ->
      val member = (memberState as? UiState.Success)?.data
      isBootstrapOwner || (member != null && member.active)
    }
      .flatMapLatest { allowed ->
        if (!allowed) flowOf(emptyList()) else source()
      }
      .map<List<T>, UiState<List<T>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w("AdminVM", "$tag stream error", firestoreError ?: error)
        emit(UiState.Error(error.unwrapFirestoreMessage(fallback)))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

  val allAdminsState: StateFlow<UiState<List<AdminMember>>> =
    observeStaffList("admins", "لا تملك صلاحية عرض الطاقم الإداري") { repository.observeAllAdminsForStaff() }

  val allZonesState: StateFlow<UiState<List<ZoneConfig>>> =
    observeStaffList("zones", "تعذر تحميل مناطق نينوى") { repository.observeAllZonesForStaff() }

  val allMerchantsState: StateFlow<UiState<List<MerchantStore>>> =
    observeStaffList("merchants", "تعذر تحميل المتاجر") { repository.observeAllMerchantsForStaff() }

  val allSubscriptionsState: StateFlow<UiState<List<MerchantSubscriptionPayment>>> =
    observeStaffList("merchant_subscriptions", "تعذر تحميل اشتراكات التجار") { repository.observeAllMerchantSubscriptionsForStaff() }

  val allCaptainsState: StateFlow<UiState<List<CaptainProfile>>> =
    observeStaffList("captains", "تعذر تحميل الكباتن") { repository.observeAllCaptainsForStaff() }

  val allOrdersState: StateFlow<UiState<List<HassaOrder>>> =
    observeStaffList("orders", "تعذر تحميل الطلبات") { repository.observeAllOrdersForStaff() }

  val allCustomRequestsState: StateFlow<UiState<List<CustomRequest>>> =
    observeStaffList("custom_requests", "تعذر تحميل الطلبات الخاصة") { repository.observeAllCustomRequestsForStaff() }

  val allSettlementsState: StateFlow<UiState<List<SettlementRecord>>> =
    observeStaffList("settlements", "تعذر تحميل التسويات المالية") { repository.observeAllSettlementsForStaff() }

  val allSupportTicketsState: StateFlow<UiState<List<SupportTicket>>> =
    observeStaffList("support_tickets", "تعذر تحميل تذاكر الدعم") { repository.observeAllSupportTicketsForStaff() }

  val auditLogsState: StateFlow<UiState<List<AuditLogEntry>>> =
    observeStaffList("audit_logs", "تعذر تحميل سجل العمليات") { repository.observeAuditLogsForStaff() }

  @OptIn(ExperimentalCoroutinesApi::class)
  val platformConfigState: StateFlow<PlatformSettings?> = refreshTrigger
    .flatMapLatest { repository.observePlatformConfig() }
    .catch { error ->
      if (error is CancellationException) throw error
      emit(null)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

  fun retry() {
    refreshTrigger.value += 1
  }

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

  fun approveMerchant(
    merchantId: String,
    status: ApprovalStatus,
    commissionPercent: Double?,
    reasonNote: String = "",
  ) {
    runAction("تم تحديث حالة المتجر (${status.labelAr})") {
      repository.updateMerchantApproval(merchantId, status, commissionPercent, reasonNote)
    }
  }

  fun reviewMerchantSubscription(
    paymentId: String,
    merchantId: String,
    approved: Boolean,
    adminNote: String,
    confirmationCode: String = "",
    adminReceiptImageUrl: String = "",
    activateStoreNow: Boolean = true,
    commissionPercent: Double? = null,
  ) {
    val resolvedCode = if (approved) {
      confirmationCode.trim().take(40).ifBlank { HassaSubscriptionEngine.generateConfirmationCode() }
    } else {
      ""
    }
    runAction(
      if (approved) {
        "تم تأكيد الدفع (10,000 د.ع) وإصدار كود التفعيل: $resolvedCode"
      } else {
        "تم رفض حوالة الاشتراك وإبلاغ التاجر"
      },
    ) {
      repository.reviewMerchantSubscriptionPayment(
        paymentId = paymentId,
        merchantId = merchantId,
        approved = approved,
        adminNote = adminNote,
        confirmationCode = resolvedCode,
        adminReceiptImageUrl = adminReceiptImageUrl,
        activateStoreNow = activateStoreNow,
        commissionPercent = commissionPercent,
      )
    }
  }

  fun deleteMerchantSubscription(sub: MerchantSubscriptionPayment) {
    runAction("تم حذف حالة الاشتراك (${sub.storeName}) من السجل") {
      repository.deleteMerchantSubscriptionPayment(
        paymentId = sub.id,
        storeName = sub.storeName,
        status = sub.status,
      )
    }
  }

  fun clearReviewedMerchantSubscriptions(subs: List<MerchantSubscriptionPayment>) {
    val reviewedCount = subs.count { it.status == "APPROVED" || it.status == "REJECTED" }
    if (reviewedCount == 0) {
      _actionMessage.value = "لا توجد حالات مؤكدة أو مرفوضة للحذف"
      return
    }
    runAction("تم تنظيف وحذف $reviewedCount حالة مؤكدة/مرفوضة") {
      repository.clearReviewedMerchantSubscriptions(subs).map { Unit }
    }
  }

  fun deleteMerchantCase(store: MerchantStore) {
    runAction("تم حذف سجل متجر (${store.storeName}) من لوحة الإدارة") {
      repository.deleteMerchantStoreCase(
        merchantId = store.id,
        storeName = store.storeName,
      )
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

  fun updateOrderDispatch(orderId: String, status: OrderStatus, dispatchOpen: Boolean, captainUid: String) {
    runAction("تم تحديث حالة التوصيل للطلب") {
      repository.adminUpdateOrderDispatch(orderId, status, dispatchOpen, captainUid)
    }
  }

  fun confirmOrderManualPayment(orderId: String, confirmed: Boolean, adminNote: String = "") {
    runAction(
      if (confirmed) "تم تأكيد استلام الحوالة يدوياً ✓"
      else "تم إرجاع الحوالة للمراجعة اليدوية",
    ) {
      repository.adminConfirmOrderManualPayment(orderId, confirmed, adminNote)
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
