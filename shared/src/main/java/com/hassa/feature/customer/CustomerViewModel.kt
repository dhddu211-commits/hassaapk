package com.hassa.feature.customer

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import com.hassa.shared.core.ApprovalStatus
import com.hassa.shared.core.HassaCategory
import com.hassa.shared.core.HassaPricingEngine
import com.hassa.shared.core.NinevehZone
import com.hassa.shared.core.OrderPricingBreakdown
import com.hassa.shared.core.PaymentMethod
import com.hassa.shared.core.UiState
import com.hassa.shared.core.unwrapFirestoreMessage
import com.hassa.shared.models.CartItem
import com.hassa.shared.models.CustomRequest
import com.hassa.shared.models.HassaOrder
import com.hassa.shared.models.MerchantOffer
import com.hassa.shared.models.MerchantStore
import com.hassa.shared.models.MerchantSubscriptionPayment
import com.hassa.shared.models.PlatformSettings
import com.hassa.shared.models.ProductItem
import com.hassa.shared.models.SupportTicket
import com.hassa.shared.models.UserAccount
import com.hassa.shared.models.UserAddress
import com.hassa.shared.models.ZoneConfig
import com.hassa.shared.network.HassaRepository
import com.hassa.shared.utilities.HassaLocationHelper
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetectedCustomerLocation(
  val lat: Double,
  val lng: Double,
  val areaLabel: String,
  val zone: NinevehZone,
)

data class CustomerCartState(
  val merchant: MerchantStore? = null,
  val items: List<CartItem> = emptyList(),
  val couponCode: String = "",
  val couponPercent: Int = 0,
  val paymentMethod: PaymentMethod = PaymentMethod.CASH_ON_DELIVERY,
  val deliveryAddress: String = "",
  val deliveryLat: Double? = null,
  val deliveryLng: Double? = null,
  val notes: String = "",
  val transferReference: String = "",
  val paymentReceiptDataUri: String = "",
) {
  val itemCount: Int get() = items.sumOf { it.quantity }
  val subtotalIqd: Long get() = items.sumOf { it.product.priceIqd * it.quantity }
}

