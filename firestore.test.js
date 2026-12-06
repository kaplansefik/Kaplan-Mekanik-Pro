const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const assert = require("node:assert/strict");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";
const ADMIN_UID = "kaplan_admin_uid";
const SPOOF_UID = "spoof_admin_uid";
const ADMIN_EMAIL = "kaplansefik468@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function makeValidProfile(uid, email = `${uid}@example.com`, overrides = {}) {
  const now = new Date();
  return {
    userId: uid,
    email,
    emailVerified: true,
    displayName: "Mühendis Test",
    profession: "Makine Mühendisi",
    company: "Kaplan Atölye",
    membershipTier: "FREE_ALL_ACCESS",
    accountStatus: "active",
    role: "member",
    calculationCount: 0,
    aiUsageCount: 0,
    deletionRequested: false,
    createdAt: now,
    lastLoginAt: now,
    updatedAt: now,
    ...overrides,
  };
}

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

// 1. Unauthenticated bounds
test("Unauthenticated caller cannot read or write any protected collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(makeValidProfile(ALICE_UID))
  );
  await assertFails(unauthDb.collection("ai_usage_logs").get());
  await assertFails(unauthDb.collection("system_error_logs").get());
  await assertFails(
    unauthDb.collection("system_config").doc("ai_capacity").get()
  );
});

// 2. Owner registration & profile read/update
test("Authenticated user can register own FREE_ALL_ACCESS profile and update allowed fields", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(makeValidProfile(ALICE_UID, "alice@example.com"))
  );

  const snap = await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).get()
  );
  assert.equal(snap.data().membershipTier, "FREE_ALL_ACCESS");

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Kaplan",
      profession: "Kıdemli Mühendis",
      calculationCount: 1,
      deletionRequested: true,
      deletionReason: "Hesap testi",
      updatedAt: new Date(),
    })
  );
});

// 3. Privilege escalation & forbidden self-writes
test("Regular user cannot escalate role, unsuspend self, or spoof membershipTier", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .set(makeValidProfile(ALICE_UID, "alice@example.com"));
  });

  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();

  // Cannot create profile directly as admin
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: "bob@example.com",
      email_verified: true,
    })
    .firestore();
  await assertFails(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .set(makeValidProfile(BOB_UID, "bob@example.com", { role: "admin" }))
  );

  // A regular user cannot suspend or reactivate their own account.
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "suspended",
      updatedAt: new Date(),
    })
  );

  // Cannot elevate own role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(),
    })
  );

  // A legitimate single-step increment is allowed for each usage counter.
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      calculationCount: 1,
      aiUsageCount: 1,
      updatedAt: new Date(),
    })
  );

  // Arbitrary counter jumps are rejected even for an active account.
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      calculationCount: 999,
      updatedAt: new Date(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      aiUsageCount: 500,
      updatedAt: new Date(),
    })
  );

  // Email verification status must match the signed-in Firebase Auth token.
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      emailVerified: false,
      updatedAt: new Date(),
    })
  );

  // A user cannot replace the email address stored in their own profile.
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      email: "attacker@example.com",
      updatedAt: new Date(),
    })
  );

  // Usage counters are monotonic and cannot be rolled back.
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      calculationCount: 0,
      updatedAt: new Date(),
    })
  );

  // Cannot inject unknown ghost fields
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      proCredits: 999,
      updatedAt: new Date(),
    })
  );
});

// 4. Cross-user PII isolation & non-admin list denial
test("Regular user cannot read another user's profile or list users", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .set(makeValidProfile(BOB_UID, "bob@example.com"));
  });

  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();

  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      accountStatus: "suspended",
      updatedAt: new Date(),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
});

// 5. Email spoofing prevention on admin bootstrap
test("Unverified email spoofing admin address is denied admin privileges", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .set(makeValidProfile(ALICE_UID, "alice@example.com"));
  });

  const spoofDb = testEnv
    .authenticatedContext(SPOOF_UID, {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(spoofDb.collection("users").get());
  await assertFails(spoofDb.collection("users").doc(ALICE_UID).get());
  await assertFails(spoofDb.collection("system_error_logs").get());
  await assertFails(
    spoofDb.collection("system_config").doc("ai_capacity").set({
      providerName: "Hack",
      aiServiceEnabled: false,
      dailySoftLimitInfo: "x",
      monthlyCapacityNote: "x",
      providerStatusNote: "x",
      updatedByUid: SPOOF_UID,
      updatedAt: new Date(),
    })
  );
});

// 6. Verified admin capabilities
test("Verified bootstrap admin can list users, suspend/activate accounts, view logs, and manage AI capacity", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .set(makeValidProfile(ALICE_UID, "alice@example.com"));
    await ctx.firestore().collection("system_error_logs").doc("err_1").set({
      userId: ALICE_UID,
      module: "kaplan_ai",
      errorCode: "RESOURCE_EXHAUSTED",
      message: "Daily quota warning",
      createdAt: new Date(),
    });
  });

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const usersSnap = await assertSucceeds(adminDb.collection("users").get());
  assert.equal(usersSnap.size, 1);

  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "suspended",
      updatedAt: new Date(),
    })
  );

  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "active",
      updatedAt: new Date(),
    })
  );

  await assertSucceeds(adminDb.collection("system_error_logs").get());

  await assertSucceeds(
    adminDb.collection("system_config").doc("ai_capacity").set({
      providerName: "Gemini (Firebase AI Logic)",
      aiServiceEnabled: true,
      dailySoftLimitInfo: "Sağlayıcı günlük kota sınırına tabidir.",
      monthlyCapacityNote: "Ücretsiz katman tüm üyelere ortaktır.",
      providerStatusNote: "Aktif ve kararlı",
      updatedByUid: ADMIN_UID,
      updatedAt: new Date(),
    })
  );

  // Regular signed-in user CAN read ai_capacity but CANNOT write it
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  await assertSucceeds(
    aliceDb.collection("system_config").doc("ai_capacity").get()
  );
  await assertFails(
    aliceDb.collection("system_config").doc("ai_capacity").update({
      aiServiceEnabled: false,
      updatedAt: new Date(),
    })
  );
});

// 7. AI usage logs & system error logs append-only scoping
test("Users can append their own AI/error logs and query own AI logs, but cannot tamper or view others", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: "bob@example.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    aliceDb.collection("ai_usage_logs").doc("log_a1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      feature: "chat",
      status: "success",
      latencyMs: 420,
      summary: "Mil çapı hesabı",
      createdAt: new Date(),
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("ai_usage_logs")
      .where("userId", "==", ALICE_UID)
      .get()
  );

  // Unscoped list denied for non-admin
  await assertFails(aliceDb.collection("ai_usage_logs").get());

  // Cross-user log read / update / delete denied
  await assertFails(bobDb.collection("ai_usage_logs").doc("log_a1").get());
  await assertFails(
    aliceDb.collection("ai_usage_logs").doc("log_a1").update({ latencyMs: 1 })
  );
  await assertFails(
    aliceDb.collection("ai_usage_logs").doc("log_a1").delete()
  );

  // Error log creation allowed for own UID, reading denied for non-admin
  await assertSucceeds(
    aliceDb.collection("system_error_logs").doc("err_a1").set({
      userId: ALICE_UID,
      module: "kaplan_ai",
      errorCode: "NETWORK",
      message: "Timeout",
      createdAt: new Date(),
    })
  );
  await assertFails(aliceDb.collection("system_error_logs").doc("err_a1").get());
});
