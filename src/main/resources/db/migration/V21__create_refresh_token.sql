-- Keeps people logged in. The browser has the secret in a cookie; we save only its hash.
CREATE TABLE refresh_token (
    id           BIGINT GENERATED ALWAYS AS IDENTITY,
    user_id      BIGINT       NOT NULL,
    token_hash   VARCHAR(64)  NOT NULL,        -- SHA-256
    login_id     VARCHAR(36)  NOT NULL,        -- the same for all tokens that came from one login
    remember     BOOLEAN      NOT NULL,        -- "Keep me logged in"
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expires_at   TIMESTAMPTZ  NOT NULL,
    used_at      TIMESTAMPTZ,                  -- each token is used once, then a new one is made

    CONSTRAINT pk_refresh_token PRIMARY KEY (id),
    CONSTRAINT fk_rt_user FOREIGN KEY (user_id) REFERENCES user_account (id) ON DELETE CASCADE,
    CONSTRAINT uk_rt_token_hash UNIQUE (token_hash)
);

CREATE INDEX idx_rt_login_id ON refresh_token (login_id);
CREATE INDEX idx_rt_user ON refresh_token (user_id);
