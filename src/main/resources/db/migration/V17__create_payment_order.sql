-- Online payments with Razorpay.

-- 1. A new payment method. Only the online payment code uses it, never the cashier.
ALTER TABLE payment DROP CONSTRAINT chk_pay_method;
ALTER TABLE payment ADD CONSTRAINT chk_pay_method
    CHECK (method IN ('CASH', 'UPI', 'CARD', 'BANK_TRANSFER', 'CHEQUE', 'RAZORPAY'));

-- 2. The same Razorpay payment can never be saved twice (a reversal keeps the reference, so it is left out)
CREATE UNIQUE INDEX uk_pay_razorpay_reference
    ON payment (reference) WHERE method = 'RAZORPAY' AND reversal_of IS NULL;

-- 3. One row for each online payment that was started
CREATE TABLE payment_order (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ   NOT NULL DEFAULT now(),
    version             BIGINT        NOT NULL DEFAULT 0,
    deleted             BOOLEAN       NOT NULL DEFAULT FALSE,

    school_id           BIGINT        NOT NULL,
    fee_invoice_id      BIGINT        NOT NULL,
    started_by          BIGINT        NOT NULL,     -- the student who clicked "Pay now"
    amount              NUMERIC(10,2) NOT NULL,     -- in rupees
    status              VARCHAR(20)   NOT NULL,
    razorpay_order_id   VARCHAR(50)   NOT NULL,
    razorpay_payment_id VARCHAR(50),                -- set when the money arrived
    payment_id          BIGINT,                     -- our own payment row, set when the bill was reduced

    CONSTRAINT pk_payment_order PRIMARY KEY (id),
    CONSTRAINT fk_po_school     FOREIGN KEY (school_id)      REFERENCES school (id)       ON DELETE RESTRICT,
    CONSTRAINT fk_po_invoice    FOREIGN KEY (fee_invoice_id) REFERENCES fee_invoice (id)  ON DELETE RESTRICT,
    CONSTRAINT fk_po_started_by FOREIGN KEY (started_by)     REFERENCES user_account (id) ON DELETE RESTRICT,
    CONSTRAINT fk_po_payment    FOREIGN KEY (payment_id)     REFERENCES payment (id)      ON DELETE RESTRICT,
    CONSTRAINT uk_po_razorpay_order   UNIQUE (razorpay_order_id),
    CONSTRAINT uk_po_razorpay_payment UNIQUE (razorpay_payment_id),
    CONSTRAINT uk_po_payment          UNIQUE (payment_id),
    CONSTRAINT chk_po_amount CHECK (amount > 0),
    CONSTRAINT chk_po_status CHECK (status IN ('CREATED', 'PAID', 'REFUND_NEEDED'))
);

CREATE INDEX idx_po_invoice ON payment_order (fee_invoice_id);
