package com.hassa.feature.merchant

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import com.hassa.shared.core.ApprovalStatus
import com.hassa.shared.core.HassaCategory
import com.hassa.shared.core.HassaSubscriptionConfig
import com.hassa.shared.core.HassaSubscriptionEngine
import com.hassa.shared.core.HassaValidation
import com.hassa.shared.core.NinevehZone
import com.hassa.shared.core.OrderStatus
import com.hassa.shared.core.UiState
import com.hassa.shared.core.unwrapFirestoreMessage
import com.hassa.shared.models.HassaOrder
import com.hassa.shared.models.MerchantOffer
import com.hassa.shared.models.MerchantStore
import com.hassa.shared.models.MerchantSubscriptionPayment
import com.hassa.shared.models.ProductItem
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MerchantViewModel(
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
        Log.w("MerchantVM", "$tag stream error", firestoreError ?: error)
        emit(UiState.Error(error.unwrapFirestoreMessage(fallback)))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val myStoresState: StateFlow<UiState<List<MerchantStore>>> =
    observeWithRetry("my_stores", "تعذر تحميل بيانات المتجر") {
      repository.observeOwnerMerchants(currentUserId)
    }

  @OptIn(ExperimentalCoroutinesApi::class)
  val productsState: StateFlow<UiState<List<ProductItem>>> = myStoresState
    .flatMapLatest { state ->
      val store = (state as? UiState.Success)?.data?.firstOrNull()
      if (store == null) flowOf(emptyList())
      else repository.observeOwnerProducts(store.id, currentUserId)
    }
    .map<List<ProductItem>, UiState<List<ProductItem>>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      Log.w("MerchantVM", "products stream error", firestoreError ?: error)
      emit(UiState.Error(error.unwrapFirestoreMessage("تعذر تحميل المنتجات")))
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  @OptIn(ExperimentalCoroutinesApi::class)
  val offersState: StateFlow<UiState<List<MerchantOffer>>> = myStoresState
    .flatMapLatest { state ->
      val store = (state as? UiState.Success)?.data?.firstOrNull()
      if (store == null) flowOf(emptyList())
      else repository.observeOwnerOffers(store.id, currentUserId)
    }
    .map<List<MerchantOffer>, UiState<List<MerchantOffer>>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      Log.w("MerchantVM", "offers stream error", firestoreError ?: error)
      emit(UiState.Error(error.unwrapFirestoreMessage("تعذر تحميل العروض")))
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val ordersState: StateFlow<UiState<List<HassaOrder>>> =
    observeWithRetry("merchant_orders", "تعذر تحميل الطلبات الواردة") {
      repository.observeMerchantOrders(currentUserId)
    }

  val settlementsState: StateFlow<UiState<List<SettlementRecord>>> =
    observeWithRetry("settlements", "تعذر تحميل المستحقات") {
      repository.observeMySettlements(currentUserId)
    }

  val subscriptionsState: StateFlow<UiState<List<MerchantSubscriptionPayment>>> =
    observeWithRetry("subscriptions", "تعذر تحميل سجل الاشتراكات") {
      repository.observeMyMerchantSubscriptions(currentUserId)
    }

  val ticketsState: StateFlow<UiState<List<SupportTicket>>> =
    observeWithRetry("tickets", "تعذر تحميل التذاكر") {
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
      repository.ensureUserProfile("MERCHANT")
    }
  }

  fun retry() {
    refreshTrigger.value += 1
  }

  fun clearMessage() {
    _actionMessage.value = null
  }

  fun registerStore(
    ownerName: String,
    storeName: String,
    phone: String,
    category: HassaCategory,
    zone: NinevehZone,
    address: String,
    description: String,
    workingHours: String,
    logoUrl: String = "",
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.registerMerchantStore(
        MerchantStore(
          ownerName = ownerName.trim(),
          storeName = storeName.trim(),
          phone = phone.trim(),
          categoryId = category.id,
          zoneId = zone.id,
          address = address.trim(),
          description = description.trim(),
          workingHours = workingHours.trim(),
          logoUrl = logoUrl.trim(),
          openNow = false,
        ),
      ).onSuccess {
        _actionMessage.value = "تم تسجيل متجرك — أكمل دفع الاشتراك الشهري (10,000 د.ع) لتفعيله"
      }.onFailure {
        _actionMessage.value = it.unwrapFirestoreMessage("تعذر تسجيل المتجر")
      }
      _isBusy.value = false
    }
  }

  fun registerStoreWithSubscription(
    ownerName: String,
    storeName: String,
    phone: String,
    category: HassaCategory,
    zone: NinevehZone,
    address: String,
    description: String,
    workingHours: String,
    logoUrl: String = "",
    senderName: String = "",
    senderCardOrPhone: String = "",
    transferReference: String,
    receiptImageUrl: String = "",
  ) {
    viewModelScope.launch {
      HassaValidation.validateManualSubscriptionReceipt(transferReference, receiptImageUrl)?.let { err ->
        _actionMessage.value = err
        return@launch
      }
      _isBusy.value = true
      repository.registerMerchantStoreWithSubscription(
        store = MerchantStore(
          ownerName = ownerName.trim(),
          storeName = storeName.trim(),
          phone = phone.trim(),
          categoryId = category.id,
          zoneId = zone.id,
          address = address.trim(),
          description = description.trim(),
          workingHours = workingHours.trim(),
          logoUrl = logoUrl.trim(),
          openNow = false,
        ),
        senderName = senderName.ifBlank { ownerName.trim() },
        senderCardOrPhone = senderCardOrPhone,
        transferReference = transferReference,
        receiptImageUrl = receiptImageUrl,
      ).onSuccess { createdStoreId ->
        _actionMessage.value = "تم تسجيل المتجر وإرسال حوالة الاشتراك الشهري ودليل الوصل للمراجعة والتأكيد اليدوي من الإدارة • معرّف المتجر: ${createdStoreId.take(8)}"
      }.onFailure {
        _actionMessage.value = it.unwrapFirestoreMessage("تعذر إتمام تسجيل المتجر والاشتراك")
      }
      _isBusy.value = false
    }
  }

  fun submitMonthlySubscription(
    store: MerchantStore,
    senderName: String,
    senderCardOrPhone: String,
    transferReference: String,
    receiptImageUrl: String = "",
  ) {
    viewModelScope.launch {
      HassaValidation.validateManualSubscriptionReceipt(transferReference, receiptImageUrl)?.let { err ->
        _actionMessage.value = err
        return@launch
      }
      _isBusy.value = true
      val stillValid = HassaSubscriptionEngine.isSubscriptionActive(store)
      repository.submitMerchantSubscriptionPayment(
        merchantId = store.id,
        storeName = store.storeName,
        ownerName = store.ownerName,
        senderName = senderName.ifBlank { store.ownerName },
        senderCardOrPhone = senderCardOrPhone,
        transferReference = transferReference,
        receiptImageUrl = receiptImageUrl,
        keepActiveIfValid = stillValid,
      ).onSuccess {
        _actionMessage.value = "تم إرسال دليل الوصل للاشتراك الشهري (10,000 د.ع) للمراجعة والتأكيد اليدوي من الإدارة"
      }.onFailure {
        _actionMessage.value = it.unwrapFirestoreMessage("تعذر إرسال وصل الاشتراك")
      }
      _isBusy.value = false
    }
  }

  fun confirmActivationCode(merchantId: String, enteredCode: String) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.confirmMerchantActivationCode(merchantId, enteredCode)
        .onSuccess {
          _actionMessage.value = "تمت مطابقة وتأكيد كود التفعيل بنجاح ✓"
        }
        .onFailure {
          _actionMessage.value = it.unwrapFirestoreMessage("تعذر مطابقة كود التفعيل")
        }
      _isBusy.value = false
    }
  }

  fun updateStoreLogo(merchantId: String, logoUrl: String) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.updateMerchantLogo(merchantId, logoUrl)
        .onSuccess {
          _actionMessage.value = if (logoUrl.isBlank()) "تمت إزالة شعار المتجر" else "تم تحديث شعار المتجر بنجاح"
        }
        .onFailure {
          _actionMessage.value = it.unwrapFirestoreMessage("تعذر تحديث شعار المتجر")
        }
      _isBusy.value = false
    }
  }

  fun toggleStoreOpen(merchantId: String, openNow: Boolean) {
    viewModelScope.launch {
      val store = (myStoresState.value as? UiState.Success)?.data?.firstOrNull { it.id == merchantId }
      if (openNow && !HassaSubscriptionEngine.isSubscriptionActive(store)) {
        _actionMessage.value = "لا يمكن فتح المتجر قبل دفع وتفعيل الاشتراك الشهري (10,000 د.ع على ماستركارد ${HassaSubscriptionConfig.MASTERCARD_NUMBER})"
        return@launch
      }
      if (openNow && store?.approvalStatus != ApprovalStatus.APPROVED.name) {
        _actionMessage.value = "المتجر بانتظار اعتماد الإدارة النهائي بعد مراجعة الاشتراك"
        return@launch
      }
      repository.updateMerchantOpenState(merchantId, openNow)
        .onSuccess { _actionMessage.value = if (openNow) "المتجر مفتوح الآن" else "تم إغلاق المتجر مؤقتاً" }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر تحديث حالة المتجر") }
    }
  }

  fun addProduct(
    merchantId: String,
    name: String,
    description: String,
    priceIqd: Long,
    stockQty: Long,
    categoryId: String,
    options: String,
    imageUrl: String = "",
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.addProduct(
        merchantId,
        ProductItem(
          merchantId = merchantId,
          name = name.trim(),
          description = description.trim(),
          priceIqd = priceIqd,
          stockQty = stockQty,
          categoryId = categoryId,
          imageUrl = imageUrl.trim(),
          optionsSummary = options.trim(),
          available = true,
        ),
      ).onSuccess { _actionMessage.value = "تمت إضافة المنتج بنجاح" }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر إضافة المنتج") }
      _isBusy.value = false
    }
  }

  fun updateProduct(
    merchantId: String,
    productId: String,
    name: String,
    description: String,
    priceIqd: Long,
    stockQty: Long,
    categoryId: String,
    options: String,
    imageUrl: String,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.updateProduct(
        merchantId = merchantId,
        productId = productId,
        name = name,
        description = description,
        priceIqd = priceIqd,
        stockQty = stockQty,
        categoryId = categoryId,
        imageUrl = imageUrl,
        optionsSummary = options,
      ).onSuccess { _actionMessage.value = "تم تحديث بيانات المنتج" }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر تحديث المنتج") }
      _isBusy.value = false
    }
  }

  fun deleteProduct(merchantId: String, productId: String) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.deleteProduct(merchantId, productId)
        .onSuccess { _actionMessage.value = "تم حذف المنتج" }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر حذف المنتج") }
      _isBusy.value = false
    }
  }

  fun toggleProductAvailable(merchantId: String, productId: String, available: Boolean) {
    viewModelScope.launch {
      repository.toggleProductAvailability(merchantId, productId, available)
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر التحديث") }
    }
  }

  fun createOffer(merchantId: String, code: String, title: String, discountPercent: Long, minOrderIqd: Long) {
    viewModelScope.launch {
      repository.createOffer(merchantId, code, title, discountPercent, minOrderIqd)
        .onSuccess { _actionMessage.value = "تم إنشاء الكوبون بنجاح" }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر إنشاء العرض") }
    }
  }

  fun updateOrderLifecycle(orderId: String, status: OrderStatus, openDispatch: Boolean) {
    viewModelScope.launch {
      val store = (myStoresState.value as? UiState.Success)?.data?.firstOrNull()
      if (status != OrderStatus.REJECTED && !HassaSubscriptionEngine.isSubscriptionActive(store)) {
        _actionMessage.value = "اشتراك المتجر الشهري (10,000 د.ع) غير نشط أو منتهٍ — يرجى التجديد على ماستركارد ${HassaSubscriptionConfig.MASTERCARD_NUMBER}"
        return@launch
      }
      repository.updateOrderStatusByMerchant(orderId, status, openDispatch)
        .onSuccess { _actionMessage.value = "تم تحديث حالة الطلب: ${status.labelAr}" }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر تحديث الطلب") }
    }
  }

  fun submitSupportTicket(subject: String, message: String) {
    viewModelScope.launch {
      repository.submitSupportTicket("MERCHANT", "", subject, message)
        .onSuccess { _actionMessage.value = "تم إرسال الرسالة للدعم" }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر الإرسال") }
    }
  }
}
