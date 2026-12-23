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

  // Admin cannot approve a restaurant before contract & documents are submitted
  await assertFails(
    admin.collection("restaurants").doc("rest_101").update({
      approved: true,
      updatedAt: new Date(Date.now() - 450),
    })
  );

  // Partner accepts contract & submits required compliance documents
  await assertSucceeds(
    biz.collection("restaurants").doc("rest_101").update({
      contractAccepted: true,
      contractVersion: "2026.1",
      contractAcceptedAtMs: Date.now() - 1000,
      submittedDocsJson: JSON.stringify([{ type: "BUSINESS_LICENSE", fileName: "alvara.pdf", uri: "content://doc/1" }]),
      documentsStatus: "PENDING_REVIEW",
      updatedAt: new Date(Date.now() - 420),
    })
  );

  // Admin approves restaurant now that contract & docs exist; guest can read it
  await assertSucceeds(
    admin.collection("restaurants").doc("rest_101").update({
      approved: true,
      documentsStatus: "VERIFIED",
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

test("Orders, payment verification, delivery tracking, and restaurant booking access are strictly scoped", async () => {
  const customer = testEnv.authenticatedContext("cust_1").firestore();
  const biz = testEnv.authenticatedContext("biz_owner").firestore();
  const stranger = testEnv.authenticatedContext("stranger_9").firestore();
  const admin = testEnv
    .authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 1000);

  // Create customer & biz profiles
  await assertSucceeds(
    biz.collection("users").doc("biz_owner").set({
      userId: "biz_owner",
      fullName: "Rest Owner",
      role: "CONSUMER",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    admin.collection("users").doc("biz_owner").update({
      role: "BUSINESS",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Customer creates valid order (cannot mark PAID on create)
  const baseOrder = {
    userId: "cust_1",
    orderCode: "ORD-7788",
    restaurantId: 202,
    restaurantOwnerUid: "biz_owner",
    restaurantName: "Sabor Real",
    customerName: "Maria",
    customerPhone: "+244 923 555 444",
    fulfillmentType: "DELIVERY",
    deliveryAddress: "Maianga Rua 4",
    deliveryLat: -8.83,
    deliveryLng: 13.23,
    restaurantLat: -8.81,
    restaurantLng: 13.23,
    itemsSummary: "2x Grilled Fish",
    itemCount: 2,
    subtotalKz: 9000,
    deliveryFeeKz: 1000,
    totalKz: 10000,
    paymentMethod: "MULTICAIXA_EXPRESS",
    paymentStatus: "PENDING",
    orderStatus: "PLACED",
    etaMinutes: 35,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(
    customer.collection("orders").doc("ord_bad_paid").set({ ...baseOrder, paymentStatus: "PAID" })
  );
  await assertFails(
    customer.collection("orders").doc("ord_bad_total").set({ ...baseOrder, totalKz: 500 })
  );
  await assertSucceeds(customer.collection("orders").doc("ord_1").set(baseOrder));

  // Stranger cannot read order
  await assertFails(stranger.collection("orders").doc("ord_1").get());

  // Customer submits payment reference (PENDING -> AWAITING_CONFIRMATION), cannot self-mark PAID
  await assertFails(
    customer.collection("orders").doc("ord_1").update({
      paymentStatus: "PAID",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    customer.collection("orders").doc("ord_1").update({
      paymentReference: "MCX-998877",
      paymentStatus: "AWAITING_CONFIRMATION",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Restaurant owner confirms payment and updates live courier GPS + status
  await assertSucceeds(
    biz.collection("orders").doc("ord_1").update({
      paymentStatus: "PAID",
      orderStatus: "OUT_FOR_DELIVERY",
      courierName: "Carlos",
      courierPhone: "+244 923 111 000",
      courierLat: -8.82,
      courierLng: 13.23,
      etaMinutes: 12,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Customer & owner can read; reservation owner access also works
  await assertSucceeds(customer.collection("orders").doc("ord_1").get());
  await assertSucceeds(biz.collection("orders").where("restaurantOwnerUid", "==", "biz_owner").get());

  await assertSucceeds(
    customer.collection("reservations").doc("res_biz_1").set({
      userId: "cust_1",
      code: "PTQ-9001",
      restaurantId: 202,
      restaurantOwnerUid: "biz_owner",
      restaurantName: "Sabor Real",
      guestName: "Maria",
      guestPhone: "+244 923 555 444",
      dateLabel: "Hoje",
      timeSlot: "20:00",
      partySize: 4,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    biz.collection("reservations").doc("res_biz_1").update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(stranger.collection("reservations").doc("res_biz_1").get());

  // Storefront theme update allowed for owner
  await assertSucceeds(
    biz.collection("restaurants").doc("rest_202").set({
      numericId: 202,
      ownerUid: "biz_owner",
      name: "Sabor Real",
      category: "Restaurantes",
      open: true,
      sponsored: false,
      approved: false,
      suspended: false,
      capacity: 40,
      storefrontTheme: "LUXURY_DARK",
      brandColorHex: "#D4AF37",
      tagline: "Signature dining experience",
      acceptsDelivery: true,
      acceptsPickup: true,
      deliveryFeeKz: 1000,
      minOrderKz: 3000,
      etaMinutes: 35,
      paymentMethodsCsv: "MULTICAIXA_EXPRESS,CASH",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Restaurant partner self-onboarding allows CONSUMER->BUSINESS only and keeps approval locked", async () => {
  const partner = testEnv.authenticatedContext("partner_new").firestore();
  const stranger = testEnv.authenticatedContext("stranger_new").firestore();
  const now = new Date(Date.now() - 1000);

  // Cannot self-assign ADMIN or CORPORATE during sign-up
  await assertFails(
    partner.collection("users").doc("partner_new").set({
      userId: "partner_new",
      fullName: "Chef Novo",
      role: "CORPORATE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Create CONSUMER profile then self-onboard to BUSINESS
  await assertSucceeds(
    partner.collection("users").doc("partner_new").set({
      userId: "partner_new",
      fullName: "Chef Novo",
      role: "CONSUMER",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    partner.collection("users").doc("partner_new").update({
      role: "BUSINESS",
      phone: "+244 923 777 888",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot escalate from BUSINESS to ADMIN
  await assertFails(
    partner.collection("users").doc("partner_new").update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Newly onboarded partner can submit pending storefront (not self-approved)
  const draftRest = {
    numericId: 303,
    ownerUid: "partner_new",
    name: "Casa do Mar",
    category: "Restaurantes",
    open: true,
    sponsored: false,
    approved: false,
    suspended: false,
    capacity: 50,
    storefrontTheme: "COASTAL",
    brandColorHex: "#0284C7",
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(
    partner.collection("restaurants").doc("rest_303").set({
      ...draftRest,
      approved: true,
    })
  );
  await assertSucceeds(partner.collection("restaurants").doc("rest_303").set(draftRest));

  // Owner can read their pending storefront; stranger cannot
  await assertSucceeds(partner.collection("restaurants").doc("rest_303").get());
  await assertFails(stranger.collection("restaurants").doc("rest_303").get());
});

test("Hardened rules reject partial coords, backward payment regression, and terminal reservation reopening by owner", async () => {
  const customer = testEnv.authenticatedContext("cust_h").firestore();
  const biz = testEnv.authenticatedContext("biz_h").firestore();
  const admin = testEnv
    .authenticatedContext("admin_h", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    biz.collection("users").doc("biz_h").set({
      userId: "biz_h",
      fullName: "Owner H",
      language: "fr",
      role: "CONSUMER",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    admin.collection("users").doc("biz_h").update({
      role: "BUSINESS",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    biz.collection("restaurants").doc("rest_404").set({
      numericId: 404,
      ownerUid: "biz_h",
      name: "Atelier Luanda",
      category: "Restaurantes",
      open: true,
      sponsored: false,
      approved: false,
      suspended: false,
      capacity: 30,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject order with mismatched restaurantOwnerUid when restaurant doc exists
  const orderBase = {
    userId: "cust_h",
    orderCode: "ORD-4040",
    restaurantId: 404,
    restaurantOwnerUid: "biz_h",
    restaurantName: "Atelier Luanda",
    customerName: "Ana",
    customerPhone: "+244 923 444 555",
    fulfillmentType: "DELIVERY",
    deliveryAddress: "Miramar",
    itemsSummary: "1x Calulu",
    itemCount: 1,
    subtotalKz: 5000,
    deliveryFeeKz: 500,
    totalKz: 5500,
    paymentMethod: "MULTICAIXA_EXPRESS",
    paymentStatus: "PENDING",
    orderStatus: "PLACED",
    etaMinutes: 25,
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(
    customer.collection("orders").doc("ord_spoof").set({
      ...orderBase,
      restaurantOwnerUid: "evil_uid",
    })
  );
  // Reject partial coordinate pair
  await assertFails(
    customer.collection("orders").doc("ord_half_coord").set({
      ...orderBase,
      deliveryLat: -8.82,
    })
  );
  // Valid order succeeds, forward dispatch & payment confirmation succeed
  await assertSucceeds(customer.collection("orders").doc("ord_404").set(orderBase));
  await assertSucceeds(
    biz.collection("orders").doc("ord_404").update({
      paymentStatus: "PAID",
      orderStatus: "OUT_FOR_DELIVERY",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  // Reject backward payment regression PAID -> PENDING and backward order status OUT_FOR_DELIVERY -> PLACED
  await assertFails(
    biz.collection("orders").doc("ord_404").update({
      paymentStatus: "PENDING",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    biz.collection("orders").doc("ord_404").update({
      orderStatus: "PLACED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Terminal reservation lock applies to restaurant owner too
  await assertSucceeds(
    customer.collection("reservations").doc("res_404").set({
      userId: "cust_h",
      code: "PTQ-4040",
      restaurantId: 404,
      restaurantOwnerUid: "biz_h",
      restaurantName: "Atelier Luanda",
      guestName: "Ana",
      guestPhone: "+244 923 444 555",
      dateLabel: "Hoje",
      timeSlot: "19:30",
      partySize: 2,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    biz.collection("reservations").doc("res_404").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    biz.collection("reservations").doc("res_404").update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Rankings engagement counters, dish reviews, and payout requests enforce strict access rules", async () => {
  const diner = testEnv.authenticatedContext("diner_r").firestore();
  const biz = testEnv.authenticatedContext("biz_r").firestore();
  const stranger = testEnv.authenticatedContext("stranger_r").firestore();
  const admin = testEnv
    .authenticatedContext("admin_r", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    biz.collection("users").doc("biz_r").set({
      userId: "biz_r",
      fullName: "Chef Rank",
      role: "CONSUMER",
      touristMode: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    admin.collection("users").doc("biz_r").update({
      role: "BUSINESS",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    biz.collection("restaurants").doc("rest_505").set({
      numericId: 505,
      ownerUid: "biz_r",
      name: "Marisqueira Atlântico",
      category: "Peixe e Marisco",
      open: true,
      sponsored: false,
      approved: false,
      suspended: false,
      capacity: 40,
      touristFriendly: true,
      languagesSpokenCsv: "EN,PT,FR",
      contractAccepted: true,
      contractVersion: "2026.1",
      contractAcceptedAtMs: Date.now() - 1000,
      submittedDocsJson: JSON.stringify([{ type: "BUSINESS_LICENSE", fileName: "doc.pdf", uri: "content://doc/505" }]),
      documentsStatus: "PENDING_REVIEW",
      viewsCount: 10,
      likesCount: 2,
      sharesCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    admin.collection("restaurants").doc("rest_505").update({
      approved: true,
      documentsStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Diner can increment likes by +1, NOT by +100
  await assertSucceeds(
    diner.collection("restaurants").doc("rest_505").update({
      likesCount: 3,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    diner.collection("restaurants").doc("rest_505").update({
      likesCount: 103,
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // Diner can post a dish review with recommendation and best time slot
  await assertSucceeds(
    diner.collection("dish_reviews").doc("drev_1").set({
      userId: "diner_r",
      dishId: 77,
      restaurantId: 505,
      authorName: "Claire",
      rating: 5,
      comment: "Best grilled sea bass in town!",
      recommended: true,
      bestTimeSlot: "SUNSET",
      createdAt: now,
    })
  );

  // Payout request lifecycle: owner creates PENDING, cannot self-approve; stranger blocked; admin marks APPROVED -> PAID
  await assertFails(
    biz.collection("payout_requests").doc("pay_bad").set({
      restaurantId: 505,
      restaurantOwnerUid: "biz_r",
      restaurantName: "Marisqueira Atlântico",
      amountKz: 25000,
      method: "BANK_TRANSFER",
      accountHint: "AO06000600001234567890123",
      status: "PAID",
      requestedByUid: "biz_r",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    biz.collection("payout_requests").doc("pay_1").set({
      restaurantId: 505,
      restaurantOwnerUid: "biz_r",
      restaurantName: "Marisqueira Atlântico",
      amountKz: 25000,
      method: "BANK_TRANSFER",
      accountHint: "AO06000600001234567890123",
      status: "PENDING",
      requestedByUid: "biz_r",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(stranger.collection("payout_requests").doc("pay_1").get());
  await assertFails(
    biz.collection("payout_requests").doc("pay_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    admin.collection("payout_requests").doc("pay_1").update({
      status: "APPROVED",
      reviewedByUid: "admin_r",
      adminNote: "Verified against paid orders.",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    admin.collection("payout_requests").doc("pay_1").update({
      status: "PAID",
      payoutReference: "TRF-2026-0091",
      reviewedByUid: "admin_r",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});


