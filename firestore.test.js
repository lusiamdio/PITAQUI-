const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_luanda";
const BOB_UID = "bob_talatona";
const ADMIN_EMAIL = "simao.lusimadio@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write profiles or reservations", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("reservations").get());
  await assertFails(
    unauth.collection("reservations").doc("res_1").set({
      userId: ALICE_UID,
      code: "PTQ-1234",
      restaurantId: 1,
      restaurantName: "Casa da Muamba",
      guestName: "Anon",
      guestPhone: "+244 923 000 000",
      dateLabel: "Hoje",
      timeSlot: "13:00",
      partySize: 2,
      status: "PENDING",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile prevents self-assigned ADMIN role and cross-user reads", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Self-assigned ADMIN role must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // CONSUMER role succeeds
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Luanda",
      phone: "+244 923 111 222",
      role: "CONSUMER",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read denied
  await assertFails(bob.collection("users").doc(ALICE_UID).get());

  // Role escalation on update denied
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Reservations enforce ownership, filtered queries, and terminal state locking", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("reservations").doc("res_100").set({
      userId: ALICE_UID,
      code: "PTQ-4411",
      restaurantId: 1,
      restaurantName: "Casa da Muamba",
      guestName: "Alice",
      guestPhone: "+244 923 111 222",
      dateLabel: "Hoje",
      timeSlot: "13:00",
      partySize: 2,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered list query succeeds; unfiltered denied
  await assertSucceeds(
    alice.collection("reservations").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(alice.collection("reservations").get());

  // Bob cannot read Alice's reservation
  await assertFails(bob.collection("reservations").doc("res_100").get());

  // Alice can cancel her own PENDING reservation
  await assertSucceeds(
    alice.collection("reservations").doc("res_100").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock: Alice cannot reopen a CANCELLED reservation
  await assertFails(
    alice.collection("reservations").doc("res_100").update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Unverified admin email is rejected; verified admin can access audit logs", async () => {
  const spoofedAdmin = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const verifiedAdmin = testEnv
    .authenticatedContext("admin_uid", {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const payload = {
    actorUid: "spoof_uid",
    actorRole: "Super Admin",
    action: "Test",
    target: "Target",
    createdAt: new Date(Date.now() - 1000),
  };

  await assertFails(spoofedAdmin.collection("audit_logs").doc("log_1").set(payload));
  await assertSucceeds(
    verifiedAdmin.collection("audit_logs").doc("log_2").set({
      ...payload,
      actorUid: "admin_uid",
    })
  );
});

test("Idempotent user profile transaction succeeds on repeated sign-in calls", async () => {
  const uid = "sJuThKLkXOeHw6xQ4EeoXqHD7AB2";
  const userDb = testEnv
    .authenticatedContext(uid, {
      email: "lusimadio12@gmail.com",
      email_verified: true,
      firebase: { sign_in_provider: "google.com" },
    })
    .firestore();
  const ref = userDb.collection("users").doc(uid);

  const runEnsureProfile = () =>
    userDb.runTransaction(async (tx) => {
      const snap = await tx.get(ref);
      if (!snap.exists) {
        const now = new Date(Date.now() - 1000);
        tx.set(ref, {
          userId: uid,
          fullName: "Cliente PITAQUI",
          email: "lusimadio12@gmail.com",
          phone: "+244 ",
          preferredLocation: "Ingombota — Luanda",
          culinaryPreferences: "Comida Tradicional, Peixe e Marisco",
          role: "CONSUMER",
          createdAt: now,
          updatedAt: now,
        });
      }
      return snap.exists;
    });

  await assertSucceeds(Promise.all([runEnsureProfile(), runEnsureProfile()]));
});

test("Shared catalog enforces public approved reads, BUSINESS writes, and ADMIN approval/role management", async () => {
  const guest = testEnv.unauthenticatedContext().firestore();
  const consumer = testEnv.authenticatedContext("consumer_1").firestore();
  const biz = testEnv.authenticatedContext("biz_1").firestore();
  const admin = testEnv
    .authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 1000);

  // Seed user profiles via owner + promote biz_1 via admin
  await assertSucceeds(
    biz.collection("users").doc("biz_1").set({
      userId: "biz_1",
      fullName: "Chef Partner",
      currency: "USD",
      apdConsentAt: now,
      role: "CONSUMER",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    admin.collection("users").doc("biz_1").update({
      role: "BUSINESS",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Consumer cannot create a restaurant
  const pendingRest = {
    numericId: 101,
    ownerUid: "consumer_1",
    name: "Unauthorized Spot",
    category: "Fast Food",
    open: true,
    sponsored: false,
    approved: false,
    suspended: false,
    capacity: 20,
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(consumer.collection("restaurants").doc("rest_bad").set(pendingRest));

  // BUSINESS can create a pending restaurant (cannot self-approve)
  await assertFails(
    biz.collection("restaurants").doc("rest_self_ok").set({
      ...pendingRest,
      ownerUid: "biz_1",
      approved: true,
    })
  );
  await assertSucceeds(
    biz.collection("restaurants").doc("rest_101").set({
      ...pendingRest,
      ownerUid: "biz_1",
      name: "Bistro Global",
    })
  );

  // Guest cannot read pending restaurant directly, can list approved query
  await assertFails(guest.collection("restaurants").doc("rest_101").get());
  await assertSucceeds(
    guest.collection("restaurants").where("approved", "==", true).where("suspended", "==", false).get()
  );

  // Admin approves restaurant; now guest can read it
  await assertSucceeds(
    admin.collection("restaurants").doc("rest_101").update({
      approved: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(guest.collection("restaurants").doc("rest_101").get());

  // BUSINESS publishes menu item; guest can read it
  await assertSucceeds(
    biz.collection("menu_items").doc("dish_1").set({
      numericId: 501,
      ownerUid: "biz_1",
      restaurantId: 101,
      restaurantName: "Bistro Global",
      category: "Pratos principais",
      name: "Grilled Sea Bass",
      priceKz: 6500,
      available: true,
      dailyDish: true,
      dailyStock: 10,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(guest.collection("menu_items").get());
});


