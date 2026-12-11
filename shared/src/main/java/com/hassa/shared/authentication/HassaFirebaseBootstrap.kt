package com.hassa.shared.authentication

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.auth
import com.hassa.shared.core.AppLanguage
import com.hassa.shared.core.HassaAppTarget
import com.hassa.shared.core.ThemeModePreference
import com.hassa.shared.designsystem.HassaLaunchSplashOverlay
import com.hassa.shared.designsystem.HassaTheme
import com.hassa.shared.designsystem.ThemePreferencesRepository
import com.hassa.shared.utilities.HassaNetworkMonitor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object HassaFirebaseBootstrap {
  fun ensureInitialized(
    context: Context,
    projectId: String,
    applicationId: String,
    apiKey: String,
    storageBucket: String,
  ) {
    if (FirebaseApp.getApps(context).isEmpty()) {
      val options = FirebaseOptions.Builder()
        .setProjectId(projectId)
        .setApplicationId(applicationId)
        .setApiKey(apiKey)
        .setStorageBucket(storageBucket)
        .build()
      FirebaseApp.initializeApp(context.applicationContext, options)
    }
  }
}

@Composable
fun HassaStandaloneAppEntry(
  context: Context,
  appTarget: HassaAppTarget,
  webClientId: String,
  databaseId: String,
  authenticatedContent: @Composable (
    uid: String,
    email: String,
    databaseId: String,
    isOnline: Boolean,
    language: AppLanguage,
    themeMode: ThemeModePreference,
    onCycleThemeMode: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit,
  ) -> Unit,
) {
  val prefsRepo = remember(context) { ThemePreferencesRepository(context) }
  val themeMode by prefsRepo.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeModePreference.SYSTEM)
  val language by prefsRepo.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.ARABIC)
  val isOnline by remember(context) { HassaNetworkMonitor.observeConnectivity(context) }
    .collectAsStateWithLifecycle(initialValue = true)

  val auth = remember { Firebase.auth }
  val currentUser by remember(auth) { auth.authStateFlow() }
    .collectAsStateWithLifecycle(initialValue = auth.currentUser)

  val scope = rememberCoroutineScope()
  val credentialContext = remember(context) { context.findActivity() ?: context }
  val credentialManager = remember(credentialContext) { CredentialManager.create(credentialContext) }
  var isCheckingAuth by remember { mutableStateOf(auth.currentUser == null) }
  var minSplashActive by remember { mutableStateOf(true) }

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
          Box(modifier = Modifier.fillMaxSize())
        }

        user == null -> {
          HassaAuthScreen(
            appTarget = appTarget,
            webClientId = webClientId,
            language = language,
            onToggleLanguage = toggleLanguage,
            onAuthSuccess = { isCheckingAuth = false },
          )
        }

        else -> {
          key(user.uid) {
            authenticatedContent(
              user.uid,
              user.email.orEmpty(),
              databaseId,
              isOnline,
              language,
              themeMode,
              cycleThemeMode,
              toggleLanguage,
            ) {
              signOut(credentialManager = credentialManager, scope = scope)
            }
          }
        }
      }

      HassaLaunchSplashOverlay(
        visible = minSplashActive || (isCheckingAuth && user == null),
        appTarget = appTarget,
        language = language,
      )
    }
  }
}
