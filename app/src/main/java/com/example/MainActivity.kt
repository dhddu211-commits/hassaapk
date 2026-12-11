package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.hassa.feature.admin.AdminAppRoot
import com.hassa.feature.captain.CaptainAppRoot
import com.hassa.feature.customer.CustomerAppRoot
import com.hassa.feature.merchant.MerchantAppRoot
import com.hassa.shared.R as SharedR
import com.hassa.shared.authentication.HassaAuthScreen
import com.hassa.shared.authentication.attemptAutoSignIn
import com.hassa.shared.authentication.authStateFlow
import com.hassa.shared.authentication.findActivity
import com.hassa.shared.authentication.signOut
import com.hassa.shared.core.AppLanguage
import com.hassa.shared.core.HassaAppTarget
import com.hassa.shared.core.HassaRbacEngine
import com.hassa.shared.core.NinevehZone
import com.hassa.shared.core.ThemeModePreference
import com.hassa.shared.designsystem.BadgeTone
import com.hassa.shared.designsystem.HassaCard
import com.hassa.shared.designsystem.HassaLaunchSplashOverlay
import com.hassa.shared.designsystem.HassaOfflineBanner
import com.hassa.shared.designsystem.HassaPalette
import com.hassa.shared.designsystem.HassaPrimaryButton
import com.hassa.shared.designsystem.HassaSpacing
import com.hassa.shared.designsystem.HassaStatusBadge
import com.hassa.shared.designsystem.HassaTheme
import com.hassa.shared.designsystem.LocalHassaColors
import com.hassa.shared.designsystem.ThemePreferencesRepository
import com.hassa.shared.utilities.HassaNetworkMonitor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      HassaPortalRoot()
    }
  }
}

