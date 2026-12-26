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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCouponPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    merchant: "星巴克",
    title: "中杯饮品买一送一券",
    valueText: "¥35",
    estimatedValue: 35.0,
    minSpendText: "满35可用",
    voucherType: "EXCHANGE",
    category: "COFFEE",
    source: "微信卡包",
    code: "SBX-2026-8899",
    notes: "仅限全国指定门店使用",
    status: "ACTIVE",
    expiryEpochDay: 20820,
    reminderEnabled: true,
    reminderLeadDays: 3,
    usedAtEpochMillis: 0,
    createdAt: now,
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

test("Unauthenticated user: cannot read, list, or write coupons", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const col = unauthDb.collection("users").doc(ALICE_UID).collection("coupons");
  await assertFails(col.get());
  await assertFails(col.doc("c1").get());
  await assertFails(col.doc("c1").set(validCouponPayload(ALICE_UID)));
});

test("Owner: can create, read, list, partially update, toggle status, and delete coupon", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("coupons");
  const payload = validCouponPayload(ALICE_UID);

  // List on empty subcollection must succeed
  await assertSucceeds(col.get());

  // Full create without @DocumentId `id`
  await assertSucceeds(col.doc("coupon_1").set(payload));
  await assertSucceeds(col.doc("coupon_1").get());
  await assertSucceeds(col.get());

  // Partial update: mark as used
  await assertSucceeds(
    col.doc("coupon_1").update({
      status: "USED",
      usedAtEpochMillis: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Partial update: edit details & reminder
  await assertSucceeds(
    col.doc("coupon_1").update({
      merchant: "瑞幸咖啡",
      title: "9.9元生椰拿铁券",
      valueText: "¥9.9",
      estimatedValue: 18.0,
      reminderEnabled: false,
      reminderLeadDays: 7,
      status: "ACTIVE",
      usedAtEpochMillis: 0,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Delete
  await assertSucceeds(col.doc("coupon_1").delete());
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's coupons", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("coupons")
      .doc("alice_c1")
      .set(validCouponPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceCol = bobDb.collection("users").doc(ALICE_UID).collection("coupons");

  await assertFails(aliceCol.get());
  await assertFails(aliceCol.doc("alice_c1").get());
  await assertFails(aliceCol.doc("bob_inject").set(validCouponPayload(ALICE_UID)));
  await assertFails(
    aliceCol.doc("alice_c1").update({
      status: "USED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceCol.doc("alice_c1").delete());
});

test("Schema & security guards: rejects ghost fields, id field, spoofed userId, invalid enums, future timestamps, oversized strings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("coupons");

  // Extra @DocumentId `id` field forbidden
  await assertFails(
    col.doc("bad_id_field").set(validCouponPayload(ALICE_UID, { id: "bad_id_field" }))
  );

  // Ghost field forbidden
  await assertFails(
    col.doc("ghost").set(validCouponPayload(ALICE_UID, { isAdmin: true }))
  );

  // Spoofed userId forbidden
  await assertFails(
    col.doc("spoof").set(validCouponPayload(BOB_UID))
  );

  // Invalid voucherType / category / status
  await assertFails(
    col.doc("bad_enum").set(validCouponPayload(ALICE_UID, { voucherType: "UNKNOWN" }))
  );
  await assertFails(
    col.doc("bad_cat").set(validCouponPayload(ALICE_UID, { category: "FAKE" }))
  );
  await assertFails(
    col.doc("bad_status").set(validCouponPayload(ALICE_UID, { status: "EXPIRED" }))
  );

  // Future timestamp rejected
  await assertFails(
    col.doc("future_ts").set(
      validCouponPayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 60000),
      })
    )
  );

  // Oversized notes string rejected (> 500 chars)
  await assertFails(
    col.doc("big_notes").set(validCouponPayload(ALICE_UID, { notes: "a".repeat(501) }))
  );

  // Negative estimatedValue rejected
  await assertFails(
    col.doc("neg_val").set(validCouponPayload(ALICE_UID, { estimatedValue: -1 }))
  );

  // Valid create followed by forbidden immutable createdAt mutation
  await assertSucceeds(col.doc("imm_test").set(validCouponPayload(ALICE_UID)));
  await assertFails(
    col.doc("imm_test").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    col.doc("imm_test").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
