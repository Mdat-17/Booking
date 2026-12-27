--liquibase formatted sql

--changeset datlich:001-init splitStatements:true endDelimiter:;
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(120) NOT NULL,
    role            VARCHAR(30)  NOT NULL DEFAULT 'OWNER',
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_users_role CHECK (role IN ('OWNER'))
);

CREATE TABLE shops (
    id              BIGSERIAL PRIMARY KEY,
    owner_id        BIGINT       NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    name            VARCHAR(150) NOT NULL,
    slug            VARCHAR(100) NOT NULL UNIQUE,
    description     TEXT,
    phone           VARCHAR(20),
    address         VARCHAR(255),
    timezone        VARCHAR(50)  NOT NULL DEFAULT 'Asia/Ho_Chi_Minh',
    slot_step_min   INTEGER      NOT NULL DEFAULT 30,
    is_active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_shops_slug CHECK (slug ~ '^[a-z0-9]+(?:-[a-z0-9]+)*$'),
    CONSTRAINT chk_shops_slot_step CHECK (slot_step_min IN (15, 30, 60))
);

CREATE TABLE services (
    id                BIGSERIAL PRIMARY KEY,
    shop_id           BIGINT       NOT NULL REFERENCES shops(id) ON DELETE CASCADE,
    name              VARCHAR(150) NOT NULL,
    description       TEXT,
    price_vnd         BIGINT       NOT NULL,
    duration_minutes  INTEGER      NOT NULL,
    is_active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_services_price CHECK (price_vnd >= 0),
    CONSTRAINT chk_services_duration CHECK (duration_minutes >= 5 AND duration_minutes <= 480)
);
CREATE INDEX idx_services_shop_active ON services(shop_id, is_active);

CREATE TABLE business_hours (
    id           BIGSERIAL PRIMARY KEY,
    shop_id      BIGINT      NOT NULL REFERENCES shops(id) ON DELETE CASCADE,
    day_of_week  SMALLINT    NOT NULL,
    is_closed    BOOLEAN     NOT NULL DEFAULT FALSE,
    open_time    TIME,
    close_time   TIME,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_business_hours_shop_day UNIQUE (shop_id, day_of_week),
    CONSTRAINT chk_bh_day_of_week CHECK (day_of_week BETWEEN 1 AND 7),
    CONSTRAINT chk_bh_times CHECK (
        (is_closed = TRUE) OR (open_time IS NOT NULL AND close_time IS NOT NULL AND open_time < close_time)
    )
);

CREATE TABLE shop_days_off (
    id          BIGSERIAL PRIMARY KEY,
    shop_id     BIGINT       NOT NULL REFERENCES shops(id) ON DELETE CASCADE,
    off_date    DATE         NOT NULL,
    reason      VARCHAR(200),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_shop_days_off_date UNIQUE (shop_id, off_date)
);

CREATE TABLE bookings (
    id                      BIGSERIAL PRIMARY KEY,
    shop_id                 BIGINT       NOT NULL REFERENCES shops(id) ON DELETE CASCADE,
    service_id              BIGINT       NOT NULL REFERENCES services(id) ON DELETE RESTRICT,
    service_name_snapshot   VARCHAR(150) NOT NULL,
    service_price_snapshot  BIGINT       NOT NULL,
    duration_min_snapshot   INTEGER      NOT NULL,
    customer_name           VARCHAR(120) NOT NULL,
    customer_phone          VARCHAR(20)  NOT NULL,
    note                    VARCHAR(500),
    booking_code            VARCHAR(16)  NOT NULL UNIQUE,
    starts_at               TIMESTAMPTZ  NOT NULL,
    ends_at                 TIMESTAMPTZ  NOT NULL,
    status                  VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_bookings_status CHECK (status IN ('PENDING', 'CONFIRMED', 'REJECTED', 'CANCELLED', 'COMPLETED')),
    CONSTRAINT chk_bookings_range CHECK (ends_at > starts_at),
    CONSTRAINT chk_bookings_price CHECK (service_price_snapshot >= 0),
    CONSTRAINT chk_bookings_duration CHECK (duration_min_snapshot >= 5 AND duration_min_snapshot <= 480),
    CONSTRAINT excl_bookings_no_overlap
        EXCLUDE USING gist (
            shop_id WITH =,
            tstzrange(starts_at, ends_at, '[)') WITH &&
        )
        WHERE (status IN ('PENDING', 'CONFIRMED', 'COMPLETED'))
);
CREATE INDEX idx_bookings_shop_starts_at ON bookings(shop_id, starts_at);
CREATE INDEX idx_bookings_shop_status ON bookings(shop_id, status);
