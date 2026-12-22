"use strict";

const { onCall, HttpsError } = require("firebase-functions/v2/https");
const {
  onDocumentWritten,
  onDocumentUpdated,
} = require("firebase-functions/v2/firestore");
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

initializeApp();

const DATABASE_ID = "ai-studio-android-rxauto-1fb21475-1deb-4a33-8c2a-c8499f422a7b";
const BOOTSTRAP_SUPER_ADMIN_EMAIL = "rzayevnicat00@gmail.com";
const ASSIGNABLE_ROLES = [
  "SUPER_ADMIN",
  "ADMIN",
  "BRANCH_MANAGER",
  "MANAGER",
  "SALES_STAFF",
  "WAREHOUSE",
  "SERVICE_MANAGER",
  "TECHNICIAN",
  "SUPPORT_STAFF",
];
const PERMISSION_KEYS = [
  "canAddProducts",
  "canEditProducts",
  "canAdjustStock",
  "canManageOrders",
  "canViewCustomers",
  "canViewReports",
  "canManageBranches",
  "canManageCampaigns",
  "canManageService",
  "canManageTickets",
  "canManageSettings",
  "canViewCostPrice",
];

const db = getFirestore(DATABASE_ID);

function allPermissionsGranted() {
  const perms = {};
  for (const k of PERMISSION_KEYS) perms[k] = true;
  return perms;
}

function sanitizePermissions(input, role) {
  if (role === "SUPER_ADMIN") return allPermissionsGranted();
  const out = {};
  if (input && typeof input === "object") {
    for (const k of PERMISSION_KEYS) {
      if (typeof input[k] === "boolean") out[k] = input[k];
    }
  }
  return out;
}

function isBootstrapEmail(token) {
  return (
    token &&
    token.email_verified === true &&
    typeof token.email === "string" &&
    token.email.toLowerCase() === BOOTSTRAP_SUPER_ADMIN_EMAIL
  );
}

async function applyClaimsForAdmin(uid, email, role, activeAdmin, permissions) {
  const auth = getAuth();
  const userRecord = await auth.getUser(uid);
  const existingClaims = userRecord.customClaims || {};
  const nextVersion = Number(existingClaims.claimsVersion || 0) + 1;

  const isBootstrap =
    (userRecord.email || email || "").toLowerCase() === BOOTSTRAP_SUPER_ADMIN_EMAIL &&
    userRecord.emailVerified === true;

  const finalRole = isBootstrap ? "SUPER_ADMIN" : role;
  const finalActive = isBootstrap ? true : Boolean(activeAdmin);
  const finalPerms = isBootstrap
    ? allPermissionsGranted()
    : sanitizePermissions(permissions, finalRole);

  await auth.setCustomUserClaims(uid, {
    role: finalActive ? finalRole : "NONE",
    activeAdmin: finalActive,
    permissions: finalActive ? finalPerms : {},
    claimsVersion: nextVersion,
  });

  if (!finalActive) {
    // Immediately revoke refresh tokens when an admin is deactivated.
    await auth.revokeRefreshTokens(uid);
  }

  return { finalRole, finalActive, finalPerms, nextVersion };
}

/**
 * Allows ONLY the verified bootstrap email (rzayevnicat00@gmail.com)
 * to initialize or repair their server-side SUPER_ADMIN custom claim.
 */
