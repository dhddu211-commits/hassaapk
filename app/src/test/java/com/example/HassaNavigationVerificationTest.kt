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

  @Test
  fun unifiedAdaptiveIconsConfiguredAcrossAllFiveModules() {
    val modules = listOf("app", "customer", "captain", "merchant", "admin")
    val densities = listOf("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi")
    val root = projectRoot()
    modules.forEach { mod ->
      val bgXml = File(root, "$mod/src/main/res/drawable/ic_launcher_background.xml")
      assertTrue("$mod missing ic_launcher_background.xml", bgXml.exists())
      assertTrue("$mod background must use #FFC801", bgXml.readText().contains("#FFC801"))

      val fgImg = File(root, "$mod/src/main/res/drawable/img_hassa_icon_fg.png")
      assertTrue("$mod missing img_hassa_icon_fg.png", fgImg.exists())

      densities.forEach { density ->
        assertTrue(
          "$mod missing mipmap-$density/ic_launcher.png",
          File(root, "$mod/src/main/res/mipmap-$density/ic_launcher.png").exists(),
        )
        assertTrue(
          "$mod missing mipmap-$density/ic_launcher_round.png",
          File(root, "$mod/src/main/res/mipmap-$density/ic_launcher_round.png").exists(),
        )
        assertFalse(
          "$mod should not keep conflicting mipmap-$density/ic_launcher.webp",
          File(root, "$mod/src/main/res/mipmap-$density/ic_launcher.webp").exists(),
        )
      }
    }
  }

  @Test
  fun notificationTrackerTriggersAndDeduplicatesAcrossApps() {
    val customerTracker = com.hassa.shared.notifications.HassaNotificationFeedTracker(
      com.hassa.shared.core.HassaAppTarget.CUSTOMER,
      isAr = true,
    )
    val initialOrder = com.hassa.shared.models.HassaOrder(
      id = "ord_101",
      merchantName = "مطعم دجلة",
      status = "CREATED",
    )
    customerTracker.onCustomerStateUpdated(null, listOf(initialOrder), emptyList(), emptyList())
    val afterSeed = customerTracker.notifications.value.size
    assertTrue(afterSeed >= 1)

    val updatedOrder = initialOrder.copy(status = "CAPTAIN_ON_THE_WAY")
    customerTracker.onCustomerStateUpdated(null, listOf(updatedOrder), emptyList(), emptyList())
    assertTrue(
      customerTracker.notifications.value.any { it.id == "cust_order_ord_101_CAPTAIN_ON_THE_WAY" },
    )
    val countAfterUpdate = customerTracker.notifications.value.size
    customerTracker.onCustomerStateUpdated(null, listOf(updatedOrder), emptyList(), emptyList())
    assertEquals(countAfterUpdate, customerTracker.notifications.value.size)

    val captainTracker = com.hassa.shared.notifications.HassaNotificationFeedTracker(
      com.hassa.shared.core.HassaAppTarget.CAPTAIN,
      isAr = true,
    )
    captainTracker.onCaptainStateUpdated(null, null, emptyList(), emptyList(), emptyList())
    val dispatchOrder = com.hassa.shared.models.HassaOrder(
      id = "ord_dispatch_1",
      merchantName = "أسواق نينوى",
      zoneId = "qayyarah",
      captainEarningIqd = 3000L,
      dispatchOpen = true,
    )
    captainTracker.onCaptainStateUpdated(null, null, listOf(dispatchOrder), emptyList(), emptyList())
    assertTrue(captainTracker.notifications.value.any { it.id == "cap_dispatch_ord_dispatch_1" })

    listOf(
      "shared/src/main/java/com/hassa/feature/customer/CustomerScreens.kt",
      "shared/src/main/java/com/hassa/feature/captain/CaptainScreens.kt",
      "shared/src/main/java/com/hassa/feature/merchant/MerchantScreens.kt",
      "shared/src/main/java/com/hassa/feature/admin/AdminScreens.kt",
    ).forEach { path ->
      val txt = readFeatureFile(path)
      assertTrue("$path missing HassaNotificationBellButton", txt.contains("HassaNotificationBellButton"))
      assertTrue("$path missing HassaNotificationCenterSheet", txt.contains("HassaNotificationCenterSheet"))
    }
  }

  @Test
  fun liveGoogleMapsAndCustomerAutoLocationAreWiredEndToEnd() {
    val order = com.hassa.shared.models.HassaOrder(
      customerUid = "cust_1",
      customerName = "أحمد",
      merchantId = "mer_1",
      merchantName = "مطعم القيارة",
      merchantOwnerUid = "own_1",
      deliveryAddress = "القيارة",
      customerLat = 35.8012,
      customerLng = 43.2945,
      itemsSummary = "كباب × 2",
      subtotalIqd = 16000L,
      totalIqd = 18500L,
    )
    val createMap = order.toCreateMap()
    assertEquals(35.8012, createMap["customerLat"])
    assertEquals(43.2945, createMap["customerLng"])

    val qCoords = com.hassa.shared.utilities.HassaLocationHelper.zoneCenterCoordinates("qayyarah")
    assertEquals(
      com.hassa.shared.core.NinevehZone.QAYYARAH,
      com.hassa.shared.utilities.HassaLocationHelper.nearestNinevehZone(qCoords.first, qCoords.second),
    )
    val dist = com.hassa.shared.utilities.HassaLocationHelper.distanceKm(35.8005, 43.2930, 35.8105, 43.3030)
    assertTrue("Expected distance ~1.4 km, got $dist", dist in 0.8..2.2)

    val customerText = readFeatureFile("shared/src/main/java/com/hassa/feature/customer/CustomerScreens.kt")
    assertTrue(customerText.contains("HassaLiveDeliveryMapCard"))
    assertTrue(customerText.contains("detectCustomerLocation"))

    val captainText = readFeatureFile("shared/src/main/java/com/hassa/feature/captain/CaptainScreens.kt")
    assertTrue(captainText.contains("HassaLiveDeliveryMapCard"))
    assertTrue(captainText.contains("observeLocationUpdates"))
  }

  @Test
  fun merchantMonthlySubscriptionAndMasterCardGateAreWiredAcrossApps() {
    assertEquals("9227751154", com.hassa.shared.core.HassaSubscriptionConfig.MASTERCARD_NUMBER)
    assertEquals("ALI HASAN ABD", com.hassa.shared.core.HassaSubscriptionConfig.MASTERCARD_HOLDER)
    assertEquals(10_000L, com.hassa.shared.core.HassaSubscriptionConfig.MONTHLY_FEE_IQD)
    assertEquals(30L, com.hassa.shared.core.HassaSubscriptionConfig.CYCLE_DAYS)

    val merchantText = readFeatureFile("shared/src/main/java/com/hassa/feature/merchant/MerchantScreens.kt")
    assertTrue(merchantText.contains("MasterCardPaymentCard"))
    assertTrue(merchantText.contains("registerStoreWithSubscription"))
    assertTrue(merchantText.contains("onboarding_transfer_ref_input"))
    assertTrue(merchantText.contains("renew_subscription_button"))

    val adminText = readFeatureFile("shared/src/main/java/com/hassa/feature/admin/AdminScreens.kt")
    assertTrue(adminText.contains("\"subscriptions\""))
    assertTrue(adminText.contains("reviewMerchantSubscription"))
    assertTrue(adminText.contains("HassaSubscriptionConfig.MASTERCARD_NUMBER"))

    val notifEngineText = readFeatureFile("shared/src/main/java/com/hassa/shared/notifications/HassaNotificationEngine.kt")
    assertTrue(notifEngineText.contains("0xFFFFC801"))
    assertTrue(notifEngineText.contains("MerchantSubscriptionPayment"))

    val merchantTracker = com.hassa.shared.notifications.HassaNotificationFeedTracker(
      com.hassa.shared.core.HassaAppTarget.MERCHANT,
      isAr = true,
    )
    merchantTracker.onMerchantStateUpdated(
      context = null,
      stores = listOf(
        com.hassa.shared.models.MerchantStore(
          id = "m_sub_test",
          storeName = "مطعم نينوى",
          subscriptionStatus = "UNPAID",
        ),
      ),
      orders = emptyList(),
      settlements = emptyList(),
      subscriptions = emptyList(),
    )
    assertTrue(
      merchantTracker.notifications.value.any { it.id == "mer_sub_due_m_sub_test_UNPAID" },
    )
  }

  @Test
  fun twoWaySubscriptionVerificationAndZoomableReceiptsAreWiredAcrossMerchantAndAdmin() {
    val merchantText = readFeatureFile("shared/src/main/java/com/hassa/feature/merchant/MerchantScreens.kt")
    assertTrue(merchantText.contains("HassaZoomableImageDialog"))
    assertTrue(merchantText.contains("HassaVerificationStepsCard"))
    assertTrue(merchantText.contains("HassaMerchantCodeConfirmSection"))
    assertTrue(merchantText.contains("confirmActivationCode"))
    assertTrue(merchantText.contains("subscriptionConfirmationCode"))
    assertTrue(merchantText.contains("adminReceiptImageUrl"))

    val adminText = readFeatureFile("shared/src/main/java/com/hassa/feature/admin/AdminScreens.kt")
    assertTrue(adminText.contains("HassaZoomableImageDialog"))
    assertTrue(adminText.contains("ConfirmMerchantSubscriptionDialog"))
    assertTrue(adminText.contains("SuspendMerchantDialog"))
    assertTrue(adminText.contains("subscriptionConfirmationCode"))
    assertTrue(adminText.contains("adminReceiptImageUrl"))
    assertTrue(adminText.contains("subscriptionConfirmedByMerchant"))

    val componentsText = readFeatureFile("shared/src/main/java/com/hassa/shared/designsystem/HassaVerificationComponents.kt")
    assertTrue(componentsText.contains("verify_activation_code_button"))
    assertTrue(componentsText.contains("close_zoom_image_button"))
  }

  @Test
  fun manualCardTransferAndCustomerReceiptUploadAreWiredAcrossAllApps() {
    assertEquals("fiprely@gmail.com", com.hassa.shared.core.HassaRbacEngine.BOOTSTRAP_SUPER_ADMIN_EMAIL)

    val customerText = readFeatureFile("shared/src/main/java/com/hassa/feature/customer/CustomerScreens.kt")
    assertTrue(customerText.contains("CustomerStoreActivationSheet"))
    assertTrue(customerText.contains("open_customer_store_activation_button"))
    assertTrue(customerText.contains("checkout_cod_only_card"))
    assertFalse(customerText.contains("checkout_pick_receipt_button"))

    val merchantText = readFeatureFile("shared/src/main/java/com/hassa/feature/merchant/MerchantScreens.kt")
    assertTrue(merchantText.contains("pick_onboarding_receipt_button"))
    assertTrue(merchantText.contains("pick_renewal_receipt_button"))
    assertTrue(merchantText.contains("HassaMasterCardTransferCard"))

    val captainText = readFeatureFile("shared/src/main/java/com/hassa/feature/captain/CaptainScreens.kt")
    assertTrue(captainText.contains("payment.isManualTransfer()"))

    val adminText = readFeatureFile("shared/src/main/java/com/hassa/feature/admin/AdminScreens.kt")
    assertTrue(adminText.contains("confirmOrderManualPayment"))
    assertTrue(adminText.contains("delete_sub_\${sub.id}"))
    assertTrue(adminText.contains("clear_reviewed_subscriptions_button"))
    assertTrue(adminText.contains("delete_merchant_\${store.id}"))

    val superAdminText = readFeatureFile("shared/src/main/java/com/hassa/feature/admin/SuperAdminComponents.kt")
    assertTrue(superAdminText.contains("confirm_order_manual_payment_button"))
    assertTrue(superAdminText.contains("paymentReceiptUrl"))
  }
}
