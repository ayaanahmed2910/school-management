CREATE TABLE class_teacher (
    id                BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    version           BIGINT      NOT NULL DEFAULT 0,
    deleted           BOOLEAN     NOT NULL DEFAULT FALSE,

    school_id         BIGINT      NOT NULL,
    school_class_id   BIGINT      NOT NULL,
    academic_year_id  BIGINT      NOT NULL,
    teacher_id        BIGINT      NOT NULL,

    CONSTRAINT pk_class_teacher PRIMARY KEY (id),
    CONSTRAINT fk_ct_school  FOREIGN KEY (school_id)        REFERENCES school (id)        ON DELETE RESTRICT,
    CONSTRAINT fk_ct_class   FOREIGN KEY (school_class_id)  REFERENCES school_class (id)  ON DELETE RESTRICT,
    CONSTRAINT fk_ct_year    FOREIGN KEY (academic_year_id) REFERENCES academic_year (id) ON DELETE RESTRICT,
    CONSTRAINT fk_ct_teacher FOREIGN KEY (teacher_id)       REFERENCES teacher (id)       ON DELETE RESTRICT,
    CONSTRAINT uk_ct_class_year   UNIQUE (school_class_id, academic_year_id), -- 1 class teacher per class
    CONSTRAINT uk_ct_teacher_year UNIQUE (teacher_id, academic_year_id)       -- 1 class per teacher
);

CREATE TABLE teaching_assignment (
    id                BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    version           BIGINT      NOT NULL DEFAULT 0,
    deleted           BOOLEAN     NOT NULL DEFAULT FALSE,

    school_id         BIGINT      NOT NULL,
    teacher_id        BIGINT      NOT NULL,
    school_class_id   BIGINT      NOT NULL,
    subject_id        BIGINT      NOT NULL,
    academic_year_id  BIGINT      NOT NULL,

    CONSTRAINT pk_teaching_assignment PRIMARY KEY (id),
    CONSTRAINT fk_ta_school  FOREIGN KEY (school_id)        REFERENCES school (id)        ON DELETE RESTRICT,
    CONSTRAINT fk_ta_teacher FOREIGN KEY (teacher_id)       REFERENCES teacher (id)       ON DELETE RESTRICT,
    CONSTRAINT fk_ta_class   FOREIGN KEY (school_class_id)  REFERENCES school_class (id)  ON DELETE RESTRICT,
    CONSTRAINT fk_ta_subject FOREIGN KEY (subject_id)       REFERENCES subject (id)       ON DELETE RESTRICT,
    CONSTRAINT fk_ta_year    FOREIGN KEY (academic_year_id) REFERENCES academic_year (id) ON DELETE RESTRICT,
    CONSTRAINT uk_ta_class_subject_year UNIQUE (school_class_id, subject_id, academic_year_id)
);

-- speeds up "what does this teacher teach this year?"
CREATE INDEX idx_ta_teacher_year ON teaching_assignment (teacher_id, academic_year_id);