class CustomerViewModel(
  private val repository: HassaRepository,
  private val currentUserId: String,
) : ViewModel() {

  private val refreshTrigger = MutableStateFlow(0)

  @OptIn(ExperimentalCoroutinesApi::class)
  private fun <T> observeWithRetry(
    tag: String,
    fallback: String,
    source: () -> Flow<T>,
  ): StateFlow<UiState<T>> =
    refreshTrigger
      .flatMapLatest { source() }
      .map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w("CustomerVM", "$tag stream error", firestoreError ?: error)
        emit(UiState.Error(error.unwrapFirestoreMessage(fallback)))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  @OptIn(ExperimentalCoroutinesApi::class)
  val userProfile: StateFlow<UserAccount?> = refreshTrigger
    .flatMapLatest { repository.observeUserProfile(currentUserId) }
    .catch { if (it is CancellationException) throw it }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

  @OptIn(ExperimentalCoroutinesApi::class)
  val activeZones: StateFlow<List<ZoneConfig>> = refreshTrigger
    .flatMapLatest { repository.observeActiveZones() }
    .catch { if (it is CancellationException) throw it }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  @OptIn(ExperimentalCoroutinesApi::class)
  val platformConfigState: StateFlow<PlatformSettings?> = refreshTrigger
    .flatMapLatest { repository.observePlatformConfig() }
    .catch { if (it is CancellationException) throw it }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

  val merchantsState: StateFlow<UiState<List<MerchantStore>>> =
    observeWithRetry("merchants", "تعذر تحميل قائمة المتاجر") {
      repository.observeApprovedMerchants()
    }

  val ordersState: StateFlow<UiState<List<HassaOrder>>> =
    observeWithRetry("orders", "تعذر تحميل طلباتك") {
      repository.observeCustomerOrders(currentUserId)
    }

  val customRequestsState: StateFlow<UiState<List<CustomRequest>>> =
    observeWithRetry("custom_requests", "تعذر تحميل الطلبات الخاصة") {
      repository.observeCustomerCustomRequests(currentUserId)
    }

  val addressesState: StateFlow<UiState<List<UserAddress>>> =
    observeWithRetry("addresses", "تعذر تحميل العناوين") {
      repository.observeUserAddresses(currentUserId)
    }

  val supportTicketsState: StateFlow<UiState<List<SupportTicket>>> =
    observeWithRetry("tickets", "تعذر تحميل تذاكر الدعم") {
      repository.observeMySupportTickets(currentUserId)
    }

  val myStoresState: StateFlow<UiState<List<MerchantStore>>> =
    observeWithRetry("my_stores", "تعذر تحميل طلبات تفعيل المتجر") {
      repository.observeOwnerMerchants(currentUserId)
    }

  val mySubscriptionsState: StateFlow<UiState<List<MerchantSubscriptionPayment>>> =
    observeWithRetry("my_subscriptions", "تعذر تحميل سجل وصولات التفعيل") {
      repository.observeMyMerchantSubscriptions(currentUserId)
    }

  private val _selectedZone = MutableStateFlow(NinevehZone.QAYYARAH)
  val selectedZone: StateFlow<NinevehZone> = _selectedZone.asStateFlow()

  private val _selectedCategory = MutableStateFlow<HassaCategory?>(null)
  val selectedCategory: StateFlow<HassaCategory?> = _selectedCategory.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _openOnlyFilter = MutableStateFlow(false)
  val openOnlyFilter: StateFlow<Boolean> = _openOnlyFilter.asStateFlow()

  private val _favoritesOnlyFilter = MutableStateFlow(false)
  val favoritesOnlyFilter: StateFlow<Boolean> = _favoritesOnlyFilter.asStateFlow()

  private val _favoriteMerchantIds = MutableStateFlow<Set<String>>(emptySet())
  val favoriteMerchantIds: StateFlow<Set<String>> = _favoriteMerchantIds.asStateFlow()

  private val _selectedMerchant = MutableStateFlow<MerchantStore?>(null)
  val selectedMerchant: StateFlow<MerchantStore?> = _selectedMerchant.asStateFlow()

  @OptIn(ExperimentalCoroutinesApi::class)
  val selectedMerchantProducts: StateFlow<UiState<List<ProductItem>>> =
    combine(_selectedMerchant, refreshTrigger) { merchant, _ -> merchant }
      .flatMapLatest { merchant ->
        if (merchant == null) flowOf(emptyList())
        else repository.observeAvailableProducts(merchant.id)
      }
      .map<List<ProductItem>, UiState<List<ProductItem>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w("CustomerVM", "products stream error", firestoreError ?: error)
        emit(UiState.Error(error.unwrapFirestoreMessage("تعذر تحميل منتجات المتجر")))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  private val _cart = MutableStateFlow(CustomerCartState())
  val cart: StateFlow<CustomerCartState> = _cart.asStateFlow()

  @OptIn(ExperimentalCoroutinesApi::class)
  val selectedMerchantOffers: StateFlow<List<MerchantOffer>> =
    combine(_selectedMerchant, _cart, refreshTrigger) { selected, cartState, _ ->
      (cartState.merchant ?: selected)?.id
    }
      .flatMapLatest { merchantId ->
        if (merchantId.isNullOrBlank()) flowOf(emptyList())
        else repository.observeActiveOffers(merchantId)
      }
      .catch { if (it is CancellationException) throw it }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  private val _detectedLocation = MutableStateFlow<DetectedCustomerLocation?>(null)
  val detectedLocation: StateFlow<DetectedCustomerLocation?> = _detectedLocation.asStateFlow()

  private val _isDetectingLocation = MutableStateFlow(false)
  val isDetectingLocation: StateFlow<Boolean> = _isDetectingLocation.asStateFlow()

  private val _actionMessage = MutableStateFlow<String?>(null)
  val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

  private val _isSubmitting = MutableStateFlow(false)
  val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

  init {
    viewModelScope.launch {
      repository.ensureUserProfile("CUSTOMER")
    }
  }

  fun retry() {
    refreshTrigger.value += 1
  }

  fun selectZone(zone: NinevehZone) {
    _selectedZone.value = zone
  }

  fun selectCategory(category: HassaCategory?) {
    _selectedCategory.value = if (_selectedCategory.value == category) null else category
  }

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun toggleOpenOnlyFilter() {
    _openOnlyFilter.update { !it }
  }

  fun toggleFavoritesOnlyFilter() {
    _favoritesOnlyFilter.update { !it }
  }

  fun toggleFavorite(merchantId: String) {
    _favoriteMerchantIds.update { set ->
      if (merchantId in set) set - merchantId else set + merchantId
    }
  }

  fun openMerchant(merchant: MerchantStore?) {
    _selectedMerchant.value = merchant
  }

  fun clearMessage() {
    _actionMessage.value = null
  }

  fun liveFeeForZone(zone: NinevehZone): Long {
    val live = activeZones.value.firstOrNull { it.id == zone.id }
    return live?.deliveryFeeIqd ?: zone.defaultFeeIqd
  }

  fun addToCart(merchant: MerchantStore, product: ProductItem) {
    _cart.update { current ->
      val switchedMerchant = current.merchant != null && current.merchant.id != merchant.id
      val baseItems = if (switchedMerchant) emptyList() else current.items
      val existing = baseItems.firstOrNull { it.product.id == product.id }
      val nextItems = if (existing != null) {
        baseItems.map { if (it.product.id == product.id) it.copy(quantity = it.quantity + 1) else it }
      } else {
        baseItems + CartItem(product = product, quantity = 1)
      }
      current.copy(
        merchant = merchant,
        items = nextItems,
        couponCode = if (switchedMerchant) "" else current.couponCode,
        couponPercent = if (switchedMerchant) 0 else current.couponPercent,
      )
    }
    _actionMessage.value = "تمت إضافة ${product.name} إلى السلة"
  }

  fun updateCartQty(productId: String, delta: Int) {
    _cart.update { current ->
      val updated = current.items.mapNotNull { item ->
        if (item.product.id == productId) {
          val newQty = item.quantity + delta
          if (newQty > 0) item.copy(quantity = newQty) else null
        } else item
      }
      current.copy(
        merchant = if (updated.isEmpty()) null else current.merchant,
        items = updated,
        couponCode = if (updated.isEmpty()) "" else current.couponCode,
        couponPercent = if (updated.isEmpty()) 0 else current.couponPercent,
      )
    }
  }

  fun updateCartCheckoutFields(
    address: String? = null,
    notes: String? = null,
    paymentMethod: PaymentMethod? = null,
    transferReference: String? = null,
    paymentReceiptDataUri: String? = null,
  ) {
    _cart.update {
      it.copy(
        deliveryAddress = address ?: it.deliveryAddress,
        notes = notes ?: it.notes,
        paymentMethod = paymentMethod ?: it.paymentMethod,
        transferReference = transferReference ?: it.transferReference,
        paymentReceiptDataUri = paymentReceiptDataUri ?: it.paymentReceiptDataUri,
      )
    }
  }

  fun applySavedAddress(address: UserAddress) {
    val zone = NinevehZone.fromId(address.zoneId)
    _selectedZone.value = zone
    val formatted = buildString {
      append(address.areaName.trim())
      if (address.streetDetails.isNotBlank()) {
        append(" - ")
        append(address.streetDetails.trim())
      }
      if (address.landmark.isNotBlank()) {
        append(" (")
        append(address.landmark.trim())
        append(")")
      }
    }
    _cart.update {
      it.copy(
        deliveryAddress = formatted,
        deliveryLat = address.lat ?: _detectedLocation.value?.lat,
        deliveryLng = address.lng ?: _detectedLocation.value?.lng,
      )
    }
    _actionMessage.value = "تم اختيار عنوان (${address.label})"
  }

  fun detectCustomerLocation(
    context: Context,
    applyToCart: Boolean = true,
    silentIfDenied: Boolean = false,
  ) {
    if (!HassaLocationHelper.hasLocationPermission(context)) {
      if (!silentIfDenied) {
        _actionMessage.value = "يرجى منح صلاحية الموقع لتحديد موقعك تلقائياً"
      }
      return
    }
    if (_isDetectingLocation.value) return
    viewModelScope.launch {
      _isDetectingLocation.value = true
      val coords = HassaLocationHelper.fetchCurrentCoordinates(context)
      if (coords != null) {
        val (lat, lng) = coords
        val zone = HassaLocationHelper.nearestNinevehZone(lat, lng)
        val areaLabel = HassaLocationHelper.formatAreaLabelFromCoordinates(
          context = context,
          lat = lat,
          lng = lng,
          fallbackZone = zone,
        )
        _detectedLocation.value = DetectedCustomerLocation(
          lat = lat,
          lng = lng,
          areaLabel = areaLabel,
          zone = zone,
        )
        if (applyToCart) {
          _selectedZone.value = zone
          _cart.update { current ->
            current.copy(
              deliveryAddress = current.deliveryAddress.ifBlank { areaLabel },
              deliveryLat = lat,
              deliveryLng = lng,
            )
          }
        }
        if (!silentIfDenied) {
          _actionMessage.value = "تم تحديد موقعك تلقائياً: $areaLabel"
        }
      } else if (!silentIfDenied) {
        _actionMessage.value = "تعذر التقاط إشارة GPS حالياً، حاول في مكان مكشوف"
      }
      _isDetectingLocation.value = false
    }
  }

  fun applyCoupon(code: String, offers: List<MerchantOffer>) {
    val normalized = code.trim().uppercase()
    val match = offers.firstOrNull { it.active && it.code.equals(normalized, ignoreCase = true) }
    if (match == null) {
      _cart.update { it.copy(couponCode = "", couponPercent = 0) }
      _actionMessage.value = "الكوبون غير صالح أو منتهي الصلاحية"
      return
    }
    if (_cart.value.subtotalIqd < match.minOrderIqd) {
      _actionMessage.value = "الحد الأدنى للكوبون هو ${HassaPricingEngine.formatIqd(match.minOrderIqd)}"
      return
    }
    _cart.update { it.copy(couponCode = match.code, couponPercent = match.discountPercent.toInt()) }
    _actionMessage.value = "تم تطبيق خصم ${match.discountPercent}%"
  }

  fun currentPricingBreakdown(): OrderPricingBreakdown {
    val c = _cart.value
    val zone = _selectedZone.value
    val liveFee = liveFeeForZone(zone)
    val platform = platformConfigState.value
    val comm = c.merchant?.commissionPercent ?: platform?.defaultCommissionPercent ?: 12.0
    val captainShare = platform?.captainSharePercent ?: 80.0
    return HassaPricingEngine.calculateOrderPricing(
      subtotalIqd = c.subtotalIqd,
      zone = zone,
      couponDiscountPercent = c.couponPercent,
      commissionPercent = comm,
      captainSharePercent = captainShare,
      customDeliveryFeeIqd = liveFee,
    )
  }

  fun placeOrder(onSuccess: () -> Unit) {
    if (platformConfigState.value?.serviceEnabled == false) {
      _actionMessage.value = platformConfigState.value?.maintenanceMessageAr?.ifBlank { null }
        ?: "الخدمة متوقفة مؤقتاً للصيانة"
      return
    }
    val c = _cart.value
    val merchant = c.merchant ?: return
    if (c.items.isEmpty()) return
    val zone = _selectedZone.value
    val detected = _detectedLocation.value
    val finalLat = c.deliveryLat ?: detected?.lat
    val finalLng = c.deliveryLng ?: detected?.lng
    val address = c.deliveryAddress.ifBlank {
      detected?.areaLabel ?: "${zone.nameAr} - العنوان الافتراضي"
    }
    val liveFee = liveFeeForZone(zone)
    val platform = platformConfigState.value
    val profileName = userProfile.value?.displayName.orEmpty()
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.placeOrder(
        merchant = merchant,
        items = c.items.map { it.product to it.quantity },
        zone = zone,
        deliveryAddress = address,
        paymentMethod = c.paymentMethod,
        couponCode = c.couponCode,
        couponDiscountPercent = c.couponPercent,
        notes = c.notes,
        customerLat = finalLat,
        customerLng = finalLng,
        customDeliveryFeeIqd = liveFee,
        commissionPercentOverride = merchant.commissionPercent.takeIf { it > 0.0 } ?: platform?.defaultCommissionPercent,
        captainSharePercentOverride = platform?.captainSharePercent,
        customerDisplayNameOverride = profileName,
        transferReference = c.transferReference,
        paymentReceiptUrl = c.paymentReceiptDataUri,
      )
      _isSubmitting.value = false
      result.onSuccess {
        _cart.value = CustomerCartState(
          deliveryAddress = address,
          deliveryLat = finalLat,
          deliveryLng = finalLng,
        )
        _actionMessage.value = if (c.paymentMethod.isManualTransfer()) {
          "تم إرسال الطلب وصورة وصل التحويل اليدوي للإدارة للمراجعة والتأكيد"
        } else {
          "تم إرسال طلبك بنجاح! يمكنك متابعة الكابتن على الخريطة"
        }
        onSuccess()
      }.onFailure { err ->
        _actionMessage.value = err.unwrapFirestoreMessage("تعذر إتمام الطلب")
      }
    }
  }

  fun cancelOrder(orderId: String) {
    viewModelScope.launch {
      _isSubmitting.value = true
      repository.cancelOrderByCustomer(orderId)
        .onSuccess { _actionMessage.value = "تم إلغاء الطلب بنجاح" }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر إلغاء الطلب") }
      _isSubmitting.value = false
    }
  }

  fun openStoreForReorder(order: HassaOrder, merchants: List<MerchantStore>, onOpened: () -> Unit) {
    val store = merchants.firstOrNull { it.id == order.merchantId }
    if (store == null) {
      _actionMessage.value = "المتجر غير متاح حالياً"
      return
    }
    _selectedZone.value = NinevehZone.fromId(order.zoneId)
    _cart.update { it.copy(deliveryAddress = order.deliveryAddress) }
    _selectedMerchant.value = store
    onOpened()
  }

  fun submitCustomRequest(
    description: String,
    photoDataUriOrUrl: String,
    knownMerchant: String,
    pickupZone: NinevehZone,
    dropoffAddress: String,
    quantity: Int,
    approxWeightKg: Double,
    notes: String,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.submitCustomRequest(
        CustomRequest(
          description = description,
          photoUrl = photoDataUriOrUrl,
          knownMerchantName = knownMerchant,
          pickupZoneId = pickupZone.id,
          dropoffAddress = dropoffAddress,
          quantity = quantity.toLong(),
          approxWeightKg = approxWeightKg,
          notes = notes,
        ),
      )
      _isSubmitting.value = false
      result.onSuccess {
        _actionMessage.value = "تم إرسال طلبك الخاص للإدارة لتقديم عرض السعر"
        onSuccess()
      }.onFailure { err ->
        _actionMessage.value = err.unwrapFirestoreMessage("تعذر إرسال الطلب الخاص")
      }
    }
  }

  fun respondToQuote(requestId: String, accept: Boolean) {
    viewModelScope.launch {
      repository.respondToCustomQuote(requestId, accept)
        .onSuccess {
          _actionMessage.value = if (accept) "تم قبول عرض السعر وبدء التنفيذ" else "تم رفض عرض السعر"
        }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر تحديث الحالة") }
    }
  }

  fun addAddress(label: String, zone: NinevehZone, areaName: String, streetDetails: String, lat: Double?, lng: Double?) {
    viewModelScope.launch {
      repository.addAddress(
        UserAddress(
          label = label,
          zoneId = zone.id,
          areaName = areaName,
          streetDetails = streetDetails,
          lat = lat,
          lng = lng,
          defaultAddress = true,
        ),
      ).onSuccess {
        _cart.update { it.copy(deliveryAddress = "$areaName - $streetDetails") }
        _actionMessage.value = "تم حفظ العنوان بنجاح"
      }.onFailure {
        _actionMessage.value = it.unwrapFirestoreMessage("تعذر حفظ العنوان")
      }
    }
  }

  fun rateOrder(orderId: String, rating: Int, reviewText: String) {
    viewModelScope.launch {
      repository.rateDeliveredOrder(orderId, rating, reviewText)
        .onSuccess { _actionMessage.value = "شكراً لتقييمك!" }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر حفظ التقييم") }
    }
  }

  fun submitSupportTicket(orderId: String, subject: String, message: String) {
    viewModelScope.launch {
      repository.submitSupportTicket("CUSTOMER", orderId, subject, message)
        .onSuccess { _actionMessage.value = "تم فتح تذكرة الدعم بنجاح" }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر إرسال التذكرة") }
    }
  }

  fun updateProfile(displayName: String, phone: String, zone: NinevehZone) {
    viewModelScope.launch {
      repository.updateUserProfile(displayName, phone, zone.id)
        .onSuccess { _actionMessage.value = "تم تحديث الملف الشخصي" }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر تحديث البيانات") }
    }
  }

  fun submitStoreActivationFromCustomer(
    ownerName: String,
    storeName: String,
    phone: String,
    category: HassaCategory,
    zone: NinevehZone,
    address: String,
    senderName: String,
    senderCardOrPhone: String,
    transferReference: String,
    receiptImageUrl: String,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      repository.registerMerchantStoreWithSubscription(
        store = MerchantStore(
          ownerName = ownerName.trim(),
          storeName = storeName.trim(),
          phone = phone.trim(),
          categoryId = category.id,
          zoneId = zone.id,
          address = address.trim(),
          approvalStatus = ApprovalStatus.PENDING.name,
          openNow = false,
        ),
        senderName = senderName.ifBlank { ownerName.trim() },
        senderCardOrPhone = senderCardOrPhone,
        transferReference = transferReference,
        receiptImageUrl = receiptImageUrl,
      ).onSuccess {
        _actionMessage.value = "تم إرسال طلب المتجر وصورة دليل الوصل إلى الإدارة للمراجعة والتفعيل اليدوي"
        onSuccess()
      }.onFailure { err ->
        _actionMessage.value = err.unwrapFirestoreMessage("تعذر إرسال صورة الوصل وطلب التفعيل")
      }
      _isSubmitting.value = false
    }
  }

  fun submitExistingStoreActivationProof(
    store: MerchantStore,
    senderName: String,
    senderCardOrPhone: String,
    transferReference: String,
    receiptImageUrl: String,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      repository.submitMerchantSubscriptionPayment(
        merchantId = store.id,
        storeName = store.storeName,
        ownerName = store.ownerName,
        senderName = senderName.ifBlank { store.ownerName },
        senderCardOrPhone = senderCardOrPhone,
        transferReference = transferReference,
        receiptImageUrl = receiptImageUrl,
        keepActiveIfValid = false,
      ).onSuccess {
        _actionMessage.value = "تم رفع صورة دليل الوصل إلى الإدارة لمراجعته وتفعيل المتجر"
        onSuccess()
      }.onFailure { err ->
        _actionMessage.value = err.unwrapFirestoreMessage("تعذر إرسال صورة الوصل")
      }
      _isSubmitting.value = false
    }
  }

  fun confirmStoreActivationCode(merchantId: String, enteredCode: String) {
    viewModelScope.launch {
      _isSubmitting.value = true
      repository.confirmMerchantActivationCode(merchantId, enteredCode)
        .onSuccess { _actionMessage.value = "تمت مطابقة وتأكيد كود تفعيل المتجر بنجاح ✓" }
        .onFailure { _actionMessage.value = it.unwrapFirestoreMessage("تعذر تأكيد كود التفعيل") }
      _isSubmitting.value = false
    }
  }
}
