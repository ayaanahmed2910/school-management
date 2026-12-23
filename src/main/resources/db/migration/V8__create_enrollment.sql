CREATE TABLE enrollment (
    id                BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    version           BIGINT      NOT NULL DEFAULT 0,
    deleted           BOOLEAN     NOT NULL DEFAULT FALSE,

    school_id         BIGINT      NOT NULL,
    student_id        BIGINT      NOT NULL,
    school_class_id   BIGINT      NOT NULL,
    academic_year_id  BIGINT      NOT NULL,
    roll_no           INT         NOT NULL,

    CONSTRAINT pk_enrollment PRIMARY KEY (id),
    CONSTRAINT fk_enrollment_school FOREIGN KEY (school_id) REFERENCES school (id) ON DELETE RESTRICT,
    CONSTRAINT fk_enrollment_student FOREIGN KEY (student_id) REFERENCES student (id) ON DELETE RESTRICT,
    CONSTRAINT fk_enrollment_class FOREIGN KEY (school_class_id) REFERENCES school_class (id) ON DELETE RESTRICT,
    CONSTRAINT fk_enrollment_year FOREIGN KEY (academic_year_id) REFERENCES academic_year (id) ON DELETE RESTRICT,
    CONSTRAINT uk_enrollment_student_year UNIQUE (student_id, academic_year_id),            -- rule 1
    CONSTRAINT uk_enrollment_roll UNIQUE (school_class_id, academic_year_id, roll_no),      -- rule 2
    CONSTRAINT chk_enrollment_roll CHECK (roll_no > 0)
);

-- speeds up "show me Class 5's students in 2026-27"
CREATE INDEX idx_enrollment_class_year ON enrollment (school_class_id, academic_year_id);
