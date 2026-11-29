-- =============================================================================
-- Migration V005: Milestone 6 Real-Time WebSocket Chat & Messaging Schema
-- Forward-only, idempotent migration preserving existing M1-M5 tables and data.
-- =============================================================================

CREATE TABLE IF NOT EXISTS chat_conversations (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    student_id BIGINT UNSIGNED NOT NULL,
    consultant_id BIGINT UNSIGNED NOT NULL,
    last_message_id BIGINT UNSIGNED NULL,
    last_message_preview VARCHAR(240) NULL,
    last_message_at TIMESTAMP(3) NULL DEFAULT NULL,
    last_message_sender_id BIGINT UNSIGNED NULL,
    student_last_read_message_id BIGINT UNSIGNED NOT NULL DEFAULT 0,
    student_last_read_at TIMESTAMP(3) NULL DEFAULT NULL,
    consultant_last_read_message_id BIGINT UNSIGNED NOT NULL DEFAULT 0,
    consultant_last_read_at TIMESTAMP(3) NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_chat_conv_student_consultant (student_id, consultant_id),
    KEY idx_chat_conv_student_last (student_id, last_message_at),
    KEY idx_chat_conv_consultant_last (consultant_id, last_message_at),
    CONSTRAINT fk_chat_conv_student FOREIGN KEY (student_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_chat_conv_consultant FOREIGN KEY (consultant_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_chat_conv_distinct_users CHECK (student_id <> consultant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS chat_messages (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    conversation_id BIGINT UNSIGNED NOT NULL,
    sender_id BIGINT UNSIGNED NOT NULL,
    sender_role VARCHAR(20) NOT NULL,
    body TEXT NOT NULL,
    client_message_uid VARCHAR(64) NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_chat_msg_client_uid (conversation_id, sender_id, client_message_uid),
    KEY idx_chat_msg_conv_id (conversation_id, id),
    KEY idx_chat_msg_sender (sender_id),
    CONSTRAINT fk_chat_msg_conversation FOREIGN KEY (conversation_id) REFERENCES chat_conversations (id) ON DELETE CASCADE,
    CONSTRAINT fk_chat_msg_sender FOREIGN KEY (sender_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_chat_msg_sender_role CHECK (sender_role IN ('STUDENT', 'CONSULTANT'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO system_metadata (meta_key, meta_value)
VALUES ('platform.milestone', '6')
ON DUPLICATE KEY UPDATE
    meta_value = VALUES(meta_value);
