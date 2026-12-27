import crypto from "node:crypto";

const SAFE_ID_RE = /^[a-zA-Z0-9_-]{1,128}$/;
const ALLOWED_CURRENCIES = new Set(["zar", "mzn", "usd", "eur", "brl", "gbp", "aoa"]);
const ALLOWED_DOC_TYPES = new Set([
  "BUSINESS_LICENSE",
  "TAX_CERTIFICATE",
  "HYGIENE_LICENSE",
  "OWNER_ID",
  "BANK_PROOF",
]);
const ALLOWED_MIME_TYPES = new Set([
  "application/pdf",
  "image/jpeg",
  "image/png",
  "image/webp",
]);

export function isValidId(id) {
  return typeof id === "string" && SAFE_ID_RE.test(id);
}

export function isValidCurrency(currency) {
  return typeof currency === "string" && ALLOWED_CURRENCIES.has(currency.toLowerCase());
}

export function isValidDocType(docType) {
  return typeof docType === "string" && ALLOWED_DOC_TYPES.has(docType);
}

export function isAllowedMimeType(mimeType) {
  return typeof mimeType === "string" && ALLOWED_MIME_TYPES.has(mimeType.toLowerCase());
}

/**
 * Validates file magic bytes match the declared MIME type so spoofed executables are rejected.
 */
export function verifyFileMagicBytes(buffer, declaredMime) {
  if (!Buffer.isBuffer(buffer) || buffer.length < 12) return false;
  const mime = String(declaredMime || "").toLowerCase();
  if (mime === "application/pdf") {
    return buffer.subarray(0, 5).toString("ascii") === "%PDF-";
  }
  if (mime === "image/png") {
    return (
      buffer[0] === 0x89 &&
      buffer[1] === 0x50 &&
      buffer[2] === 0x4e &&
      buffer[3] === 0x47
    );
  }
  if (mime === "image/jpeg") {
    return buffer[0] === 0xff && buffer[1] === 0xd8 && buffer[2] === 0xff;
  }
  if (mime === "image/webp") {
    return (
      buffer.subarray(0, 4).toString("ascii") === "RIFF" &&
      buffer.subarray(8, 12).toString("ascii") === "WEBP"
    );
  }
  return false;
}

export function sha256Hex(buffer) {
  return crypto.createHash("sha256").update(buffer).digest("hex");
}

/**
 * Constant-time hex signature comparison.
 */
