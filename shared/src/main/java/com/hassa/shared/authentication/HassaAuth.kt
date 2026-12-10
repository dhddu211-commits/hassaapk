package com.hassa.shared.authentication

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.hassa.shared.R
import com.hassa.shared.core.AppLanguage
import com.hassa.shared.core.HassaAppTarget
import com.hassa.shared.designsystem.BadgeTone
import com.hassa.shared.designsystem.HassaCard
import com.hassa.shared.designsystem.HassaPalette
import com.hassa.shared.designsystem.HassaSpacing
import com.hassa.shared.designsystem.HassaStatusBadge
import com.hassa.shared.designsystem.LocalHassaColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

fun mapAuthExceptionMessage(error: Throwable, isAr: Boolean): String = when (error) {
  is NoCredentialException -> if (isAr) {
    "لا يوجد حساب متاح على هذا الجهاز حالياً، يرجى إضافة حساب من إعدادات الجهاز ثم المحاولة مجدداً"
  } else {
    "No account is available on this device. Please add an account in device settings and try again."
  }

  is GetCredentialProviderConfigurationException,
  is GetCredentialUnsupportedException -> if (isAr) {
    "خدمة تسجيل الدخول غير متوفرة حالياً على هذا الجهاز، يرجى تحديث خدمات الجهاز والمحاولة مجدداً"
  } else {
    "Sign-in service is unavailable on this device. Please update device services and try again."
  }

  is GoogleIdTokenParsingException -> if (isAr) {
    "تعذر التحقق من بيانات الحساب، يرجى المحاولة مرة أخرى"
  } else {
    "Unable to verify account credentials, please try again."
  }

  is FirebaseNetworkException -> if (isAr) {
    "تعذر الاتصال بالشبكة، يرجى التأكد من اتصال الإنترنت والمحاولة مجدداً"
  } else {
    "Network unavailable. Please check your internet connection and try again."
  }

  is FirebaseAuthException -> if (isAr) {
    "تعذر إتمام التحقق من الحساب، يرجى المحاولة مرة أخرى"
  } else {
    "Account verification failed, please try again."
  }

  else -> if (isAr) {
    "تعذر تسجيل الدخول، يرجى المحاولة مرة أخرى"
  } else {
    "Sign-in failed, please try again."
  }
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
  val listener = FirebaseAuth.AuthStateListener { auth ->
    trySend(auth.currentUser)
  }
  addAuthStateListener(listener)
  awaitClose { removeAuthStateListener(listener) }
}

