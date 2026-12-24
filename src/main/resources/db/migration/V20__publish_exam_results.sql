-- Students and parents see the results of an exam only after it is published
ALTER TABLE exam ADD COLUMN published_at TIMESTAMPTZ;

-- Results that everybody could already see before this change stay visible
UPDATE exam SET published_at = now()
WHERE EXISTS (SELECT 1 FROM exam_subject es JOIN mark m ON m.exam_subject_id = es.id WHERE es.exam_id = exam.id);

-- What the principal writes under a report card
CREATE TABLE report_remark (
    id             BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version        BIGINT       NOT NULL DEFAULT 0,
    deleted        BOOLEAN      NOT NULL DEFAULT FALSE,

    school_id      BIGINT       NOT NULL,
    exam_id        BIGINT       NOT NULL,
    enrollment_id  BIGINT       NOT NULL,
    remark         VARCHAR(500) NOT NULL,       -- empty = no remark
    written_by     BIGINT       NOT NULL,

    CONSTRAINT pk_report_remark PRIMARY KEY (id),
    CONSTRAINT fk_rr_school     FOREIGN KEY (school_id)     REFERENCES school (id)       ON DELETE RESTRICT,
    CONSTRAINT fk_rr_exam       FOREIGN KEY (exam_id)       REFERENCES exam (id)         ON DELETE RESTRICT,
    CONSTRAINT fk_rr_enrollment FOREIGN KEY (enrollment_id) REFERENCES enrollment (id)   ON DELETE RESTRICT,
    CONSTRAINT fk_rr_written_by FOREIGN KEY (written_by)    REFERENCES user_account (id) ON DELETE RESTRICT,
    CONSTRAINT uk_rr_exam_enrollment UNIQUE (exam_id, enrollment_id)      -- one remark per report card
);
