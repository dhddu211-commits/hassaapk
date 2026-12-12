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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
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
import com.hassa.shared.core.HassaAppTarget
import com.hassa.shared.core.HassaCategory
import com.hassa.shared.core.HassaPricingEngine
import com.hassa.shared.core.HassaSubscriptionConfig
import com.hassa.shared.core.HassaSubscriptionEngine
import com.hassa.shared.core.MerchantSubscriptionStatus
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
import com.hassa.shared.designsystem.HassaCopyableCodeRow
import com.hassa.shared.designsystem.HassaDestructiveButton
import com.hassa.shared.designsystem.HassaEmptyState
import com.hassa.shared.designsystem.HassaErrorState
import com.hassa.shared.designsystem.HassaMaintenanceBanner
import com.hassa.shared.designsystem.HassaMerchantCodeConfirmSection
import com.hassa.shared.designsystem.HassaNavItem
import com.hassa.shared.designsystem.HassaPalette
import com.hassa.shared.designsystem.HassaPrimaryButton
import com.hassa.shared.designsystem.HassaReceiptPreviewTile
import com.hassa.shared.designsystem.HassaSecondaryButton
import com.hassa.shared.designsystem.HassaSkeletonList
import com.hassa.shared.designsystem.HassaSpacing
import com.hassa.shared.designsystem.HassaStatCard
import com.hassa.shared.designsystem.HassaStatusBadge
import com.hassa.shared.designsystem.HassaTextField
import com.hassa.shared.designsystem.HassaVerificationStepsCard
import com.hassa.shared.designsystem.HassaZoomableImageDialog
import com.hassa.shared.designsystem.HassaZoomedImageSpec
import com.hassa.shared.designsystem.LocalHassaColors
import com.hassa.shared.models.HassaOrder
import com.hassa.shared.models.MerchantOffer
import com.hassa.shared.models.MerchantStore
import com.hassa.shared.models.MerchantSubscriptionPayment
import com.hassa.shared.models.ProductItem
import com.hassa.shared.models.SettlementRecord
import com.hassa.shared.network.HassaRepository
import com.hassa.shared.notifications.HassaNotificationBellButton
import com.hassa.shared.notifications.HassaNotificationCenterSheet
import com.hassa.shared.notifications.HassaNotificationFeedTracker
import com.hassa.shared.notifications.HassaNotificationPermissionEffect
import com.hassa.shared.utilities.HassaAsyncOrDataImage
import com.hassa.shared.utilities.HassaImageEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
  val subscriptionsState by vm.subscriptionsState.collectAsStateWithLifecycle()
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
  var renewingStore by remember { mutableStateOf<MerchantStore?>(null) }
  var zoomedImageSpec by remember { mutableStateOf<HassaZoomedImageSpec?>(null) }
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(storesState, ordersState, settlementsState, subscriptionsState) {
    notifTracker.onMerchantStateUpdated(
      context = context,
      stores = (storesState as? UiState.Success)?.data.orEmpty(),
      orders = (ordersState as? UiState.Success)?.data.orEmpty(),
      settlements = (settlementsState as? UiState.Success)?.data.orEmpty(),
      subscriptions = (subscriptionsState as? UiState.Success)?.data.orEmpty(),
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
                      onRegisterWithSubscription = vm::registerStoreWithSubscription,
                      onPreviewImage = { zoomedImageSpec = it },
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
                      onRenewSubscription = { renewingStore = store },
                      onConfirmActivationCode = { code -> vm.confirmActivationCode(store.id, code) },
                      onPreviewImage = { zoomedImageSpec = it },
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
            subscriptionsState = subscriptionsState,
            isBusy = isBusy,
            themeMode = themeMode,
            language = language,
            onGoRegister = { navigateToTab("orders") },
            onRenewSubscription = { activeStore?.let { renewingStore = it } },
            onConfirmActivationCode = { code -> activeStore?.id?.let { id -> vm.confirmActivationCode(id, code) } },
            onPreviewImage = { zoomedImageSpec = it },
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

  renewingStore?.let { targetStore ->
    MerchantSubscriptionPaymentDialog(
      store = targetStore,
      isAr = isAr,
      isBusy = isBusy,
      onPreviewImage = { zoomedImageSpec = it },
      onDismiss = { renewingStore = null },
      onSubmitPayment = { senderName, senderCardOrPhone, transferReference, receiptImageUrl ->
        vm.submitMonthlySubscription(
          store = targetStore,
          senderName = senderName,
          senderCardOrPhone = senderCardOrPhone,
          transferReference = transferReference,
          receiptImageUrl = receiptImageUrl,
        )
        renewingStore = null
      },
    )
  }

  zoomedImageSpec?.let { spec ->
    HassaZoomableImageDialog(
      spec = spec,
      isAr = isAr,
      onDismiss = { zoomedImageSpec = null },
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
private fun MasterCardPaymentCard(
  isAr: Boolean,
  modifier: Modifier = Modifier,
) {
  val clipboard = LocalClipboardManager.current
  val colors = LocalHassaColors.current
  var copied by remember { mutableStateOf(false) }

  HassaCard(
    containerColor = HassaPalette.Navy,
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
          imageVector = Icons.Default.CreditCard,
          contentDescription = null,
          tint = HassaPalette.PrimaryYellow,
          modifier = Modifier.size(22.dp),
        )
        Text(
          text = if (isAr) HassaSubscriptionConfig.BANK_NAME_AR else HassaSubscriptionConfig.BANK_NAME_EN,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = Color.White,
        )
      }
      Surface(
        color = HassaPalette.PrimaryYellow,
        shape = RoundedCornerShape(8.dp),
      ) {
        Text(
          text = if (isAr) "10,000 د.ع / شهرياً" else "10,000 IQD / mo",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = HassaPalette.Navy,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }
    Spacer(Modifier.height(10.dp))
    Text(
      text = if (isAr) "رقم الماستركارد للتحويل" else "MasterCard Account Number",
      style = MaterialTheme.typography.labelSmall,
      color = Color.White.copy(alpha = 0.72f),
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = HassaSubscriptionConfig.MASTERCARD_NUMBER,
        style = MaterialTheme.typography.headlineSmall.copy(
          fontWeight = FontWeight.ExtraBold,
          fontFamily = FontFamily.Monospace,
        ),
        color = HassaPalette.PrimaryYellow,
      )
      Surface(
        onClick = {
          clipboard.setText(AnnotatedString(HassaSubscriptionConfig.MASTERCARD_NUMBER))
          copied = true
        },
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.testTag("copy_mastercard_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
            contentDescription = if (isAr) "نسخ رقم الماستركارد" else "Copy MasterCard",
            tint = HassaPalette.PrimaryYellow,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = if (copied) (if (isAr) "تم النسخ" else "Copied") else (if (isAr) "نسخ" else "Copy"),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
          )
        }
      }
    }
    Spacer(Modifier.height(6.dp))
    Text(
      text = if (isAr) "حامل البطاقة (المالك): ${HassaSubscriptionConfig.MASTERCARD_HOLDER}" else "Cardholder: ${HassaSubscriptionConfig.MASTERCARD_HOLDER}",
      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
      color = Color.White,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = if (isAr) {
        "الاشتراك الشهري إلزامي بقيمة 10,000 د.ع كل 30 يوماً — لا يمكن إكمال فتح المتجر أو تشغيله إلا بعد الدفع وتأكيد الحوالة."
      } else {
        "Mandatory 10,000 IQD monthly subscription (renews every 30 days) — store activation requires verified transfer."
      },
      style = MaterialTheme.typography.bodySmall,
      color = Color.White.copy(alpha = 0.8f),
    )
    if (copied) {
      Spacer(Modifier.height(4.dp))
      Text(
        text = if (isAr) "تم نسخ الرقم ${HassaSubscriptionConfig.MASTERCARD_NUMBER} للحافظة" else "Copied ${HassaSubscriptionConfig.MASTERCARD_NUMBER}",
        style = MaterialTheme.typography.labelSmall,
        color = colors.primary,
      )
    }
  }
}

@Composable
private fun MerchantOnboardingScreen(
  isBusy: Boolean,
  isAr: Boolean,
  onRegisterWithSubscription: (String, String, String, HassaCategory, NinevehZone, String, String, String, String, String, String, String, String) -> Unit,
  onPreviewImage: (HassaZoomedImageSpec) -> Unit,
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

  var senderName by remember { mutableStateOf("") }
  var senderCardOrPhone by remember { mutableStateOf("") }
  var transferReference by remember { mutableStateOf("") }
  var receiptImageDataUri by remember { mutableStateOf("") }
  var isEncodingReceipt by remember { mutableStateOf(false) }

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

  val receiptPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      isEncodingReceipt = true
      scope.launch {
        receiptImageDataUri = HassaImageEncoder.encodeUriToDataUri(context, uri).orEmpty()
        isEncodingReceipt = false
      }
    }
  }

  val canCompleteOnboarding = !isEncodingLogo &&
    !isEncodingReceipt &&
    ownerName.isNotBlank() &&
    storeName.isNotBlank() &&
    phone.isNotBlank() &&
    address.isNotBlank() &&
    transferReference.trim().length >= 3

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
        HorizontalDivider()
        Spacer(Modifier.height(HassaSpacing.md))

        MasterCardPaymentCard(isAr = isAr)
        Spacer(Modifier.height(HassaSpacing.md))

        HassaTextField(
          value = transferReference,
          onValueChange = { transferReference = it },
          label = if (isAr) "رقم إشعار / مرجع التحويل (إلزامي للدفع) *" else "MasterCard Transfer Reference *",
          placeholder = if (isAr) "أدخل رقم العملية أو آخر 6 أرقام من الإشعار" else "Transfer ref / receipt ID",
          errorText = if (transferReference.isNotEmpty() && transferReference.trim().length < 3) {
            if (isAr) "يجب إدخال رقم الإشعار (3 أحرف على الأقل) لإكمال فتح المتجر" else "Min 3 characters required"
          } else null,
          testTag = "onboarding_transfer_ref_input",
        )
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaTextField(
          value = senderName,
          onValueChange = { senderName = it },
          label = if (isAr) "اسم صاحب البطاقة المرسلة (اختياري)" else "Sender Name (Optional)",
          placeholder = ownerName,
        )
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaTextField(
          value = senderCardOrPhone,
          onValueChange = { senderCardOrPhone = it },
          label = if (isAr) "آخر أرقام بطاقة المرسل / الهاتف" else "Sender Card / Phone",
          keyboardType = KeyboardType.Phone,
        )
        Spacer(Modifier.height(HassaSpacing.sm))
        if (isEncodingReceipt) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(if (isAr) "جارٍ ضغط صورة الإيصال..." else "Compressing receipt...", style = MaterialTheme.typography.bodySmall)
          }
        } else if (receiptImageDataUri.isNotBlank()) {
          HassaReceiptPreviewTile(
            imageSource = receiptImageDataUri,
            title = if (isAr) "صورة إيصال التحويل المرفقة" else "Attached Transfer Receipt",
            isAr = isAr,
            onClick = {
              onPreviewImage(
                HassaZoomedImageSpec(
                  imageSource = receiptImageDataUri,
                  title = if (isAr) "معاينة وصل التحويل" else "Transfer Receipt Preview",
                  subtitle = storeName.ifBlank { if (isAr) "تسجيل متجر جديد" else "New Store" },
                  copyableCodes = listOfNotNull(
                    transferReference.trim().takeIf { it.isNotBlank() }?.let { (if (isAr) "مرجع التحويل" else "Ref") to it },
                  ),
                ),
              )
            },
          )
          Spacer(Modifier.height(6.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          HassaSecondaryButton(
            text = when {
              isEncodingReceipt -> if (isAr) "جارٍ الرفع..." else "Uploading..."
              receiptImageDataUri.isBlank() -> if (isAr) "إرفاق صورة وصل التحويل (اختياري)" else "Attach Transfer Receipt"
              else -> if (isAr) "تغيير صورة الوصل" else "Change Receipt"
            },
            icon = Icons.Default.PhotoLibrary,
            enabled = !isEncodingReceipt,
            modifier = Modifier.weight(1f),
            testTag = "pick_onboarding_receipt_button",
            onClick = {
              receiptPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
          )
          if (receiptImageDataUri.isNotBlank()) {
            IconButton(onClick = { receiptImageDataUri = "" }) {
              Icon(Icons.Default.Close, contentDescription = "إزالة صورة الوصل", tint = colors.error)
            }
          }
        }

        Spacer(Modifier.height(HassaSpacing.lg))
        if (transferReference.trim().length < 3) {
          Surface(
            color = colors.warning.copy(alpha = 0.14f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Default.Lock, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
              Text(
                text = if (isAr) {
                  "لن يكتمل فتح المتجر قبل تحويل 10,000 د.ع إلى الماستركارد ${HassaSubscriptionConfig.MASTERCARD_NUMBER} وإدخال رقم الإشعار."
                } else {
                  "Enter your 10,000 IQD MasterCard transfer reference to complete store opening."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.warning,
              )
            }
          }
          Spacer(Modifier.height(HassaSpacing.sm))
        }

        HassaPrimaryButton(
          text = if (isAr) "دفع 10,000 د.ع وإكمال تسجيل المتجر" else "Pay 10,000 IQD & Register Store",
          loading = isBusy,
          enabled = canCompleteOnboarding,
          modifier = Modifier.fillMaxWidth().testTag("register_merchant_button"),
          onClick = {
            onRegisterWithSubscription(
              ownerName,
              storeName,
              phone,
              selectedCat,
              selectedZone,
              address,
              desc,
              hours,
              logoDataUri,
              senderName,
              senderCardOrPhone,
              transferReference,
              receiptImageDataUri,
            )
          },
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
  onRenewSubscription: () -> Unit,
  onConfirmActivationCode: (String) -> Unit,
  onPreviewImage: (HassaZoomedImageSpec) -> Unit,
  onUpdateOrder: (String, OrderStatus, Boolean) -> Unit,
  onRetry: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val colors = LocalHassaColors.current
  val approval = ApprovalStatus.fromRaw(store.approvalStatus)
  val subStatus = HassaSubscriptionEngine.effectiveStatus(store)
  val isSubActive = HassaSubscriptionEngine.isSubscriptionActive(store)
  val daysLeft = HassaSubscriptionEngine.daysRemaining(store)
  val dueSoon = HassaSubscriptionEngine.isRenewalDueSoon(store)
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
                .clip(RoundedCornerShape(14.dp))
                .let { mod ->
                  if (store.logoUrl.isNotBlank()) {
                    mod.clickable {
                      onPreviewImage(
                        HassaZoomedImageSpec(
                          imageSource = store.logoUrl,
                          title = store.storeName,
                          subtitle = if (isAr) "شعار المتجر الرسمي" else "Store Logo",
                        ),
                      )
                    }
                  } else mod
                },
              placeholderBg = HassaPalette.PrimaryYellow.copy(alpha = 0.2f),
            )
            Spacer(Modifier.width(HassaSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
              Text(store.storeName, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
              Text("${NinevehZone.fromId(store.zoneId).nameAr} • ${store.workingHours}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
              Spacer(Modifier.height(4.dp))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                  HassaStatusBadge(
                    text = approval.labelAr,
                    tone = if (approval == ApprovalStatus.APPROVED) BadgeTone.SUCCESS else BadgeTone.WARNING,
                  )
                }
                item {
                  HassaStatusBadge(
                    text = if (isSubActive) (if (isAr) "اشتراك نشط ($daysLeft يوم)" else "Active ($daysLeft d)") else subStatus.labelAr,
                    tone = when (subStatus) {
                      MerchantSubscriptionStatus.ACTIVE -> if (dueSoon) BadgeTone.WARNING else BadgeTone.SUCCESS
                      MerchantSubscriptionStatus.PENDING_VERIFICATION -> BadgeTone.INFO
                      else -> BadgeTone.ERROR
                    },
                  )
                }
                if (store.subscriptionConfirmedByMerchant) {
                  item {
                    HassaStatusBadge(
                      text = if (isAr) "موثّق بالكود ✓" else "Code Verified ✓",
                      tone = BadgeTone.SUCCESS,
                    )
                  }
                }
              }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Switch(
                checked = store.openNow && isSubActive,
                onCheckedChange = { wantOpen ->
                  if (wantOpen && !isSubActive) {
                    onRenewSubscription()
                  } else {
                    onToggleOpen(wantOpen)
                  }
                },
                modifier = Modifier.testTag("store_open_switch"),
              )
              Text(
                text = when {
                  !isSubActive -> if (isAr) "مقفل (اشتراك)" else "Locked"
                  store.openNow -> if (isAr) "مفتوح" else "Open"
                  else -> if (isAr) "مغلق" else "Closed"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (!isSubActive) colors.error else colors.textSecondary,
              )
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

    if (!isSubActive || dueSoon) {
      item {
        HassaCard(
          containerColor = if (!isSubActive) colors.error.copy(alpha = 0.08f) else colors.warning.copy(alpha = 0.1f),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = if (!isSubActive) Icons.Default.Lock else Icons.Default.CreditCard,
              contentDescription = null,
              tint = if (!isSubActive) colors.error else colors.warning,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = when (subStatus) {
                  MerchantSubscriptionStatus.PENDING_VERIFICATION ->
                    if (isAr) "حوالة الاشتراك قيد التحقق من الإدارة" else "Payment Pending Verification"
                  MerchantSubscriptionStatus.ACTIVE ->
                    if (isAr) "تنبيه التجديد الشهري: متبقي $daysLeft يوم" else "Renewal Due in $daysLeft days"
                  MerchantSubscriptionStatus.EXPIRED ->
                    if (isAr) "انتهى الاشتراك الشهري — المتجر مغلق حتى التجديد" else "Monthly Subscription Expired"
                  else ->
                    if (isAr) "يجب دفع الاشتراك الشهري (10,000 د.ع) لإكمال فتح المتجر" else "Monthly Subscription Required (10,000 IQD)"
                },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (!isSubActive) colors.error else colors.warning,
              )
              Text(
                text = if (isAr) {
                  "حوالة إلى ${HassaSubscriptionConfig.BANK_NAME_AR} رقم ${HassaSubscriptionConfig.MASTERCARD_NUMBER} (${HassaSubscriptionConfig.MASTERCARD_HOLDER})"
                } else {
                  "Transfer 10,000 IQD to MasterCard ${HassaSubscriptionConfig.MASTERCARD_NUMBER} (${HassaSubscriptionConfig.MASTERCARD_HOLDER})"
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
              )
              if (store.subscriptionNote.isNotBlank()) {
                Text(
                  text = store.subscriptionNote,
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.error,
                )
              }
            }
          }
          Spacer(Modifier.height(HassaSpacing.sm))
          HassaPrimaryButton(
            text = if (subStatus == MerchantSubscriptionStatus.PENDING_VERIFICATION) {
              if (isAr) "إرسال/تحديث وصل التحويل (10,000 د.ع)" else "Update Payment Receipt"
            } else {
              if (isAr) "دفع / تجديد الاشتراك الشهري (10,000 د.ع)" else "Pay / Renew Monthly (10,000 IQD)"
            },
            icon = Icons.Default.CreditCard,
            onClick = onRenewSubscription,
            modifier = Modifier.fillMaxWidth(),
            testTag = "renew_subscription_button",
          )
        }
      }
    }

    val hasVerificationDetails = store.subscriptionRequestCode.isNotBlank() ||
      store.subscriptionLastRef.isNotBlank() ||
      store.subscriptionConfirmationCode.isNotBlank() ||
      store.subscriptionLastReceiptUrl.isNotBlank() ||
      store.subscriptionAdminReceiptUrl.isNotBlank() ||
      store.subscriptionNote.isNotBlank()

    if (hasVerificationDetails) {
      item {
        HassaCard {
          Text(
            text = if (isAr) "رموز التأكيد وصور الوثائق" else "Verification Codes & Receipts",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          )
          Spacer(Modifier.height(8.dp))
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (store.subscriptionRequestCode.isNotBlank()) {
              HassaCopyableCodeRow(
                label = if (isAr) "كود طلب الدفع" else "Payment Code",
                code = store.subscriptionRequestCode,
                isAr = isAr,
                testTag = "merchant_order_payment_code",
              )
            }
            if (store.subscriptionLastRef.isNotBlank()) {
              HassaCopyableCodeRow(
                label = if (isAr) "مرجع الحوالة المرسل" else "Transfer Reference",
                code = store.subscriptionLastRef,
                isAr = isAr,
                testTag = "merchant_order_transfer_ref",
              )
            }
            if (store.subscriptionConfirmationCode.isNotBlank()) {
              HassaMerchantCodeConfirmSection(
                store = store,
                isBusy = isBusy,
                isAr = isAr,
                onConfirmCode = onConfirmActivationCode,
              )
            }
            val codePairs = listOfNotNull(
              store.subscriptionRequestCode.takeIf { it.isNotBlank() }?.let { (if (isAr) "كود الطلب" else "Payment Code") to it },
              store.subscriptionConfirmationCode.takeIf { it.isNotBlank() }?.let { (if (isAr) "كود التفعيل" else "Activation Code") to it },
              store.subscriptionLastRef.takeIf { it.isNotBlank() }?.let { (if (isAr) "مرجع التحويل" else "Ref") to it },
            )
            if (store.subscriptionLastReceiptUrl.isNotBlank()) {
              HassaReceiptPreviewTile(
                imageSource = store.subscriptionLastReceiptUrl,
                title = if (isAr) "صورة وصل التاجر المرسلة" else "Merchant Receipt Screenshot",
                isAr = isAr,
                testTag = "merchant_last_receipt_preview",
                onClick = {
                  onPreviewImage(
                    HassaZoomedImageSpec(
                      imageSource = store.subscriptionLastReceiptUrl,
                      title = if (isAr) "وصل التاجر — ${store.storeName}" else "Merchant Receipt",
                      subtitle = store.subscriptionLastRef,
                      copyableCodes = codePairs,
                    ),
                  )
                },
              )
            }
            if (store.subscriptionAdminReceiptUrl.isNotBlank()) {
              HassaReceiptPreviewTile(
                imageSource = store.subscriptionAdminReceiptUrl,
                title = if (isAr) "صورة تأكيد الإدارة" else "Admin Confirmation Image",
                isAr = isAr,
                testTag = "merchant_admin_receipt_preview",
                onClick = {
                  onPreviewImage(
                    HassaZoomedImageSpec(
                      imageSource = store.subscriptionAdminReceiptUrl,
                      title = if (isAr) "تأكيد الإدارة — ${store.storeName}" else "Admin Confirmation",
                      subtitle = store.subscriptionConfirmationCode,
                      copyableCodes = codePairs,
                    ),
                  )
                },
              )
            }
            if (store.subscriptionVerifiedAtMs > 0L) {
              val verifiedAt = remember(store.subscriptionVerifiedAtMs) {
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(store.subscriptionVerifiedAtMs))
              }
              Text(
                text = if (isAr) "آخر مراجعة من الإدارة: $verifiedAt" else "Last reviewed: $verifiedAt",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
              )
            }
            if (store.subscriptionNote.isNotBlank()) {
              Text(
                text = store.subscriptionNote,
                style = MaterialTheme.typography.labelSmall,
                color = if (subStatus == MerchantSubscriptionStatus.REJECTED) colors.error else colors.textSecondary,
              )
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
                        text = if (isSubActive) "قبول وتجهيز" else "جدّد الاشتراك للقبول",
                        onClick = {
                          if (isSubActive) {
                            onUpdateOrder(order.id, OrderStatus.MERCHANT_PREPARING, false)
                          } else {
                            onRenewSubscription()
                          }
                        },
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
                      text = if (isSubActive) "جاهز — إرسال للكباتن" else "جدّد الاشتراك للإرسال",
                      onClick = {
                        if (isSubActive) {
                          onUpdateOrder(order.id, OrderStatus.MERCHANT_PREPARING, true)
                        } else {
                          onRenewSubscription()
                        }
                      },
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
  subscriptionsState: UiState<List<MerchantSubscriptionPayment>>,
  isBusy: Boolean,
  themeMode: ThemeModePreference,
  language: AppLanguage,
  onGoRegister: () -> Unit,
  onRenewSubscription: () -> Unit,
  onConfirmActivationCode: (String) -> Unit,
  onPreviewImage: (HassaZoomedImageSpec) -> Unit,
  onSubmitTicket: (String, String) -> Unit,
  onCycleThemeMode: () -> Unit,
  onToggleLanguage: () -> Unit,
  onSignOut: () -> Unit,
  onRetry: () -> Unit,
) {
  val isAr = language == AppLanguage.ARABIC
  val colors = LocalHassaColors.current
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
          message = if (isAr) "أكمل بيانات متجرك ودفع الاشتراك الشهري (10,000 د.ع) من تبويب الطلبات." else "Register your store on the Orders tab to start selling.",
          ctaText = if (isAr) "تسجيل المتجر الآن" else "Register Now",
          onCtaClick = onGoRegister,
        )
      }
    } else {
      val effStatus = HassaSubscriptionEngine.effectiveStatus(store)
      val isActive = HassaSubscriptionEngine.isSubscriptionActive(store)
      val daysLeft = HassaSubscriptionEngine.daysRemaining(store)
      item {
        HassaVerificationStepsCard(store = store, isAr = isAr)
      }
      item {
        HassaCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(
                imageVector = if (isActive) Icons.Default.Verified else Icons.Default.Lock,
                contentDescription = null,
                tint = if (isActive) colors.success else colors.error,
              )
              Text(
                text = if (isAr) "الاشتراك الشهري للمتجر" else "Store Monthly Subscription",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              )
            }
            HassaStatusBadge(
              text = effStatus.labelAr,
              tone = when (effStatus) {
                MerchantSubscriptionStatus.ACTIVE -> BadgeTone.SUCCESS
                MerchantSubscriptionStatus.PENDING_VERIFICATION -> BadgeTone.INFO
                else -> BadgeTone.ERROR
              },
            )
          }
          Spacer(Modifier.height(6.dp))
          Text(
            text = if (isAr) {
              "القيمة الشهرية: 10,000 د.ع كل 30 يوماً • الأشهر المدفوعة: ${store.subscriptionPaidMonths}"
            } else {
              "Fee: 10,000 IQD / 30 days • Paid months: ${store.subscriptionPaidMonths}"
            },
            style = MaterialTheme.typography.bodySmall,
          )
          if (store.subscriptionExpiresAtMs > 0L) {
            val expiryLabel = remember(store.subscriptionExpiresAtMs) {
              SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(store.subscriptionExpiresAtMs))
            }
            Text(
              text = if (isAr) "تاريخ الانتهاء: $expiryLabel (متبقي $daysLeft يوم)" else "Expires: $expiryLabel ($daysLeft days left)",
              style = MaterialTheme.typography.bodySmall,
              color = if (daysLeft <= HassaSubscriptionConfig.RENEWAL_WARNING_DAYS) colors.warning else colors.textSecondary,
            )
          }
          if (store.subscriptionNote.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
              store.subscriptionNote,
              style = MaterialTheme.typography.labelSmall,
              color = if (effStatus == MerchantSubscriptionStatus.REJECTED) colors.error else colors.textSecondary,
            )
          }
          Spacer(Modifier.height(HassaSpacing.sm))
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (store.subscriptionRequestCode.isNotBlank()) {
              HassaCopyableCodeRow(
                label = if (isAr) "كود طلب الدفع" else "Payment Code",
                code = store.subscriptionRequestCode,
                isAr = isAr,
              )
            }
            if (store.subscriptionLastRef.isNotBlank()) {
              HassaCopyableCodeRow(
                label = if (isAr) "مرجع الحوالة" else "Transfer Reference",
                code = store.subscriptionLastRef,
                isAr = isAr,
              )
            }
            HassaMerchantCodeConfirmSection(
              store = store,
              isBusy = isBusy,
              isAr = isAr,
              onConfirmCode = onConfirmActivationCode,
            )
            val financeCodes = listOfNotNull(
              store.subscriptionRequestCode.takeIf { it.isNotBlank() }?.let { (if (isAr) "كود الطلب" else "Payment Code") to it },
              store.subscriptionConfirmationCode.takeIf { it.isNotBlank() }?.let { (if (isAr) "كود التفعيل" else "Activation Code") to it },
              store.subscriptionLastRef.takeIf { it.isNotBlank() }?.let { (if (isAr) "مرجع التحويل" else "Ref") to it },
            )
            if (store.subscriptionLastReceiptUrl.isNotBlank()) {
              HassaReceiptPreviewTile(
                imageSource = store.subscriptionLastReceiptUrl,
                title = if (isAr) "صورة وصل التاجر" else "Merchant Receipt",
                isAr = isAr,
                onClick = {
                  onPreviewImage(
                    HassaZoomedImageSpec(
                      imageSource = store.subscriptionLastReceiptUrl,
                      title = if (isAr) "وصل التاجر — ${store.storeName}" else "Merchant Receipt",
                      subtitle = store.subscriptionLastRef,
                      copyableCodes = financeCodes,
                    ),
                  )
                },
              )
            }
            if (store.subscriptionAdminReceiptUrl.isNotBlank()) {
              HassaReceiptPreviewTile(
                imageSource = store.subscriptionAdminReceiptUrl,
                title = if (isAr) "صورة تأكيد الإدارة" else "Admin Confirmation Image",
                isAr = isAr,
                onClick = {
                  onPreviewImage(
                    HassaZoomedImageSpec(
                      imageSource = store.subscriptionAdminReceiptUrl,
                      title = if (isAr) "تأكيد الإدارة — ${store.storeName}" else "Admin Confirmation",
                      subtitle = store.subscriptionConfirmationCode,
                      copyableCodes = financeCodes,
                    ),
                  )
                },
              )
            }
          }
          Spacer(Modifier.height(HassaSpacing.sm))
          MasterCardPaymentCard(isAr = isAr)
          Spacer(Modifier.height(HassaSpacing.sm))
          HassaPrimaryButton(
            text = if (isAr) "دفع / تجديد الاشتراك الشهري (10,000 د.ع)" else "Pay / Renew Monthly Subscription",
            icon = Icons.Default.CreditCard,
            onClick = onRenewSubscription,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }

    when (subscriptionsState) {
      is UiState.Loading -> {}
      is UiState.Error -> {}
      is UiState.Success -> {
        if (subscriptionsState.data.isNotEmpty()) {
          item {
            Text(
              text = if (isAr) "سجل دفعات الاشتراك الشهري" else "Subscription Payment History",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
          }
          itemsIndexed(subscriptionsState.data, key = { idx, sub -> sub.id.ifBlank { "msub_$idx" } }) { _, sub ->
            val subCodes = listOfNotNull(
              sub.paymentCode.takeIf { it.isNotBlank() }?.let { (if (isAr) "كود الدفعة" else "Pay Code") to it },
              sub.confirmationCode.takeIf { it.isNotBlank() }?.let { (if (isAr) "كود التفعيل" else "Confirm Code") to it },
              sub.transferReference.takeIf { it.isNotBlank() }?.let { (if (isAr) "المرجع" else "Ref") to it },
            )
            HassaCard {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "${HassaPricingEngine.formatIqd(sub.amountIqd, isAr)} • ${sub.billingMonthLabel.ifBlank { "شهري" }}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  )
                  HassaStatusBadge(
                    text = when (sub.status) {
                      "APPROVED" -> if (isAr) "مؤكد ومفعّل" else "Confirmed"
                      "REJECTED" -> if (isAr) "مرفوض" else "Rejected"
                      else -> if (isAr) "قيد المراجعة" else "Pending"
                    },
                    tone = when (sub.status) {
                      "APPROVED" -> BadgeTone.SUCCESS
                      "REJECTED" -> BadgeTone.ERROR
                      else -> BadgeTone.INFO
                    },
                  )
                }
                if (sub.paymentCode.isNotBlank()) {
                  HassaCopyableCodeRow(
                    label = if (isAr) "كود طلب الدفعة" else "Payment Code",
                    code = sub.paymentCode,
                    isAr = isAr,
                  )
                }
                HassaCopyableCodeRow(
                  label = if (isAr) "مرجع الحوالة → ${sub.targetCardNumber}" else "Ref → ${sub.targetCardNumber}",
                  code = sub.transferReference,
                  isAr = isAr,
                )
                if (sub.confirmationCode.isNotBlank()) {
                  HassaCopyableCodeRow(
                    label = if (isAr) "كود التفعيل من الإدارة" else "Admin Confirmation Code",
                    code = sub.confirmationCode,
                    highlighted = true,
                    isAr = isAr,
                  )
                }
                if (sub.receiptImageUrl.isNotBlank()) {
                  HassaReceiptPreviewTile(
                    imageSource = sub.receiptImageUrl,
                    title = if (isAr) "وصل التاجر" else "Merchant Receipt",
                    isAr = isAr,
                    onClick = {
                      onPreviewImage(
                        HassaZoomedImageSpec(
                          imageSource = sub.receiptImageUrl,
                          title = if (isAr) "وصل الدفعة — ${sub.billingMonthLabel}" else "Payment Receipt",
                          subtitle = sub.transferReference,
                          copyableCodes = subCodes,
                        ),
                      )
                    },
                  )
                }
                if (sub.adminReceiptImageUrl.isNotBlank()) {
                  HassaReceiptPreviewTile(
                    imageSource = sub.adminReceiptImageUrl,
                    title = if (isAr) "صورة تأكيد الإدارة" else "Admin Confirmation Receipt",
                    isAr = isAr,
                    onClick = {
                      onPreviewImage(
                        HassaZoomedImageSpec(
                          imageSource = sub.adminReceiptImageUrl,
                          title = if (isAr) "صورة تأكيد الإدارة — ${sub.billingMonthLabel}" else "Admin Confirmation",
                          subtitle = sub.confirmationCode,
                          copyableCodes = subCodes,
                        ),
                      )
                    },
                  )
                }
                if (sub.reviewedByEmail.isNotBlank() || sub.reviewedAtMs > 0L) {
                  val revTime = if (sub.reviewedAtMs > 0L) {
                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(sub.reviewedAtMs))
                  } else ""
                  Text(
                    text = listOfNotNull(
                      sub.reviewedByEmail.takeIf { it.isNotBlank() }?.let { if (isAr) "المراجع: $it" else "Reviewed by: $it" },
                      revTime.takeIf { it.isNotBlank() },
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                  )
                }
                if (sub.adminNote.isNotBlank()) {
                  Text(
                    text = if (isAr) "ملاحظة الإدارة: ${sub.adminNote}" else "Admin note: ${sub.adminNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (sub.status == "REJECTED") colors.error else colors.textSecondary,
                  )
                }
                if (sub.status == "REJECTED") {
                  HassaSecondaryButton(
                    text = if (isAr) "إعادة إرسال حوالة ووصولات جديدة" else "Resubmit Transfer & Receipt",
                    icon = Icons.Default.Refresh,
                    onClick = onRenewSubscription,
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }
            }
          }
        }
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
private fun MerchantSubscriptionPaymentDialog(
  store: MerchantStore,
  isAr: Boolean,
  isBusy: Boolean,
  onPreviewImage: (HassaZoomedImageSpec) -> Unit,
  onDismiss: () -> Unit,
  onSubmitPayment: (String, String, String, String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val colors = LocalHassaColors.current

  var senderName by remember { mutableStateOf(store.ownerName) }
  var senderCardOrPhone by remember { mutableStateOf(store.phone) }
  var transferReference by remember { mutableStateOf("") }
  var receiptDataUri by remember { mutableStateOf("") }
  var isEncodingReceipt by remember { mutableStateOf(false) }

  val receiptLauncher = rememberLauncherForActivityResult(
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

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (isAr) "دفع الاشتراك الشهري (10,000 د.ع)" else "Pay Monthly Subscription") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        MasterCardPaymentCard(isAr = isAr)
        HassaTextField(
          value = transferReference,
          onValueChange = { transferReference = it },
          label = if (isAr) "رقم إشعار / مرجع الحوالة *" else "Transfer Reference *",
          placeholder = if (isAr) "مثال: 782341 أو رقم الوصل" else "Receipt reference",
          testTag = "renewal_transfer_ref_input",
        )
        HassaTextField(
          value = senderName,
          onValueChange = { senderName = it },
          label = if (isAr) "اسم المحوّل" else "Sender Name",
        )
        HassaTextField(
          value = senderCardOrPhone,
          onValueChange = { senderCardOrPhone = it },
          label = if (isAr) "بطاقة أو هاتف المرسل" else "Sender Card / Phone",
          keyboardType = KeyboardType.Phone,
        )
        if (isEncodingReceipt) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(if (isAr) "جارٍ ضغط الوصل..." else "Compressing receipt...", style = MaterialTheme.typography.bodySmall)
          }
        } else if (receiptDataUri.isNotBlank()) {
          HassaReceiptPreviewTile(
            imageSource = receiptDataUri,
            title = if (isAr) "صورة إيصال الاشتراك" else "Subscription Receipt",
            isAr = isAr,
            onClick = {
              onPreviewImage(
                HassaZoomedImageSpec(
                  imageSource = receiptDataUri,
                  title = if (isAr) "معاينة وصل الاشتراك — ${store.storeName}" else "Receipt Preview",
                  subtitle = transferReference.ifBlank { store.storeName },
                  copyableCodes = listOfNotNull(
                    transferReference.trim().takeIf { it.isNotBlank() }?.let { (if (isAr) "المرجع" else "Ref") to it },
                  ),
                ),
              )
            },
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          HassaSecondaryButton(
            text = when {
              isEncodingReceipt -> if (isAr) "جارٍ الضغط..." else "Compressing..."
              receiptDataUri.isBlank() -> if (isAr) "إرفاق صورة الوصل (اختياري)" else "Attach Receipt"
              else -> if (isAr) "تغيير صورة الوصل" else "Change Receipt"
            },
            icon = Icons.Default.PhotoLibrary,
            enabled = !isEncodingReceipt,
            modifier = Modifier.weight(1f),
            testTag = "pick_renewal_receipt_button",
            onClick = {
              receiptLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
          )
          if (receiptDataUri.isNotBlank()) {
            IconButton(onClick = { receiptDataUri = "" }) {
              Icon(Icons.Default.Close, contentDescription = "إزالة الصورة", tint = colors.error)
            }
          }
        }
      }
    },
    confirmButton = {
      HassaPrimaryButton(
        text = if (isAr) "إرسال تأكيد الدفع" else "Submit Payment",
        loading = isBusy,
        enabled = !isEncodingReceipt && transferReference.trim().length >= 3,
        testTag = "submit_renewal_payment_button",
        onClick = {
          onSubmitPayment(senderName, senderCardOrPhone, transferReference, receiptDataUri)
        },
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") }
    },
  )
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
