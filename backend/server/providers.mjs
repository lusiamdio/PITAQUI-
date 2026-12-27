import crypto from "node:crypto";
import { isValidCurrency } from "./security.mjs";

function timingSafeHexEqual(a, b) {
  const bufA = Buffer.from(String(a || "").toLowerCase(), "utf8");
  const bufB = Buffer.from(String(b || "").toLowerCase(), "utf8");
  if (bufA.length === 0 || bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
}

function encodePayFastParam(value) {
  return encodeURIComponent(String(value ?? "").trim()).replace(/%20/g, "+");
}

/**
 * Generates an MD5 signature matching the PayFast South Africa ITN / form spec.
 */
export function signPayFastParams(params, passphrase = "") {
  const pairs = [];
  for (const [k, v] of Object.entries(params)) {
    if (k === "signature" || v === undefined || v === null || String(v).trim() === "") continue;
    pairs.push(`${k}=${encodePayFastParam(v)}`);
  }
  if (passphrase && String(passphrase).trim() !== "") {
    pairs.push(`passphrase=${encodePayFastParam(passphrase)}`);
  }
  return crypto.createHash("md5").update(pairs.join("&"), "utf8").digest("hex");
}

export function verifyPayFastSignature(params, passphrase = "") {
  if (!params || !params.signature) return false;
  const expected = signPayFastParams(params, passphrase);
  return timingSafeHexEqual(expected, params.signature);
}

/**
 * Generates a SHA-512 hash check matching the Ozow Instant EFT South Africa spec.
 */
export function signOzowPayload(orderedValues, privateKey) {
  const joined = orderedValues.map((v) => String(v ?? "")).join("") + String(privateKey || "");
  return crypto.createHash("sha512").update(joined.toLowerCase(), "utf8").digest("hex");
}

export function verifyOzowNotificationHash(payload, privateKey) {
  if (!privateKey || !payload || !payload.Hash) return false;
  const expected = signOzowPayload(
    [
      payload.SiteCode,
      payload.TransactionId,
      payload.TransactionReference,
      payload.Amount,
      payload.Status,
      payload.Optional1 || "",
      payload.Optional2 || "",
      payload.Optional3 || "",
      payload.Optional4 || "",
      payload.Optional5 || "",
      payload.CurrencyCode,
      payload.IsTest,
      payload.StatusMessage || "",
    ],
    privateKey
  );
  return timingSafeHexEqual(expected, payload.Hash);
}

/**
 * Stripe REST API integration (reads STRIPE_SECRET_KEY exclusively from server process.env).
 */
export async function createStripePaymentIntent({
  stripeSecretKey,
  stripePublishableKey = "",
  amountMinorUnits,
  currency = "zar",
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
 * PayFast South Africa (ZAR) signed checkout initiation (server-side only).
 */
export function initiatePayFastPayment({
  merchantId,
  merchantKey,
  passphrase = "",
  sandbox = false,
  publicBaseUrl = "",
  orderId,
  amountZar,
  itemName = "PITAQUI Order",
  customerEmail = "",
}) {
  if (!merchantId || !merchantKey) {
    const err = new Error(
      "PayFast South Africa is not configured on the backend server. Set PAYFAST_MERCHANT_ID and PAYFAST_MERCHANT_KEY."
    );
    err.statusCode = 503;
    throw err;
  }
  const cleanAmount = Number(amountZar);
  if (!Number.isFinite(cleanAmount) || cleanAmount <= 0) {
    const err = new Error("Invalid PayFast ZAR amount");
    err.statusCode = 400;
    throw err;
  }
  const ref = `PF-${String(orderId).replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 32)}`;
  const params = {
    merchant_id: merchantId,
    merchant_key: merchantKey,
    m_payment_id: ref,
    amount: cleanAmount.toFixed(2),
    item_name: String(itemName || "PITAQUI Order").slice(0, 100),
  };
  if (publicBaseUrl && publicBaseUrl.startsWith("https://")) {
    params.notify_url = `${publicBaseUrl.replace(/\/+$/, "")}/v1/payments/payfast/webhook`;
  }
  if (customerEmail) {
    params.email_address = String(customerEmail).trim().slice(0, 100);
  }
  const signature = signPayFastParams(params, passphrase);
  const endpoint = sandbox
    ? "https://sandbox.payfast.co.za/eng/process"
    : "https://www.payfast.co.za/eng/process";
  const query = new URLSearchParams({ ...params, signature }).toString();
  return {
    paymentReference: ref,
    redirectUrl: `${endpoint}?${query}`,
    status: "AWAITING_CONFIRMATION",
  };
}

/**
 * Ozow Instant EFT South Africa (ZAR) payment request (server-side only).
 */
export async function initiateOzowPayment({
  siteCode,
  apiKey,
  privateKey,
  sandbox = false,
  publicBaseUrl = "",
  orderId,
  amountZar,
  fetchImpl = fetch,
}) {
  if (!siteCode || !apiKey || !privateKey) {
    const err = new Error(
      "Ozow Instant EFT is not configured on the backend server. Set OZOW_SITE_CODE, OZOW_API_KEY, and OZOW_PRIVATE_KEY."
    );
    err.statusCode = 503;
    throw err;
  }
  const cleanAmount = Number(amountZar);
  if (!Number.isFinite(cleanAmount) || cleanAmount <= 0) {
    const err = new Error("Invalid Ozow ZAR amount");
    err.statusCode = 400;
    throw err;
  }
  const ref = `OZ-${String(orderId).replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 32)}`;
  const notifyUrl = publicBaseUrl && publicBaseUrl.startsWith("https://")
    ? `${publicBaseUrl.replace(/\/+$/, "")}/v1/payments/ozow/webhook`
    : "";
  const amountStr = cleanAmount.toFixed(2);
  const isTest = Boolean(sandbox);
  const hashCheck = signOzowPayload(
    [siteCode, "ZA", "ZAR", amountStr, ref, ref, "", "", "", "", "", "", "", "", "", notifyUrl, String(isTest)],
    privateKey
  );
  const res = await fetchImpl("https://api.ozow.com/postpaymentrequest", {
    method: "POST",
    headers: {
      ApiKey: apiKey,
      Accept: "application/json",
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      countryCode: "ZA",
      currencyCode: "ZAR",
      amount: amountStr,
      transactionReference: ref,
      bankReference: ref,
      siteCode,
      notifyUrl,
      isTest,
      hashCheck,
    }),
  });
  const body = await res.json().catch(() => ({}));
  if (!res.ok) {
    const err = new Error(body?.errorMessage || `Ozow error (HTTP ${res.status})`);
    err.statusCode = res.status >= 400 && res.status < 500 ? 400 : 502;
    throw err;
  }
  return {
    paymentReference: body.paymentRequestId || ref,
    redirectUrl: body.url || "",
    status: "AWAITING_CONFIRMATION",
  };
}

/**
 * Vodacom M-Pesa Mozambique (MZN) C2B payment initiation (server-side only).
 */
export async function initiateMpesaMozPayment({
  apiBaseUrl,
  apiKey,
  publicKey,
  serviceProviderCode,
  orderId,
  amountMzn,
  customerPhone,
  fetchImpl = fetch,
}) {
  if (!apiBaseUrl || !apiKey || !serviceProviderCode) {
    const err = new Error(
      "Vodacom M-Pesa Mozambique is not configured on the backend server. Set MPESA_API_URL, MPESA_API_KEY, and MPESA_SERVICE_PROVIDER_CODE."
    );
    err.statusCode = 503;
    throw err;
  }
  const cleanAmount = Number(amountMzn);
  if (!Number.isFinite(cleanAmount) || cleanAmount <= 0) {
    const err = new Error("Invalid M-Pesa MZN amount");
    err.statusCode = 400;
    throw err;
  }
  const cleanPhone = String(customerPhone || "").replace(/[^0-9]/g, "");
  if (cleanPhone.length < 9) {
    const err = new Error("Valid Mozambican phone number (+258) is required for M-Pesa");
    err.statusCode = 400;
    throw err;
  }
  const msisdn = cleanPhone.startsWith("258") ? cleanPhone : `258${cleanPhone.replace(/^0+/, "")}`;
  const parsedUrl = new URL(apiBaseUrl);
  if (parsedUrl.protocol !== "https:") {
    const err = new Error("MPESA_API_URL must use HTTPS");
    err.statusCode = 500;
    throw err;
  }
  const ref = `MP-${String(orderId).replace(/[^a-zA-Z0-9]/g, "").slice(0, 18)}`;
  const bearer = publicKey ? encryptMpesaBearer(apiKey, publicKey) : apiKey;
  const res = await fetchImpl(`${parsedUrl.origin}${parsedUrl.pathname.replace(/\/+$/, "")}/c2bPayment/singleStage/`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${bearer}`,
      "Content-Type": "application/json",
      Origin: "*",
    },
    body: JSON.stringify({
      input_TransactionReference: ref,
      input_CustomerMSISDN: msisdn,
      input_Amount: cleanAmount.toFixed(2),
      input_ThirdPartyReference: ref,
      input_ServiceProviderCode: serviceProviderCode,
    }),
  });
  const body = await res.json().catch(() => ({}));
  if (!res.ok) {
    const err = new Error(body?.output_ResponseDesc || `M-Pesa error (HTTP ${res.status})`);
    err.statusCode = res.status >= 400 && res.status < 500 ? 400 : 502;
    throw err;
  }
  return {
    paymentReference: body.output_TransactionID || body.output_ConversationID || ref,
    status: "AWAITING_CONFIRMATION",
  };
}

function encryptMpesaBearer(apiKey, publicKeyBase64) {
  try {
    const pem = publicKeyBase64.includes("BEGIN PUBLIC KEY")
      ? publicKeyBase64
      : `-----BEGIN PUBLIC KEY-----\n${publicKeyBase64}\n-----END PUBLIC KEY-----`;
    return crypto.publicEncrypt({ key: pem, padding: crypto.constants.RSA_PKCS1_PADDING }, Buffer.from(apiKey, "utf8")).toString("base64");
  } catch {
    return apiKey;
  }
}

/**
 * Movitel e-Mola Mozambique (MZN) payment initiation (server-side only).
 */
export async function initiateEmolaMozPayment({
  apiBaseUrl,
  merchantId,
  apiKey,
  orderId,
  amountMzn,
  customerPhone,
  fetchImpl = fetch,
}) {
  if (!apiBaseUrl || !merchantId || !apiKey) {
    const err = new Error(
      "Movitel e-Mola Mozambique is not configured on the backend server. Set EMOLA_API_URL, EMOLA_MERCHANT_ID, and EMOLA_API_KEY."
    );
    err.statusCode = 503;
    throw err;
  }
  const cleanAmount = Number(amountMzn);
  if (!Number.isFinite(cleanAmount) || cleanAmount <= 0) {
    const err = new Error("Invalid e-Mola MZN amount");
    err.statusCode = 400;
    throw err;
  }
  const cleanPhone = String(customerPhone || "").replace(/[^0-9]/g, "");
  if (cleanPhone.length < 9) {
    const err = new Error("Valid Mozambican phone number (+258) is required for e-Mola");
    err.statusCode = 400;
    throw err;
  }
  const msisdn = cleanPhone.startsWith("258") ? cleanPhone : `258${cleanPhone.replace(/^0+/, "")}`;
  const parsedUrl = new URL(apiBaseUrl);
  if (parsedUrl.protocol !== "https:") {
    const err = new Error("EMOLA_API_URL must use HTTPS");
    err.statusCode = 500;
    throw err;
  }
  const ref = `EM-${String(orderId).replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 24)}`;
  const res = await fetchImpl(`${parsedUrl.origin}${parsedUrl.pathname.replace(/\/+$/, "")}/payments`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${apiKey}`,
      "Content-Type": "application/json",
      "X-Merchant-Id": merchantId,
    },
    body: JSON.stringify({
      merchantOrderId: ref,
      amount: cleanAmount.toFixed(2),
      currency: "MZN",
      msisdn,
    }),
  });
  const body = await res.json().catch(() => ({}));
  if (!res.ok) {
    const err = new Error(body?.message || `e-Mola error (HTTP ${res.status})`);
    err.statusCode = res.status >= 400 && res.status < 500 ? 400 : 502;
    throw err;
  }
  return {
    paymentReference: body.reference || body.id || ref,
    status: body.status || "AWAITING_CONFIRMATION",
  };
}

/**
 * Legacy Multicaixa Express / EMIS merchant API integration (server-side only).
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
    const err = new Error("Valid phone number is required for Multicaixa Express");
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
