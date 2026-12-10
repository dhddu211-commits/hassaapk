package com.hassa.feature.customer

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.hassa.shared.core.CustomRequestStatus
import com.hassa.shared.core.HassaCategory
import com.hassa.shared.core.HassaPricingEngine
import com.hassa.shared.core.NinevehZone
import com.hassa.shared.core.OrderStatus
import com.hassa.shared.core.PaymentMethod
import com.hassa.shared.core.ThemeModePreference
import com.hassa.shared.core.UiState
import com.hassa.shared.core.formatTicketStatus
import com.hassa.shared.designsystem.BadgeTone
import com.hassa.shared.designsystem.HassaAdaptiveScaffold
import com.hassa.shared.designsystem.HassaCard
import com.hassa.shared.designsystem.HassaEmptyState
import com.hassa.shared.designsystem.HassaErrorState
import com.hassa.shared.designsystem.HassaNavItem
import com.hassa.shared.designsystem.HassaPalette
import com.hassa.shared.designsystem.HassaPrimaryButton
import com.hassa.shared.designsystem.HassaSearchField
import com.hassa.shared.designsystem.HassaSecondaryButton
import com.hassa.shared.designsystem.HassaSkeletonList
import com.hassa.shared.designsystem.HassaSpacing
import com.hassa.shared.designsystem.HassaStatusBadge
import com.hassa.shared.designsystem.HassaTextField
import com.hassa.shared.designsystem.LocalHassaColors
import com.hassa.shared.models.CustomRequest
import com.hassa.shared.models.HassaOrder
import com.hassa.shared.models.MerchantStore
import com.hassa.shared.models.ProductItem
import com.hassa.shared.models.UserAddress
import com.hassa.shared.network.HassaRepository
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
  val selectedZone by vm.selectedZone.collectAsStateWithLifecycle()
  val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
  val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
  val favorites by vm.favoriteMerchantIds.collectAsStateWithLifecycle()
  val selectedMerchant by vm.selectedMerchant.collectAsStateWithLifecycle()
  val productsState by vm.selectedMerchantProducts.collectAsStateWithLifecycle()
  val offers by vm.selectedMerchantOffers.collectAsStateWithLifecycle()
  val cart by vm.cart.collectAsStateWithLifecycle()
  val actionMessage by vm.actionMessage.collectAsStateWithLifecycle()
  val isSubmitting by vm.isSubmitting.collectAsStateWithLifecycle()
  val profile by vm.userProfile.collectAsStateWithLifecycle()

  var selectedTab by remember { mutableStateOf("home") }
  var showCartSheet by remember { mutableStateOf(false) }
  var trackedOrder by remember { mutableStateOf<HassaOrder?>(null) }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(actionMessage) {
    actionMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      vm.clearMessage()
    }
  }

  if (selectedMerchant != null) {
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
          Icon(Icons.Default.ShoppingCart, contentDescription = "السلة")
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
            Icon(Icons.Default.ShoppingCart, contentDescription = "عرض السلة")
            Spacer(Modifier.width(8.dp))
            Text("${cart.itemCount} • ${HassaPricingEngine.formatIqd(cart.subtotalIqd, isAr)}")
          }
        }
      }
    },
    snackbarHost = { SnackbarHost(snackbarHostState) },
  ) { _ ->
    when {
      selectedMerchant != null -> {
        MerchantStorefrontView(
          merchant = selectedMerchant!!,
          productsState = productsState,
          isFavorite = selectedMerchant!!.id in favorites,
          isAr = isAr,
          onToggleFavorite = { vm.toggleFavorite(selectedMerchant!!.id) },
          onAddToCart = { product -> vm.addToCart(selectedMerchant!!, product) },
        )
      }
      trackedOrder != null -> {
        val liveOrder = (ordersState as? UiState.Success)?.data?.firstOrNull { it.id == trackedOrder!!.id } ?: trackedOrder!!
        OrderTrackingDetailView(
          order = liveOrder,
          isAr = isAr,
          onRateOrder = { rating, review -> vm.rateOrder(liveOrder.id, rating, review) },
        )
      }
      else -> when (selectedTab) {
        "home" -> CustomerHomeTab(
          selectedZone = selectedZone,
          selectedCategory = selectedCategory,
          searchQuery = searchQuery,
          merchantsState = merchantsState,
          favorites = favorites,
          isAr = isAr,
          onSelectZone = vm::selectZone,
          onSelectCategory = vm::selectCategory,
          onSearchChange = vm::setSearchQuery,
          onOpenMerchant = vm::openMerchant,
          onToggleFavorite = vm::toggleFavorite,
          onOpenCustomRequest = { selectedTab = "custom" },
        )
        "categories" -> CustomerCategoriesTab(
          selectedCategory = selectedCategory,
          merchantsState = merchantsState,
          isAr = isAr,
          onSelectCategory = vm::selectCategory,
          onOpenMerchant = vm::openMerchant,
        )
        "custom" -> CustomerCustomRequestTab(
          selectedZone = selectedZone,
          requestsState = customRequestsState,
          isSubmitting = isSubmitting,
          isAr = isAr,
          onSubmit = { desc, photo, store, zone, address, qty, weight, notes ->
            vm.submitCustomRequest(desc, photo, store, zone, address, qty, weight, notes) {}
          },
          onRespondQuote = vm::respondToQuote,
        )
        "orders" -> CustomerOrdersTab(
          ordersState = ordersState,
          isAr = isAr,
          onTrackOrder = { trackedOrder = it },
          onExploreStores = { selectedTab = "home" },
        )
        else -> CustomerAccountTab(
          profileName = profile?.displayName ?: "",
          profilePhone = profile?.phone ?: "",
          selectedZone = selectedZone,
          addressesState = addressesState,
          ticketsState = ticketsState,
          themeMode = themeMode,
          language = language,
          onUpdateProfile = vm::updateProfile,
          onAddAddress = vm::addAddress,
          onSubmitTicket = vm::submitSupportTicket,
          onCycleThemeMode = onCycleThemeMode,
          onToggleLanguage = onToggleLanguage,
          onSignOut = onSignOut,
        )
      }
    }
  }

  if (showCartSheet) {
    ModalBottomSheet(onDismissRequest = { showCartSheet = false }) {
      CustomerCartCheckoutSheet(
        cart = cart,
        pricing = vm.currentPricingBreakdown(),
        selectedZone = selectedZone,
        offers = offers,
        isSubmitting = isSubmitting,
        isAr = isAr,
        onUpdateQty = vm::updateCartQty,
        onUpdateFields = vm::updateCartCheckoutFields,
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
}

@Composable
private fun CustomerHomeTab(
  selectedZone: NinevehZone,
  selectedCategory: HassaCategory?,
  searchQuery: String,
  merchantsState: UiState<List<MerchantStore>>,
  favorites: Set<String>,
  isAr: Boolean,
  onSelectZone: (NinevehZone) -> Unit,
  onSelectCategory: (HassaCategory?) -> Unit,
  onSearchChange: (String) -> Unit,
  onOpenMerchant: (MerchantStore) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onOpenCustomRequest: () -> Unit,
) {
  val colors = LocalHassaColors.current
  LazyColumn(
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.lg),
    modifier = Modifier.fillMaxSize(),
  ) {
    item {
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
          Image(
            painter = painterResource(id = R.drawable.img_hassa_hero),
            contentDescription = "هسّه نينوى",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(80.dp).clip(RoundedCornerShape(12.dp)),
          )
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
        items(NinevehZone.entries) { zone ->
          val active = zone == selectedZone
          FilterChip(
            selected = active,
            onClick = { onSelectZone(zone) },
            label = {
              Text(
                if (isAr) "${zone.nameAr} (${HassaPricingEngine.formatIqd(zone.defaultFeeIqd, true)})"
                else zone.nameEn,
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

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(HassaCategory.entries) { cat ->
          val selected = selectedCategory == cat
          FilterChip(
            selected = selected,
            onClick = { onSelectCategory(cat) },
            label = { Text(if (isAr) cat.nameAr else cat.nameEn) },
          )
        }
      }
    }

    when (merchantsState) {
      is UiState.Loading -> item { HassaSkeletonList(count = 3) }
      is UiState.Error -> item {
        HassaErrorState(
          title = if (isAr) "تعذر تحميل المتاجر" else "Unable to load stores",
          message = merchantsState.message,
          onRetry = {},
        )
      }
      is UiState.Success -> {
        val filtered = merchantsState.data.filter { store ->
          val catOk = selectedCategory == null || store.categoryId == selectedCategory.id
          val queryOk = searchQuery.isBlank() ||
            store.storeName.contains(searchQuery, ignoreCase = true) ||
            store.description.contains(searchQuery, ignoreCase = true)
          catOk && queryOk
        }
        if (filtered.isEmpty()) {
          item {
            HassaEmptyState(
              title = if (isAr) "لا توجد متاجر مطابقة حالياً" else "No matching stores",
              message = if (isAr) "يمكنك إرسال طلب خاص أو تجربة تصنيف آخر" else "Try another category or submit a Custom Request",
              ctaText = if (isAr) "إرسال طلب خاص" else "Custom Request",
              onCtaClick = onOpenCustomRequest,
            )
          }
        } else {
          items(filtered, key = { it.id }) { store ->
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
        Surface(
          color = HassaPalette.PrimaryYellow.copy(alpha = 0.2f),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(
            Icons.Default.Storefront,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.padding(12.dp).size(26.dp),
          )
        }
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
          contentDescription = "مفضلة",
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
  isFavorite: Boolean,
  isAr: Boolean,
  onToggleFavorite: () -> Unit,
  onAddToCart: (ProductItem) -> Unit,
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
          Column(modifier = Modifier.weight(1f)) {
            Text(merchant.storeName, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
            Text(merchant.address, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            Text(merchant.workingHours, style = MaterialTheme.typography.labelSmall, color = colors.secondaryTextAccessible)
          }
          IconButton(onClick = onToggleFavorite) {
            Icon(
              if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
              contentDescription = "مفضلة",
              tint = if (isFavorite) colors.error else colors.textSecondary,
            )
          }
        }
      }
    }
    when (productsState) {
      is UiState.Loading -> item { HassaSkeletonList(count = 3) }
      is UiState.Error -> item {
        HassaErrorState(title = "تعذر تحميل المنتجات", message = productsState.message, onRetry = {})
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
          items(productsState.data, key = { it.id }) { product ->
            HassaCard {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(product.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                  if (product.description.isNotBlank()) {
                    Text(product.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                  }
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = HassaPricingEngine.formatIqd(product.priceIqd, isAr),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.secondaryTextAccessible,
                  )
                }
                HassaPrimaryButton(
                  text = if (isAr) "أضف" else "Add",
                  icon = Icons.Default.AddShoppingCart,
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

@Composable
private fun CustomerCategoriesTab(
  selectedCategory: HassaCategory?,
  merchantsState: UiState<List<MerchantStore>>,
  isAr: Boolean,
  onSelectCategory: (HassaCategory?) -> Unit,
  onOpenMerchant: (MerchantStore) -> Unit,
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
    items(HassaCategory.entries.chunked(2)) { pair ->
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
    if (selectedCategory != null && merchantsState is UiState.Success) {
      val list = merchantsState.data.filter { it.categoryId == selectedCategory.id }
      item { Spacer(Modifier.height(HassaSpacing.sm)) }
      items(list, key = { it.id }) { store ->
        MerchantRowCard(
          store = store,
          isFavorite = false,
          isAr = isAr,
          onClick = { onOpenMerchant(store) },
          onToggleFavorite = {},
        )
      }
    }
  }
}

@Composable
private fun CustomerCustomRequestTab(
  selectedZone: NinevehZone,
  requestsState: UiState<List<CustomRequest>>,
  isSubmitting: Boolean,
  isAr: Boolean,
  onSubmit: (String, String, String, NinevehZone, String, Int, Double, String) -> Unit,
  onRespondQuote: (String, Boolean) -> Unit,
) {
  val colors = LocalHassaColors.current
  var description by remember { mutableStateOf("") }
  var knownMerchant by remember { mutableStateOf("") }
  var dropoffAddress by remember { mutableStateOf("") }
  var quantityText by remember { mutableStateOf("1") }
  var weightText by remember { mutableStateOf("1.5") }
  var notes by remember { mutableStateOf("") }
  var pickedPhotoUri by remember { mutableStateOf("") }

  // Zero-permission Android Photo Picker (Play Policy compliant)
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) pickedPhotoUri = uri.toString()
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
          text = "أدخل تفاصيل الغرض وموقع الشراء والتسليم، وسيرسل لك فريق هسّه عرض السعر فوراً.",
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
        Row(horizontalArrangement = Arrangement.spacedBy(HassaSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
          HassaSecondaryButton(
            text = if (pickedPhotoUri.isBlank()) "إرفاق صورة توضيحية" else "تم اختيار صورة ✓",
            icon = Icons.Default.PhotoLibrary,
            onClick = {
              photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
          )
        }
        Spacer(Modifier.height(HassaSpacing.lg))
        HassaPrimaryButton(
          text = "إرسال الطلب الخاص للإدارة",
          loading = isSubmitting,
          modifier = Modifier.fillMaxWidth(),
          testTag = "submit_custom_request_button",
          onClick = {
            onSubmit(
              description,
              pickedPhotoUri,
              knownMerchant,
              selectedZone,
              dropoffAddress,
              quantityText.toIntOrNull() ?: 1,
              weightText.toDoubleOrNull() ?: 1.0,
              notes,
            )
            description = ""
            notes = ""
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
      is UiState.Error -> item { HassaErrorState("خطأ", requestsState.message, {}) }
      is UiState.Success -> {
        if (requestsState.data.isEmpty()) {
          item {
            HassaEmptyState(
              title = "لا توجد طلبات خاصة بعد",
              message = "استخدم النموذج أعلاه لإرسال أول طلب خاص عبر هسّه.",
            )
          }
        } else {
          items(requestsState.data, key = { it.id }) { req ->
            val st = CustomRequestStatus.fromRaw(req.status)
            HassaCard {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(req.description, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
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

@Composable
private fun CustomerOrdersTab(
  ordersState: UiState<List<HassaOrder>>,
  isAr: Boolean,
  onTrackOrder: (HassaOrder) -> Unit,
  onExploreStores: () -> Unit,
) {
  val colors = LocalHassaColors.current
  when (ordersState) {
    is UiState.Loading -> HassaSkeletonList()
    is UiState.Error -> HassaErrorState("تعذر تحميل الطلبات", ordersState.message, {})
    is UiState.Success -> {
      if (ordersState.data.isEmpty()) {
        HassaEmptyState(
          title = if (isAr) "لا توجد طلبات حتى الآن" else "No orders yet",
          message = if (isAr) "اطلب من مطاعم ومتاجر نينوى الآن ليصلك طلبك لبابك!" else "Browse Nineveh stores to place your first order!",
          ctaText = if (isAr) "تصفح المتاجر" else "Browse Stores",
          onCtaClick = onExploreStores,
        )
      } else {
        LazyColumn(
          contentPadding = PaddingValues(HassaSpacing.lg),
          verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(ordersState.data, key = { it.id }) { order ->
            val st = OrderStatus.fromRaw(order.status)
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

@Composable
private fun OrderTrackingDetailView(
  order: HassaOrder,
  isAr: Boolean,
  onRateOrder: (Int, String) -> Unit,
) {
  val colors = LocalHassaColors.current
  val currentStatus = OrderStatus.fromRaw(order.status)
  var showRateDialog by remember { mutableStateOf(false) }

  LazyColumn(
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
    modifier = Modifier.fillMaxSize(),
  ) {
    item {
      HassaCard {
        Text(order.merchantName, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
        Spacer(Modifier.height(4.dp))
        Text("${order.itemsSummary} (${order.itemCount})", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        Spacer(Modifier.height(8.dp))
        Text("العنوان: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall)
        Text("الإجمالي: ${HassaPricingEngine.formatIqd(order.totalIqd, isAr)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.secondaryTextAccessible)
      }
    }

    item {
      HassaCard {
        Text("مراحل التوصيل المباشر", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Spacer(Modifier.height(HassaSpacing.md))
        OrderStatus.trackingTimeline().forEach { step ->
          val reached = currentStatus.stepIndex >= step.stepIndex
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = if (reached) Icons.Default.CheckCircle else Icons.Default.DeliveryDining,
              contentDescription = null,
              tint = if (reached) colors.success else colors.disabled,
              modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
              text = if (isAr) step.labelAr else step.labelEn,
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (step == currentStatus) FontWeight.Bold else FontWeight.Normal),
              color = if (reached) colors.textPrimary else colors.textSecondary,
            )
          }
        }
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
  pricing: com.hassa.shared.core.OrderPricingBreakdown,
  selectedZone: NinevehZone,
  offers: List<com.hassa.shared.models.MerchantOffer>,
  isSubmitting: Boolean,
  isAr: Boolean,
  onUpdateQty: (String, Int) -> Unit,
  onUpdateFields: (String?, String?, PaymentMethod?) -> Unit,
  onApplyCoupon: (String) -> Unit,
  onPlaceOrder: () -> Unit,
) {
  val colors = LocalHassaColors.current
  var couponInput by remember { mutableStateOf(cart.couponCode) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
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
      Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HassaTextField(
          value = couponInput,
          onValueChange = { couponInput = it },
          label = "كوبون خصم",
          modifier = Modifier.weight(1f),
        )
        HassaSecondaryButton(text = "تطبيق", onClick = { onApplyCoupon(couponInput) })
      }
      HassaTextField(
        value = cart.deliveryAddress,
        onValueChange = { onUpdateFields(it, null, null) },
        label = "عنوان التوصيل (${selectedZone.nameAr})",
        placeholder = "الحي، أقرب نقطة دالة",
      )
      HassaTextField(
        value = cart.notes,
        onValueChange = { onUpdateFields(null, it, null) },
        label = "تعليمات للكابتن أو المتجر",
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(PaymentMethod.entries) { method ->
          FilterChip(
            selected = cart.paymentMethod == method,
            onClick = { onUpdateFields(null, null, method) },
            label = { Text(if (isAr) method.labelAr else method.labelEn) },
          )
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
        text = "تأكيد الطلب الآن",
        loading = isSubmitting,
        modifier = Modifier.fillMaxWidth(),
        testTag = "confirm_checkout_button",
        onClick = onPlaceOrder,
      )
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
  ticketsState: UiState<List<com.hassa.shared.models.SupportTicket>>,
  themeMode: ThemeModePreference,
  language: AppLanguage,
  onUpdateProfile: (String, String, NinevehZone) -> Unit,
  onAddAddress: (String, NinevehZone, String, String, Double?, Double?) -> Unit,
  onSubmitTicket: (String, String, String) -> Unit,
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
