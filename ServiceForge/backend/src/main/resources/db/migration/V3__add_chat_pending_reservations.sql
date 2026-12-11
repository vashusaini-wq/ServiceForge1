CREATE TABLE chat_pending_reservations (
    request_id VARCHAR(255) PRIMARY KEY,
    job_id BIGINT NOT NULL,
    sku VARCHAR(100) NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity >= 1),
    status VARCHAR(32) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    result_json TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_chat_pending_reservations_status_expires
    ON chat_pending_reservations (status, expires_at);
