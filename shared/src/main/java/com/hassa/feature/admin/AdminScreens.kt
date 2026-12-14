package com.hassa.feature.admin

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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.People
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.firestore.FirebaseFirestore
import com.hassa.shared.core.AppLanguage
import com.hassa.shared.core.ApprovalStatus
import com.hassa.shared.core.CustomRequestStatus
import com.hassa.shared.core.HassaAppTarget
import com.hassa.shared.core.HassaPermission
import com.hassa.shared.core.HassaPricingEngine
import com.hassa.shared.core.HassaRbacEngine
import com.hassa.shared.core.HassaRole
import com.hassa.shared.core.HassaSubscriptionConfig
import com.hassa.shared.core.HassaSubscriptionEngine
import com.hassa.shared.core.MerchantSubscriptionStatus
import com.hassa.shared.core.NinevehZone
import com.hassa.shared.core.OrderStatus
import com.hassa.shared.core.PaymentMethod
import com.hassa.shared.core.ThemeModePreference
import com.hassa.shared.core.UiState
import com.hassa.shared.core.VehicleType
import com.hassa.shared.core.formatAuditAction
import com.hassa.shared.core.formatCollectionName
import com.hassa.shared.core.formatPartnerRole
import com.hassa.shared.core.formatSettlementStatus
import com.hassa.shared.core.formatTicketStatus
import com.hassa.shared.designsystem.BadgeTone
import com.hassa.shared.designsystem.HassaAdaptiveScaffold
import com.hassa.shared.designsystem.HassaAnimatedEntrance
import com.hassa.shared.designsystem.HassaCard
import com.hassa.shared.designsystem.HassaCopyableCodeRow
import com.hassa.shared.designsystem.HassaDestructiveButton
import com.hassa.shared.designsystem.HassaEmptyState
import com.hassa.shared.designsystem.HassaErrorState
import com.hassa.shared.designsystem.HassaMaintenanceBanner
import com.hassa.shared.designsystem.HassaNavItem
import com.hassa.shared.designsystem.HassaPalette
import com.hassa.shared.designsystem.HassaPrimaryButton
import com.hassa.shared.designsystem.HassaReceiptPreviewTile
import com.hassa.shared.designsystem.HassaSearchField
import com.hassa.shared.designsystem.HassaSecondaryButton
import com.hassa.shared.designsystem.HassaSkeletonList
import com.hassa.shared.designsystem.HassaSpacing
import com.hassa.shared.designsystem.HassaStatCard
import com.hassa.shared.designsystem.HassaStatusBadge
import com.hassa.shared.designsystem.HassaTextField
import com.hassa.shared.designsystem.HassaZoomableImageDialog
import com.hassa.shared.designsystem.HassaZoomedImageSpec
import com.hassa.shared.designsystem.LocalHassaColors
import com.hassa.shared.models.AdminMember
import com.hassa.shared.models.CustomRequest
import com.hassa.shared.models.HassaOrder
import com.hassa.shared.models.MerchantStore
import com.hassa.shared.models.MerchantSubscriptionPayment
import com.hassa.shared.models.SupportTicket
import com.hassa.shared.models.ZoneConfig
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
fun AdminAppRoot(
  currentUserId: String,
  currentUserEmail: String,
  databaseId: String,
  isOnline: Boolean,
  language: AppLanguage,
  themeMode: ThemeModePreference,
  onCycleThemeMode: () -> Unit,
  onToggleLanguage: () -> Unit,
  onSignOut: () -> Unit,
  onSwitchPortal: (() -> Unit)? = null,
) {
  val vm: AdminViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val db = FirebaseFirestore.getInstance(databaseId)
        AdminViewModel(HassaRepository(db), currentUserId, currentUserEmail)
      }
    },
  )

  val isAr = language == AppLanguage.ARABIC
  val adminState by vm.adminMemberState.collectAsStateWithLifecycle()
  val adminsState by vm.allAdminsState.collectAsStateWithLifecycle()
  val zonesState by vm.allZonesState.collectAsStateWithLifecycle()
  val merchantsState by vm.allMerchantsState.collectAsStateWithLifecycle()
  val subscriptionsState by vm.allSubscriptionsState.collectAsStateWithLifecycle()
  val captainsState by vm.allCaptainsState.collectAsStateWithLifecycle()
  val ordersState by vm.allOrdersState.collectAsStateWithLifecycle()
  val customRequestsState by vm.allCustomRequestsState.collectAsStateWithLifecycle()
  val settlementsState by vm.allSettlementsState.collectAsStateWithLifecycle()
  val ticketsState by vm.allSupportTicketsState.collectAsStateWithLifecycle()
  val auditLogsState by vm.auditLogsState.collectAsStateWithLifecycle()
  val platformConfig by vm.platformConfigState.collectAsStateWithLifecycle()
  val timeFilter by vm.timeFilter.collectAsStateWithLifecycle()
  val actionMessage by vm.actionMessage.collectAsStateWithLifecycle()
  val isBusy by vm.isBusy.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val notifTracker = remember(currentUserId, isAr) { HassaNotificationFeedTracker(HassaAppTarget.ADMIN, isAr) }
  val notifications by notifTracker.notifications.collectAsStateWithLifecycle()
  val unreadNotifCount = remember(notifications) { notifications.count { !it.read } }
  var showNotificationsSheet by remember { mutableStateOf(false) }

  HassaNotificationPermissionEffect()

  var selectedTab by rememberSaveable { mutableStateOf("dashboard") }
  val navigateToTab: (String) -> Unit = { selectedTab = it }
  var opsSection by rememberSaveable { mutableStateOf("orders") }
  var editingStaff by remember { mutableStateOf<AdminMember?>(null) }
  var showAddStaffDialog by remember { mutableStateOf(false) }
  var quotingRequest by remember { mutableStateOf<CustomRequest?>(null) }
  var editingZonePair by remember { mutableStateOf<Pair<NinevehZone?, ZoneConfig?>?>(null) }
  var showCreateSettlement by remember { mutableStateOf(false) }
  var resolvingTicket by remember { mutableStateOf<SupportTicket?>(null) }
  var managingOrder by remember { mutableStateOf<HassaOrder?>(null) }
  var confirmingSubscription by remember { mutableStateOf<MerchantSubscriptionPayment?>(null) }
  var rejectingSubscription by remember { mutableStateOf<MerchantSubscriptionPayment?>(null) }
  var deletingSubscription by remember { mutableStateOf<MerchantSubscriptionPayment?>(null) }
  var showClearReviewedDialog by remember { mutableStateOf(false) }
  var suspendingMerchant by remember { mutableStateOf<MerchantStore?>(null) }
  var deletingMerchantCase by remember { mutableStateOf<MerchantStore?>(null) }
  var zoomedImageSpec by remember { mutableStateOf<HassaZoomedImageSpec?>(null) }
  var merchantSearch by rememberSaveable { mutableStateOf("") }
  var merchantFilter by rememberSaveable { mutableStateOf("ALL") }
  var subSearch by rememberSaveable { mutableStateOf("") }
  var subFilter by rememberSaveable { mutableStateOf("ALL") }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(actionMessage) {
    actionMessage?.let {
      snackbarHostState.showSnackbar(it)
      vm.clearActionMessage()
    }
  }

  if (selectedTab != "dashboard") {
    BackHandler { selectedTab = "dashboard" }
  }

  val navItems = remember(isAr) {
    listOf(
      HassaNavItem("dashboard", if (isAr) "القيادة" else "Dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
      HassaNavItem("ops", if (isAr) "العمليات" else "Operations", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
      HassaNavItem("staff", if (isAr) "الطاقم" else "Staff", Icons.Filled.People, Icons.Outlined.People),
      HassaNavItem("finance", if (isAr) "المالية" else "Finance", Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance),
      HassaNavItem("gov", if (isAr) "الحوكمة" else "Gov", Icons.Filled.Gavel, Icons.Outlined.Gavel),
    )
  }

  val adminMember = (adminState as? UiState.Success)?.data
  val isSuperAdmin = HassaRbacEngine.isSuperAdmin(adminMember, currentUserEmail)
  val hasStaffAccess = isSuperAdmin || (adminMember != null && adminMember.active)

  LaunchedEffect(hasStaffAccess, ordersState, merchantsState, captainsState, customRequestsState, ticketsState, subscriptionsState) {
    if (hasStaffAccess) {
      notifTracker.onAdminStateUpdated(
        context = context,
        orders = (ordersState as? UiState.Success)?.data.orEmpty(),
        merchants = (merchantsState as? UiState.Success)?.data.orEmpty(),
        captains = (captainsState as? UiState.Success)?.data.orEmpty(),
        customRequests = (customRequestsState as? UiState.Success)?.data.orEmpty(),
        tickets = (ticketsState as? UiState.Success)?.data.orEmpty(),
        subscriptions = (subscriptionsState as? UiState.Success)?.data.orEmpty(),
      )
    }
  }

  HassaAdaptiveScaffold(
    title = if (isAr) "هسّه | الإدارة" else "HASSA Management",
    navItems = navItems,
    selectedNavId = selectedTab,
    onSelectNav = { selectedTab = it },
    isOnline = isOnline,
    onBackClick = onSwitchPortal,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBarActions = {
      if (hasStaffAccess) {
        HassaNotificationBellButton(
          unreadCount = unreadNotifCount,
          isAr = isAr,
          onClick = { showNotificationsSheet = true },
        )
      }
      IconButton(onClick = vm::retry) {
        Icon(Icons.Default.Refresh, contentDescription = if (isAr) "تحديث" else "Refresh")
      }
      IconButton(onClick = onCycleThemeMode) {
        Icon(Icons.Default.DarkMode, contentDescription = themeMode.label(isAr))
      }
      IconButton(onClick = onToggleLanguage) {
        Icon(Icons.Default.Language, contentDescription = "تبديل اللغة")
      }
      IconButton(onClick = onSignOut) {
        Icon(Icons.Default.Logout, contentDescription = "تسجيل الخروج")
      }
    },
    floatingActionButton = {
      when {
        hasStaffAccess && selectedTab == "staff" && (isSuperAdmin || HassaRbacEngine.hasPermission(adminMember, currentUserEmail, HassaPermission.MANAGE_STAFF)) -> {
          FloatingActionButton(
            onClick = { showAddStaffDialog = true },
            containerColor = HassaPalette.PrimaryYellow,
            contentColor = HassaPalette.Navy,
            modifier = Modifier.testTag("add_staff_fab"),
          ) { Icon(Icons.Default.Add, contentDescription = "إضافة موظف") }
        }
        hasStaffAccess && selectedTab == "finance" && HassaRbacEngine.hasPermission(adminMember, currentUserEmail, HassaPermission.MANAGE_FINANCE) -> {
          FloatingActionButton(
            onClick = { showCreateSettlement = true },
            containerColor = HassaPalette.PrimaryYellow,
            contentColor = HassaPalette.Navy,
            modifier = Modifier.testTag("add_settlement_fab"),
          ) { Icon(Icons.Default.Add, contentDescription = "تسوية جديدة") }
        }
      }
    },
  ) {
    AnimatedContent(
      targetState = selectedTab,
      transitionSpec = {
        fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(140))
      },
      label = "admin_tab_transition",
    ) { selectedTab ->
      if (!hasStaffAccess) {
        when (selectedTab) {
        "gov" -> {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(HassaSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
          ) {
            item {
              HassaCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                  text = if (isAr) "الحساب والمظهر العام" else "Account & Display",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(currentUserEmail.ifBlank { currentUserId }, style = MaterialTheme.typography.bodySmall, color = LocalHassaColors.current.textSecondary)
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
                Spacer(Modifier.height(HassaSpacing.sm))
                HassaSecondaryButton(
                  text = if (isAr) "تحديث حالة الصلاحيات" else "Refresh Access",
                  onClick = vm::retry,
                  modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(HassaSpacing.sm))
                HassaSecondaryButton(
                  text = if (isAr) "تسجيل الخروج" else "Sign Out",
                  icon = Icons.Default.Logout,
                  onClick = onSignOut,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            }
          }
        }

        "dashboard" -> {
          when (val state = adminState) {
            is UiState.Loading -> HassaSkeletonList(count = 4)
            is UiState.Error -> {
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(HassaSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
              ) {
                item {
                  HassaErrorState(
                    title = if (isAr) "تعذر التحقق من صلاحيات الإدارة" else "Unable to verify staff access",
                    message = state.message,
                    onRetry = vm::retry,
                  )
                }
                item {
                  HassaSecondaryButton(
                    text = if (isAr) "تبديل الحساب / تسجيل الخروج" else "Switch Account / Sign Out",
                    icon = Icons.Default.Logout,
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }
            }
            is UiState.Success -> {
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(HassaSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
              ) {
                item {
                  HassaCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                      text = "صلاحيات الإدارة غير مفعّلة لهذا الحساب",
                      style = MaterialTheme.typography.titleLarge,
                      fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(HassaSpacing.sm))
                    Text(
                      text = "هذا الحساب ($currentUserEmail) غير مفعّل بعد ضمن فريق إدارة هسّه. تواصل مع المدير العام لتفعيل صلاحياتك أو حدّث الحالة أدناه.",
                      style = MaterialTheme.typography.bodyMedium,
                      color = LocalHassaColors.current.textSecondary,
                    )
                    Spacer(Modifier.height(HassaSpacing.lg))
                    HassaPrimaryButton(
                      text = "تحديث حالة الصلاحيات",
                      onClick = vm::retry,
                      modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(HassaSpacing.sm))
                    HassaSecondaryButton(
                      text = "تبديل الحساب / تسجيل الخروج",
                      icon = Icons.Default.Logout,
                      onClick = onSignOut,
                      modifier = Modifier.fillMaxWidth(),
                    )
                  }
                }
              }
            }
          }
        }

        else -> {
          when (val state = adminState) {
            is UiState.Loading -> HassaSkeletonList(count = 4)
            is UiState.Error -> HassaErrorState(
              title = if (isAr) "تعذر التحقق من صلاحيات الإدارة" else "Unable to verify staff access",
              message = state.message,
              onRetry = vm::retry,
              modifier = Modifier.fillMaxSize(),
            )
            is UiState.Success -> HassaEmptyState(
              title = "صلاحيات الإدارة مطلوبة",
              message = "هذا القسم مخصص لحسابات فريق إدارة هسّه المفعّلة.",
              ctaText = "العودة لشاشة القيادة",
              onCtaClick = { navigateToTab("dashboard") },
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
      }
      } else {
        when (selectedTab) {
      "dashboard" -> {
        val orders = (ordersState as? UiState.Success)?.data.orEmpty()
        val filteredOrders = vm.filterOrdersByTime(orders, timeFilter)
        val merchants = (merchantsState as? UiState.Success)?.data.orEmpty()
        val captains = (captainsState as? UiState.Success)?.data.orEmpty()
        val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()
        val customReqs = (customRequestsState as? UiState.Success)?.data.orEmpty()
        val gmv = filteredOrders.filter { it.status == OrderStatus.DELIVERED.name }.sumOf { it.totalIqd }
        val commTotal = filteredOrders.filter { it.status == OrderStatus.DELIVERED.name }.sumOf { it.commissionIqd }

        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(HassaSpacing.lg),
          verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
        ) {
          item {
            HassaCard(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = adminMember?.displayName ?: currentUserEmail,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = if (isSuperAdmin) "المدير العام للمنظومة" else HassaRole.fromRaw(adminMember?.role).labelAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalHassaColors.current.textSecondary,
                  )
                }
                HassaStatusBadge(
                  text = if (isSuperAdmin) "الإدارة العليا" else HassaRole.fromRaw(adminMember?.role).labelAr,
                  tone = BadgeTone.PRIMARY,
                )
              }
              if (vm.isBootstrapOwner && adminState is UiState.Success && (adminMember == null || (zonesState as? UiState.Success)?.data.orEmpty().isEmpty())) {
                Spacer(Modifier.height(HassaSpacing.md))
                HassaPrimaryButton(
                  text = "تفعيل حساب الإدارة وتجهيز مناطق نينوى",
                  icon = Icons.Default.AdminPanelSettings,
                  loading = isBusy,
                  modifier = Modifier.fillMaxWidth(),
                  testTag = "bootstrap_super_admin_button",
                  onClick = { vm.initializeSuperAdminOnce() },
                )
              }
            }
          }

          val primaryError = (ordersState as? UiState.Error)?.message
            ?: (merchantsState as? UiState.Error)?.message
            ?: (captainsState as? UiState.Error)?.message
          if (primaryError != null) {
            item {
              HassaErrorState(
                title = if (isAr) "تعذر تحديث بعض المؤشرات" else "Some metrics failed to load",
                message = primaryError,
                onRetry = vm::retry,
              )
            }
          }

          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(TimeRangeFilter.entries) { filter ->
                FilterChip(
                  selected = timeFilter == filter,
                  onClick = { vm.setTimeFilter(filter) },
                  label = { Text(if (isAr) filter.labelAr else filter.labelEn) },
                )
              }
            }
          }

          item {
            Row(horizontalArrangement = Arrangement.spacedBy(HassaSpacing.md)) {
              HassaStatCard(
                title = "إجمالي المبيعات",
                value = HassaPricingEngine.formatIqd(gmv, isAr),
                icon = Icons.Default.AccountBalance,
                tone = BadgeTone.SUCCESS,
                modifier = Modifier.weight(1f),
              )
              HassaStatCard(
                title = "عمولة هسّه",
                value = HassaPricingEngine.formatIqd(commTotal, isAr),
                icon = Icons.Default.CheckCircle,
                tone = BadgeTone.PRIMARY,
                modifier = Modifier.weight(1f),
              )
            }
          }

          item {
            Row(horizontalArrangement = Arrangement.spacedBy(HassaSpacing.md)) {
              HassaStatCard(
                title = "الطلبات النشطة",
                value = "${vm.countActiveOrders(filteredOrders)} / ${filteredOrders.size}",
                icon = Icons.Default.ReceiptLong,
                tone = BadgeTone.INFO,
                modifier = Modifier.weight(1f),
              )
              HassaStatCard(
                title = "طلبات خاصة معلّقة",
                value = customReqs.count { it.status == CustomRequestStatus.SUBMITTED.name }.toString(),
                icon = Icons.Default.SupportAgent,
                tone = BadgeTone.WARNING,
                modifier = Modifier.weight(1f),
              )
            }
          }

          item {
            Row(horizontalArrangement = Arrangement.spacedBy(HassaSpacing.md)) {
              HassaStatCard(
                title = "المتاجر (المعتمدة / المعلّقة)",
                value = "${merchants.count { it.approvalStatus == ApprovalStatus.APPROVED.name }} / ${merchants.count { it.approvalStatus == ApprovalStatus.PENDING.name }}",
                icon = Icons.Default.Storefront,
                tone = BadgeTone.NEUTRAL,
                modifier = Modifier.weight(1f),
              )
              HassaStatCard(
                title = "الكباتن (النشطون / المعلّقون)",
                value = "${captains.count { it.available }} / ${captains.count { it.approvalStatus == ApprovalStatus.PENDING.name }}",
                icon = Icons.Default.DeliveryDining,
                tone = BadgeTone.INFO,
                modifier = Modifier.weight(1f),
              )
            }
          }

          item {
            HassaCard(modifier = Modifier.fillMaxWidth()) {
              Text("حالة النظام والتشغيل في نينوى", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(HassaSpacing.sm))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HassaStatusBadge(
                  text = if (platformConfig?.serviceEnabled != false) "المنصة نشطة" else "وضع الصيانة",
                  tone = if (platformConfig?.serviceEnabled != false) BadgeTone.SUCCESS else BadgeTone.ERROR,
                )
                HassaStatusBadge(
                  text = "تذاكر مفتوحة: ${tickets.count { it.status == "OPEN" }}",
                  tone = if (tickets.any { it.status == "OPEN" }) BadgeTone.WARNING else BadgeTone.SUCCESS,
                )
              }
            }
          }
        }
      }

      "ops" -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(HassaSpacing.lg),
          verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
        ) {
          item {
            val allSubs = (subscriptionsState as? UiState.Success)?.data.orEmpty()
            val allMerchantsList = (merchantsState as? UiState.Success)?.data.orEmpty()
            val allOrdersList = (ordersState as? UiState.Success)?.data.orEmpty()
            val pendingSubsCount = allSubs.count { it.status == "PENDING_VERIFICATION" }
            val pendingMerchantsCount = allMerchantsList.count { it.approvalStatus == ApprovalStatus.PENDING.name }
            val pendingManualOrdersCount = allOrdersList.count {
              PaymentMethod.fromRaw(it.paymentMethod).isManualTransfer() && !it.paymentConfirmedByAdmin
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              val sections = listOf(
                "orders" to if (pendingManualOrdersCount > 0) "الطلبات ($pendingManualOrdersCount)" else "الطلبات",
                "custom" to "طلبات هسّه الخاصة",
                "merchants" to if (pendingMerchantsCount > 0) "المتاجر ($pendingMerchantsCount)" else "المتاجر",
                "subscriptions" to if (pendingSubsCount > 0) "اشتراكات التجار ($pendingSubsCount)" else "اشتراكات التجار",
                "captains" to "الكباتن والمركبات",
              )
              items(sections) { (id, label) ->
                FilterChip(
                  selected = opsSection == id,
                  onClick = { opsSection = id },
                  label = { Text(label) },
                )
              }
            }
          }

          when (opsSection) {
            "orders" -> {
              when (val st = ordersState) {
                is UiState.Loading -> item { HassaSkeletonList(count = 3) }
                is UiState.Error -> item { HassaErrorState("تعذر تحميل الطلبات", st.message, onRetry = vm::retry) }
                is UiState.Success -> {
                  val orders = st.data
                  if (orders.isEmpty()) {
                    item { HassaEmptyState(title = "لا توجد طلبات مسجلة", message = "ستظهر جميع طلبات نينوى هنا فور إنشائها.") }
                  } else {
                    itemsIndexed(orders, key = { idx, order -> order.id.ifBlank { "ord_$idx" } }) { idx, order ->
                      val paymentMethod = PaymentMethod.fromRaw(order.paymentMethod)
                      HassaAnimatedEntrance(index = idx) {
                        HassaCard(modifier = Modifier.fillMaxWidth()) {
                          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(order.merchantName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            HassaStatusBadge(text = OrderStatus.fromRaw(order.status).labelAr, tone = BadgeTone.INFO)
                          }
                          Text("الزبون: ${order.customerName} | ${NinevehZone.fromId(order.zoneId).nameAr}", style = MaterialTheme.typography.bodySmall)
                          Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall, color = LocalHassaColors.current.textSecondary)
                          Text(
                            text = "الإجمالي: ${HassaPricingEngine.formatIqd(order.totalIqd)} (عمولة: ${HassaPricingEngine.formatIqd(order.commissionIqd)})",
                            style = MaterialTheme.typography.labelLarge,
                          )
                          Spacer(Modifier.height(6.dp))
                          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                              HassaStatusBadge(
                                text = paymentMethod.labelAr,
                                tone = if (paymentMethod.isManualTransfer()) BadgeTone.PRIMARY else BadgeTone.NEUTRAL,
                              )
                            }
                            if (paymentMethod.isManualTransfer()) {
                              item {
                                HassaStatusBadge(
                                  text = if (order.paymentConfirmedByAdmin) "تم تأكيد الحوالة ✓" else "وصل يدوي بانتظار التأكيد",
                                  tone = if (order.paymentConfirmedByAdmin) BadgeTone.SUCCESS else BadgeTone.WARNING,
                                )
                              }
                            }
                          }
                          if (paymentMethod.isManualTransfer()) {
                            Spacer(Modifier.height(8.dp))
                            if (order.transferReference.isNotBlank()) {
                              HassaCopyableCodeRow(
                                label = "مرجع حوالة الزبون",
                                code = order.transferReference,
                                isAr = isAr,
                              )
                              Spacer(Modifier.height(6.dp))
                            }
                            HassaReceiptPreviewTile(
                              imageSource = order.paymentReceiptUrl,
                              title = "صورة دليل الوصل (${order.customerName})",
                              emptyHint = "لم تُرفق صورة دليل الوصل",
                              isAr = isAr,
                              onClick = if (order.paymentReceiptUrl.isNotBlank()) {
                                {
                                  zoomedImageSpec = HassaZoomedImageSpec(
                                    imageSource = order.paymentReceiptUrl,
                                    title = "وصل الطلب • ${order.customerName}",
                                    subtitle = "${order.merchantName} • ${HassaPricingEngine.formatIqd(order.totalIqd)}",
                                    copyableCodes = listOfNotNull(
                                      order.transferReference.takeIf { it.isNotBlank() }?.let { "مرجع الحوالة" to it },
                                    ),
                                  )
                                }
                              } else null,
                            )
                            if (order.paymentAdminNote.isNotBlank()) {
                              Spacer(Modifier.height(4.dp))
                              Text(
                                text = "ملاحظة الدفع: ${order.paymentAdminNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = LocalHassaColors.current.secondaryTextAccessible,
                              )
                            }
                          }
                          Spacer(Modifier.height(8.dp))
                          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (paymentMethod.isManualTransfer() && !order.paymentConfirmedByAdmin) {
                              HassaPrimaryButton(
                                text = "تأكيد الحوالة يدوياً",
                                icon = Icons.Default.Verified,
                                enabled = !isBusy,
                                testTag = "admin_confirm_order_${order.id}",
                                onClick = {
                                  vm.confirmOrderManualPayment(
                                    orderId = order.id,
                                    confirmed = true,
                                    adminNote = "تمت مراجعة صورة الوصل وتأكيد الحوالة يدوياً",
                                  )
                                },
                                modifier = Modifier.weight(1f),
                              )
                            }
                            HassaSecondaryButton(
                              text = "إدارة التوصيل وتعيين كابتن",
                              icon = Icons.Default.DeliveryDining,
                              onClick = { managingOrder = order },
                              modifier = Modifier.weight(1f),
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            "custom" -> {
              when (val st = customRequestsState) {
                is UiState.Loading -> item { HassaSkeletonList(count = 3) }
                is UiState.Error -> item { HassaErrorState("تعذر تحميل الطلبات الخاصة", st.message, onRetry = vm::retry) }
                is UiState.Success -> {
                  val requests = st.data
                  if (requests.isEmpty()) {
                    item { HassaEmptyState(title = "لا توجد طلبات خاصة", message = "ستظهر طلبات الزبائن التي تحتاج تسعيراً هنا.") }
                  } else {
                    itemsIndexed(requests, key = { idx, req -> req.id.ifBlank { "creq_$idx" } }) { idx, req ->
                      HassaAnimatedEntrance(index = idx) {
                        HassaCard(modifier = Modifier.fillMaxWidth()) {
                          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            if (req.photoUrl.isNotBlank()) {
                              HassaAsyncOrDataImage(
                                imageSource = req.photoUrl,
                                contentDescription = req.description,
                                fallbackIcon = Icons.Default.PhotoLibrary,
                                modifier = Modifier
                                  .size(54.dp)
                                  .clip(RoundedCornerShape(10.dp))
                                  .clickable {
                                    zoomedImageSpec = HassaZoomedImageSpec(
                                      imageSource = req.photoUrl,
                                      title = "صورة طلب خاص • ${req.customerName}",
                                      subtitle = req.description,
                                    )
                                  },
                              )
                              Spacer(Modifier.width(10.dp))
                            }
                            Text(req.customerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            HassaStatusBadge(text = CustomRequestStatus.fromRaw(req.status).labelAr, tone = BadgeTone.WARNING)
                          }
                          Spacer(Modifier.height(4.dp))
                          Text(req.description, style = MaterialTheme.typography.bodyMedium)
                          Text("التسليم: ${NinevehZone.fromId(req.pickupZoneId).nameAr} • ${req.dropoffAddress}", style = MaterialTheme.typography.bodySmall)
                          if (req.quotedPriceIqd != null) {
                            Text(
                              text = "التسعيرة المرسلة: ${HassaPricingEngine.formatIqd(req.quotedPriceIqd + (req.quotedDeliveryFeeIqd ?: 0L))}",
                              style = MaterialTheme.typography.labelLarge,
                              color = LocalHassaColors.current.secondaryTextAccessible,
                            )
                          }
                          if (req.status == CustomRequestStatus.SUBMITTED.name || req.status == CustomRequestStatus.QUOTED.name) {
                            Spacer(Modifier.height(8.dp))
                            HassaPrimaryButton(
                              text = if (req.status == CustomRequestStatus.SUBMITTED.name) "تسعير وإرسال للزبون" else "تعديل التسعيرة",
                              onClick = { quotingRequest = req },
                              testTag = "quote_request_${req.id}",
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            "merchants" -> {
              when (val st = merchantsState) {
                is UiState.Loading -> item { HassaSkeletonList(count = 3) }
                is UiState.Error -> item { HassaErrorState("تعذر تحميل المتاجر", st.message, onRetry = vm::retry) }
                is UiState.Success -> {
                  val merchants = st.data
                  if (merchants.isEmpty()) {
                    item { HassaEmptyState(title = "لا توجد متاجر مسجلة", message = "عند تسجيل التجار ستتم مراجعتهم من هنا.") }
                  } else {
                    item {
                      HassaSearchField(
                        query = merchantSearch,
                        onQueryChange = { merchantSearch = it },
                        placeholder = "بحث بالاسم، الهاتف، كود الطلب، كود التفعيل، أو المرجع...",
                        testTag = "admin_merchants_search",
                      )
                    }
                    item {
                      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val filters = listOf(
                          "ALL" to "الكل (${merchants.size})",
                          ApprovalStatus.PENDING.name to "قيد المراجعة (${merchants.count { it.approvalStatus == ApprovalStatus.PENDING.name }})",
                          ApprovalStatus.APPROVED.name to "معتمد (${merchants.count { it.approvalStatus == ApprovalStatus.APPROVED.name }})",
                          ApprovalStatus.SUSPENDED.name to "موقوف (${merchants.count { it.approvalStatus == ApprovalStatus.SUSPENDED.name }})",
                        )
                        items(filters) { (key, label) ->
                          FilterChip(
                            selected = merchantFilter == key,
                            onClick = { merchantFilter = key },
                            label = { Text(label) },
                          )
                        }
                      }
                    }

                    val q = merchantSearch.trim()
                    val filteredMerchants = merchants.filter { store ->
                      val matchesStatus = merchantFilter == "ALL" || store.approvalStatus == merchantFilter
                      val matchesQuery = q.isBlank() ||
                        store.storeName.contains(q, ignoreCase = true) ||
                        store.ownerName.contains(q, ignoreCase = true) ||
                        store.phone.contains(q, ignoreCase = true) ||
                        store.subscriptionRequestCode.contains(q, ignoreCase = true) ||
                        store.subscriptionConfirmationCode.contains(q, ignoreCase = true) ||
                        store.subscriptionLastRef.contains(q, ignoreCase = true)
                      matchesStatus && matchesQuery
                    }

                    if (filteredMerchants.isEmpty()) {
                      item { HassaEmptyState(title = "لا توجد متاجر مطابقة", message = "غيّر نص البحث أو التصفية لعرض بقية المتاجر.") }
                    } else {
                      itemsIndexed(filteredMerchants, key = { idx, store -> store.id.ifBlank { "merch_$idx" } }) { _, store ->
                        val subStatus = HassaSubscriptionEngine.effectiveStatus(store)
                        val subDaysLeft = HassaSubscriptionEngine.daysRemaining(store)
                        val storeCodes = listOf(
                          "رمز طلب التاجر" to store.subscriptionRequestCode,
                          "مرجع الحوالة" to store.subscriptionLastRef,
                          "كود التفعيل" to store.subscriptionConfirmationCode,
                        )
                        HassaCard(modifier = Modifier.fillMaxWidth()) {
                          Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                          ) {
                            Row(
                              modifier = Modifier.weight(1f),
                              verticalAlignment = Alignment.CenterVertically,
                            ) {
                              HassaAsyncOrDataImage(
                                imageSource = store.logoUrl,
                                contentDescription = store.storeName,
                                fallbackIcon = Icons.Default.Storefront,
                                modifier = Modifier
                                  .size(54.dp)
                                  .clip(RoundedCornerShape(12.dp))
                                  .let { mod ->
                                    if (store.logoUrl.isNotBlank()) {
                                      mod.clickable {
                                        zoomedImageSpec = HassaZoomedImageSpec(
                                          imageSource = store.logoUrl,
                                          title = "شعار متجر ${store.storeName}",
                                          subtitle = "${store.ownerName} • ${store.phone}",
                                          copyableCodes = storeCodes,
                                        )
                                      }
                                    } else mod
                                  },
                                placeholderBg = HassaPalette.PrimaryYellow.copy(alpha = 0.2f),
                              )
                              Spacer(Modifier.width(HassaSpacing.md))
                              Column(modifier = Modifier.weight(1f)) {
                                Text(store.storeName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${store.ownerName} • ${NinevehZone.fromId(store.zoneId).nameAr} • ${store.phone}", style = MaterialTheme.typography.bodySmall)
                              }
                            }
                            val tone = when (store.approvalStatus) {
                              ApprovalStatus.APPROVED.name -> BadgeTone.SUCCESS
                              ApprovalStatus.PENDING.name -> BadgeTone.WARNING
                              else -> BadgeTone.ERROR
                            }
                            HassaStatusBadge(text = ApprovalStatus.fromRaw(store.approvalStatus).labelAr, tone = tone)
                          }
                          Spacer(Modifier.height(6.dp))
                          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                              HassaStatusBadge(
                                text = if (subStatus == MerchantSubscriptionStatus.ACTIVE) "اشتراك نشط ($subDaysLeft يوم)" else subStatus.labelAr,
                                tone = when (subStatus) {
                                  MerchantSubscriptionStatus.ACTIVE -> BadgeTone.SUCCESS
                                  MerchantSubscriptionStatus.PENDING_VERIFICATION -> BadgeTone.INFO
                                  else -> BadgeTone.ERROR
                                },
                              )
                            }
                            if (store.subscriptionPaidMonths > 0) {
                              item {
                                HassaStatusBadge(
                                  text = "دفعات: ${store.subscriptionPaidMonths}",
                                  tone = BadgeTone.NEUTRAL,
                                )
                              }
                            }
                            if (store.subscriptionConfirmationCode.isNotBlank()) {
                              item {
                                HassaStatusBadge(
                                  text = if (store.subscriptionConfirmedByMerchant) "✓ أكّد التاجر الرمز" else "بانتظار تأكيد التاجر",
                                  tone = if (store.subscriptionConfirmedByMerchant) BadgeTone.SUCCESS else BadgeTone.WARNING,
                                )
                              }
                            }
                          }
                          if (store.subscriptionRequestCode.isNotBlank() || store.subscriptionLastRef.isNotBlank() || store.subscriptionConfirmationCode.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                              HassaCopyableCodeRow(
                                label = "رمز طلب التاجر",
                                code = store.subscriptionRequestCode,
                              )
                              HassaCopyableCodeRow(
                                label = "مرجع الحوالة المرسلة",
                                code = store.subscriptionLastRef,
                              )
                              HassaCopyableCodeRow(
                                label = "كود التفعيل الصادر من الإدارة",
                                code = store.subscriptionConfirmationCode,
                                highlighted = true,
                              )
                            }
                          }
                          if (store.subscriptionLastReceiptUrl.isNotBlank() || store.subscriptionAdminReceiptUrl.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                              if (store.subscriptionLastReceiptUrl.isNotBlank()) {
                                HassaReceiptPreviewTile(
                                  imageSource = store.subscriptionLastReceiptUrl,
                                  title = "وصل التاجر المرفق",
                                  onClick = {
                                    zoomedImageSpec = HassaZoomedImageSpec(
                                      imageSource = store.subscriptionLastReceiptUrl,
                                      title = "وصل التاجر • ${store.storeName}",
                                      subtitle = "المرسل: ${store.ownerName} • ${store.phone}",
                                      copyableCodes = storeCodes,
                                    )
                                  },
                                )
                              }
                              if (store.subscriptionAdminReceiptUrl.isNotBlank()) {
                                HassaReceiptPreviewTile(
                                  imageSource = store.subscriptionAdminReceiptUrl,
                                  title = "صورة تأكيد الإدارة",
                                  onClick = {
                                    zoomedImageSpec = HassaZoomedImageSpec(
                                      imageSource = store.subscriptionAdminReceiptUrl,
                                      title = "تأكيد الإدارة • ${store.storeName}",
                                      subtitle = if (store.subscriptionVerifiedAtMs > 0L) "تم التوثيق: ${formatAdminTimestamp(store.subscriptionVerifiedAtMs)}" else "",
                                      copyableCodes = storeCodes,
                                    )
                                  },
                                )
                              }
                            }
                          }
                          if (store.subscriptionNote.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                              text = "ملاحظة الاشتراك/الإدارة: ${store.subscriptionNote}",
                              style = MaterialTheme.typography.labelSmall,
                              color = LocalHassaColors.current.textSecondary,
                            )
                          }
                          Spacer(Modifier.height(8.dp))
                          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HassaSecondaryButton(
                              text = "اشتراكات المتجر",
                              icon = Icons.Default.ReceiptLong,
                              onClick = {
                                opsSection = "subscriptions"
                                subSearch = store.storeName
                              },
                              modifier = Modifier.weight(1f),
                            )
                            HassaPrimaryButton(
                              text = "اعتماد وتفعيل",
                              enabled = !isBusy && store.approvalStatus != ApprovalStatus.APPROVED.name,
                              onClick = { vm.approveMerchant(store.id, ApprovalStatus.APPROVED, store.commissionPercent) },
                              modifier = Modifier.weight(1f),
                            )
                          }
                          Spacer(Modifier.height(6.dp))
                          HassaDestructiveButton(
                            text = "إيقاف المتجر مع سبب",
                            enabled = !isBusy && store.approvalStatus != ApprovalStatus.SUSPENDED.name,
                            onClick = { suspendingMerchant = store },
                            modifier = Modifier.fillMaxWidth(),
                          )
                          if (
                            isSuperAdmin ||
                            store.approvalStatus in listOf(ApprovalStatus.REJECTED.name, ApprovalStatus.SUSPENDED.name) ||
                            subStatus == MerchantSubscriptionStatus.REJECTED
                          ) {
                            Spacer(Modifier.height(6.dp))
                            HassaDestructiveButton(
                              text = "حذف حالة المتجر من السجل",
                              icon = Icons.Default.Delete,
                              enabled = !isBusy,
                              testTag = "delete_merchant_${store.id}",
                              onClick = { deletingMerchantCase = store },
                              modifier = Modifier.fillMaxWidth(),
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            "subscriptions" -> {
              val allMerchants = (merchantsState as? UiState.Success)?.data.orEmpty()
              item {
                HassaCard(containerColor = HassaPalette.Navy) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.CreditCard, contentDescription = null, tint = HassaPalette.PrimaryYellow)
                    Text(
                      text = "حساب المالك لتحصيل اشتراكات التجار",
                      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                      color = androidx.compose.ui.graphics.Color.White,
                    )
                  }
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = "${HassaSubscriptionConfig.BANK_NAME_AR} • رقم: ${HassaSubscriptionConfig.MASTERCARD_NUMBER}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = HassaPalette.PrimaryYellow,
                  )
                  Text(
                    text = "حامل البطاقة: ${HassaSubscriptionConfig.MASTERCARD_HOLDER} • الاشتراك: 10,000 د.ع شهرياً (كل 30 يوماً)",
                    style = MaterialTheme.typography.bodySmall,
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                  )
                }
              }

              when (val st = subscriptionsState) {
                is UiState.Loading -> item { HassaSkeletonList(count = 3) }
                is UiState.Error -> item { HassaErrorState("تعذر تحميل اشتراكات التجار", st.message, onRetry = vm::retry) }
                is UiState.Success -> {
                  val subs = st.data
                  val pendingList = subs.filter { it.status == "PENDING_VERIFICATION" }
                  val approvedList = subs.filter { it.status == "APPROVED" }
                  val rejectedList = subs.filter { it.status == "REJECTED" }
                  val totalCollectedIqd = approvedList.sumOf { it.amountIqd }

                  item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      HassaStatCard(
                        title = "بانتظار التأكيد",
                        value = pendingList.size.toString(),
                        icon = Icons.Default.Key,
                        tone = BadgeTone.WARNING,
                        modifier = Modifier.weight(1f),
                      )
                      HassaStatCard(
                        title = "مؤكد",
                        value = approvedList.size.toString(),
                        icon = Icons.Default.Verified,
                        tone = BadgeTone.SUCCESS,
                        modifier = Modifier.weight(1f),
                      )
                      HassaStatCard(
                        title = "إجمالي المحصّل د.ع",
                        value = HassaPricingEngine.formatIqd(totalCollectedIqd),
                        icon = Icons.Default.AccountBalance,
                        tone = BadgeTone.PRIMARY,
                        modifier = Modifier.weight(1.3f),
                      )
                    }
                  }

                  item {
                    HassaSearchField(
                      query = subSearch,
                      onQueryChange = { subSearch = it },
                      placeholder = "بحث بالمتجر، التاجر، رمز الدفع (PAY)، كود التفعيل (HSA)، أو المرجع...",
                      testTag = "admin_subscriptions_search",
                    )
                  }

                  item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      val subFilters = listOf(
                        "ALL" to "الكل (${subs.size})",
                        "PENDING_VERIFICATION" to "بانتظار التأكيد (${pendingList.size})",
                        "APPROVED" to "مؤكد (${approvedList.size})",
                        "REJECTED" to "مرفوض (${rejectedList.size})",
                      )
                      items(subFilters) { (key, label) ->
                        FilterChip(
                          selected = subFilter == key,
                          onClick = { subFilter = key },
                          label = { Text(label) },
                        )
                      }
                    }
                  }

                  val reviewedSubs = approvedList + rejectedList
                  if (reviewedSubs.isNotEmpty()) {
                    item {
                      HassaDestructiveButton(
                        text = "حذف جميع الحالات المؤكدة والمرفوضة (${reviewedSubs.size})",
                        icon = Icons.Default.DeleteSweep,
                        enabled = !isBusy,
                        testTag = "clear_reviewed_subscriptions_button",
                        onClick = { showClearReviewedDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                      )
                    }
                  }

                  val q = subSearch.trim()
                  val filteredSubs = subs.filter { sub ->
                    val matchesStatus = subFilter == "ALL" || sub.status == subFilter
                    val matchesQuery = q.isBlank() ||
                      sub.storeName.contains(q, ignoreCase = true) ||
                      sub.ownerName.contains(q, ignoreCase = true) ||
                      sub.paymentCode.contains(q, ignoreCase = true) ||
                      sub.confirmationCode.contains(q, ignoreCase = true) ||
                      sub.transferReference.contains(q, ignoreCase = true)
                    matchesStatus && matchesQuery
                  }

                  if (filteredSubs.isEmpty()) {
                    item {
                      HassaEmptyState(
                        title = if (subs.isEmpty()) "لا توجد حوالات اشتراك بعد" else "لا توجد حوالات مطابقة للبحث",
                        message = if (subs.isEmpty()) {
                          "ستظهر هنا حوالات التجار (10,000 د.ع / شهرياً) على الماستركارد ${HassaSubscriptionConfig.MASTERCARD_NUMBER}."
                        } else {
                          "عدّل عبارة البحث أو التصفية لعرض جميع الحوالات."
                        },
                      )
                    }
                  } else {
                    itemsIndexed(filteredSubs, key = { idx, sub -> sub.id.ifBlank { "sub_$idx" } }) { idx, sub ->
                      val matchedStore = allMerchants.firstOrNull { it.id == sub.merchantId }
                      val subCodes = listOf(
                        "رمز الدفع" to sub.paymentCode,
                        "مرجع الحوالة" to sub.transferReference,
                        "كود التفعيل" to sub.confirmationCode,
                      )
                      HassaAnimatedEntrance(index = idx) {
                        HassaCard(modifier = Modifier.fillMaxWidth()) {
                          Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                          ) {
                            Row(
                              modifier = Modifier.weight(1f),
                              verticalAlignment = Alignment.CenterVertically,
                            ) {
                              if (matchedStore != null) {
                                HassaAsyncOrDataImage(
                                  imageSource = matchedStore.logoUrl,
                                  contentDescription = sub.storeName,
                                  fallbackIcon = Icons.Default.Storefront,
                                  modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .let { mod ->
                                      if (matchedStore.logoUrl.isNotBlank()) {
                                        mod.clickable {
                                          zoomedImageSpec = HassaZoomedImageSpec(
                                            imageSource = matchedStore.logoUrl,
                                            title = "شعار متجر ${sub.storeName}",
                                            subtitle = "${sub.ownerName} • ${matchedStore.phone}",
                                            copyableCodes = subCodes,
                                          )
                                        }
                                      } else mod
                                    },
                                  placeholderBg = HassaPalette.PrimaryYellow.copy(alpha = 0.2f),
                                )
                                Spacer(Modifier.width(10.dp))
                              }
                              Column(modifier = Modifier.weight(1f)) {
                                Text(sub.storeName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                  text = buildString {
                                    append("${sub.ownerName} • ${sub.billingMonthLabel}")
                                    if (!matchedStore?.phone.isNullOrBlank()) {
                                      append(" • ${matchedStore?.phone}")
                                    }
                                  },
                                  style = MaterialTheme.typography.bodySmall,
                                )
                              }
                            }
                            HassaStatusBadge(
                              text = when (sub.status) {
                                "APPROVED" -> "مؤكد (30 يوم)"
                                "REJECTED" -> "مرفوض"
                                else -> "بانتظار التأكيد"
                              },
                              tone = when (sub.status) {
                                "APPROVED" -> BadgeTone.SUCCESS
                                "REJECTED" -> BadgeTone.ERROR
                                else -> BadgeTone.WARNING
                              },
                            )
                          }
                          Spacer(Modifier.height(6.dp))
                          Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                          ) {
                            Text(
                              text = "المبلغ: ${HassaPricingEngine.formatIqd(sub.amountIqd)}",
                              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                            if (sub.confirmationCode.isNotBlank() && matchedStore != null) {
                              HassaStatusBadge(
                                text = if (matchedStore.subscriptionConfirmedByMerchant) "✓ أكّد التاجر الرمز" else "بانتظار تأكيد التاجر",
                                tone = if (matchedStore.subscriptionConfirmedByMerchant) BadgeTone.SUCCESS else BadgeTone.INFO,
                              )
                            }
                          }
                          if (sub.senderName.isNotBlank() || sub.senderCardOrPhone.isNotBlank()) {
                            Text(
                              text = "المرسل: ${sub.senderName.ifBlank { "-" }} ${if (sub.senderCardOrPhone.isNotBlank()) "• ${sub.senderCardOrPhone}" else ""}",
                              style = MaterialTheme.typography.bodySmall,
                              color = LocalHassaColors.current.textSecondary,
                            )
                          }
                          Spacer(Modifier.height(8.dp))
                          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HassaCopyableCodeRow(
                              label = "رمز الدفع والتتبع (من التاجر)",
                              code = sub.paymentCode,
                            )
                            HassaCopyableCodeRow(
                              label = "مرجع الحوالة / الماستركارد",
                              code = sub.transferReference,
                            )
                            HassaCopyableCodeRow(
                              label = "كود التفعيل والتأكيد (من الإدارة)",
                              code = sub.confirmationCode,
                              highlighted = true,
                            )
                          }
                          if (sub.receiptImageUrl.isNotBlank() || sub.adminReceiptImageUrl.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                              if (sub.receiptImageUrl.isNotBlank()) {
                                HassaReceiptPreviewTile(
                                  imageSource = sub.receiptImageUrl,
                                  title = "وصل التاجر (${sub.storeName})",
                                  onClick = {
                                    zoomedImageSpec = HassaZoomedImageSpec(
                                      imageSource = sub.receiptImageUrl,
                                      title = "وصل التاجر • ${sub.storeName}",
                                      subtitle = "${sub.billingMonthLabel} • ${HassaPricingEngine.formatIqd(sub.amountIqd)}",
                                      copyableCodes = subCodes,
                                    )
                                  },
                                )
                              }
                              if (sub.adminReceiptImageUrl.isNotBlank()) {
                                HassaReceiptPreviewTile(
                                  imageSource = sub.adminReceiptImageUrl,
                                  title = "صورة تأكيد الإدارة",
                                  onClick = {
                                    zoomedImageSpec = HassaZoomedImageSpec(
                                      imageSource = sub.adminReceiptImageUrl,
                                      title = "صورة تأكيد الإدارة • ${sub.storeName}",
                                      subtitle = if (sub.reviewedByEmail.isNotBlank()) "المراجع: ${sub.reviewedByEmail}" else "",
                                      copyableCodes = subCodes,
                                    )
                                  },
                                )
                              }
                            }
                          }
                          if (sub.reviewedByEmail.isNotBlank() || sub.reviewedAtMs > 0L) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                              text = buildString {
                                append("تمت المراجعة")
                                if (sub.reviewedByEmail.isNotBlank()) append(" بواسطة: ${sub.reviewedByEmail}")
                                if (sub.reviewedAtMs > 0L) append(" • ${formatAdminTimestamp(sub.reviewedAtMs)}")
                              },
                              style = MaterialTheme.typography.labelSmall,
                              color = LocalHassaColors.current.secondaryTextAccessible,
                            )
                          }
                          if (sub.adminNote.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("ملاحظة الإدارة: ${sub.adminNote}", style = MaterialTheme.typography.labelSmall, color = LocalHassaColors.current.textSecondary)
                          }
                          if (sub.status == "PENDING_VERIFICATION") {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                              HassaPrimaryButton(
                                text = "مراجعة وتأكيد الدفع (30 يوم)",
                                enabled = !isBusy,
                                testTag = "approve_sub_${sub.id}",
                                onClick = { confirmingSubscription = sub },
                                modifier = Modifier.weight(1f),
                              )
                              HassaDestructiveButton(
                                text = "رفض الحوالة",
                                enabled = !isBusy,
                                testTag = "reject_sub_${sub.id}",
                                onClick = { rejectingSubscription = sub },
                                modifier = Modifier.weight(1f),
                              )
                            }
                          } else if (sub.status == "APPROVED" || sub.status == "REJECTED") {
                            Spacer(Modifier.height(10.dp))
                            HassaDestructiveButton(
                              text = if (sub.status == "APPROVED") "حذف الحالة المؤكدة" else "حذف الحالة المرفوضة",
                              icon = Icons.Default.Delete,
                              enabled = !isBusy,
                              testTag = "delete_sub_${sub.id}",
                              onClick = { deletingSubscription = sub },
                              modifier = Modifier.fillMaxWidth(),
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            "captains" -> {
              when (val st = captainsState) {
                is UiState.Loading -> item { HassaSkeletonList(count = 3) }
                is UiState.Error -> item { HassaErrorState("تعذر تحميل الكباتن", st.message, onRetry = vm::retry) }
                is UiState.Success -> {
                  val captains = st.data
                  if (captains.isEmpty()) {
                    item { HassaEmptyState(title = "لا يوجد كباتن مسجلون", message = "ستظهر طلبات توثيق الكباتن ومركباتهم هنا.") }
                  } else {
                    itemsIndexed(captains, key = { idx, cap -> cap.uid.ifBlank { "cap_$idx" } }) { _, cap ->
                      val v = VehicleType.fromRaw(cap.vehicleType)
                      HassaCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                          Text(cap.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                          HassaStatusBadge(
                            text = ApprovalStatus.fromRaw(cap.approvalStatus).labelAr,
                            tone = if (cap.approvalStatus == ApprovalStatus.APPROVED.name) BadgeTone.SUCCESS else BadgeTone.WARNING,
                          )
                        }
                        Text("${v.labelAr} (${cap.vehiclePlate}) • ${NinevehZone.fromId(cap.zoneId).nameAr}", style = MaterialTheme.typography.bodySmall)
                        Text("الحمولة المعتمدة: ${cap.maxWeightKg} كغم • الهاتف: ${cap.phone}", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                          HassaPrimaryButton(
                            text = "اعتماد الكابتن والمركبة",
                            enabled = !isBusy && (cap.approvalStatus != ApprovalStatus.APPROVED.name || !cap.vehicleApproved),
                            onClick = { vm.approveCaptain(cap.uid, ApprovalStatus.APPROVED, true) },
                            modifier = Modifier.weight(1f),
                          )
                          HassaDestructiveButton(
                            text = "إيقاف",
                            enabled = !isBusy && cap.approvalStatus != ApprovalStatus.SUSPENDED.name,
                            onClick = { vm.approveCaptain(cap.uid, ApprovalStatus.SUSPENDED, false) },
                            modifier = Modifier.weight(1f),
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
      }

      "staff" -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(HassaSpacing.lg),
          verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
        ) {
          item {
            HassaCard(modifier = Modifier.fillMaxWidth()) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Security, contentDescription = null, tint = LocalHassaColors.current.secondaryTextAccessible)
                Spacer(Modifier.width(8.dp))
                Text("فريق الإدارة والموظفين", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              Text(
                text = "تنظيم الصلاحيات: المدير العام للمنظومة يحدد أدوار الموظفين ومناطقهم في نينوى.",
                style = MaterialTheme.typography.bodySmall,
                color = LocalHassaColors.current.textSecondary,
              )
            }
          }

          when (val st = adminsState) {
            is UiState.Loading -> item { HassaSkeletonList(count = 3) }
            is UiState.Error -> item { HassaErrorState("تعذر تحميل الطاقم الإداري", st.message, onRetry = vm::retry) }
            is UiState.Success -> {
              val admins = st.data
              if (admins.isEmpty()) {
                item {
                  HassaEmptyState(
                    title = "لا يوجد موظفون مضافون بعد",
                    message = if (isSuperAdmin) "اضغط + لإضافة موظف إداري أو فعّل حساب الإدارة من لوحة القيادة." else "سيظهر أعضاء فريق الإدارة المفعّلون هنا.",
                  )
                }
              } else {
                itemsIndexed(admins, key = { idx, staff -> staff.uid.ifBlank { "staff_$idx" } }) { _, staff ->
                  val role = HassaRole.fromRaw(staff.role)
                  HassaCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(staff.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(staff.email, style = MaterialTheme.typography.bodySmall)
                      }
                      HassaStatusBadge(
                        text = if (staff.active) "نشط" else "مجمّد",
                        tone = if (staff.active) BadgeTone.SUCCESS else BadgeTone.ERROR,
                      )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      HassaStatusBadge(text = if (isAr) role.labelAr else role.labelEn, tone = BadgeTone.PRIMARY)
                      HassaStatusBadge(text = "المناطق: ${staff.allowedZones.size}", tone = BadgeTone.INFO)
                    }
                    if (isSuperAdmin && role != HassaRole.SUPER_ADMIN) {
                      Spacer(Modifier.height(8.dp))
                      HassaSecondaryButton(
                        text = "تعديل الصلاحيات",
                        icon = Icons.Default.Badge,
                        onClick = { editingStaff = staff },
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      "finance" -> {
        val zones = (zonesState as? UiState.Success)?.data.orEmpty()
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(HassaSpacing.lg),
          verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
        ) {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("مناطق نينوى والتسعير", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              HassaSecondaryButton(
                text = "إضافة منطقة",
                icon = Icons.Default.Map,
                onClick = { editingZonePair = null to null },
              )
            }
          }

          if (zonesState is UiState.Error) {
            item {
              HassaErrorState(
                title = "تعذر تحميل إعدادات المناطق",
                message = (zonesState as UiState.Error).message,
                onRetry = vm::retry,
              )
            }
          }

          items(NinevehZone.entries, key = { it.id }) { preset ->
            val cfg = zones.firstOrNull { it.id == preset.id }
            HassaCard(modifier = Modifier.fillMaxWidth()) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(cfg?.nameAr ?: preset.nameAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text(
                    text = "توصيل: ${HassaPricingEngine.formatIqd(cfg?.deliveryFeeIqd ?: preset.defaultFeeIqd)} • إضافي/كم: ${cfg?.perKmFeeIqd ?: preset.perKmIqd}",
                    style = MaterialTheme.typography.bodySmall,
                  )
                }
                HassaStatusBadge(
                  text = if (cfg?.active ?: preset.isLaunchZone) "مفعّلة" else "توسع مستقبلي",
                  tone = if (cfg?.active ?: preset.isLaunchZone) BadgeTone.SUCCESS else BadgeTone.NEUTRAL,
                )
              }
              Spacer(Modifier.height(6.dp))
              HassaSecondaryButton(
                text = "تعديل التعرفة والحالة",
                onClick = { editingZonePair = preset to cfg },
              )
            }
          }

          val customZones = zones.filter { cfg -> cfg.id.isNotBlank() && NinevehZone.entries.none { it.id == cfg.id } }
          if (customZones.isNotEmpty()) {
            itemsIndexed(customZones, key = { idx, cfg -> cfg.id.ifBlank { "czone_$idx" } }) { _, cfg ->
              HassaCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(cfg.nameAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                      text = "توصيل: ${HassaPricingEngine.formatIqd(cfg.deliveryFeeIqd)} • إضافي/كم: ${cfg.perKmFeeIqd}",
                      style = MaterialTheme.typography.bodySmall,
                    )
                  }
                  HassaStatusBadge(
                    text = if (cfg.active) "مفعّلة" else "متوقفة",
                    tone = if (cfg.active) BadgeTone.SUCCESS else BadgeTone.NEUTRAL,
                  )
                }
                Spacer(Modifier.height(6.dp))
                HassaSecondaryButton(
                  text = "تعديل التعرفة والحالة",
                  onClick = { editingZonePair = null to cfg },
                )
              }
            }
          }

          item {
            Spacer(Modifier.height(HassaSpacing.sm))
            Text("التسويات المالية للكباتن والتجار", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          }

          when (val st = settlementsState) {
            is UiState.Loading -> item { HassaSkeletonList(count = 2) }
            is UiState.Error -> item { HassaErrorState("تعذر تحميل التسويات", st.message, onRetry = vm::retry) }
            is UiState.Success -> {
              val settlements = st.data
              if (settlements.isEmpty()) {
                item { HassaEmptyState(title = "لا توجد تسويات بعد", message = "اضغط + لإنشاء تسوية مالية للكباتن أو التجار.") }
              } else {
                itemsIndexed(settlements, key = { idx, s -> s.id.ifBlank { "settle_$idx" } }) { _, s ->
                  HassaCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                      Text("${s.targetName} (${formatPartnerRole(s.targetRole, isAr)})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                      HassaStatusBadge(
                        text = formatSettlementStatus(s.status, isAr),
                        tone = if (s.status == "PAID") BadgeTone.SUCCESS else BadgeTone.WARNING,
                      )
                    }
                    Text(
                      text = "الصافي: ${HassaPricingEngine.formatIqd(s.netPayoutIqd)} | الإجمالي: ${HassaPricingEngine.formatIqd(s.grossAmountIqd)} | العمولة: ${HassaPricingEngine.formatIqd(s.commissionIqd)}",
                      style = MaterialTheme.typography.bodySmall,
                    )
                    if (s.status == "PENDING" || s.status == "APPROVED") {
                      Spacer(Modifier.height(8.dp))
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (s.status == "PENDING") {
                          HassaSecondaryButton(
                            text = "اعتماد",
                            onClick = { vm.updateSettlementStatus(s.id, "APPROVED") },
                            modifier = Modifier.weight(1f),
                          )
                        }
                        HassaPrimaryButton(
                          text = "تأكيد الصرف",
                          onClick = { vm.updateSettlementStatus(s.id, "PAID") },
                          modifier = Modifier.weight(1f),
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

      "gov" -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(HassaSpacing.lg),
          verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
        ) {
          if (isSuperAdmin) {
            item {
              SuperAdminControlSection(
                platformConfig = platformConfig,
                isBusy = isBusy,
                onSaveConfig = vm::updatePlatformSettings,
              )
            }
          }

          item {
            val count = (ticketsState as? UiState.Success)?.data?.size ?: 0
            Text("الدعم الفني والشكاوى ($count)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          }

          when (val st = ticketsState) {
            is UiState.Loading -> item { HassaSkeletonList(count = 2) }
            is UiState.Error -> item { HassaErrorState("تعذر تحميل التذاكر", st.message, onRetry = vm::retry) }
            is UiState.Success -> {
              val tickets = st.data
              if (tickets.isEmpty()) {
                item { HassaEmptyState(title = "لا توجد تذاكر دعم مفتوحة", message = "جميع الحسابات تعمل بسلاسة.") }
              } else {
                itemsIndexed(tickets, key = { idx, ticket -> ticket.id.ifBlank { "tick_$idx" } }) { _, ticket ->
                  HassaCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                      Text(ticket.subject, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                      HassaStatusBadge(
                        text = formatTicketStatus(ticket.status, isAr),
                        tone = if (ticket.status == "RESOLVED" || ticket.status == "CLOSED") BadgeTone.SUCCESS else BadgeTone.WARNING,
                      )
                    }
                    Text("من: ${ticket.authorName} (${formatPartnerRole(ticket.authorRole, isAr)})", style = MaterialTheme.typography.bodySmall)
                    Text(ticket.message, style = MaterialTheme.typography.bodyMedium)
                    if (ticket.status == "OPEN" || ticket.status == "IN_REVIEW") {
                      Spacer(Modifier.height(8.dp))
                      HassaPrimaryButton(
                        text = "معالجة وإغلاق التذكرة",
                        onClick = { resolvingTicket = ticket },
                      )
                    }
                  }
                }
              }
            }
          }

          item {
            Spacer(Modifier.height(HassaSpacing.sm))
            Text("سجل العمليات والرقابة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          }

          when (val st = auditLogsState) {
            is UiState.Loading -> item { HassaSkeletonList(count = 2) }
            is UiState.Error -> item { HassaErrorState("تعذر تحميل سجل الرقابة", st.message, onRetry = vm::retry) }
            is UiState.Success -> {
              val logs = st.data.take(40)
              if (logs.isEmpty()) {
                item { HassaEmptyState(title = "لا توجد سجلات رقابة بعد", message = "تُحفظ هنا كل العمليات الإدارية والمالية تلقائياً.") }
              } else {
                itemsIndexed(logs, key = { idx, log -> log.id.ifBlank { "log_$idx" } }) { _, log ->
                  HassaCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                      Text(formatAuditAction(log.action, isAr), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                      HassaStatusBadge(text = formatPartnerRole(log.actorRole, isAr), tone = BadgeTone.INFO)
                    }
                    Text(formatCollectionName(log.targetCollection, isAr), style = MaterialTheme.typography.bodySmall)
                    if (log.afterSummary.isNotBlank()) {
                      Text(log.afterSummary, style = MaterialTheme.typography.bodySmall, color = LocalHassaColors.current.textSecondary)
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

  if (showAddStaffDialog || editingStaff != null) {
    StaffEditorDialog(
      existing = editingStaff,
      isAr = isAr,
      isBusy = isBusy,
      onDismiss = {
        showAddStaffDialog = false
        editingStaff = null
      },
      onSave = { uid, email, name, role, zones, perms, active ->
        vm.upsertStaffAccount(uid, email, name, role, zones, perms, active)
        showAddStaffDialog = false
        editingStaff = null
      },
    )
  }

  quotingRequest?.let { req ->
    QuoteCustomRequestDialog(
      request = req,
      isBusy = isBusy,
      onDismiss = { quotingRequest = null },
      onSendQuote = { price, fee, notes ->
        vm.quoteCustomRequest(req.id, price, fee, notes)
        quotingRequest = null
      },
    )
  }

  editingZonePair?.let { (preset, cfg) ->
    ZoneEditorDialog(
      existing = preset,
      currentConfig = cfg,
      isBusy = isBusy,
      onDismiss = { editingZonePair = null },
      onSave = { id, ar, en, fee, perKm, act, launch ->
        vm.saveZone(id, ar, en, fee, perKm, act, launch)
        editingZonePair = null
      },
    )
  }

  if (showCreateSettlement) {
    CreateSettlementDialog(
      isBusy = isBusy,
      onDismiss = { showCreateSettlement = false },
      onCreate = { uid, name, role, zone, gross, comm, notes ->
        vm.createSettlement(uid, name, role, zone, gross, comm, notes)
        showCreateSettlement = false
      },
    )
  }

  managingOrder?.let { ord ->
    val allCaptains = (captainsState as? UiState.Success)?.data.orEmpty()
    ManageOrderDispatchDialog(
      order = ord,
      captains = allCaptains,
      isBusy = isBusy,
      isAr = isAr,
      onZoomImage = { zoomedImageSpec = it },
      onConfirmManualPayment = { confirmed, note ->
        vm.confirmOrderManualPayment(ord.id, confirmed, note)
        managingOrder = null
      },
      onDismiss = { managingOrder = null },
      onSave = { st, open, capUid ->
        vm.updateOrderDispatch(ord.id, st, open, capUid)
        managingOrder = null
      },
    )
  }

  resolvingTicket?.let { ticket ->
    var resolutionNote by remember { mutableStateOf(ticket.resolutionNote) }
    AlertDialog(
      onDismissRequest = { resolvingTicket = null },
      title = { Text("حل تذكرة الدعم") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(ticket.subject, fontWeight = FontWeight.Bold)
          HassaTextField(
            value = resolutionNote,
            onValueChange = { resolutionNote = it },
            label = "ملاحظة الحل",
            singleLine = false,
          )
        }
      },
      confirmButton = {
        HassaPrimaryButton(
          text = "إغلاق كمحلولة",
          loading = isBusy,
          onClick = {
            vm.resolveSupportTicket(ticket.id, "RESOLVED", resolutionNote.ifBlank { "تمت المعالجة من فريق هسّه" })
            resolvingTicket = null
          },
        )
      },
      dismissButton = {
        TextButton(onClick = { resolvingTicket = null }) { Text("إلغاء") }
      },
    )
  }

  confirmingSubscription?.let { sub ->
    val matchedStore = (merchantsState as? UiState.Success)?.data?.firstOrNull { it.id == sub.merchantId }
    ConfirmMerchantSubscriptionDialog(
      sub = sub,
      matchedStore = matchedStore,
      isBusy = isBusy,
      isAr = isAr,
      onZoomImage = { zoomedImageSpec = it },
      onDismiss = { confirmingSubscription = null },
      onConfirm = { code, adminReceiptUrl, adminNote, activateStoreNow, commissionPercent ->
        vm.reviewMerchantSubscription(
          paymentId = sub.id,
          merchantId = sub.merchantId,
          approved = true,
          adminNote = adminNote,
          confirmationCode = code,
          adminReceiptImageUrl = adminReceiptUrl,
          activateStoreNow = activateStoreNow,
          commissionPercent = commissionPercent,
        )
        confirmingSubscription = null
      },
    )
  }

  rejectingSubscription?.let { sub ->
    val contextForReject = LocalContext.current
    val scopeForReject = rememberCoroutineScope()
    var rejectReason by remember(sub.id) { mutableStateOf("لم يتم العثور على الحوالة — تأكد من رقم المرجع وحوّل إلى ${HassaSubscriptionConfig.MASTERCARD_NUMBER}") }
    var adminRejectImageUrl by remember(sub.id) { mutableStateOf("") }
    var encodingRejectImg by remember { mutableStateOf(false) }
    val quickReasons = listOf(
      "المبلغ أقل من 10,000 د.ع",
      "رقم المرجع غير مطابق",
      "صورة الوصل غير واضحة",
      "لم تصل الحوالة للبطاقة ${HassaSubscriptionConfig.MASTERCARD_NUMBER}",
    )
    val rejectPicker = rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
      if (uri != null) {
        scopeForReject.launch {
          encodingRejectImg = true
          val encoded = HassaImageEncoder.encodeUriToDataUri(contextForReject, uri)
          if (encoded != null) {
            adminRejectImageUrl = encoded
          }
          encodingRejectImg = false
        }
      }
    }

    AlertDialog(
      onDismissRequest = { rejectingSubscription = null },
      title = { Text("رفض حوالة الاشتراك الشهري") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text("${sub.storeName} • رمز الدفع: ${sub.paymentCode.ifBlank { "-" }} • مرجع: ${sub.transferReference}", fontWeight = FontWeight.Bold)
          if (sub.receiptImageUrl.isNotBlank()) {
            HassaReceiptPreviewTile(
              imageSource = sub.receiptImageUrl,
              title = "وصل التاجر المرفق",
              onClick = {
                zoomedImageSpec = HassaZoomedImageSpec(
                  imageSource = sub.receiptImageUrl,
                  title = "وصل التاجر • ${sub.storeName}",
                  subtitle = sub.transferReference,
                  copyableCodes = listOf(
                    "رمز الدفع" to sub.paymentCode,
                    "مرجع الحوالة" to sub.transferReference,
                  ),
                )
              },
            )
          }
          Text("أسباب سريعة:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(quickReasons) { reason ->
              FilterChip(
                selected = rejectReason == reason,
                onClick = { rejectReason = reason },
                label = { Text(reason) },
              )
            }
          }
          HassaTextField(
            value = rejectReason,
            onValueChange = { rejectReason = it },
            label = "سبب الرفض (يظهر للتاجر)",
            singleLine = false,
          )
          if (encodingRejectImg) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
              Text("جاري معالجة الصورة...", style = MaterialTheme.typography.bodySmall)
            }
          } else {
            HassaSecondaryButton(
              text = if (adminRejectImageUrl.isBlank()) "إرفاق صورة إثبات من الإدارة (اختياري)" else "تغيير صورة الإثبات",
              icon = Icons.Default.PhotoLibrary,
              enabled = !isBusy,
              onClick = {
                rejectPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
              modifier = Modifier.fillMaxWidth(),
            )
          }
          if (adminRejectImageUrl.isNotBlank()) {
            HassaReceiptPreviewTile(
              imageSource = adminRejectImageUrl,
              title = "صورة الإثبات من الإدارة",
              onClick = {
                zoomedImageSpec = HassaZoomedImageSpec(
                  imageSource = adminRejectImageUrl,
                  title = "صورة الإثبات • ${sub.storeName}",
                )
              },
            )
            TextButton(onClick = { adminRejectImageUrl = "" }) {
              Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("إزالة الصورة")
            }
          }
        }
      },
      confirmButton = {
        HassaDestructiveButton(
          text = "تأكيد الرفض",
          enabled = !isBusy && !encodingRejectImg,
          onClick = {
            vm.reviewMerchantSubscription(
              paymentId = sub.id,
              merchantId = sub.merchantId,
              approved = false,
              adminNote = rejectReason.ifBlank { "تعذر التحقق من الحوالة" },
              confirmationCode = "",
              adminReceiptImageUrl = adminRejectImageUrl,
            )
            rejectingSubscription = null
          },
        )
      },
      dismissButton = {
        TextButton(onClick = { rejectingSubscription = null }) { Text("إلغاء") }
      },
    )
  }

  suspendingMerchant?.let { store ->
    SuspendMerchantDialog(
      store = store,
      isBusy = isBusy,
      onDismiss = { suspendingMerchant = null },
      onConfirmSuspend = { reasonNote ->
        vm.approveMerchant(store.id, ApprovalStatus.SUSPENDED, null, reasonNote)
        suspendingMerchant = null
      },
    )
  }

  deletingSubscription?.let { sub ->
    AlertDialog(
      onDismissRequest = { deletingSubscription = null },
      title = { Text("حذف حالة الاشتراك") },
      text = {
        Text(
          text = "سيتم حذف حالة (${sub.storeName}) ${if (sub.status == "APPROVED") "المؤكدة" else "المرفوضة"} من سجل حالات الدفع لتجنب التراكم. لا يؤثر هذا على المتجر المعتمد حالياً.",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        HassaDestructiveButton(
          text = "تأكيد الحذف",
          icon = Icons.Default.Delete,
          enabled = !isBusy,
          testTag = "confirm_delete_sub_button",
          onClick = {
            vm.deleteMerchantSubscription(sub)
            deletingSubscription = null
          },
        )
      },
      dismissButton = {
        TextButton(onClick = { deletingSubscription = null }) { Text("إلغاء") }
      },
    )
  }

  if (showClearReviewedDialog) {
    val allSubs = (subscriptionsState as? UiState.Success)?.data.orEmpty()
    val reviewedSubs = allSubs.filter { it.status == "APPROVED" || it.status == "REJECTED" }
    AlertDialog(
      onDismissRequest = { showClearReviewedDialog = false },
      title = { Text("تنظيف الحالات المؤكدة والمرفوضة") },
      text = {
        Text(
          text = "سيتم حذف ${reviewedSubs.size} حالة (مؤكدة ومرفوضة) من قائمة الاشتراكات حتى تبقى الحالات الجديدة قيد الانتظار واضحة.",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        HassaDestructiveButton(
          text = "حذف الكل (${reviewedSubs.size})",
          icon = Icons.Default.DeleteSweep,
          enabled = !isBusy && reviewedSubs.isNotEmpty(),
          testTag = "confirm_clear_reviewed_subs_button",
          onClick = {
            vm.clearReviewedMerchantSubscriptions(reviewedSubs)
            showClearReviewedDialog = false
          },
        )
      },
      dismissButton = {
        TextButton(onClick = { showClearReviewedDialog = false }) { Text("إلغاء") }
      },
    )
  }

  deletingMerchantCase?.let { store ->
    AlertDialog(
      onDismissRequest = { deletingMerchantCase = null },
      title = { Text("حذف حالة المتجر (${store.storeName})") },
      text = {
        Text(
          text = "سيتم حذف سجل هذا المتجر من قائمة المتاجر نهائياً لتفادي تراكم الحالات المنتهية أو المرفوضة.",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        HassaDestructiveButton(
          text = "حذف المتجر",
          icon = Icons.Default.Delete,
          enabled = !isBusy,
          testTag = "confirm_delete_merchant_button",
          onClick = {
            vm.deleteMerchantCase(store)
            deletingMerchantCase = null
          },
        )
      },
      dismissButton = {
        TextButton(onClick = { deletingMerchantCase = null }) { Text("إلغاء") }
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
private fun ConfirmMerchantSubscriptionDialog(
  sub: MerchantSubscriptionPayment,
  matchedStore: MerchantStore?,
  isBusy: Boolean,
  isAr: Boolean,
  onZoomImage: (HassaZoomedImageSpec) -> Unit,
  onDismiss: () -> Unit,
  onConfirm: (code: String, adminReceiptUrl: String, adminNote: String, activateStoreNow: Boolean, commissionPercent: Double?) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var confirmationCode by remember(sub.id) {
    mutableStateOf(sub.confirmationCode.ifBlank { HassaSubscriptionEngine.generateConfirmationCode() })
  }
  var adminReceiptImageUrl by remember(sub.id) { mutableStateOf(sub.adminReceiptImageUrl) }
  var encodingAdminImage by remember { mutableStateOf(false) }
  var activateStoreNow by remember(sub.id) { mutableStateOf(true) }
  var commissionInput by remember(sub.id) {
    mutableStateOf((matchedStore?.commissionPercent ?: 12.0).toString())
  }
  var adminNote by remember(sub.id) {
    mutableStateOf("تم تأكيد وصول 10,000 د.ع إلى ماستركارد ${HassaSubscriptionConfig.MASTERCARD_NUMBER} وتفعيل الاشتراك 30 يوماً")
  }

  val picker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        encodingAdminImage = true
        val encoded = HassaImageEncoder.encodeUriToDataUri(context, uri)
        if (encoded != null) {
          adminReceiptImageUrl = encoded
        }
        encodingAdminImage = false
      }
    }
  }

  val subCodes = listOf(
    "رمز الدفع" to sub.paymentCode,
    "مرجع الحوالة" to sub.transferReference,
    "كود التفعيل" to confirmationCode,
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = "مراجعة وتأكيد الاشتراك الشهري",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "${sub.storeName} • ${sub.ownerName} • ${sub.billingMonthLabel}",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        )
        Text(
          text = "المبلغ: ${HassaPricingEngine.formatIqd(sub.amountIqd)} • البطاقة: ${sub.targetCardNumber}",
          style = MaterialTheme.typography.bodySmall,
          color = LocalHassaColors.current.textSecondary,
        )
        if (sub.senderName.isNotBlank() || sub.senderCardOrPhone.isNotBlank()) {
          Text(
            text = "المرسل: ${sub.senderName.ifBlank { "-" }} ${if (sub.senderCardOrPhone.isNotBlank()) "• ${sub.senderCardOrPhone}" else ""}",
            style = MaterialTheme.typography.bodySmall,
          )
        }

        HassaCopyableCodeRow(
          label = "رمز الدفع (من التاجر)",
          code = sub.paymentCode,
          isAr = isAr,
        )
        HassaCopyableCodeRow(
          label = "مرجع الحوالة / الماستركارد",
          code = sub.transferReference,
          isAr = isAr,
        )

        if (sub.receiptImageUrl.isNotBlank()) {
          HassaReceiptPreviewTile(
            imageSource = sub.receiptImageUrl,
            title = "وصل التاجر المرفق",
            isAr = isAr,
            onClick = {
              onZoomImage(
                HassaZoomedImageSpec(
                  imageSource = sub.receiptImageUrl,
                  title = "وصل التاجر • ${sub.storeName}",
                  subtitle = "${sub.billingMonthLabel} • ${HassaPricingEngine.formatIqd(sub.amountIqd)}",
                  copyableCodes = subCodes,
                ),
              )
            },
          )
        }

        HassaTextField(
          value = confirmationCode,
          onValueChange = { confirmationCode = it },
          label = "كود التفعيل والتأكيد (يظهر للتاجر للمطابقة)",
          placeholder = "HSA-XXXXXX",
          testTag = "admin_confirmation_code_input",
        )
        HassaSecondaryButton(
          text = "توليد رمز جديد (HSA)",
          icon = Icons.Default.Refresh,
          enabled = !isBusy,
          onClick = { confirmationCode = HassaSubscriptionEngine.generateConfirmationCode() },
          testTag = "regenerate_confirmation_code_button",
          modifier = Modifier.fillMaxWidth(),
        )
        HassaCopyableCodeRow(
          label = "معاينة الكود جاهز للنسخ والإرسال",
          code = confirmationCode,
          highlighted = true,
          isAr = isAr,
        )

        if (encodingAdminImage) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text("جاري معالجة صورة التأكيد...", style = MaterialTheme.typography.bodySmall)
          }
        } else {
          HassaSecondaryButton(
            text = if (adminReceiptImageUrl.isBlank()) "إرفاق صورة تأكيد الإدارة (اختياري)" else "تغيير صورة تأكيد الإدارة",
            icon = Icons.Default.PhotoLibrary,
            enabled = !isBusy,
            onClick = {
              picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            testTag = "pick_admin_receipt_button",
            modifier = Modifier.fillMaxWidth(),
          )
        }
        if (adminReceiptImageUrl.isNotBlank()) {
          HassaReceiptPreviewTile(
            imageSource = adminReceiptImageUrl,
            title = "صورة تأكيد الإدارة المرفقة",
            isAr = isAr,
            onClick = {
              onZoomImage(
                HassaZoomedImageSpec(
                  imageSource = adminReceiptImageUrl,
                  title = "صورة تأكيد الإدارة • ${sub.storeName}",
                  copyableCodes = subCodes,
                ),
              )
            },
          )
          TextButton(onClick = { adminReceiptImageUrl = "" }) {
            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("إزالة صورة التأكيد")
          }
        }

        HassaTextField(
          value = commissionInput,
          onValueChange = { commissionInput = it },
          label = "نسبة عمولة المنصة %",
          keyboardType = KeyboardType.Decimal,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "اعتماد وفتح المتجر للزبائن مباشرة",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.weight(1f),
          )
          Switch(
            checked = activateStoreNow,
            onCheckedChange = { activateStoreNow = it },
          )
        }

        HassaTextField(
          value = adminNote,
          onValueChange = { adminNote = it },
          label = "ملاحظة التوثيق (تظهر للتاجر)",
          singleLine = false,
        )
      }
    },
    confirmButton = {
      HassaPrimaryButton(
        text = "تأكيد وتفعيل (30 يوم)",
        icon = Icons.Default.Verified,
        loading = isBusy,
        enabled = !isBusy && !encodingAdminImage && confirmationCode.trim().length >= 4,
        testTag = "confirm_admin_subscription_button",
        onClick = {
          onConfirm(
            confirmationCode.trim(),
            adminReceiptImageUrl,
            adminNote.ifBlank {
              "تم تأكيد وصول 10,000 د.ع وتفعيل المتجر 30 يوماً • كود التفعيل: ${confirmationCode.trim()}"
            },
            activateStoreNow,
            commissionInput.toDoubleOrNull()?.coerceIn(0.0, 50.0),
          )
        },
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  )
}

@Composable
private fun SuspendMerchantDialog(
  store: MerchantStore,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onConfirmSuspend: (reasonNote: String) -> Unit,
) {
  var reasonNote by remember(store.id) {
    mutableStateOf("تم إيقاف المتجر من قبل الإدارة — يرجى مراجعة الإدارة أو تجديد الاشتراك")
  }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("إيقاف متجر ${store.storeName}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "سيتم إغلاق المتجر وإخفاؤه عن الزبائن فوراً مع إرسال الملاحظة للتاجر.",
          style = MaterialTheme.typography.bodySmall,
          color = LocalHassaColors.current.textSecondary,
        )
        HassaCopyableCodeRow(
          label = "رمز طلب التاجر",
          code = store.subscriptionRequestCode,
        )
        HassaCopyableCodeRow(
          label = "كود التفعيل الحالي",
          code = store.subscriptionConfirmationCode,
        )
        HassaTextField(
          value = reasonNote,
          onValueChange = { reasonNote = it },
          label = "سبب الإيقاف (يظهر للتاجر)",
          singleLine = false,
        )
      }
    },
    confirmButton = {
      HassaDestructiveButton(
        text = "تأكيد إيقاف المتجر",
        enabled = !isBusy,
        onClick = { onConfirmSuspend(reasonNote.trim()) },
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  )
}

private fun formatAdminTimestamp(epochMs: Long): String {
  if (epochMs <= 0L) return ""
  return runCatching {
    SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(epochMs))
  }.getOrDefault("")
}
