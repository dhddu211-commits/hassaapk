package com.hassa.feature.customer

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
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
import com.hassa.shared.models.ProductItem
import com.hassa.shared.models.SupportTicket
import com.hassa.shared.models.UserAccount
import com.hassa.shared.models.UserAddress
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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CustomerCartState(
  val merchant: MerchantStore? = null,
  val items: List<CartItem> = emptyList(),
  val couponCode: String = "",
  val couponPercent: Int = 0,
  val paymentMethod: PaymentMethod = PaymentMethod.CASH_ON_DELIVERY,
  val deliveryAddress: String = "",
  val notes: String = "",
) {
  val itemCount: Int get() = items.sumOf { it.quantity }
  val subtotalIqd: Long get() = items.sumOf { it.product.priceIqd * it.quantity }
}

class CustomerViewModel(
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
        Log.w("CustomerVM", "$tag stream error", firestoreError ?: error)
        emit(UiState.Error(error.unwrapFirestoreMessage(fallback)))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val userProfile: StateFlow<UserAccount?> = repository.observeUserProfile(currentUserId)
    .catch { if (it is CancellationException) throw it }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

  val activeZones: StateFlow<List<ZoneConfig>> = repository.observeActiveZones()
    .catch { if (it is CancellationException) throw it }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val merchantsState: StateFlow<UiState<List<MerchantStore>>> =
    repository.observeApprovedMerchants()
      .toUiStateFlow("merchants", "تعذر تحميل قائمة المتاجر")

  val ordersState: StateFlow<UiState<List<HassaOrder>>> =
    repository.observeCustomerOrders(currentUserId)
      .toUiStateFlow("orders", "تعذر تحميل طلباتك")

  val customRequestsState: StateFlow<UiState<List<CustomRequest>>> =
    repository.observeCustomerCustomRequests(currentUserId)
      .toUiStateFlow("custom_requests", "تعذر تحميل الطلبات الخاصة")

  val addressesState: StateFlow<UiState<List<UserAddress>>> =
    repository.observeUserAddresses(currentUserId)
      .toUiStateFlow("addresses", "تعذر تحميل العناوين")

  val supportTicketsState: StateFlow<UiState<List<SupportTicket>>> =
    repository.observeMySupportTickets(currentUserId)
      .toUiStateFlow("tickets", "تعذر تحميل تذاكر الدعم")

  private val _selectedZone = MutableStateFlow(NinevehZone.QAYYARAH)
  val selectedZone: StateFlow<NinevehZone> = _selectedZone.asStateFlow()

  private val _selectedCategory = MutableStateFlow<HassaCategory?>(null)
  val selectedCategory: StateFlow<HassaCategory?> = _selectedCategory.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _favoriteMerchantIds = MutableStateFlow<Set<String>>(emptySet())
  val favoriteMerchantIds: StateFlow<Set<String>> = _favoriteMerchantIds.asStateFlow()

  private val _selectedMerchant = MutableStateFlow<MerchantStore?>(null)
  val selectedMerchant: StateFlow<MerchantStore?> = _selectedMerchant.asStateFlow()

  @OptIn(ExperimentalCoroutinesApi::class)
  val selectedMerchantProducts: StateFlow<UiState<List<ProductItem>>> = _selectedMerchant
    .flatMapLatest { merchant ->
      if (merchant == null) flowOf(emptyList())
      else repository.observeAvailableProducts(merchant.id)
    }
    .toUiStateFlow("products", "تعذر تحميل منتجات المتجر")

  @OptIn(ExperimentalCoroutinesApi::class)
  val selectedMerchantOffers: StateFlow<List<MerchantOffer>> = _selectedMerchant
    .flatMapLatest { merchant ->
      if (merchant == null) flowOf(emptyList())
      else repository.observeActiveOffers(merchant.id)
    }
    .catch { if (it is CancellationException) throw it }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  private val _cart = MutableStateFlow(CustomerCartState())
  val cart: StateFlow<CustomerCartState> = _cart.asStateFlow()

  private val _actionMessage = MutableStateFlow<String?>(null)
  val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

  private val _isSubmitting = MutableStateFlow(false)
  val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

  init {
    viewModelScope.launch {
      repository.ensureUserProfile("CUSTOMER")
    }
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

  fun addToCart(merchant: MerchantStore, product: ProductItem) {
    _cart.update { current ->
      val baseItems = if (current.merchant?.id == merchant.id) current.items else emptyList()
      val existing = baseItems.firstOrNull { it.product.id == product.id }
      val nextItems = if (existing != null) {
        baseItems.map { if (it.product.id == product.id) it.copy(quantity = it.quantity + 1) else it }
      } else {
        baseItems + CartItem(product = product, quantity = 1)
      }
      current.copy(merchant = merchant, items = nextItems)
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
      )
    }
  }

  fun updateCartCheckoutFields(
    address: String? = null,
    notes: String? = null,
    paymentMethod: PaymentMethod? = null,
  ) {
    _cart.update {
      it.copy(
        deliveryAddress = address ?: it.deliveryAddress,
        notes = notes ?: it.notes,
        paymentMethod = paymentMethod ?: it.paymentMethod,
      )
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
    return HassaPricingEngine.calculateOrderPricing(
      subtotalIqd = c.subtotalIqd,
      zone = _selectedZone.value,
      couponDiscountPercent = c.couponPercent,
      commissionPercent = c.merchant?.commissionPercent ?: 12.0,
    )
  }

  fun placeOrder(onSuccess: () -> Unit) {
    val c = _cart.value
    val merchant = c.merchant ?: return
    if (c.items.isEmpty()) return
    val address = c.deliveryAddress.ifBlank { "${_selectedZone.value.nameAr} - العنوان الافتراضي" }
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.placeOrder(
        merchant = merchant,
        items = c.items.map { it.product to it.quantity },
        zone = _selectedZone.value,
        deliveryAddress = address,
        paymentMethod = c.paymentMethod,
        couponCode = c.couponCode,
        couponDiscountPercent = c.couponPercent,
        notes = c.notes,
      )
      _isSubmitting.value = false
      result.onSuccess {
        _cart.value = CustomerCartState(deliveryAddress = address)
        _actionMessage.value = "تم إرسال طلبك بنجاح! يمكنك متابعة التتبع المباشر"
        onSuccess()
      }.onFailure { err ->
        _actionMessage.value = err.localizedMessage ?: "تعذر إتمام الطلب"
      }
    }
  }

  fun submitCustomRequest(
    description: String,
    photoUriString: String,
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
          photoUrl = photoUriString,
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
        _actionMessage.value = err.localizedMessage ?: "تعذر إرسال الطلب الخاص"
      }
    }
  }

  fun respondToQuote(requestId: String, accept: Boolean) {
    viewModelScope.launch {
      repository.respondToCustomQuote(requestId, accept)
        .onSuccess {
          _actionMessage.value = if (accept) "تم قبول عرض السعر وبدء التنفيذ" else "تم رفض عرض السعر"
        }
        .onFailure { _actionMessage.value = it.localizedMessage ?: "تعذر تحديث الحالة" }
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
        _actionMessage.value = it.localizedMessage ?: "تعذر حفظ العنوان"
      }
    }
  }

  fun rateOrder(orderId: String, rating: Int, reviewText: String) {
    viewModelScope.launch {
      repository.rateDeliveredOrder(orderId, rating, reviewText)
        .onSuccess { _actionMessage.value = "شكراً لتقييمك!" }
        .onFailure { _actionMessage.value = it.localizedMessage ?: "تعذر حفظ التقييم" }
    }
  }

  fun submitSupportTicket(orderId: String, subject: String, message: String) {
    viewModelScope.launch {
      repository.submitSupportTicket("CUSTOMER", orderId, subject, message)
        .onSuccess { _actionMessage.value = "تم فتح تذكرة الدعم بنجاح" }
        .onFailure { _actionMessage.value = it.localizedMessage ?: "تعذر إرسال التذكرة" }
    }
  }

  fun updateProfile(displayName: String, phone: String, zone: NinevehZone) {
    viewModelScope.launch {
      repository.updateUserProfile(displayName, phone, zone.id)
        .onSuccess { _actionMessage.value = "تم تحديث الملف الشخصي" }
        .onFailure { _actionMessage.value = it.localizedMessage ?: "تعذر تحديث البيانات" }
    }
  }
}
