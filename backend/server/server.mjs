import fs from "node:fs";
import http from "node:http";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { FinanceLedger } from "./ledger.mjs";
import {
  createStripePaymentIntent,
  initiateEmolaMozPayment,
  initiateMpesaMozPayment,
  initiateMulticaixaExpressPayment,
  initiateOzowPayment,
  initiatePayFastPayment,
  verifyOzowNotificationHash,
  verifyPayFastSignature,
} from "./providers.mjs";
import {
  isAdminCaller,
  verifyFirebaseIdToken,
  verifyHmacWebhookSignature,
  verifyStripeWebhookSignature,
} from "./security.mjs";
import { ComplianceDocumentStore, MAX_COMPLIANCE_DOC_BYTES, MAX_MEDIA_BYTES } from "./storage.mjs";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const LEGAL_DIR = path.resolve(__dirname, "..", "legal");
const MAX_JSON_BYTES = 1024 * 1024; // 1 MB

function readRawBody(req, maxBytes) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let total = 0;
    req.on("data", (chunk) => {
      total += chunk.length;
      if (total > maxBytes) {
        const err = new Error("Payload too large");
        err.statusCode = 413;
        reject(err);
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on("end", () => resolve(Buffer.concat(chunks)));
    req.on("error", reject);
  });
}

function sendJson(res, statusCode, payload, corsOrigin = "") {
  const headers = {
    "Content-Type": "application/json; charset=utf-8",
    "X-Content-Type-Options": "nosniff",
    "Cache-Control": "no-store",
  };
  if (corsOrigin) {
    headers["Access-Control-Allow-Origin"] = corsOrigin;
    headers["Vary"] = "Origin";
  }
  res.writeHead(statusCode, headers);
  res.end(JSON.stringify(payload));
}

