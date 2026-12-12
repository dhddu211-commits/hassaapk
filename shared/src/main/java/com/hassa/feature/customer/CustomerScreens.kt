package com.hassa.feature.customer

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.firestore.FirebaseFirestore
import com.hassa.shared.R
import com.hassa.shared.core.AppLanguage
import com.hassa.shared.core.ApprovalStatus
import com.hassa.shared.core.CustomRequestStatus
import com.hassa.shared.core.HassaAppTarget
import com.hassa.shared.core.HassaCategory
import com.hassa.shared.core.HassaPricingEngine
import com.hassa.shared.core.HassaSubscriptionConfig
import com.hassa.shared.core.HassaSubscriptionEngine
import com.hassa.shared.core.MerchantSubscriptionStatus
import com.hassa.shared.core.NinevehZone
import com.hassa.shared.core.OrderPricingBreakdown
import com.hassa.shared.core.OrderStatus
import com.hassa.shared.core.PaymentMethod
import com.hassa.shared.core.ThemeModePreference
import com.hassa.shared.core.UiState
import com.hassa.shared.core.formatTicketStatus
import com.hassa.shared.designsystem.BadgeTone
import com.hassa.shared.designsystem.HassaAdaptiveScaffold
import com.hassa.shared.designsystem.HassaAnimatedEntrance
import com.hassa.shared.designsystem.HassaCard
import com.hassa.shared.designsystem.HassaCopyableCodeRow
import com.hassa.shared.designsystem.HassaDestructiveButton
import com.hassa.shared.designsystem.HassaEmptyState
import com.hassa.shared.designsystem.HassaErrorState
import com.hassa.shared.designsystem.HassaLiveDeliveryMapCard
import com.hassa.shared.designsystem.HassaMaintenanceBanner
import com.hassa.shared.designsystem.HassaMasterCardTransferCard
import com.hassa.shared.designsystem.HassaMerchantCodeConfirmSection
import com.hassa.shared.designsystem.HassaNavItem
import com.hassa.shared.designsystem.HassaOrderTimelineStepper
import com.hassa.shared.designsystem.HassaPalette
import com.hassa.shared.designsystem.HassaPrimaryButton
import com.hassa.shared.designsystem.HassaReceiptPreviewTile
import com.hassa.shared.designsystem.HassaSearchField
import com.hassa.shared.designsystem.HassaSecondaryButton
import com.hassa.shared.designsystem.HassaSkeletonList
import com.hassa.shared.designsystem.HassaSpacing
import com.hassa.shared.designsystem.HassaStatusBadge
import com.hassa.shared.designsystem.HassaTextField
import com.hassa.shared.designsystem.HassaVerificationStepsCard
import com.hassa.shared.designsystem.HassaZoomableImageDialog
import com.hassa.shared.designsystem.HassaZoomedImageSpec
import com.hassa.shared.designsystem.LocalHassaColors
import com.hassa.shared.models.CustomRequest
import com.hassa.shared.models.HassaOrder
import com.hassa.shared.models.MerchantOffer
import com.hassa.shared.models.MerchantStore
import com.hassa.shared.models.MerchantSubscriptionPayment
import com.hassa.shared.models.ProductItem
import com.hassa.shared.models.SupportTicket
import com.hassa.shared.models.UserAddress
import com.hassa.shared.models.ZoneConfig
import com.hassa.shared.network.HassaRepository
import com.hassa.shared.notifications.HassaNotificationBellButton
import com.hassa.shared.notifications.HassaNotificationCenterSheet
import com.hassa.shared.notifications.HassaNotificationFeedTracker
import com.hassa.shared.notifications.HassaNotificationPermissionEffect
import com.hassa.shared.utilities.HassaAsyncOrDataImage
import com.hassa.shared.utilities.HassaImageEncoder
import com.hassa.shared.utilities.HassaLocationHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerAppRoot(
  currentUserId: String,
  databaseId: String,
  isOnline: Boolean,
  language: AppLanguage,
  themeMode: ThemeModePreference,
  onCycleThemeMode: () -> Unit,
  onToggleLanguage: () -> Unit,
  onSignOut: () -> Unit,
  onSwitchPortal: (() -> Unit)? = null,
) {
  val vm: CustomerViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val db = FirebaseFirestore.getInstance(databaseId)
        CustomerViewModel(HassaRepository(db), currentUserId)
      }
    },
  )

  val isAr = language == AppLanguage.ARABIC
  val merchantsState by vm.merchantsState.collectAsStateWithLifecycle()
  val ordersState by vm.ordersState.collectAsStateWithLifecycle()
  val customRequestsState by vm.customRequestsState.collectAsStateWithLifecycle()
  val addressesState by vm.addressesState.collectAsStateWithLifecycle()
  val ticketsState by vm.supportTicketsState.collectAsStateWithLifecycle()
  val activeZones by vm.activeZones.collectAsStateWithLifecycle()
  val platformConfig by vm.platformConfigState.collectAsStateWithLifecycle()
  val selectedZone by vm.selectedZone.collectAsStateWithLifecycle()
  val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
  val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
  val openOnlyFilter by vm.openOnlyFilter.collectAsStateWithLifecycle()
  val favoritesOnlyFilter by vm.favoritesOnlyFilter.collectAsStateWithLifecycle()
  val favorites by vm.favoriteMerchantIds.collectAsStateWithLifecycle()
  val selectedMerchant by vm.selectedMerchant.collectAsStateWithLifecycle()
  val productsState by vm.selectedMerchantProducts.collectAsStateWithLifecycle()
  val offers by vm.selectedMerchantOffers.collectAsStateWithLifecycle()
  val cart by vm.cart.collectAsStateWithLifecycle()
  val actionMessage by vm.actionMessage.collectAsStateWithLifecycle()
  val isSubmitting by vm.isSubmitting.collectAsStateWithLifecycle()
  val profile by vm.userProfile.collectAsStateWithLifecycle()
  val detectedLocation by vm.detectedLocation.collectAsStateWithLifecycle()
  val isDetectingLocation by vm.isDetectingLocation.collectAsStateWithLifecycle()
  val myStoresState by vm.myStoresState.collectAsStateWithLifecycle()
  val mySubscriptionsState by vm.mySubscriptionsState.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val notifTracker = remember(currentUserId, isAr) { HassaNotificationFeedTracker(HassaAppTarget.CUSTOMER, isAr) }
  val notifications by notifTracker.notifications.collectAsStateWithLifecycle()
  val unreadNotifCount = remember(notifications) { notifications.count { !it.read } }
  var showNotificationsSheet by remember { mutableStateOf(false) }

  HassaNotificationPermissionEffect()

  var selectedTab by rememberSaveable { mutableStateOf("home") }
  val navigateToTab: (String) -> Unit = { selectedTab = it }
  var showCartSheet by remember { mutableStateOf(false) }
  var showStoreActivationSheet by rememberSaveable { mutableStateOf(false) }
  var zoomedImage by remember { mutableStateOf<HassaZoomedImageSpec?>(null) }
  var trackedOrder by remember { mutableStateOf<HassaOrder?>(null) }
  var inspectedProduct by remember { mutableStateOf<ProductItem?>(null) }

  LaunchedEffect(Unit) {
    vm.detectCustomerLocation(context, applyToCart = true, silentIfDenied = true)
  }

  LaunchedEffect(ordersState, customRequestsState, ticketsState, myStoresState, mySubscriptionsState) {
    notifTracker.onCustomerStateUpdated(
      context = context,
      orders = (ordersState as? UiState.Success)?.data.orEmpty(),
      customRequests = (customRequestsState as? UiState.Success)?.data.orEmpty(),
      tickets = (ticketsState as? UiState.Success)?.data.orEmpty(),
      myStores = (myStoresState as? UiState.Success)?.data.orEmpty(),
      mySubscriptions = (mySubscriptionsState as? UiState.Success)?.data.orEmpty(),
    )
  }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(actionMessage) {
    actionMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      vm.clearMessage()
    }
  }

  if (inspectedProduct != null) {
    BackHandler { inspectedProduct = null }
  } else if (selectedMerchant != null) {
    BackHandler { vm.openMerchant(null) }
  } else if (trackedOrder != null) {
    BackHandler { trackedOrder = null }
  } else if (selectedTab != "home") {
    BackHandler { selectedTab = "home" }
  }

  val navItems = listOf(
    HassaNavItem("home", if (isAr) "الرئيسية" else "Home", Icons.Filled.Home, Icons.Outlined.Home),
    HassaNavItem("categories", if (isAr) "التصنيفات" else "Categories", Icons.Filled.Category, Icons.Outlined.Category),
    HassaNavItem("custom", if (isAr) "طلب خاص" else "Custom", Icons.Filled.ShoppingBag, Icons.Outlined.ShoppingBag),
    HassaNavItem("orders", if (isAr) "طلباتي" else "Orders", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    HassaNavItem("account", if (isAr) "حسابي" else "Account", Icons.Filled.Person, Icons.Outlined.Person),
  )

  val screenTitle = when {
    selectedMerchant != null -> selectedMerchant!!.storeName
    trackedOrder != null -> if (isAr) "تتبع الطلب المباشر" else "Live Tracking"
    else -> when (selectedTab) {
      "home" -> if (isAr) "هسّه | نينوى" else "HASSA | Nineveh"
      "categories" -> if (isAr) "التصنيفات والأسواق" else "Categories"
      "custom" -> if (isAr) "هسّه | طلب خاص" else "HASSA Custom Request"
      "orders" -> if (isAr) "الطلبات والتتبع" else "My Orders"
      else -> if (isAr) "الملف الشخصي والإعدادات" else "Profile & Settings"
    }
  }

  HassaAdaptiveScaffold(
    title = screenTitle,
    navItems = navItems,
    selectedNavId = selectedTab,
    onSelectNav = {
      vm.openMerchant(null)
      trackedOrder = null
      selectedTab = it
    },
    isOnline = isOnline,
    onBackClick = when {
      selectedMerchant != null -> { { vm.openMerchant(null) } }
      trackedOrder != null -> { { trackedOrder = null } }
      else -> null
    },
    topBarActions = {
      if (onSwitchPortal != null) {
        TextButton(onClick = onSwitchPortal) {
          Text(if (isAr) "البوابة" else "Portal", style = MaterialTheme.typography.labelLarge)
        }
      }
      HassaNotificationBellButton(
        unreadCount = unreadNotifCount,
        isAr = isAr,
        onClick = { showNotificationsSheet = true },
      )
      IconButton(onClick = vm::retry) {
        Icon(Icons.Default.Refresh, contentDescription = if (isAr) "تحديث" else "Refresh")
      }
      IconButton(onClick = { showCartSheet = true }, modifier = Modifier.testTag("open_cart_button")) {
        BadgedBox(
          badge = {
            if (cart.itemCount > 0) {
              Badge(containerColor = HassaPalette.PrimaryYellow, contentColor = HassaPalette.Navy) {
                Text("${cart.itemCount}")
              }
            }
          },
        ) {
          Icon(Icons.Default.ShoppingCart, contentDescription = if (isAr) "السلة" else "Cart")
        }
      }
    },
    floatingActionButton = {
      if (cart.itemCount > 0 && !showCartSheet) {
        FloatingActionButton(
          onClick = { showCartSheet = true },
          containerColor = HassaPalette.PrimaryYellow,
          contentColor = HassaPalette.Navy,
          modifier = Modifier.testTag("cart_fab"),
        ) {
          Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.ShoppingCart, contentDescription = if (isAr) "عرض السلة" else "View Cart")
            Spacer(Modifier.width(8.dp))
            Text("${cart.itemCount} • ${HassaPricingEngine.formatIqd(cart.subtotalIqd, isAr)}")
          }
        }
      }
    },
    snackbarHost = { SnackbarHost(snackbarHostState) },
  ) { _ ->
    Column(modifier = Modifier.fillMaxSize()) {
      HassaMaintenanceBanner(
        visible = platformConfig?.serviceEnabled == false,
        message = platformConfig?.maintenanceMessageAr.orEmpty(),
      )
      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        AnimatedContent(
          targetState = Triple(selectedMerchant, trackedOrder, selectedTab),
          contentKey = { (m, o, t) -> "${m?.id}_${o?.id}_$t" },
          transitionSpec = {
            fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(140))
          },
          label = "customer_route_transition",
        ) { (curMerchant, curTrackedOrder, selectedTab) ->
          when {
            curMerchant != null -> {
              MerchantStorefrontView(
                merchant = curMerchant,
                productsState = productsState,
                offers = offers,
                isFavorite = curMerchant.id in favorites,
                isAr = isAr,
                onToggleFavorite = { vm.toggleFavorite(curMerchant.id) },
                onInspectProduct = { inspectedProduct = it },
                onAddToCart = { product -> vm.addToCart(curMerchant, product) },
                onRetry = vm::retry,
              )
            }
            curTrackedOrder != null -> {
              val liveOrder = (ordersState as? UiState.Success)?.data?.firstOrNull { it.id == curTrackedOrder.id } ?: curTrackedOrder
              val allStores = (merchantsState as? UiState.Success)?.data.orEmpty()
              OrderTrackingDetailView(
                order = liveOrder,
                isSubmitting = isSubmitting,
                isAr = isAr,
                onInspectReceipt = { zoomedImage = it },
                onCancelOrder = { vm.cancelOrder(liveOrder.id) },
                onReorder = {
                  vm.openStoreForReorder(liveOrder, allStores) {
                    trackedOrder = null
                  }
                },
                onRateOrder = { rating, review -> vm.rateOrder(liveOrder.id, rating, review) },
              )
            }
            else -> when (selectedTab) {
            "home" -> CustomerHomeTab(
              selectedZone = selectedZone,
              activeZones = activeZones,
              selectedCategory = selectedCategory,
              searchQuery = searchQuery,
              openOnlyFilter = openOnlyFilter,
              favoritesOnlyFilter = favoritesOnlyFilter,
              merchantsState = merchantsState,
              myStores = (myStoresState as? UiState.Success)?.data.orEmpty(),
              favorites = favorites,
              detectedLocation = detectedLocation,
              isDetectingLocation = isDetectingLocation,
              isAr = isAr,
              liveFeeForZone = vm::liveFeeForZone,
              onSelectZone = vm::selectZone,
              onDetectLocation = { vm.detectCustomerLocation(context, applyToCart = true) },
              onSelectCategory = vm::selectCategory,
              onSearchChange = vm::setSearchQuery,
              onToggleOpenOnly = vm::toggleOpenOnlyFilter,
              onToggleFavoritesOnly = vm::toggleFavoritesOnlyFilter,
              onOpenMerchant = vm::openMerchant,
              onToggleFavorite = vm::toggleFavorite,
              onOpenCustomRequest = { navigateToTab("custom") },
              onOpenStoreActivation = { showStoreActivationSheet = true },
              onRetry = vm::retry,
            )
            "categories" -> CustomerCategoriesTab(
              selectedCategory = selectedCategory,
              merchantsState = merchantsState,
              favorites = favorites,
              isAr = isAr,
              onSelectCategory = vm::selectCategory,
              onOpenMerchant = vm::openMerchant,
              onToggleFavorite = vm::toggleFavorite,
              onRetry = vm::retry,
            )
            "custom" -> CustomerCustomRequestTab(
              selectedZone = selectedZone,
              requestsState = customRequestsState,
              addressesState = addressesState,
              isSubmitting = isSubmitting,
              isAr = isAr,
              onSubmit = { desc, photo, store, zone, address, qty, weight, notes, done ->
                vm.submitCustomRequest(desc, photo, store, zone, address, qty, weight, notes, done)
              },
              onRespondQuote = vm::respondToQuote,
              onRetry = vm::retry,
            )
            "orders" -> CustomerOrdersTab(
              ordersState = ordersState,
              isAr = isAr,
              onTrackOrder = { trackedOrder = it },
              onExploreStores = { navigateToTab("home") },
              onRetry = vm::retry,
            )
            else -> CustomerAccountTab(
              profileName = profile?.displayName ?: "",
              profilePhone = profile?.phone ?: "",
              selectedZone = selectedZone,
              addressesState = addressesState,
              ticketsState = ticketsState,
              myStores = (myStoresState as? UiState.Success)?.data.orEmpty(),
              themeMode = themeMode,
              language = language,
              onUpdateProfile = vm::updateProfile,
              onAddAddress = vm::addAddress,
              onSubmitTicket = vm::submitSupportTicket,
              onOpenStoreActivation = { showStoreActivationSheet = true },
              onCycleThemeMode = onCycleThemeMode,
              onToggleLanguage = onToggleLanguage,
              onSignOut = onSignOut,
            )
            }
          }
        }
      }
    }
  }

  if (inspectedProduct != null && selectedMerchant != null) {
    ModalBottomSheet(onDismissRequest = { inspectedProduct = null }) {
      ProductDetailSheet(
        product = inspectedProduct!!,
        isAr = isAr,
        onAddMultiple = { qty ->
          repeat(qty) {
            vm.addToCart(selectedMerchant!!, inspectedProduct!!)
          }
          inspectedProduct = null
        },
      )
    }
  }

  if (showCartSheet) {
    val savedAddresses = (addressesState as? UiState.Success)?.data.orEmpty()
    ModalBottomSheet(onDismissRequest = { showCartSheet = false }) {
      CustomerCartCheckoutSheet(
        cart = cart,
        pricing = vm.currentPricingBreakdown(),
        selectedZone = selectedZone,
        liveDeliveryFeeIqd = vm.liveFeeForZone(selectedZone),
        offers = offers,
        savedAddresses = savedAddresses,
        detectedLocation = detectedLocation,
        isDetectingLocation = isDetectingLocation,
        isSubmitting = isSubmitting,
        isAr = isAr,
        onUpdateQty = vm::updateCartQty,
        onUpdateFields = vm::updateCartCheckoutFields,
        onApplySavedAddress = vm::applySavedAddress,
        onDetectLocation = { vm.detectCustomerLocation(context, applyToCart = true) },
        onApplyCoupon = { code -> vm.applyCoupon(code, offers) },
        onPlaceOrder = {
          vm.placeOrder {
            showCartSheet = false
            selectedTab = "orders"
          }
        },
      )
    }
  }

  if (showStoreActivationSheet) {
    ModalBottomSheet(onDismissRequest = { showStoreActivationSheet = false }) {
      CustomerStoreActivationSheet(
        profileName = profile?.displayName.orEmpty(),
        profilePhone = profile?.phone.orEmpty(),
        defaultZone = selectedZone,
        myStores = (myStoresState as? UiState.Success)?.data.orEmpty(),
        mySubscriptions = (mySubscriptionsState as? UiState.Success)?.data.orEmpty(),
        isSubmitting = isSubmitting,
        isAr = isAr,
        onInspectReceipt = { zoomedImage = it },
        onSubmitNewStoreWithProof = { ownerName, storeName, phone, cat, zone, addr, senderName, senderCard, ref, receiptUri ->
          vm.submitStoreActivationFromCustomer(
            ownerName = ownerName,
            storeName = storeName,
            phone = phone,
            category = cat,
            zone = zone,
            address = addr,
            senderName = senderName,
            senderCardOrPhone = senderCard,
            transferReference = ref,
            receiptImageUrl = receiptUri,
          )
        },
        onSubmitExistingProof = { store, senderName, senderCard, ref, receiptUri ->
          vm.submitExistingStoreActivationProof(
            store = store,
            senderName = senderName,
            senderCardOrPhone = senderCard,
            transferReference = ref,
            receiptImageUrl = receiptUri,
          )
        },
        onConfirmCode = vm::confirmStoreActivationCode,
      )
    }
  }

  if (showNotificationsSheet) {
    HassaNotificationCenterSheet(
      notifications = notifications,
      isAr = isAr,
      onMarkAllRead = notifTracker::markAllRead,
      onClearAll = notifTracker::clearAll,
      onDismiss = { showNotificationsSheet = false },
    )
  }

  zoomedImage?.let { spec ->
    HassaZoomableImageDialog(
      spec = spec,
      isAr = isAr,
      onDismiss = { zoomedImage = null },
    )
  }
}

