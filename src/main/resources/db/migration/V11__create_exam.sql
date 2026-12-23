CREATE TABLE exam (
    id                BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version           BIGINT       NOT NULL DEFAULT 0,
    deleted           BOOLEAN      NOT NULL DEFAULT FALSE,

    school_id         BIGINT       NOT NULL,
    school_class_id   BIGINT       NOT NULL,
    academic_year_id  BIGINT       NOT NULL,
    name              VARCHAR(100) NOT NULL,
    start_date        DATE         NOT NULL,

    CONSTRAINT pk_exam PRIMARY KEY (id),
    CONSTRAINT fk_exam_school FOREIGN KEY (school_id)        REFERENCES school (id)        ON DELETE RESTRICT,
    CONSTRAINT fk_exam_class  FOREIGN KEY (school_class_id)  REFERENCES school_class (id)  ON DELETE RESTRICT,
    CONSTRAINT fk_exam_year   FOREIGN KEY (academic_year_id) REFERENCES academic_year (id) ON DELETE RESTRICT,
    CONSTRAINT uk_exam_class_year_name UNIQUE (school_class_id, academic_year_id, name)
);

CREATE TABLE exam_subject (
    id          BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version     BIGINT       NOT NULL DEFAULT 0,
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE,

    school_id   BIGINT       NOT NULL,
    exam_id     BIGINT       NOT NULL,
    subject_id  BIGINT       NOT NULL,
    max_marks   NUMERIC(5,2) NOT NULL,
    pass_marks  NUMERIC(5,2) NOT NULL,

    CONSTRAINT pk_exam_subject PRIMARY KEY (id),
    CONSTRAINT fk_es_school  FOREIGN KEY (school_id)  REFERENCES school (id)  ON DELETE RESTRICT,
    CONSTRAINT fk_es_exam    FOREIGN KEY (exam_id)    REFERENCES exam (id)    ON DELETE RESTRICT,
    CONSTRAINT fk_es_subject FOREIGN KEY (subject_id) REFERENCES subject (id) ON DELETE RESTRICT,
    CONSTRAINT uk_es_exam_subject UNIQUE (exam_id, subject_id),           -- a subject once per exam
    CONSTRAINT chk_es_max  CHECK (max_marks > 0),
    CONSTRAINT chk_es_pass CHECK (pass_marks >= 0 AND pass_marks <= max_marks)
);
