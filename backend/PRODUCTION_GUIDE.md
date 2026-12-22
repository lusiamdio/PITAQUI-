# PITAQUI — Production Architecture & Launch Guide

This guide documents what is **already live inside the Android app** and what requires **external merchant, cloud hosting, and Play Console infrastructure** before public commercial launch in Luanda, Angola.

## 1. Live Inside This Android App
- **Authentication & RBAC**: Real Google Sign-In via Jetpack `CredentialManager` (`GetSignInWithGoogleOption`) backed by Firebase Auth. Anonymous sign-in is disabled. Elevated portals (`Business`, `Corporate`, `Admin`) are gated on server-backed roles in Firestore (`/users/{uid}.role` and `/admins/{uid}`).
- **Cloud Sync (Firebase Firestore)**: Reservations, reviews, corporate B2B requests, favorites, user profile updates, and admin audit logs sync to the named Firestore database with deployed zero-trust security rules (`firestore.rules`).
- **Live PITAQUI AI (Gemini)**: `GeminiAiRepository` calls Gemini via Firebase AI Logic with Firebase App Check attestation, grounded in the live Luanda restaurant/daily-dish catalog.
- **Real GPS & Haversine Distance**: Runtime `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` flow via `FusedLocationProviderClient` recalculates restaurant distances dynamically, with manual Luanda neighborhood fallback.
- **Zero-Permission Photo Picker**: Restaurant dish photos use `ActivityResultContracts.PickVisualMedia` (no `READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE` permissions).
- **Release Hardening**: R8 shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`) and ProGuard keep rules enabled.

## 2. Backend REST & WebSocket API Contract
Target stack: Node.js/TypeScript or Kotlin Ktor + PostgreSQL 16 + PostGIS (`backend/schema_postgres_postgis.sql`).
- `GET /v1/restaurants?lat={lat}&lng={lng}&radiusKm={r}&category={c}&q={q}` — spatial `ST_DWithin` query.
- `GET /v1/daily-dishes?date=YYYY-MM-DD` — live daily dish stock (`daily_stock > 0`).
- `POST /v1/reservations` / `PATCH /v1/reservations/{id}/status` — transactional reservation state machine + WebSocket broadcast to restaurant portal and consumer app.
- `POST /v1/media/presign` — returns short-lived S3/Cloud Storage PUT URL (validates MIME `image/jpeg|image/webp|image/png` and max size `5 MB`).
- `POST /v1/payments/multicaixa-express` — creates server-side checkout transaction with `idempotency_key` and returns pending reference/status.
- `POST /v1/webhooks/multicaixa` — **never trust client payment confirmation**. Verify HMAC-SHA256 signature with constant-time comparison, check timestamp window against replay attacks, verify `amount_kz` matches DB record, then mark transaction `PAID` atomically.

## 3. External Services Still Required
1. **API & Database Hosting**: Deploy the PostgreSQL + PostGIS instance and REST/WebSocket server (e.g., Cloud Run + Cloud SQL), then configure the production base URL via server-side environment config.
2. **Angolan Payment Merchant Accounts**: Obtain EMIS / Multicaixa Express / Pagamento por Referência merchant credentials and webhook signing secret. Keep secrets exclusively in server-side Secret Manager (never in the APK).
3. **SMS OTP (`+244`) Gateway**: Integrate an Angolan SMS aggregator (Unitel/Africell/Twilio Verify) for phone verification and optional passwordless login.
4. **Push Notifications (FCM)**: Configure Firebase Cloud Messaging server credentials and store device tokens for background reservation confirmations, daily dish stock alerts, and promotions.
5. **Cloud Media Storage & CDN**: Provision Cloud Storage / S3 bucket for restaurant/dish photos selected via the Android Photo Picker, with automatic thumbnail resizing and CDN caching.
6. **Dedicated Web Portals**: Host `PITAQUI Business`, `PITAQUI Corporate`, and `Super Admin` as authenticated web dashboards (using the same Firebase Auth + RBAC + backend API) and eventually restrict consumer mobile builds to consumer flows.
7. **Legal, Privacy & APD Angola**: Publish live Terms of Service and Privacy Policy URLs, record user consent timestamps (`apd_consent_at`), and complete formal registration/compliance with **Agência de Protecção de Dados (APD)**.
8. **Play Store Release**: Provision production upload keystore in CI/CD, enable Play App Signing, add release SHA-1/SHA-256 fingerprints to Firebase Console (App Check Play Integrity + Google Sign-In), disable demo seed data via build config flag, and run final Store listing & Data Safety review.
