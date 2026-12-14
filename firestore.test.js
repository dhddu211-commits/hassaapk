const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_customer_1";
const BOB_UID = "bob_customer_2";
const MERCHANT_UID = "merchant_owner_1";
const CAPTAIN_UID = "captain_driver_1";
const SUPER_ADMIN_UID = "super_admin_1";
const OPS_ADMIN_UID = "ops_manager_1";
const SUPER_ADMIN_EMAIL = "fiprely@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTs = (ms = 5000) => new Date(Date.now() - ms);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any HASSA collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").get());
  await assertFails(unauth.collection("merchants").where("approvalStatus", "==", "APPROVED").get());
  await assertFails(unauth.collection("orders").where("customerUid", "==", ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauth",
      role: "CUSTOMER",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
});

test("Email spoofing test: unverified Super Admin email is rejected", async () => {
  const spoofedDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofedDb.collection("admins").doc(SUPER_ADMIN_UID).set({
      uid: SUPER_ADMIN_UID,
      email: SUPER_ADMIN_EMAIL,
      displayName: "Spoofed",
      role: "SUPER_ADMIN",
      active: true,
      createdByUid: SUPER_ADMIN_UID,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  await assertFails(
    spoofedDb.collection("platform_config").doc("global").set({
      serviceEnabled: true,
      defaultCommissionPercent: 12.0,
      captainSharePercent: 80.0,
      updatedByUid: SUPER_ADMIN_UID,
      updatedAt: pastTs(),
    })
  );
});

test("Super Admin lifecycle, RBAC staff creation, and privilege escalation prevention", async () => {
  const superAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Verified Super Admin initializes own SUPER_ADMIN document
  await assertSucceeds(
    superAdminDb.collection("admins").doc(SUPER_ADMIN_UID).set({
      uid: SUPER_ADMIN_UID,
      email: SUPER_ADMIN_EMAIL,
      displayName: "HASSA Super Admin",
      role: "SUPER_ADMIN",
      allowedZones: ["qayyarah", "jadaa", "south_mosul"],
      permissions: ["ALL"],
      active: true,
      mfaVerified: true,
      createdByUid: SUPER_ADMIN_UID,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Super Admin creates an Operations Manager
  await assertSucceeds(
    superAdminDb.collection("admins").doc(OPS_ADMIN_UID).set({
      uid: OPS_ADMIN_UID,
      email: "ops@hassa.iq",
      displayName: "Ops Manager",
      role: "OPERATIONS_MANAGER",
      allowedZones: ["qayyarah"],
      permissions: ["MANAGE_ORDERS", "MANAGE_ZONES"],
      active: true,
      mfaVerified: false,
      createdByUid: SUPER_ADMIN_UID,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Operations Manager CANNOT promote themselves to SUPER_ADMIN or create another admin
  const opsDb = testEnv.authenticatedContext(OPS_ADMIN_UID, {
    email: "ops@hassa.iq",
    email_verified: true,
  }).firestore();

  await assertFails(
    opsDb.collection("admins").doc(OPS_ADMIN_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: pastTs(1000),
    })
  );

  await assertFails(
    opsDb.collection("admins").doc("rogue_admin").set({
      uid: "rogue_admin",
      email: "rogue@hassa.iq",
      displayName: "Rogue",
      role: "ADMIN",
      active: true,
      createdByUid: OPS_ADMIN_UID,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Super Admin writes immutable audit log; updates/deletes are forbidden
  await assertSucceeds(
    superAdminDb.collection("audit_logs").doc("log_1").set({
      actorUid: SUPER_ADMIN_UID,
      actorEmail: SUPER_ADMIN_EMAIL,
      actorRole: "SUPER_ADMIN",
      action: "CREATE_STAFF",
      targetCollection: "admins",
      targetId: OPS_ADMIN_UID,
      afterSummary: "Role=OPERATIONS_MANAGER",
      result: "SUCCESS",
      createdAt: pastTs(),
    })
  );

  await assertFails(
    superAdminDb.collection("audit_logs").doc("log_1").update({ result: "TAMPERED" })
  );
  await assertFails(
    superAdminDb.collection("audit_logs").doc("log_1").delete()
  );
});

test("User profile, address isolation, and shadow-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "علي نينوى",
      phone: "07701234567",
      defaultZoneId: "qayyarah",
      preferredLanguage: "ar",
      role: "CUSTOMER",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Reject Ghost / @DocumentId "id" key on create
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      userId: ALICE_UID,
      displayName: "Bad",
      role: "CUSTOMER",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: pastTs(1000) })
  );

  // Subcollection addresses
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("addresses").doc("addr_1").set({
      userId: ALICE_UID,
      label: "البيت",
      zoneId: "qayyarah",
      areaName: "القيارة - الحي العصري",
      streetDetails: "قرب الجامع الكبير",
      defaultAddress: true,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("addresses").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("addresses").get()
  );
});

test("Merchant Parent Gate, Product creation, Order lifecycle & Terminal State Lock", async () => {
  const merchantDb = testEnv.authenticatedContext(MERCHANT_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const captainDb = testEnv.authenticatedContext(CAPTAIN_UID).firestore();
  const superAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Merchant creates store (PENDING & locked until monthly subscription is verified)
  await assertSucceeds(
    merchantDb.collection("merchants").doc("merch_1").set({
      ownerUid: MERCHANT_UID,
      ownerName: "أبو زيد",
      storeName: "مطعم دجلة",
      categoryId: "restaurants",
      zoneId: "qayyarah",
      address: "الشارع العام - القيارة",
      phone: "07711112222",
      openNow: false,
      approvalStatus: "PENDING",
      subscriptionStatus: "UNPAID",
      subscriptionFeeIqd: 10000,
      subscriptionExpiresAtMs: 0,
      subscriptionPaidMonths: 0,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Merchant CANNOT self-approve
  await assertFails(
    merchantDb.collection("merchants").doc("merch_1").update({
      approvalStatus: "APPROVED",
      updatedAt: pastTs(1000),
    })
  );

  // Super Admin approves merchant
  await assertSucceeds(
    superAdminDb.collection("merchants").doc("merch_1").update({
      approvalStatus: "APPROVED",
      updatedAt: pastTs(1000),
    })
  );

  // Merchant adds product; Customer CANNOT add product under merchant
  await assertSucceeds(
    merchantDb.collection("merchants").doc("merch_1").collection("products").doc("prod_1").set({
      merchantId: "merch_1",
      ownerUid: MERCHANT_UID,
      name: "كباب عراقي",
      priceIqd: 12000,
      categoryId: "restaurants",
      stockQty: 50,
      available: true,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  await assertFails(
    aliceDb.collection("merchants").doc("merch_1").collection("products").doc("prod_hack").set({
      merchantId: "merch_1",
      ownerUid: ALICE_UID,
      name: "Hack",
      priceIqd: 100,
      categoryId: "restaurants",
      stockQty: 1,
      available: true,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Customer creates order with automatic GPS coordinates
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").set({
      customerUid: ALICE_UID,
      customerName: "علي نينوى",
      merchantId: "merch_1",
      merchantName: "مطعم دجلة",
      merchantOwnerUid: MERCHANT_UID,
      zoneId: "qayyarah",
      deliveryAddress: "القيارة - الحي العصري",
      customerLat: 35.8012,
      customerLng: 43.2914,
      paymentMethod: "CASH_ON_DELIVERY",
      itemsSummary: "كباب عراقي × 2",
      itemCount: 2,
      subtotalIqd: 24000,
      deliveryFeeIqd: 3000,
      totalIqd: 27000,
      dispatchOpen: false,
      status: "CREATED",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Unfiltered list on orders fails for customer; filtered succeeds
  await assertFails(aliceDb.collection("orders").get());
  await assertSucceeds(aliceDb.collection("orders").where("customerUid", "==", ALICE_UID).get());

  // Merchant accepts & opens dispatch
  await assertSucceeds(
    merchantDb.collection("orders").doc("ord_1").update({
      status: "MERCHANT_PREPARING",
      dispatchOpen: true,
      updatedAt: pastTs(1000),
    })
  );

  // Customer cannot spoof captain coordinates
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      captainLat: 35.805,
      captainLng: 43.295,
      updatedAt: pastTs(950),
    })
  );

  // Captain claims open dispatch order, publishes live tracking coordinates, then marks DELIVERED
  await assertSucceeds(
    captainDb.collection("orders").doc("ord_1").update({
      captainUid: CAPTAIN_UID,
      status: "CAPTAIN_ASSIGNED",
      dispatchOpen: false,
      captainLat: 35.798,
      captainLng: 43.289,
      captainLocationUpdatedAt: pastTs(850),
      updatedAt: pastTs(800),
    })
  );
  await assertSucceeds(
    captainDb.collection("orders").doc("ord_1").update({
      status: "CAPTAIN_ON_THE_WAY",
      captainLat: 35.7995,
      captainLng: 43.2902,
      captainLocationUpdatedAt: pastTs(650),
      updatedAt: pastTs(600),
    })
  );
  await assertSucceeds(
    captainDb.collection("orders").doc("ord_1").update({
      status: "DELIVERED",
      updatedAt: pastTs(500),
    })
  );

  // Terminal state lock: neither captain nor customer can revert status or continue location tracking after DELIVERED
  await assertFails(
    captainDb.collection("orders").doc("ord_1").update({
      captainLat: 35.801,
      captainLng: 43.291,
      updatedAt: pastTs(300),
    })
  );
  await assertFails(
    captainDb.collection("orders").doc("ord_1").update({
      status: "CANCELLED",
      updatedAt: pastTs(200),
    })
  );
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "CANCELLED",
      updatedAt: pastTs(200),
    })
  );

  // Customer CAN add rating after DELIVERED
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      rating: 5,
      reviewText: "سريع ومرتب",
      updatedAt: pastTs(100),
    })
  );
});

test("Captain GPS consent rule: cannot update lat/lng while offline", async () => {
  const captainDb = testEnv.authenticatedContext(CAPTAIN_UID).firestore();
  await assertSucceeds(
    captainDb.collection("captains").doc(CAPTAIN_UID).set({
      uid: CAPTAIN_UID,
      fullName: "كابتن حسن",
      phone: "07709998888",
      zoneId: "qayyarah",
      vehicleType: "MOTORCYCLE",
      vehiclePlate: "نينوى 12345",
      maxWeightKg: 25,
      maxVolumeLabel: "صندوق توصيل متوسط",
      vehicleApproved: false,
      approvalStatus: "PENDING",
      available: false,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Cannot send GPS while available == false
  await assertFails(
    captainDb.collection("captains").doc(CAPTAIN_UID).update({
      lat: 35.798,
      lng: 43.293,
      updatedAt: pastTs(500),
    })
  );

  // Going available allows consented GPS update
  await assertSucceeds(
    captainDb.collection("captains").doc(CAPTAIN_UID).update({
      available: true,
      lat: 35.798,
      lng: 43.293,
      updatedAt: pastTs(200),
    })
  );
});

test("Product imageUrl upload/update, CustomRequest photoUrl limits, and Customer early cancellation", async () => {
  const merchantDb = testEnv.authenticatedContext(MERCHANT_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const superAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    merchantDb.collection("merchants").doc("merch_img").set({
      ownerUid: MERCHANT_UID,
      ownerName: "أبو علي",
      storeName: "سوق القيارة",
      categoryId: "grocery",
      zoneId: "qayyarah",
      address: "القيارة - المركز",
      phone: "07700001111",
      openNow: false,
      approvalStatus: "PENDING",
      subscriptionStatus: "UNPAID",
      subscriptionFeeIqd: 10000,
      subscriptionExpiresAtMs: 0,
      subscriptionPaidMonths: 0,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    superAdminDb.collection("merchants").doc("merch_img").update({
      approvalStatus: "APPROVED",
      updatedAt: pastTs(1000),
    })
  );

  const validImgUri = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/";
  const oversizedUri = "data:image/jpeg;base64," + "A".repeat(120005);

  // Merchant updates store logoUrl (allowed) and rejects oversized logoUrl
  await assertSucceeds(
    merchantDb.collection("merchants").doc("merch_img").update({
      logoUrl: validImgUri,
      updatedAt: pastTs(700),
    })
  );
  await assertFails(
    merchantDb.collection("merchants").doc("merch_img").update({
      logoUrl: oversizedUri,
      updatedAt: pastTs(650),
    })
  );

  await assertSucceeds(
    merchantDb.collection("merchants").doc("merch_img").collection("products").doc("p_img").set({
      merchantId: "merch_img",
      ownerUid: MERCHANT_UID,
      name: "عسل طبيعي",
      priceIqd: 18000,
      categoryId: "grocery",
      imageUrl: validImgUri,
      stockQty: 12,
      available: true,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  await assertSucceeds(
    merchantDb.collection("merchants").doc("merch_img").collection("products").doc("p_img").update({
      imageUrl: validImgUri + "updated",
      updatedAt: pastTs(500),
    })
  );

  await assertFails(
    merchantDb.collection("merchants").doc("merch_img").collection("products").doc("p_too_big").set({
      merchantId: "merch_img",
      ownerUid: MERCHANT_UID,
      name: "صورة كبيرة",
      priceIqd: 5000,
      categoryId: "grocery",
      imageUrl: oversizedUri,
      stockQty: 5,
      available: true,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_cancel").set({
      customerUid: ALICE_UID,
      customerName: "علي نينوى",
      merchantId: "merch_img",
      merchantName: "سوق القيارة",
      merchantOwnerUid: MERCHANT_UID,
      zoneId: "qayyarah",
      deliveryAddress: "القيارة - قرب الجسر",
      paymentMethod: "CASH_ON_DELIVERY",
      itemsSummary: "عسل طبيعي × 1",
      itemCount: 1,
      subtotalIqd: 18000,
      deliveryFeeIqd: 2500,
      totalIqd: 20500,
      dispatchOpen: false,
      status: "CREATED",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_cancel").update({
      status: "CANCELLED",
      dispatchOpen: false,
      updatedAt: pastTs(300),
    })
  );

  await assertSucceeds(
    aliceDb.collection("custom_requests").doc("creq_1").set({
      customerUid: ALICE_UID,
      customerName: "علي نينوى",
      description: "فلتر سيارة أصلي",
      photoUrl: validImgUri,
      pickupZoneId: "qayyarah",
      dropoffAddress: "القيارة - الحي العصري",
      quantity: 1,
      status: "SUBMITTED",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  await assertFails(
    aliceDb.collection("custom_requests").doc("creq_big").set({
      customerUid: ALICE_UID,
      customerName: "علي نينوى",
      description: "طلب بصورة تتجاوز الحد",
      photoUrl: oversizedUri,
      pickupZoneId: "qayyarah",
      dropoffAddress: "القيارة",
      quantity: 1,
      status: "SUBMITTED",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
});

test("Merchant mandatory monthly subscription (10,000 IQD on MasterCard 9227751154) & store opening lock", async () => {
  const merchantDb = testEnv.authenticatedContext(MERCHANT_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const superAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Merchant CANNOT bypass payment on store creation with openNow=true or ACTIVE subscription
  await assertFails(
    merchantDb.collection("merchants").doc("merch_bypass").set({
      ownerUid: MERCHANT_UID,
      ownerName: "تاجر متجاوز",
      storeName: "متجر بدون دفع",
      categoryId: "restaurants",
      zoneId: "qayyarah",
      address: "القيارة",
      phone: "07701230000",
      openNow: true,
      approvalStatus: "PENDING",
      subscriptionStatus: "ACTIVE",
      subscriptionFeeIqd: 10000,
      subscriptionExpiresAtMs: Date.now() + 2592000000,
      subscriptionPaidMonths: 1,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Merchant registers store properly (locked, PENDING_VERIFICATION) + submits 10,000 IQD payment
  await assertSucceeds(
    merchantDb.collection("merchants").doc("merch_sub_1").set({
      ownerUid: MERCHANT_UID,
      ownerName: "أبو كرم",
      storeName: "أفران القيارة",
      categoryId: "restaurants",
      zoneId: "qayyarah",
      address: "القيارة - الشارع العام",
      phone: "07719990000",
      openNow: false,
      approvalStatus: "PENDING",
      subscriptionStatus: "PENDING_VERIFICATION",
      subscriptionFeeIqd: 10000,
      subscriptionExpiresAtMs: 0,
      subscriptionPaidMonths: 0,
      subscriptionLastRef: "MC-778899",
      subscriptionRequestCode: "PAY-112233",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  await assertSucceeds(
    merchantDb.collection("merchant_subscriptions").doc("pay_1").set({
      merchantId: "merch_sub_1",
      ownerUid: MERCHANT_UID,
      storeName: "أفران القيارة",
      ownerName: "أبو كرم",
      amountIqd: 10000,
      targetCardNumber: "9227751154",
      targetCardHolder: "ALI HASAN ABD",
      senderName: "أبو كرم",
      transferReference: "MC-778899",
      paymentCode: "PAY-112233",
      billingMonthLabel: "2026-12",
      status: "PENDING_VERIFICATION",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Reject wrong fee or wrong MasterCard target
  await assertFails(
    merchantDb.collection("merchant_subscriptions").doc("pay_bad_amt").set({
      merchantId: "merch_sub_1",
      ownerUid: MERCHANT_UID,
      storeName: "أفران القيارة",
      ownerName: "أبو كرم",
      amountIqd: 5000,
      targetCardNumber: "9227751154",
      targetCardHolder: "ALI HASAN ABD",
      transferReference: "MC-1234",
      status: "PENDING_VERIFICATION",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  await assertFails(
    merchantDb.collection("merchant_subscriptions").doc("pay_bad_card").set({
      merchantId: "merch_sub_1",
      ownerUid: MERCHANT_UID,
      storeName: "أفران القيارة",
      ownerName: "أبو كرم",
      amountIqd: 10000,
      targetCardNumber: "1111222233",
      targetCardHolder: "ALI HASAN ABD",
      transferReference: "MC-1234",
      status: "PENDING_VERIFICATION",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Merchant CANNOT self-approve payment, forge admin confirmation code/receipt, confirm code before issuance, or flip openNow=true
  await assertFails(
    merchantDb.collection("merchant_subscriptions").doc("pay_1").update({
      status: "APPROVED",
      updatedAt: pastTs(900),
    })
  );
  await assertFails(
    merchantDb.collection("merchants").doc("merch_sub_1").update({
      subscriptionStatus: "ACTIVE",
      updatedAt: pastTs(900),
    })
  );
  await assertFails(
    merchantDb.collection("merchants").doc("merch_sub_1").update({
      subscriptionConfirmationCode: "HSA-999999",
      updatedAt: pastTs(900),
    })
  );
  await assertFails(
    merchantDb.collection("merchants").doc("merch_sub_1").update({
      subscriptionAdminReceiptUrl: "data:image/jpeg;base64,forged",
      updatedAt: pastTs(900),
    })
  );
  await assertFails(
    merchantDb.collection("merchants").doc("merch_sub_1").update({
      subscriptionConfirmedByMerchant: true,
      updatedAt: pastTs(900),
    })
  );
  await assertFails(
    merchantDb.collection("merchants").doc("merch_sub_1").update({
      openNow: true,
      updatedAt: pastTs(900),
    })
  );

  // Other customer cannot read merchant_subscriptions
  await assertFails(aliceDb.collection("merchant_subscriptions").doc("pay_1").get());

  // Pending subscription CANNOT be deleted before review (not even by Super Admin)
  await assertFails(
    superAdminDb.collection("merchant_subscriptions").doc("pay_1").delete()
  );
  await assertFails(
    merchantDb.collection("merchant_subscriptions").doc("pay_1").delete()
  );

  // Admin CANNOT approve payment without a valid confirmationCode (>= 4 chars)
  await assertFails(
    superAdminDb.collection("merchant_subscriptions").doc("pay_1").update({
      status: "APPROVED",
      confirmationCode: "",
      adminNote: "محاولة بدون رمز",
      reviewedByUid: SUPER_ADMIN_UID,
      updatedAt: pastTs(750),
    })
  );

  // Super Admin verifies transfer with confirmationCode + admin receipt image and activates store for 30 days
  const thirtyDaysLater = Date.now() + 30 * 24 * 60 * 60 * 1000;
  const verifiedAt = Date.now();
  await assertSucceeds(
    superAdminDb.collection("merchant_subscriptions").doc("pay_1").update({
      status: "APPROVED",
      confirmationCode: "HSA-998877",
      adminReceiptImageUrl: "data:image/jpeg;base64,adminproof",
      adminNote: "تم التحقق من وصل 10,000 د.ع",
      reviewedByUid: SUPER_ADMIN_UID,
      reviewedByEmail: SUPER_ADMIN_EMAIL,
      reviewedAtMs: verifiedAt,
      updatedAt: pastTs(700),
    })
  );
  await assertSucceeds(
    superAdminDb.collection("merchants").doc("merch_sub_1").update({
      approvalStatus: "APPROVED",
      subscriptionStatus: "ACTIVE",
      subscriptionExpiresAtMs: thirtyDaysLater,
      subscriptionPaidMonths: 1,
      subscriptionLastPaymentId: "pay_1",
      subscriptionConfirmationCode: "HSA-998877",
      subscriptionConfirmedByMerchant: false,
      subscriptionAdminReceiptUrl: "data:image/jpeg;base64,adminproof",
      subscriptionVerifiedAtMs: verifiedAt,
      updatedAt: pastTs(700),
    })
  );

  // Now merchant CAN confirm the admin-issued activation code and open store, but CANNOT tamper with the code itself
  await assertFails(
    merchantDb.collection("merchants").doc("merch_sub_1").update({
      subscriptionConfirmationCode: "HSA-000000",
      updatedAt: pastTs(600),
    })
  );
  await assertSucceeds(
    merchantDb.collection("merchants").doc("merch_sub_1").update({
      subscriptionConfirmedByMerchant: true,
      openNow: true,
      updatedAt: pastTs(500),
    })
  );

  // Non-staff CANNOT delete approved subscription; Super Admin CAN delete confirmed/rejected cases
  await assertFails(
    merchantDb.collection("merchant_subscriptions").doc("pay_1").delete()
  );
  await assertFails(
    aliceDb.collection("merchant_subscriptions").doc("pay_1").delete()
  );
  await assertSucceeds(
    superAdminDb.collection("merchant_subscriptions").doc("pay_1").delete()
  );

  // Submit a second subscription, reject it, and verify Super Admin can delete the REJECTED case
  await assertSucceeds(
    merchantDb.collection("merchant_subscriptions").doc("pay_2").set({
      merchantId: "merch_sub_1",
      ownerUid: MERCHANT_UID,
      storeName: "أفران القيارة",
      ownerName: "أبو كرم",
      amountIqd: 10000,
      targetCardNumber: "9227751154",
      targetCardHolder: "ALI HASAN ABD",
      senderName: "أبو كرم",
      transferReference: "MC-000111",
      paymentCode: "PAY-445566",
      billingMonthLabel: "2026-12",
      status: "PENDING_VERIFICATION",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    superAdminDb.collection("merchant_subscriptions").doc("pay_2").update({
      status: "REJECTED",
      adminNote: "وصل غير واضح",
      reviewedByUid: SUPER_ADMIN_UID,
      reviewedByEmail: SUPER_ADMIN_EMAIL,
      reviewedAtMs: Date.now(),
      updatedAt: pastTs(200),
    })
  );
  await assertSucceeds(
    superAdminDb.collection("merchant_subscriptions").doc("pay_2").delete()
  );
});

test("Customer orders are restricted to CASH_ON_DELIVERY only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const merchantDb = testEnv.authenticatedContext(MERCHANT_UID).firestore();
  const superAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    merchantDb.collection("merchants").doc("merch_cod_ord").set({
      ownerUid: MERCHANT_UID,
      ownerName: "أبو زيد",
      storeName: "مطعم القيارة",
      categoryId: "restaurants",
      zoneId: "qayyarah",
      address: "القيارة",
      phone: "07701234567",
      openNow: false,
      approvalStatus: "PENDING",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    superAdminDb.collection("merchants").doc("merch_cod_ord").update({
      approvalStatus: "APPROVED",
      openNow: true,
      updatedAt: pastTs(1000),
    })
  );

  // Reject MASTERCARD_MANUAL and other non-COD payment methods for customer orders
  await assertFails(
    aliceDb.collection("orders").doc("ord_card_rejected").set({
      customerUid: ALICE_UID,
      customerName: "علي نينوى",
      merchantId: "merch_cod_ord",
      merchantName: "مطعم القيارة",
      merchantOwnerUid: MERCHANT_UID,
      zoneId: "qayyarah",
      deliveryAddress: "القيارة",
      paymentMethod: "MASTERCARD_MANUAL",
      transferReference: "MC-102030",
      paymentReceiptUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/",
      itemsSummary: "كباب × 2",
      itemCount: 2,
      subtotalIqd: 16000,
      deliveryFeeIqd: 2500,
      totalIqd: 18500,
      status: "CREATED",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  await assertFails(
    aliceDb.collection("orders").doc("ord_wallet_rejected").set({
      customerUid: ALICE_UID,
      customerName: "علي نينوى",
      merchantId: "merch_cod_ord",
      merchantName: "مطعم القيارة",
      merchantOwnerUid: MERCHANT_UID,
      zoneId: "qayyarah",
      deliveryAddress: "القيارة",
      paymentMethod: "WALLET",
      itemsSummary: "كباب × 2",
      itemCount: 2,
      subtotalIqd: 16000,
      deliveryFeeIqd: 2500,
      totalIqd: 18500,
      status: "CREATED",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Valid Cash on Delivery order succeeds
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_cod_ok").set({
      customerUid: ALICE_UID,
      customerName: "علي نينوى",
      merchantId: "merch_cod_ord",
      merchantName: "مطعم القيارة",
      merchantOwnerUid: MERCHANT_UID,
      zoneId: "qayyarah",
      deliveryAddress: "القيارة",
      paymentMethod: "CASH_ON_DELIVERY",
      itemsSummary: "كباب × 2",
      itemCount: 2,
      subtotalIqd: 16000,
      deliveryFeeIqd: 2500,
      totalIqd: 18500,
      status: "CREATED",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
});