fun attemptAutoSignIn(
  context: Context,
  webClientId: String,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onUnauthenticated: () -> Unit,
  scope: CoroutineScope,
) {
  if (Firebase.auth.currentUser != null) {
    onAuthSuccess()
    return
  }
  if (webClientId.isBlank()) {
    onUnauthenticated()
    return
  }
  val credentialContext = context.findActivity() ?: context
  val googleIdOption = GetGoogleIdOption.Builder()
    .setFilterByAuthorizedAccounts(true)
    .setServerClientId(webClientId)
    .setAutoSelectEnabled(true)
    .build()
  val request = GetCredentialRequest.Builder()
    .addCredentialOption(googleIdOption)
    .build()
  scope.launch {
    try {
      val cred = credentialManager.getCredential(credentialContext, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onUnauthenticated()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.d("Auth", "Silent auto sign-in skipped: ${e::class.java.simpleName}: ${e.message}")
      onUnauthenticated()
    }
  }
}

fun validateWebClientIdError(webClientId: String, isAr: Boolean): String? =
  if (webClientId.isBlank()) {
    if (isAr) "تعذر تهيئة تسجيل الدخول حالياً" else "Sign-in is not configured yet"
  } else {
    null
  }

fun onGoogleSignInClicked(
  context: Context,
  webClientId: String,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
  scope: CoroutineScope,
  onAuthCancelled: () -> Unit = {},
  isAr: Boolean = true,
) {
  validateWebClientIdError(webClientId, isAr)?.let { errorMsg ->
    onAuthError(errorMsg)
    return
  }
  val credentialContext = context.findActivity() ?: context
  val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build()
  val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
  scope.launch {
    try {
      val cred = credentialManager.getCredential(credentialContext, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onAuthError(
          if (isAr) "تعذر إتمام تسجيل الدخول، حاول مرة أخرى" else "Unable to complete sign-in, please try again",
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      Log.w("Auth", "Sign-In flow cancelled or dismissed: ${e.message}", e)
      onAuthCancelled()
    } catch (e: Exception) {
      Log.e("Auth", "Sign-In failed (${e::class.java.simpleName}): ${e.message}", e)
      onAuthError(mapAuthExceptionMessage(e, isAr))
    }
  }
}

fun signOut(
  credentialManager: CredentialManager,
  scope: CoroutineScope,
  onSignOutComplete: () -> Unit = {},
) {
  scope.launch {
    withContext(NonCancellable) {
      try {
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w("Auth", "Failed to clear credential state: ${e.message}")
      } finally {
        Firebase.auth.signOut()
        onSignOutComplete()
      }
    }
  }
}

@Composable
fun HassaAuthScreen(
  appTarget: HassaAppTarget,
  webClientId: String,
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  onAuthSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val credentialContext = remember(context) { context.findActivity() ?: context }
  val scope = rememberCoroutineScope()
  val credentialManager = remember(credentialContext) { CredentialManager.create(credentialContext) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  val colors = LocalHassaColors.current
  val isAr = language == AppLanguage.ARABIC

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(HassaPalette.Navy, HassaPalette.NavySurface, colors.background),
        ),
      )
      .safeDrawingPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 520.dp)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(HassaSpacing.xl),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        HassaStatusBadge(
          text = if (isAr) appTarget.titleAr else appTarget.titleEn,
          tone = BadgeTone.PRIMARY,
        )
        TextButton(onClick = onToggleLanguage) {
          Icon(Icons.Default.Language, contentDescription = null, tint = HassaPalette.PrimaryYellow)
          Spacer(Modifier.width(4.dp))
          Text(
            text = if (isAr) "English" else "العربية",
            color = HassaPalette.White,
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }

      Spacer(Modifier.height(HassaSpacing.lg))

      Image(
        painter = painterResource(id = R.drawable.img_hassa_hero),
        contentDescription = "هسّه.. طلبك ببابك",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxWidth()
          .height(200.dp)
          .clip(RoundedCornerShape(20.dp)),
      )

      Spacer(Modifier.height(HassaSpacing.xl))

      Text(
        text = if (isAr) "هسّه.. طلبك ببابك!" else "HASSA.. Your order at your door!",
        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
        color = HassaPalette.White,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(HassaSpacing.sm))
      Text(
        text = if (isAr) {
          "منصة التوصيل والخدمات الشاملة في محافظة نينوى — القيارة، الجدعة، جنوب الموصل، والقرى المجاورة"
        } else {
          "Comprehensive delivery & services platform across Nineveh Governorate"
        },
        style = MaterialTheme.typography.bodyMedium,
        color = HassaPalette.TextSecondaryDark,
        textAlign = TextAlign.Center,
      )

      Spacer(Modifier.height(HassaSpacing.xl))

      HassaCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = colors.secondaryTextAccessible)
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (isAr) "مرحباً بك في هسّه" else "Welcome to HASSA",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
          )
        }
        Spacer(Modifier.height(HassaSpacing.sm))
        Text(
          text = if (isAr) {
            "اطلب من مطاعم ومتاجر نينوى أو أرسل طلبك الخاص، وتابع وصوله مباشرة إلى باب بيتك."
          } else {
            "Order from Nineveh stores or send custom requests, delivered right to your door."
          },
          style = MaterialTheme.typography.bodySmall,
          color = colors.textSecondary,
        )

        Spacer(Modifier.height(HassaSpacing.lg))

        Button(
          onClick = {
            errorMessage = null
            isLoading = true
            onGoogleSignInClicked(
              context = credentialContext,
              webClientId = webClientId,
              credentialManager = credentialManager,
              onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
              },
              onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
              },
              scope = scope,
              onAuthCancelled = { isLoading = false },
              isAr = isAr,
            )
          },
          enabled = !isLoading,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("google_sign_in_button"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = HassaPalette.PrimaryYellow,
            contentColor = HassaPalette.Navy,
          ),
        ) {
          if (isLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = HassaPalette.Navy,
              strokeWidth = 2.dp,
            )
          } else {
            Icon(Icons.Default.Login, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (isAr) "تسجيل الدخول" else "Sign In",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
          }
        }

        if (!errorMessage.isNullOrBlank()) {
          Spacer(Modifier.height(HassaSpacing.md))
          Surface(
            color = colors.error.copy(alpha = 0.12f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = errorMessage ?: "",
              style = MaterialTheme.typography.bodySmall,
              color = colors.error,
              modifier = Modifier.padding(HassaSpacing.md),
            )
          }
        }

        Spacer(Modifier.height(HassaSpacing.md))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Security, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = if (isAr) "هسّه.. سرعة وأمان في كل طلب" else "HASSA.. Fast & reliable every order",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
          )
        }
      }
    }
  }
}
