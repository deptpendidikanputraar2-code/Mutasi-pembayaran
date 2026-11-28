const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_admin_001";
const BOB_UID = "bob_admin_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validOrderPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    namaPemesan: "Feriyanto",
    idKelas: "XII IPA 2 / 2026-041",
    namaItem: "Baju Eiger",
    ukuran: "XL",
    hargaDasar: 185000,
    kodeUnik: 317,
    totalBayar: 185317,
    metodeBayar: "BANK_UNIQUE_CODE",
    nomorVa: "",
    bankTujuan: "BCA 7310-8842-91 a.n. Koperasi Sekolah",
    waPembayar: "081234567890",
    catatanOffline: "Pesan offline di meja koperasi.",
    sumberOrder: "OFFLINE_ADMIN",
    diinputOleh: "Admin Koperasi",
    status: "PENDING",
    dibayarOlehRekening: "",
    bankPengirim: "",
    deskripsiMutasi: "",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validWebhookLogPayload(uid, overrides = {}) {
  return {
    userId: uid,
    endpoint: "POST /api/webhook/mutasi-bank",
    httpStatus: 200,
    matchedOrderId: "ORD-2611-4091",
    matchedPemesan: "Feriyanto",
    senderName: "HJ. SITI AMINAH",
    requestJson: '{"amount":185317,"sender_name":"HJ. SITI AMINAH"}',
    responseJson: '{"status":"MATCHED_PAID","order_status":"LUNAS"}',
    createdAt: new Date(Date.now() - 1000),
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

test("Unauthenticated user cannot read or write orders or webhook logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("orders").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("ORD-2611-4091")
      .set(validOrderPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("webhook_logs").get()
  );
});

test("Owner can create valid Kotlin-mirrored order, list orders, and settle PENDING -> LUNAS", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const orderRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("orders")
    .doc("ORD-2611-4091");

  await assertSucceeds(orderRef.set(validOrderPayload(ALICE_UID)));

  // Mirror Kotlin list query on user-scoped subcollection
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .orderBy("createdAt", "desc")
      .get()
  );

  // Mirror Kotlin webhook settlement partial update (namaPemesan stays locked)
  const paidTime = new Date(Date.now() - 500);
  await assertSucceeds(
    orderRef.update({
      status: "LUNAS",
      dibayarOlehRekening: "HJ. SITI AMINAH",
      bankPengirim: "BCA",
      deskripsiMutasi: "TRF MBANKING BAJU EIGER",
      paidAt: paidTime,
      updatedAt: paidTime,
    })
  );

  // Terminal state lock: once LUNAS, cannot mutate again
  await assertFails(
    orderRef.update({
      dibayarOlehRekening: "TAMPERED ACCOUNT",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Security rules reject immutable namaPemesan mutation, ghost fields, future timestamps, and @DocumentId key injection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ordersCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("orders");

  // Reject ghost field on create
  await assertFails(
    ordersCol
      .doc("ORD-GHOST-1")
      .set(validOrderPayload(ALICE_UID, { isVerified: true }))
  );

  // Reject @DocumentId field injection ("orderId" or "id")
  await assertFails(
    ordersCol
      .doc("ORD-ID-INJECT")
      .set(validOrderPayload(ALICE_UID, { orderId: "ORD-ID-INJECT" }))
  );

  // Reject tampered future timestamp
  await assertFails(
    ordersCol
      .doc("ORD-FUTURE-1")
      .set(
        validOrderPayload(ALICE_UID, {
          createdAt: new Date(Date.now() + 60000),
          updatedAt: new Date(Date.now() + 60000),
        })
      )
  );

  // Create valid PENDING order then attempt to tamper with locked namaPemesan
  const validRef = ordersCol.doc("ORD-LOCK-1");
  await assertSucceeds(validRef.set(validOrderPayload(ALICE_UID)));

  const now = new Date(Date.now() - 500);
  await assertFails(
    validRef.update({
      namaPemesan: "SITI AMINAH",
      status: "LUNAS",
      dibayarOlehRekening: "SITI AMINAH",
      bankPengirim: "BCA",
      deskripsiMutasi: "TAMPER",
      paidAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, update, or delete Alice's orders or logs", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("ORD-2611-4091")
      .set(validOrderPayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("webhook_logs")
      .doc("log_1")
      .set(validWebhookLogPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("orders").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("ORD-2611-4091")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("ORD-2611-4091")
      .delete()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("webhook_logs").get()
  );
});

test("Owner can create, list, and delete immutable webhook_logs, but cannot update them", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const logRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("webhook_logs")
    .doc("log_001");

  await assertSucceeds(logRef.set(validWebhookLogPayload(ALICE_UID)));
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("webhook_logs")
      .orderBy("createdAt", "desc")
      .limit(50)
      .get()
  );
  await assertFails(logRef.update({ httpStatus: 500 }));
  await assertSucceeds(logRef.delete());
});
