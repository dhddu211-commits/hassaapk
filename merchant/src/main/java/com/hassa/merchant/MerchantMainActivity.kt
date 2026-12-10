package com.hassa.merchant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.hassa.feature.merchant.MerchantAppRoot
import com.hassa.shared.authentication.HassaFirebaseBootstrap
import com.hassa.shared.authentication.HassaStandaloneAppEntry
import com.hassa.shared.core.HassaAppTarget

class MerchantMainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    HassaFirebaseBootstrap.ensureInitialized(
      context = this,
      projectId = getString(R.string.hassa_firebase_project_id),
      applicationId = getString(R.string.hassa_firebase_app_id),
      apiKey = getString(R.string.hassa_firebase_api_key),
      storageBucket = getString(R.string.hassa_firebase_storage_bucket),
    )
    enableEdgeToEdge()
    val webClientId = getString(R.string.default_web_client_id)
    val databaseId = getString(R.string.firestore_database_id)
    setContent {
      HassaStandaloneAppEntry(
        context = this,
        appTarget = HassaAppTarget.MERCHANT,
        webClientId = webClientId,
        databaseId = databaseId,
      ) { uid, _, dbId, isOnline, language, themeMode, onCycleThemeMode, onToggleLanguage, onSignOut ->
        MerchantAppRoot(
          currentUserId = uid,
          databaseId = dbId,
          isOnline = isOnline,
          language = language,
          themeMode = themeMode,
          onCycleThemeMode = onCycleThemeMode,
          onToggleLanguage = onToggleLanguage,
          onSignOut = onSignOut,
        )
      }
    }
  }
}