exports.bootstrapSuperAdmin = onCall({ region: "europe-west1" }, async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }
  if (!isBootstrapEmail(request.auth.token)) {
    throw new HttpsError(
      "permission-denied",
      "Only the verified primary Super Admin account can bootstrap claims."
    );
  }

  const uid = request.auth.uid;
  const email = BOOTSTRAP_SUPER_ADMIN_EMAIL;
  const perms = allPermissionsGranted();

  const ref = db.collection("admins").doc(uid);
  const snap = await ref.get();
  const now = FieldValue.serverTimestamp();
  const basePayload = {
    userId: uid,
    email,
    fullName: request.auth.token.name || "RX Auto Super Admin",
    role: "SUPER_ADMIN",
    activeAdmin: true,
    permissions: perms,
    permissionsNote: "Verified bootstrap Super Admin",
    grantedByUid: uid,
    updatedAt: now,
    claimsSyncedAt: now,
  };
  if (snap.exists) {
    await ref.update(basePayload);
  } else {
    await ref.set({ ...basePayload, createdAt: now });
  }

  const result = await applyClaimsForAdmin(uid, email, "SUPER_ADMIN", true, perms);
  await db.collection("auditLogs").add({
    actorUid: uid,
    actorEmail: email,
    actorRole: "SUPER_ADMIN",
    action: "BOOTSTRAP_SUPER_ADMIN_CLAIMS",
    targetCollection: "admins",
    targetId: uid,
    summary: `Bootstrap SUPER_ADMIN claims synced (v${result.nextVersion}).`,
    createdAt: FieldValue.serverTimestamp(),
  });

  return {
    ok: true,
    role: result.finalRole,
    activeAdmin: result.finalActive,
    claimsVersion: result.nextVersion,
  };
});

/**
 * Creates, updates, or deactivates an admin account and syncs Firebase Custom Claims.
 * Caller MUST be an authenticated SUPER_ADMIN (verified via Custom Claim or bootstrap email).
 */
exports.setAdminRoleAndPermissions = onCall({ region: "europe-west1" }, async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }

  const callerToken = request.auth.token;
  const callerIsSuperAdmin =
    isBootstrapEmail(callerToken) ||
    (callerToken.activeAdmin === true && callerToken.role === "SUPER_ADMIN");

  if (!callerIsSuperAdmin) {
    throw new HttpsError(
      "permission-denied",
      "Only Super Admin can create or modify administrator roles and permissions."
    );
  }

  const data = request.data || {};
  const targetUid = String(data.targetUid || "").trim();
  const email = String(data.email || "").trim().toLowerCase();
  const fullName = String(data.fullName || "").trim().slice(0, 120);
  const role = String(data.role || "").trim();
  const activeAdmin = Boolean(data.activeAdmin);
  const permissionsNote = String(data.permissionsNote || "").trim().slice(0, 300);

  if (!/^[a-zA-Z0-9_-]{4,128}$/.test(targetUid)) {
    throw new HttpsError("invalid-argument", "Invalid targetUid.");
  }
  if (!ASSIGNABLE_ROLES.includes(role)) {
    throw new HttpsError("invalid-argument", "Unsupported admin role.");
  }
  if (email.length < 3 || fullName.length < 1) {
    throw new HttpsError("invalid-argument", "email and fullName are required.");
  }
  if (
    email === BOOTSTRAP_SUPER_ADMIN_EMAIL &&
    (!activeAdmin || role !== "SUPER_ADMIN")
  ) {
    throw new HttpsError(
      "failed-precondition",
      "Primary Super Admin account cannot be downgraded or deactivated."
    );
  }

  const effectivePerms = sanitizePermissions(data.permissions, role);
  const synced = await applyClaimsForAdmin(
    targetUid,
    email,
    role,
    activeAdmin,
    effectivePerms
  );

  const adminRef = db.collection("admins").doc(targetUid);
  const snap = await adminRef.get();
  const now = FieldValue.serverTimestamp();
  const docPayload = {
    userId: targetUid,
    email,
    fullName,
    role: synced.finalRole,
    activeAdmin: synced.finalActive,
    permissions: synced.finalPerms,
    permissionsNote,
    grantedByUid: request.auth.uid,
    updatedAt: now,
    claimsSyncedAt: now,
  };
  if (snap.exists) {
    await adminRef.update(docPayload);
  } else {
    await adminRef.set({ ...docPayload, createdAt: now });
  }

  await db.collection("auditLogs").add({
    actorUid: request.auth.uid,
    actorEmail: callerToken.email || "superadmin@rxauto.az",
    actorRole: "SUPER_ADMIN",
    action: snap.exists ? "UPDATE_ADMIN_CLAIMS" : "CREATE_ADMIN_CLAIMS",
    targetCollection: "admins",
    targetId: targetUid,
    summary: `${email} -> ${synced.finalRole} (active=${synced.finalActive}, v${synced.nextVersion})`,
    createdAt: FieldValue.serverTimestamp(),
  });

  return {
    ok: true,
    targetUid,
    role: synced.finalRole,
    activeAdmin: synced.finalActive,
    claimsVersion: synced.nextVersion,
  };
});

