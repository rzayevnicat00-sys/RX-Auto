const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_EMAIL = "rzayevnicat00@gmail.com";
const SUB_ADMIN_UID = "sub_admin_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("1. Unauthenticated users cannot read catalog, cost prices, or private collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("products").get());
  await assertFails(unauth.collection("productCosts").get());
  await assertFails(unauth.collection("orders").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("admins").get());
});

test("2. Customer cannot access Admin Panel allowlist, audit logs, product costs, or mutate stock", async () => {
  const now = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("products").doc("prod_1").set({
      name: "Mobil 1 ESP 5W-30",
      brand: "Mobil 1",
      sku: "RX-M1-5W30-5L",
      category: "ENGINE_OIL",
      viscosity: "5W-30",
      packageSize: "5L",
      priceAzn: 128,
      discountAzn: 0,
      stockQty: 20,
      imageKey: "oil",
      description: "Synthetic low-SAPS oil",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("productCosts").doc("prod_1").set({
      productId: "prod_1",
      costPriceAzn: 84.5,
      updatedByEmail: ADMIN_EMAIL,
      updatedAt: now,
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  // Customer cannot grant themselves admin or read admin lists / audit logs
  await assertFails(
    alice.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      fullName: "Alice",
      role: "SUPER_ADMIN",
      activeAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(alice.collection("admins").get());
  await assertFails(alice.collection("auditLogs").get());

  // Customer cannot read product cost prices
  await assertFails(alice.collection("productCosts").doc("prod_1").get());
  await assertFails(alice.collection("productCosts").get());

  // Customer cannot directly modify stock quantities
  await assertFails(
    alice.collection("products").doc("prod_1").update({
      stockQty: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Customer can read public product document
  await assertSucceeds(alice.collection("products").doc("prod_1").get());
});

test("3. Regular admin Custom Claims restrict unauthorized modules and block Super Admin changes", async () => {
  const now = new Date(Date.now() - 1000);
  const subAdmin = testEnv.authenticatedContext(SUB_ADMIN_UID, {
    email: "editor@rxauto.az",
    email_verified: true,
    activeAdmin: true,
    role: "ADMIN",
    permissions: {
      canAddProducts: true,
      canEditProducts: false,
      canAdjustStock: true,
      canManageOrders: false,
      canViewCustomers: false,
      canViewReports: false,
      canManageBranches: false,
      canManageCampaigns: false,
      canManageService: false,
      canManageTickets: false,
      canManageSettings: false,
      canViewCostPrice: false,
    },
  }).firestore();

  // Can add new products per claim
  await assertSucceeds(
    subAdmin.collection("products").doc("prod_new").set({
      name: "Castrol Edge 5W-40",
      brand: "Castrol",
      sku: "RX-CST-5W40",
      category: "ENGINE_OIL",
      packageSize: "4L",
      priceAzn: 95,
      discountAzn: 0,
      stockQty: 10,
      imageKey: "oil",
      description: "Full synthetic oil",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot read cost prices, branches mutations, orders, or customers
  await assertFails(subAdmin.collection("productCosts").get());
  await assertFails(subAdmin.collection("orders").get());
  await assertFails(subAdmin.collection("users").get());
  await assertFails(
    subAdmin.collection("systemSettings").doc("global").set({
      businessName: "Hacked",
      currencyLabel: "AZN",
      maintenanceMode: true,
      paymentOnlineEnabled: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular admin CANNOT alter their own role/permissions or create Super Admin
  await assertFails(
    subAdmin.collection("admins").doc(SUB_ADMIN_UID).set({
      userId: SUB_ADMIN_UID,
      email: "editor@rxauto.az",
      fullName: "Sub Admin",
      role: "SUPER_ADMIN",
      activeAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    subAdmin.collection("admins").doc("super_target").set({
      userId: "super_target",
      email: "evil@rxauto.az",
      fullName: "Evil",
      role: "SUPER_ADMIN",
      activeAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("4. Revoked Custom Claim (activeAdmin: false) blocks stale Firestore admin doc immediately", async () => {
  const now = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc("revoked_uid").set({
      userId: "revoked_uid",
      email: "former@rxauto.az",
      fullName: "Former Admin",
      role: "ADMIN",
      activeAdmin: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const revoked = testEnv.authenticatedContext("revoked_uid", {
    email: "former@rxauto.az",
    email_verified: true,
    activeAdmin: false,
    role: "NONE",
  }).firestore();

  await assertFails(revoked.collection("auditLogs").get());
  await assertFails(revoked.collection("productCosts").get());
  await assertFails(revoked.collection("orders").get());
});

test("5. Orders enforce owner isolation, block stockDeducted spoofing, and block PAID_VERIFIED spoofing", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const validOrder = {
    userId: ALICE_UID,
    orderNumber: "RX-ABC123",
    branchId: "branch_baku_main",
    branchName: "RX Auto Baku",
    itemsSummary: "1x Mobil 1 ESP 5W-30 (5L)",
    itemCount: 1,
    subtotalAzn: 118,
    discountAzn: 0,
    bonusRedeemed: 0,
    totalAzn: 118,
    paymentMethod: "CASH_BRANCH",
    paymentStatus: "PENDING_AT_BRANCH",
    pickupWindow: "12:00 - 15:00",
    status: "PENDING",
    stockDeducted: false,
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(alice.collection("orders").doc("ord_1").set(validOrder));
  await assertFails(
    alice.collection("orders").doc("ord_2").set({ ...validOrder, stockDeducted: true })
  );
  await assertFails(
    alice.collection("orders").doc("ord_3").set({ ...validOrder, paymentStatus: "PAID_VERIFIED" })
  );
  await assertSucceeds(alice.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(bob.collection("orders").doc("ord_1").get());
});

test("6. Verified bootstrap Super Admin can manage admins and product costs; unverified email is denied", async () => {
  const verifiedSuper = testEnv.authenticatedContext("super_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const unverifiedSpoof = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  const costDoc = {
    productId: "prod_1",
    costPriceAzn: 79.0,
    updatedByEmail: ADMIN_EMAIL,
    updatedAt: now,
  };

  await assertFails(unverifiedSpoof.collection("productCosts").doc("prod_1").set(costDoc));
  await assertSucceeds(verifiedSuper.collection("productCosts").doc("prod_1").set(costDoc));
  await assertSucceeds(verifiedSuper.collection("admins").doc(SUB_ADMIN_UID).set({
    userId: SUB_ADMIN_UID,
    email: "manager@rxauto.az",
    fullName: "Manager",
    role: "ADMIN",
    activeAdmin: true,
    permissions: { canManageOrders: true, canViewCostPrice: false },
    createdAt: now,
    updatedAt: now,
  }));
});

test("7. FCM tokens are strictly owner-isolated", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const tokenDoc = {
    token: "fcm_token_placeholder_min_20_chars_1234567890",
    platform: "ANDROID",
    deviceInfo: "Pixel 9 (Android 16)",
    updatedAt: now,
  };

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_1").set(tokenDoc)
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_1").get()
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_2").set(tokenDoc)
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_1").delete()
  );
});
