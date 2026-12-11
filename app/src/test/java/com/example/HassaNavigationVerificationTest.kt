package com.example

import com.hassa.feature.admin.AdminViewModel
import com.hassa.feature.admin.TimeRangeFilter
import com.hassa.feature.captain.CaptainViewModel
import com.hassa.feature.customer.CustomerViewModel
import com.hassa.feature.merchant.MerchantViewModel
import com.hassa.shared.core.HassaPermission
import com.hassa.shared.core.HassaRbacEngine
import com.hassa.shared.core.HassaRole
import com.hassa.shared.models.AdminMember
import com.hassa.shared.models.ProductItem
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HassaNavigationVerificationTest {

  private fun projectRoot(): File {
    var dir = File(System.getProperty("user.dir") ?: ".")
    if (dir.name == "app") {
      dir = dir.parentFile ?: dir
    }
    return dir
  }

  private fun readFeatureFile(relativePath: String): String {
    val file = File(projectRoot(), relativePath)
    assertTrue("Missing file: $relativePath", file.exists())
    return file.readText()
  }

  @Test
  fun captainMerchantAndAdminRootsDoNotHaveDeadOnRetryOrSignOutOnRetry() {
    val files = listOf(
      "shared/src/main/java/com/hassa/feature/customer/CustomerScreens.kt",
      "shared/src/main/java/com/hassa/feature/captain/CaptainScreens.kt",
      "shared/src/main/java/com/hassa/feature/merchant/MerchantScreens.kt",
      "shared/src/main/java/com/hassa/feature/admin/AdminScreens.kt",
    )
    files.forEach { path ->
      val text = readFeatureFile(path)
      assertFalse("$path must not contain dead onRetry = {}", text.contains("onRetry = {}"))
      assertFalse("$path must not trigger signOut from onRetry", text.contains("onRetry = onSignOut"))
      assertFalse(
        "$path must not trigger switchPortal/signOut from onRetry",
        text.contains("onRetry = onSwitchPortal"),
      )
      assertTrue(
        "$path must preserve selectedTab across config changes with rememberSaveable",
        text.contains("var selectedTab by rememberSaveable"),
      )
    }
  }

  @Test
  fun captainAndMerchantRootsSwitchTabsBeforeOnboardingCheck() {
    val captainText = readFeatureFile("shared/src/main/java/com/hassa/feature/captain/CaptainScreens.kt")
    val captainWhenIdx = captainText.indexOf("when (selectedTab)")
    val captainOnboardingIdx = captainText.indexOf("CaptainOnboardingScreen(")
    assertTrue("CaptainScreens missing when (selectedTab)", captainWhenIdx > 0)
    assertTrue("CaptainScreens missing CaptainOnboardingScreen", captainOnboardingIdx > 0)
    assertTrue(
      "CaptainScreens must dispatch when (selectedTab) before onboarding gate so all 4 tabs stay browsable",
      captainWhenIdx < captainOnboardingIdx,
    )

    val merchantText = readFeatureFile("shared/src/main/java/com/hassa/feature/merchant/MerchantScreens.kt")
    val merchantWhenIdx = merchantText.indexOf("when (selectedTab)")
    val merchantOnboardingIdx = merchantText.indexOf("MerchantOnboardingScreen(")
    assertTrue("MerchantScreens missing when (selectedTab)", merchantWhenIdx > 0)
    assertTrue("MerchantScreens missing MerchantOnboardingScreen", merchantOnboardingIdx > 0)
    assertTrue(
      "MerchantScreens must dispatch when (selectedTab) before onboarding gate so all 4 tabs stay browsable",
      merchantWhenIdx < merchantOnboardingIdx,
    )
  }

  @Test
  fun adminRootPreservesTabNavigationEvenWithoutStaffAccess() {
    val adminText = readFeatureFile("shared/src/main/java/com/hassa/feature/admin/AdminScreens.kt")
    assertTrue(
      "AdminScreens must preserve opsSection across config changes with rememberSaveable",
      adminText.contains("var opsSection by rememberSaveable"),
    )
    val noAccessIdx = adminText.indexOf("if (!hasStaffAccess)")
    assertTrue("AdminScreens missing !hasStaffAccess branch", noAccessIdx > 0)
    val nextWhenIdx = adminText.indexOf("when (selectedTab)", noAccessIdx)
    assertTrue(
      "AdminScreens !hasStaffAccess branch must switch tabs via when (selectedTab) so tabs remain responsive",
      nextWhenIdx in (noAccessIdx + 1)..(noAccessIdx + 80),
    )
    assertTrue(
      "AdminScreens must allow Settings/Account browsing on gov tab when unauthorized",
      adminText.contains("\"gov\" ->"),
    )
  }

  @Test
  fun allFeatureViewModelsExposeRetryMethod() {
    listOf(
      CustomerViewModel::class.java,
      CaptainViewModel::class.java,
      MerchantViewModel::class.java,
      AdminViewModel::class.java,
    ).forEach { vmClass ->
      val hasRetry = vmClass.declaredMethods.any { it.name == "retry" && it.parameterCount == 0 }
      assertTrue("${vmClass.simpleName} must expose public retry()", hasRetry)
    }
  }

  @Test
  fun rbacAccessEvaluationHandlesBootstrapOwnerActiveStaffAndInactiveAccounts() {
    assertTrue(
      HassaRbacEngine.isSuperAdmin(
        member = null,
        email = HassaRbacEngine.BOOTSTRAP_SUPER_ADMIN_EMAIL.uppercase(),
      ),
    )

    val activeOps = AdminMember(
      uid = "ops_1",
      email = "ops@hassa.iq",
      displayName = "مشرف العمليات",
      role = HassaRole.OPERATIONS_MANAGER.name,
      active = true,
    )
    assertTrue(HassaRbacEngine.hasPermission(activeOps, activeOps.email, HassaPermission.MANAGE_ORDERS))
    assertFalse(HassaRbacEngine.hasPermission(activeOps, activeOps.email, HassaPermission.MANAGE_FINANCE))

    val inactiveAdmin = activeOps.copy(role = HassaRole.SUPER_ADMIN.name, active = false)
    assertFalse(HassaRbacEngine.isSuperAdmin(inactiveAdmin, inactiveAdmin.email))
    assertFalse(HassaRbacEngine.hasPermission(inactiveAdmin, inactiveAdmin.email, HassaPermission.MANAGE_ORDERS))

    assertFalse(HassaRbacEngine.isSuperAdmin(null, "random@example.com"))
    assertFalse(HassaRbacEngine.hasPermission(null, "random@example.com", HassaPermission.MANAGE_ORDERS))
  }

  @Test
  fun allFourStandaloneActivitiesWireToTheirRootsCorrectly() {
    val customerAct = readFeatureFile("customer/src/main/java/com/hassa/customer/CustomerMainActivity.kt")
    val captainAct = readFeatureFile("captain/src/main/java/com/hassa/captain/CaptainMainActivity.kt")
    val merchantAct = readFeatureFile("merchant/src/main/java/com/hassa/merchant/MerchantMainActivity.kt")
    val adminAct = readFeatureFile("admin/src/main/java/com/hassa/admin/AdminMainActivity.kt")

    assertTrue(customerAct.contains("CustomerAppRoot("))
    assertTrue(captainAct.contains("CaptainAppRoot("))
    assertTrue(merchantAct.contains("MerchantAppRoot("))
    assertTrue(adminAct.contains("AdminAppRoot("))
    assertTrue("AdminMainActivity must pass currentUserEmail", adminAct.contains("currentUserEmail = email"))
    assertEquals(4, TimeRangeFilter.entries.size)
  }

  @Test
  fun productPhotosAndLaunchSplashAreWiredAcrossEcosystem() {
    val product = ProductItem(name = "كباب عراقي", priceIqd = 12000L, imageUrl = "data:image/jpeg;base64,abc")
    assertEquals("data:image/jpeg;base64,abc", product.toCreateMap()["imageUrl"])

    val merchantText = readFeatureFile("shared/src/main/java/com/hassa/feature/merchant/MerchantScreens.kt")
    assertTrue(merchantText.contains("PickVisualMedia"))
    assertTrue(merchantText.contains("encodeUriToDataUri"))

    val customerText = readFeatureFile("shared/src/main/java/com/hassa/feature/customer/CustomerScreens.kt")
    assertTrue(customerText.contains("HassaAsyncOrDataImage"))
    assertTrue(customerText.contains("encodeUriToDataUri"))

    val bootstrapText = readFeatureFile("shared/src/main/java/com/hassa/shared/authentication/HassaFirebaseBootstrap.kt")
    assertTrue(bootstrapText.contains("HassaLaunchSplashOverlay"))

    val portalText = readFeatureFile("app/src/main/java/com/example/MainActivity.kt")
    assertTrue(portalText.contains("HassaLaunchSplashOverlay"))
  }

  @Test
  fun storeLogoUploadAndCrossAppDisplayAreWired() {
    val store = com.hassa.shared.models.MerchantStore(
      ownerUid = "owner_1",
      ownerName = "أبو زيد",
      storeName = "مطعم دجلة",
      phone = "07711112222",
      address = "القيارة",
      logoUrl = "data:image/jpeg;base64,storelogo",
    )
    assertEquals("data:image/jpeg;base64,storelogo", store.toCreateMap()["logoUrl"])

    val merchantText = readFeatureFile("shared/src/main/java/com/hassa/feature/merchant/MerchantScreens.kt")
    assertTrue(merchantText.contains("pick_store_logo_button"))
    assertTrue(merchantText.contains("updateStoreLogo"))

    val customerText = readFeatureFile("shared/src/main/java/com/hassa/feature/customer/CustomerScreens.kt")
    assertTrue(customerText.contains("store.logoUrl"))
    assertTrue(customerText.contains("merchant.logoUrl"))

    val adminText = readFeatureFile("shared/src/main/java/com/hassa/feature/admin/AdminScreens.kt")
    assertTrue(adminText.contains("store.logoUrl"))
  }
}
