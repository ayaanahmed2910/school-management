CREATE TABLE fee_invoice (
    id             BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    version        BIGINT        NOT NULL DEFAULT 0,
    deleted        BOOLEAN       NOT NULL DEFAULT FALSE,

    school_id      BIGINT        NOT NULL,
    enrollment_id  BIGINT        NOT NULL,
    term_id        BIGINT        NOT NULL,
    fee_type       VARCHAR(50)   NOT NULL,     -- copied from fee_structure
    amount         NUMERIC(10,2) NOT NULL,     -- copied (snapshot)
    due_date       DATE          NOT NULL,

    CONSTRAINT pk_fee_invoice PRIMARY KEY (id),
    CONSTRAINT fk_fi_school     FOREIGN KEY (school_id)     REFERENCES school (id)     ON DELETE RESTRICT,
    CONSTRAINT fk_fi_enrollment FOREIGN KEY (enrollment_id) REFERENCES enrollment (id) ON DELETE RESTRICT,
    CONSTRAINT fk_fi_term       FOREIGN KEY (term_id)       REFERENCES term (id)       ON DELETE RESTRICT,
    CONSTRAINT uk_fi_enrollment_term_type UNIQUE (enrollment_id, term_id, fee_type),   -- one bill per fee per term
    CONSTRAINT chk_fi_amount CHECK (amount > 0)
);

CREATE INDEX idx_fi_term ON fee_invoice (term_id);
