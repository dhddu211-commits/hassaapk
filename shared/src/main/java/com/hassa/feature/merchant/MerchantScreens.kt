package com.hassa.feature.merchant

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.hassa.shared.core.ThemeModePreference
import com.hassa.shared.core.UiState
import com.hassa.shared.core.formatSettlementStatus
import com.hassa.shared.designsystem.BadgeTone
import com.hassa.shared.designsystem.HassaAdaptiveScaffold
import com.hassa.shared.designsystem.HassaCard
import com.hassa.shared.designsystem.HassaDestructiveButton
import com.hassa.shared.designsystem.HassaEmptyState
import com.hassa.shared.designsystem.HassaErrorState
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
import com.hassa.shared.network.HassaRepository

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
  val actionMessage by vm.actionMessage.collectAsStateWithLifecycle()
  val isBusy by vm.isBusy.collectAsStateWithLifecycle()

  var selectedTab by rememberSaveable { mutableStateOf("orders") }
  var showAddProductDialog by remember { mutableStateOf(false) }
  var showAddOfferDialog by remember { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }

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
                isAr = isAr,
                onToggleOpen = { vm.toggleStoreOpen(store.id, it) },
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
                onCtaClick = { selectedTab = "orders" },
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              MerchantProductsTab(
                store = store,
                productsState = productsState,
                isAr = isAr,
                onToggleProduct = { productId, avail -> vm.toggleProductAvailable(store.id, productId, avail) },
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
                onCtaClick = { selectedTab = "orders" },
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
        onGoRegister = { selectedTab = "orders" },
        onSubmitTicket = vm::submitSupportTicket,
        onCycleThemeMode = onCycleThemeMode,
        onToggleLanguage = onToggleLanguage,
        onSignOut = onSignOut,
        onRetry = vm::retry,
      )
    }
  }

  if (showAddProductDialog && activeStore != null) {
    AddProductDialog(
      categoryId = activeStore.categoryId,
      onDismiss = { showAddProductDialog = false },
      onConfirm = { name, desc, price, stock, options ->
        vm.addProduct(activeStore.id, name, desc, price, stock, activeStore.categoryId, options)
        showAddProductDialog = false
      },
    )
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
}

