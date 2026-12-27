-- =============================================================================
-- PITAQUI — Production PostgreSQL 16+ / PostGIS 3.4+ Backend Schema
-- Market: South Africa (ZA / ZAR) & Mozambique (MZ / MZN) FoodTech Platform
-- Languages: English (en), Portuguese (pt), French (fr)
-- Currency: Integer minor/whole units (ZAR / R or MZN / MT) — zero float drift
-- Security: Least-privilege roles, Row-Level Security (RLS), strict CHECK &
--           state-machine triggers, immutable audit logs, webhook idempotency.
-- Note:     Always use parameterized queries ($1, $2, ...) in API repositories.
--           Never store payment secrets or API keys inside SQL tables or code.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. EXTENSIONS & SCHEMA ISOLATION
-- -----------------------------------------------------------------------------
CREATE EXTENSION IF NOT EXISTS "pgcrypto";   -- gen_random_uuid(), digest()
CREATE EXTENSION IF NOT EXISTS "postgis";    -- GEOGRAPHY(POINT, 4326), ST_DWithin
CREATE EXTENSION IF NOT EXISTS "citext";     -- case-insensitive emails & codes
CREATE EXTENSION IF NOT EXISTS "pg_trgm";    -- trigram fuzzy search on names/dishes

CREATE SCHEMA IF NOT EXISTS app;             -- helper functions for RLS context

-- -----------------------------------------------------------------------------
-- 2. ENUMERATED TYPES (Synced 1:1 with Android & Firestore models)
-- -----------------------------------------------------------------------------
CREATE TYPE user_role AS ENUM (
    'CONSUMER',
    'BUSINESS',
    'CORPORATE',
    'COURIER',
    'ADMIN'
);

CREATE TYPE currency_code AS ENUM ('ZAR', 'MZN', 'USD', 'EUR', 'GBP', 'BRL', 'AOA');
CREATE TYPE app_language  AS ENUM ('en', 'pt', 'fr');

CREATE TYPE storefront_theme AS ENUM (
    'CLASSIC',
    'LUXURY_DARK',
    'COASTAL',
    'EDITORIAL',
    'BISTRO_GOLD'
);

CREATE TYPE subscription_plan_code AS ENUM (
    'STARTER',
    'PROFESSIONAL',
    'PREMIUM'
);

CREATE TYPE reservation_status AS ENUM (
    'PENDING',
    'CONFIRMED',
    'PROPOSED_CHANGE',
    'CHECKED_IN',
    'COMPLETED',
    'CANCELLED',
    'NO_SHOW'
);

CREATE TYPE fulfillment_type AS ENUM (
    'DELIVERY',
    'PICKUP',
    'DINE_IN'
);

CREATE TYPE order_status AS ENUM (
    'PLACED',
    'ACCEPTED',
    'PREPARING',
    'READY',
    'OUT_FOR_DELIVERY',
    'DELIVERED',
    'CANCELLED'
);

CREATE TYPE payment_method AS ENUM (
    'PAYFAST',
    'OZOW',
    'SNAPSCAN',
    'MPESA',
    'EMOLA',
    'PONTO24',
    'MULTICAIXA_EXPRESS',
    'BANK_REFERENCE',
    'CARD',
    'CASH',
    'BANK_TRANSFER_B2B'
);

CREATE TYPE payment_status AS ENUM (
    'PENDING',
    'AWAITING_CONFIRMATION',
    'PAID',
    'FAILED',
    'EXPIRED',
    'REFUNDED'
);

CREATE TYPE corporate_request_status AS ENUM (
    'PENDING',
    'UNDER_REVIEW',
    'QUOTED',
    'APPROVED',
    'REJECTED',
    'COMPLETED'
);

CREATE TYPE notification_category AS ENUM (
    'ORDER',
    'DELIVERY',
    'RESERVATION',
    'DAILY_DISH',
    'PROMOTION',
    'PAYMENT',
    'SYSTEM'
);

CREATE TYPE device_platform AS ENUM ('ANDROID', 'IOS', 'WEB');
CREATE TYPE outbox_status   AS ENUM ('PENDING', 'PROCESSING', 'SENT', 'FAILED');

-- -----------------------------------------------------------------------------
-- 3. RLS SESSION CONTEXT HELPERS
--    API middleware sets these per transaction with SET LOCAL:
--      SET LOCAL app.current_user_id = '<uuid>';
--      SET LOCAL app.current_user_role = 'CONSUMER|BUSINESS|CORPORATE|COURIER|ADMIN';
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION app.current_user_id()
RETURNS UUID
LANGUAGE sql
STABLE
AS $$
    SELECT NULLIF(current_setting('app.current_user_id', TRUE), '')::UUID;
$$;

CREATE OR REPLACE FUNCTION app.current_user_role()
RETURNS user_role
LANGUAGE sql
STABLE
AS $$
    SELECT NULLIF(current_setting('app.current_user_role', TRUE), '')::user_role;
$$;

CREATE OR REPLACE FUNCTION app.is_admin()
RETURNS BOOLEAN
LANGUAGE sql
STABLE
AS $$
    SELECT COALESCE(app.current_user_role() = 'ADMIN', FALSE);
$$;

-- Shared updated_at trigger function
CREATE OR REPLACE FUNCTION app.touch_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at := NOW();
    RETURN NEW;
END;
$$;

