package com.hassa.feature.merchant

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.firestore.FirebaseFirestore
import com.hassa.shared.core.AppLanguage
import com.hassa.shared.core.ApprovalStatus
import com.hassa.shared.core.HassaCategory
import com.hassa.shared.core.HassaPricingEngine
import com.hassa.shared.core.NinevehZone
import com.hassa.shared.core.OrderStatus
import com.hassa.shared.core.PaymentMethod
import com.hassa.shared.core.ThemeModePreference
import com.hassa.shared.core.UiState
import com.hassa.shared.core.formatSettlementStatus
import com.hassa.shared.designsystem.BadgeTone
import com.hassa.shared.designsystem.HassaAdaptiveScaffold
import com.hassa.shared.designsystem.HassaAnimatedEntrance
import com.hassa.shared.designsystem.HassaCard
import com.hassa.shared.designsystem.HassaDestructiveButton
import com.hassa.shared.designsystem.HassaEmptyState
import com.hassa.shared.designsystem.HassaErrorState
import com.hassa.shared.designsystem.HassaMaintenanceBanner
import com.hassa.shared.designsystem.HassaNavItem
import com.hassa.shared.designsystem.HassaPalette
import com.hassa.shared.designsystem.HassaPrimaryButton
import com.hassa.shared.designsystem.HassaSecondaryButton
import com.hassa.shared.designsystem.HassaSkeletonList
import com.hassa.shared.designsystem.HassaSpacing
import com.hassa.shared.designsystem.HassaStatCard
import com.hassa.shared.designsystem.HassaStatusBadge
import com.hassa.shared.designsystem.HassaTextField
import com.hassa.shared.designsystem.LocalHassaColors
import com.hassa.shared.models.HassaOrder
import com.hassa.shared.models.MerchantOffer
import com.hassa.shared.models.MerchantStore
import com.hassa.shared.models.ProductItem
import com.hassa.shared.models.SettlementRecord
import com.hassa.shared.core.HassaAppTarget
import com.hassa.shared.network.HassaRepository
import com.hassa.shared.notifications.HassaNotificationBellButton
import com.hassa.shared.notifications.HassaNotificationCenterSheet
import com.hassa.shared.notifications.HassaNotificationFeedTracker
import com.hassa.shared.notifications.HassaNotificationPermissionEffect
import com.hassa.shared.utilities.HassaAsyncOrDataImage
import com.hassa.shared.utilities.HassaImageEncoder
import kotlinx.coroutines.launch

