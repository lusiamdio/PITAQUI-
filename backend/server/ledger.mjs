import crypto from "node:crypto";

const ACTIVE_PAYOUT_STATUSES = new Set(["PENDING", "APPROVED", "PAID"]);
const VALID_PAYOUT_TRANSITIONS = {
  PENDING: new Set(["APPROVED", "PAID", "REJECTED"]),
  APPROVED: new Set(["PAID", "REJECTED"]),
  PAID: new Set([]),
  REJECTED: new Set([]),
};

/**
 * In-memory authoritative ledger for orders, webhook replay protection, payouts, and audit logs.
 * Mirrors the exact PostgreSQL schema in /backend/schema_postgres_postgis.sql for drop-in swap.
 */
export class FinanceLedger {
  constructor() {
    this.orders = new Map();         // orderId -> order record
    this.payouts = new Map();        // payoutId -> payout record
    this.idempotency = new Map();    // key -> response object
    this.processedEvents = new Set(); // webhook event IDs
    this.auditLogs = [];
  }

  recordOrder(order) {
    const existing = this.orders.get(order.orderId);
    if (existing) return existing;
    const saved = {
      orderId: String(order.orderId),
      userId: String(order.userId),
      restaurantId: Number(order.restaurantId),
      restaurantOwnerUid: String(order.restaurantOwnerUid),
      totalKz: Math.round(Number(order.totalKz)),
      currency: String(order.currency || "ZAR").toUpperCase(),
      paymentMethod: String(order.paymentMethod || "CARD"),
      paymentStatus: String(order.paymentStatus || "PENDING"),
      orderStatus: String(order.orderStatus || "PLACED"),
      paymentReference: String(order.paymentReference || ""),
      providerPaymentId: String(order.providerPaymentId || ""),
      createdAtMs: Date.now(),
      updatedAtMs: Date.now(),
    };
    this.orders.set(saved.orderId, saved);
    return saved;
  }

  markOrderPaymentByProviderId(providerPaymentId, paymentStatus, eventId) {
    if (eventId && this.processedEvents.has(eventId)) {
      return { duplicate: true, order: null };
    }
    let matched = null;
    for (const order of this.orders.values()) {
      if (order.providerPaymentId === providerPaymentId) {
        order.paymentStatus = paymentStatus;
        order.updatedAtMs = Date.now();
        matched = order;
        break;
      }
    }
    if (eventId) this.processedEvents.add(eventId);
    return { duplicate: false, order: matched };
  }

  computeAvailablePayoutKz(restaurantId, restaurantOwnerUid) {
    const restId = Number(restaurantId);
    let grossPaidKz = 0;
    for (const order of this.orders.values()) {
      if (
        order.restaurantId === restId &&
        order.restaurantOwnerUid === restaurantOwnerUid &&
        order.paymentStatus === "PAID" &&
        order.orderStatus !== "CANCELLED"
      ) {
        grossPaidKz += order.totalKz;
      }
    }

    let reservedOrPaidKz = 0;
    for (const payout of this.payouts.values()) {
      if (
        payout.restaurantId === restId &&
        payout.restaurantOwnerUid === restaurantOwnerUid &&
        ACTIVE_PAYOUT_STATUSES.has(payout.status)
      ) {
        reservedOrPaidKz += payout.amountKz;
      }
    }

    return {
      grossPaidKz,
      reservedOrPaidKz,
      availableKz: Math.max(0, grossPaidKz - reservedOrPaidKz),
    };
  }

  requestPayout({ restaurantId, restaurantOwnerUid, restaurantName, amountKz, method, accountHint, notes, requestedByUid, idempotencyKey }) {
    if (idempotencyKey && this.idempotency.has(idempotencyKey)) {
      return { duplicate: true, payout: this.idempotency.get(idempotencyKey) };
    }
    const cleanAmount = Math.round(Number(amountKz));
    if (!Number.isFinite(cleanAmount) || cleanAmount <= 0) {
      const err = new Error("Payout amount must be a positive integer");
      err.statusCode = 400;
      throw err;
    }
    if (!["EFT_SA", "MPESA", "EMOLA", "NIB_MZ", "BANK_TRANSFER", "MULTICAIXA_EXPRESS"].includes(method)) {
      const err = new Error("Invalid payout method");
      err.statusCode = 400;
      throw err;
    }
    if (typeof accountHint !== "string" || accountHint.trim().length < 6) {
      const err = new Error("Valid SA EFT account, NIB, IBAN, M-Pesa, or e-Mola hint is required");
      err.statusCode = 400;
      throw err;
    }

    const balance = this.computeAvailablePayoutKz(restaurantId, restaurantOwnerUid);
    if (cleanAmount > balance.availableKz) {
      const err = new Error(`Insufficient verified balance. Available: ${balance.availableKz}`);
      err.statusCode = 409;
      err.availableKz = balance.availableKz;
      throw err;
    }

    const payout = {
      id: `po_${crypto.randomBytes(10).toString("hex")}`,
      restaurantId: Number(restaurantId),
      restaurantOwnerUid,
      restaurantName: String(restaurantName || "").slice(0, 120),
      amountKz: cleanAmount,
      method,
      accountHint: accountHint.trim().slice(0, 120),
      notes: String(notes || "").slice(0, 300),
      status: "PENDING",
      payoutReference: "",
      adminNote: "",
      requestedByUid,
      reviewedByUid: "",
      createdAtMs: Date.now(),
      updatedAtMs: Date.now(),
    };
    this.payouts.set(payout.id, payout);
    if (idempotencyKey) this.idempotency.set(idempotencyKey, payout);
    this.auditLogs.push({
      actorUid: requestedByUid,
      action: "PAYOUT_REQUESTED",
      target: payout.id,
      amountKz: payout.amountKz,
      createdAtMs: Date.now(),
    });
    return { duplicate: false, payout, balance: this.computeAvailablePayoutKz(restaurantId, restaurantOwnerUid) };
  }

  transitionPayout({ payoutId, nextStatus, payoutReference = "", adminNote = "", adminUid }) {
    const payout = this.payouts.get(payoutId);
    if (!payout) {
      const err = new Error("Payout request not found");
      err.statusCode = 404;
      throw err;
    }
    const allowed = VALID_PAYOUT_TRANSITIONS[payout.status] || new Set();
    if (!allowed.has(nextStatus)) {
      const err = new Error(`Invalid payout status transition: ${payout.status} -> ${nextStatus}`);
      err.statusCode = 409;
      throw err;
    }
    payout.status = nextStatus;
    if (payoutReference) payout.payoutReference = String(payoutReference).trim().slice(0, 100);
    if (adminNote) payout.adminNote = String(adminNote).trim().slice(0, 300);
    payout.reviewedByUid = adminUid;
    payout.updatedAtMs = Date.now();
    this.auditLogs.push({
      actorUid: adminUid,
      action: `PAYOUT_${nextStatus}`,
      target: payout.id,
      amountKz: payout.amountKz,
      createdAtMs: Date.now(),
    });
    return payout;
  }
}
