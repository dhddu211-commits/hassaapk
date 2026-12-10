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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CaptainViewModel(
  private val repository: HassaRepository,
  private val currentUserId: String,
) : ViewModel() {

  private fun <T> Flow<T>.toUiStateFlow(tag: String, fallback: String): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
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
    repository.observeCaptainProfile(currentUserId)
      .toUiStateFlow("captain_profile", "تعذر تحميل ملف الكابتن")

  val openDispatchOrders: StateFlow<UiState<List<HassaOrder>>> =
    repository.observeOpenDispatchOrders()
      .toUiStateFlow("open_dispatch", "تعذر تحميل الطلبات المتاحة")

  val myOrdersState: StateFlow<UiState<List<HassaOrder>>> =
    repository.observeCaptainAssignedOrders(currentUserId)
      .toUiStateFlow("my_orders", "تعذر تحميل طلباتك")

  val settlementsState: StateFlow<UiState<List<SettlementRecord>>> =
    repository.observeMySettlements(currentUserId)
      .toUiStateFlow("settlements", "تعذر تحميل المستحقات")

  val ticketsState: StateFlow<UiState<List<SupportTicket>>> =
    repository.observeMySupportTickets(currentUserId)
      .toUiStateFlow("tickets", "تعذر تحميل الشكاوى")

  private val _actionMessage = MutableStateFlow<String?>(null)
  val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  init {
    viewModelScope.launch {
      repository.ensureUserProfile("CAPTAIN")
    }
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
        .onFailure { _actionMessage.value = it.localizedMessage ?: "تعذر التسجيل" }
      _isBusy.value = false
    }
  }

  fun setAvailability(available: Boolean, lat: Double?, lng: Double?) {
    viewModelScope.launch {
      repository.setCaptainAvailabilityAndLocation(available, lat, lng)
        .onSuccess {
          _actionMessage.value = if (available) "أنت متاح الآن لاستقبال الطلبات" else "تم التحويل إلى غير متاح وإيقاف مشاركة الموقع"
        }
        .onFailure { _actionMessage.value = it.localizedMessage ?: "تعذر تحديث الحالة" }
    }
  }

  fun claimOrder(orderId: String) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.claimDispatchOrder(orderId)
        .onSuccess { _actionMessage.value = "تم استلام مهمة التوصيل بنجاح" }
        .onFailure { _actionMessage.value = it.localizedMessage ?: "تعذر قبول الطلب" }
      _isBusy.value = false
    }
  }

  fun advanceDelivery(orderId: String, nextStatus: OrderStatus) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.advanceOrderStatusByCaptain(orderId, nextStatus)
        .onSuccess { _actionMessage.value = "تم تحديث الحالة إلى: ${nextStatus.labelAr}" }
        .onFailure { _actionMessage.value = it.localizedMessage ?: "تعذر تحديث الحالة" }
      _isBusy.value = false
    }
  }

  fun submitSupportTicket(orderId: String, subject: String, message: String) {
    viewModelScope.launch {
      repository.submitSupportTicket("CAPTAIN", orderId, subject, message)
        .onSuccess { _actionMessage.value = "تم إرسال تذكرة الدعم بنجاح" }
        .onFailure { _actionMessage.value = it.localizedMessage ?: "تعذر إرسال التذكرة" }
    }
  }
}