export function createPitaquiServer(options = {}) {
  const config = {
    firebaseProjectId: options.firebaseProjectId ?? process.env.FIREBASE_PROJECT_ID ?? "",
    adminEmails: (options.adminEmails ?? (process.env.ADMIN_EMAILS || "simao.lusimadio@gmail.com").split(","))
      .map((e) => e.trim().toLowerCase())
      .filter(Boolean),
    allowedOrigins: (options.allowedOrigins ?? (process.env.ALLOWED_ORIGINS || "").split(","))
      .map((o) => o.trim())
      .filter(Boolean),
    stripeSecretKey: options.stripeSecretKey ?? process.env.STRIPE_SECRET_KEY ?? "",
    stripePublishableKey: options.stripePublishableKey ?? process.env.STRIPE_PUBLISHABLE_KEY ?? "",
    stripeWebhookSecret: options.stripeWebhookSecret ?? process.env.STRIPE_WEBHOOK_SECRET ?? "",
    payfastMerchantId: options.payfastMerchantId ?? process.env.PAYFAST_MERCHANT_ID ?? "",
    payfastMerchantKey: options.payfastMerchantKey ?? process.env.PAYFAST_MERCHANT_KEY ?? "",
    payfastPassphrase: options.payfastPassphrase ?? process.env.PAYFAST_PASSPHRASE ?? "",
    payfastSandbox: Boolean(options.payfastSandbox ?? (process.env.PAYFAST_SANDBOX === "true")),
    ozowSiteCode: options.ozowSiteCode ?? process.env.OZOW_SITE_CODE ?? "",
    ozowApiKey: options.ozowApiKey ?? process.env.OZOW_API_KEY ?? "",
    ozowPrivateKey: options.ozowPrivateKey ?? process.env.OZOW_PRIVATE_KEY ?? "",
    ozowSandbox: Boolean(options.ozowSandbox ?? (process.env.OZOW_SANDBOX === "true")),
    mpesaApiUrl: options.mpesaApiUrl ?? process.env.MPESA_API_URL ?? "",
    mpesaApiKey: options.mpesaApiKey ?? process.env.MPESA_API_KEY ?? "",
    mpesaPublicKey: options.mpesaPublicKey ?? process.env.MPESA_PUBLIC_KEY ?? "",
    mpesaServiceProviderCode: options.mpesaServiceProviderCode ?? process.env.MPESA_SERVICE_PROVIDER_CODE ?? "",
    mpesaWebhookSecret: options.mpesaWebhookSecret ?? process.env.MPESA_WEBHOOK_SECRET ?? "",
    emolaApiUrl: options.emolaApiUrl ?? process.env.EMOLA_API_URL ?? "",
    emolaMerchantId: options.emolaMerchantId ?? process.env.EMOLA_MERCHANT_ID ?? "",
    emolaApiKey: options.emolaApiKey ?? process.env.EMOLA_API_KEY ?? "",
    emolaWebhookSecret: options.emolaWebhookSecret ?? process.env.EMOLA_WEBHOOK_SECRET ?? "",
    multicaixaApiUrl: options.multicaixaApiUrl ?? process.env.MULTICAIXA_API_URL ?? "",
    multicaixaMerchantId: options.multicaixaMerchantId ?? process.env.MULTICAIXA_MERCHANT_ID ?? "",
    multicaixaApiKey: options.multicaixaApiKey ?? process.env.MULTICAIXA_API_KEY ?? "",
    multicaixaWebhookSecret: options.multicaixaWebhookSecret ?? process.env.MULTICAIXA_WEBHOOK_SECRET ?? "",
    publicBaseUrl: options.publicBaseUrl ?? process.env.PUBLIC_BASE_URL ?? "",
    storageDir: options.storageDir ?? process.env.COMPLIANCE_STORAGE_DIR ?? path.join(__dirname, "uploads"),
  };

  const docStore = options.docStore ?? new ComplianceDocumentStore({
    storageDir: config.storageDir,
    publicBaseUrl: config.publicBaseUrl,
  });
  const ledger = options.ledger ?? new FinanceLedger();
  const verifyToken = options.verifyToken ?? ((token) => verifyFirebaseIdToken(token, config.firebaseProjectId));
  const fetchImpl = options.fetchImpl ?? fetch;

  async function requireAuth(req) {
    const authHeader = req.headers.authorization || "";
    const match = authHeader.match(/^Bearer\s+(.+)$/i);
    if (!match) {
      const err = new Error("Missing Bearer authorization token");
      err.statusCode = 401;
      throw err;
    }
    try {
      return await verifyToken(match[1].trim());
    } catch (e) {
      const err = new Error(e.message || "Invalid authentication token");
      err.statusCode = 401;
      throw err;
    }
  }

  function resolveCorsOrigin(req) {
    const origin = req.headers.origin;
    if (!origin) return "";
    return config.allowedOrigins.includes(origin) ? origin : "";
  }

  const server = http.createServer(async (req, res) => {
    const corsOrigin = resolveCorsOrigin(req);
    const url = new URL(req.url || "/", "http://127.0.0.1");
    const method = (req.method || "GET").toUpperCase();

    if (method === "OPTIONS") {
      if (!corsOrigin) {
        res.writeHead(403);
        res.end();
        return;
      }
      res.writeHead(204, {
        "Access-Control-Allow-Origin": corsOrigin,
        "Access-Control-Allow-Methods": "GET,POST,OPTIONS",
        "Access-Control-Allow-Headers": "Authorization,Content-Type,Idempotency-Key",
        Vary: "Origin",
      });
      res.end();
      return;
    }

    try {
      // 1. Health check (booleans only — never exposes secret values)
      if (method === "GET" && url.pathname === "/v1/health") {
        sendJson(
          res,
          200,
          {
            ok: true,
            stripeConfigured: Boolean(config.stripeSecretKey),
            stripeWebhookConfigured: Boolean(config.stripeWebhookSecret),
            payfastConfigured: Boolean(config.payfastMerchantId && config.payfastMerchantKey),
            ozowConfigured: Boolean(config.ozowSiteCode && config.ozowApiKey && config.ozowPrivateKey),
            mpesaConfigured: Boolean(config.mpesaApiUrl && config.mpesaApiKey && config.mpesaServiceProviderCode),
            emolaConfigured: Boolean(config.emolaApiUrl && config.emolaMerchantId && config.emolaApiKey),
            multicaixaConfigured: Boolean(config.multicaixaApiUrl && config.multicaixaMerchantId && config.multicaixaApiKey),
            firebaseAuthConfigured: Boolean(config.firebaseProjectId),
            storageReady: true,
          },
          corsOrigin
        );
        return;
      }

      // 1b. Hosted Play Store Legal Pages (Privacy Policy & Account Deletion)
      if (method === "GET" && (url.pathname === "/legal/privacy-policy" || url.pathname === "/legal/account-deletion")) {
        const fileName = url.pathname === "/legal/privacy-policy" ? "privacy-policy.html" : "account-deletion.html";
        const htmlPath = path.join(LEGAL_DIR, fileName);
        if (!fs.existsSync(htmlPath)) {
          sendJson(res, 404, { error: "Legal page not found" }, corsOrigin);
          return;
        }
        const html = fs.readFileSync(htmlPath);
        res.writeHead(200, {
          "Content-Type": "text/html; charset=utf-8",
          "Content-Length": html.length,
          "X-Content-Type-Options": "nosniff",
          "Cache-Control": "public, max-age=3600",
        });
        res.end(html);
        return;
      }

      // 2. Stripe Webhook (HMAC signature verified, raw body)
      if (method === "POST" && url.pathname === "/v1/payments/stripe/webhook") {
        const rawBody = await readRawBody(req, MAX_JSON_BYTES);
        const sig = req.headers["stripe-signature"];
        if (!verifyStripeWebhookSignature(rawBody, sig, config.stripeWebhookSecret)) {
          sendJson(res, 400, { error: "Invalid Stripe webhook signature" });
          return;
        }
        const event = JSON.parse(rawBody.toString("utf8"));
        const intentId = event?.data?.object?.id;
        let mappedStatus = null;
        if (event.type === "payment_intent.succeeded") mappedStatus = "PAID";
        else if (event.type === "payment_intent.payment_failed") mappedStatus = "PENDING";
        else if (event.type === "charge.refunded") mappedStatus = "REFUNDED";

        if (mappedStatus && intentId) {
          const result = ledger.markOrderPaymentByProviderId(intentId, mappedStatus, event.id);
          sendJson(res, 200, { received: true, duplicate: result.duplicate, updated: Boolean(result.order) });
          return;
        }
        sendJson(res, 200, { received: true, ignored: true });
        return;
      }

      // 3a. PayFast South Africa ITN Webhook (MD5 signature verified)
      if (method === "POST" && url.pathname === "/v1/payments/payfast/webhook") {
        const rawBody = await readRawBody(req, MAX_JSON_BYTES);
        const formParams = Object.fromEntries(new URLSearchParams(rawBody.toString("utf8")).entries());
        if (!verifyPayFastSignature(formParams, config.payfastPassphrase)) {
          sendJson(res, 400, { error: "Invalid PayFast ITN signature" });
          return;
        }
        const ref = String(formParams.m_payment_id || "");
        const pfStatus = String(formParams.payment_status || "").toUpperCase();
        const mappedStatus = pfStatus === "COMPLETE" ? "PAID" : pfStatus === "CANCELLED" ? "PENDING" : null;
        if (ref && mappedStatus) {
          const result = ledger.markOrderPaymentByProviderId(ref, mappedStatus, formParams.pf_payment_id || ref);
          sendJson(res, 200, { received: true, duplicate: result.duplicate, updated: Boolean(result.order) });
          return;
        }
        sendJson(res, 200, { received: true, ignored: true });
        return;
      }

      // 3b. Ozow Instant EFT Webhook (SHA-512 hash verified)
      if (method === "POST" && url.pathname === "/v1/payments/ozow/webhook") {
        const rawBody = await readRawBody(req, MAX_JSON_BYTES);
        const payload = JSON.parse(rawBody.toString("utf8"));
        if (!verifyOzowNotificationHash(payload, config.ozowPrivateKey)) {
          sendJson(res, 400, { error: "Invalid Ozow notification hash" });
          return;
        }
        const ref = String(payload.TransactionReference || "");
        const ozStatus = String(payload.Status || "").toUpperCase();
        const mappedStatus = ozStatus === "COMPLETE" ? "PAID" : (ozStatus === "CANCELLED" || ozStatus === "ERROR") ? "PENDING" : null;
        if (ref && mappedStatus) {
          const result = ledger.markOrderPaymentByProviderId(ref, mappedStatus, payload.TransactionId || ref);
          sendJson(res, 200, { received: true, duplicate: result.duplicate, updated: Boolean(result.order) });
          return;
        }
        sendJson(res, 200, { received: true, ignored: true });
        return;
      }

      // 3c. Vodacom M-Pesa Mozambique Webhook (HMAC signature verified)
      if (method === "POST" && url.pathname === "/v1/payments/mpesa/webhook") {
        const rawBody = await readRawBody(req, MAX_JSON_BYTES);
        const sig = req.headers["x-pitaqui-signature"];
        if (!verifyHmacWebhookSignature(rawBody, sig, config.mpesaWebhookSecret)) {
          sendJson(res, 400, { error: "Invalid M-Pesa webhook signature" });
          return;
        }
        const event = JSON.parse(rawBody.toString("utf8"));
        const ref = String(event?.reference || event?.output_TransactionID || "");
        const nextStatus = event?.status === "PAID" ? "PAID" : event?.status === "FAILED" ? "PENDING" : null;
        if (ref && nextStatus) {
          const result = ledger.markOrderPaymentByProviderId(ref, nextStatus, event?.eventId || ref);
          sendJson(res, 200, { received: true, duplicate: result.duplicate, updated: Boolean(result.order) });
          return;
        }
        sendJson(res, 200, { received: true, ignored: true });
        return;
      }

      // 3d. Movitel e-Mola Mozambique Webhook (HMAC signature verified)
      if (method === "POST" && url.pathname === "/v1/payments/emola/webhook") {
        const rawBody = await readRawBody(req, MAX_JSON_BYTES);
        const sig = req.headers["x-pitaqui-signature"];
        if (!verifyHmacWebhookSignature(rawBody, sig, config.emolaWebhookSecret)) {
          sendJson(res, 400, { error: "Invalid e-Mola webhook signature" });
          return;
        }
        const event = JSON.parse(rawBody.toString("utf8"));
        const ref = String(event?.reference || "");
        const nextStatus = event?.status === "PAID" ? "PAID" : event?.status === "FAILED" ? "PENDING" : null;
        if (ref && nextStatus) {
          const result = ledger.markOrderPaymentByProviderId(ref, nextStatus, event?.eventId || ref);
          sendJson(res, 200, { received: true, duplicate: result.duplicate, updated: Boolean(result.order) });
          return;
        }
        sendJson(res, 200, { received: true, ignored: true });
        return;
      }

      // 3e. Legacy Multicaixa Express Webhook (HMAC signature verified)
      if (method === "POST" && url.pathname === "/v1/payments/multicaixa/webhook") {
        const rawBody = await readRawBody(req, MAX_JSON_BYTES);
        const sig = req.headers["x-pitaqui-signature"];
        if (!verifyHmacWebhookSignature(rawBody, sig, config.multicaixaWebhookSecret)) {
          sendJson(res, 400, { error: "Invalid Multicaixa webhook signature" });
          return;
        }
        const event = JSON.parse(rawBody.toString("utf8"));
        const ref = String(event?.reference || "");
        const nextStatus = event?.status === "PAID" ? "PAID" : event?.status === "FAILED" ? "PENDING" : null;
        if (ref && nextStatus) {
          const result = ledger.markOrderPaymentByProviderId(ref, nextStatus, event?.eventId || ref);
          sendJson(res, 200, { received: true, duplicate: result.duplicate, updated: Boolean(result.order) });
          return;
        }
        sendJson(res, 200, { received: true, ignored: true });
        return;
      }

      // 4. Stripe PaymentIntent creation (authenticated, server secret only)
      if (method === "POST" && url.pathname === "/v1/payments/stripe/payment-intent") {
        const caller = await requireAuth(req);
        const body = JSON.parse((await readRawBody(req, MAX_JSON_BYTES)).toString("utf8"));
        const orderId = String(body.orderId || "").trim();
        const restaurantId = Number(body.restaurantId);
        const restaurantOwnerUid = String(body.restaurantOwnerUid || "").trim();
        const amountKz = Math.round(Number(body.amountKz));
        const currency = String(body.currency || "zar").toLowerCase();
        if (!orderId || !Number.isInteger(restaurantId) || restaurantId <= 0 || amountKz <= 0) {
          sendJson(res, 400, { error: "orderId, restaurantId, and positive amountKz are required" }, corsOrigin);
          return;
        }
        const intent = await createStripePaymentIntent({
          stripeSecretKey: config.stripeSecretKey,
          stripePublishableKey: config.stripePublishableKey,
          amountMinorUnits: amountKz,
          currency,
          orderId,
          customerEmail: caller.email,
          idempotencyKey: req.headers["idempotency-key"] || `pi_${orderId}`,
          fetchImpl,
        });
        ledger.recordOrder({
          orderId,
          userId: caller.uid,
          restaurantId,
          restaurantOwnerUid,
          totalKz: amountKz,
          currency,
          paymentMethod: "CARD",
          paymentStatus: "AWAITING_CONFIRMATION",
          providerPaymentId: intent.paymentIntentId,
        });
        sendJson(res, 201, intent, corsOrigin);
        return;
      }

      // 4a. PayFast South Africa initiation (authenticated)
      if (method === "POST" && url.pathname === "/v1/payments/payfast/initiate") {
        const caller = await requireAuth(req);
        const body = JSON.parse((await readRawBody(req, MAX_JSON_BYTES)).toString("utf8"));
        const orderId = String(body.orderId || "").trim();
        const restaurantId = Number(body.restaurantId);
        const restaurantOwnerUid = String(body.restaurantOwnerUid || "").trim();
        const amountKz = Math.round(Number(body.amountKz));
        if (!orderId || !Number.isInteger(restaurantId) || restaurantId <= 0 || amountKz <= 0) {
          sendJson(res, 400, { error: "orderId, restaurantId, and positive amountKz are required" }, corsOrigin);
          return;
        }
        const initiated = initiatePayFastPayment({
          merchantId: config.payfastMerchantId,
          merchantKey: config.payfastMerchantKey,
          passphrase: config.payfastPassphrase,
          sandbox: config.payfastSandbox,
          publicBaseUrl: config.publicBaseUrl,
          orderId,
          amountZar: amountKz,
          itemName: body.itemName || `PITAQUI Order ${orderId}`,
          customerEmail: caller.email,
        });
        ledger.recordOrder({
          orderId,
          userId: caller.uid,
          restaurantId,
          restaurantOwnerUid,
          totalKz: amountKz,
          currency: "ZAR",
          paymentMethod: "PAYFAST",
          paymentStatus: initiated.status,
          paymentReference: initiated.paymentReference,
          providerPaymentId: initiated.paymentReference,
        });
        sendJson(res, 201, initiated, corsOrigin);
        return;
      }

      // 4b. Ozow Instant EFT South Africa initiation (authenticated)
      if (method === "POST" && url.pathname === "/v1/payments/ozow/initiate") {
        const caller = await requireAuth(req);
        const body = JSON.parse((await readRawBody(req, MAX_JSON_BYTES)).toString("utf8"));
        const orderId = String(body.orderId || "").trim();
        const restaurantId = Number(body.restaurantId);
        const restaurantOwnerUid = String(body.restaurantOwnerUid || "").trim();
        const amountKz = Math.round(Number(body.amountKz));
        if (!orderId || !Number.isInteger(restaurantId) || restaurantId <= 0 || amountKz <= 0) {
          sendJson(res, 400, { error: "orderId, restaurantId, and positive amountKz are required" }, corsOrigin);
          return;
        }
        const initiated = await initiateOzowPayment({
          siteCode: config.ozowSiteCode,
          apiKey: config.ozowApiKey,
          privateKey: config.ozowPrivateKey,
          sandbox: config.ozowSandbox,
          publicBaseUrl: config.publicBaseUrl,
          orderId,
          amountZar: amountKz,
          fetchImpl,
        });
        ledger.recordOrder({
          orderId,
          userId: caller.uid,
          restaurantId,
          restaurantOwnerUid,
          totalKz: amountKz,
          currency: "ZAR",
          paymentMethod: "OZOW",
          paymentStatus: initiated.status,
          paymentReference: initiated.paymentReference,
          providerPaymentId: initiated.paymentReference,
        });
        sendJson(res, 201, initiated, corsOrigin);
        return;
      }

      // 4c. Vodacom M-Pesa Mozambique initiation (authenticated)
      if (method === "POST" && url.pathname === "/v1/payments/mpesa/initiate") {
        const caller = await requireAuth(req);
        const body = JSON.parse((await readRawBody(req, MAX_JSON_BYTES)).toString("utf8"));
        const orderId = String(body.orderId || "").trim();
        const restaurantId = Number(body.restaurantId);
        const restaurantOwnerUid = String(body.restaurantOwnerUid || "").trim();
        const amountKz = Math.round(Number(body.amountKz));
        const customerPhone = String(body.customerPhone || "");
        if (!orderId || !Number.isInteger(restaurantId) || restaurantId <= 0 || amountKz <= 0) {
          sendJson(res, 400, { error: "orderId, restaurantId, and positive amountKz are required" }, corsOrigin);
          return;
        }
        const initiated = await initiateMpesaMozPayment({
          apiBaseUrl: config.mpesaApiUrl,
          apiKey: config.mpesaApiKey,
          publicKey: config.mpesaPublicKey,
          serviceProviderCode: config.mpesaServiceProviderCode,
          orderId,
          amountMzn: amountKz,
          customerPhone,
          fetchImpl,
        });
        ledger.recordOrder({
          orderId,
          userId: caller.uid,
          restaurantId,
          restaurantOwnerUid,
          totalKz: amountKz,
          currency: "MZN",
          paymentMethod: "MPESA",
          paymentStatus: initiated.status,
          paymentReference: initiated.paymentReference,
          providerPaymentId: initiated.paymentReference,
        });
        sendJson(res, 201, initiated, corsOrigin);
        return;
      }

      // 4d. Movitel e-Mola Mozambique initiation (authenticated)
      if (method === "POST" && url.pathname === "/v1/payments/emola/initiate") {
        const caller = await requireAuth(req);
        const body = JSON.parse((await readRawBody(req, MAX_JSON_BYTES)).toString("utf8"));
        const orderId = String(body.orderId || "").trim();
        const restaurantId = Number(body.restaurantId);
        const restaurantOwnerUid = String(body.restaurantOwnerUid || "").trim();
        const amountKz = Math.round(Number(body.amountKz));
        const customerPhone = String(body.customerPhone || "");
        if (!orderId || !Number.isInteger(restaurantId) || restaurantId <= 0 || amountKz <= 0) {
          sendJson(res, 400, { error: "orderId, restaurantId, and positive amountKz are required" }, corsOrigin);
          return;
        }
        const initiated = await initiateEmolaMozPayment({
          apiBaseUrl: config.emolaApiUrl,
          merchantId: config.emolaMerchantId,
          apiKey: config.emolaApiKey,
          orderId,
          amountMzn: amountKz,
          customerPhone,
          fetchImpl,
        });
        ledger.recordOrder({
          orderId,
          userId: caller.uid,
          restaurantId,
          restaurantOwnerUid,
          totalKz: amountKz,
          currency: "MZN",
          paymentMethod: "EMOLA",
          paymentStatus: initiated.status,
          paymentReference: initiated.paymentReference,
          providerPaymentId: initiated.paymentReference,
        });
        sendJson(res, 201, initiated, corsOrigin);
        return;
      }

      // 5. Legacy Multicaixa Express payment initiation (authenticated, server secret only)
      if (method === "POST" && url.pathname === "/v1/payments/multicaixa/initiate") {
        const caller = await requireAuth(req);
        const body = JSON.parse((await readRawBody(req, MAX_JSON_BYTES)).toString("utf8"));
        const orderId = String(body.orderId || "").trim();
        const restaurantId = Number(body.restaurantId);
        const restaurantOwnerUid = String(body.restaurantOwnerUid || "").trim();
        const amountKz = Math.round(Number(body.amountKz));
        const customerPhone = String(body.customerPhone || "");
        if (!orderId || !Number.isInteger(restaurantId) || restaurantId <= 0 || amountKz <= 0) {
          sendJson(res, 400, { error: "orderId, restaurantId, and positive amountKz are required" }, corsOrigin);
          return;
        }
        const initiated = await initiateMulticaixaExpressPayment({
          apiBaseUrl: config.multicaixaApiUrl,
          merchantId: config.multicaixaMerchantId,
          apiKey: config.multicaixaApiKey,
          orderId,
          amountKz,
          customerPhone,
          fetchImpl,
        });
        ledger.recordOrder({
          orderId,
          userId: caller.uid,
          restaurantId,
          restaurantOwnerUid,
          totalKz: amountKz,
          currency: "AOA",
          paymentMethod: "MULTICAIXA_EXPRESS",
          paymentStatus: initiated.status,
          paymentReference: initiated.paymentReference,
          providerPaymentId: initiated.paymentReference,
        });
        sendJson(res, 201, initiated, corsOrigin);
        return;
      }

      // 5b. Upload public dish/storefront photo (JPEG/PNG/WEBP, authenticated)
      if (method === "POST" && url.pathname === "/v1/media/upload") {
        const caller = await requireAuth(req);
        const body = JSON.parse((await readRawBody(req, Math.ceil(MAX_MEDIA_BYTES * 1.4))).toString("utf8"));
        const bytes = Buffer.from(String(body.contentBase64 || ""), "base64");
        const saved = docStore.saveMedia({
          ownerUid: caller.uid,
          restaurantId: body.restaurantId,
          fileName: body.fileName,
          mimeType: body.mimeType,
          bytes,
        });
        sendJson(res, 201, saved, corsOrigin);
        return;
      }

      // 5c. Serve public dish/storefront photo
      const mediaMatch = url.pathname.match(/^\/v1\/media\/([a-zA-Z0-9_-]+)$/);
      if (method === "GET" && mediaMatch) {
        const found = docStore.getMedia(mediaMatch[1]);
        if (!found) {
          sendJson(res, 404, { error: "Media asset not found" }, corsOrigin);
          return;
        }
        res.writeHead(200, {
          "Content-Type": found.record.mimeType,
          "Content-Length": found.bytes.length,
          "X-Content-Type-Options": "nosniff",
          "Cache-Control": "public, max-age=31536000, immutable",
          ...(corsOrigin ? { "Access-Control-Allow-Origin": corsOrigin, Vary: "Origin" } : {}),
        });
        res.end(found.bytes);
        return;
      }

      // 6. Upload partner compliance document (base64 JSON or binary, authenticated)
      if (method === "POST" && url.pathname === "/v1/compliance-docs/upload") {
        const caller = await requireAuth(req);
        const body = JSON.parse((await readRawBody(req, Math.ceil(MAX_COMPLIANCE_DOC_BYTES * 1.4))).toString("utf8"));
        const bytes = Buffer.from(String(body.contentBase64 || ""), "base64");
        const saved = docStore.saveDocument({
          ownerUid: caller.uid,
          restaurantId: body.restaurantId,
          docType: body.docType,
          fileName: body.fileName,
          mimeType: body.mimeType,
          bytes,
        });
        sendJson(res, 201, saved, corsOrigin);
        return;
      }

      // 7. Download partner compliance document (owner or verified admin ONLY)
      const docMatch = url.pathname.match(/^\/v1\/compliance-docs\/([a-zA-Z0-9_-]+)$/);
      if (method === "GET" && docMatch) {
        const caller = await requireAuth(req);
        const admin = isAdminCaller(caller, config.adminEmails);
        const found = docStore.getDocumentForCaller(docMatch[1], caller.uid, admin);
        if (!found) {
          sendJson(res, 404, { error: "Compliance document not found" }, corsOrigin);
          return;
        }
        res.writeHead(200, {
          "Content-Type": found.record.mimeType,
          "Content-Length": found.bytes.length,
          "Content-Disposition": `attachment; filename="${found.record.fileName}"`,
          "X-Content-Type-Options": "nosniff",
          "Cache-Control": "private, max-age=300",
          ...(corsOrigin ? { "Access-Control-Allow-Origin": corsOrigin, Vary: "Origin" } : {}),
        });
        res.end(found.bytes);
        return;
      }

      // 8. Server-verified payout request (recomputes balance & prevents overdraft)
      if (method === "POST" && url.pathname === "/v1/payouts/request") {
        const caller = await requireAuth(req);
        const body = JSON.parse((await readRawBody(req, MAX_JSON_BYTES)).toString("utf8"));
        const result = ledger.requestPayout({
          restaurantId: body.restaurantId,
          restaurantOwnerUid: caller.uid,
          restaurantName: body.restaurantName,
          amountKz: body.amountKz,
          method: body.method,
          accountHint: body.accountHint,
          notes: body.notes,
          requestedByUid: caller.uid,
          idempotencyKey: req.headers["idempotency-key"] || "",
        });
        sendJson(res, result.duplicate ? 200 : 201, result, corsOrigin);
        return;
      }

      // 9. Admin payout approval / paid / reject transition
      const payoutMatch = url.pathname.match(/^\/v1\/payouts\/([a-zA-Z0-9_-]+)\/transition$/);
      if (method === "POST" && payoutMatch) {
        const caller = await requireAuth(req);
        if (!isAdminCaller(caller, config.adminEmails)) {
          sendJson(res, 403, { error: "Admin access required" }, corsOrigin);
          return;
        }
        const body = JSON.parse((await readRawBody(req, MAX_JSON_BYTES)).toString("utf8"));
        const updated = ledger.transitionPayout({
          payoutId: payoutMatch[1],
          nextStatus: String(body.status || "").toUpperCase(),
          payoutReference: body.payoutReference || "",
          adminNote: body.adminNote || "",
          adminUid: caller.uid,
        });
        sendJson(res, 200, { payout: updated }, corsOrigin);
        return;
      }

      sendJson(res, 404, { error: "Not found" }, corsOrigin);
    } catch (err) {
      const code = Number(err?.statusCode) || 500;
      const payload = { error: code >= 500 ? "Internal server error" : err.message };
      if (code === 409 && typeof err.availableKz === "number") {
        payload.availableKz = err.availableKz;
      }
      if (code >= 500 && err?.statusCode === 503) {
        payload.error = err.message;
      }
      sendJson(res, code, payload, corsOrigin);
    }
  });

  return { server, docStore, ledger, config };
}

const isMain = process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url);
if (isMain) {
  const port = Number(process.env.PORT || 8080);
  const { server } = createPitaquiServer();
  server.listen(port, () => {
    console.log(`PITAQUI backend listening on port ${port}`);
  });
}
