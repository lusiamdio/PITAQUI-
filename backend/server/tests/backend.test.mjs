import assert from "node:assert/strict";
import crypto from "node:crypto";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { after, before, describe, it } from "node:test";
import { createPitaquiServer } from "../server.mjs";

const ADMIN_TOKEN = "token_admin";
const OWNER_TOKEN = "token_owner";
const OTHER_TOKEN = "token_other";
const STRIPE_WH_SECRET = "whsec_test_secret_12345";
const MCX_WH_SECRET = "mcx_wh_secret_67890";

let server;
let baseUrl;
let tempDir;
let ledger;

function signStripe(payloadStr, secret, ts = Math.floor(Date.now() / 1000)) {
  const sig = crypto.createHmac("sha256", secret).update(`${ts}.${payloadStr}`, "utf8").digest("hex");
  return `t=${ts},v1=${sig}`;
}

function makePdfBuffer() {
  return Buffer.from("%PDF-1.4\n1 0 obj << /Type /Catalog >> endobj\n%%EOF\n", "ascii");
}

before(async () => {
  tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "pitaqui-backend-test-"));
  const app = createPitaquiServer({
    storageDir: tempDir,
    firebaseProjectId: "test-proj",
    adminEmails: ["admin@pitaqui.ao"],
    stripeSecretKey: "sk_test_fake_unit_only",
    stripePublishableKey: "pk_test_fake_unit_only",
    stripeWebhookSecret: STRIPE_WH_SECRET,
    multicaixaWebhookSecret: MCX_WH_SECRET,
    verifyToken: async (token) => {
      if (token === ADMIN_TOKEN) return { uid: "admin_1", email: "admin@pitaqui.ao", emailVerified: true, isAdmin: true };
      if (token === OWNER_TOKEN) return { uid: "owner_1", email: "owner@rest.ao", emailVerified: true, isAdmin: false };
      if (token === OTHER_TOKEN) return { uid: "other_2", email: "other@user.ao", emailVerified: true, isAdmin: false };
      throw new Error("Invalid token");
    },
    fetchImpl: async () => ({
      ok: true,
      status: 200,
      json: async () => ({ id: "pi_test_123", client_secret: "pi_test_123_secret_abc", status: "requires_payment_method" }),
    }),
  });
  server = app.server;
  ledger = app.ledger;
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  baseUrl = `http://127.0.0.1:${server.address().port}`;
});

after(async () => {
  await new Promise((resolve) => server.close(resolve));
  fs.rmSync(tempDir, { recursive: true, force: true });
});