@Composable
fun MerchantAppRoot(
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
  val vm: MerchantViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val db = FirebaseFirestore.getInstance(databaseId)
        MerchantViewModel(HassaRepository(db), currentUserId)
      }
    },
  )

  val isAr = language == AppLanguage.ARABIC
  val storesState by vm.myStoresState.collectAsStateWithLifecycle()
  val productsState by vm.productsState.collectAsStateWithLifecycle()
  val offersState by vm.offersState.collectAsStateWithLifecycle()
  val ordersState by vm.ordersState.collectAsStateWithLifecycle()
  val settlementsState by vm.settlementsState.collectAsStateWithLifecycle()
  val platformConfig by vm.platformConfigState.collectAsStateWithLifecycle()
  val actionMessage by vm.actionMessage.collectAsStateWithLifecycle()
  val isBusy by vm.isBusy.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val notifTracker = remember(currentUserId, isAr) { HassaNotificationFeedTracker(HassaAppTarget.MERCHANT, isAr) }
  val notifications by notifTracker.notifications.collectAsStateWithLifecycle()
  val unreadNotifCount = remember(notifications) { notifications.count { !it.read } }
  var showNotificationsSheet by remember { mutableStateOf(false) }

  HassaNotificationPermissionEffect()

  var selectedTab by rememberSaveable { mutableStateOf("orders") }
  val navigateToTab: (String) -> Unit = { selectedTab = it }
  var showAddProductDialog by remember { mutableStateOf(false) }
  var editingProduct by remember { mutableStateOf<ProductItem?>(null) }
  var deletingProduct by remember { mutableStateOf<ProductItem?>(null) }
  var showAddOfferDialog by remember { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(storesState, ordersState, settlementsState) {
    notifTracker.onMerchantStateUpdated(
      context = context,
      stores = (storesState as? UiState.Success)?.data.orEmpty(),
      orders = (ordersState as? UiState.Success)?.data.orEmpty(),
      settlements = (settlementsState as? UiState.Success)?.data.orEmpty(),
    )
  }

  LaunchedEffect(actionMessage) {
    actionMessage?.let {
      snackbarHostState.showSnackbar(it)
      vm.clearMessage()
    }
  }

  if (selectedTab != "orders") {
    BackHandler { selectedTab = "orders" }
  }

  val navItems = listOf(
    HassaNavItem("orders", if (isAr) "الطلبات" else "Orders", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    HassaNavItem("products", if (isAr) "المنتجات" else "Products", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    HassaNavItem("offers", if (isAr) "العروض" else "Offers", Icons.Filled.LocalOffer, Icons.Outlined.LocalOffer),
    HassaNavItem("finance", if (isAr) "المالية" else "Finance", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
  )

  val activeStore = (storesState as? UiState.Success)?.data?.firstOrNull()

  HassaAdaptiveScaffold(
    title = activeStore?.storeName ?: (if (isAr) "هسّه للتجار" else "HASSA Merchant"),
    navItems = navItems,
    selectedNavId = selectedTab,
    onSelectNav = { selectedTab = it },
    isOnline = isOnline,
    topBarActions = {
      if (onSwitchPortal != null) {
        TextButton(onClick = onSwitchPortal) { Text(if (isAr) "البوابة" else "Portal") }
      }
      HassaNotificationBellButton(
        unreadCount = unreadNotifCount,
        isAr = isAr,
        onClick = { showNotificationsSheet = true },
      )
      IconButton(onClick = vm::retry) {
        Icon(Icons.Default.Refresh, contentDescription = if (isAr) "تحديث" else "Refresh")
      }
    },
    floatingActionButton = {
      if (activeStore != null && selectedTab == "products") {
        FloatingActionButton(
          onClick = { showAddProductDialog = true },
          containerColor = HassaPalette.PrimaryYellow,
          contentColor = HassaPalette.Navy,
          modifier = Modifier.testTag("add_product_fab"),
        ) {
          Icon(Icons.Default.Add, contentDescription = "إضافة منتج")
        }
      } else if (activeStore != null && selectedTab == "offers") {
        FloatingActionButton(
          onClick = { showAddOfferDialog = true },
          containerColor = HassaPalette.PrimaryYellow,
          contentColor = HassaPalette.Navy,
          modifier = Modifier.testTag("add_offer_fab"),
        ) {
          Icon(Icons.Default.Add, contentDescription = "إضافة عرض")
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
          targetState = selectedTab,
          transitionSpec = {
            fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(140))
          },
          label = "merchant_tab_transition",
        ) { selectedTab ->
          when (selectedTab) {
            "orders" -> {
              when (val sState = storesState) {
                is UiState.Loading -> HassaSkeletonList()
                is UiState.Error -> HassaErrorState(
                  title = if (isAr) "تعذر تحميل المتجر" else "Store Load Error",
                  message = sState.message,
                  onRetry = vm::retry,
                  modifier = Modifier.fillMaxSize(),
                )
                is UiState.Success -> {
                  val store = sState.data.firstOrNull()
                  if (store == null) {
                    MerchantOnboardingScreen(
                      isBusy = isBusy,
                      isAr = isAr,
                      onRegister = vm::registerStore,
                      onSignOut = onSignOut,
                    )
                  } else {
                    MerchantOrdersTab(
                      store = store,
                      ordersState = ordersState,
                      isBusy = isBusy,
                      isAr = isAr,
                      onToggleOpen = { vm.toggleStoreOpen(store.id, it) },
                      onUpdateLogo = { logo -> vm.updateStoreLogo(store.id, logo) },
                      onUpdateOrder = vm::updateOrderLifecycle,
                      onRetry = vm::retry,
                    )
                  }
                }
              }
            }

          "products" -> {
            when (val sState = storesState) {
              is UiState.Loading -> HassaSkeletonList()
              is UiState.Error -> HassaErrorState(
                title = if (isAr) "تعذر تحميل المتجر" else "Store Load Error",
                message = sState.message,
                onRetry = vm::retry,
                modifier = Modifier.fillMaxSize(),
              )
              is UiState.Success -> {
                val store = sState.data.firstOrNull()
                if (store == null) {
                  HassaEmptyState(
                    title = if (isAr) "سجّل متجرك أولاً" else "Register Your Store First",
                    message = if (isAr) "أكمل بيانات متجرك من تبويب الطلبات لتتمكن من إضافة المنتجات وإدارتها." else "Complete store registration on the Orders tab before adding products.",
                    ctaText = if (isAr) "تسجيل المتجر الآن" else "Register Store",
                    onCtaClick = { navigateToTab("orders") },
                    modifier = Modifier.fillMaxSize(),
                  )
                } else {
                  MerchantProductsTab(
                    productsState = productsState,
                    isAr = isAr,
                    onToggleProduct = { productId, avail -> vm.toggleProductAvailable(store.id, productId, avail) },
                    onEditProduct = { editingProduct = it },
                    onDeleteProduct = { deletingProduct = it },
                    onAddProductClick = { showAddProductDialog = true },
                    onRetry = vm::retry,
                  )
                }
              }
            }
          }

          "offers" -> {
            when (val sState = storesState) {
              is UiState.Loading -> HassaSkeletonList()
              is UiState.Error -> HassaErrorState(
                title = if (isAr) "تعذر تحميل المتجر" else "Store Load Error",
                message = sState.message,
                onRetry = vm::retry,
                modifier = Modifier.fillMaxSize(),
              )
              is UiState.Success -> {
                val store = sState.data.firstOrNull()
                if (store == null) {
                  HassaEmptyState(
                    title = if (isAr) "سجّل متجرك أولاً" else "Register Your Store First",
                    message = if (isAr) "أكمل تسجيل متجرك أولاً لإنشاء العروض وكوبونات الخصم." else "Register your store first to launch promo codes and offers.",
                    ctaText = if (isAr) "تسجيل المتجر الآن" else "Register Store",
                    onCtaClick = { navigateToTab("orders") },
                    modifier = Modifier.fillMaxSize(),
                  )
                } else {
                  MerchantOffersTab(
                    offersState = offersState,
                    isAr = isAr,
                    onAddOfferClick = { showAddOfferDialog = true },
                    onRetry = vm::retry,
                  )
                }
              }
            }
          }

          else -> MerchantFinanceAndSettingsTab(
            store = activeStore,
            ordersState = ordersState,
            settlementsState = settlementsState,
            themeMode = themeMode,
            language = language,
            onGoRegister = { navigateToTab("orders") },
            onSubmitTicket = vm::submitSupportTicket,
            onCycleThemeMode = onCycleThemeMode,
            onToggleLanguage = onToggleLanguage,
            onSignOut = onSignOut,
            onRetry = vm::retry,
          )
          }
        }
      }
    }
  }

  if (showAddProductDialog && activeStore != null) {
    ProductEditorDialog(
      existing = null,
      isAr = isAr,
      isBusy = isBusy,
      onDismiss = { showAddProductDialog = false },
      onConfirm = { name, desc, price, stock, options, imageUrl ->
        vm.addProduct(activeStore.id, name, desc, price, stock, activeStore.categoryId, options, imageUrl)
        showAddProductDialog = false
      },
    )
  }

  editingProduct?.let { prod ->
    if (activeStore != null) {
      ProductEditorDialog(
        existing = prod,
        isAr = isAr,
        isBusy = isBusy,
        onDismiss = { editingProduct = null },
        onConfirm = { name, desc, price, stock, options, imageUrl ->
          vm.updateProduct(
            merchantId = activeStore.id,
            productId = prod.id,
            name = name,
            description = desc,
            priceIqd = price,
            stockQty = stock,
            categoryId = prod.categoryId.ifBlank { activeStore.categoryId },
            options = options,
            imageUrl = imageUrl,
          )
          editingProduct = null
        },
      )
    }
  }

  deletingProduct?.let { prod ->
    if (activeStore != null) {
      AlertDialog(
        onDismissRequest = { deletingProduct = null },
        title = { Text(if (isAr) "حذف المنتج؟" else "Delete product?") },
        text = { Text(if (isAr) "سيتم حذف (${prod.name}) نهائياً من متجرك." else "Remove (${prod.name}) permanently from your store?") },
        confirmButton = {
          HassaDestructiveButton(
            text = if (isAr) "نعم، حذف" else "Delete",
            onClick = {
              vm.deleteProduct(activeStore.id, prod.id)
              deletingProduct = null
            },
          )
        },
        dismissButton = {
          TextButton(onClick = { deletingProduct = null }) { Text(if (isAr) "إلغاء" else "Cancel") }
        },
      )
    }
  }

  if (showAddOfferDialog && activeStore != null) {
    AddOfferDialog(
      onDismiss = { showAddOfferDialog = false },
      onConfirm = { code, title, discount, minOrder ->
        vm.createOffer(activeStore.id, code, title, discount, minOrder)
        showAddOfferDialog = false
      },
    )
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
}

@Composable
private fun MerchantOnboardingScreen(
  isBusy: Boolean,
  isAr: Boolean,
  onRegister: (String, String, String, HassaCategory, NinevehZone, String, String, String, String) -> Unit,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val colors = LocalHassaColors.current

  var ownerName by remember { mutableStateOf("") }
  var storeName by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }
  var desc by remember { mutableStateOf("") }
  var hours by remember { mutableStateOf("08:00 - 23:30") }
  var selectedCat by remember { mutableStateOf(HassaCategory.RESTAURANTS) }
  var selectedZone by remember { mutableStateOf(NinevehZone.QAYYARAH) }
  var logoDataUri by remember { mutableStateOf("") }
  var isEncodingLogo by remember { mutableStateOf(false) }

  val logoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      isEncodingLogo = true
      scope.launch {
        logoDataUri = HassaImageEncoder.encodeUriToDataUri(context, uri).orEmpty()
        isEncodingLogo = false
      }
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
  ) {
    item {
      HassaCard {
        Text(
          text = if (isAr) "تسجيل متجر أو مطعم جديد في هسّه" else "Register Merchant Store",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        )
        Spacer(Modifier.height(HassaSpacing.md))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(HassaSpacing.md),
        ) {
          if (isEncodingLogo) {
            Box(
              modifier = Modifier.size(72.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            }
          } else {
            HassaAsyncOrDataImage(
              imageSource = logoDataUri,
              contentDescription = storeName.ifBlank { if (isAr) "شعار المتجر" else "Store Logo" },
              fallbackIcon = Icons.Default.Storefront,
              modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(16.dp)),
              placeholderBg = HassaPalette.PrimaryYellow.copy(alpha = 0.2f),
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = if (isAr) "شعار المتجر (اختياري)" else "Store Logo (Optional)",
              style = MaterialTheme.typography.labelLarge,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              HassaSecondaryButton(
                text = when {
                  isEncodingLogo -> if (isAr) "جارٍ الضغط..." else "Compressing..."
                  logoDataUri.isBlank() -> if (isAr) "رفع شعار المتجر" else "Upload Logo"
                  else -> if (isAr) "تغيير الشعار" else "Change Logo"
                },
                icon = Icons.Default.PhotoLibrary,
                enabled = !isEncodingLogo,
                modifier = Modifier.weight(1f),
                testTag = "pick_onboarding_store_logo_button",
                onClick = {
                  logoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
              )
              if (logoDataUri.isNotBlank()) {
                IconButton(onClick = { logoDataUri = "" }) {
                  Icon(Icons.Default.Close, contentDescription = "إزالة الشعار", tint = colors.error)
                }
              }
            }
          }
        }
        Spacer(Modifier.height(HassaSpacing.md))
        HassaTextField(value = ownerName, onValueChange = { ownerName = it }, label = "اسم صاحب النشاط *")
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaTextField(value = storeName, onValueChange = { storeName = it }, label = "اسم المتجر / المطعم *")
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaTextField(value = phone, onValueChange = { phone = it }, label = "رقم الهاتف *", keyboardType = KeyboardType.Phone)
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaTextField(value = address, onValueChange = { address = it }, label = "العنوان الكامل في نينوى *")
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaTextField(value = hours, onValueChange = { hours = it }, label = "ساعات العمل")
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaTextField(value = desc, onValueChange = { desc = it }, label = "وصف النشاط", singleLine = false)
        Spacer(Modifier.height(HassaSpacing.md))
        Text("التصنيف", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(HassaCategory.entries, key = { it.id }) { c ->
            FilterChip(selected = selectedCat == c, onClick = { selectedCat = c }, label = { Text(c.nameAr) })
          }
        }
        Spacer(Modifier.height(HassaSpacing.sm))
        Text("المنطقة", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(NinevehZone.entries, key = { it.id }) { z ->
            FilterChip(selected = selectedZone == z, onClick = { selectedZone = z }, label = { Text(z.nameAr) })
          }
        }
        Spacer(Modifier.height(HassaSpacing.lg))
        HassaPrimaryButton(
          text = "تسجيل المتجر وإرساله للاعتماد",
          loading = isBusy,
          enabled = !isEncodingLogo,
          modifier = Modifier.fillMaxWidth().testTag("register_merchant_button"),
          onClick = { onRegister(ownerName, storeName, phone, selectedCat, selectedZone, address, desc, hours, logoDataUri) },
        )
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaSecondaryButton(text = "تسجيل الخروج", icon = Icons.Default.Logout, onClick = onSignOut, modifier = Modifier.fillMaxWidth())
      }
    }
  }
}

@Composable
private fun MerchantOrdersTab(
  store: MerchantStore,
  ordersState: UiState<List<HassaOrder>>,
  isBusy: Boolean,
  isAr: Boolean,
  onToggleOpen: (Boolean) -> Unit,
  onUpdateLogo: (String) -> Unit,
  onUpdateOrder: (String, OrderStatus, Boolean) -> Unit,
  onRetry: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val colors = LocalHassaColors.current
  val approval = ApprovalStatus.fromRaw(store.approvalStatus)
  var statusFilter by rememberSaveable { mutableStateOf("ALL") }
  var isEncodingLogo by remember { mutableStateOf(false) }

  // Zero-permission Photo Picker (Play Policy compliant) for updating store logo
  val storeLogoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      isEncodingLogo = true
      scope.launch {
        val encoded = HassaImageEncoder.encodeUriToDataUri(context, uri)
        isEncodingLogo = false
        if (!encoded.isNullOrBlank()) {
          onUpdateLogo(encoded)
        }
      }
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
  ) {
    item {
      HassaAnimatedEntrance(index = 0) {
        HassaCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            HassaAsyncOrDataImage(
              imageSource = store.logoUrl,
              contentDescription = store.storeName,
              fallbackIcon = Icons.Default.Storefront,
              modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(14.dp)),
              placeholderBg = HassaPalette.PrimaryYellow.copy(alpha = 0.2f),
            )
            Spacer(Modifier.width(HassaSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
              Text(store.storeName, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
              Text("${NinevehZone.fromId(store.zoneId).nameAr} • ${store.workingHours}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
              Spacer(Modifier.height(4.dp))
              HassaStatusBadge(
                text = approval.labelAr,
                tone = if (approval == ApprovalStatus.APPROVED) BadgeTone.SUCCESS else BadgeTone.WARNING,
              )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Switch(checked = store.openNow, onCheckedChange = onToggleOpen)
              Text(if (store.openNow) "مفتوح" else "مغلق", style = MaterialTheme.typography.labelSmall)
            }
          }
          Spacer(Modifier.height(HassaSpacing.sm))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            HassaSecondaryButton(
              text = when {
                isEncodingLogo -> if (isAr) "جارٍ ضغط الشعار..." else "Compressing..."
                store.logoUrl.isBlank() -> if (isAr) "رفع شعار المتجر" else "Upload Store Logo"
                else -> if (isAr) "تغيير شعار المتجر" else "Change Store Logo"
              },
              icon = Icons.Default.PhotoLibrary,
              enabled = !isEncodingLogo && !isBusy,
              modifier = Modifier.weight(1f),
              testTag = "pick_store_logo_button",
              onClick = {
                storeLogoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
            )
            if (store.logoUrl.isNotBlank()) {
              IconButton(
                enabled = !isEncodingLogo && !isBusy,
                onClick = { onUpdateLogo("") },
              ) {
                Icon(Icons.Default.Close, contentDescription = "إزالة شعار المتجر", tint = colors.error)
              }
            }
          }
        }
      }
    }

    item {
      val filters = listOf(
        "ALL" to (if (isAr) "الكل" else "All"),
        "NEW" to (if (isAr) "جديدة" else "New"),
        "PREP" to (if (isAr) "قيد التجهيز" else "Preparing"),
        "DONE" to (if (isAr) "مكتملة" else "Completed"),
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(filters, key = { it.first }) { (id, label) ->
          FilterChip(
            selected = statusFilter == id,
            onClick = { statusFilter = id },
            label = { Text(label) },
          )
        }
      }
    }

    when (ordersState) {
      is UiState.Loading -> item { HassaSkeletonList(count = 2) }
      is UiState.Error -> item { HassaErrorState("تعذر تحميل الطلبات", ordersState.message, onRetry = onRetry) }
      is UiState.Success -> {
        val visibleOrders = ordersState.data.filter { order ->
          val st = OrderStatus.fromRaw(order.status)
          when (statusFilter) {
            "NEW" -> st == OrderStatus.CREATED
            "PREP" -> st in listOf(OrderStatus.MERCHANT_ACCEPTED, OrderStatus.MERCHANT_PREPARING, OrderStatus.CAPTAIN_ASSIGNED, OrderStatus.CAPTAIN_TO_PICKUP, OrderStatus.CAPTAIN_PICKED_UP, OrderStatus.CAPTAIN_ON_THE_WAY)
            "DONE" -> st in listOf(OrderStatus.DELIVERED, OrderStatus.CANCELLED, OrderStatus.REJECTED)
            else -> true
          }
        }
        if (visibleOrders.isEmpty()) {
          item { HassaEmptyState("لا توجد طلبات ضمن هذا الفلتر", "ستظهر الطلبات الواردة من الزبائن هنا فوراً.") }
        } else {
          itemsIndexed(visibleOrders, key = { idx, order -> order.id.ifBlank { "mord_$idx" } }) { idx, order ->
            val st = OrderStatus.fromRaw(order.status)
            val netMerchant = (order.subtotalIqd - order.discountIqd - order.commissionIqd).coerceAtLeast(0L)
            val payment = PaymentMethod.fromRaw(order.paymentMethod)
            HassaAnimatedEntrance(index = idx) {
              HassaCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(order.customerName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                  HassaStatusBadge(
                    text = st.labelAr,
                    tone = when (st) {
                      OrderStatus.DELIVERED -> BadgeTone.SUCCESS
                      OrderStatus.REJECTED, OrderStatus.CANCELLED -> BadgeTone.ERROR
                      else -> BadgeTone.PRIMARY
                    },
                  )
                }
                Spacer(Modifier.height(6.dp))
                Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall)
                Text("العنوان: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Text("الدفع: ${if (isAr) payment.labelAr else payment.labelEn}", style = MaterialTheme.typography.labelSmall, color = colors.info)
                if (order.notes.isNotBlank()) {
                  Text("ملاحظات الزبون: ${order.notes}", style = MaterialTheme.typography.bodySmall, color = colors.warning)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                  "صافي متجرك: ${HassaPricingEngine.formatIqd(netMerchant, isAr)} (العمولة: ${HassaPricingEngine.formatIqd(order.commissionIqd, isAr)})",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = colors.secondaryTextAccessible,
                )
                Spacer(Modifier.height(HassaSpacing.md))
                when (st) {
                  OrderStatus.CREATED -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      HassaPrimaryButton(
                        text = "قبول وتجهيز",
                        onClick = { onUpdateOrder(order.id, OrderStatus.MERCHANT_PREPARING, false) },
                        modifier = Modifier.weight(1f),
                      )
                      HassaDestructiveButton(
                        text = "رفض",
                        onClick = { onUpdateOrder(order.id, OrderStatus.REJECTED, false) },
                        modifier = Modifier.weight(1f),
                      )
                    }
                  }
                  OrderStatus.MERCHANT_ACCEPTED, OrderStatus.MERCHANT_PREPARING -> {
                    HassaPrimaryButton(
                      text = "جاهز — إرسال للكباتن",
                      onClick = { onUpdateOrder(order.id, OrderStatus.MERCHANT_PREPARING, true) },
                      modifier = Modifier.fillMaxWidth(),
                    )
                  }
                  else -> {}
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
private fun MerchantProductsTab(
  productsState: UiState<List<ProductItem>>,
  isAr: Boolean,
  onToggleProduct: (String, Boolean) -> Unit,
  onEditProduct: (ProductItem) -> Unit,
  onDeleteProduct: (ProductItem) -> Unit,
  onAddProductClick: () -> Unit,
  onRetry: () -> Unit,
) {
  val colors = LocalHassaColors.current
  when (productsState) {
    is UiState.Loading -> HassaSkeletonList()
    is UiState.Error -> HassaErrorState("تعذر تحميل المنتجات", productsState.message, onRetry = onRetry, modifier = Modifier.fillMaxSize())
    is UiState.Success -> {
      if (productsState.data.isEmpty()) {
        HassaEmptyState(
          title = "قائمة المنتجات فارغة",
          message = "أضف منتجات متجرك مع صورها ليتمكن الزبائن من الطلب مباشرة.",
          ctaText = "إضافة أول منتج",
          onCtaClick = onAddProductClick,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(HassaSpacing.lg),
          verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
        ) {
          itemsIndexed(productsState.data, key = { idx, prod -> prod.id.ifBlank { "prod_$idx" } }) { idx, prod ->
            HassaAnimatedEntrance(index = idx) {
              HassaCard {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  HassaAsyncOrDataImage(
                    imageSource = prod.imageUrl,
                    contentDescription = prod.name,
                    fallbackIcon = Icons.Default.ShoppingBag,
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                  )
                  Spacer(Modifier.width(HassaSpacing.md))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      prod.name,
                      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (prod.description.isNotBlank()) {
                      Text(
                        prod.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    if (prod.optionsSummary.isNotBlank()) {
                      Text(prod.optionsSummary, style = MaterialTheme.typography.labelSmall, color = colors.info, maxLines = 1)
                    }
                    Text(
                      "${HassaPricingEngine.formatIqd(prod.priceIqd, isAr)} • المخزون: ${prod.stockQty}",
                      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                      color = colors.secondaryTextAccessible,
                    )
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    Switch(
                      checked = prod.available,
                      onCheckedChange = { onToggleProduct(prod.id, it) },
                    )
                    Row {
                      IconButton(onClick = { onEditProduct(prod) }) {
                        Icon(Icons.Default.Edit, contentDescription = if (isAr) "تعديل" else "Edit", tint = colors.info)
                      }
                      IconButton(onClick = { onDeleteProduct(prod) }) {
                        Icon(Icons.Default.Delete, contentDescription = if (isAr) "حذف" else "Delete", tint = colors.error)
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
  }
}

@Composable
private fun MerchantOffersTab(
  offersState: UiState<List<MerchantOffer>>,
  isAr: Boolean,
  onAddOfferClick: () -> Unit,
  onRetry: () -> Unit,
) {
  when (offersState) {
    is UiState.Loading -> HassaSkeletonList()
    is UiState.Error -> HassaErrorState("تعذر تحميل العروض", offersState.message, onRetry = onRetry, modifier = Modifier.fillMaxSize())
    is UiState.Success -> {
      if (offersState.data.isEmpty()) {
        HassaEmptyState(
          title = "لا توجد عروض أو كوبونات",
          message = "أنشئ كود خصم لزيادة مبيعات متجرك.",
          ctaText = "إنشاء كوبون",
          onCtaClick = onAddOfferClick,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(HassaSpacing.lg),
          verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
        ) {
          itemsIndexed(offersState.data, key = { idx, offer -> offer.id.ifBlank { "offer_$idx" } }) { idx, offer ->
            HassaAnimatedEntrance(index = idx) {
              HassaCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("${offer.title} (${offer.code})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                  HassaStatusBadge(text = "خصم ${offer.discountPercent}%", tone = BadgeTone.SUCCESS)
                }
                Text("الحد الأدنى للطلب: ${HassaPricingEngine.formatIqd(offer.minOrderIqd, isAr)}", style = MaterialTheme.typography.bodySmall)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MerchantFinanceAndSettingsTab(
  store: MerchantStore?,
  ordersState: UiState<List<HassaOrder>>,
  settlementsState: UiState<List<SettlementRecord>>,
  themeMode: ThemeModePreference,
  language: AppLanguage,
  onGoRegister: () -> Unit,
  onSubmitTicket: (String, String) -> Unit,
  onCycleThemeMode: () -> Unit,
  onToggleLanguage: () -> Unit,
  onSignOut: () -> Unit,
  onRetry: () -> Unit,
) {
  val isAr = language == AppLanguage.ARABIC
  val delivered = (ordersState as? UiState.Success)?.data?.filter { it.status == OrderStatus.DELIVERED.name } ?: emptyList()
  val gross = delivered.sumOf { it.subtotalIqd }
  val commissions = delivered.sumOf { it.commissionIqd }
  var subject by remember { mutableStateOf("") }
  var message by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
  ) {
    if (store == null) {
      item {
        HassaEmptyState(
          title = if (isAr) "سجّل متجرك لتفعيل المالية" else "Register Your Store",
          message = if (isAr) "أكمل بيانات متجرك من تبويب الطلبات لبدء استقبال الطلبات والتسويات." else "Register your store on the Orders tab to start selling.",
          ctaText = if (isAr) "تسجيل المتجر الآن" else "Register Now",
          onCtaClick = onGoRegister,
        )
      }
    }
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(HassaSpacing.md)) {
        HassaStatCard("إجمالي المبيعات", HassaPricingEngine.formatIqd(gross, isAr), Icons.Default.Storefront, BadgeTone.SUCCESS, Modifier.weight(1f))
        HassaStatCard("العمولات", HassaPricingEngine.formatIqd(commissions, isAr), Icons.Default.AccountBalanceWallet, BadgeTone.WARNING, Modifier.weight(1f))
      }
    }
    when (settlementsState) {
      is UiState.Loading -> item { HassaSkeletonList(count = 1) }
      is UiState.Error -> item { HassaErrorState("تعذر تحميل التسويات", settlementsState.message, onRetry = onRetry) }
      is UiState.Success -> {
        if (settlementsState.data.isNotEmpty()) {
          itemsIndexed(settlementsState.data, key = { idx, s -> s.id.ifBlank { "msettle_$idx" } }) { _, s ->
            HassaCard {
              Text("تسوية مالية: ${HassaPricingEngine.formatIqd(s.netPayoutIqd, isAr)} — ${formatSettlementStatus(s.status, isAr)}")
            }
          }
        }
      }
    }
    item {
      HassaCard {
        Text("تواصل مع الإدارة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Spacer(Modifier.height(8.dp))
        HassaTextField(value = subject, onValueChange = { subject = it }, label = "الموضوع")
        Spacer(Modifier.height(8.dp))
        HassaTextField(value = message, onValueChange = { message = it }, label = "التفاصيل", singleLine = false)
        Spacer(Modifier.height(8.dp))
        HassaPrimaryButton(
          text = "إرسال",
          modifier = Modifier.fillMaxWidth(),
          onClick = {
            if (subject.isNotBlank() && message.isNotBlank()) {
              onSubmitTicket(subject, message)
              subject = ""
              message = ""
            }
          },
        )
      }
    }
    item {
      HassaCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          HassaSecondaryButton(if (isAr) "المظهر: ${themeMode.label(isAr)}" else "Theme: ${themeMode.label(isAr)}", onCycleThemeMode, Modifier.weight(1f), icon = Icons.Default.DarkMode)
          HassaSecondaryButton(if (isAr) "English" else "العربية", onToggleLanguage, Modifier.weight(1f), icon = Icons.Default.Language)
        }
        Spacer(Modifier.height(8.dp))
        HassaSecondaryButton("تسجيل الخروج", onSignOut, Modifier.fillMaxWidth(), icon = Icons.Default.Logout)
      }
    }
  }
}

@Composable
private fun ProductEditorDialog(
  existing: ProductItem?,
  isAr: Boolean,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (String, String, Long, Long, String, String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val colors = LocalHassaColors.current

  var name by remember { mutableStateOf(existing?.name.orEmpty()) }
  var desc by remember { mutableStateOf(existing?.description.orEmpty()) }
  var price by remember { mutableStateOf((existing?.priceIqd ?: 5000L).toString()) }
  var stock by remember { mutableStateOf((existing?.stockQty ?: 20L).toString()) }
  var options by remember { mutableStateOf(existing?.optionsSummary.orEmpty()) }
  var imageDataUri by remember { mutableStateOf(existing?.imageUrl.orEmpty()) }
  var isEncodingImage by remember { mutableStateOf(false) }

  // Zero-permission Photo Picker (Play Policy compliant) + JPEG compression to <= 64KB Base64 Data URI
  val imagePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      isEncodingImage = true
      scope.launch {
        imageDataUri = HassaImageEncoder.encodeUriToDataUri(context, uri).orEmpty()
        isEncodingImage = false
      }
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "إضافة منتج جديد" else "تعديل المنتج") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (isEncodingImage) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(if (isAr) "جارٍ ضغط صورة المنتج..." else "Compressing photo...", style = MaterialTheme.typography.bodySmall)
          }
        } else if (imageDataUri.isNotBlank()) {
          HassaAsyncOrDataImage(
            imageSource = imageDataUri,
            contentDescription = name.ifBlank { "صورة المنتج" },
            fallbackIcon = Icons.Default.ShoppingBag,
            modifier = Modifier
              .fillMaxWidth()
              .height(140.dp)
              .clip(RoundedCornerShape(12.dp)),
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          HassaSecondaryButton(
            text = when {
              isEncodingImage -> if (isAr) "جارٍ التحميل..." else "Loading..."
              imageDataUri.isBlank() -> if (isAr) "رفع صورة المنتج" else "Upload Photo"
              else -> if (isAr) "تغيير الصورة" else "Change Photo"
            },
            icon = Icons.Default.PhotoLibrary,
            enabled = !isEncodingImage,
            modifier = Modifier.weight(1f),
            testTag = "pick_product_image_button",
            onClick = {
              imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
          )
          if (imageDataUri.isNotBlank()) {
            IconButton(onClick = { imageDataUri = "" }) {
              Icon(Icons.Default.Close, contentDescription = "إزالة الصورة", tint = colors.error)
            }
          }
        }
        HassaTextField(value = name, onValueChange = { name = it }, label = "اسم المنتج *")
        HassaTextField(value = desc, onValueChange = { desc = it }, label = "الوصف", singleLine = false)
        HassaTextField(value = price, onValueChange = { price = it.filter(Char::isDigit) }, label = "السعر (د.ع) *", keyboardType = KeyboardType.Number)
        HassaTextField(value = stock, onValueChange = { stock = it.filter(Char::isDigit) }, label = "الكمية بالمخزون *", keyboardType = KeyboardType.Number)
        HassaTextField(value = options, onValueChange = { options = it }, label = "الخيارات والإضافات")
      }
    },
    confirmButton = {
      HassaPrimaryButton(
        text = if (existing == null) "حفظ المنتج" else "تحديث المنتج",
        loading = isBusy,
        enabled = !isEncodingImage && name.isNotBlank(),
        onClick = {
          onConfirm(
            name,
            desc,
            price.toLongOrNull() ?: 0L,
            stock.toLongOrNull() ?: 10L,
            options,
            imageDataUri,
          )
        },
      )
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
  )
}

@Composable
private fun AddOfferDialog(
  onDismiss: () -> Unit,
  onConfirm: (String, String, Long, Long) -> Unit,
) {
  var code by remember { mutableStateOf("HASSA10") }
  var title by remember { mutableStateOf("خصم افتتاح") }
  var discount by remember { mutableStateOf("10") }
  var minOrder by remember { mutableStateOf("15000") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("إنشاء عرض / كوبون") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HassaTextField(value = code, onValueChange = { code = it }, label = "كود الكوبون *")
        HassaTextField(value = title, onValueChange = { title = it }, label = "عنوان العرض *")
        HassaTextField(value = discount, onValueChange = { discount = it }, label = "نسبة الخصم (%) *", keyboardType = KeyboardType.Number)
        HassaTextField(value = minOrder, onValueChange = { minOrder = it }, label = "الحد الأدنى للطلب (د.ع)", keyboardType = KeyboardType.Number)
      }
    },
    confirmButton = {
      HassaPrimaryButton(
        text = "نشر العرض",
        onClick = {
          if (code.isNotBlank() && title.isNotBlank()) {
            onConfirm(code, title, discount.toLongOrNull() ?: 10L, minOrder.toLongOrNull() ?: 10000L)
          }
        },
      )
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
  )
}