export function safeEqualHex(a, b) {
  if (typeof a !== "string" || typeof b !== "string") return false;
  const bufA = Buffer.from(a.toLowerCase(), "utf8");
  const bufB = Buffer.from(b.toLowerCase(), "utf8");
  if (bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
}

/**
 * Verifies Stripe-Signature header (`t=<ts>,v1=<hmac>`) with 5-minute replay tolerance.
 */
export function verifyStripeWebhookSignature(rawBody, signatureHeader, webhookSecret, toleranceSec = 300) {
  if (!rawBody || !signatureHeader || !webhookSecret) return false;
  const parts = String(signatureHeader).split(",").map((p) => p.trim());
  const timestampPart = parts.find((p) => p.startsWith("t="));
  const v1Parts = parts.filter((p) => p.startsWith("v1=")).map((p) => p.slice(3));
  if (!timestampPart || v1Parts.length === 0) return false;

  const timestamp = Number(timestampPart.slice(2));
  if (!Number.isFinite(timestamp)) return false;
  const nowSec = Math.floor(Date.now() / 1000);
  if (Math.abs(nowSec - timestamp) > toleranceSec) return false;

  const signedPayload = `${timestamp}.${rawBody.toString("utf8")}`;
  const expected = crypto.createHmac("sha256", webhookSecret).update(signedPayload, "utf8").digest("hex");
  return v1Parts.some((sig) => safeEqualHex(sig, expected));
}

/**
 * Verifies generic HMAC-SHA256 webhook signature (`X-Pitaqui-Signature`) for Multicaixa Express / EMIS.
 */
export function verifyHmacWebhookSignature(rawBody, signatureHeader, secret) {
  if (!rawBody || !signatureHeader || !secret) return false;
  const provided = String(signatureHeader).replace(/^sha256=/i, "").trim();
  const expected = crypto.createHmac("sha256", secret).update(rawBody).digest("hex");
  return safeEqualHex(provided, expected);
}

/**
 * Parses and verifies a Firebase Auth RS256 ID token against Google's public securetoken JWKS.
 */
let cachedKeys = null;
let cachedKeysExpiresAt = 0;

async function getFirebasePublicKeys(fetchImpl = fetch) {
  if (cachedKeys && Date.now() < cachedKeysExpiresAt) return cachedKeys;
  const res = await fetchImpl(
    "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com"
  );
  if (!res.ok) throw new Error("Failed to fetch Firebase public signing keys");
  const data = await res.json();
  const maxAgeMatch = (res.headers.get("cache-control") || "").match(/max-age=(\d+)/i);
  const ttlMs = maxAgeMatch ? Number(maxAgeMatch[1]) * 1000 : 3600_000;
  cachedKeys = data.keys || [];
  cachedKeysExpiresAt = Date.now() + Math.min(ttlMs, 3600_000);
  return cachedKeys;
}

function base64UrlDecode(segment) {
  const padded = segment.replace(/-/g, "+").replace(/_/g, "/").padEnd(Math.ceil(segment.length / 4) * 4, "=");
  return Buffer.from(padded, "base64");
}

export async function verifyFirebaseIdToken(token, projectId, fetchImpl = fetch) {
  if (!token || typeof token !== "string" || !projectId) {
    throw new Error("Missing authentication token or Firebase project ID");
  }
  const segments = token.split(".");
  if (segments.length !== 3) throw new Error("Malformed ID token");

  const header = JSON.parse(base64UrlDecode(segments[0]).toString("utf8"));
  const payload = JSON.parse(base64UrlDecode(segments[1]).toString("utf8"));
  const signature = base64UrlDecode(segments[2]);

  if (header.alg !== "RS256" || !header.kid) throw new Error("Unsupported token algorithm");

  const nowSec = Math.floor(Date.now() / 1000);
  if (payload.aud !== projectId) throw new Error("Token audience mismatch");
  if (payload.iss !== `https://securetoken.google.com/${projectId}`) throw new Error("Token issuer mismatch");
  if (!payload.sub || typeof payload.sub !== "string") throw new Error("Token subject missing");
  if (typeof payload.exp !== "number" || payload.exp <= nowSec) throw new Error("Token expired");
  if (typeof payload.iat !== "number" || payload.iat > nowSec + 60) throw new Error("Token issued in future");

  const keys = await getFirebasePublicKeys(fetchImpl);
  const jwk = keys.find((k) => k.kid === header.kid);
  if (!jwk) throw new Error("Signing key not found for token");

  const publicKey = crypto.createPublicKey({ key: jwk, format: "jwk" });
  const verifier = crypto.createVerify("RSA-SHA256");
  verifier.update(`${segments[0]}.${segments[1]}`);
  verifier.end();
  if (!verifier.verify(publicKey, signature)) throw new Error("Invalid token signature");

  return {
    uid: payload.sub,
    email: typeof payload.email === "string" ? payload.email : "",
    emailVerified: payload.email_verified === true,
    isAdmin: payload.admin === true,
  };
}

export function isAdminCaller(caller, adminEmails = []) {
  if (!caller) return false;
  if (caller.isAdmin === true) return true;
  if (caller.emailVerified === true && caller.email) {
    return adminEmails.includes(caller.email.toLowerCase());
  }
  return false;
}

export function sanitizeFilename(name) {
  const base = String(name || "document")
    .replace(/[^a-zA-Z0-9._-]/g, "_")
    .replace(/\.{2,}/g, ".")
    .slice(0, 96);
  return base || "document";
}