@Composable
private fun CustomerHomeTab(
  selectedZone: NinevehZone,
  activeZones: List<ZoneConfig>,
  selectedCategory: HassaCategory?,
  searchQuery: String,
  openOnlyFilter: Boolean,
  favoritesOnlyFilter: Boolean,
  merchantsState: UiState<List<MerchantStore>>,
  myStores: List<MerchantStore>,
  favorites: Set<String>,
  detectedLocation: DetectedCustomerLocation?,
  isDetectingLocation: Boolean,
  isAr: Boolean,
  liveFeeForZone: (NinevehZone) -> Long,
  onSelectZone: (NinevehZone) -> Unit,
  onDetectLocation: () -> Unit,
  onSelectCategory: (HassaCategory?) -> Unit,
  onSearchChange: (String) -> Unit,
  onToggleOpenOnly: () -> Unit,
  onToggleFavoritesOnly: () -> Unit,
  onOpenMerchant: (MerchantStore) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onOpenCustomRequest: () -> Unit,
  onOpenStoreActivation: () -> Unit,
  onRetry: () -> Unit,
) {
  val context = LocalContext.current
  val colors = LocalHassaColors.current
  val homeLocationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { perms ->
    val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    if (granted) onDetectLocation()
  }
  val availableZones = remember(activeZones) {
    if (activeZones.isEmpty()) {
      NinevehZone.entries
    } else {
      val ids = activeZones.map { it.id }.toSet()
      NinevehZone.entries.filter { it.id in ids }.ifEmpty { NinevehZone.entries }
    }
  }

  LazyColumn(
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.lg),
    modifier = Modifier.fillMaxSize(),
  ) {
    item {
      HassaAnimatedEntrance(index = 0) {
        HassaCard(containerColor = colors.navyBanner) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isAr) "هسّه.. طلبك ببابك!" else "HASSA.. At Your Door!",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = HassaPalette.PrimaryYellow,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = if (isAr) "نغطي القيارة، الجدعة، جنوب الموصل والقرى القريبة" else "Serving Al-Qayyarah, Al-Jada'a, South Mosul & nearby villages",
                style = MaterialTheme.typography.bodySmall,
                color = HassaPalette.White,
              )
            }
            Spacer(Modifier.width(10.dp))
            Image(
              painter = painterResource(id = R.drawable.img_hassa_hero),
              contentDescription = "هسّه نينوى",
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(80.dp).clip(RoundedCornerShape(12.dp)),
            )
          }
        }
      }
    }

    item {
      Text(
        text = if (isAr) "منطقة التوصيل في نينوى" else "Nineveh Delivery Zone",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = colors.textPrimary,
      )
      Spacer(Modifier.height(HassaSpacing.sm))
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(availableZones, key = { it.id }) { zone ->
          val active = zone == selectedZone
          val zoneFee = liveFeeForZone(zone)
          FilterChip(
            selected = active,
            onClick = { onSelectZone(zone) },
            label = {
              Text(
                if (isAr) "${zone.nameAr} (${HassaPricingEngine.formatIqd(zoneFee, true)})"
                else "${zone.nameEn} (${HassaPricingEngine.formatIqd(zoneFee, false)})",
              )
            },
            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = HassaPalette.PrimaryYellow,
              selectedLabelColor = HassaPalette.Navy,
            ),
          )
        }
      }
      Spacer(Modifier.height(HassaSpacing.sm))
      HassaCard(containerColor = colors.surfaceVariant) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              Icons.Default.MyLocation,
              contentDescription = null,
              tint = if (detectedLocation != null) colors.success else colors.secondaryTextAccessible,
              modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (detectedLocation != null) {
                  if (isAr) "موقعك الحالي التلقائي" else "Auto-Detected Location"
                } else {
                  if (isAr) "تحديد موقعك تلقائياً للتوصيل الدقيق" else "Auto-Detect Delivery Location"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              )
              Text(
                text = detectedLocation?.areaLabel ?: if (isAr) {
                  "اضغط لتحديد موقعك على خرائط جوجل وإظهاره للكابتن"
                } else {
                  "Tap to detect your GPS pin for the Captain"
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Spacer(Modifier.width(8.dp))
          HassaSecondaryButton(
            text = when {
              isDetectingLocation -> if (isAr) "جارٍ..." else "..."
              detectedLocation != null -> if (isAr) "تحديث" else "Refresh"
              else -> if (isAr) "تحديد" else "Locate"
            },
            enabled = !isDetectingLocation,
            testTag = "home_auto_locate_button",
            onClick = {
              if (HassaLocationHelper.hasLocationPermission(context)) {
                onDetectLocation()
              } else {
                homeLocationLauncher.launch(
                  arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                )
              }
            },
          )
        }
      }
    }

    item {
      HassaSearchField(
        query = searchQuery,
        onQueryChange = onSearchChange,
        placeholder = if (isAr) "ابحث عن مطعم، متجر، أو منتج..." else "Search stores or products...",
        testTag = "customer_search_input",
      )
    }

    item {
      HassaAnimatedEntrance(index = 1) {
        HassaCard(onClick = onOpenCustomRequest, containerColor = colors.surface) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
              painter = painterResource(id = R.drawable.img_custom_request),
              contentDescription = "طلب خاص",
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(HassaSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isAr) "ما لكيت غرضك؟ جرّب الطلب الخاص!" else "Need anything else? Custom Request!",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
              )
              Text(
                text = if (isAr) "اوصف طلبك مع صورة واستلم عرض السعر من الإدارة" else "Describe your item and receive a quick quote",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
              )
            }
            HassaStatusBadge(text = "HASSA", tone = BadgeTone.PRIMARY)
          }
        }
      }
    }

    item {
      val ownedStore = myStores.firstOrNull()
      val effSub = HassaSubscriptionEngine.effectiveStatus(ownedStore)
      HassaCard(
        onClick = onOpenStoreActivation,
        containerColor = colors.surfaceVariant,
        modifier = Modifier.testTag("open_customer_store_activation_button"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Default.UploadFile,
            contentDescription = if (isAr) "رفع صورة دليل الوصل لتفعيل المتجر" else "Upload receipt proof for store activation",
            tint = colors.secondaryTextAccessible,
            modifier = Modifier.size(30.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (isAr) "إرسال دليل الوصل وتفعيل المتجر للإدارة" else "Upload Store Receipt Proof to Admin",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = colors.textPrimary,
            )
            Text(
              text = if (ownedStore == null) {
                if (isAr) "تحويل يدوي على الماستركارد ${HassaSubscriptionConfig.MASTERCARD_NUMBER} ورفع صورة الوصل لتفعيل المتجر من الإدارة" else "Manual card transfer + receipt upload for Admin activation"
              } else {
                "${ownedStore.storeName} • ${if (isAr) effSub.labelAr else effSub.labelEn}"
              },
              style = MaterialTheme.typography.bodySmall,
              color = colors.textSecondary,
            )
          }
          HassaStatusBadge(
            text = when {
              ownedStore == null -> if (isAr) "رفع الوصل" else "Upload"
              effSub == MerchantSubscriptionStatus.ACTIVE && ownedStore.approvalStatus == ApprovalStatus.APPROVED.name -> if (isAr) "مفعّل ✓" else "Active ✓"
              effSub == MerchantSubscriptionStatus.PENDING_VERIFICATION -> if (isAr) "بانتظار الإدارة" else "Pending"
              else -> if (isAr) "تفعيل" else "Activate"
            },
            tone = when {
              ownedStore != null && HassaSubscriptionEngine.canStoreOperate(ownedStore) -> BadgeTone.SUCCESS
              effSub == MerchantSubscriptionStatus.PENDING_VERIFICATION -> BadgeTone.WARNING
              else -> BadgeTone.INFO
            },
          )
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = openOnlyFilter,
              onClick = onToggleOpenOnly,
              label = { Text(if (isAr) "مفتوح الآن" else "Open Now") },
            )
          }
          item {
            FilterChip(
              selected = favoritesOnlyFilter,
              onClick = onToggleFavoritesOnly,
              label = { Text(if (isAr) "المفضلة (${favorites.size})" else "Favorites (${favorites.size})") },
              leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp)) },
            )
          }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(HassaCategory.entries, key = { it.id }) { cat ->
            val selected = selectedCategory == cat
            FilterChip(
              selected = selected,
              onClick = { onSelectCategory(cat) },
              label = { Text(if (isAr) cat.nameAr else cat.nameEn) },
            )
          }
        }
      }
    }

    when (merchantsState) {
      is UiState.Loading -> item { HassaSkeletonList(count = 3) }
      is UiState.Error -> item {
        HassaErrorState(
          title = if (isAr) "تعذر تحميل المتاجر" else "Unable to load stores",
          message = merchantsState.message,
          onRetry = onRetry,
        )
      }
      is UiState.Success -> {
        val filtered = merchantsState.data.filter { store ->
          val catOk = selectedCategory == null || store.categoryId == selectedCategory.id
          val openOk = !openOnlyFilter || store.openNow
          val favOk = !favoritesOnlyFilter || store.id in favorites
          val queryOk = searchQuery.isBlank() ||
            store.storeName.contains(searchQuery, ignoreCase = true) ||
            store.description.contains(searchQuery, ignoreCase = true)
          catOk && openOk && favOk && queryOk
        }
        if (filtered.isEmpty()) {
          item {
            HassaEmptyState(
              title = if (isAr) "لا توجد متاجر مطابقة حالياً" else "No matching stores",
              message = if (isAr) "يمكنك إرسال طلب خاص أو تعديل الفلاتر الحالية" else "Try another filter or submit a Custom Request",
              ctaText = if (isAr) "إرسال طلب خاص" else "Custom Request",
              onCtaClick = onOpenCustomRequest,
            )
          }
        } else {
          itemsIndexed(filtered, key = { idx, store -> store.id.ifBlank { "store_$idx" } }) { idx, store ->
            HassaAnimatedEntrance(index = idx) {
              MerchantRowCard(
                store = store,
                isFavorite = store.id in favorites,
                isAr = isAr,
                onClick = { onOpenMerchant(store) },
                onToggleFavorite = { onToggleFavorite(store.id) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MerchantRowCard(
  store: MerchantStore,
  isFavorite: Boolean,
  isAr: Boolean,
  onClick: () -> Unit,
  onToggleFavorite: () -> Unit,
) {
  val colors = LocalHassaColors.current
  HassaCard(onClick = onClick) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        HassaAsyncOrDataImage(
          imageSource = store.logoUrl,
          contentDescription = store.storeName,
          fallbackIcon = Icons.Default.Storefront,
          modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(14.dp)),
          placeholderBg = HassaPalette.PrimaryYellow.copy(alpha = 0.2f),
        )
        Spacer(Modifier.width(HassaSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = store.storeName,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${HassaCategory.fromId(store.categoryId).let { if (isAr) it.nameAr else it.nameEn }} • ${NinevehZone.fromId(store.zoneId).let { if (isAr) it.nameAr else it.nameEn }}",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
          )
          Spacer(Modifier.height(4.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            HassaStatusBadge(
              text = if (store.openNow) (if (isAr) "مفتوح الآن" else "Open") else (if (isAr) "مغلق" else "Closed"),
              tone = if (store.openNow) BadgeTone.SUCCESS else BadgeTone.NEUTRAL,
            )
            Text("★ ${store.ratingAvg}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
          }
        }
      }
      IconButton(onClick = onToggleFavorite) {
        Icon(
          imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
          contentDescription = if (isAr) "مفضلة" else "Favorite",
          tint = if (isFavorite) colors.error else colors.textSecondary,
        )
      }
    }
  }
}

@Composable
private fun MerchantStorefrontView(
  merchant: MerchantStore,
  productsState: UiState<List<ProductItem>>,
  offers: List<MerchantOffer>,
  isFavorite: Boolean,
  isAr: Boolean,
  onToggleFavorite: () -> Unit,
  onInspectProduct: (ProductItem) -> Unit,
  onAddToCart: (ProductItem) -> Unit,
  onRetry: () -> Unit,
) {
  val colors = LocalHassaColors.current
  LazyColumn(
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
    modifier = Modifier.fillMaxSize(),
  ) {
    item {
      HassaCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          HassaAsyncOrDataImage(
            imageSource = merchant.logoUrl,
            contentDescription = merchant.storeName,
            fallbackIcon = Icons.Default.Storefront,
            modifier = Modifier
              .size(64.dp)
              .clip(RoundedCornerShape(14.dp)),
            placeholderBg = HassaPalette.PrimaryYellow.copy(alpha = 0.2f),
          )
          Spacer(Modifier.width(HassaSpacing.md))
          Column(modifier = Modifier.weight(1f)) {
            Text(merchant.storeName, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
            Text("${merchant.address} • ${NinevehZone.fromId(merchant.zoneId).let { if (isAr) it.nameAr else it.nameEn }}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              HassaStatusBadge(
                text = if (merchant.openNow) (if (isAr) "يستقبل الطلبات" else "Accepting Orders") else (if (isAr) "مغلق مؤقتاً" else "Closed"),
                tone = if (merchant.openNow) BadgeTone.SUCCESS else BadgeTone.NEUTRAL,
              )
              Text(merchant.workingHours, style = MaterialTheme.typography.labelSmall, color = colors.secondaryTextAccessible)
            }
            if (merchant.description.isNotBlank()) {
              Spacer(Modifier.height(6.dp))
              Text(merchant.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
          }
          IconButton(onClick = onToggleFavorite) {
            Icon(
              if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
              contentDescription = if (isAr) "مفضلة" else "Favorite",
              tint = if (isFavorite) colors.error else colors.textSecondary,
            )
          }
        }
      }
    }

    if (offers.isNotEmpty()) {
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          itemsIndexed(offers, key = { idx, offer -> offer.id.ifBlank { "offer_$idx" } }) { _, offer ->
            HassaCard(containerColor = HassaPalette.PrimaryYellow.copy(alpha = 0.16f)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.LocalOffer, contentDescription = null, tint = colors.secondaryTextAccessible, modifier = Modifier.size(18.dp))
                Column {
                  Text("${offer.title} (${offer.code})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                  Text(
                    if (isAr) "خصم ${offer.discountPercent}% للطلبات فوق ${HassaPricingEngine.formatIqd(offer.minOrderIqd, true)}"
                    else "${offer.discountPercent}% off over ${HassaPricingEngine.formatIqd(offer.minOrderIqd, false)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                  )
                }
              }
            }
          }
        }
      }
    }

    when (productsState) {
      is UiState.Loading -> item { HassaSkeletonList(count = 3) }
      is UiState.Error -> item {
        HassaErrorState(
          title = if (isAr) "تعذر تحميل المنتجات" else "Unable to load products",
          message = productsState.message,
          onRetry = onRetry,
        )
      }
      is UiState.Success -> {
        if (productsState.data.isEmpty()) {
          item {
            HassaEmptyState(
              title = if (isAr) "لا توجد منتجات متاحة حالياً" else "No products yet",
              message = if (isAr) "تحقق لاحقاً أو استخدم ميزة الطلب الخاص" else "Check back soon or use Custom Request",
            )
          }
        } else {
          itemsIndexed(productsState.data, key = { idx, product -> product.id.ifBlank { "cprod_$idx" } }) { idx, product ->
            HassaAnimatedEntrance(index = idx) {
              HassaCard(onClick = { onInspectProduct(product) }) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  HassaAsyncOrDataImage(
                    imageSource = product.imageUrl,
                    contentDescription = product.name,
                    fallbackIcon = Icons.Default.ShoppingBag,
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)),
                  )
                  Spacer(Modifier.width(HassaSpacing.md))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      product.name,
                      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (product.description.isNotBlank()) {
                      Text(
                        product.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    if (product.optionsSummary.isNotBlank()) {
                      Text(
                        product.optionsSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.info,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                      text = HassaPricingEngine.formatIqd(product.priceIqd, isAr),
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                      color = colors.secondaryTextAccessible,
                    )
                  }
                  Spacer(Modifier.width(8.dp))
                  HassaPrimaryButton(
                    text = if (isAr) "أضف" else "Add",
                    icon = Icons.Default.AddShoppingCart,
                    enabled = product.stockQty > 0L,
                    onClick = { onAddToCart(product) },
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ProductDetailSheet(
  product: ProductItem,
  isAr: Boolean,
  onAddMultiple: (Int) -> Unit,
) {
  val colors = LocalHassaColors.current
  var qty by remember(product.id) { mutableIntStateOf(1) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
  ) {
    HassaAsyncOrDataImage(
      imageSource = product.imageUrl,
      contentDescription = product.name,
      fallbackIcon = Icons.Default.ShoppingBag,
      modifier = Modifier
        .fillMaxWidth()
        .height(210.dp)
        .clip(RoundedCornerShape(16.dp)),
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = product.name,
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        modifier = Modifier.weight(1f),
      )
      HassaStatusBadge(
        text = if (product.stockQty > 0) (if (isAr) "متوفر (${product.stockQty})" else "In stock (${product.stockQty})") else (if (isAr) "نفذ" else "Out"),
        tone = if (product.stockQty > 0) BadgeTone.SUCCESS else BadgeTone.ERROR,
      )
    }
    if (product.description.isNotBlank()) {
      Text(product.description, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
    }
    if (product.optionsSummary.isNotBlank()) {
      Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
          text = if (isAr) "الخيارات: ${product.optionsSummary}" else "Options: ${product.optionsSummary}",
          style = MaterialTheme.typography.bodySmall,
          modifier = Modifier.padding(10.dp),
        )
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = HassaPricingEngine.formatIqd(product.priceIqd * qty, isAr),
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = colors.secondaryTextAccessible,
      )
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { if (qty > 1) qty-- }) {
          Icon(Icons.Default.Remove, contentDescription = if (isAr) "إنقاص" else "Decrease")
        }
        Text("$qty", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        IconButton(onClick = { if (qty < product.stockQty.coerceAtLeast(1L)) qty++ }) {
          Icon(Icons.Default.Add, contentDescription = if (isAr) "زيادة" else "Increase")
        }
      }
    }
    HassaPrimaryButton(
      text = if (isAr) "إضافة $qty إلى السلة" else "Add $qty to Cart",
      icon = Icons.Default.AddShoppingCart,
      enabled = product.stockQty > 0L,
      modifier = Modifier.fillMaxWidth(),
      onClick = { onAddMultiple(qty) },
    )
    Spacer(Modifier.height(HassaSpacing.md))
  }
}

@Composable
private fun CustomerCategoriesTab(
  selectedCategory: HassaCategory?,
  merchantsState: UiState<List<MerchantStore>>,
  favorites: Set<String>,
  isAr: Boolean,
  onSelectCategory: (HassaCategory?) -> Unit,
  onOpenMerchant: (MerchantStore) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onRetry: () -> Unit,
) {
  val colors = LocalHassaColors.current
  LazyColumn(
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
    modifier = Modifier.fillMaxSize(),
  ) {
    item {
      Text(
        text = if (isAr) "جميع تصنيفات هسّه (14 قسماً)" else "All 14 HASSA Categories",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
      )
    }
    itemsIndexed(HassaCategory.entries.chunked(2), key = { idx, _ -> "cat_row_$idx" }) { _, pair ->
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(HassaSpacing.md)) {
        pair.forEach { cat ->
          val active = selectedCategory == cat
          HassaCard(
            onClick = { onSelectCategory(cat) },
            containerColor = if (active) HassaPalette.PrimaryYellow else colors.surface,
            modifier = Modifier.weight(1f),
          ) {
            Text(
              text = if (isAr) cat.nameAr else cat.nameEn,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
              color = if (active) HassaPalette.Navy else colors.textPrimary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        if (pair.size == 1) Spacer(Modifier.weight(1f))
      }
    }
    if (selectedCategory != null) {
      when (merchantsState) {
        is UiState.Loading -> item { HassaSkeletonList(count = 2) }
        is UiState.Error -> item {
          HassaErrorState(
            title = if (isAr) "تعذر تحميل المتاجر" else "Store load error",
            message = merchantsState.message,
            onRetry = onRetry,
          )
        }
        is UiState.Success -> {
          val list = merchantsState.data.filter { it.categoryId == selectedCategory.id }
          item { Spacer(Modifier.height(HassaSpacing.sm)) }
          if (list.isEmpty()) {
            item {
              HassaEmptyState(
                title = if (isAr) "لا توجد متاجر في هذا القسم حالياً" else "No stores in this category yet",
                message = if (isAr) "يمكنك اختيار تصنيف آخر أو إرسال طلب خاص." else "Try another category or send a custom request.",
              )
            }
          } else {
            itemsIndexed(list, key = { idx, store -> store.id.ifBlank { "catstore_$idx" } }) { _, store ->
              MerchantRowCard(
                store = store,
                isFavorite = store.id in favorites,
                isAr = isAr,
                onClick = { onOpenMerchant(store) },
                onToggleFavorite = { onToggleFavorite(store.id) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CustomerCustomRequestTab(
  selectedZone: NinevehZone,
  requestsState: UiState<List<CustomRequest>>,
  addressesState: UiState<List<UserAddress>>,
  isSubmitting: Boolean,
  isAr: Boolean,
  onSubmit: (String, String, String, NinevehZone, String, Int, Double, String, () -> Unit) -> Unit,
  onRespondQuote: (String, Boolean) -> Unit,
  onRetry: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val colors = LocalHassaColors.current
  var description by remember { mutableStateOf("") }
  var knownMerchant by remember { mutableStateOf("") }
  var dropoffAddress by remember { mutableStateOf("") }
  var quantityText by remember { mutableStateOf("1") }
  var weightText by remember { mutableStateOf("1.5") }
  var notes by remember { mutableStateOf("") }
  var encodedPhotoDataUri by remember { mutableStateOf("") }
  var isEncodingPhoto by remember { mutableStateOf(false) }

  val savedAddresses = (addressesState as? UiState.Success)?.data.orEmpty()

  // Zero-permission Android Photo Picker (Play Policy compliant) + Base64 JPEG compression for Firestore sync
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      isEncodingPhoto = true
      scope.launch {
        encodedPhotoDataUri = HassaImageEncoder.encodeUriToDataUri(context, uri).orEmpty()
        isEncodingPhoto = false
      }
    }
  }

  LazyColumn(
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.lg),
    modifier = Modifier.fillMaxSize(),
  ) {
    item {
      HassaCard {
        Text(
          text = if (isAr) "طلب هسّه الخاص — اطلب أي غرض تحتاجه" else "HASSA Custom Request",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = if (isAr) "أدخل تفاصيل الغرض وموقع الشراء والتسليم، وسيرسل لك فريق هسّه عرض السعر فوراً." else "Enter item details and locations for an instant quote.",
          style = MaterialTheme.typography.bodySmall,
          color = colors.textSecondary,
        )
        Spacer(Modifier.height(HassaSpacing.md))
        HassaTextField(
          value = description,
          onValueChange = { description = it },
          label = "وصف الطلب المطلوب *",
          placeholder = "مثال: قطعة غيار سيارة أو مستلزمات مكتبية",
          singleLine = false,
        )
        Spacer(Modifier.height(HassaSpacing.md))
        HassaTextField(
          value = knownMerchant,
          onValueChange = { knownMerchant = it },
          label = "اسم المتجر أو السوق (اختياري)",
          placeholder = "مثال: شارع السوق الكبير - القيارة",
        )
        Spacer(Modifier.height(HassaSpacing.md))
        if (savedAddresses.isNotEmpty()) {
          Text(if (isAr) "اختر من عناوينك المحفوظة:" else "Saved addresses:", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
          Spacer(Modifier.height(4.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(savedAddresses, key = { idx, addr -> addr.id.ifBlank { "caddr_$idx" } }) { _, addr ->
              FilterChip(
                selected = dropoffAddress.contains(addr.areaName, ignoreCase = true) && addr.areaName.isNotBlank(),
                onClick = {
                  dropoffAddress = listOf(addr.areaName, addr.streetDetails).filter { it.isNotBlank() }.joinToString(" - ")
                },
                label = { Text(addr.label.ifBlank { addr.areaName }) },
              )
            }
          }
          Spacer(Modifier.height(6.dp))
        }
        HassaTextField(
          value = dropoffAddress,
          onValueChange = { dropoffAddress = it },
          label = "عنوان التسليم *",
          placeholder = "${selectedZone.nameAr} - اسم الحي ونقطة دالة",
        )
        Spacer(Modifier.height(HassaSpacing.md))
        Row(horizontalArrangement = Arrangement.spacedBy(HassaSpacing.md)) {
          HassaTextField(
            value = quantityText,
            onValueChange = { quantityText = it },
            label = "الكمية",
            keyboardType = KeyboardType.Number,
            modifier = Modifier.weight(1f),
          )
          HassaTextField(
            value = weightText,
            onValueChange = { weightText = it },
            label = "الوزن التقريبي (كغم)",
            keyboardType = KeyboardType.Decimal,
            modifier = Modifier.weight(1f),
          )
        }
        Spacer(Modifier.height(HassaSpacing.md))
        HassaTextField(
          value = notes,
          onValueChange = { notes = it },
          label = "ملاحظات إضافية",
          singleLine = false,
        )
        Spacer(Modifier.height(HassaSpacing.md))
        Row(
          horizontalArrangement = Arrangement.spacedBy(HassaSpacing.sm),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          HassaSecondaryButton(
            text = when {
              isEncodingPhoto -> if (isAr) "جارٍ تجهيز الصورة..." else "Processing..."
              encodedPhotoDataUri.isBlank() -> if (isAr) "إرفاق صورة توضيحية" else "Attach Photo"
              else -> if (isAr) "تغيير الصورة ✓" else "Change Photo ✓"
            },
            icon = Icons.Default.PhotoLibrary,
            enabled = !isEncodingPhoto,
            onClick = {
              photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            modifier = Modifier.weight(1f),
          )
          if (encodedPhotoDataUri.isNotBlank()) {
            IconButton(onClick = { encodedPhotoDataUri = "" }) {
              Icon(Icons.Default.Close, contentDescription = if (isAr) "حذف الصورة" else "Remove photo", tint = colors.error)
            }
          }
        }
        if (isEncodingPhoto) {
          Spacer(Modifier.height(8.dp))
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(if (isAr) "يتم ضغط الصورة لرفعها..." else "Compressing photo...", style = MaterialTheme.typography.bodySmall)
          }
        } else if (encodedPhotoDataUri.isNotBlank()) {
          Spacer(Modifier.height(8.dp))
          HassaAsyncOrDataImage(
            imageSource = encodedPhotoDataUri,
            contentDescription = if (isAr) "معاينة الصورة المرفقة" else "Attached photo preview",
            fallbackIcon = Icons.Default.PhotoLibrary,
            modifier = Modifier
              .fillMaxWidth()
              .height(140.dp)
              .clip(RoundedCornerShape(12.dp)),
          )
        }
        Spacer(Modifier.height(HassaSpacing.lg))
        HassaPrimaryButton(
          text = if (isAr) "إرسال الطلب الخاص للإدارة" else "Send Custom Request",
          loading = isSubmitting,
          enabled = !isEncodingPhoto,
          modifier = Modifier.fillMaxWidth(),
          testTag = "submit_custom_request_button",
          onClick = {
            onSubmit(
              description,
              encodedPhotoDataUri,
              knownMerchant,
              selectedZone,
              dropoffAddress,
              quantityText.toIntOrNull() ?: 1,
              weightText.toDoubleOrNull() ?: 1.0,
              notes,
            ) {
              description = ""
              notes = ""
              encodedPhotoDataUri = ""
            }
          },
        )
      }
    }

    item {
      Text(
        text = if (isAr) "طلباتك الخاصة السابقة" else "Your Custom Requests",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      )
    }

    when (requestsState) {
      is UiState.Loading -> item { HassaSkeletonList(count = 2) }
      is UiState.Error -> item {
        HassaErrorState(
          title = if (isAr) "تعذر تحميل الطلبات الخاصة" else "Unable to load custom requests",
          message = requestsState.message,
          onRetry = onRetry,
        )
      }
      is UiState.Success -> {
        if (requestsState.data.isEmpty()) {
          item {
            HassaEmptyState(
              title = "لا توجد طلبات خاصة بعد",
              message = "استخدم النموذج أعلاه لإرسال أول طلب خاص عبر هسّه.",
            )
          }
        } else {
          itemsIndexed(requestsState.data, key = { idx, req -> req.id.ifBlank { "creq_$idx" } }) { idx, req ->
            val st = CustomRequestStatus.fromRaw(req.status)
            HassaAnimatedEntrance(index = idx) {
              HassaCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  if (req.photoUrl.isNotBlank()) {
                    HassaAsyncOrDataImage(
                      imageSource = req.photoUrl,
                      contentDescription = req.description,
                      fallbackIcon = Icons.Default.PhotoLibrary,
                      modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)),
                    )
                    Spacer(Modifier.width(10.dp))
                  }
                  Text(req.description, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                  Spacer(Modifier.width(6.dp))
                  HassaStatusBadge(
                    text = if (isAr) st.labelAr else st.labelEn,
                    tone = when (st) {
                      CustomRequestStatus.QUOTED -> BadgeTone.PRIMARY
                      CustomRequestStatus.ACCEPTED, CustomRequestStatus.COMPLETED -> BadgeTone.SUCCESS
                      CustomRequestStatus.REJECTED, CustomRequestStatus.CANCELLED -> BadgeTone.ERROR
                      else -> BadgeTone.INFO
                    },
                  )
                }
                Spacer(Modifier.height(6.dp))
                Text("${NinevehZone.fromId(req.pickupZoneId).nameAr} → ${req.dropoffAddress}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                if (req.quotedPriceIqd != null) {
                  Spacer(Modifier.height(8.dp))
                  Text(
                    text = "عرض السعر: ${HassaPricingEngine.formatIqd(req.quotedPriceIqd, isAr)} + توصيل ${HassaPricingEngine.formatIqd(req.quotedDeliveryFeeIqd ?: 0L, isAr)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.secondaryTextAccessible,
                  )
                }
                if (req.adminNotes.isNotBlank()) {
                  Text(req.adminNotes, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                if (st == CustomRequestStatus.QUOTED) {
                  Spacer(Modifier.height(HassaSpacing.md))
                  Row(horizontalArrangement = Arrangement.spacedBy(HassaSpacing.sm)) {
                    HassaPrimaryButton(text = "قبول السعر", onClick = { onRespondQuote(req.id, true) }, modifier = Modifier.weight(1f))
                    HassaSecondaryButton(text = "رفض", onClick = { onRespondQuote(req.id, false) }, modifier = Modifier.weight(1f))
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CustomerOrdersTab(
  ordersState: UiState<List<HassaOrder>>,
  isAr: Boolean,
  onTrackOrder: (HassaOrder) -> Unit,
  onExploreStores: () -> Unit,
  onRetry: () -> Unit,
) {
  val colors = LocalHassaColors.current
  when (ordersState) {
    is UiState.Loading -> HassaSkeletonList()
    is UiState.Error -> HassaErrorState(
      title = if (isAr) "تعذر تحميل الطلبات" else "Unable to load orders",
      message = ordersState.message,
      onRetry = onRetry,
      modifier = Modifier.fillMaxSize(),
    )
    is UiState.Success -> {
      if (ordersState.data.isEmpty()) {
        HassaEmptyState(
          title = if (isAr) "لا توجد طلبات حتى الآن" else "No orders yet",
          message = if (isAr) "اطلب من مطاعم ومتاجر نينوى الآن ليصلك طلبك لبابك!" else "Browse Nineveh stores to place your first order!",
          ctaText = if (isAr) "تصفح المتاجر" else "Browse Stores",
          onCtaClick = onExploreStores,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        LazyColumn(
          contentPadding = PaddingValues(HassaSpacing.lg),
          verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
          modifier = Modifier.fillMaxSize(),
        ) {
          itemsIndexed(ordersState.data, key = { idx, order -> order.id.ifBlank { "ord_$idx" } }) { idx, order ->
            val st = OrderStatus.fromRaw(order.status)
            HassaAnimatedEntrance(index = idx) {
              HassaCard(onClick = { onTrackOrder(order) }) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(order.merchantName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                  HassaStatusBadge(
                    text = if (isAr) st.labelAr else st.labelEn,
                    tone = when (st) {
                      OrderStatus.DELIVERED -> BadgeTone.SUCCESS
                      OrderStatus.CANCELLED, OrderStatus.REJECTED -> BadgeTone.ERROR
                      else -> BadgeTone.PRIMARY
                    },
                  )
                }
                Spacer(Modifier.height(6.dp))
                Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 2)
                if (PaymentMethod.fromRaw(order.paymentMethod).isManualTransfer()) {
                  Spacer(Modifier.height(6.dp))
                  HassaStatusBadge(
                    text = if (order.paymentConfirmedByAdmin) {
                      if (isAr) "حوالتك اليدوية مؤكدة ✓" else "Transfer Verified ✓"
                    } else {
                      if (isAr) "وصل التحويل بانتظار تأكيد الإدارة" else "Receipt Pending Admin Check"
                    },
                    tone = if (order.paymentConfirmedByAdmin) BadgeTone.SUCCESS else BadgeTone.WARNING,
                  )
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(HassaPricingEngine.formatIqd(order.totalIqd, isAr), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.secondaryTextAccessible)
                  Text(if (isAr) "عرض التتبع ←" else "Track →", style = MaterialTheme.typography.labelLarge, color = colors.info)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun OrderTrackingDetailView(
  order: HassaOrder,
  isSubmitting: Boolean,
  isAr: Boolean,
  onInspectReceipt: (HassaZoomedImageSpec) -> Unit,
  onCancelOrder: () -> Unit,
  onReorder: () -> Unit,
  onRateOrder: (Int, String) -> Unit,
) {
  val colors = LocalHassaColors.current
  val currentStatus = OrderStatus.fromRaw(order.status)
  val payment = PaymentMethod.fromRaw(order.paymentMethod)
  var showRateDialog by remember { mutableStateOf(false) }
  var showCancelConfirm by remember { mutableStateOf(false) }

  val canCancelEarly = currentStatus == OrderStatus.CREATED || currentStatus == OrderStatus.MERCHANT_ACCEPTED
  val isTerminal = currentStatus in listOf(OrderStatus.DELIVERED, OrderStatus.CANCELLED, OrderStatus.REJECTED)

  LazyColumn(
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
    modifier = Modifier.fillMaxSize(),
  ) {
    item {
      HassaCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text(order.merchantName, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
          HassaStatusBadge(
            text = if (isAr) currentStatus.labelAr else currentStatus.labelEn,
            tone = when (currentStatus) {
              OrderStatus.DELIVERED -> BadgeTone.SUCCESS
              OrderStatus.CANCELLED, OrderStatus.REJECTED -> BadgeTone.ERROR
              else -> BadgeTone.PRIMARY
            },
          )
        }
        Spacer(Modifier.height(6.dp))
        Text("${order.itemsSummary} (${order.itemCount})", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        Spacer(Modifier.height(8.dp))
        Text("العنوان: ${order.deliveryAddress} (${NinevehZone.fromId(order.zoneId).nameAr})", style = MaterialTheme.typography.bodySmall)
        Text("الدفع: ${if (isAr) payment.labelAr else payment.labelEn}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        if (order.notes.isNotBlank()) {
          Text("ملاحظات: ${order.notes}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))
        Text("المنتجات: ${HassaPricingEngine.formatIqd(order.subtotalIqd, isAr)} • التوصيل: ${HassaPricingEngine.formatIqd(order.deliveryFeeIqd, isAr)}", style = MaterialTheme.typography.bodySmall)
        if (order.discountIqd > 0L) {
          Text("الخصم: -${HassaPricingEngine.formatIqd(order.discountIqd, isAr)}", style = MaterialTheme.typography.bodySmall, color = colors.success)
        }
        Text("الإجمالي: ${HassaPricingEngine.formatIqd(order.totalIqd, isAr)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.secondaryTextAccessible)
      }
    }

    if (payment.isManualTransfer()) {
      item {
        HassaCard(containerColor = colors.surfaceVariant) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (isAr) "توثيق التحويل اليدوي (ماستركارد)" else "Manual Transfer Verification",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            HassaStatusBadge(
              text = if (order.paymentConfirmedByAdmin) {
                if (isAr) "تم التأكيد من الإدارة ✓" else "Admin Confirmed ✓"
              } else {
                if (isAr) "بانتظار مراجعة الإدارة" else "Pending Admin Review"
              },
              tone = if (order.paymentConfirmedByAdmin) BadgeTone.SUCCESS else BadgeTone.WARNING,
            )
          }
          if (order.transferReference.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            HassaCopyableCodeRow(
              label = if (isAr) "رقم إشعار / مرجع الحوالة" else "Transfer Reference",
              code = order.transferReference,
              isAr = isAr,
            )
          }
          if (order.paymentAdminNote.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
              text = "${if (isAr) "ملاحظة الإدارة:" else "Admin note:"} ${order.paymentAdminNote}",
              style = MaterialTheme.typography.bodySmall,
              color = colors.textSecondary,
            )
          }
          if (order.paymentReceiptUrl.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            HassaReceiptPreviewTile(
              imageSource = order.paymentReceiptUrl,
              title = if (isAr) "صورة دليل الوصل المرسلة للإدارة" else "Uploaded Payment Receipt",
              isAr = isAr,
              testTag = "customer_order_receipt_preview",
              onClick = {
                onInspectReceipt(
                  HassaZoomedImageSpec(
                    imageSource = order.paymentReceiptUrl,
                    title = if (isAr) "وصل التحويل اليدوي — ${order.merchantName}" else "Transfer Receipt",
                    subtitle = HassaPricingEngine.formatIqd(order.totalIqd, isAr),
                    copyableCodes = listOf(
                      (if (isAr) "المرجع" else "Ref") to order.transferReference,
                      (if (isAr) "الماستركارد" else "Card") to HassaSubscriptionConfig.MASTERCARD_NUMBER,
                    ),
                  ),
                )
              },
            )
          }
        }
      }
    }

    item {
      val context = LocalContext.current
      val isCancelledOrRejected = currentStatus == OrderStatus.CANCELLED || currentStatus == OrderStatus.REJECTED
      if (!isCancelledOrRejected) {
        HassaLiveDeliveryMapCard(
          captainLat = order.captainLat,
          captainLng = order.captainLng,
          customerLat = order.customerLat,
          customerLng = order.customerLng,
          zone = NinevehZone.fromId(order.zoneId),
          orderStatus = currentStatus,
          customerLabel = order.deliveryAddress.ifBlank { order.customerName },
          captainLabel = if (isAr) "الكابتن في الطريق إليك" else "Captain",
          isCaptainMode = false,
          isAr = isAr,
          hasLocationPermission = HassaLocationHelper.hasLocationPermission(context),
        )
      }
    }

    item {
      HassaCard {
        Text("مراحل التوصيل المباشر", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Spacer(Modifier.height(HassaSpacing.md))
        HassaOrderTimelineStepper(currentStatus = currentStatus, isAr = isAr)
      }
    }

    if (canCancelEarly) {
      item {
        HassaDestructiveButton(
          text = if (isAr) "إلغاء الطلب قبل التجهيز" else "Cancel Order",
          icon = Icons.Default.Cancel,
          enabled = !isSubmitting,
          modifier = Modifier.fillMaxWidth(),
          onClick = { showCancelConfirm = true },
        )
      }
    }

    if (currentStatus == OrderStatus.DELIVERED && order.rating == null) {
      item {
        HassaPrimaryButton(
          text = "تقييم الطلب والكابتن",
          icon = Icons.Default.Star,
          modifier = Modifier.fillMaxWidth(),
          onClick = { showRateDialog = true },
        )
      }
    }

    if (isTerminal) {
      item {
        HassaSecondaryButton(
          text = if (isAr) "إعادة الطلب من نفس المتجر" else "Reorder from Store",
          icon = Icons.Default.Replay,
          modifier = Modifier.fillMaxWidth(),
          onClick = onReorder,
        )
      }
    }
  }

  if (showCancelConfirm) {
    AlertDialog(
      onDismissRequest = { showCancelConfirm = false },
      title = { Text(if (isAr) "تأكيد إلغاء الطلب؟" else "Cancel this order?") },
      text = { Text(if (isAr) "سيتم إلغاء الطلب فوراً وإشعار المتجر." else "This order will be cancelled immediately.") },
      confirmButton = {
        HassaDestructiveButton(
          text = if (isAr) "نعم، إلغاء الطلب" else "Yes, Cancel",
          onClick = {
            showCancelConfirm = false
            onCancelOrder()
          },
        )
      },
      dismissButton = {
        TextButton(onClick = { showCancelConfirm = false }) { Text(if (isAr) "تراجع" else "Back") }
      },
    )
  }

  if (showRateDialog) {
    var stars by remember { mutableIntStateOf(5) }
    var review by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showRateDialog = false },
      title = { Text("تقييم التوصيل") },
      text = {
        Column {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..5).forEach { s ->
              IconButton(onClick = { stars = s }) {
                Icon(
                  Icons.Default.Star,
                  contentDescription = "$s",
                  tint = if (s <= stars) HassaPalette.PrimaryYellow else colors.disabled,
                )
              }
            }
          }
          HassaTextField(value = review, onValueChange = { review = it }, label = "رأيك بالخدمة")
        }
      },
      confirmButton = {
        HassaPrimaryButton(
          text = "إرسال التقييم",
          onClick = {
            onRateOrder(stars, review)
            showRateDialog = false
          },
        )
      },
      dismissButton = { TextButton(onClick = { showRateDialog = false }) { Text("إلغاء") } },
    )
  }
}

@Composable
private fun CustomerCartCheckoutSheet(
  cart: CustomerCartState,
  pricing: OrderPricingBreakdown,
  selectedZone: NinevehZone,
  liveDeliveryFeeIqd: Long,
  offers: List<MerchantOffer>,
  savedAddresses: List<UserAddress>,
  detectedLocation: DetectedCustomerLocation?,
  isDetectingLocation: Boolean,
  isSubmitting: Boolean,
  isAr: Boolean,
  onUpdateQty: (String, Int) -> Unit,
  onUpdateFields: (String?, String?, PaymentMethod?, String?, String?) -> Unit,
  onApplySavedAddress: (UserAddress) -> Unit,
  onDetectLocation: () -> Unit,
  onApplyCoupon: (String) -> Unit,
  onPlaceOrder: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val colors = LocalHassaColors.current
  var couponInput by remember(cart.couponCode) { mutableStateOf(cart.couponCode) }
  var isEncodingReceipt by remember { mutableStateOf(false) }

  val checkoutLocationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { perms ->
    val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    if (granted) onDetectLocation()
  }

  val orderReceiptPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      isEncodingReceipt = true
      scope.launch {
        val encoded = HassaImageEncoder.encodeUriToDataUri(context, uri)
        if (!encoded.isNullOrBlank()) {
          onUpdateFields(null, null, null, null, encoded)
        }
        isEncodingReceipt = false
      }
    }
  }

  LaunchedEffect(Unit) {
    if (cart.deliveryLat == null && HassaLocationHelper.hasLocationPermission(context)) {
      onDetectLocation()
    }
  }

  val canSubmitOrder = !isSubmitting && !isEncodingReceipt && (
    !cart.paymentMethod.isManualTransfer() ||
      (cart.transferReference.trim().length >= 3 && cart.paymentReceiptDataUri.isNotBlank())
    )

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
  ) {
    Text(
      text = if (isAr) "سلة التسوق وإتمام الطلب" else "Cart & Checkout",
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
    )
    if (cart.items.isEmpty()) {
      Text(if (isAr) "السلة فارغة حالياً" else "Your cart is empty", color = colors.textSecondary)
    } else {
      cart.items.forEach { item ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(item.product.name, style = MaterialTheme.typography.titleSmall)
            Text(HassaPricingEngine.formatIqd(item.product.priceIqd * item.quantity, isAr), style = MaterialTheme.typography.bodySmall, color = colors.secondaryTextAccessible)
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onUpdateQty(item.product.id, -1) }) { Icon(Icons.Default.Remove, contentDescription = "إنقاص") }
            Text("${item.quantity}", style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { onUpdateQty(item.product.id, 1) }) { Icon(Icons.Default.Add, contentDescription = "زيادة") }
          }
        }
      }
      HorizontalDivider()

      if (offers.isNotEmpty()) {
        Text(if (isAr) "عروض المتجر المتاحة (اضغط للتطبيق):" else "Available Store Coupons:", style = MaterialTheme.typography.labelMedium, color = colors.secondaryTextAccessible)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          itemsIndexed(offers, key = { idx, offer -> offer.id.ifBlank { "coffer_$idx" } }) { _, offer ->
            FilterChip(
              selected = cart.couponCode.equals(offer.code, ignoreCase = true),
              onClick = {
                couponInput = offer.code
                onApplyCoupon(offer.code)
              },
              label = { Text("${offer.code} (-${offer.discountPercent}%)") },
            )
          }
        }
      }

      Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HassaTextField(
          value = couponInput,
          onValueChange = { couponInput = it },
          label = "كوبون خصم",
          modifier = Modifier.weight(1f),
        )
        HassaSecondaryButton(text = "تطبيق", onClick = { onApplyCoupon(couponInput) })
      }

      if (savedAddresses.isNotEmpty()) {
        Text(if (isAr) "اختيار سريع من عناوينك:" else "Quick Select Address:", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          itemsIndexed(savedAddresses, key = { idx, addr -> addr.id.ifBlank { "saddr_$idx" } }) { _, addr ->
            FilterChip(
              selected = cart.deliveryAddress.contains(addr.areaName, ignoreCase = true) && addr.areaName.isNotBlank(),
              onClick = { onApplySavedAddress(addr) },
              label = { Text("${addr.label.ifBlank { addr.areaName }} (${NinevehZone.fromId(addr.zoneId).nameAr})") },
            )
          }
        }
      }

      Surface(
        color = if (cart.deliveryLat != null) colors.success.copy(alpha = 0.10f) else colors.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (cart.deliveryLat != null) {
                if (isAr) "تم ربط إحداثيات GPS للكابتن ✓" else "Customer GPS Pinned ✓"
              } else {
                if (isAr) "تحديد موقعي التلقائي على الخريطة" else "Pin Auto GPS Location"
              },
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = if (cart.deliveryLat != null) colors.success else colors.textPrimary,
            )
            if (detectedLocation != null) {
              Text(
                text = detectedLocation.areaLabel,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Spacer(Modifier.width(8.dp))
          HassaSecondaryButton(
            text = when {
              isDetectingLocation -> if (isAr) "جارٍ..." else "..."
              cart.deliveryLat != null -> if (isAr) "تحديث GPS" else "Refresh"
              else -> if (isAr) "تحديد تلقائي" else "Auto GPS"
            },
            icon = Icons.Default.MyLocation,
            enabled = !isDetectingLocation,
            testTag = "checkout_auto_locate_button",
            onClick = {
              if (HassaLocationHelper.hasLocationPermission(context)) {
                onDetectLocation()
              } else {
                checkoutLocationLauncher.launch(
                  arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                )
              }
            },
          )
        }
      }

      HassaTextField(
        value = cart.deliveryAddress,
        onValueChange = { onUpdateFields(it, null, null, null, null) },
        label = "عنوان التوصيل (${selectedZone.nameAr} • توصيل ${HassaPricingEngine.formatIqd(liveDeliveryFeeIqd, isAr)})",
        placeholder = "الحي، أقرب نقطة دالة",
      )
      HassaTextField(
        value = cart.notes,
        onValueChange = { onUpdateFields(null, it, null, null, null) },
        label = "تعليمات للكابتن أو المتجر",
      )

      Text(
        text = if (isAr) "طريقة الدفع (يدوي بالكامل بدون بوابة إلكترونية)" else "Payment Method (100% Manual — No Online Gateway)",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(PaymentMethod.checkoutOptions(), key = { it.name }) { method ->
          FilterChip(
            selected = cart.paymentMethod == method,
            onClick = { onUpdateFields(null, null, method, null, null) },
            label = { Text(if (isAr) method.labelAr else method.labelEn) },
          )
        }
      }

      if (cart.paymentMethod.isManualTransfer()) {
        HassaMasterCardTransferCard(
          isAr = isAr,
          amountIqd = pricing.totalIqd,
          title = if (isAr) "التحويل اليدوي على بطاقة الماستركارد" else "Manual MasterCard Transfer",
          subtitle = if (isAr) {
            "حوّل الإجمالي يدوياً إلى البطاقة أدناه (بدون بوابة دفع مباشر)، ثم أدخل رقم الإشعار وارفع صورة دليل الوصل لتراها الإدارة وتؤكدها."
          } else {
            "Transfer manually to the card below (no direct gateway), then enter reference and upload receipt proof for Admin."
          },
        )
        HassaTextField(
          value = cart.transferReference,
          onValueChange = { onUpdateFields(null, null, null, it, null) },
          label = if (isAr) "رقم إشعار / مرجع التحويل اليدوي *" else "Manual Transfer Reference *",
          placeholder = if (isAr) "مثال: 7845123 أو MC-92277" else "e.g. 7845123",
          testTag = "checkout_transfer_ref_input",
        )
        HassaReceiptPreviewTile(
          imageSource = cart.paymentReceiptDataUri,
          title = if (isAr) "صورة دليل الوصل المرفقة للإدارة *" else "Uploaded Receipt Proof *",
          emptyHint = if (isAr) "مطلوب إرفاق صورة الوصل ليتمكن فريق الإدارة من التحقق وتأكيد الدفع" else "Required: attach receipt image for Admin verification",
          isAr = isAr,
          testTag = "checkout_receipt_preview_tile",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          HassaSecondaryButton(
            text = when {
              isEncodingReceipt -> if (isAr) "جاري تجهيز الصورة..." else "Processing..."
              cart.paymentReceiptDataUri.isNotBlank() -> if (isAr) "تغيير صورة الوصل ✓" else "Change Receipt ✓"
              else -> if (isAr) "رفع صورة دليل الوصل *" else "Upload Receipt Proof *"
            },
            icon = Icons.Default.PhotoLibrary,
            enabled = !isEncodingReceipt && !isSubmitting,
            testTag = "checkout_pick_receipt_button",
            modifier = Modifier.weight(1f),
            onClick = {
              orderReceiptPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
              )
            },
          )
          if (cart.paymentReceiptDataUri.isNotBlank()) {
            HassaDestructiveButton(
              text = if (isAr) "حذف" else "Remove",
              icon = Icons.Default.Close,
              onClick = { onUpdateFields(null, null, null, null, "") },
            )
          }
        }
      }

      Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(HassaSpacing.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("المجموع الفرعي: ${HassaPricingEngine.formatIqd(pricing.subtotalIqd, isAr)}", style = MaterialTheme.typography.bodySmall)
          if (pricing.discountIqd > 0) {
            Text("الخصم: -${HassaPricingEngine.formatIqd(pricing.discountIqd, isAr)}", style = MaterialTheme.typography.bodySmall, color = colors.success)
          }
          Text("أجرة التوصيل: ${HassaPricingEngine.formatIqd(pricing.deliveryFeeIqd, isAr)}", style = MaterialTheme.typography.bodySmall)
          Text("المبلغ النهائي: ${HassaPricingEngine.formatIqd(pricing.totalIqd, isAr)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        }
      }
      HassaPrimaryButton(
        text = if (cart.paymentMethod.isManualTransfer()) {
          if (isAr) "إرسال الطلب وصورة الوصل للإدارة" else "Submit Order & Receipt Proof"
        } else {
          if (isAr) "تأكيد الطلب الآن" else "Place Order Now"
        },
        loading = isSubmitting,
        enabled = canSubmitOrder,
        modifier = Modifier.fillMaxWidth(),
        testTag = "confirm_checkout_button",
        onClick = onPlaceOrder,
      )
    }
    Spacer(Modifier.height(HassaSpacing.lg))
  }
}

@Composable
private fun CustomerStoreActivationSheet(
  profileName: String,
  profilePhone: String,
  defaultZone: NinevehZone,
  myStores: List<MerchantStore>,
  mySubscriptions: List<MerchantSubscriptionPayment>,
  isSubmitting: Boolean,
  isAr: Boolean,
  onInspectReceipt: (HassaZoomedImageSpec) -> Unit,
  onSubmitNewStoreWithProof: (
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
  ) -> Unit,
  onSubmitExistingProof: (
    store: MerchantStore,
    senderName: String,
    senderCardOrPhone: String,
    transferReference: String,
    receiptImageUrl: String,
  ) -> Unit,
  onConfirmCode: (merchantId: String, enteredCode: String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val colors = LocalHassaColors.current
  val existingStore = myStores.firstOrNull()

  var ownerName by remember(profileName) { mutableStateOf(profileName) }
  var storeName by remember { mutableStateOf("") }
  var phone by remember(profilePhone) { mutableStateOf(profilePhone) }
  var address by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(HassaCategory.RESTAURANTS) }
  var zone by remember(defaultZone) { mutableStateOf(defaultZone) }
  var senderName by remember(profileName) { mutableStateOf(profileName) }
  var senderCardOrPhone by remember(profilePhone) { mutableStateOf(profilePhone) }
  var transferRef by remember { mutableStateOf("") }
  var receiptDataUri by remember { mutableStateOf("") }
  var isEncodingReceipt by remember { mutableStateOf(false) }

  val receiptPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      isEncodingReceipt = true
      scope.launch {
        receiptDataUri = HassaImageEncoder.encodeUriToDataUri(context, uri).orEmpty()
        isEncodingReceipt = false
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
  ) {
    Text(
      text = if (isAr) "الدفع اليدوي ورفع دليل الوصل لتفعيل المتجر" else "Manual Payment & Receipt Proof for Store Activation",
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
    )

    HassaMasterCardTransferCard(
      isAr = isAr,
      amountIqd = HassaSubscriptionConfig.MONTHLY_FEE_IQD,
      subtitle = if (isAr) {
        "التفعيل يتم يدوياً بالكامل من الإدارة بعد تحويل ${HassaPricingEngine.formatIqd(HassaSubscriptionConfig.MONTHLY_FEE_IQD, true)} على الرقم ${HassaSubscriptionConfig.MASTERCARD_NUMBER} ورفع صورة دليل الوصل أدناه."
      } else {
        "Admin manually verifies your 10,000 IQD transfer and activates your store after viewing your receipt image."
      },
    )

    if (existingStore != null) {
      val effSub = HassaSubscriptionEngine.effectiveStatus(existingStore)
      val latestSub = mySubscriptions.firstOrNull { it.merchantId == existingStore.id }

      HassaCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(existingStore.storeName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(
              "${existingStore.ownerName} • ${NinevehZone.fromId(existingStore.zoneId).nameAr}",
              style = MaterialTheme.typography.bodySmall,
              color = colors.textSecondary,
            )
          }
          HassaStatusBadge(
            text = if (HassaSubscriptionEngine.canStoreOperate(existingStore)) {
              if (isAr) "المتجر مفعّل ونشط ✓" else "Store Active ✓"
            } else {
              if (isAr) effSub.labelAr else effSub.labelEn
            },
            tone = when {
              HassaSubscriptionEngine.canStoreOperate(existingStore) -> BadgeTone.SUCCESS
              effSub == MerchantSubscriptionStatus.PENDING_VERIFICATION -> BadgeTone.WARNING
              else -> BadgeTone.ERROR
            },
          )
        }
        if (existingStore.subscriptionNote.isNotBlank()) {
          Spacer(Modifier.height(6.dp))
          Text(existingStore.subscriptionNote, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        if (existingStore.subscriptionRequestCode.isNotBlank()) {
          Spacer(Modifier.height(8.dp))
          HassaCopyableCodeRow(
            label = if (isAr) "رمز طلب التفعيل المرسل للإدارة" else "Activation Request Code",
            code = existingStore.subscriptionRequestCode,
            isAr = isAr,
          )
        }
        if (existingStore.subscriptionLastReceiptUrl.isNotBlank()) {
          Spacer(Modifier.height(8.dp))
          HassaReceiptPreviewTile(
            imageSource = existingStore.subscriptionLastReceiptUrl,
            title = if (isAr) "صورة دليل الوصل المرفوعة للإدارة" else "Uploaded Receipt Proof",
            isAr = isAr,
            onClick = {
              onInspectReceipt(
                HassaZoomedImageSpec(
                  imageSource = existingStore.subscriptionLastReceiptUrl,
                  title = existingStore.storeName,
                  subtitle = existingStore.subscriptionRequestCode,
                  copyableCodes = listOf(
                    (if (isAr) "الرمز" else "Code") to existingStore.subscriptionRequestCode,
                    (if (isAr) "المرجع" else "Ref") to existingStore.subscriptionLastRef,
                  ),
                ),
              )
            },
          )
        }
        val adminReceipt = latestSub?.adminReceiptImageUrl?.ifBlank { existingStore.subscriptionAdminReceiptUrl }
          ?: existingStore.subscriptionAdminReceiptUrl
        if (adminReceipt.isNotBlank()) {
          Spacer(Modifier.height(8.dp))
          HassaReceiptPreviewTile(
            imageSource = adminReceipt,
            title = if (isAr) "صورة التأكيد من الإدارة" else "Admin Confirmation Receipt",
            isAr = isAr,
            onClick = {
              onInspectReceipt(
                HassaZoomedImageSpec(
                  imageSource = adminReceipt,
                  title = if (isAr) "تأكيد الإدارة — ${existingStore.storeName}" else "Admin Confirmation",
                  subtitle = existingStore.subscriptionConfirmationCode,
                  copyableCodes = listOf(
                    (if (isAr) "كود التفعيل" else "Code") to existingStore.subscriptionConfirmationCode,
                  ),
                ),
              )
            },
          )
        }
        if (existingStore.subscriptionConfirmationCode.isNotBlank()) {
          Spacer(Modifier.height(8.dp))
          HassaMerchantCodeConfirmSection(
            store = existingStore,
            isBusy = isSubmitting,
            isAr = isAr,
            onConfirmCode = { code -> onConfirmCode(existingStore.id, code) },
          )
        }
      }

      HassaVerificationStepsCard(store = existingStore, isAr = isAr)

      if (!HassaSubscriptionEngine.canStoreOperate(existingStore)) {
        HassaCard {
          Text(
            text = if (isAr) "إرسال / تحديث صورة دليل الوصل للإدارة" else "Send Receipt Proof to Admin",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          )
          Spacer(Modifier.height(8.dp))
          HassaTextField(value = senderName, onValueChange = { senderName = it }, label = if (isAr) "اسم المحوِّل" else "Sender Name")
          Spacer(Modifier.height(8.dp))
          HassaTextField(value = senderCardOrPhone, onValueChange = { senderCardOrPhone = it }, label = if (isAr) "هاتف / آخر 4 أرقام للبطاقة" else "Sender Phone / Card")
          Spacer(Modifier.height(8.dp))
          HassaTextField(
            value = transferRef,
            onValueChange = { transferRef = it },
            label = if (isAr) "رقم إشعار / مرجع الحوالة *" else "Transfer Reference *",
            placeholder = "مثال: MC-9227751154",
            testTag = "customer_store_transfer_ref_input",
          )
          Spacer(Modifier.height(8.dp))
          HassaReceiptPreviewTile(
            imageSource = receiptDataUri,
            title = if (isAr) "صورة دليل الوصل للإدارة *" else "Receipt Image Proof *",
            emptyHint = if (isAr) "مطلوب إرفاق صورة الوصل لتتمكن الإدارة من رؤيتها وتفعيل المتجر" else "Required: receipt image for Admin activation",
            isAr = isAr,
          )
          Spacer(Modifier.height(8.dp))
          HassaSecondaryButton(
            text = when {
              isEncodingReceipt -> if (isAr) "جاري المعالجة..." else "Processing..."
              receiptDataUri.isNotBlank() -> if (isAr) "تغيير صورة دليل الوصل ✓" else "Change Receipt Photo ✓"
              else -> if (isAr) "اختيار صورة دليل الوصل *" else "Select Receipt Photo *"
            },
            icon = Icons.Default.PhotoLibrary,
            enabled = !isEncodingReceipt && !isSubmitting,
            testTag = "customer_pick_store_receipt_button",
            modifier = Modifier.fillMaxWidth(),
            onClick = {
              receiptPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
          )
          Spacer(Modifier.height(10.dp))
          HassaPrimaryButton(
            text = if (isAr) "إرسال صورة الوصل للإدارة وتفعيل المتجر" else "Submit Receipt Proof to Admin",
            icon = Icons.Default.Verified,
            loading = isSubmitting,
            enabled = !isSubmitting && !isEncodingReceipt && transferRef.trim().length >= 3 && receiptDataUri.isNotBlank(),
            testTag = "customer_submit_store_receipt_button",
            modifier = Modifier.fillMaxWidth(),
            onClick = {
              onSubmitExistingProof(existingStore, senderName, senderCardOrPhone, transferRef, receiptDataUri)
              transferRef = ""
              receiptDataUri = ""
            },
          )
        }
      }
    } else {
      HassaCard {
        Text(
          text = if (isAr) "تسجيل متجر جديد وإرسال صورة الوصل للإدارة" else "Register Store & Upload Receipt Proof to Admin",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
        Spacer(Modifier.height(8.dp))
        HassaTextField(value = ownerName, onValueChange = { ownerName = it }, label = if (isAr) "اسم صاحب المتجر *" else "Owner Name *")
        Spacer(Modifier.height(8.dp))
        HassaTextField(value = storeName, onValueChange = { storeName = it }, label = if (isAr) "اسم المتجر *" else "Store Name *")
        Spacer(Modifier.height(8.dp))
        HassaTextField(value = phone, onValueChange = { phone = it }, label = if (isAr) "رقم الهاتف *" else "Phone *", keyboardType = KeyboardType.Phone)
        Spacer(Modifier.height(8.dp))
        HassaTextField(value = address, onValueChange = { address = it }, label = if (isAr) "عنوان المتجر في نينوى *" else "Store Address *")
        Spacer(Modifier.height(8.dp))
        Text(if (isAr) "منطقة المتجر:" else "Zone:", style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(NinevehZone.entries, key = { it.id }) { z ->
            FilterChip(selected = zone == z, onClick = { zone = z }, label = { Text(if (isAr) z.nameAr else z.nameEn) })
          }
        }
        Spacer(Modifier.height(6.dp))
        Text(if (isAr) "التصنيف:" else "Category:", style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(HassaCategory.entries, key = { it.id }) { cat ->
            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(if (isAr) cat.nameAr else cat.nameEn) })
          }
        }
        Spacer(Modifier.height(8.dp))
        HassaTextField(value = senderName, onValueChange = { senderName = it }, label = if (isAr) "اسم المحوِّل" else "Sender Name")
        Spacer(Modifier.height(8.dp))
        HassaTextField(
          value = transferRef,
          onValueChange = { transferRef = it },
          label = if (isAr) "رقم إشعار / مرجع التحويل على الماستركارد *" else "Transfer Reference *",
          placeholder = "مثال: 7845123 أو MC-92277",
          testTag = "customer_store_transfer_ref_input",
        )
        Spacer(Modifier.height(8.dp))
        HassaReceiptPreviewTile(
          imageSource = receiptDataUri,
          title = if (isAr) "صورة دليل الوصل للإدارة *" else "Receipt Image Proof *",
          emptyHint = if (isAr) "مطلوب رفع صورة دليل الوصل لكي تراجعها الإدارة وتفعل متجرك" else "Required: receipt image for Admin activation",
          isAr = isAr,
        )
        Spacer(Modifier.height(8.dp))
        HassaSecondaryButton(
          text = when {
            isEncodingReceipt -> if (isAr) "جاري تجهيز الصورة..." else "Processing..."
            receiptDataUri.isNotBlank() -> if (isAr) "تغيير صورة دليل الوصل ✓" else "Change Receipt Photo ✓"
            else -> if (isAr) "اختيار صورة دليل الوصل *" else "Select Receipt Photo *"
          },
          icon = Icons.Default.PhotoLibrary,
          enabled = !isEncodingReceipt && !isSubmitting,
          testTag = "customer_pick_store_receipt_button",
          modifier = Modifier.fillMaxWidth(),
          onClick = {
            receiptPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
        )
        Spacer(Modifier.height(10.dp))
        val canSubmitNew = !isSubmitting &&
          !isEncodingReceipt &&
          ownerName.trim().isNotBlank() &&
          storeName.trim().isNotBlank() &&
          phone.trim().length >= 5 &&
          address.trim().isNotBlank() &&
          transferRef.trim().length >= 3 &&
          receiptDataUri.isNotBlank()
        HassaPrimaryButton(
          text = if (isAr) "إرسال المتجر وصورة الوصل للإدارة" else "Submit Store & Receipt Proof",
          icon = Icons.Default.Verified,
          loading = isSubmitting,
          enabled = canSubmitNew,
          testTag = "customer_submit_store_receipt_button",
          modifier = Modifier.fillMaxWidth(),
          onClick = {
            onSubmitNewStoreWithProof(
              ownerName,
              storeName,
              phone,
              category,
              zone,
              address,
              senderName,
              senderCardOrPhone,
              transferRef,
              receiptDataUri,
            )
          },
        )
      }
    }
    Spacer(Modifier.height(HassaSpacing.lg))
  }
}

@Composable
private fun CustomerAccountTab(
  profileName: String,
  profilePhone: String,
  selectedZone: NinevehZone,
  addressesState: UiState<List<UserAddress>>,
  ticketsState: UiState<List<SupportTicket>>,
  myStores: List<MerchantStore>,
  themeMode: ThemeModePreference,
  language: AppLanguage,
  onUpdateProfile: (String, String, NinevehZone) -> Unit,
  onAddAddress: (String, NinevehZone, String, String, Double?, Double?) -> Unit,
  onSubmitTicket: (String, String, String) -> Unit,
  onOpenStoreActivation: () -> Unit,
  onCycleThemeMode: () -> Unit,
  onToggleLanguage: () -> Unit,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val colors = LocalHassaColors.current
  val isAr = language == AppLanguage.ARABIC
  var name by remember(profileName) { mutableStateOf(profileName) }
  var phone by remember(profilePhone) { mutableStateOf(profilePhone) }
  var addrLabel by remember { mutableStateOf("البيت") }
  var areaName by remember { mutableStateOf("") }
  var streetDetails by remember { mutableStateOf("") }
  var gpsCoords by remember { mutableStateOf<Pair<Double, Double>?>(null) }
  var ticketSubject by remember { mutableStateOf("") }
  var ticketMessage by remember { mutableStateOf("") }

  val locationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { perms ->
    val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    if (granted) {
      scope.launch { gpsCoords = HassaLocationHelper.fetchCurrentCoordinates(context) }
    }
  }

  LazyColumn(
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.lg),
    modifier = Modifier.fillMaxSize(),
  ) {
    item {
      val ownedStore = myStores.firstOrNull()
      val effSub = HassaSubscriptionEngine.effectiveStatus(ownedStore)
      HassaCard(containerColor = colors.surfaceVariant) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (isAr) "تفعيل المتجر وإرسال صورة دليل الوصل" else "Store Activation & Receipt Proof",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
              text = if (ownedStore == null) {
                if (isAr) "ارفع صورة وصل التحويل اليدوي (10,000 د.ع) ليراها فريق الإدارة ويفعل متجرك" else "Upload receipt proof for manual Admin activation"
              } else {
                "${ownedStore.storeName} • ${if (isAr) effSub.labelAr else effSub.labelEn}"
              },
              style = MaterialTheme.typography.bodySmall,
              color = colors.textSecondary,
            )
          }
          Spacer(Modifier.width(8.dp))
          HassaPrimaryButton(
            text = if (isAr) "فتح لوحة الوصل" else "Open",
            icon = Icons.Default.CreditCard,
            testTag = "account_open_store_activation_button",
            onClick = onOpenStoreActivation,
          )
        }
      }
    }

    item {
      HassaCard {
        Text("إعدادات المظهر واللغة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Spacer(Modifier.height(HassaSpacing.md))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          HassaSecondaryButton(
            text = if (isAr) "المظهر: ${themeMode.label(isAr)}" else "Theme: ${themeMode.label(isAr)}",
            icon = Icons.Default.DarkMode,
            onClick = onCycleThemeMode,
            modifier = Modifier.weight(1f),
          )
          HassaSecondaryButton(
            text = if (isAr) "English" else "العربية",
            icon = Icons.Default.Language,
            onClick = onToggleLanguage,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    item {
      HassaCard {
        Text("البيانات الشخصية", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Spacer(Modifier.height(HassaSpacing.md))
        HassaTextField(value = name, onValueChange = { name = it }, label = "الاسم")
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaTextField(value = phone, onValueChange = { phone = it }, label = "رقم الهاتف", keyboardType = KeyboardType.Phone)
        Spacer(Modifier.height(HassaSpacing.md))
        HassaPrimaryButton(
          text = "حفظ التعديلات",
          onClick = { onUpdateProfile(name, phone, selectedZone) },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }

    item {
      HassaCard {
        Text("العناوين المحفوظة وموقع التوصيل", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaTextField(value = addrLabel, onValueChange = { addrLabel = it }, label = "تسمية العنوان")
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaTextField(value = areaName, onValueChange = { areaName = it }, label = "المنطقة / الحي")
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaTextField(value = streetDetails, onValueChange = { streetDetails = it }, label = "الشارع وأقرب نقطة دالة")
        Spacer(Modifier.height(HassaSpacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          HassaSecondaryButton(
            text = if (gpsCoords == null) {
              if (isAr) "تحديد موقعي الحالي" else "Pin My Location"
            } else {
              if (isAr) "تم حفظ الموقع ✓" else "Location Pinned ✓"
            },
            icon = Icons.Default.MyLocation,
            onClick = {
              if (HassaLocationHelper.hasLocationPermission(context)) {
                scope.launch { gpsCoords = HassaLocationHelper.fetchCurrentCoordinates(context) }
              } else {
                locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
              }
            },
          )
          HassaPrimaryButton(
            text = "حفظ العنوان",
            onClick = {
              if (areaName.isNotBlank()) {
                onAddAddress(addrLabel, selectedZone, areaName, streetDetails, gpsCoords?.first, gpsCoords?.second)
                areaName = ""
                streetDetails = ""
              }
            },
            modifier = Modifier.weight(1f),
          )
        }
        if (addressesState is UiState.Success && addressesState.data.isNotEmpty()) {
          Spacer(Modifier.height(HassaSpacing.md))
          addressesState.data.forEach { addr ->
            Text("• ${addr.label}: ${addr.areaName} (${addr.streetDetails})", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
          }
        }
      }
    }

    item {
      HassaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.SupportAgent, contentDescription = null, tint = colors.secondaryTextAccessible)
          Spacer(Modifier.width(8.dp))
          Text("الدعم والشكاوى", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        }
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaTextField(value = ticketSubject, onValueChange = { ticketSubject = it }, label = "الموضوع")
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaTextField(value = ticketMessage, onValueChange = { ticketMessage = it }, label = "تفاصيل الشكوى أو الاستفسار", singleLine = false)
        Spacer(Modifier.height(HassaSpacing.md))
        HassaSecondaryButton(
          text = "إرسال للدعم",
          onClick = {
            if (ticketSubject.isNotBlank() && ticketMessage.isNotBlank()) {
              onSubmitTicket("", ticketSubject, ticketMessage)
              ticketSubject = ""
              ticketMessage = ""
            }
          },
          modifier = Modifier.fillMaxWidth(),
        )
        if (ticketsState is UiState.Success && ticketsState.data.isNotEmpty()) {
          Spacer(Modifier.height(HassaSpacing.md))
          ticketsState.data.forEach { t ->
            Text("• ${t.subject} — ${formatTicketStatus(t.status, isAr)}", style = MaterialTheme.typography.bodySmall)
          }
        }
      }
    }

    item {
      HassaSecondaryButton(
        text = if (isAr) "تسجيل الخروج" else "Sign Out",
        icon = Icons.Default.Logout,
        onClick = onSignOut,
        modifier = Modifier.fillMaxWidth().testTag("sign_out_button"),
      )
    }
  }
}
