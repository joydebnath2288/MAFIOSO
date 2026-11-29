-- =============================================================================
-- Migration V004: Milestone 5 SSLCOMMERZ Payment Integration
-- Forward-only, idempotent migration preserving existing M1-M4 tables and data.
-- =============================================================================

CREATE TABLE IF NOT EXISTS payment_receipt_sequences (
    ref_year INT NOT NULL,
    last_seq BIGINT UNSIGNED NOT NULL DEFAULT 0,
    PRIMARY KEY (ref_year)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS payments (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    payment_uid VARCHAR(64) NOT NULL,
    transaction_id VARCHAR(64) NOT NULL,
    student_id BIGINT UNSIGNED NOT NULL,
    application_id BIGINT UNSIGNED NOT NULL,
    fee_type VARCHAR(40) NOT NULL DEFAULT 'CONSULTANCY_FEE',
    fee_label VARCHAR(120) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'BDT',
    payment_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    gateway VARCHAR(32) NOT NULL DEFAULT 'SSLCOMMERZ',
    gateway_session_key VARCHAR(128) NULL,
    gateway_url VARCHAR(512) NULL,
    gateway_transaction_id VARCHAR(128) NULL,
    bank_tran_id VARCHAR(128) NULL,
    validation_status VARCHAR(32) NOT NULL DEFAULT 'UNVERIFIED',
    payment_method VARCHAR(80) NULL,
    card_brand VARCHAR(64) NULL,
    card_issuer VARCHAR(120) NULL,
    store_amount DECIMAL(12, 2) NULL,
    receipt_number VARCHAR(48) NULL,
    failure_reason VARCHAR(500) NULL,
    validated_at TIMESTAMP NULL DEFAULT NULL,
    paid_at TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_payments_payment_uid (payment_uid),
    UNIQUE KEY uk_payments_transaction_id (transaction_id),
    UNIQUE KEY uk_payments_receipt_number (receipt_number),
    KEY idx_payments_student_created (student_id, created_at),
    KEY idx_payments_application_fee_status (application_id, fee_type, payment_status),
    KEY idx_payments_status_created (payment_status, created_at),
    KEY idx_payments_gateway_tx (gateway_transaction_id),
    CONSTRAINT fk_payments_student FOREIGN KEY (student_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_payments_application FOREIGN KEY (application_id) REFERENCES applications (id) ON DELETE RESTRICT,
    CONSTRAINT chk_payments_amount CHECK (amount > 0),
    CONSTRAINT chk_payments_fee_type CHECK (fee_type IN ('APPLICATION_PROCESSING', 'CONSULTANCY_FEE', 'VISA_GUIDANCE')),
    CONSTRAINT chk_payments_status CHECK (payment_status IN ('PENDING', 'SUCCESS', 'FAILED', 'CANCELLED', 'INVALID')),
    CONSTRAINT chk_payments_validation_status CHECK (validation_status IN ('UNVERIFIED', 'VALID', 'VALIDATED', 'FAILED', 'AMOUNT_MISMATCH', 'CURRENCY_MISMATCH', 'TRANSACTION_MISMATCH', 'INVALID'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS payment_transactions (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    payment_id BIGINT UNSIGNED NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    event_source VARCHAR(32) NOT NULL,
    gateway_status VARCHAR(40) NULL,
    val_id VARCHAR(128) NULL,
    bank_tran_id VARCHAR(128) NULL,
    reported_amount DECIMAL(12, 2) NULL,
    reported_currency VARCHAR(10) NULL,
    validation_result VARCHAR(40) NULL,
    is_duplicate TINYINT(1) NOT NULL DEFAULT 0,
    note VARCHAR(500) NULL,
    raw_payload TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_pay_tx_payment_id (payment_id, created_at),
    KEY idx_pay_tx_val_id (val_id),
    CONSTRAINT fk_pay_tx_payment FOREIGN KEY (payment_id) REFERENCES payments (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO system_metadata (meta_key, meta_value)
VALUES ('platform.milestone', '5')
ON DUPLICATE KEY UPDATE
    meta_value = VALUES(meta_value);
