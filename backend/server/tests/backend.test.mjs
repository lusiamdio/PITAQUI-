import assert from "node:assert/strict";
import crypto from "node:crypto";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { after, before, describe, it } from "node:test";
import { signOzowPayload, signPayFastParams } from "../providers.mjs";
import { createPitaquiServer } from "../server.mjs";

const ADMIN_TOKEN = "token_admin";
const OWNER_TOKEN = "token_owner";
const OTHER_TOKEN = "token_other";
const STRIPE_WH_SECRET = "whsec_test_secret_12345";
const MCX_WH_SECRET = "mcx_wh_secret_67890";
const MPESA_WH_SECRET = "mpesa_wh_secret_11111";
const EMOLA_WH_SECRET = "emola_wh_secret_22222";
const PF_PASSPHRASE = "payfast_test_passphrase";
const OZOW_PRIVATE_KEY = "ozow_test_private_key";

let server;
let baseUrl;
let tempDir;
let unconfiguredServer;
let unconfiguredBaseUrl;

function signStripe(payloadStr, secret, ts = Math.floor(Date.now() / 1000)) {
  const sig = crypto.createHmac("sha256", secret).update(`${ts}.${payloadStr}`, "utf8").digest("hex");
  return `t=${ts},v1=${sig}`;
}

function makePdfBuffer() {
  return Buffer.from("%PDF-1.4\n1 0 obj << /Type /Catalog >> endobj\n%%EOF\n", "ascii");
}

before(async () => {
  tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "pitaqui-backend-test-"));
  const verifyToken = async (token) => {
    if (token === ADMIN_TOKEN) return { uid: "admin_1", email: "admin@pitaqui.co.za", emailVerified: true, isAdmin: true };
    if (token === OWNER_TOKEN) return { uid: "owner_1", email: "owner@rest.co.za", emailVerified: true, isAdmin: false };
    if (token === OTHER_TOKEN) return { uid: "other_2", email: "other@user.co.mz", emailVerified: true, isAdmin: false };
    throw new Error("Invalid token");
  };

  const app = createPitaquiServer({
    storageDir: tempDir,
    firebaseProjectId: "test-proj",
    adminEmails: ["admin@pitaqui.co.za"],
    stripeSecretKey: "sk_test_fake_unit_only",
    stripePublishableKey: "pk_test_fake_unit_only",
    stripeWebhookSecret: STRIPE_WH_SECRET,
    payfastMerchantId: "10000100",
    payfastMerchantKey: "46f0cd694581a",
    payfastPassphrase: PF_PASSPHRASE,
    payfastSandbox: true,
    ozowSiteCode: "TST-TST-001",
    ozowApiKey: "ozow_api_key_unit",
    ozowPrivateKey: OZOW_PRIVATE_KEY,
    ozowSandbox: true,
    mpesaApiUrl: "https://api.vm.co.mz",
    mpesaApiKey: "mpesa_key_unit",
    mpesaServiceProviderCode: "171717",
    mpesaWebhookSecret: MPESA_WH_SECRET,
    emolaApiUrl: "https://api.emola.co.mz",
    emolaMerchantId: "emola_m_1",
    emolaApiKey: "emola_key_unit",
    emolaWebhookSecret: EMOLA_WH_SECRET,
    multicaixaWebhookSecret: MCX_WH_SECRET,
    publicBaseUrl: "https://api.pitaqui.co.za",
    verifyToken,
    fetchImpl: async (url) => {
      if (String(url).includes("stripe.com")) {
        return { ok: true, status: 200, json: async () => ({ id: "pi_test_123", client_secret: "pi_test_123_secret_abc", status: "requires_payment_method" }) };
      }
      if (String(url).includes("ozow.com")) {
        return { ok: true, status: 200, json: async () => ({ paymentRequestId: "OZ-ord_oz_1", url: "https://pay.ozow.com/OZ-ord_oz_1" }) };
      }
      if (String(url).includes("vm.co.mz")) {
        return { ok: true, status: 201, json: async () => ({ output_TransactionID: "MP-TX-001" }) };
      }
      return { ok: true, status: 201, json: async () => ({ reference: "EM-TX-001", status: "AWAITING_CONFIRMATION" }) };
    },
  });
  server = app.server;
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  baseUrl = `http://127.0.0.1:${server.address().port}`;

  // Second server with zero gateway keys to verify fail-closed 503 behavior
  const bareApp = createPitaquiServer({
    storageDir: tempDir,
    firebaseProjectId: "test-proj",
    verifyToken,
  });
  unconfiguredServer = bareApp.server;
  await new Promise((resolve) => unconfiguredServer.listen(0, "127.0.0.1", resolve));
  unconfiguredBaseUrl = `http://127.0.0.1:${unconfiguredServer.address().port}`;
});