@Composable
private fun HassaPortalRoot() {
  val context = LocalContext.current
  val prefsRepo = remember(context) { ThemePreferencesRepository(context) }
  val themeMode by prefsRepo.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeModePreference.SYSTEM)
  val language by prefsRepo.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.ARABIC)
  val isOnline by remember(context) { HassaNetworkMonitor.observeConnectivity(context) }
    .collectAsStateWithLifecycle(initialValue = true)

  val webClientId = remember(context) { context.getString(R.string.default_web_client_id) }
  val databaseId = remember(context) { context.getString(R.string.firestore_database_id) }
  val auth = remember { Firebase.auth }
  val currentUser by remember(auth) { auth.authStateFlow() }
    .collectAsStateWithLifecycle(initialValue = auth.currentUser)

  val scope = rememberCoroutineScope()
  val credentialContext = remember(context) { context.findActivity() ?: context }
  val credentialManager = remember(credentialContext) { CredentialManager.create(credentialContext) }
  var isCheckingAuth by remember { mutableStateOf(auth.currentUser == null) }
  var minSplashActive by remember { mutableStateOf(true) }
  var activeAppTargetName by rememberSaveable { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    launch {
      delay(1250L)
      minSplashActive = false
    }
    if (auth.currentUser == null) {
      attemptAutoSignIn(
        context = credentialContext,
        webClientId = webClientId,
        credentialManager = credentialManager,
        onAuthSuccess = { isCheckingAuth = false },
        onUnauthenticated = { isCheckingAuth = false },
        scope = scope,
      )
    } else {
      isCheckingAuth = false
    }
  }

  val cycleThemeMode: () -> Unit = {
    val next = when (themeMode) {
      ThemeModePreference.SYSTEM -> ThemeModePreference.LIGHT
      ThemeModePreference.LIGHT -> ThemeModePreference.DARK
      ThemeModePreference.DARK -> ThemeModePreference.SYSTEM
    }
    scope.launch { prefsRepo.setThemeMode(next) }
  }

  val toggleLanguage: () -> Unit = {
    val next = if (language == AppLanguage.ARABIC) AppLanguage.ENGLISH else AppLanguage.ARABIC
    scope.launch { prefsRepo.setLanguage(next) }
  }

  HassaTheme(themeMode = themeMode, language = language) {
    Box(modifier = Modifier.fillMaxSize()) {
      val user = currentUser
      when {
        isCheckingAuth && user == null -> {
          Box(modifier = Modifier.fillMaxSize().background(LocalHassaColors.current.background))
        }

        user == null -> {
          HassaAuthScreen(
            appTarget = HassaAppTarget.CUSTOMER,
            webClientId = webClientId,
            language = language,
            onToggleLanguage = toggleLanguage,
            onAuthSuccess = { isCheckingAuth = false },
          )
        }

      else -> {
        key(user.uid) {
          val selectedTarget = activeAppTargetName?.let { name ->
            HassaAppTarget.entries.firstOrNull { it.name == name }
          }
          val performSignOut: () -> Unit = {
            activeAppTargetName = null
            signOut(credentialManager = credentialManager, scope = scope)
          }
          val returnToPortal: () -> Unit = { activeAppTargetName = null }

          when (selectedTarget) {
            HassaAppTarget.CUSTOMER -> {
              BackHandler { returnToPortal() }
              CustomerAppRoot(
                currentUserId = user.uid,
                databaseId = databaseId,
                isOnline = isOnline,
                language = language,
                themeMode = themeMode,
                onCycleThemeMode = cycleThemeMode,
                onToggleLanguage = toggleLanguage,
                onSignOut = performSignOut,
                onSwitchPortal = returnToPortal,
              )
            }

            HassaAppTarget.CAPTAIN -> {
              BackHandler { returnToPortal() }
              CaptainAppRoot(
                currentUserId = user.uid,
                databaseId = databaseId,
                isOnline = isOnline,
                language = language,
                themeMode = themeMode,
                onCycleThemeMode = cycleThemeMode,
                onToggleLanguage = toggleLanguage,
                onSignOut = performSignOut,
                onSwitchPortal = returnToPortal,
              )
            }

            HassaAppTarget.MERCHANT -> {
              BackHandler { returnToPortal() }
              MerchantAppRoot(
                currentUserId = user.uid,
                databaseId = databaseId,
                isOnline = isOnline,
                language = language,
                themeMode = themeMode,
                onCycleThemeMode = cycleThemeMode,
                onToggleLanguage = toggleLanguage,
                onSignOut = performSignOut,
                onSwitchPortal = returnToPortal,
              )
            }

            HassaAppTarget.ADMIN -> {
              BackHandler { returnToPortal() }
              AdminAppRoot(
                currentUserId = user.uid,
                currentUserEmail = user.email.orEmpty(),
                databaseId = databaseId,
                isOnline = isOnline,
                language = language,
                themeMode = themeMode,
                onCycleThemeMode = cycleThemeMode,
                onToggleLanguage = toggleLanguage,
                onSignOut = performSignOut,
                onSwitchPortal = returnToPortal,
              )
            }

            null -> {
              HassaEcosystemPortal(
                displayName = user.displayName.orEmpty().ifBlank { "مستخدم هسّه" },
                email = user.email.orEmpty(),
                isOnline = isOnline,
                language = language,
                themeMode = themeMode,
                onCycleThemeMode = cycleThemeMode,
                onToggleLanguage = toggleLanguage,
                onSignOut = performSignOut,
                onSelectTarget = { target -> activeAppTargetName = target.name },
              )
            }
          }
        }
      }
      }

      HassaLaunchSplashOverlay(
        visible = minSplashActive || (isCheckingAuth && user == null),
        appTarget = HassaAppTarget.CUSTOMER,
        language = language,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HassaEcosystemPortal(
  displayName: String,
  email: String,
  isOnline: Boolean,
  language: AppLanguage,
  themeMode: ThemeModePreference,
  onCycleThemeMode: () -> Unit,
  onToggleLanguage: () -> Unit,
  onSignOut: () -> Unit,
  onSelectTarget: (HassaAppTarget) -> Unit,
) {
  val colors = LocalHassaColors.current
  val isAr = language == AppLanguage.ARABIC
  val isSuperAdminEmail = email.equals(HassaRbacEngine.BOOTSTRAP_SUPER_ADMIN_EMAIL, ignoreCase = true)

  val portalCards = remember(isAr) {
    listOf(
      PortalModuleItem(
        target = HassaAppTarget.CUSTOMER,
        title = if (isAr) "هسّه | الزبون" else "HASSA Customer",
        subtitle = if (isAr) "التسوق من المتاجر والمطاعم، الطلبات الخاصة، وتتبع طلبك لبابك" else "Browse stores, custom requests, and track your delivery",
        brandNote = if (isAr) "هسّه.. طلبك ببابك!" else "Your order at your door!",
        icon = Icons.Default.ShoppingBag,
        testTag = "launch_customer_app",
      ),
      PortalModuleItem(
        target = HassaAppTarget.CAPTAIN,
        title = if (isAr) "هسّه كابتن" else "HASSA Captain",
        subtitle = if (isAr) "استلام الطلبات القريبة، خطوات التوصيل، والأرباح اليومية" else "Accept nearby orders, delivery steps, and daily earnings",
        brandNote = if (isAr) "شركاء التوصيل في نينوى" else "Nineveh Delivery Partners",
        icon = Icons.Default.DeliveryDining,
        testTag = "launch_captain_app",
      ),
      PortalModuleItem(
        target = HassaAppTarget.MERCHANT,
        title = if (isAr) "هسّه للتجار" else "HASSA Merchant",
        subtitle = if (isAr) "إدارة المتجر، المنتجات، العروض، وطلبات الزبائن" else "Store profile, products, offers, and customer orders",
        brandNote = if (isAr) "للمطاعم والمتاجر والأسواق" else "For Restaurants & Stores",
        icon = Icons.Default.Storefront,
        testTag = "launch_merchant_app",
      ),
      PortalModuleItem(
        target = HassaAppTarget.ADMIN,
        title = if (isAr) "هسّه | الإدارة" else "HASSA Management",
        subtitle = if (isAr) "متابعة الطلبات، اعتماد المتاجر والكباتن، ومناطق نينوى" else "Orders, store & captain approvals, and Nineveh zones",
        brandNote = if (isAr) "إدارة تشغيل هسّه" else "HASSA Operations Center",
        icon = Icons.Default.AdminPanelSettings,
        testTag = "launch_admin_app",
      ),
    )
  }

  Scaffold(
    containerColor = colors.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = if (isAr) "هسّه | نينوى" else "HASSA Nineveh",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          )
        },
        actions = {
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
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = colors.surface,
          titleContentColor = colors.textPrimary,
        ),
      )
    },
  ) { padding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      HassaOfflineBanner(
        visible = !isOnline,
        text = if (isAr) "لا يوجد اتصال بالإنترنت حالياً" else "No internet connection",
      )
      LazyColumn(
        modifier = Modifier.widthIn(max = 820.dp).fillMaxSize(),
        contentPadding = PaddingValues(HassaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
      ) {
        item {
          HassaCard(modifier = Modifier.fillMaxWidth()) {
            Image(
              painter = painterResource(id = SharedR.drawable.img_hassa_hero),
              contentDescription = "هسّه.. طلبك ببابك",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(14.dp)),
            )
            Spacer(Modifier.height(HassaSpacing.md))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(email, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
              }
              if (isSuperAdminEmail) {
                HassaStatusBadge(text = if (isAr) "الإدارة العليا" else "Executive", tone = BadgeTone.PRIMARY)
              }
            }
            Spacer(Modifier.height(HassaSpacing.sm))
            Text(
              text = if (isAr) {
                "مناطق الخدمة الحالية: ${NinevehZone.entries.filter { it.isLaunchZone }.joinToString(" • ") { it.nameAr }}"
              } else {
                "Active Zones: Al-Qayyarah, Al-Jada'a, South Mosul, Nearby Villages"
              },
              style = MaterialTheme.typography.bodySmall,
              color = colors.secondaryTextAccessible,
            )
          }
        }

        items(portalCards, key = { it.target.name }) { card ->
          HassaCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { onSelectTarget(card.target) },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                color = HassaPalette.PrimaryYellow.copy(alpha = 0.2f),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(
                  imageVector = card.icon,
                  contentDescription = card.title,
                  tint = colors.accent,
                  modifier = Modifier.padding(12.dp).size(28.dp),
                )
              }
              Spacer(Modifier.width(HassaSpacing.md))
              Column(modifier = Modifier.weight(1f)) {
                Text(card.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(card.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Text(card.brandNote, style = MaterialTheme.typography.labelSmall, color = colors.secondaryTextAccessible)
              }
            }
            Spacer(Modifier.height(HassaSpacing.md))
            HassaPrimaryButton(
              text = if (isAr) "دخول" else "Enter",
              onClick = { onSelectTarget(card.target) },
              modifier = Modifier.fillMaxWidth(),
              testTag = card.testTag,
            )
          }
        }
      }
    }
  }
}

private data class PortalModuleItem(
  val target: HassaAppTarget,
  val title: String,
  val subtitle: String,
  val brandNote: String,
  val icon: androidx.compose.ui.graphics.vector.ImageVector,
  val testTag: String,
)