describe("PITAQUI backend security & flows", () => {
  it("reports provider readiness booleans without leaking secrets", async () => {
    const res = await fetch(`${baseUrl}/v1/health`);
    assert.equal(res.status, 200);
    const body = await res.json();
    assert.equal(body.ok, true);
    assert.equal(body.stripeConfigured, true);
    assert.equal(body.multicaixaConfigured, false);
    assert.equal(JSON.stringify(body).includes("sk_test"), false);
  });

  it("uploads valid PDF compliance docs and enforces owner/admin access", async () => {
    const uploadRes = await fetch(`${baseUrl}/v1/compliance-docs/upload`, {
      method: "POST",
      headers: { Authorization: `Bearer ${OWNER_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        restaurantId: 42,
        docType: "BUSINESS_LICENSE",
        fileName: "../alvara evil.pdf",
        mimeType: "application/pdf",
        contentBase64: makePdfBuffer().toString("base64"),
      }),
    });
    assert.equal(uploadRes.status, 201);
    const doc = await uploadRes.json();
    assert.equal(doc.docType, "BUSINESS_LICENSE");
    assert.equal(doc.checksumSha256.length, 64);
    assert.equal(doc.fileName.includes(".."), false);

    // Other user forbidden
    const otherRes = await fetch(`${baseUrl}${doc.cloudUrl}`, {
      headers: { Authorization: `Bearer ${OTHER_TOKEN}` },
    });
    assert.equal(otherRes.status, 403);

    // Admin allowed with nosniff + attachment
    const adminRes = await fetch(`${baseUrl}${doc.cloudUrl}`, {
      headers: { Authorization: `Bearer ${ADMIN_TOKEN}` },
    });
    assert.equal(adminRes.status, 200);
    assert.equal(adminRes.headers.get("x-content-type-options"), "nosniff");
    assert.match(adminRes.headers.get("content-disposition") || "", /^attachment;/);
  });

  it("rejects spoofed non-PDF content masquerading as application/pdf", async () => {
    const res = await fetch(`${baseUrl}/v1/compliance-docs/upload`, {
      method: "POST",
      headers: { Authorization: `Bearer ${OWNER_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        restaurantId: 42,
        docType: "TAX_CERTIFICATE",
        fileName: "fake.pdf",
        mimeType: "application/pdf",
        contentBase64: Buffer.from("<script>alert(1)</script>").toString("base64"),
      }),
    });
    assert.equal(res.status, 400);
  });

  it("creates Stripe PaymentIntent, verifies webhook HMAC, and rejects overdraft payouts", async () => {
    const piRes = await fetch(`${baseUrl}/v1/payments/stripe/payment-intent`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${OTHER_TOKEN}`,
        "Content-Type": "application/json",
        "Idempotency-Key": "idem_order_99",
      },
      body: JSON.stringify({
        orderId: "ord_99",
        restaurantId: 42,
        restaurantOwnerUid: "owner_1",
        amountKz: 15000,
        currency: "aoa",
      }),
    });
    assert.equal(piRes.status, 201);
    const pi = await piRes.json();
    assert.equal(pi.paymentIntentId, "pi_test_123");

    // Bad webhook signature rejected
    const badWh = await fetch(`${baseUrl}/v1/payments/stripe/webhook`, {
      method: "POST",
      headers: { "Stripe-Signature": "t=1,v1=deadbeef" },
      body: "{}",
    });
    assert.equal(badWh.status, 400);

    // Valid webhook marks order PAID and handles replay idempotently
    const payload = JSON.stringify({
      id: "evt_1",
      type: "payment_intent.succeeded",
      data: { object: { id: "pi_test_123" } },
    });
    const whRes = await fetch(`${baseUrl}/v1/payments/stripe/webhook`, {
      method: "POST",
      headers: { "Stripe-Signature": signStripe(payload, STRIPE_WH_SECRET) },
      body: payload,
    });
    assert.equal(whRes.status, 200);
    assert.equal((await whRes.json()).updated, true);

    const replayRes = await fetch(`${baseUrl}/v1/payments/stripe/webhook`, {
      method: "POST",
      headers: { "Stripe-Signature": signStripe(payload, STRIPE_WH_SECRET) },
      body: payload,
    });
    assert.equal((await replayRes.json()).duplicate, true);

    // Overdraft payout blocked (balance is 15000)
    const overdraft = await fetch(`${baseUrl}/v1/payouts/request`, {
      method: "POST",
      headers: { Authorization: `Bearer ${OWNER_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        restaurantId: 42,
        restaurantName: "Sabores da Ilha",
        amountKz: 20000,
        method: "BANK_TRANSFER",
        accountHint: "AO06 0040 0000 1234",
      }),
    });
    assert.equal(overdraft.status, 409);

    // Valid payout succeeds
    const validPayout = await fetch(`${baseUrl}/v1/payouts/request`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${OWNER_TOKEN}`,
        "Content-Type": "application/json",
        "Idempotency-Key": "idem_po_1",
      },
      body: JSON.stringify({
        restaurantId: 42,
        restaurantName: "Sabores da Ilha",
        amountKz: 10000,
        method: "BANK_TRANSFER",
        accountHint: "AO06 0040 0000 1234",
      }),
    });
    assert.equal(validPayout.status, 201);
    const payoutBody = await validPayout.json();
    assert.equal(payoutBody.balance.availableKz, 5000);

    // Non-admin cannot approve payout
    const forbidTransition = await fetch(`${baseUrl}/v1/payouts/${payoutBody.payout.id}/transition`, {
      method: "POST",
      headers: { Authorization: `Bearer ${OWNER_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({ status: "PAID", payoutReference: "FAKE" }),
    });
    assert.equal(forbidTransition.status, 403);

    // Admin can mark payout PAID
    const okTransition = await fetch(`${baseUrl}/v1/payouts/${payoutBody.payout.id}/transition`, {
      method: "POST",
      headers: { Authorization: `Bearer ${ADMIN_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({ status: "PAID", payoutReference: "BANK-REF-777" }),
    });
    assert.equal(okTransition.status, 200);
    assert.equal((await okTransition.json()).payout.status, "PAID");
  });

  it("verifies Multicaixa Express HMAC webhook signature", async () => {
    const payload = JSON.stringify({ eventId: "mcx_evt_1", reference: "MCX-123", status: "PAID" });
    const sig = crypto.createHmac("sha256", MCX_WH_SECRET).update(payload).digest("hex");
    const res = await fetch(`${baseUrl}/v1/payments/multicaixa/webhook`, {
      method: "POST",
      headers: { "X-Pitaqui-Signature": `sha256=${sig}` },
      body: payload,
    });
    assert.equal(res.status, 200);
  });
});