@Composable
private fun MerchantOnboardingScreen(
  isBusy: Boolean,
  isAr: Boolean,
  onRegister: (String, String, String, HassaCategory, NinevehZone, String, String, String) -> Unit,
  onSignOut: () -> Unit,
) {
  var ownerName by remember { mutableStateOf("") }
  var storeName by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }
  var desc by remember { mutableStateOf("") }
  var hours by remember { mutableStateOf("08:00 - 23:30") }
  var selectedCat by remember { mutableStateOf(HassaCategory.RESTAURANTS) }
  var selectedZone by remember { mutableStateOf(NinevehZone.QAYYARAH) }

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
          items(HassaCategory.entries) { c ->
            FilterChip(selected = selectedCat == c, onClick = { selectedCat = c }, label = { Text(c.nameAr) })
          }
        }
        Spacer(Modifier.height(HassaSpacing.sm))
        Text("المنطقة", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(NinevehZone.entries) { z ->
            FilterChip(selected = selectedZone == z, onClick = { selectedZone = z }, label = { Text(z.nameAr) })
          }
        }
        Spacer(Modifier.height(HassaSpacing.lg))
        HassaPrimaryButton(
          text = "تسجيل المتجر وإرساله للاعتماد",
          loading = isBusy,
          modifier = Modifier.fillMaxWidth().testTag("register_merchant_button"),
          onClick = { onRegister(ownerName, storeName, phone, selectedCat, selectedZone, address, desc, hours) },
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
  isAr: Boolean,
  onToggleOpen: (Boolean) -> Unit,
  onUpdateOrder: (String, OrderStatus, Boolean) -> Unit,
  onRetry: () -> Unit,
) {
  val colors = LocalHassaColors.current
  val approval = ApprovalStatus.fromRaw(store.approvalStatus)

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
  ) {
    item {
      HassaCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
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
      }
    }

    when (ordersState) {
      is UiState.Loading -> item { HassaSkeletonList(count = 2) }
      is UiState.Error -> item { HassaErrorState("تعذر تحميل الطلبات", ordersState.message, onRetry = onRetry) }
      is UiState.Success -> {
        if (ordersState.data.isEmpty()) {
          item { HassaEmptyState("لا توجد طلبات واردة بعد", "تأكد من إضافة منتجاتك وتفعيل حالة المتجر مفتوح.") }
        } else {
          itemsIndexed(ordersState.data, key = { idx, order -> order.id.ifBlank { "mord_$idx" } }) { _, order ->
            val st = OrderStatus.fromRaw(order.status)
            HassaCard {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(order.customerName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                HassaStatusBadge(text = st.labelAr, tone = if (st == OrderStatus.DELIVERED) BadgeTone.SUCCESS else BadgeTone.PRIMARY)
              }
              Spacer(Modifier.height(6.dp))
              Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall)
              Text("العنوان: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
              Text("الإجمالي: ${HassaPricingEngine.formatIqd(order.totalIqd, isAr)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.secondaryTextAccessible)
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

@Composable
private fun MerchantProductsTab(
  store: MerchantStore,
  productsState: UiState<List<ProductItem>>,
  isAr: Boolean,
  onToggleProduct: (String, Boolean) -> Unit,
  onAddProductClick: () -> Unit,
  onRetry: () -> Unit,
) {
  when (productsState) {
    is UiState.Loading -> HassaSkeletonList()
    is UiState.Error -> HassaErrorState("تعذر تحميل المنتجات", productsState.message, onRetry = onRetry, modifier = Modifier.fillMaxSize())
    is UiState.Success -> {
      if (productsState.data.isEmpty()) {
        HassaEmptyState(
          title = "قائمة المنتجات فارغة",
          message = "أضف منتجات متجرك ليتمكن الزبائن من الطلب مباشرة.",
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
          itemsIndexed(productsState.data, key = { idx, prod -> prod.id.ifBlank { "prod_$idx" } }) { _, prod ->
            HassaCard {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(prod.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                  Text("${HassaPricingEngine.formatIqd(prod.priceIqd, isAr)} • المخزون: ${prod.stockQty}", style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                  checked = prod.available,
                  onCheckedChange = { onToggleProduct(prod.id, it) },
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
          itemsIndexed(offersState.data, key = { idx, offer -> offer.id.ifBlank { "offer_$idx" } }) { _, offer ->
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
private fun AddProductDialog(
  categoryId: String,
  onDismiss: () -> Unit,
  onConfirm: (String, String, Long, Long, String) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var desc by remember { mutableStateOf("") }
  var price by remember { mutableStateOf("5000") }
  var stock by remember { mutableStateOf("20") }
  var options by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("إضافة منتج جديد") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HassaTextField(value = name, onValueChange = { name = it }, label = "اسم المنتج *")
        HassaTextField(value = desc, onValueChange = { desc = it }, label = "الوصف")
        HassaTextField(value = price, onValueChange = { price = it }, label = "السعر (د.ع) *", keyboardType = KeyboardType.Number)
        HassaTextField(value = stock, onValueChange = { stock = it }, label = "الكمية بالمخزون *", keyboardType = KeyboardType.Number)
        HassaTextField(value = options, onValueChange = { options = it }, label = "الخيارات والإضافات")
      }
    },
    confirmButton = {
      HassaPrimaryButton(
        text = "حفظ المنتج",
        onClick = {
          if (name.isNotBlank()) {
            onConfirm(name, desc, price.toLongOrNull() ?: 0L, stock.toLongOrNull() ?: 10L, options)
          }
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
