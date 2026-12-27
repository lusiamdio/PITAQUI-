import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import { isAllowedMimeType, isValidDocType, isValidId, sanitizeFilename, sha256Hex, verifyFileMagicBytes } from "./security.mjs";

export const MAX_COMPLIANCE_DOC_BYTES = 10 * 1024 * 1024; // 10 MB

/**
 * Confined compliance document store.
 * Writes files inside `storageDir` with strict path.resolve + trailing path.sep checks.
 * In cloud production, swap `saveBinary`/`readBinary` with S3/R2/Firebase Storage signed URLs
 * while keeping the same metadata & checksum verification contract.
 */
export class ComplianceDocumentStore {
  constructor({ storageDir, publicBaseUrl = "" }) {
    this.storageDir = path.resolve(storageDir);
    this.publicBaseUrl = publicBaseUrl.replace(/\/+$/, "");
    this.metadata = new Map();
    fs.mkdirSync(this.storageDir, { recursive: true });
  }

  _safeResolve(relativeName) {
    const resolved = path.resolve(this.storageDir, relativeName);
    if (!resolved.startsWith(this.storageDir + path.sep)) {
      throw new Error("Invalid storage path");
    }
    return resolved;
  }

  saveDocument({ ownerUid, restaurantId, docType, fileName, mimeType, bytes }) {
    const badRequest = (msg) => {
      const err = new Error(msg);
      err.statusCode = 400;
      throw err;
    };
    if (!isValidId(ownerUid)) badRequest("Invalid owner UID");
    const numericRestId = Number(restaurantId);
    if (!Number.isInteger(numericRestId) || numericRestId <= 0) badRequest("Invalid restaurant ID");
    if (!isValidDocType(docType)) badRequest("Invalid compliance document type");
    if (!isAllowedMimeType(mimeType)) badRequest("Only PDF, JPEG, PNG, and WEBP files are allowed");
    if (!Buffer.isBuffer(bytes) || bytes.length === 0) badRequest("Empty file payload");
    if (bytes.length > MAX_COMPLIANCE_DOC_BYTES) badRequest("File exceeds the 10 MB limit");
    if (!verifyFileMagicBytes(bytes, mimeType)) {
      badRequest("File content does not match declared file type");
    }

    const docId = `doc_${crypto.randomBytes(12).toString("hex")}`;
    const safeName = sanitizeFilename(fileName);
    const ext = mimeType === "application/pdf" ? ".pdf"
      : mimeType === "image/png" ? ".png"
      : mimeType === "image/webp" ? ".webp"
      : ".jpg";
    const storedName = `${docId}${ext}`;
    const fullPath = this._safeResolve(storedName);
    const checksumSha256 = sha256Hex(bytes);

    fs.writeFileSync(fullPath, bytes, { mode: 0o600 });

    const record = {
      docId,
      ownerUid,
      restaurantId: numericRestId,
      docType,
      fileName: safeName,
      mimeType: mimeType.toLowerCase(),
      sizeBytes: bytes.length,
      checksumSha256,
      storedName,
      cloudUrl: this.publicBaseUrl ? `${this.publicBaseUrl}/v1/compliance-docs/${docId}` : `/v1/compliance-docs/${docId}`,
      uploadedAtMs: Date.now(),
    };
    this.metadata.set(docId, record);

    const { storedName: _hidden, ...publicRecord } = record;
    return publicRecord;
  }

  getDocumentForCaller(docId, callerUid, isAdmin) {
    if (!isValidId(docId)) return null;
    const record = this.metadata.get(docId);
    if (!record) return null;
    if (!isAdmin && record.ownerUid !== callerUid) {
      const err = new Error("Forbidden");
      err.statusCode = 403;
      throw err;
    }
    const fullPath = this._safeResolve(record.storedName);
    if (!fs.existsSync(fullPath)) return null;
    const bytes = fs.readFileSync(fullPath);
    return { record, bytes };
  }

  /**
   * Saves a public restaurant storefront or dish photo (JPEG, PNG, WEBP only; max 5 MB).
   * Rejects PDFs, SVGs, HTML, and spoofed MIME types via magic-byte validation.
   */
  saveMedia({ ownerUid, restaurantId, fileName, mimeType, bytes }) {
    const badRequest = (msg) => {
      const err = new Error(msg);
      err.statusCode = 400;
      throw err;
    };
    if (!isValidId(ownerUid)) badRequest("Invalid owner UID");
    const numericRestId = Number(restaurantId);
    if (!Number.isInteger(numericRestId) || numericRestId <= 0) badRequest("Invalid restaurant ID");
    const safeMime = String(mimeType || "").toLowerCase();
    if (!["image/jpeg", "image/png", "image/webp"].includes(safeMime)) {
      badRequest("Only JPEG, PNG, and WEBP images are allowed");
    }
    if (!Buffer.isBuffer(bytes) || bytes.length === 0) badRequest("Empty image payload");
    if (bytes.length > MAX_MEDIA_BYTES) badRequest("Image exceeds the 5 MB limit");
    if (!verifyFileMagicBytes(bytes, safeMime)) {
      badRequest("Image content does not match declared file type");
    }

    const mediaId = `img_${crypto.randomBytes(12).toString("hex")}`;
    const safeName = sanitizeFilename(fileName || "photo.jpg");
    const ext = safeMime === "image/png" ? ".png" : safeMime === "image/webp" ? ".webp" : ".jpg";
    const storedName = `${mediaId}${ext}`;
    const fullPath = this._safeResolve(storedName);
    const checksumSha256 = sha256Hex(bytes);

    fs.writeFileSync(fullPath, bytes, { mode: 0o644 });

    const record = {
      mediaId,
      ownerUid,
      restaurantId: numericRestId,
      fileName: safeName,
      mimeType: safeMime,
      sizeBytes: bytes.length,
      checksumSha256,
      storedName,
      cloudUrl: this.publicBaseUrl ? `${this.publicBaseUrl}/v1/media/${mediaId}` : `/v1/media/${mediaId}`,
      uploadedAtMs: Date.now(),
    };
    this.mediaMetadata = this.mediaMetadata || new Map();
    this.mediaMetadata.set(mediaId, record);

    const { storedName: _hidden, ...publicRecord } = record;
    return publicRecord;
  }

  getMedia(mediaId) {
    if (!isValidId(mediaId) || !this.mediaMetadata) return null;
    const record = this.mediaMetadata.get(mediaId);
    if (!record) return null;
    const fullPath = this._safeResolve(record.storedName);
    if (!fs.existsSync(fullPath)) return null;
    return { record, bytes: fs.readFileSync(fullPath) };
  }
}

export const MAX_MEDIA_BYTES = 5 * 1024 * 1024; // 5 MB

