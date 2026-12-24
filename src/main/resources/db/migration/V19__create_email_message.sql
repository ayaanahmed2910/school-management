-- Every email the school sends. A row is saved first; a background job sends it.
CREATE TABLE email_message (
    id              BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version         BIGINT       NOT NULL DEFAULT 0,
    deleted         BOOLEAN      NOT NULL DEFAULT FALSE,

    school_id       BIGINT       NOT NULL,
    kind            VARCHAR(20)  NOT NULL,
    recipient       VARCHAR(255) NOT NULL,
    subject         VARCHAR(255) NOT NULL,
    body            TEXT         NOT NULL,
    attachment_name VARCHAR(150),
    attachment      BYTEA,                      -- emptied after sending
    dedupe_key      VARCHAR(150) NOT NULL,      -- the same news to the same person has the same key
    status          VARCHAR(10)  NOT NULL DEFAULT 'WAITING',
    attempts        INT          NOT NULL DEFAULT 0,
    next_try_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    sent_at         TIMESTAMPTZ,
    last_error      VARCHAR(500),

    CONSTRAINT pk_email_message PRIMARY KEY (id),
    CONSTRAINT fk_em_school FOREIGN KEY (school_id) REFERENCES school (id) ON DELETE RESTRICT,
    CONSTRAINT uk_em_dedupe_key UNIQUE (dedupe_key),              -- never send the same email twice
    CONSTRAINT chk_em_status CHECK (status IN ('WAITING', 'SENDING', 'SENT', 'FAILED')),
    CONSTRAINT chk_em_kind CHECK (kind IN ('ATTENDANCE', 'REPORT_CARD', 'RECEIPT'))
);

CREATE INDEX idx_em_waiting ON email_message (next_try_at) WHERE status IN ('WAITING', 'SENDING');
CREATE INDEX idx_em_school ON email_message (school_id, id DESC);
