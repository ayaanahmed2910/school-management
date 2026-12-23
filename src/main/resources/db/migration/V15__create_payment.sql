CREATE TABLE payment (
    id              BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    version         BIGINT        NOT NULL DEFAULT 0,
    deleted         BOOLEAN       NOT NULL DEFAULT FALSE,

    school_id       BIGINT        NOT NULL,
    fee_invoice_id  BIGINT        NOT NULL,
    amount          NUMERIC(10,2) NOT NULL,     -- negative for a reversal
    paid_on         DATE          NOT NULL,
    method          VARCHAR(20)   NOT NULL,
    reference       VARCHAR(100),               -- UPI ref, cheque no, ...
    reversal_of     BIGINT,                     -- set only on a reversal row
    note            VARCHAR(255),
    received_by     BIGINT        NOT NULL,

    CONSTRAINT pk_payment PRIMARY KEY (id),
    CONSTRAINT fk_pay_school      FOREIGN KEY (school_id)      REFERENCES school (id)       ON DELETE RESTRICT,
    CONSTRAINT fk_pay_invoice     FOREIGN KEY (fee_invoice_id) REFERENCES fee_invoice (id)  ON DELETE RESTRICT,
    CONSTRAINT fk_pay_reversal_of FOREIGN KEY (reversal_of)    REFERENCES payment (id)      ON DELETE RESTRICT,
    CONSTRAINT fk_pay_received_by FOREIGN KEY (received_by)    REFERENCES user_account (id) ON DELETE RESTRICT,
    CONSTRAINT uk_pay_reversal_of UNIQUE (reversal_of),                  -- reverse only once
    CONSTRAINT chk_pay_method CHECK (method IN ('CASH', 'UPI', 'CARD', 'BANK_TRANSFER', 'CHEQUE')),
    CONSTRAINT chk_pay_sign CHECK (
        (reversal_of IS NULL AND amount > 0) OR        -- normal payment: positive
        (reversal_of IS NOT NULL AND amount < 0)       -- reversal: negative
    )
);

CREATE INDEX idx_pay_invoice ON payment (fee_invoice_id);
