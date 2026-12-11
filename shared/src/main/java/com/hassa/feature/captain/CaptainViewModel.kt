package com.hassa.feature.captain

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import com.hassa.shared.core.NinevehZone
import com.hassa.shared.core.OrderStatus
import com.hassa.shared.core.UiState
import com.hassa.shared.core.VehicleType
import com.hassa.shared.core.unwrapFirestoreMessage
import com.hassa.shared.models.CaptainProfile
import com.hassa.shared.models.HassaOrder
import com.hassa.shared.models.SettlementRecord
import com.hassa.shared.models.SupportTicket
import com.hassa.shared.network.HassaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CaptainViewModel(
  private val repository: HassaRepository,
  private val currentUserId: String,
) : ViewModel() {

  private val refreshTrigger = MutableStateFlow(0)

  private fun <T> observeWithRetry(
    tag: String,
    fallback: String,
    source: () -> Flow<T>,
  ): StateFlow<UiState<T>> =
    @OptIn(ExperimentalCoroutinesApi::class)
    refreshTrigger
      .flatMapLatest { source() }
      .map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w("CaptainVM", "$tag stream error", firestoreError ?: error)
        emit(UiState.Error(error.unwrapFirestoreMessage(fallback)))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val captainProfileState: StateFlow<UiState<CaptainProfile?>> =
    observeWithRetry("captain_profile", "تعذر تحميل ملف الكابتن") {
      repository.observeCaptainProfile(currentUserId)
    }

  val openDispatchOrders: StateFlow<UiState<List<HassaOrder>>> =
    observeWithRetry("open_dispatch", "تعذر تحميل الطلبات المتاحة") {
      repository.observeOpenDispatchOrders()
    }

  val myOrdersState: StateFlow<UiState<List<HassaOrder>>> =
    observeWithRetry("my_orders", "تعذر تحميل طلباتك") {
      repository.observeCaptainAssignedOrders(currentUserId)
    }

  val settlementsState: StateFlow<UiState<List<SettlementRecord>>> =
    observeWithRetry("settlements", "تعذر تحميل المستحقات") {
      repository.observeMySettlements(currentUserId)
    }

  val ticketsState: StateFlow<UiState<List<SupportTicket>>> =
    observeWithRetry("tickets", "تعذر تحميل الشكاوى") {
      repository.observeMySupportTickets(currentUserId)
    }

  @OptIn(ExperimentalCoroutinesApi::class)
  val platformConfigState: StateFlow<com.hassa.shared.models.PlatformSettings?> = refreshTrigger
    .flatMapLatest { repository.observePlatformConfig() }
    .catch { if (it is CancellationException) throw it }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

  private val _actionMessage = MutableStateFlow<String?>(null)
  val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  init {
    viewModelScope.launch {
      repository.ensureUserProfile("CAPTAIN")
    }
  }

  private val _liveCoords = MutableStateFlow<Pair<Double, Double>?>(null)
  val liveCoords: StateFlow<Pair<Double, Double>?> = _liveCoords.asStateFlow()

  private var lastLocationBroadcastMs: Long = 0L

  fun retry() {
    refreshTrigger.value += 1
  }

  fun clearMessage() {
    _actionMessage.value = null
  }

  fun registerCaptain(
    fullName: String,
    phone: String,
    zone: NinevehZone,
    vehicleType: VehicleType,
    vehiclePlate: String,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.registerCaptain(fullName, phone, zone.id, vehicleType, vehiclePlate)
        .onSuccess { _actionMessage.value = "تم إرسال طلب تسجيل الكابتن والمركبة للمراجعة" }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر التسجيل") }
      _isBusy.value = false
    }
  }

  fun setAvailability(available: Boolean, lat: Double?, lng: Double?) {
    if (available && lat != null && lng != null) {
      _liveCoords.value = lat to lng
    }
    viewModelScope.launch {
      repository.setCaptainAvailabilityAndLocation(available, lat, lng)
        .onSuccess {
          _actionMessage.value = if (available) "أنت متاح الآن لاستقبال الطلبات" else "تم التحويل إلى غير متاح وإيقاف مشاركة الموقع"
        }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر تحديث الحالة") }
    }
  }

  fun publishLiveCaptainLocation(
    activeOrderIds: List<String>,
    lat: Double,
    lng: Double,
    force: Boolean = false,
  ) {
    _liveCoords.value = lat to lng
    val now = System.currentTimeMillis()
    if (!force && now - lastLocationBroadcastMs < 4_500L) return
    lastLocationBroadcastMs = now
    viewModelScope.launch {
      activeOrderIds.forEach { orderId ->
        repository.updateCaptainOrderLocation(orderId, lat, lng)
      }
      repository.setCaptainAvailabilityAndLocation(true, lat, lng)
    }
  }

  fun claimOrder(orderId: String, captainLat: Double? = _liveCoords.value?.first, captainLng: Double? = _liveCoords.value?.second) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.claimDispatchOrder(orderId, captainLat, captainLng)
        .onSuccess { _actionMessage.value = "تم استلام مهمة التوصيل بنجاح" }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر قبول الطلب") }
      _isBusy.value = false
    }
  }

  fun advanceDelivery(
    orderId: String,
    nextStatus: OrderStatus,
    captainLat: Double? = _liveCoords.value?.first,
    captainLng: Double? = _liveCoords.value?.second,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.advanceOrderStatusByCaptain(orderId, nextStatus, captainLat, captainLng)
        .onSuccess { _actionMessage.value = "تم تحديث الحالة إلى: ${nextStatus.labelAr}" }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر تحديث الحالة") }
      _isBusy.value = false
    }
  }

  fun submitSupportTicket(orderId: String, subject: String, message: String) {
    viewModelScope.launch {
      repository.submitSupportTicket("CAPTAIN", orderId, subject, message)
        .onSuccess { _actionMessage.value = "تم إرسال تذكرة الدعم بنجاح" }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر إرسال التذكرة") }
    }
  }
}
