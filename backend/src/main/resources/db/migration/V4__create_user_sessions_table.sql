
CREATE TABLE user_sessions (
    id UUID PRIMARY KEY,

    user_id UUID NOT NULL,

    refresh_token_hash VARCHAR(64) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    last_used_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    expires_at TIMESTAMPTZ NOT NULL,

    absolute_expires_at TIMESTAMPTZ NOT NULL,

    revoked_at TIMESTAMPTZ,

    CONSTRAINT fk_user_sessions_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT uk_user_sessions_refresh_token_hash
        UNIQUE (refresh_token_hash),

    CONSTRAINT chk_user_sessions_token_hash_length
        CHECK (LENGTH(refresh_token_hash) = 64),

    CONSTRAINT chk_user_sessions_expiry
        CHECK (expires_at <= absolute_expires_at)
);

CREATE UNIQUE INDEX uk_user_sessions_one_active_per_user
    ON user_sessions (user_id)
    WHERE revoked_at IS NULL;

CREATE INDEX idx_user_sessions_expires_at
    ON user_sessions (expires_at);