/**
 * Automatically mirrors Firestore admins/{adminUid} changes into Firebase Custom Claims.
 */
exports.onAdminDocWritten = onDocumentWritten(
  {
    document: "admins/{adminUid}",
    database: DATABASE_ID,
    region: "europe-west1",
  },
  async (event) => {
    const uid = event.params.adminUid;
    const afterData = event.data.after.exists ? event.data.after.data() : null;
    const beforeData = event.data.before.exists ? event.data.before.data() : null;

    if (!afterData) {
      // Document deleted -> clear claims unless it's the verified bootstrap Super Admin.
      const auth = getAuth();
      try {
        const u = await auth.getUser(uid);
        if (
          (u.email || "").toLowerCase() === BOOTSTRAP_SUPER_ADMIN_EMAIL &&
          u.emailVerified === true
        ) {
          await applyClaimsForAdmin(uid, u.email, "SUPER_ADMIN", true, allPermissionsGranted());
          return;
        }
        await auth.setCustomUserClaims(uid, {
          role: "NONE",
          activeAdmin: false,
          permissions: {},
        });
        await auth.revokeRefreshTokens(uid);
      } catch (err) {
        console.error("Failed clearing claims on admin delete:", err.message);
      }
      return;
    }

    // Prevent infinite loop when only claimsSyncedAt changed.
    if (beforeData) {
      const relevantChanged =
        beforeData.role !== afterData.role ||
        beforeData.activeAdmin !== afterData.activeAdmin ||
        JSON.stringify(beforeData.permissions || {}) !==
          JSON.stringify(afterData.permissions || {});
      if (!relevantChanged) return;
    }

    try {
      const synced = await applyClaimsForAdmin(
        uid,
        afterData.email,
        afterData.role,
        afterData.activeAdmin,
        afterData.permissions
      );
      await event.data.after.ref.update({
        role: synced.finalRole,
        activeAdmin: synced.finalActive,
        permissions: synced.finalPerms,
        claimsSyncedAt: FieldValue.serverTimestamp(),
      });
    } catch (err) {
      console.error("onAdminDocWritten claim sync error:", err.message);
    }
  }
);

async function sendPushToUserTokens(userId, title, body, dataPayload) {
  const tokenSnap = await db
    .collection("users")
    .doc(userId)
    .collection("fcmTokens")
    .get();
  if (tokenSnap.empty) return 0;

  const docs = tokenSnap.docs.filter((d) => typeof d.data().token === "string" && d.data().token.length > 20);
  if (docs.length === 0) return 0;

  const tokens = docs.map((d) => d.data().token);
  const response = await getMessaging().sendEachForMulticast({
    tokens,
    notification: { title, body },
    data: dataPayload,
    android: {
      priority: "high",
      notification: { channelId: "rxauto_updates" },
    },
  });

  // Remove stale/unregistered tokens automatically.
  const cleanup = [];
  response.responses.forEach((res, idx) => {
    if (!res.success && res.error) {
      const code = res.error.code || "";
      if (
        code === "messaging/registration-token-not-registered" ||
        code === "messaging/invalid-registration-token"
      ) {
        cleanup.push(docs[idx].ref.delete());
      }
    }
  });
  if (cleanup.length > 0) await Promise.allSettled(cleanup);

  return response.successCount;
}

