-- PITAQUI — Production PostgreSQL + PostGIS Schema (Luanda, Angola)
-- Engine: PostgreSQL 16+ with PostGIS 3.4+
-- Security: Use parameterized queries ($1, $2, ...) in all backend repositories.
-- Currency: Integer Angolan Kwanzas (AOA / Kz) to avoid floating-point rounding bugs.

CREATE EXTENSION IF NOT EXISTS "pgcrypto";
CREATE EXTENSION IF NOT EXISTS "postgis";

CREATE TYPE user_role AS ENUM ('CONSUMER', 'BUSINESS', 'CORPORATE', 'ADMIN');
CREATE TYPE reservation_status AS ENUM (
    'PENDING',
    'CONFIRMED',
    'PROPOSED_CHANGE',
    'CHECKED_IN',
    'COMPLETED',
    'CANCELLED',
    'NO_SHOW'
);
CREATE TYPE payment_status AS ENUM ('PENDING', 'PAID', 'FAILED', 'EXPIRED', 'REFUNDED');
CREATE TYPE payment_method AS ENUM ('MULTICAIXA_EXPRESS', 'REFERENCE_AOA', 'BANK_TRANSFER_B2B');

-- 1. Users & RBAC
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    firebase_uid TEXT UNIQUE NOT NULL,
    full_name TEXT NOT NULL,
    email TEXT UNIQUE NOT NULL,
    phone_e164 TEXT,
    preferred_location TEXT NOT NULL DEFAULT 'Ingombota — Luanda',
    culinary_preferences TEXT[] NOT NULL DEFAULT '{}',
    role user_role NOT NULL DEFAULT 'CONSUMER',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    apd_consent_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. Restaurants (with PostGIS spatial column)
