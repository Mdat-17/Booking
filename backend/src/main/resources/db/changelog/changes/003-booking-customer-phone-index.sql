--liquibase formatted sql

--changeset datlich:003-booking-customer-phone-index
CREATE INDEX idx_bookings_customer_phone_starts_at
    ON bookings (customer_phone, starts_at DESC);