after(async () => {
  await new Promise((resolve) => server.close(resolve));
  await new Promise((resolve) => unconfiguredServer.close(resolve));
  fs.rmSync(tempDir, { recursive: true, force: true });
});

describe("PITAQUI backend security & flows", () => {
  it("reports provider readiness booleans for ZA & MZ without leaking secrets", async () => {
    const res = await fetch(`${baseUrl}/v1/health`);
    assert.equal(res.status, 200);
    const body = await res.json();
    assert.equal(body.ok, true);
    assert.equal(body.stripeConfigured, true);
    assert.equal(body.payfastConfigured, true);
    assert.equal(body.ozowConfigured, true);
    assert.equal(body.mpesaConfigured, true);
    assert.equal(body.emolaConfigured, true);
    assert.equal(body.multicaixaConfigured, false);
    assert.equal(JSON.stringify(body).includes("sk_test"), false);
    assert.equal(JSON.stringify(body).includes("ozow_test"), false);
  });

  it("fails closed with 503 when ZA/MZ gateway secrets are missing", async () => {
    for (const route of ["payfast", "ozow", "mpesa", "emola"]) {
      const res = await fetch(`${unconfiguredBaseUrl}/v1/payments/${route}/initiate`, {
        method: "POST",
        headers: { Authorization: `Bearer ${OTHER_TOKEN}`, "Content-Type": "application/json" },
        body: JSON.stringify({ orderId: "ord_missing", restaurantId: 1, amountKz: 250, customerPhone: "+258841234567" }),
      });
      assert.equal(res.status, 503, `Expected 503 for unconfigured ${route}`);
    }
  });

  it("uploads valid PDF compliance docs and enforces owner/admin access", async () => {
    const uploadRes = await fetch(`${baseUrl}/v1/compliance-docs/upload`, {
      method: "POST",
      headers: { Authorization: `Bearer ${OWNER_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        restaurantId: 42,
        docType: "BUSINESS_LICENSE",
        fileName: "../cipc evil.pdf",
        mimeType: "application/pdf",
        contentBase64: makePdfBuffer().toString("base64"),
      }),
    });
    assert.equal(uploadRes.status, 201);
    const doc = await uploadRes.json();
    assert.equal(doc.docType, "BUSINESS_LICENSE");
    assert.equal(doc.checksumSha256.length, 64);
    assert.equal(doc.fileName.includes(".."), false);

    const otherRes = await fetch(`${baseUrl}/v1/compliance-docs/${doc.docId}`, {
      headers: { Authorization: `Bearer ${OTHER_TOKEN}` },
    });
    assert.equal(otherRes.status, 403);

    const adminRes = await fetch(`${baseUrl}/v1/compliance-docs/${doc.docId}`, {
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

  it("creates ZAR Stripe PaymentIntent, verifies webhook HMAC, and enforces EFT_SA payout balance", async () => {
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
        amountKz: 1500,
        currency: "zar",
      }),
    });
    assert.equal(piRes.status, 201);
    const pi = await piRes.json();
    assert.equal(pi.paymentIntentId, "pi_test_123");

    const badWh = await fetch(`${baseUrl}/v1/payments/stripe/webhook`, {
      method: "POST",
      headers: { "Stripe-Signature": "t=1,v1=deadbeef" },
      body: "{}",
    });
    assert.equal(badWh.status, 400);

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

    const overdraft = await fetch(`${baseUrl}/v1/payouts/request`, {
      method: "POST",
      headers: { Authorization: `Bearer ${OWNER_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        restaurantId: 42,
        restaurantName: "Braai & Table Sandton",
        amountKz: 2000,
        method: "EFT_SA",
        accountHint: "FNB 62819201928 (250655)",
      }),
    });
    assert.equal(overdraft.status, 409);

    const validPayout = await fetch(`${baseUrl}/v1/payouts/request`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${OWNER_TOKEN}`,
        "Content-Type": "application/json",
        "Idempotency-Key": "idem_po_1",
      },
      body: JSON.stringify({
        restaurantId: 42,
        restaurantName: "Braai & Table Sandton",
        amountKz: 1000,
        method: "EFT_SA",
        accountHint: "FNB 62819201928 (250655)",
      }),
    });
    assert.equal(validPayout.status, 201);
    const payoutBody = await validPayout.json();
    assert.equal(payoutBody.balance.availableKz, 500);

    const forbidTransition = await fetch(`${baseUrl}/v1/payouts/${payoutBody.payout.id}/transition`, {
      method: "POST",
      headers: { Authorization: `Bearer ${OWNER_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({ status: "PAID", payoutReference: "FAKE" }),
    });
    assert.equal(forbidTransition.status, 403);

    const okTransition = await fetch(`${baseUrl}/v1/payouts/${payoutBody.payout.id}/transition`, {
      method: "POST",
      headers: { Authorization: `Bearer ${ADMIN_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({ status: "PAID", payoutReference: "EFT-SA-777" }),
    });
    assert.equal(okTransition.status, 200);
    assert.equal((await okTransition.json()).payout.status, "PAID");
  });

  it("initiates PayFast & Ozow (ZA) and verifies signed ITN/hash webhooks", async () => {
    const pfInit = await fetch(`${baseUrl}/v1/payments/payfast/initiate`, {
      method: "POST",
      headers: { Authorization: `Bearer ${OTHER_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({ orderId: "ord_pf_1", restaurantId: 42, restaurantOwnerUid: "owner_1", amountKz: 450 }),
    });
    assert.equal(pfInit.status, 201);
    const pfBody = await pfInit.json();
    assert.equal(pfBody.paymentReference, "PF-ord_pf_1");
    assert.ok(pfBody.redirectUrl.startsWith("https://sandbox.payfast.co.za/"));

    const pfParams = {
      m_payment_id: "PF-ord_pf_1",
      pf_payment_id: "pf_evt_1",
      payment_status: "COMPLETE",
      amount_gross: "450.00",
    };
    const pfSig = signPayFastParams(pfParams, PF_PASSPHRASE);
    const pfWh = await fetch(`${baseUrl}/v1/payments/payfast/webhook`, {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams({ ...pfParams, signature: pfSig }).toString(),
    });
    assert.equal(pfWh.status, 200);
    assert.equal((await pfWh.json()).updated, true);

    const ozInit = await fetch(`${baseUrl}/v1/payments/ozow/initiate`, {
      method: "POST",
      headers: { Authorization: `Bearer ${OTHER_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({ orderId: "ord_oz_1", restaurantId: 42, restaurantOwnerUid: "owner_1", amountKz: 300 }),
    });
    assert.equal(ozInit.status, 201);
    const ozBody = await ozInit.json();
    assert.equal(ozBody.paymentReference, "OZ-ord_oz_1");

    const ozPayload = {
      SiteCode: "TST-TST-001",
      TransactionId: "oz_tx_1",
      TransactionReference: "OZ-ord_oz_1",
      Amount: "300.00",
      Status: "Complete",
      CurrencyCode: "ZAR",
      IsTest: "true",
      StatusMessage: "OK",
    };
    ozPayload.Hash = signOzowPayload(
      [ozPayload.SiteCode, ozPayload.TransactionId, ozPayload.TransactionReference, ozPayload.Amount, ozPayload.Status, "", "", "", "", "", ozPayload.CurrencyCode, ozPayload.IsTest, ozPayload.StatusMessage],
      OZOW_PRIVATE_KEY
    );
    const ozWh = await fetch(`${baseUrl}/v1/payments/ozow/webhook`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(ozPayload),
    });
    assert.equal(ozWh.status, 200);
    assert.equal((await ozWh.json()).updated, true);
  });

  it("initiates M-Pesa & e-Mola (MZ) and verifies HMAC webhooks", async () => {
    const mpInit = await fetch(`${baseUrl}/v1/payments/mpesa/initiate`, {
      method: "POST",
      headers: { Authorization: `Bearer ${OTHER_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({ orderId: "ord_mp_1", restaurantId: 42, restaurantOwnerUid: "owner_1", amountKz: 1200, customerPhone: "+258841234567" }),
    });
    assert.equal(mpInit.status, 201);
    const mpBody = await mpInit.json();
    assert.equal(mpBody.paymentReference, "MP-TX-001");

    const mpPayload = JSON.stringify({ eventId: "mp_evt_1", reference: "MP-TX-001", status: "PAID" });
    const mpSig = crypto.createHmac("sha256", MPESA_WH_SECRET).update(mpPayload).digest("hex");
    const mpWh = await fetch(`${baseUrl}/v1/payments/mpesa/webhook`, {
      method: "POST",
      headers: { "X-Pitaqui-Signature": `sha256=${mpSig}` },
      body: mpPayload,
    });
    assert.equal(mpWh.status, 200);
    assert.equal((await mpWh.json()).updated, true);

    const emInit = await fetch(`${baseUrl}/v1/payments/emola/initiate`, {
      method: "POST",
      headers: { Authorization: `Bearer ${OTHER_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({ orderId: "ord_em_1", restaurantId: 42, restaurantOwnerUid: "owner_1", amountKz: 850, customerPhone: "+258871234567" }),
    });
    assert.equal(emInit.status, 201);
    const emBody = await emInit.json();
    assert.equal(emBody.paymentReference, "EM-TX-001");

    const emPayload = JSON.stringify({ eventId: "em_evt_1", reference: "EM-TX-001", status: "PAID" });
    const emSig = crypto.createHmac("sha256", EMOLA_WH_SECRET).update(emPayload).digest("hex");
    const emWh = await fetch(`${baseUrl}/v1/payments/emola/webhook`, {
      method: "POST",
      headers: { "X-Pitaqui-Signature": `sha256=${emSig}` },
      body: emPayload,
    });
    assert.equal(emWh.status, 200);
    assert.equal((await emWh.json()).updated, true);
  });

  it("verifies legacy Multicaixa Express HMAC webhook signature", async () => {
    const payload = JSON.stringify({ eventId: "mcx_evt_1", reference: "MCX-123", status: "PAID" });
    const sig = crypto.createHmac("sha256", MCX_WH_SECRET).update(payload).digest("hex");
    const res = await fetch(`${baseUrl}/v1/payments/multicaixa/webhook`, {
      method: "POST",
      headers: { "X-Pitaqui-Signature": `sha256=${sig}` },
      body: payload,
    });
    assert.equal(res.status, 200);
  });

  it("uploads and serves valid PNG media while rejecting spoofed SVG/HTML", async () => {
    const validPng = Buffer.from([
      0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a,
      0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52,
    ]);
    const okRes = await fetch(`${baseUrl}/v1/media/upload`, {
      method: "POST",
      headers: { Authorization: `Bearer ${OWNER_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        restaurantId: 42,
        fileName: "dish.png",
        mimeType: "image/png",
        contentBase64: validPng.toString("base64"),
      }),
    });
    assert.equal(okRes.status, 201);
    const uploaded = await okRes.json();
    assert.ok(uploaded.mediaId.startsWith("img_"));
    assert.ok(uploaded.cloudUrl.endsWith(`/v1/media/${uploaded.mediaId}`));

    const getRes = await fetch(`${baseUrl}/v1/media/${uploaded.mediaId}`);
    assert.equal(getRes.status, 200);
    assert.equal(getRes.headers.get("content-type"), "image/png");
    assert.equal(getRes.headers.get("x-content-type-options"), "nosniff");
    const servedBytes = Buffer.from(await getRes.arrayBuffer());
    assert.deepEqual(servedBytes, validPng);

    const fakeSvgRes = await fetch(`${baseUrl}/v1/media/upload`, {
      method: "POST",
      headers: { Authorization: `Bearer ${OWNER_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        restaurantId: 42,
        fileName: "evil.png",
        mimeType: "image/png",
        contentBase64: Buffer.from("<svg><script>alert(1)</script></svg>").toString("base64"),
      }),
    });
    assert.equal(fakeSvgRes.status, 400);

    const svgMimeRes = await fetch(`${baseUrl}/v1/media/upload`, {
      method: "POST",
      headers: { Authorization: `Bearer ${OWNER_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        restaurantId: 42,
        fileName: "evil.svg",
        mimeType: "image/svg+xml",
        contentBase64: Buffer.from("<svg/>").toString("base64"),
      }),
    });
    assert.equal(svgMimeRes.status, 400);
  });

  it("serves Play Store legal Privacy Policy and Account Deletion HTML pages", async () => {
    const ppRes = await fetch(`${baseUrl}/legal/privacy-policy`);
    assert.equal(ppRes.status, 200);
    assert.ok(ppRes.headers.get("content-type").includes("text/html"));
    const ppHtml = await ppRes.text();
    assert.ok(ppHtml.includes("POPIA"));
    assert.ok(ppHtml.includes("Mozambique"));
    assert.ok(ppHtml.includes("APD"));

    const delRes = await fetch(`${baseUrl}/legal/account-deletion`);
    assert.equal(delRes.status, 200);
    assert.ok(delRes.headers.get("content-type").includes("text/html"));
    const delHtml = await delRes.text();
    assert.ok(delHtml.includes("Delete"));
    assert.ok(delHtml.includes("privacy@pitaqui.app"));
  });
});