CREATE TABLE restaurants (
    id BIGSERIAL PRIMARY KEY,
    owner_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    name TEXT NOT NULL,
    nif TEXT,
    municipality TEXT NOT NULL DEFAULT 'Luanda',
    neighborhood TEXT NOT NULL,
    address TEXT NOT NULL,
    location GEOGRAPHY(POINT, 4326) NOT NULL,
    category TEXT NOT NULL,
    specialty TEXT NOT NULL,
    description TEXT NOT NULL,
    phone_e164 TEXT NOT NULL,
    email TEXT NOT NULL,
    opening_hours TEXT NOT NULL,
    avg_price_kz INTEGER NOT NULL CHECK (avg_price_kz >= 0),
    price_band TEXT NOT NULL,
    capacity INTEGER NOT NULL DEFAULT 40 CHECK (capacity > 0),
    subscription_plan TEXT NOT NULL DEFAULT 'FREE',
    is_sponsored BOOLEAN NOT NULL DEFAULT FALSE,
    is_approved BOOLEAN NOT NULL DEFAULT FALSE,
    is_suspended BOOLEAN NOT NULL DEFAULT FALSE,
    rating_avg NUMERIC(2,1) NOT NULL DEFAULT 0.0,
    review_count INTEGER NOT NULL DEFAULT 0,
    views_count BIGINT NOT NULL DEFAULT 0,
    hero_image_url TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_restaurants_location_gist ON restaurants USING GIST (location);
CREATE INDEX idx_restaurants_active_category ON restaurants (is_approved, is_suspended, category);

-- 3. Menu Items & Daily Dishes
CREATE TABLE menu_items (
    id BIGSERIAL PRIMARY KEY,
    restaurant_id BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE CASCADE,
    category TEXT NOT NULL,
    name TEXT NOT NULL,
    description TEXT NOT NULL,
    price_kz INTEGER NOT NULL CHECK (price_kz >= 0),
    image_url TEXT,
    is_available BOOLEAN NOT NULL DEFAULT TRUE,
    is_daily_dish BOOLEAN NOT NULL DEFAULT FALSE,
    daily_stock INTEGER NOT NULL DEFAULT 0 CHECK (daily_stock >= 0),
    daily_time_window TEXT,
    daily_valid_date DATE,
    auto_sold_out BOOLEAN NOT NULL DEFAULT TRUE,
    views_count BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_menu_items_restaurant ON menu_items (restaurant_id);
CREATE INDEX idx_menu_items_daily ON menu_items (is_daily_dish, daily_valid_date, is_available);

-- 4. Promotions & Campaigns
CREATE TABLE promotions (
    id BIGSERIAL PRIMARY KEY,
    restaurant_id BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    subtitle TEXT NOT NULL,
    promo_type TEXT NOT NULL,
    discount_label TEXT NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ends_at TIMESTAMPTZ NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    image_url TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_promotions_active_window ON promotions (is_active, starts_at, ends_at);

-- 5. Reservations
CREATE TABLE reservations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code TEXT UNIQUE NOT NULL,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    restaurant_id BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE CASCADE,
    guest_name TEXT NOT NULL,
    guest_phone_e164 TEXT NOT NULL,
    reservation_date DATE NOT NULL,
    time_slot TIME NOT NULL,
    party_size SMALLINT NOT NULL CHECK (party_size BETWEEN 1 AND 50),
    notes TEXT NOT NULL DEFAULT '',
    status reservation_status NOT NULL DEFAULT 'PENDING',
    proposed_time_slot TIME,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_reservations_user ON reservations (user_id, reservation_date DESC);
CREATE INDEX idx_reservations_restaurant ON reservations (restaurant_id, reservation_date, status);

-- 6. Reviews
CREATE TABLE reviews (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    restaurant_id BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE CASCADE,
    food_rating SMALLINT NOT NULL CHECK (food_rating BETWEEN 1 AND 5),
    service_rating SMALLINT NOT NULL CHECK (service_rating BETWEEN 1 AND 5),
    ambiance_rating SMALLINT NOT NULL CHECK (ambiance_rating BETWEEN 1 AND 5),
    value_rating SMALLINT NOT NULL CHECK (value_rating BETWEEN 1 AND 5),
    comment TEXT NOT NULL,
    is_flagged BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_reviews_restaurant ON reviews (restaurant_id, is_flagged, created_at DESC);

-- 7. Favorites
CREATE TABLE favorites (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    restaurant_id BIGINT NOT NULL REFERENCES restaurants(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, restaurant_id)
);

-- 8. Corporate B2B Requests
CREATE TABLE corporate_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    company_name TEXT NOT NULL,
    contact_name TEXT NOT NULL,
    contact_email TEXT NOT NULL,
    contact_phone_e164 TEXT NOT NULL,
    service_type TEXT NOT NULL,
    headcount INTEGER NOT NULL CHECK (headcount > 0),
    budget_kz_per_person INTEGER NOT NULL CHECK (budget_kz_per_person >= 0),
    event_date DATE NOT NULL,
    details TEXT NOT NULL DEFAULT '',
    status TEXT NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 9. Payment Transactions (Multicaixa Express / Reference / B2B Bank Transfer)
CREATE TABLE payment_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    idempotency_key TEXT UNIQUE NOT NULL,
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    restaurant_id BIGINT REFERENCES restaurants(id) ON DELETE SET NULL,
    reservation_id UUID REFERENCES reservations(id) ON DELETE SET NULL,
    corporate_request_id UUID REFERENCES corporate_requests(id) ON DELETE SET NULL,
    method payment_method NOT NULL,
    amount_kz INTEGER NOT NULL CHECK (amount_kz > 0),
    currency CHAR(3) NOT NULL DEFAULT 'AOA',
    provider_reference TEXT UNIQUE,
    provider_tx_id TEXT,
    status payment_status NOT NULL DEFAULT 'PENDING',
    webhook_signature_verified BOOLEAN NOT NULL DEFAULT FALSE,
    paid_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_payments_status ON payment_transactions (status, created_at DESC);

-- 10. Append-Only Audit Logs
CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    actor_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    actor_role user_role NOT NULL,
    action TEXT NOT NULL,
    target_entity TEXT NOT NULL,
    target_id TEXT NOT NULL,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Example PostGIS parameterized nearby query (bind $1 = lng, $2 = lat, $3 = radius_meters, $4 = limit):
-- SELECT id, name, neighborhood, category, avg_price_kz,
--        ROUND((ST_Distance(location, ST_SetSRID(ST_MakePoint($1, $2), 4326)::geography) / 1000.0)::numeric, 1) AS distance_km
-- FROM restaurants
-- WHERE is_approved = TRUE AND is_suspended = FALSE
--   AND ST_DWithin(location, ST_SetSRID(ST_MakePoint($1, $2), 4326)::geography, $3)
-- ORDER BY distance_km ASC
-- LIMIT $4;
