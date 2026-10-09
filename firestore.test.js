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
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated user: cannot read payment_requests", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("payment_requests").get());
});

test("Authenticated user: can create their own PENDING payment request", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("payment_requests").doc("req_1").set({
      id: "req_1",
      userId: ALICE_UID,
      userName: "Alice",
      userEmail: "alice@example.com",
      amount: 99,
      paymentMethod: "BKASH",
      transactionId: "TXN12345",
      screenshotUrl: null,
      status: "PENDING",
      submittedAt: 1700000000000,
      reviewedAt: null,
      reviewerNote: null,
    })
  );
});

test("Authenticated user: cannot create APPROVED payment request directly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("payment_requests").doc("req_2").set({
      id: "req_2",
      userId: ALICE_UID,
      userName: "Alice",
      userEmail: "alice@example.com",
      amount: 99,
      paymentMethod: "BKASH",
      transactionId: "TXN12345",
      screenshotUrl: null,
      status: "APPROVED",
      submittedAt: 1700000000000,
      reviewedAt: null,
      reviewerNote: null,
    })
  );
});

test("Authenticated user: cannot read another user's payment request", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("payment_requests").doc("req_bob").set({
      id: "req_bob",
      userId: BOB_UID,
      userName: "Bob",
      userEmail: "bob@example.com",
      amount: 99,
      paymentMethod: "NAGAD",
      transactionId: "TXNBOB",
      screenshotUrl: null,
      status: "PENDING",
      submittedAt: 1700000000000,
      reviewedAt: null,
      reviewerNote: null,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("payment_requests").doc("req_bob").get());
});

test("Admin user: can list PENDING payment requests and approve or reject", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      displayName: "Admin",
      email: "admin@example.com",
      isAdmin: true,
      isPremium: true,
    });
    await context.firestore().collection("payment_requests").doc("req_alice").set({
      id: "req_alice",
      userId: ALICE_UID,
      userName: "Alice",
      userEmail: "alice@example.com",
      amount: 99,
      paymentMethod: "BKASH",
      transactionId: "TXNALICE",
      screenshotUrl: null,
      status: "PENDING",
      submittedAt: 1700000000000,
      reviewedAt: null,
      reviewerNote: null,
    });
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  await assertSucceeds(
    adminDb.collection("payment_requests").where("status", "==", "PENDING").get()
  );
  await assertSucceeds(
    adminDb.collection("payment_requests").doc("req_alice").update({
      status: "APPROVED",
      reviewedAt: 1700000050000,
    })
  );
});

test("Non-admin user: cannot approve their own payment request or self-assign isAdmin", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("payment_requests").doc("req_alice").set({
      id: "req_alice",
      userId: ALICE_UID,
      userName: "Alice",
      userEmail: "alice@example.com",
      amount: 99,
      paymentMethod: "BKASH",
      transactionId: "TXNALICE",
      screenshotUrl: null,
      status: "PENDING",
      submittedAt: 1700000000000,
      reviewedAt: null,
      reviewerNote: null,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("payment_requests").doc("req_alice").update({
      status: "APPROVED",
      reviewedAt: 1700000050000,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      isAdmin: true,
      isPremium: false,
    })
  );
});