const ORDER_STATUS_MESSAGES = {
  CONFIRMED: (num) => ({
    title: "Sifariş təsdiqləndi",
    body: `${num} nömrəli sifarişiniz təsdiqləndi və növbəyə alındı.`,
  }),
  PREPARING: (num) => ({
    title: "Sifariş hazırlanır",
    body: `${num} nömrəli sifarişiniz filialda toplanır.`,
  }),
  READY_FOR_PICKUP: (num) => ({
    title: "Sifarişiniz hazırdır!",
    body: `${num} nömrəli sifarişinizi filialdan təhvil ala bilərsiniz.`,
  }),
  CANCELLED: (num) => ({
    title: "Sifariş ləğv edildi",
    body: `${num} nömrəli sifarişiniz ləğv edildi. Stok bərpa olundu.`,
  }),
};

/**
 * Sends real targeted FCM push notification ONLY to the order owner
 * when order status transitions to CONFIRMED, PREPARING, READY_FOR_PICKUP, or CANCELLED.
 */
exports.onOrderStatusChangedSendPush = onDocumentUpdated(
  {
    document: "orders/{orderId}",
    database: DATABASE_ID,
    region: "europe-west1",
  },
  async (event) => {
    const before = event.data.before.data();
    const after = event.data.after.data();
    if (!before || !after || before.status === after.status) return;

    const formatter = ORDER_STATUS_MESSAGES[after.status];
    if (!formatter || !after.userId) return;

    const orderNumber = after.orderNumber || event.params.orderId;
    const { title, body } = formatter(orderNumber);

    await sendPushToUserTokens(after.userId, title, body, {
      type: "ORDER_STATUS",
      orderId: event.params.orderId,
      orderNumber: String(orderNumber),
      status: String(after.status),
    });

    await db.collection("notifications").add({
      targetScope: "USER",
      targetUserId: after.userId,
      title,
      body,
      category: "ORDER",
      referenceCode: String(orderNumber),
      sentByEmail: "system@rxauto.az",
      createdAt: FieldValue.serverTimestamp(),
    });
  }
);

/**
 * Sends real FCM push notification ONLY to authorized inventory staff
 * when a product's stock crosses down to or below lowStockThreshold.
 */
exports.onProductStockLowAlert = onDocumentUpdated(
  {
    document: "products/{productId}",
    database: DATABASE_ID,
    region: "europe-west1",
  },
  async (event) => {
    const before = event.data.before.data();
    const after = event.data.after.data();
    if (!before || !after) return;

    const prevQty = Number(before.stockQty ?? 0);
    const nextQty = Number(after.stockQty ?? 0);
    const threshold = Number(after.lowStockThreshold ?? 5);

    const crossedDown = prevQty > threshold && nextQty <= threshold;
    const hitZero = prevQty > 0 && nextQty === 0;
    if (!crossedDown && !hitZero) return;

    const title = nextQty === 0 ? "Stok bitdi!" : "Minimum stok xəbərdarlığı";
    const body = `${after.name} (SKU: ${after.sku}) — qalıq: ${nextQty} ədəd (hədd: ${threshold}).`;

    const adminsSnap = await db
      .collection("admins")
      .where("activeAdmin", "==", true)
      .get();

    const targetUids = [];
    adminsSnap.forEach((doc) => {
      const a = doc.data();
      const role = a.role || "NONE";
      const perms = a.permissions || {};
      const eligible =
        role === "SUPER_ADMIN" ||
        role === "ADMIN" ||
        role === "BRANCH_MANAGER" ||
        role === "WAREHOUSE" ||
        perms.canAdjustStock === true;
      if (eligible) targetUids.push(doc.id);
    });

    await Promise.allSettled(
      targetUids.map((uid) =>
        sendPushToUserTokens(uid, title, body, {
          type: "LOW_STOCK",
          productId: event.params.productId,
          sku: String(after.sku || ""),
          stockQty: String(nextQty),
        })
      )
    );

    if (targetUids.length > 0) {
      await Promise.allSettled(
        targetUids.map((uid) =>
          db.collection("notifications").add({
            targetScope: "USER",
            targetUserId: uid,
            title,
            body,
            category: "SYSTEM",
            referenceCode: String(after.sku || ""),
            sentByEmail: "system@rxauto.az",
            createdAt: FieldValue.serverTimestamp(),
          })
        )
      );
    }
  }
);