-- -----------------------------------------------------------------------------
-- 4. CORE IDENTITY, RBAC & SUBSCRIPTION PLANS
-- -----------------------------------------------------------------------------
CREATE TABLE users (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    firebase_uid            TEXT NOT NULL UNIQUE CHECK (char_length(firebase_uid) BETWEEN 1 AND 128),
    full_name               TEXT NOT NULL CHECK (char_length(btrim(full_name)) BETWEEN 1 AND 100),
    email                   CITEXT UNIQUE CHECK (email IS NULL OR email ~* '^[^@\s]+@[^@\s]+\.[^@\s]+$'),
    phone_e164              TEXT CHECK (phone_e164 IS NULL OR phone_e164 ~ '^\+[1-9][0-9]{6,14}$'),
    preferred_location      TEXT NOT NULL DEFAULT 'Sandton — Johannesburg' CHECK (char_length(preferred_location) <= 100),
    culinary_preferences    TEXT[] NOT NULL DEFAULT '{}',
    preferred_currency      currency_code NOT NULL DEFAULT 'ZAR',
    preferred_language      app_language NOT NULL DEFAULT 'en',
    role                    user_role NOT NULL DEFAULT 'CONSUMER',
    notify_reservations     BOOLEAN NOT NULL DEFAULT TRUE,
    notify_daily_dishes     BOOLEAN NOT NULL DEFAULT TRUE,
    notify_promotions       BOOLEAN NOT NULL DEFAULT TRUE,
    is_active               BOOLEAN NOT NULL DEFAULT TRUE,
    apd_consent_at          TIMESTAMPTZ,
    last_login_at           TIMESTAMPTZ,
    deleted_at              TIMESTAMPTZ,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_role_active ON users (role, is_active) WHERE deleted_at IS NULL;

CREATE TABLE user_device_tokens (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    platform        device_platform NOT NULL DEFAULT 'ANDROID',
    fcm_token       TEXT NOT NULL UNIQUE CHECK (char_length(fcm_token) BETWEEN 20 AND 512),
    app_version     TEXT CHECK (app_version IS NULL OR char_length(app_version) <= 32),
    language        app_language NOT NULL DEFAULT 'en',
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    last_seen_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_device_tokens_user_active ON user_device_tokens (user_id) WHERE is_active = TRUE;

CREATE TABLE subscription_plans (
    code                subscription_plan_code PRIMARY KEY,
    display_name        TEXT NOT NULL CHECK (char_length(display_name) BETWEEN 1 AND 60),
    monthly_price_kz    INTEGER NOT NULL CHECK (monthly_price_kz >= 0),
    free_trial_days     SMALLINT NOT NULL DEFAULT 14 CHECK (free_trial_days BETWEEN 0 AND 365),
    max_menu_items      INTEGER NOT NULL DEFAULT 100 CHECK (max_menu_items > 0),
    max_active_promos   INTEGER NOT NULL DEFAULT 5 CHECK (max_active_promos >= 0),
    commission_bps      SMALLINT NOT NULL DEFAULT 1000 CHECK (commission_bps BETWEEN 0 AND 5000), -- 1000 = 10.00%
    summary             TEXT NOT NULL DEFAULT '',
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO subscription_plans (code, display_name, monthly_price_kz, free_trial_days, max_menu_items, max_active_promos, commission_bps, summary)
VALUES
    ('STARTER',      'Starter',      0,     30,  40,   2, 1200, 'Storefront listing, table bookings, and daily dish menu.'),
    ('PROFESSIONAL', 'Professional', 25000, 14, 250,  10,  900, 'Custom storefront themes, real-time ordering, delivery tracking, and analytics.'),
    ('PREMIUM',      'Premium',      60000, 14, 999,  50,  600, 'Priority placement, corporate B2B tenders, dedicated support, and lowest fees.')
ON CONFLICT (code) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 5. RESTAURANTS & PREMIUM STOREFRONTS (PostGIS Spatial Indexing)
-- -----------------------------------------------------------------------------
CREATE TABLE restaurants (
    id                      BIGSERIAL PRIMARY KEY,
    owner_user_id           UUID REFERENCES users(id) ON DELETE SET NULL,
    owner_name              TEXT NOT NULL DEFAULT '' CHECK (char_length(owner_name) <= 100),
    name                    TEXT NOT NULL CHECK (char_length(btrim(name)) BETWEEN 1 AND 120),
    slug                    CITEXT UNIQUE,
    nif                     TEXT CHECK (nif IS NULL OR char_length(nif) <= 40),
    province                TEXT NOT NULL DEFAULT 'Gauteng' CHECK (char_length(province) <= 80),
    municipality            TEXT NOT NULL DEFAULT 'Johannesburg' CHECK (char_length(municipality) <= 80),
    neighborhood            TEXT NOT NULL CHECK (char_length(neighborhood) <= 80),
    address                 TEXT NOT NULL CHECK (char_length(address) <= 200),
    location                GEOGRAPHY(POINT, 4326) NOT NULL,
    category                TEXT NOT NULL CHECK (char_length(category) BETWEEN 1 AND 80),
    specialty               TEXT NOT NULL DEFAULT '' CHECK (char_length(specialty) <= 160),
    description             TEXT NOT NULL DEFAULT '' CHECK (char_length(description) <= 1000),
    phone_e164              TEXT NOT NULL CHECK (phone_e164 ~ '^\+[1-9][0-9]{6,14}$'),
    email                   CITEXT CHECK (email IS NULL OR email ~* '^[^@\s]+@[^@\s]+\.[^@\s]+$'),
    opening_hours           TEXT NOT NULL DEFAULT '11:00 - 23:00' CHECK (char_length(opening_hours) <= 80),
    price_band              TEXT NOT NULL DEFAULT '$$' CHECK (char_length(price_band) <= 60),
    avg_price_kz            INTEGER NOT NULL DEFAULT 0 CHECK (avg_price_kz >= 0 AND avg_price_kz <= 5000000),
    capacity                SMALLINT NOT NULL DEFAULT 40 CHECK (capacity BETWEEN 1 AND 2000),
    -- Storefront customization & ordering controls
    storefront_theme        storefront_theme NOT NULL DEFAULT 'CLASSIC',
    brand_color_hex         CHAR(7) NOT NULL DEFAULT '#FF6B2C' CHECK (brand_color_hex ~ '^#[0-9A-Fa-f]{6}$'),
    tagline                 TEXT NOT NULL DEFAULT '' CHECK (char_length(tagline) <= 140),
    announcement            TEXT NOT NULL DEFAULT '' CHECK (char_length(announcement) <= 200),
    accepts_delivery        BOOLEAN NOT NULL DEFAULT TRUE,
    accepts_pickup          BOOLEAN NOT NULL DEFAULT TRUE,
    delivery_fee_kz         INTEGER NOT NULL DEFAULT 0 CHECK (delivery_fee_kz BETWEEN 0 AND 500000),
    min_order_kz            INTEGER NOT NULL DEFAULT 0 CHECK (min_order_kz BETWEEN 0 AND 5000000),
    eta_minutes             SMALLINT NOT NULL DEFAULT 30 CHECK (eta_minutes BETWEEN 5 AND 240),
    accepted_payment_methods payment_method[] NOT NULL DEFAULT ARRAY['PAYFAST','OZOW','MPESA','EMOLA','BANK_REFERENCE','CARD','CASH']::payment_method[],
    payment_account_hint    TEXT NOT NULL DEFAULT '' CHECK (char_length(payment_account_hint) <= 160),
    -- Subscription, moderation & computed KPIs
    subscription_plan       subscription_plan_code NOT NULL DEFAULT 'PROFESSIONAL' REFERENCES subscription_plans(code),
    is_open                 BOOLEAN NOT NULL DEFAULT TRUE,
    is_sponsored            BOOLEAN NOT NULL DEFAULT FALSE,
    is_approved             BOOLEAN NOT NULL DEFAULT FALSE,
    is_suspended            BOOLEAN NOT NULL DEFAULT FALSE,
    rating_avg              NUMERIC(2,1) NOT NULL DEFAULT 0.0 CHECK (rating_avg BETWEEN 0.0 AND 5.0),
    review_count            INTEGER NOT NULL DEFAULT 0 CHECK (review_count >= 0),
    views_count             BIGINT NOT NULL DEFAULT 0 CHECK (views_count >= 0),
    hero_image_url          TEXT CHECK (hero_image_url IS NULL OR char_length(hero_image_url) <= 512),
    logo_image_url          TEXT CHECK (logo_image_url IS NULL OR char_length(logo_image_url) <= 512),
    approved_at             TIMESTAMPTZ,
    approved_by_user_id     UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_restaurants_location_gist ON restaurants USING GIST (location)
    WHERE is_approved = TRUE AND is_suspended = FALSE;
CREATE INDEX idx_restaurants_active_category ON restaurants (category, is_sponsored DESC, rating_avg DESC)
    WHERE is_approved = TRUE AND is_suspended = FALSE;
CREATE INDEX idx_restaurants_owner ON restaurants (owner_user_id);
CREATE INDEX idx_restaurants_name_trgm ON restaurants USING GIN (name gin_trgm_ops);
CREATE INDEX idx_restaurants_specialty_trgm ON restaurants USING GIN (specialty gin_trgm_ops);

CREATE TABLE restaurant_subscriptions (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    restaurant_id       BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE CASCADE,
    plan_code           subscription_plan_code NOT NULL REFERENCES subscription_plans(code),
    status              TEXT NOT NULL CHECK (status IN ('TRIALING', 'ACTIVE', 'PAST_DUE', 'CANCELLED')),
    price_kz_snapshot   INTEGER NOT NULL CHECK (price_kz_snapshot >= 0),
    period_start        TIMESTAMPTZ NOT NULL,
    period_end          TIMESTAMPTZ NOT NULL,
    auto_renew          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (period_end > period_start)
);

CREATE INDEX idx_rest_subs_restaurant ON restaurant_subscriptions (restaurant_id, period_end DESC);

-- -----------------------------------------------------------------------------
-- 6. MENU ITEMS, DAILY DISHES & PROMOTIONS
-- -----------------------------------------------------------------------------
CREATE TABLE menu_items (
    id                  BIGSERIAL PRIMARY KEY,
    restaurant_id       BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE CASCADE,
    category            TEXT NOT NULL CHECK (char_length(category) BETWEEN 1 AND 80),
    name                TEXT NOT NULL CHECK (char_length(btrim(name)) BETWEEN 1 AND 120),
    description         TEXT NOT NULL DEFAULT '' CHECK (char_length(description) <= 800),
    ingredients         TEXT NOT NULL DEFAULT '' CHECK (char_length(ingredients) <= 400),
    allergens           TEXT NOT NULL DEFAULT '' CHECK (char_length(allergens) <= 200),
    price_kz            INTEGER NOT NULL CHECK (price_kz >= 0 AND price_kz <= 5000000),
    image_url           TEXT CHECK (image_url IS NULL OR char_length(image_url) <= 512),
    is_available        BOOLEAN NOT NULL DEFAULT TRUE,
    is_daily_dish       BOOLEAN NOT NULL DEFAULT FALSE,
    daily_stock         INTEGER NOT NULL DEFAULT 0 CHECK (daily_stock BETWEEN 0 AND 10000),
    daily_time_window   TEXT NOT NULL DEFAULT '11:30 - 15:30' CHECK (char_length(daily_time_window) <= 60),
    daily_valid_date    DATE,
    auto_sold_out       BOOLEAN NOT NULL DEFAULT TRUE,
    is_expired          BOOLEAN NOT NULL DEFAULT FALSE,
    views_count         BIGINT NOT NULL DEFAULT 0 CHECK (views_count >= 0),
    sort_order          INTEGER NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (NOT is_daily_dish OR daily_valid_date IS NOT NULL)
);

CREATE INDEX idx_menu_items_restaurant ON menu_items (restaurant_id, is_available, category, sort_order);
CREATE INDEX idx_menu_items_daily_live ON menu_items (daily_valid_date, restaurant_id)
    WHERE is_daily_dish = TRUE AND is_available = TRUE AND is_expired = FALSE AND daily_stock > 0;
CREATE INDEX idx_menu_items_name_trgm ON menu_items USING GIN (name gin_trgm_ops);

CREATE TABLE promotions (
    id                  BIGSERIAL PRIMARY KEY,
    restaurant_id       BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE CASCADE,
    title               TEXT NOT NULL CHECK (char_length(btrim(title)) BETWEEN 1 AND 120),
    subtitle            TEXT NOT NULL DEFAULT '' CHECK (char_length(subtitle) <= 300),
    promo_type          TEXT NOT NULL DEFAULT 'DISCOUNT' CHECK (char_length(promo_type) <= 60),
    discount_label      TEXT NOT NULL CHECK (char_length(discount_label) BETWEEN 1 AND 40),
    starts_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ends_at             TIMESTAMPTZ NOT NULL,
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    image_url           TEXT CHECK (image_url IS NULL OR char_length(image_url) <= 512),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (ends_at > starts_at)
);

CREATE INDEX idx_promotions_active_window ON promotions (starts_at, ends_at) WHERE is_active = TRUE;
CREATE INDEX idx_promotions_restaurant ON promotions (restaurant_id, is_active);

-- -----------------------------------------------------------------------------
-- 7. RESERVATIONS (Capacity-Safe & State-Machine Enforced)
-- -----------------------------------------------------------------------------
CREATE TABLE reservations (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code                CITEXT NOT NULL UNIQUE CHECK (char_length(code) BETWEEN 4 AND 24),
    user_id             UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    restaurant_id       BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE CASCADE,
    guest_name          TEXT NOT NULL CHECK (char_length(btrim(guest_name)) BETWEEN 1 AND 100),
    guest_phone_e164    TEXT NOT NULL CHECK (guest_phone_e164 ~ '^\+[1-9][0-9]{6,14}$'),
    reservation_date    DATE NOT NULL,
    time_slot           TIME NOT NULL,
    party_size          SMALLINT NOT NULL CHECK (party_size BETWEEN 1 AND 50),
    notes               TEXT NOT NULL DEFAULT '' CHECK (char_length(notes) <= 400),
    status              reservation_status NOT NULL DEFAULT 'PENDING',
    proposed_time_slot  TIME,
    checked_in_at       TIMESTAMPTZ,
    cancelled_reason    TEXT CHECK (cancelled_reason IS NULL OR char_length(cancelled_reason) <= 300),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_reservations_user ON reservations (user_id, reservation_date DESC, created_at DESC);
CREATE INDEX idx_reservations_slot_active ON reservations (restaurant_id, reservation_date, time_slot)
    WHERE status IN ('PENDING', 'CONFIRMED', 'PROPOSED_CHANGE', 'CHECKED_IN');

-- -----------------------------------------------------------------------------
-- 8. COURIERS, REAL-TIME ORDERS & LIVE DELIVERY TRACKING
-- -----------------------------------------------------------------------------
CREATE TABLE couriers (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID UNIQUE REFERENCES users(id) ON DELETE SET NULL,
    full_name           TEXT NOT NULL CHECK (char_length(btrim(full_name)) BETWEEN 1 AND 100),
    phone_e164          TEXT NOT NULL CHECK (phone_e164 ~ '^\+[1-9][0-9]{6,14}$'),
    vehicle_type        TEXT NOT NULL DEFAULT 'MOTORBIKE' CHECK (vehicle_type IN ('MOTORBIKE', 'BICYCLE', 'CAR', 'WALK')),
    plate_number        TEXT CHECK (plate_number IS NULL OR char_length(plate_number) <= 24),
    is_available        BOOLEAN NOT NULL DEFAULT TRUE,
    is_verified         BOOLEAN NOT NULL DEFAULT FALSE,
    current_location    GEOGRAPHY(POINT, 4326),
    last_ping_at        TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_couriers_available_gist ON couriers USING GIST (current_location)
    WHERE is_available = TRUE AND is_verified = TRUE;

CREATE TABLE orders (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_code              CITEXT NOT NULL UNIQUE CHECK (char_length(order_code) BETWEEN 4 AND 24),
    idempotency_key         TEXT UNIQUE CHECK (idempotency_key IS NULL OR char_length(idempotency_key) BETWEEN 8 AND 128),
    user_id                 UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    restaurant_id           BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE RESTRICT,
    courier_id              UUID REFERENCES couriers(id) ON DELETE SET NULL,
    customer_name           TEXT NOT NULL CHECK (char_length(btrim(customer_name)) BETWEEN 1 AND 100),
    customer_phone_e164     TEXT NOT NULL CHECK (customer_phone_e164 ~ '^\+[1-9][0-9]{6,14}$'),
    fulfillment_type        fulfillment_type NOT NULL DEFAULT 'DELIVERY',
    delivery_address        TEXT NOT NULL DEFAULT '' CHECK (char_length(delivery_address) <= 240),
    delivery_location       GEOGRAPHY(POINT, 4326),
    restaurant_location     GEOGRAPHY(POINT, 4326),
    courier_name_snapshot   TEXT NOT NULL DEFAULT '' CHECK (char_length(courier_name_snapshot) <= 100),
    courier_phone_snapshot  TEXT NOT NULL DEFAULT '' CHECK (char_length(courier_phone_snapshot) <= 32),
    courier_location        GEOGRAPHY(POINT, 4326),
    item_count              INTEGER NOT NULL CHECK (item_count BETWEEN 1 AND 200),
    subtotal_kz             INTEGER NOT NULL CHECK (subtotal_kz BETWEEN 0 AND 50000000),
    delivery_fee_kz         INTEGER NOT NULL DEFAULT 0 CHECK (delivery_fee_kz BETWEEN 0 AND 500000),
    discount_kz             INTEGER NOT NULL DEFAULT 0 CHECK (discount_kz >= 0 AND discount_kz <= subtotal_kz + delivery_fee_kz),
    total_kz                INTEGER GENERATED ALWAYS AS (subtotal_kz + delivery_fee_kz - discount_kz) STORED,
    payment_method          payment_method NOT NULL,
    payment_status          payment_status NOT NULL DEFAULT 'PENDING',
    payment_reference       TEXT CHECK (payment_reference IS NULL OR char_length(payment_reference) <= 120),
    order_status            order_status NOT NULL DEFAULT 'PLACED',
    eta_minutes             SMALLINT NOT NULL DEFAULT 30 CHECK (eta_minutes BETWEEN 0 AND 240),
    notes                   TEXT NOT NULL DEFAULT '' CHECK (char_length(notes) <= 400),
    placed_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    accepted_at             TIMESTAMPTZ,
    ready_at                TIMESTAMPTZ,
    dispatched_at           TIMESTAMPTZ,
    delivered_at            TIMESTAMPTZ,
    cancelled_at            TIMESTAMPTZ,
    cancellation_reason     TEXT CHECK (cancellation_reason IS NULL OR char_length(cancellation_reason) <= 300),
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (fulfillment_type <> 'DELIVERY' OR char_length(btrim(delivery_address)) > 0)
);

CREATE INDEX idx_orders_user_recent ON orders (user_id, created_at DESC);
CREATE INDEX idx_orders_restaurant_queue ON orders (restaurant_id, order_status, created_at DESC);
CREATE INDEX idx_orders_active_deliveries ON orders (courier_id, order_status)
    WHERE order_status IN ('ACCEPTED', 'PREPARING', 'READY', 'OUT_FOR_DELIVERY');
CREATE INDEX idx_orders_payment_pending ON orders (payment_status, created_at DESC)
    WHERE payment_status IN ('PENDING', 'AWAITING_CONFIRMATION');

CREATE TABLE order_items (
    id                  BIGSERIAL PRIMARY KEY,
    order_id            UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    menu_item_id        BIGINT REFERENCES menu_items(id) ON DELETE SET NULL,
    item_name_snapshot  TEXT NOT NULL CHECK (char_length(item_name_snapshot) BETWEEN 1 AND 120),
    unit_price_kz       INTEGER NOT NULL CHECK (unit_price_kz >= 0),
    quantity            SMALLINT NOT NULL CHECK (quantity BETWEEN 1 AND 100),
    line_total_kz       INTEGER GENERATED ALWAYS AS (unit_price_kz * quantity) STORED,
    special_notes       TEXT NOT NULL DEFAULT '' CHECK (char_length(special_notes) <= 240)
);

CREATE INDEX idx_order_items_order ON order_items (order_id);

CREATE TABLE order_status_events (
    id              BIGSERIAL PRIMARY KEY,
    order_id        UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    from_status     order_status,
    to_status       order_status NOT NULL,
    actor_user_id   UUID REFERENCES users(id) ON DELETE SET NULL,
    note            TEXT NOT NULL DEFAULT '' CHECK (char_length(note) <= 240),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_order_events_order ON order_status_events (order_id, created_at DESC);

-- Time-series courier GPS pings (partition by month in high-volume production)
CREATE TABLE delivery_location_updates (
    id              BIGSERIAL PRIMARY KEY,
    order_id        UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    courier_id      UUID REFERENCES couriers(id) ON DELETE SET NULL,
    location        GEOGRAPHY(POINT, 4326) NOT NULL,
    heading_deg     NUMERIC(5,2) CHECK (heading_deg IS NULL OR heading_deg BETWEEN 0 AND 360),
    speed_kmh       NUMERIC(5,2) CHECK (speed_kmh IS NULL OR speed_kmh BETWEEN 0 AND 200),
    accuracy_m      NUMERIC(6,2) CHECK (accuracy_m IS NULL OR accuracy_m >= 0),
    recorded_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_delivery_pings_order_time ON delivery_location_updates (order_id, recorded_at DESC);
CREATE INDEX idx_delivery_pings_gist ON delivery_location_updates USING GIST (location);

-- -----------------------------------------------------------------------------
-- 9. REVIEWS, FAVORITES, NOTIFICATIONS & CORPORATE B2B
-- -----------------------------------------------------------------------------
CREATE TABLE reviews (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    restaurant_id       BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE CASCADE,
    order_id            UUID REFERENCES orders(id) ON DELETE SET NULL,
    reservation_id      UUID REFERENCES reservations(id) ON DELETE SET NULL,
    author_name         TEXT NOT NULL CHECK (char_length(btrim(author_name)) BETWEEN 1 AND 100),
    food_rating         SMALLINT NOT NULL CHECK (food_rating BETWEEN 1 AND 5),
    service_rating      SMALLINT NOT NULL CHECK (service_rating BETWEEN 1 AND 5),
    ambiance_rating     SMALLINT NOT NULL CHECK (ambiance_rating BETWEEN 1 AND 5),
    value_rating        SMALLINT NOT NULL CHECK (value_rating BETWEEN 1 AND 5),
    overall_rating      NUMERIC(2,1) GENERATED ALWAYS AS (
        ROUND(((food_rating + service_rating + ambiance_rating + value_rating)::NUMERIC / 4.0), 1)
    ) STORED,
    comment             TEXT NOT NULL CHECK (char_length(btrim(comment)) BETWEEN 1 AND 800),
    is_verified         BOOLEAN NOT NULL DEFAULT FALSE,
    is_flagged          BOOLEAN NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_reviews_restaurant_visible ON reviews (restaurant_id, created_at DESC)
    WHERE is_flagged = FALSE;
CREATE UNIQUE INDEX idx_reviews_unique_order ON reviews (order_id) WHERE order_id IS NOT NULL;
CREATE UNIQUE INDEX idx_reviews_unique_reservation ON reviews (reservation_id) WHERE reservation_id IS NOT NULL;

CREATE TABLE favorites (
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    restaurant_id   BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE CASCADE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, restaurant_id)
);

CREATE TABLE notifications (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category        notification_category NOT NULL DEFAULT 'SYSTEM',
    title           TEXT NOT NULL CHECK (char_length(title) BETWEEN 1 AND 120),
    body            TEXT NOT NULL CHECK (char_length(body) BETWEEN 1 AND 500),
    reference_type  TEXT CHECK (reference_type IS NULL OR char_length(reference_type) <= 40),
    reference_id    TEXT CHECK (reference_id IS NULL OR char_length(reference_id) <= 128),
    is_read         BOOLEAN NOT NULL DEFAULT FALSE,
    read_at         TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_user_unread ON notifications (user_id, created_at DESC) WHERE is_read = FALSE;

CREATE TABLE corporate_requests (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                 UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    restaurant_id           BIGINT REFERENCES restaurants(id) ON DELETE SET NULL,
    company_name            TEXT NOT NULL CHECK (char_length(btrim(company_name)) BETWEEN 1 AND 140),
    contact_name            TEXT NOT NULL CHECK (char_length(btrim(contact_name)) BETWEEN 1 AND 100),
    contact_email           CITEXT CHECK (contact_email IS NULL OR contact_email ~* '^[^@\s]+@[^@\s]+\.[^@\s]+$'),
    contact_phone_e164      TEXT NOT NULL CHECK (contact_phone_e164 ~ '^\+[1-9][0-9]{6,14}$'),
    service_type            TEXT NOT NULL CHECK (char_length(service_type) BETWEEN 1 AND 80),
    preferred_restaurant    TEXT NOT NULL DEFAULT '' CHECK (char_length(preferred_restaurant) <= 140),
    headcount               INTEGER NOT NULL CHECK (headcount BETWEEN 1 AND 5000),
    budget_kz_per_person    INTEGER NOT NULL CHECK (budget_kz_per_person >= 0),
    event_date              DATE NOT NULL,
    details                 TEXT NOT NULL DEFAULT '' CHECK (char_length(details) <= 800),
    status                  corporate_request_status NOT NULL DEFAULT 'PENDING',
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_corp_requests_user ON corporate_requests (user_id, created_at DESC);
CREATE INDEX idx_corp_requests_status ON corporate_requests (status, event_date ASC);

-- -----------------------------------------------------------------------------
-- 10. PAYMENTS, WEBHOOK IDEMPOTENCY, TRANSACTIONAL OUTBOX & IMMUTABLE AUDIT
-- -----------------------------------------------------------------------------
CREATE TABLE payment_transactions (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    idempotency_key             TEXT NOT NULL UNIQUE CHECK (char_length(idempotency_key) BETWEEN 8 AND 128),
    user_id                     UUID REFERENCES users(id) ON DELETE SET NULL,
    restaurant_id               BIGINT REFERENCES restaurants(id) ON DELETE SET NULL,
    order_id                    UUID REFERENCES orders(id) ON DELETE SET NULL,
    reservation_id              UUID REFERENCES reservations(id) ON DELETE SET NULL,
    corporate_request_id        UUID REFERENCES corporate_requests(id) ON DELETE SET NULL,
    method                      payment_method NOT NULL,
    amount_kz                   INTEGER NOT NULL CHECK (amount_kz > 0),
    currency                    currency_code NOT NULL DEFAULT 'AOA',
    provider_name               TEXT NOT NULL DEFAULT 'EMIS_MCX' CHECK (char_length(provider_name) <= 40),
    provider_entity_code        TEXT CHECK (provider_entity_code IS NULL OR char_length(provider_entity_code) <= 32),
    provider_reference          TEXT UNIQUE CHECK (provider_reference IS NULL OR char_length(provider_reference) <= 120),
    provider_tx_id              TEXT UNIQUE CHECK (provider_tx_id IS NULL OR char_length(provider_tx_id) <= 120),
    status                      payment_status NOT NULL DEFAULT 'PENDING',
    webhook_signature_verified  BOOLEAN NOT NULL DEFAULT FALSE,
    paid_at                     TIMESTAMPTZ,
    refunded_at                 TIMESTAMPTZ,
    expires_at                  TIMESTAMPTZ,
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (num_nonnulls(order_id, reservation_id, corporate_request_id) <= 1)
);

CREATE INDEX idx_payments_order ON payment_transactions (order_id) WHERE order_id IS NOT NULL;
CREATE INDEX idx_payments_status_recent ON payment_transactions (status, created_at DESC);

-- Prevents webhook replay attacks & duplicate processing (EMIS / Stripe / etc.)
CREATE TABLE payment_webhook_events (
    id                  BIGSERIAL PRIMARY KEY,
    provider_name       TEXT NOT NULL CHECK (char_length(provider_name) <= 40),
    provider_event_id   TEXT NOT NULL CHECK (char_length(provider_event_id) BETWEEN 1 AND 160),
    signature_valid     BOOLEAN NOT NULL,
    payload_sha256      CHAR(64) NOT NULL,
    payload             JSONB NOT NULL,
    processed           BOOLEAN NOT NULL DEFAULT FALSE,
    processed_at        TIMESTAMPTZ,
    error_message       TEXT,
    received_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (provider_name, provider_event_id)
);

CREATE INDEX idx_webhooks_unprocessed ON payment_webhook_events (received_at ASC)
    WHERE processed = FALSE AND signature_valid = TRUE;

-- Transactional outbox for reliable WebSocket broadcasts, FCM pushes & emails
CREATE TABLE outbox_events (
    id              BIGSERIAL PRIMARY KEY,
    topic           TEXT NOT NULL CHECK (char_length(topic) BETWEEN 1 AND 80),
    aggregate_type  TEXT NOT NULL CHECK (char_length(aggregate_type) BETWEEN 1 AND 60),
    aggregate_id    TEXT NOT NULL CHECK (char_length(aggregate_id) BETWEEN 1 AND 128),
    payload         JSONB NOT NULL,
    status          outbox_status NOT NULL DEFAULT 'PENDING',
    attempts        SMALLINT NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    next_retry_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_error      TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    sent_at         TIMESTAMPTZ
);

CREATE INDEX idx_outbox_pending ON outbox_events (next_retry_at ASC)
    WHERE status IN ('PENDING', 'FAILED') AND attempts < 10;

-- Immutable append-only audit trail
CREATE TABLE audit_logs (
    id              BIGSERIAL PRIMARY KEY,
    actor_user_id   UUID REFERENCES users(id) ON DELETE SET NULL,
    actor_role      user_role NOT NULL,
    action          TEXT NOT NULL CHECK (char_length(action) BETWEEN 1 AND 200),
    target_entity   TEXT NOT NULL CHECK (char_length(target_entity) BETWEEN 1 AND 80),
    target_id       TEXT NOT NULL CHECK (char_length(target_id) BETWEEN 1 AND 128),
    ip_address      INET,
    metadata        JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_logs_target ON audit_logs (target_entity, target_id, created_at DESC);
CREATE INDEX idx_audit_logs_actor ON audit_logs (actor_user_id, created_at DESC);

-- -----------------------------------------------------------------------------
-- 11. TRIGGERS: AUTO-TIMESTAMPS, STATE MACHINES, RATINGS, STOCK & IMMUTABILITY
-- -----------------------------------------------------------------------------
DO $$
DECLARE
    tbl TEXT;
BEGIN
    FOREACH tbl IN ARRAY ARRAY[
        'users', 'user_device_tokens', 'subscription_plans', 'restaurants',
        'restaurant_subscriptions', 'menu_items', 'promotions', 'reservations',
        'couriers', 'orders', 'reviews', 'corporate_requests', 'payment_transactions'
    ] LOOP
        EXECUTE format(
            'CREATE TRIGGER trg_%I_updated_at BEFORE UPDATE ON %I FOR EACH ROW EXECUTE FUNCTION app.touch_updated_at();',
            tbl, tbl
        );
    END LOOP;
END;
$$;

-- Immutable audit_logs protection (blocks UPDATE & DELETE even for app role)
CREATE OR REPLACE FUNCTION app.prevent_audit_log_mutation()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'audit_logs is strictly append-only; % is prohibited.', TG_OP;
END;
$$;

CREATE TRIGGER trg_audit_logs_immutable
    BEFORE UPDATE OR DELETE ON audit_logs
    FOR EACH ROW EXECUTE FUNCTION app.prevent_audit_log_mutation();

-- Order status state-machine + automatic timestamping + event logging
CREATE OR REPLACE FUNCTION app.enforce_order_lifecycle()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    -- Validate status transition
    IF OLD.order_status IS DISTINCT FROM NEW.order_status THEN
        IF OLD.order_status IN ('DELIVERED', 'CANCELLED') THEN
            RAISE EXCEPTION 'Cannot transition order % out of terminal state %', OLD.id, OLD.order_status;
        END IF;

        IF NOT (
            (OLD.order_status = 'PLACED'           AND NEW.order_status IN ('ACCEPTED', 'OUT_FOR_DELIVERY', 'CANCELLED')) OR
            (OLD.order_status = 'ACCEPTED'         AND NEW.order_status IN ('PREPARING', 'OUT_FOR_DELIVERY', 'CANCELLED')) OR
            (OLD.order_status = 'PREPARING'        AND NEW.order_status IN ('READY', 'OUT_FOR_DELIVERY', 'CANCELLED')) OR
            (OLD.order_status = 'READY'            AND NEW.order_status IN ('OUT_FOR_DELIVERY', 'DELIVERED', 'CANCELLED')) OR
            (OLD.order_status = 'OUT_FOR_DELIVERY' AND NEW.order_status IN ('DELIVERED', 'CANCELLED'))
        ) THEN
            RAISE EXCEPTION 'Invalid order status transition: % -> %', OLD.order_status, NEW.order_status;
        END IF;

        IF NEW.order_status = 'ACCEPTED'         AND NEW.accepted_at   IS NULL THEN NEW.accepted_at   := NOW(); END IF;
        IF NEW.order_status = 'READY'            AND NEW.ready_at      IS NULL THEN NEW.ready_at      := NOW(); END IF;
        IF NEW.order_status = 'OUT_FOR_DELIVERY' AND NEW.dispatched_at IS NULL THEN NEW.dispatched_at := NOW(); END IF;
        IF NEW.order_status = 'DELIVERED'        THEN NEW.delivered_at := COALESCE(NEW.delivered_at, NOW()); NEW.eta_minutes := 0; END IF;
        IF NEW.order_status = 'CANCELLED'        THEN NEW.cancelled_at := COALESCE(NEW.cancelled_at, NOW()); NEW.eta_minutes := 0; END IF;
    END IF;

    -- Validate payment status transition (never regress PAID -> PENDING)
    IF OLD.payment_status IS DISTINCT FROM NEW.payment_status THEN
        IF NOT (
            (OLD.payment_status = 'PENDING'               AND NEW.payment_status IN ('AWAITING_CONFIRMATION', 'PAID', 'FAILED', 'EXPIRED')) OR
            (OLD.payment_status = 'AWAITING_CONFIRMATION' AND NEW.payment_status IN ('PAID', 'FAILED', 'PENDING')) OR
            (OLD.payment_status = 'PAID'                  AND NEW.payment_status = 'REFUNDED') OR
            (OLD.payment_status IN ('FAILED', 'EXPIRED')  AND NEW.payment_status IN ('PENDING', 'AWAITING_CONFIRMATION'))
        ) THEN
            RAISE EXCEPTION 'Invalid payment status transition: % -> %', OLD.payment_status, NEW.payment_status;
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_orders_enforce_lifecycle
    BEFORE UPDATE ON orders
    FOR EACH ROW EXECUTE FUNCTION app.enforce_order_lifecycle();

-- Prevent non-admin users from escalating roles (allows CONSUMER -> BUSINESS only)
CREATE OR REPLACE FUNCTION app.protect_user_role()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.role IS DISTINCT FROM OLD.role AND NOT app.is_admin() THEN
        IF NOT (OLD.role = 'CONSUMER' AND NEW.role = 'BUSINESS') THEN
            RAISE EXCEPTION 'Unauthorized role change from % to %', OLD.role, NEW.role;
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_users_protect_role
    BEFORE UPDATE OF role ON users
    FOR EACH ROW EXECUTE FUNCTION app.protect_user_role();

-- Prevent non-admin owners from mutating moderation/ownership flags
CREATE OR REPLACE FUNCTION app.protect_restaurant_admin_flags()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NOT app.is_admin() THEN
        IF NEW.is_approved IS DISTINCT FROM OLD.is_approved
           OR NEW.is_suspended IS DISTINCT FROM OLD.is_suspended
           OR NEW.is_sponsored IS DISTINCT FROM OLD.is_sponsored
           OR NEW.owner_user_id IS DISTINCT FROM OLD.owner_user_id THEN
            RAISE EXCEPTION 'Only administrators may change approval, suspension, sponsorship, or ownership flags.';
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_restaurants_protect_admin_flags
    BEFORE UPDATE ON restaurants
    FOR EACH ROW EXECUTE FUNCTION app.protect_restaurant_admin_flags();

-- Record status transitions & enqueue real-time outbox event
CREATE OR REPLACE FUNCTION app.log_order_status_event()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, app
AS $$
BEGIN
    IF TG_OP = 'INSERT' OR OLD.order_status IS DISTINCT FROM NEW.order_status THEN
        INSERT INTO order_status_events (order_id, from_status, to_status, actor_user_id)
        VALUES (NEW.id, CASE WHEN TG_OP = 'UPDATE' THEN OLD.order_status ELSE NULL END, NEW.order_status, app.current_user_id());

        INSERT INTO outbox_events (topic, aggregate_type, aggregate_id, payload)
        VALUES (
            'order.status_changed',
            'order',
            NEW.id::TEXT,
            jsonb_build_object(
                'order_id', NEW.id,
                'order_code', NEW.order_code,
                'restaurant_id', NEW.restaurant_id,
                'user_id', NEW.user_id,
                'status', NEW.order_status,
                'payment_status', NEW.payment_status,
                'eta_minutes', NEW.eta_minutes
            )
        );
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_orders_log_status
    AFTER INSERT OR UPDATE ON orders
    FOR EACH ROW EXECUTE FUNCTION app.log_order_status_event();

-- Reservation state-machine lock
CREATE OR REPLACE FUNCTION app.enforce_reservation_lifecycle()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF OLD.status IS DISTINCT FROM NEW.status THEN
        IF OLD.status IN ('COMPLETED', 'CANCELLED', 'NO_SHOW') AND NOT app.is_admin() THEN
            RAISE EXCEPTION 'Cannot reopen reservation % from terminal state %', OLD.id, OLD.status;
        END IF;

        IF NEW.status = 'CHECKED_IN' AND NEW.checked_in_at IS NULL THEN
            NEW.checked_in_at := NOW();
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_reservations_enforce_lifecycle
    BEFORE UPDATE ON reservations
    FOR EACH ROW EXECUTE FUNCTION app.enforce_reservation_lifecycle();

-- Recompute restaurant rating_avg & review_count automatically
CREATE OR REPLACE FUNCTION app.recompute_restaurant_rating()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, app
AS $$
DECLARE
    target_rest_id BIGINT := COALESCE(NEW.restaurant_id, OLD.restaurant_id);
BEGIN
    UPDATE restaurants r
    SET rating_avg = COALESCE(sub.avg_rating, 0.0),
        review_count = COALESCE(sub.cnt, 0)
    FROM (
        SELECT ROUND(AVG(overall_rating), 1) AS avg_rating,
               COUNT(*)::INTEGER AS cnt
        FROM reviews
        WHERE restaurant_id = target_rest_id AND is_flagged = FALSE
    ) sub
    WHERE r.id = target_rest_id;

    IF TG_OP = 'UPDATE' AND OLD.restaurant_id IS DISTINCT FROM NEW.restaurant_id THEN
        UPDATE restaurants r
        SET rating_avg = COALESCE(sub.avg_rating, 0.0),
            review_count = COALESCE(sub.cnt, 0)
        FROM (
            SELECT ROUND(AVG(overall_rating), 1) AS avg_rating,
                   COUNT(*)::INTEGER AS cnt
            FROM reviews
            WHERE restaurant_id = OLD.restaurant_id AND is_flagged = FALSE
        ) sub
        WHERE r.id = OLD.restaurant_id;
    END IF;

    RETURN NULL;
END;
$$;

CREATE TRIGGER trg_reviews_recompute_rating
    AFTER INSERT OR UPDATE OF overall_rating, is_flagged, restaurant_id OR DELETE ON reviews
    FOR EACH ROW EXECUTE FUNCTION app.recompute_restaurant_rating();

-- Auto-sold-out for daily dishes when stock hits zero
CREATE OR REPLACE FUNCTION app.sync_daily_dish_availability()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.is_daily_dish AND NEW.auto_sold_out AND NEW.daily_stock <= 0 THEN
        NEW.is_available := FALSE;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_menu_items_auto_sold_out
    BEFORE INSERT OR UPDATE OF daily_stock, auto_sold_out, is_daily_dish ON menu_items
    FOR EACH ROW EXECUTE FUNCTION app.sync_daily_dish_availability();

-- Atomically decrement daily dish stock when an order item is inserted
CREATE OR REPLACE FUNCTION app.decrement_daily_dish_stock()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, app
AS $$
DECLARE
    updated_rows INTEGER;
BEGIN
    IF NEW.menu_item_id IS NULL THEN
        RETURN NEW;
    END IF;

    UPDATE menu_items
    SET daily_stock = daily_stock - NEW.quantity
    WHERE id = NEW.menu_item_id
      AND is_daily_dish = TRUE
      AND is_available = TRUE
      AND is_expired = FALSE
      AND daily_stock >= NEW.quantity;

    GET DIAGNOSTICS updated_rows = ROW_COUNT;

    IF updated_rows = 0 AND EXISTS (
        SELECT 1 FROM menu_items WHERE id = NEW.menu_item_id AND is_daily_dish = TRUE
    ) THEN
        RAISE EXCEPTION 'Insufficient daily dish stock for menu_item_id %', NEW.menu_item_id;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_order_items_decrement_stock
    BEFORE INSERT ON order_items
    FOR EACH ROW EXECUTE FUNCTION app.decrement_daily_dish_stock();

-- -----------------------------------------------------------------------------
-- 12. POSTGIS DISCOVERY & REAL-TIME DELIVERY FUNCTIONS
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION app.find_nearby_restaurants(
    p_lng           DOUBLE PRECISION,
    p_lat           DOUBLE PRECISION,
    p_radius_meters DOUBLE PRECISION DEFAULT 10000,
    p_category      TEXT DEFAULT NULL,
    p_search        TEXT DEFAULT NULL,
    p_limit         INTEGER DEFAULT 30
)
RETURNS TABLE (
    id                  BIGINT,
    name                TEXT,
    category            TEXT,
    neighborhood        TEXT,
    latitude            DOUBLE PRECISION,
    longitude           DOUBLE PRECISION,
    distance_km         NUMERIC,
    avg_price_kz        INTEGER,
    rating_avg          NUMERIC,
    review_count        INTEGER,
    is_open             BOOLEAN,
    is_sponsored        BOOLEAN,
    storefront_theme    storefront_theme,
    delivery_fee_kz     INTEGER,
    eta_minutes         SMALLINT,
    hero_image_url      TEXT
)
LANGUAGE sql
STABLE
AS $$
    WITH origin AS (
        SELECT ST_SetSRID(ST_MakePoint(p_lng, p_lat), 4326)::geography AS pt
    )
    SELECT
        r.id,
        r.name,
        r.category,
        r.neighborhood,
        ST_Y(r.location::geometry) AS latitude,
        ST_X(r.location::geometry) AS longitude,
        ROUND((ST_Distance(r.location, o.pt) / 1000.0)::NUMERIC, 1) AS distance_km,
        r.avg_price_kz,
        r.rating_avg,
        r.review_count,
        r.is_open,
        r.is_sponsored,
        r.storefront_theme,
        r.delivery_fee_kz,
        r.eta_minutes,
        r.hero_image_url
    FROM restaurants r
    CROSS JOIN origin o
    WHERE r.is_approved = TRUE
      AND r.is_suspended = FALSE
      AND ST_DWithin(r.location, o.pt, GREATEST(p_radius_meters, 100))
      AND (p_category IS NULL OR r.category = p_category)
      AND (p_search IS NULL OR r.name ILIKE '%' || p_search || '%' OR r.specialty ILIKE '%' || p_search || '%')
    ORDER BY r.is_sponsored DESC, distance_km ASC, r.rating_avg DESC
    LIMIT LEAST(GREATEST(p_limit, 1), 100);
$$;

CREATE OR REPLACE FUNCTION app.record_courier_location(
    p_order_id      UUID,
    p_courier_id    UUID,
    p_lng           DOUBLE PRECISION,
    p_lat           DOUBLE PRECISION,
    p_heading_deg   NUMERIC DEFAULT NULL,
    p_speed_kmh     NUMERIC DEFAULT NULL,
    p_accuracy_m    NUMERIC DEFAULT NULL
)
RETURNS INTEGER -- updated ETA in minutes (or NULL if destination missing)
LANGUAGE plpgsql
AS $$
DECLARE
    v_point        GEOGRAPHY(POINT, 4326) := ST_SetSRID(ST_MakePoint(p_lng, p_lat), 4326)::geography;
    v_dest         GEOGRAPHY(POINT, 4326);
    v_dist_km      DOUBLE PRECISION;
    v_eta_minutes  INTEGER;
BEGIN
    SELECT delivery_location INTO v_dest
    FROM orders
    WHERE id = p_order_id
      AND order_status IN ('READY', 'OUT_FOR_DELIVERY');

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Order % is not active for delivery tracking.', p_order_id;
    END IF;

    INSERT INTO delivery_location_updates (order_id, courier_id, location, heading_deg, speed_kmh, accuracy_m)
    VALUES (p_order_id, p_courier_id, v_point, p_heading_deg, p_speed_kmh, p_accuracy_m);

    IF v_dest IS NOT NULL THEN
        v_dist_km := ST_Distance(v_point, v_dest) / 1000.0;
        v_eta_minutes := LEAST(GREATEST(CEIL(v_dist_km / 0.42)::INTEGER, 1), 180); -- ~25 km/h urban avg
    END IF;

    UPDATE orders
    SET courier_location = v_point,
        eta_minutes = COALESCE(v_eta_minutes, eta_minutes)
    WHERE id = p_order_id;

    IF p_courier_id IS NOT NULL THEN
        UPDATE couriers
        SET current_location = v_point,
            last_ping_at = NOW()
        WHERE id = p_courier_id;
    END IF;

    RETURN v_eta_minutes;
END;
$$;

-- -----------------------------------------------------------------------------
-- 13. ROW-LEVEL SECURITY (RLS) — ZERO-TRUST MULTI-TENANT ISOLATION
-- -----------------------------------------------------------------------------
ALTER TABLE users                     ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_device_tokens        ENABLE ROW LEVEL SECURITY;
ALTER TABLE restaurants               ENABLE ROW LEVEL SECURITY;
ALTER TABLE menu_items                ENABLE ROW LEVEL SECURITY;
ALTER TABLE promotions                ENABLE ROW LEVEL SECURITY;
ALTER TABLE reservations              ENABLE ROW LEVEL SECURITY;
ALTER TABLE couriers                  ENABLE ROW LEVEL SECURITY;
ALTER TABLE orders                    ENABLE ROW LEVEL SECURITY;
ALTER TABLE order_items               ENABLE ROW LEVEL SECURITY;
ALTER TABLE order_status_events       ENABLE ROW LEVEL SECURITY;
ALTER TABLE delivery_location_updates ENABLE ROW LEVEL SECURITY;
ALTER TABLE reviews                   ENABLE ROW LEVEL SECURITY;
ALTER TABLE favorites                 ENABLE ROW LEVEL SECURITY;
ALTER TABLE notifications             ENABLE ROW LEVEL SECURITY;
ALTER TABLE corporate_requests        ENABLE ROW LEVEL SECURITY;
ALTER TABLE payment_transactions      ENABLE ROW LEVEL SECURITY;
ALTER TABLE payment_webhook_events    ENABLE ROW LEVEL SECURITY;
ALTER TABLE outbox_events             ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit_logs                ENABLE ROW LEVEL SECURITY;

-- Users: self or admin (blocks self-assigning ADMIN/CORPORATE/COURIER)
CREATE POLICY users_self_or_admin_select ON users
    FOR SELECT USING (id = app.current_user_id() OR app.is_admin());
CREATE POLICY users_self_insert ON users
    FOR INSERT WITH CHECK (
        app.is_admin() OR (id = app.current_user_id() AND role IN ('CONSUMER', 'BUSINESS'))
    );
CREATE POLICY users_self_update ON users
    FOR UPDATE USING (id = app.current_user_id() OR app.is_admin())
    WITH CHECK (app.is_admin() OR (id = app.current_user_id() AND role IN ('CONSUMER', 'BUSINESS')));
CREATE POLICY users_self_delete ON users
    FOR DELETE USING (id = app.current_user_id() OR app.is_admin());

-- Device tokens: self only
CREATE POLICY tokens_owner_all ON user_device_tokens
    FOR ALL USING (user_id = app.current_user_id() OR app.is_admin())
    WITH CHECK (user_id = app.current_user_id() OR app.is_admin());

-- Restaurants: approved public read; owners see/update their own; admin all
CREATE POLICY restaurants_public_select ON restaurants
    FOR SELECT USING (
        (is_approved = TRUE AND is_suspended = FALSE)
        OR owner_user_id = app.current_user_id()
        OR app.is_admin()
    );
CREATE POLICY restaurants_owner_insert ON restaurants
    FOR INSERT WITH CHECK (
        app.is_admin() OR (
            owner_user_id = app.current_user_id()
            AND is_approved = FALSE
            AND is_suspended = FALSE
            AND is_sponsored = FALSE
        )
    );
CREATE POLICY restaurants_owner_update ON restaurants
    FOR UPDATE USING (owner_user_id = app.current_user_id() OR app.is_admin())
    WITH CHECK (app.is_admin() OR owner_user_id = app.current_user_id());

-- Menu items & promotions: public read for approved venues; owner/admin write
CREATE POLICY menu_items_select ON menu_items
    FOR SELECT USING (
        app.is_admin() OR EXISTS (
            SELECT 1 FROM restaurants r
            WHERE r.id = menu_items.restaurant_id
              AND ((r.is_approved AND NOT r.is_suspended) OR r.owner_user_id = app.current_user_id())
        )
    );
CREATE POLICY menu_items_owner_write ON menu_items
    FOR ALL USING (
        app.is_admin() OR EXISTS (
            SELECT 1 FROM restaurants r
            WHERE r.id = menu_items.restaurant_id AND r.owner_user_id = app.current_user_id()
        )
    )
    WITH CHECK (
        app.is_admin() OR EXISTS (
            SELECT 1 FROM restaurants r
            WHERE r.id = menu_items.restaurant_id AND r.owner_user_id = app.current_user_id()
        )
    );

CREATE POLICY promotions_select ON promotions
    FOR SELECT USING (
        app.is_admin() OR EXISTS (
            SELECT 1 FROM restaurants r
            WHERE r.id = promotions.restaurant_id
              AND ((r.is_approved AND NOT r.is_suspended) OR r.owner_user_id = app.current_user_id())
        )
    );
CREATE POLICY promotions_owner_write ON promotions
    FOR ALL USING (
        app.is_admin() OR EXISTS (
            SELECT 1 FROM restaurants r
            WHERE r.id = promotions.restaurant_id AND r.owner_user_id = app.current_user_id()
        )
    )
    WITH CHECK (
        app.is_admin() OR EXISTS (
            SELECT 1 FROM restaurants r
            WHERE r.id = promotions.restaurant_id AND r.owner_user_id = app.current_user_id()
        )
    );

-- Reservations: guest, restaurant owner, or admin
CREATE POLICY reservations_scoped_select ON reservations
    FOR SELECT USING (
        user_id = app.current_user_id()
        OR app.is_admin()
        OR EXISTS (SELECT 1 FROM restaurants r WHERE r.id = reservations.restaurant_id AND r.owner_user_id = app.current_user_id())
    );
CREATE POLICY reservations_guest_insert ON reservations
    FOR INSERT WITH CHECK (user_id = app.current_user_id() AND status = 'PENDING');
CREATE POLICY reservations_scoped_update ON reservations
    FOR UPDATE USING (
        user_id = app.current_user_id()
        OR app.is_admin()
        OR EXISTS (SELECT 1 FROM restaurants r WHERE r.id = reservations.restaurant_id AND r.owner_user_id = app.current_user_id())
    );

-- Couriers: self, admin, or restaurants/customers with an active order assigned
CREATE POLICY couriers_scoped_select ON couriers
    FOR SELECT USING (
        user_id = app.current_user_id()
        OR app.is_admin()
        OR EXISTS (SELECT 1 FROM orders o WHERE o.courier_id = couriers.id)
    );
CREATE POLICY couriers_self_update ON couriers
    FOR UPDATE USING (user_id = app.current_user_id() OR app.is_admin())
    WITH CHECK (user_id = app.current_user_id() OR app.is_admin());

-- Orders: customer, restaurant owner, assigned courier, or admin
CREATE POLICY orders_scoped_select ON orders
    FOR SELECT USING (
        user_id = app.current_user_id()
        OR app.is_admin()
        OR EXISTS (SELECT 1 FROM restaurants r WHERE r.id = orders.restaurant_id AND r.owner_user_id = app.current_user_id())
        OR EXISTS (SELECT 1 FROM couriers c WHERE c.id = orders.courier_id AND c.user_id = app.current_user_id())
    );
CREATE POLICY orders_customer_insert ON orders
    FOR INSERT WITH CHECK (
        user_id = app.current_user_id()
        AND order_status = 'PLACED'
        AND payment_status IN ('PENDING', 'AWAITING_CONFIRMATION')
    );
CREATE POLICY orders_scoped_update ON orders
    FOR UPDATE USING (
        user_id = app.current_user_id()
        OR app.is_admin()
        OR EXISTS (SELECT 1 FROM restaurants r WHERE r.id = orders.restaurant_id AND r.owner_user_id = app.current_user_id())
        OR EXISTS (SELECT 1 FROM couriers c WHERE c.id = orders.courier_id AND c.user_id = app.current_user_id())
    );

-- Order items & status events follow parent order visibility
CREATE POLICY order_items_select ON order_items
    FOR SELECT USING (EXISTS (SELECT 1 FROM orders o WHERE o.id = order_items.order_id));
CREATE POLICY order_items_insert ON order_items
    FOR INSERT WITH CHECK (EXISTS (SELECT 1 FROM orders o WHERE o.id = order_items.order_id AND o.user_id = app.current_user_id()));
CREATE POLICY order_events_select ON order_status_events
    FOR SELECT USING (EXISTS (SELECT 1 FROM orders o WHERE o.id = order_status_events.order_id));
CREATE POLICY delivery_pings_select ON delivery_location_updates
    FOR SELECT USING (EXISTS (SELECT 1 FROM orders o WHERE o.id = delivery_location_updates.order_id));

-- Reviews: public read when unflagged, signed-in create, admin moderation
CREATE POLICY reviews_public_select ON reviews
    FOR SELECT USING (is_flagged = FALSE OR user_id = app.current_user_id() OR app.is_admin());
CREATE POLICY reviews_author_insert ON reviews
    FOR INSERT WITH CHECK (user_id = app.current_user_id() AND is_flagged = FALSE);
CREATE POLICY reviews_admin_update ON reviews
    FOR UPDATE USING (app.is_admin());
CREATE POLICY reviews_admin_delete ON reviews
    FOR DELETE USING (app.is_admin());

-- Favorites, notifications, corporate requests, payments, webhooks, outbox, audit logs
CREATE POLICY favorites_owner_all ON favorites
    FOR ALL USING (user_id = app.current_user_id() OR app.is_admin())
    WITH CHECK (user_id = app.current_user_id() OR app.is_admin());

CREATE POLICY notifications_owner_all ON notifications
    FOR ALL USING (user_id = app.current_user_id() OR app.is_admin())
    WITH CHECK (user_id = app.current_user_id() OR app.is_admin());

CREATE POLICY corporate_owner_select ON corporate_requests
    FOR SELECT USING (user_id = app.current_user_id() OR app.is_admin());
CREATE POLICY corporate_owner_insert ON corporate_requests
    FOR INSERT WITH CHECK (user_id = app.current_user_id() AND status = 'PENDING');
CREATE POLICY corporate_admin_update ON corporate_requests
    FOR UPDATE USING (app.is_admin());

CREATE POLICY payments_scoped_select ON payment_transactions
    FOR SELECT USING (
        user_id = app.current_user_id()
        OR app.is_admin()
        OR CURRENT_USER = 'pitaqui_webhook_worker'
        OR EXISTS (SELECT 1 FROM restaurants r WHERE r.id = payment_transactions.restaurant_id AND r.owner_user_id = app.current_user_id())
    );
CREATE POLICY payments_worker_write ON payment_transactions
    FOR ALL USING (app.is_admin() OR CURRENT_USER = 'pitaqui_webhook_worker')
    WITH CHECK (app.is_admin() OR CURRENT_USER = 'pitaqui_webhook_worker');

CREATE POLICY webhooks_worker_or_admin ON payment_webhook_events
    FOR ALL USING (app.is_admin() OR CURRENT_USER = 'pitaqui_webhook_worker')
    WITH CHECK (app.is_admin() OR CURRENT_USER = 'pitaqui_webhook_worker');

CREATE POLICY outbox_worker_or_admin ON outbox_events
    FOR ALL USING (app.is_admin() OR CURRENT_USER = 'pitaqui_webhook_worker')
    WITH CHECK (app.is_admin() OR CURRENT_USER = 'pitaqui_webhook_worker');

CREATE POLICY audit_admin_select ON audit_logs
    FOR SELECT USING (app.is_admin());
CREATE POLICY audit_admin_insert ON audit_logs
    FOR INSERT WITH CHECK (app.is_admin());

-- -----------------------------------------------------------------------------
-- 14. OPERATIONAL & ANALYTICS VIEWS
-- -----------------------------------------------------------------------------
CREATE OR REPLACE VIEW v_live_daily_dishes
WITH (security_invoker = true) AS
SELECT
    m.id AS dish_id,
    m.restaurant_id,
    r.name AS restaurant_name,
    r.neighborhood,
    r.storefront_theme,
    m.name AS dish_name,
    m.description,
    m.price_kz,
    m.daily_stock,
    m.daily_time_window,
    m.daily_valid_date,
    m.image_url,
    CASE
        WHEN NOT m.is_available OR m.is_expired OR m.daily_stock <= 0 THEN 'SOLD_OUT'
        WHEN m.daily_stock <= 5 THEN 'LOW_STOCK'
        ELSE 'AVAILABLE'
    END AS availability_status
FROM menu_items m
JOIN restaurants r ON r.id = m.restaurant_id
WHERE m.is_daily_dish = TRUE
  AND m.is_expired = FALSE
  AND r.is_approved = TRUE
  AND r.is_suspended = FALSE;

CREATE OR REPLACE VIEW v_active_deliveries
WITH (security_invoker = true) AS
SELECT
    o.id AS order_id,
    o.order_code,
    o.restaurant_id,
    r.name AS restaurant_name,
    o.user_id,
    o.order_status,
    o.payment_status,
    o.eta_minutes,
    o.courier_id,
    COALESCE(c.full_name, o.courier_name_snapshot) AS courier_name,
    COALESCE(c.phone_e164, o.courier_phone_snapshot) AS courier_phone,
    ST_Y(o.restaurant_location::geometry) AS restaurant_lat,
    ST_X(o.restaurant_location::geometry) AS restaurant_lng,
    ST_Y(o.courier_location::geometry) AS courier_lat,
    ST_X(o.courier_location::geometry) AS courier_lng,
    ST_Y(o.delivery_location::geometry) AS delivery_lat,
    ST_X(o.delivery_location::geometry) AS delivery_lng,
    ROUND((ST_Distance(o.courier_location, o.delivery_location) / 1000.0)::NUMERIC, 2) AS remaining_km,
    o.updated_at
FROM orders o
JOIN restaurants r ON r.id = o.restaurant_id
LEFT JOIN couriers c ON c.id = o.courier_id
WHERE o.order_status IN ('ACCEPTED', 'PREPARING', 'READY', 'OUT_FOR_DELIVERY');

CREATE OR REPLACE VIEW v_restaurant_kpis
WITH (security_invoker = true) AS
SELECT
    r.id AS restaurant_id,
    r.name,
    r.subscription_plan,
    r.rating_avg,
    r.review_count,
    r.views_count,
    COUNT(DISTINCT o.id) FILTER (WHERE o.created_at >= NOW() - INTERVAL '30 days' AND o.order_status <> 'CANCELLED') AS orders_30d,
    COALESCE(SUM(o.total_kz) FILTER (WHERE o.created_at >= NOW() - INTERVAL '30 days' AND o.payment_status = 'PAID'), 0) AS revenue_paid_kz_30d,
    COUNT(DISTINCT res.id) FILTER (WHERE res.reservation_date >= CURRENT_DATE - 30 AND res.status IN ('CONFIRMED', 'CHECKED_IN', 'COMPLETED')) AS reservations_30d,
    COUNT(DISTINCT o.id) FILTER (WHERE o.order_status IN ('PLACED', 'ACCEPTED', 'PREPARING', 'READY', 'OUT_FOR_DELIVERY')) AS live_active_orders
FROM restaurants r
LEFT JOIN orders o ON o.restaurant_id = r.id
LEFT JOIN reservations res ON res.restaurant_id = r.id
GROUP BY r.id;

-- -----------------------------------------------------------------------------
-- 15. LEAST-PRIVILEGE DATABASE ROLES (No passwords embedded — bind via IAM/Vault)
-- -----------------------------------------------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'pitaqui_app') THEN
        CREATE ROLE pitaqui_app NOLOGIN NOBYPASSRLS;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'pitaqui_webhook_worker') THEN
        CREATE ROLE pitaqui_webhook_worker NOLOGIN;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'pitaqui_readonly') THEN
        CREATE ROLE pitaqui_readonly NOLOGIN;
    END IF;
END;
$$;

GRANT USAGE ON SCHEMA public, app TO pitaqui_app, pitaqui_webhook_worker, pitaqui_readonly;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO pitaqui_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO pitaqui_app;
REVOKE UPDATE, DELETE ON audit_logs FROM pitaqui_app; -- enforce append-only at grant level too
GRANT SELECT, INSERT, UPDATE ON payment_transactions, payment_webhook_events, outbox_events, orders TO pitaqui_webhook_worker;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO pitaqui_webhook_worker;
GRANT SELECT ON ALL TABLES IN SCHEMA public TO pitaqui_readonly;

-- -----------------------------------------------------------------------------
-- 16. RANKINGS, DISH REVIEWS, TOURIST EXPERIENCE, PARTNER CONTRACTS & PAYOUTS
--     (Additive idempotent migration — safe to apply on existing v2 databases)
-- -----------------------------------------------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'documents_review_status') THEN
        CREATE TYPE documents_review_status AS ENUM ('MISSING', 'PENDING_REVIEW', 'VERIFIED', 'CHANGES_REQUESTED');
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'partner_doc_type') THEN
        CREATE TYPE partner_doc_type AS ENUM ('BUSINESS_LICENSE', 'TAX_CERTIFICATE', 'HYGIENE_LICENSE', 'OWNER_ID', 'BANK_PROOF');
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'visit_time_slot') THEN
        CREATE TYPE visit_time_slot AS ENUM ('MORNING', 'LUNCH', 'SUNSET', 'DINNER');
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'payout_status') THEN
        CREATE TYPE payout_status AS ENUM ('PENDING', 'APPROVED', 'PAID', 'REJECTED');
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'payout_method') THEN
        CREATE TYPE payout_method AS ENUM ('BANK_TRANSFER', 'MULTICAIXA_EXPRESS');
    END IF;
END;
$$;

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS tourist_mode BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE restaurants
    ADD COLUMN IF NOT EXISTS likes_count INTEGER NOT NULL DEFAULT 0 CHECK (likes_count >= 0),
    ADD COLUMN IF NOT EXISTS shares_count INTEGER NOT NULL DEFAULT 0 CHECK (shares_count >= 0),
    ADD COLUMN IF NOT EXISTS best_time_to_visit VARCHAR(60) NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS peak_hours_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    ADD COLUMN IF NOT EXISTS is_tourist_friendly BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS languages_spoken TEXT[] NOT NULL DEFAULT ARRAY['PT']::TEXT[],
    ADD COLUMN IF NOT EXISTS contract_accepted BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS contract_version VARCHAR(24) NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS contract_accepted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS documents_status documents_review_status NOT NULL DEFAULT 'MISSING',
    ADD COLUMN IF NOT EXISTS admin_review_note VARCHAR(400) NOT NULL DEFAULT '';

ALTER TABLE menu_items
    ADD COLUMN IF NOT EXISTS likes_count INTEGER NOT NULL DEFAULT 0 CHECK (likes_count >= 0),
    ADD COLUMN IF NOT EXISTS shares_count INTEGER NOT NULL DEFAULT 0 CHECK (shares_count >= 0),
    ADD COLUMN IF NOT EXISTS recommendations_count INTEGER NOT NULL DEFAULT 0 CHECK (recommendations_count >= 0),
    ADD COLUMN IF NOT EXISTS review_count INTEGER NOT NULL DEFAULT 0 CHECK (review_count >= 0),
    ADD COLUMN IF NOT EXISTS rating_avg NUMERIC(3,2) NOT NULL DEFAULT 0.00 CHECK (rating_avg BETWEEN 0 AND 5),
    ADD COLUMN IF NOT EXISTS is_tourist_favorite BOOLEAN NOT NULL DEFAULT FALSE;

-- Per-user restaurant & dish engagement log (prevents double-likes and tracks peak visit windows)
CREATE TABLE IF NOT EXISTS restaurant_engagements (
    id              BIGSERIAL PRIMARY KEY,
    restaurant_id   BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE CASCADE,
    user_id         UUID REFERENCES users(id) ON DELETE SET NULL,
    event_type      VARCHAR(16) NOT NULL CHECK (event_type IN ('VIEW', 'LIKE', 'SHARE')),
    time_slot       visit_time_slot NOT NULL DEFAULT 'LUNCH',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_rest_engagements_rest_time ON restaurant_engagements(restaurant_id, time_slot, created_at DESC);
CREATE UNIQUE INDEX IF NOT EXISTS uq_rest_like_per_user ON restaurant_engagements(restaurant_id, user_id) WHERE event_type = 'LIKE' AND user_id IS NOT NULL;

CREATE TABLE IF NOT EXISTS dish_reviews (
    id              BIGSERIAL PRIMARY KEY,
    dish_id         BIGINT NOT NULL REFERENCES menu_items(id) ON DELETE CASCADE,
    restaurant_id   BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE CASCADE,
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    author_name     VARCHAR(100) NOT NULL,
    rating          SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment         VARCHAR(600) NOT NULL DEFAULT '',
    recommended     BOOLEAN NOT NULL DEFAULT TRUE,
    best_time_slot  visit_time_slot NOT NULL DEFAULT 'LUNCH',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_dish_reviews_dish ON dish_reviews(dish_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_dish_reviews_rest ON dish_reviews(restaurant_id, created_at DESC);

-- Legal partner contract acceptances (immutable history per version)
CREATE TABLE IF NOT EXISTS restaurant_contracts (
    id                  BIGSERIAL PRIMARY KEY,
    restaurant_id       BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE CASCADE,
    accepted_by_user_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    contract_version    VARCHAR(24) NOT NULL,
    contract_sha256     CHAR(64),
    accepted_ip         INET,
    accepted_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (restaurant_id, contract_version)
);

-- Uploaded compliance documents for admin review before storefront launch
CREATE TABLE IF NOT EXISTS restaurant_documents (
    id                  BIGSERIAL PRIMARY KEY,
    restaurant_id       BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE CASCADE,
    uploaded_by_user_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    doc_type            partner_doc_type NOT NULL,
    file_name           VARCHAR(160) NOT NULL,
    storage_uri         TEXT NOT NULL,
    mime_type           VARCHAR(80) NOT NULL DEFAULT 'application/pdf',
    status              documents_review_status NOT NULL DEFAULT 'PENDING_REVIEW',
    reviewer_note       VARCHAR(300) NOT NULL DEFAULT '',
    reviewed_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    uploaded_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    reviewed_at         TIMESTAMPTZ,
    UNIQUE (restaurant_id, doc_type)
);

-- Restaurant payout requests managed by PITAQUI Administration
CREATE TABLE IF NOT EXISTS payout_requests (
    id                  BIGSERIAL PRIMARY KEY,
    restaurant_id       BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE RESTRICT,
    owner_user_id       UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    amount_kz           BIGINT NOT NULL CHECK (amount_kz > 0 AND amount_kz <= 100000000),
    method              payout_method NOT NULL DEFAULT 'BANK_TRANSFER',
    account_hint        VARCHAR(120) NOT NULL CHECK (char_length(account_hint) >= 6),
    notes               VARCHAR(300) NOT NULL DEFAULT '',
    status              payout_status NOT NULL DEFAULT 'PENDING',
    payout_reference    VARCHAR(100) NOT NULL DEFAULT '',
    admin_note          VARCHAR(300) NOT NULL DEFAULT '',
    requested_by_uid    UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    reviewed_by_uid     UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_payout_requests_rest_status ON payout_requests(restaurant_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_payout_requests_owner ON payout_requests(owner_user_id, created_at DESC);

-- Recompute menu item stats on every dish review change
CREATE OR REPLACE FUNCTION fn_sync_dish_review_stats()
RETURNS TRIGGER LANGUAGE plpgsql SECURITY DEFINER AS $$
DECLARE
    target_dish BIGINT := COALESCE(NEW.dish_id, OLD.dish_id);
BEGIN
    UPDATE menu_items m
    SET review_count = stats.cnt,
        rating_avg = COALESCE(stats.avg_rating, 0.00),
        recommendations_count = stats.recs,
        updated_at = NOW()
    FROM (
        SELECT COUNT(*)::INT AS cnt,
               ROUND(AVG(rating)::NUMERIC, 2) AS avg_rating,
               COUNT(*) FILTER (WHERE recommended)::INT AS recs
        FROM dish_reviews
        WHERE dish_id = target_dish
    ) stats
    WHERE m.id = target_dish;
    RETURN NULL;
END;
$$;
DROP TRIGGER IF EXISTS trg_sync_dish_review_stats ON dish_reviews;
CREATE TRIGGER trg_sync_dish_review_stats
    AFTER INSERT OR UPDATE OR DELETE ON dish_reviews
    FOR EACH ROW EXECUTE FUNCTION fn_sync_dish_review_stats();

-- Enforce contract acceptance and all 5 required compliance docs before storefront approval
CREATE OR REPLACE FUNCTION fn_enforce_contract_before_approval()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
DECLARE
    required_count INT;
BEGIN
    IF NEW.is_approved = TRUE AND (OLD.is_approved IS DISTINCT FROM TRUE) THEN
        IF NEW.contract_accepted IS NOT TRUE THEN
            RAISE EXCEPTION 'Cannot approve storefront %: partner contract must be accepted first.', NEW.id;
        END IF;
        SELECT COUNT(DISTINCT doc_type) INTO required_count
        FROM restaurant_documents
        WHERE restaurant_id = NEW.id
          AND doc_type IN ('BUSINESS_LICENSE', 'TAX_CERTIFICATE', 'HYGIENE_LICENSE', 'OWNER_ID', 'BANK_PROOF');
        IF required_count < 5 THEN
            RAISE EXCEPTION 'Cannot approve storefront %: all 5 required compliance documents must be uploaded (found %).', NEW.id, required_count;
        END IF;
    END IF;
    RETURN NEW;
END;
$$;
DROP TRIGGER IF EXISTS trg_enforce_contract_before_approval ON restaurants;
CREATE TRIGGER trg_enforce_contract_before_approval
    BEFORE UPDATE ON restaurants
    FOR EACH ROW EXECUTE FUNCTION fn_enforce_contract_before_approval();

-- Enforce payout balance & state machine transitions
CREATE OR REPLACE FUNCTION fn_enforce_payout_rules()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
DECLARE
    gross_paid BIGINT;
    already_reserved BIGINT;
    available_kz BIGINT;
BEGIN
    IF TG_OP = 'INSERT' THEN
        IF NEW.status <> 'PENDING' THEN
            RAISE EXCEPTION 'New payout requests must start in PENDING status.';
        END IF;
        SELECT COALESCE(SUM(total_kz), 0) INTO gross_paid
        FROM orders
        WHERE restaurant_id = NEW.restaurant_id AND payment_status = 'PAID' AND order_status <> 'CANCELLED';

        SELECT COALESCE(SUM(amount_kz), 0) INTO already_reserved
        FROM payout_requests
        WHERE restaurant_id = NEW.restaurant_id AND status <> 'REJECTED';

        available_kz := GREATEST(0, gross_paid - already_reserved);
        IF NEW.amount_kz > available_kz THEN
            RAISE EXCEPTION 'Requested payout (% Kz) exceeds available balance (% Kz).', NEW.amount_kz, available_kz;
        END IF;
    ELSIF TG_OP = 'UPDATE' THEN
        IF NEW.amount_kz <> OLD.amount_kz OR NEW.restaurant_id <> OLD.restaurant_id OR NEW.owner_user_id <> OLD.owner_user_id THEN
            RAISE EXCEPTION 'Payout amount, restaurant, and owner are immutable after submission.';
        END IF;
        IF NOT (
            NEW.status = OLD.status OR
            (OLD.status = 'PENDING' AND NEW.status IN ('APPROVED', 'PAID', 'REJECTED')) OR
            (OLD.status = 'APPROVED' AND NEW.status IN ('PAID', 'REJECTED'))
        ) THEN
            RAISE EXCEPTION 'Invalid payout status transition from % to %.', OLD.status, NEW.status;
        END IF;
        NEW.updated_at := NOW();
    END IF;
    RETURN NEW;
END;
$$;
DROP TRIGGER IF EXISTS trg_enforce_payout_rules ON payout_requests;
CREATE TRIGGER trg_enforce_payout_rules
    BEFORE INSERT OR UPDATE ON payout_requests
    FOR EACH ROW EXECUTE FUNCTION fn_enforce_payout_rules();

-- Ranking & Payout Views (security_invoker preserves caller RLS)
CREATE OR REPLACE VIEW v_restaurant_rankings
WITH (security_invoker = true) AS
SELECT
    r.id AS restaurant_id,
    r.name,
    r.neighborhood,
    r.is_open,
    r.is_tourist_friendly,
    r.languages_spoken,
    r.best_time_to_visit,
    r.views_count,
    r.likes_count,
    r.shares_count,
    r.review_count,
    r.rating_avg,
    ROUND((r.views_count * 1.0 + r.likes_count * 3.0 + r.shares_count * 4.5 + r.review_count * 5.0 + r.rating_avg * 10.0)::NUMERIC, 2) AS visit_rank_score
FROM restaurants r
WHERE r.is_approved = TRUE AND r.is_suspended = FALSE;

CREATE OR REPLACE VIEW v_dish_rankings
WITH (security_invoker = true) AS
SELECT
    m.id AS dish_id,
    m.restaurant_id,
    r.name AS restaurant_name,
    m.name AS dish_name,
    m.price_kz,
    m.is_tourist_favorite,
    m.rating_avg,
    m.review_count,
    m.recommendations_count,
    m.likes_count,
    m.shares_count,
    ROUND((m.rating_avg * 12.0 + m.review_count * 4.5 + m.recommendations_count * 5.5 + m.likes_count * 2.5 + m.shares_count * 4.0)::NUMERIC, 2) AS dish_rank_score
FROM menu_items m
JOIN restaurants r ON r.id = m.restaurant_id
WHERE r.is_approved = TRUE AND r.is_suspended = FALSE;

CREATE OR REPLACE VIEW v_restaurant_payout_balances
WITH (security_invoker = true) AS
SELECT
    r.id AS restaurant_id,
    r.name AS restaurant_name,
    r.owner_user_id,
    COALESCE(SUM(o.total_kz) FILTER (WHERE o.payment_status = 'PAID' AND o.order_status <> 'CANCELLED'), 0) AS gross_paid_kz,
    COALESCE((SELECT SUM(p.amount_kz) FROM payout_requests p WHERE p.restaurant_id = r.id AND p.status <> 'REJECTED'), 0) AS reserved_or_paid_out_kz,
    GREATEST(0,
        COALESCE(SUM(o.total_kz) FILTER (WHERE o.payment_status = 'PAID' AND o.order_status <> 'CANCELLED'), 0) -
        COALESCE((SELECT SUM(p.amount_kz) FROM payout_requests p WHERE p.restaurant_id = r.id AND p.status <> 'REJECTED'), 0)
    ) AS available_payout_kz
FROM restaurants r
LEFT JOIN orders o ON o.restaurant_id = r.id
GROUP BY r.id;

-- Enable RLS on all new tables
ALTER TABLE restaurant_engagements ENABLE ROW LEVEL SECURITY;
ALTER TABLE dish_reviews ENABLE ROW LEVEL SECURITY;
ALTER TABLE restaurant_contracts ENABLE ROW LEVEL SECURITY;
ALTER TABLE restaurant_documents ENABLE ROW LEVEL SECURITY;
ALTER TABLE payout_requests ENABLE ROW LEVEL SECURITY;

CREATE POLICY rest_engagements_read ON restaurant_engagements FOR SELECT USING (TRUE);
CREATE POLICY rest_engagements_insert ON restaurant_engagements FOR INSERT WITH CHECK (user_id IS NULL OR user_id = app.current_user_id());

CREATE POLICY dish_reviews_read ON dish_reviews FOR SELECT USING (TRUE);
CREATE POLICY dish_reviews_insert ON dish_reviews FOR INSERT WITH CHECK (user_id = app.current_user_id());
CREATE POLICY dish_reviews_admin_del ON dish_reviews FOR DELETE USING (app.is_admin());

CREATE POLICY rest_contracts_select ON restaurant_contracts FOR SELECT USING (
    app.is_admin() OR EXISTS (SELECT 1 FROM restaurants r WHERE r.id = restaurant_contracts.restaurant_id AND r.owner_user_id = app.current_user_id())
);
CREATE POLICY rest_contracts_insert ON restaurant_contracts FOR INSERT WITH CHECK (
    accepted_by_user_id = app.current_user_id()
    AND EXISTS (SELECT 1 FROM restaurants r WHERE r.id = restaurant_contracts.restaurant_id AND r.owner_user_id = app.current_user_id())
);

CREATE POLICY rest_docs_select ON restaurant_documents FOR SELECT USING (
    app.is_admin() OR EXISTS (SELECT 1 FROM restaurants r WHERE r.id = restaurant_documents.restaurant_id AND r.owner_user_id = app.current_user_id())
);
CREATE POLICY rest_docs_owner_insert ON restaurant_documents FOR INSERT WITH CHECK (
    uploaded_by_user_id = app.current_user_id()
    AND status = 'PENDING_REVIEW'
    AND EXISTS (SELECT 1 FROM restaurants r WHERE r.id = restaurant_documents.restaurant_id AND r.owner_user_id = app.current_user_id())
);
CREATE POLICY rest_docs_admin_update ON restaurant_documents FOR UPDATE USING (app.is_admin());

CREATE POLICY payout_select ON payout_requests FOR SELECT USING (
    app.is_admin() OR owner_user_id = app.current_user_id()
);
CREATE POLICY payout_owner_insert ON payout_requests FOR INSERT WITH CHECK (
    owner_user_id = app.current_user_id()
    AND requested_by_uid = app.current_user_id()
    AND status = 'PENDING'
    AND EXISTS (SELECT 1 FROM restaurants r WHERE r.id = payout_requests.restaurant_id AND r.owner_user_id = app.current_user_id())
);
CREATE POLICY payout_admin_update ON payout_requests FOR UPDATE USING (app.is_admin());

