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

test("Unauthenticated users cannot read catalog or private collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("products").get());
  await assertFails(unauth.collection("orders").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
});

test("Customer profile enforces non-privileged creation and prevents role/bonus tampering", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice R",
      phone: "+994501112233",
      email: "alice@example.com",
      role: "CUSTOMER",
      membershipTier: "STANDARD",
      bonusBalance: 0,
      preferredLanguage: "AZ",
      notificationsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Self-escalation blocked
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bonus balance tampering blocked
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      bonusBalance: 9999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid profile edit succeeds
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      fullName: "Alice Updated",
      preferredLanguage: "EN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Vehicles subcollection isolates owner and rejects cross-user access", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("vehicles").doc("veh_1").set({
      userId: ALICE_UID,
      make: "BMW",
      model: "X5",
      year: 2021,
      engineType: "B58 3.0",
      fuelType: "PETROL",
      engineCapacityLiters: 3.0,
      vin: "",
      plateNumber: "90-RX-001",
      requiredViscosity: "5W-30",
      requiredApproval: "BMW Longlife-04",
      lastMileageKm: 42000,
      primaryVehicle: true,
      verificationStatus: "OWNER_SPECIFIED",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bob.collection("users").doc(ALICE_UID).collection("vehicles").doc("veh_1").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("vehicles").get());
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("vehicles").get());
});

test("Orders enforce owner-scoped queries and forbid PAID_VERIFIED client spoofing", async () => {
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
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(alice.collection("orders").doc("ord_1").set(validOrder));
  await assertFails(
    alice.collection("orders").doc("ord_2").set({
      ...validOrder,
      paymentStatus: "PAID_VERIFIED",
    })
  );
  // Filtered query matches rule
  await assertSucceeds(alice.collection("orders").where("userId", "==", ALICE_UID).get());
  // Unfiltered query denied
  await assertFails(alice.collection("orders").get());
  // Cross-user read denied
  await assertFails(bob.collection("orders").doc("ord_1").get());
});

test("Admin email (verified) can manage products and issue immutable serviceHistory receipts", async () => {
  const admin = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const unverifiedAdmin = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  const productPayload = {
    name: "Mobil 1 ESP 5W-30",
    brand: "Mobil 1",
    sku: "RX-M1-5W30-5L",
    category: "ENGINE_OIL",
    viscosity: "5W-30",
    packageSize: "5L",
    priceAzn: 128,
    discountAzn: 10,
    stockQty: 18,
    oemApprovals: "BMW LL-04",
    imageKey: "oil",
    description: "Synthetic low-SAPS oil",
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(unverifiedAdmin.collection("products").doc("prod_1").set(productPayload));
  await assertSucceeds(admin.collection("products").doc("prod_1").set(productPayload));

  await assertSucceeds(
    admin.collection("serviceHistory").doc("rec_1").set({
      userId: ALICE_UID,
      vehicleId: "veh_1",
      vehicleLabel: "BMW X5 (2021)",
      bookingId: "bk_1",
      receiptNumber: "SRV-10001",
      serviceDate: "2026-12-20",
      mileageKm: 42000,
      oilBrand: "Mobil 1 ESP",
      oilViscosity: "5W-30",
      oilQuantityLiters: 6.5,
      totalCostAzn: 145,
      createdAt: now,
    })
  );

  // Immutable receipt cannot be updated or deleted even by admin
  await assertFails(admin.collection("serviceHistory").doc("rec_1").update({ totalCostAzn: 0 }));
  await assertFails(admin.collection("serviceHistory").doc("rec_1").delete());
});

test("5-role RBAC prevents customer privilege escalation and enforces role boundaries", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const now = new Date(Date.now() - 10000);
    await ctx.firestore().collection("admins").doc("wh_uid").set({
      userId: "wh_uid",
      email: "warehouse@rxauto.az",
      fullName: "Anbar Usta",
      role: "WAREHOUSE",
      activeAdmin: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const wh = testEnv.authenticatedContext("wh_uid").firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Customer cannot grant themselves admin role or read auditLogs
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
  await assertFails(alice.collection("auditLogs").get());

  // Customer can log own DENIED_UNAUTHORIZED attempt
  await assertSucceeds(
    alice.collection("adminAccessLogs").doc("acc_1").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      role: "NONE",
      outcome: "DENIED_UNAUTHORIZED",
      createdAt: now,
    })
  );

  // Warehouse can write stockMovements but cannot list orders
  await assertSucceeds(
    wh.collection("stockMovements").doc("mv_1").set({
      productId: "prod_1",
      productName: "Mobil 1 ESP 5W-30",
      sku: "RX-M1-5W30-5L",
      movementType: "IN",
      deltaQty: 5,
      previousQty: 10,
      newQty: 15,
      actorEmail: "warehouse@rxauto.az",
      createdAt: now,
    })
  );
  await assertFails(wh.collection("orders").get());
  await assertFails(wh.collection("stockMovements").doc("mv_1").delete());
});

