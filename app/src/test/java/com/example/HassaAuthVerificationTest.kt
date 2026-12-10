package com.example

import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.hassa.shared.authentication.mapAuthExceptionMessage
import com.hassa.shared.authentication.validateWebClientIdError
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HassaAuthVerificationTest {

  private fun projectRoot(): File {
    var dir = File(System.getProperty("user.dir") ?: ".")
    if (dir.name == "app") {
      dir = dir.parentFile ?: dir
    }
    return dir
  }

  private fun extractClientBlock(jsonText: String, packageName: String): String {
    val needle = "\"package_name\": \"$packageName\""
    val pkgIndex = jsonText.indexOf(needle)
    assertTrue("Missing package $packageName in google-services.json", pkgIndex >= 0)
    val clientStart = jsonText.lastIndexOf("\"client_info\"", pkgIndex)
    assertTrue("Missing client_info block for $packageName", clientStart >= 0)
    val nextClient = jsonText.indexOf("\"client_info\"", pkgIndex + needle.length)
    return if (nextClient > pkgIndex) {
      jsonText.substring(clientStart, nextClient)
    } else {
      jsonText.substring(clientStart)
    }
  }

  @Test
  fun allFiveAppsHaveMatchingPackageAppIdWebClientAndDebugSha1InGoogleServices() {
    val root = projectRoot()
    val expectedSha1 = "60449b9f6c5774700c709aca842a6f2172823047"
    val expectedWebClientId = "86834033815-l1dmk0ah74t1dm1csiqeaep72pqrfe1v.apps.googleusercontent.com"

    val appSpecs = mapOf(
      "app" to Pair("com.aistudio.hassa.nqyrak", "1:86834033815:android:b62cf66801eeef50ed65d2"),
      "customer" to Pair("com.hassa.customer", "1:86834033815:android:35e20376f63fab16ed65d2"),
      "captain" to Pair("com.hassa.captain", "1:86834033815:android:20f4b8e3890ea58ded65d2"),
      "merchant" to Pair("com.hassa.merchant", "1:86834033815:android:f460e2d3c895c22eed65d2"),
      "admin" to Pair("com.hassa.admin", "1:86834033815:android:ef61187388a122faed65d2"),
    )

    appSpecs.forEach { (moduleName, pair) ->
      val (packageName, expectedAppId) = pair
      val gsFile = File(root, "$moduleName/google-services.json")
      assertTrue("Missing $moduleName/google-services.json", gsFile.exists())
      val gsText = gsFile.readText()
      val clientBlock = extractClientBlock(gsText, packageName)

      assertTrue(
        "$moduleName mobilesdk_app_id mismatch",
        clientBlock.contains("\"mobilesdk_app_id\": \"$expectedAppId\""),
      )
      assertTrue(
        "$moduleName missing Android SHA-1 certificate_hash",
        clientBlock.contains("\"certificate_hash\": \"$expectedSha1\""),
      )
      assertTrue(
        "$moduleName missing shared Web Client ID",
        clientBlock.contains("\"client_id\": \"$expectedWebClientId\""),
      )
      assertTrue(
        "$moduleName missing client_type 1",
        clientBlock.contains("\"client_type\": 1"),
      )
      assertTrue(
        "$moduleName missing client_type 3",
        clientBlock.contains("\"client_type\": 3"),
      )
    }
  }

  @Test
  fun standaloneModulesApplyGoogleServicesPluginAndAvoidDuplicateWebClientIdResource() {
    val root = projectRoot()
    val standaloneSpecs = mapOf(
      "customer" to "1:86834033815:android:35e20376f63fab16ed65d2",
      "captain" to "1:86834033815:android:20f4b8e3890ea58ded65d2",
      "merchant" to "1:86834033815:android:f460e2d3c895c22eed65d2",
      "admin" to "1:86834033815:android:ef61187388a122faed65d2",
    )

    standaloneSpecs.forEach { (moduleName, expectedAppId) ->
      val gradleText = File(root, "$moduleName/build.gradle.kts").readText()
      assertTrue(
        "$moduleName/build.gradle.kts must apply google.services plugin",
        gradleText.contains("alias(libs.plugins.google.services)"),
      )

      val configXml = File(root, "$moduleName/src/main/res/values/firebase_config.xml").readText()
      assertTrue(
        "$moduleName/firebase_config.xml must use its registered app_id",
        configXml.contains(expectedAppId),
      )
      assertFalse(
        "$moduleName/firebase_config.xml must not manually define default_web_client_id",
        configXml.contains("default_web_client_id"),
      )
    }
  }

  @Test
  fun kotlinSourcesDoNotUseProhibitedAuthOrHardcodedClientIds() {
    val root = projectRoot()
    val modules = listOf("app", "shared", "customer", "captain", "merchant", "admin")
    modules.forEach { moduleName ->
      val srcDir = File(root, "$moduleName/src/main")
      if (!srcDir.exists()) return@forEach
      srcDir.walkTopDown()
        .filter { it.isFile && it.extension == "kt" }
        .forEach { ktFile ->
          val content = ktFile.readText()
          assertFalse("Forbidden signInAnonymously in ${ktFile.path}", content.contains("signInAnonymously"))
          assertFalse("Forbidden email/password auth in ${ktFile.path}", content.contains("signInWithEmailAndPassword"))
          assertFalse("Hardcoded Web Client ID in ${ktFile.path}", content.contains(".apps.googleusercontent.com"))
        }
    }
  }

  @Test
  fun authExceptionMapperProducesNonTechnicalArabicAndEnglishMessages() {
    val cases = listOf(
      NoCredentialException("none"),
      GetCredentialProviderConfigurationException("missing provider"),
      GetCredentialUnsupportedException("unsupported"),
      GoogleIdTokenParsingException(IllegalArgumentException("bad token")),
      IllegalStateException("unknown"),
    )
    val jargon = listOf("firebase", "oauth", "sha-1", "credentialmanager", "play services")

    cases.forEach { ex ->
      val ar = mapAuthExceptionMessage(ex, isAr = true)
      val en = mapAuthExceptionMessage(ex, isAr = false)
      assertTrue("Arabic message should not be blank for ${ex::class.simpleName}", ar.isNotBlank())
      assertTrue("English message should not be blank for ${ex::class.simpleName}", en.isNotBlank())
      jargon.forEach { term ->
        assertFalse("Technical term '$term' leaked in Arabic message: $ar", ar.lowercase().contains(term))
        assertFalse("Technical term '$term' leaked in English message: $en", en.lowercase().contains(term))
      }
    }
  }

  @Test
  fun blankWebClientIdReturnsImmediateConfigErrorWithoutCrash() {
    val blankAr = validateWebClientIdError("   ", isAr = true)
    assertNotNull(blankAr)
    assertEquals("تعذر تهيئة تسجيل الدخول حالياً", blankAr)

    val blankEn = validateWebClientIdError("", isAr = false)
    assertNotNull(blankEn)
    assertEquals("Sign-in is not configured yet", blankEn)

    val valid = validateWebClientIdError("86834033815-l1dmk0ah74t1dm1csiqeaep72pqrfe1v.apps.googleusercontent.com", isAr = true)
    assertNull(valid)
  }
}
