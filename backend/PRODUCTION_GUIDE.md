# PITAQUI — Production Backend Architecture & Launch Guide

This guide documents the live Android + Firebase infrastructure and the hardened **PostgreSQL 16 + PostGIS 3.4** backend schema (`backend/schema_postgres_postgis.sql`).

## 1. What Is Already Implemented in the Project
- **Authentication & RBAC**: Google Sign-In via Jetpack `CredentialManager` backed by Firebase Auth. Anonymous sign-in is disabled. Business, Corporate, and Admin portals are gated by server-backed roles (`/users/{uid}.role` and `/admins/{uid}`).
- **Hardened Cloud Sync (Firebase Firestore)**: Real-time sync for restaurants, storefronts, menus, daily dishes, promotions, reservations, food orders, delivery GPS tracking, reviews, corporate B2B requests, favorites, language/currency preferences, and immutable audit logs.
  - Enforces strict `hasOnly(...)` write allowlists, coordinate-pair bounds checks, restaurant `ownerUid` cross-checks, order/payment forward-only state transitions, and terminal state locks for both guests and restaurant owners.
- **Indexed Local Cache (Room v4)**: Non-destructive `MIGRATION_3_4` indexes hot lookup columns (`restaurantId`, daily dish availability, reservation slots, review moderation, unread notifications, corporate statuses, audit timestamps) with atomic `@Transaction` guards on reservation capacity checks and review rating recomputation.
- **Production SQL Schema (`backend/schema_postgres_postgis.sql`)**:
  - **Extensions**: `pgcrypto`, `postgis`, `citext`, `pg_trgm`.
  - **Domain Coverage**: Identity & RBAC, FCM device tokens, subscription plans & venue subscriptions, customizable storefronts, menus & daily dishes, promotions, reservations, couriers, orders, order items, status event history, GPS delivery ping stream, reviews, favorites, notifications, corporate B2B requests, payment transactions, webhook replay protection, transactional outbox events, and append-only audit logs.
  - **Data Integrity & Automation**: Generated `total_kz` / `line_total_kz` / `overall_rating` columns, E.164 phone checks, hex color checks, auto `updated_at` triggers, order/payment/reservation state-machine triggers, privilege-escalation guards (`app.protect_user_role`, `app.protect_restaurant_admin_flags`), immutable `audit_logs` trigger, automatic daily dish stock decrement & auto-sold-out, and automatic restaurant rating recalculation (`SECURITY DEFINER` with locked `search_path`).
  - **Spatial & Operational Layer**: `app.find_nearby_restaurants(...)`, `app.record_courier_location(...)` (with dynamic ETA recalculation), and views `v_live_daily_dishes`, `v_active_deliveries`, `v_restaurant_kpis`.
  - **Multi-Tenant Isolation**: Row-Level Security (RLS) enabled on user, venue, catalog, order, delivery, review, notification, corporate, payment, webhook, outbox, and audit tables, plus least-privilege roles (`pitaqui_app`, `pitaqui_webhook_worker`, `pitaqui_readonly`).

## 2. Backend REST & WebSocket API Contract
Matches `app/src/main/java/com/example/data/remote/PitaquiApiService.kt`:
- `GET /v1/restaurants?lat={lat}&lng={lng}&radiusKm={r}&category={c}&q={q}&limit={l}` — executes `app.find_nearby_restaurants(...)`.
- `GET /v1/daily-dishes?date=YYYY-MM-DD&restaurantId={id}` — queries `v_live_daily_dishes`.
- `POST /v1/orders` (requires `Authorization: Bearer <jwt>` + `Idempotency-Key: <uuid>`) — inserts `orders` + `order_items` atomically (triggering stock checks and outbox event).
- `GET /v1/orders/{orderId}` & `PATCH /v1/orders/{orderId}/status` — returns live order state/ETA and advances forward-only order lifecycle.
- `POST /v1/orders/{orderId}/location` — executes `app.record_courier_location(...)`, persists ping, updates order ETA, and emits WebSocket broadcast.
- `POST /v1/reservations` (with `Idempotency-Key`) — capacity-safe booking creation (`PENDING`).
- `POST /v1/payments/multicaixa-express/checkout` (with `Idempotency-Key`) — creates server-side checkout transaction and returns entity/reference details.
- `POST /v1/webhooks/multicaixa` — runs as `pitaqui_webhook_worker`: verifies HMAC-SHA256 signature with constant-time compare, enforces replay window, inserts into `payment_webhook_events` (`UNIQUE (provider_name, provider_event_id)`), validates `amount_kz`, then marks payment `PAID` atomically.
- `POST /v1/devices/token` — upserts FCM token + active language (`en`/`pt`/`fr`).
- `POST /v1/media/presign/{folder}` — issues short-lived S3/Cloud Storage PUT URL (MIME allowlist + `5 MB` cap).

## 3. Session Context Middleware (Required for RLS)
Every authenticated API request executing as `pitaqui_app` must wrap queries in a transaction and bind the verified JWT identity with `SET LOCAL`:
```sql
BEGIN;
SET LOCAL app.current_user_id   = '<verified-uuid>';
SET LOCAL app.current_user_role = 'CONSUMER'; -- or BUSINESS / CORPORATE / COURIER / ADMIN
-- parameterized queries ($1, $2, ...)
COMMIT;
```

## 4. Deployment Checklist
1. **Provision Cloud SQL / PostgreSQL 16 + PostGIS 3.4** and apply `backend/schema_postgres_postgis.sql` via your migration runner (Flyway/Prisma/Liquibase).
2. **Bind IAM / Secret Manager credentials** to `pitaqui_app`, `pitaqui_webhook_worker`, and `pitaqui_readonly` (never hardcode passwords or API keys).
3. **Run Outbox Worker** polling `outbox_events` (`FOR UPDATE SKIP LOCKED`) to push real-time WebSocket updates, FCM notifications, and transactional emails.
4. **Configure Partitioning & Retention** on `delivery_location_updates` (monthly partitions; purge raw pings older than 90 days) and archive processed `payment_webhook_events` per fiscal compliance.
5. **External Integrations**: EMIS / Multicaixa Express merchant webhook secret, `+244` SMS OTP aggregator, FCM server credentials, CDN-backed Cloud Storage bucket, and APD Angola data-protection compliance.
6. **Deploy Updated Firestore Rules**: Apply `/firestore.rules` via Firebase deployment after running `firestore.test.js` in an environment with Firebase CLI + emulator.
