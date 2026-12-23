CREATE TABLE mark (
    id               BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version          BIGINT       NOT NULL DEFAULT 0,
    deleted          BOOLEAN      NOT NULL DEFAULT FALSE,

    school_id        BIGINT       NOT NULL,
    exam_subject_id  BIGINT       NOT NULL,
    enrollment_id    BIGINT       NOT NULL,
    marks_obtained   NUMERIC(5,2),                     -- NULL when absent
    absent           BOOLEAN      NOT NULL DEFAULT FALSE,
    entered_by       BIGINT       NOT NULL,

    CONSTRAINT pk_mark PRIMARY KEY (id),
    CONSTRAINT fk_mark_school       FOREIGN KEY (school_id)       REFERENCES school (id)       ON DELETE RESTRICT,
    CONSTRAINT fk_mark_exam_subject FOREIGN KEY (exam_subject_id) REFERENCES exam_subject (id) ON DELETE RESTRICT,
    CONSTRAINT fk_mark_enrollment   FOREIGN KEY (enrollment_id)   REFERENCES enrollment (id)   ON DELETE RESTRICT,
    CONSTRAINT fk_mark_entered_by   FOREIGN KEY (entered_by)      REFERENCES user_account (id) ON DELETE RESTRICT,
    CONSTRAINT uk_mark_subject_enrollment UNIQUE (exam_subject_id, enrollment_id),   -- one mark per student per paper
    CONSTRAINT chk_mark_value CHECK (
        (absent AND marks_obtained IS NULL) OR
        (NOT absent AND marks_obtained IS NOT NULL AND marks_obtained >= 0)
    )
);
