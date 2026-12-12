package com.hassa.feature.admin

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Gavel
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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.hassa.shared.models.AdminMember
import com.hassa.shared.models.CustomRequest
import com.hassa.shared.models.HassaOrder
import com.hassa.shared.models.MerchantSubscriptionPayment
import com.hassa.shared.models.SupportTicket
import com.hassa.shared.models.ZoneConfig
import com.hassa.shared.network.HassaRepository
import com.hassa.shared.notifications.HassaNotificationBellButton
import com.hassa.shared.notifications.HassaNotificationCenterSheet
import com.hassa.shared.notifications.HassaNotificationFeedTracker
import com.hassa.shared.notifications.HassaNotificationPermissionEffect
import com.hassa.shared.utilities.HassaAsyncOrDataImage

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
  var rejectingSubscription by remember { mutableStateOf<MerchantSubscriptionPayment?>(null) }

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
            val pendingSubsCount = allSubs.count { it.status == "PENDING_VERIFICATION" }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              val sections = listOf(
                "orders" to "الطلبات",
                "custom" to "طلبات هسّه الخاصة",
                "merchants" to "المتاجر",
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
                          Spacer(Modifier.height(8.dp))
                          HassaSecondaryButton(
                            text = "إدارة التوصيل وتعيين كابتن",
                            icon = Icons.Default.DeliveryDining,
                            onClick = { managingOrder = order },
                          )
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
                                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)),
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
                    itemsIndexed(merchants, key = { idx, store -> store.id.ifBlank { "merch_$idx" } }) { _, store ->
                      val subStatus = HassaSubscriptionEngine.effectiveStatus(store)
                      val subDaysLeft = HassaSubscriptionEngine.daysRemaining(store)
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
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp)),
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
                        Row(
                          horizontalArrangement = Arrangement.spacedBy(8.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          HassaStatusBadge(
                            text = if (subStatus == MerchantSubscriptionStatus.ACTIVE) "اشتراك نشط ($subDaysLeft يوم)" else subStatus.labelAr,
                            tone = when (subStatus) {
                              MerchantSubscriptionStatus.ACTIVE -> BadgeTone.SUCCESS
                              MerchantSubscriptionStatus.PENDING_VERIFICATION -> BadgeTone.INFO
                              else -> BadgeTone.ERROR
                            },
                          )
                          if (store.subscriptionPaidMonths > 0) {
                            HassaStatusBadge(
                              text = "دفعات: ${store.subscriptionPaidMonths}",
                              tone = BadgeTone.NEUTRAL,
                            )
                          }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                          HassaPrimaryButton(
                            text = "اعتماد وتفعيل",
                            enabled = !isBusy && store.approvalStatus != ApprovalStatus.APPROVED.name,
                            onClick = { vm.approveMerchant(store.id, ApprovalStatus.APPROVED, store.commissionPercent) },
                            modifier = Modifier.weight(1f),
                          )
                          HassaDestructiveButton(
                            text = "إيقاف",
                            enabled = !isBusy && store.approvalStatus != ApprovalStatus.SUSPENDED.name,
                            onClick = { vm.approveMerchant(store.id, ApprovalStatus.SUSPENDED, null) },
                            modifier = Modifier.weight(1f),
                          )
                        }
                      }
                    }
                  }
                }
              }
            }

            "subscriptions" -> {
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
                  if (subs.isEmpty()) {
                    item {
                      HassaEmptyState(
                        title = "لا توجد حوالات اشتراك بعد",
                        message = "ستظهر هنا حوالات التجار (10,000 د.ع / شهرياً) على الماستركارد ${HassaSubscriptionConfig.MASTERCARD_NUMBER}.",
                      )
                    }
                  } else {
                    itemsIndexed(subs, key = { idx, sub -> sub.id.ifBlank { "sub_$idx" } }) { idx, sub ->
                      HassaAnimatedEntrance(index = idx) {
                        HassaCard(modifier = Modifier.fillMaxWidth()) {
                          Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                          ) {
                            Column(modifier = Modifier.weight(1f)) {
                              Text(sub.storeName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                              Text("${sub.ownerName} • ${sub.billingMonthLabel}", style = MaterialTheme.typography.bodySmall)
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
                          Text(
                            text = "المبلغ: ${HassaPricingEngine.formatIqd(sub.amountIqd)} • مرجع التحويل: ${sub.transferReference}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                          )
                          if (sub.senderName.isNotBlank() || sub.senderCardOrPhone.isNotBlank()) {
                            Text(
                              text = "المرسل: ${sub.senderName.ifBlank { "-" }} ${if (sub.senderCardOrPhone.isNotBlank()) "• ${sub.senderCardOrPhone}" else ""}",
                              style = MaterialTheme.typography.bodySmall,
                              color = LocalHassaColors.current.textSecondary,
                            )
                          }
                          if (sub.receiptImageUrl.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            HassaAsyncOrDataImage(
                              imageSource = sub.receiptImageUrl,
                              contentDescription = "وصل التحويل (${sub.storeName})",
                              fallbackIcon = Icons.Default.PhotoLibrary,
                              modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp)),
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
                                text = "تأكيد الدفع (30 يوم)",
                                enabled = !isBusy,
                                testTag = "approve_sub_${sub.id}",
                                onClick = {
                                  vm.reviewMerchantSubscription(
                                    paymentId = sub.id,
                                    merchantId = sub.merchantId,
                                    approved = true,
                                    adminNote = "تم تأكيد وصول 10,000 د.ع إلى ماستركارد ${HassaSubscriptionConfig.MASTERCARD_NUMBER} وتفعيل الاشتراك 30 يوماً",
                                  )
                                },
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

  rejectingSubscription?.let { sub ->
    var rejectReason by remember { mutableStateOf("لم يتم العثور على الحوالة — تأكد من رقم المرجع وحوّل إلى ${HassaSubscriptionConfig.MASTERCARD_NUMBER}") }
    AlertDialog(
      onDismissRequest = { rejectingSubscription = null },
      title = { Text("رفض حوالة الاشتراك الشهري") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("${sub.storeName} • مرجع: ${sub.transferReference}", fontWeight = FontWeight.Bold)
          HassaTextField(
            value = rejectReason,
            onValueChange = { rejectReason = it },
            label = "سبب الرفض (يظهر للتاجر)",
            singleLine = false,
          )
        }
      },
      confirmButton = {
        HassaDestructiveButton(
          text = "تأكيد الرفض",
          onClick = {
            vm.reviewMerchantSubscription(
              paymentId = sub.id,
              merchantId = sub.merchantId,
              approved = false,
              adminNote = rejectReason.ifBlank { "تعذر التحقق من الحوالة" },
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
