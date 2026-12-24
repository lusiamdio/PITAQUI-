import crypto from "node:crypto";
import { isValidCurrency } from "./security.mjs";

/**
 * Stripe REST API integration (reads STRIPE_SECRET_KEY exclusively from server process.env).
 */
export async function createStripePaymentIntent({
  stripeSecretKey,
  stripePublishableKey = "",
  amountMinorUnits,
  currency = "aoa",
  orderId,
  customerEmail = "",
  idempotencyKey,
  fetchImpl = fetch,
}) {
  if (!stripeSecretKey) {
    const err = new Error("Stripe is not configured on the backend server. Set STRIPE_SECRET_KEY in server environment.");
    err.statusCode = 503;
    throw err;
  }
  const cleanAmount = Math.round(Number(amountMinorUnits));
  if (!Number.isFinite(cleanAmount) || cleanAmount <= 0) {
    const err = new Error("Invalid payment amount");
    err.statusCode = 400;
    throw err;
  }
  if (!isValidCurrency(currency)) {
    const err = new Error("Unsupported payment currency");
    err.statusCode = 400;
    throw err;
  }

  const form = new URLSearchParams({
    amount: String(cleanAmount),
    currency: currency.toLowerCase(),
    "automatic_payment_methods[enabled]": "true",
    "metadata[orderId]": String(orderId || ""),
  });
  if (customerEmail) {
    form.set("receipt_email", customerEmail);
  }

  const res = await fetchImpl("https://api.stripe.com/v1/payment_intents", {
    method: "POST",
    headers: {
      Authorization: `Bearer ${stripeSecretKey}`,
      "Content-Type": "application/x-www-form-urlencoded",
      "Idempotency-Key": idempotencyKey || `order_${orderId}_${crypto.randomUUID()}`,
    },
    body: form.toString(),
  });
  const body = await res.json().catch(() => ({}));
  if (!res.ok) {
    const err = new Error(body?.error?.message || `Stripe error (HTTP ${res.status})`);
    err.statusCode = res.status >= 400 && res.status < 500 ? 400 : 502;
    throw err;
  }
  return {
    paymentIntentId: body.id,
    clientSecret: body.client_secret,
    publishableKey: stripePublishableKey,
    status: body.status,
  };
}

/**
 * Multicaixa Express / EMIS merchant API integration (server-side only).
 */
export async function initiateMulticaixaExpressPayment({
  apiBaseUrl,
  merchantId,
  apiKey,
  orderId,
  amountKz,
  customerPhone,
  fetchImpl = fetch,
}) {
  if (!apiBaseUrl || !merchantId || !apiKey) {
    const err = new Error(
      "Multicaixa Express merchant gateway is not configured on the backend server. Set MULTICAIXA_API_URL, MULTICAIXA_MERCHANT_ID, and MULTICAIXA_API_KEY."
    );
    err.statusCode = 503;
    throw err;
  }
  const cleanAmount = Math.round(Number(amountKz));
  if (!Number.isFinite(cleanAmount) || cleanAmount <= 0) {
    const err = new Error("Invalid Multicaixa amount");
    err.statusCode = 400;
    throw err;
  }
  const cleanPhone = String(customerPhone || "").replace(/[^0-9+]/g, "");
  if (cleanPhone.length < 9) {
    const err = new Error("Valid Angolan phone number is required for Multicaixa Express");
    err.statusCode = 400;
    throw err;
  }

  const parsedUrl = new URL(apiBaseUrl);
  if (parsedUrl.protocol !== "https:") {
    const err = new Error("MULTICAIXA_API_URL must use HTTPS");
    err.statusCode = 500;
    throw err;
  }

  const res = await fetchImpl(`${parsedUrl.origin}${parsedUrl.pathname.replace(/\/+$/, "")}/payments`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${apiKey}`,
      "Content-Type": "application/json",
      "X-Merchant-Id": merchantId,
    },
    body: JSON.stringify({
      merchantOrderId: String(orderId),
      amount: cleanAmount,
      currency: "AOA",
      msisdn: cleanPhone,
    }),
  });
  const body = await res.json().catch(() => ({}));
  if (!res.ok) {
    const err = new Error(body?.message || `Multicaixa Express error (HTTP ${res.status})`);
    err.statusCode = res.status >= 400 && res.status < 500 ? 400 : 502;
    throw err;
  }
  return {
    paymentReference: body.reference || body.id || "",
    status: body.status || "AWAITING_CONFIRMATION",
  };
}
