CREATE TABLE grade_scale (
    id           BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version      BIGINT       NOT NULL DEFAULT 0,
    deleted      BOOLEAN      NOT NULL DEFAULT FALSE,

    school_id    BIGINT       NOT NULL,
    grade        VARCHAR(5)   NOT NULL,
    min_percent  NUMERIC(5,2) NOT NULL,

    CONSTRAINT pk_grade_scale PRIMARY KEY (id),
    CONSTRAINT fk_grade_scale_school FOREIGN KEY (school_id)
        REFERENCES school (id) ON DELETE RESTRICT,
    CONSTRAINT uk_grade_scale_grade UNIQUE (school_id, grade),
    CONSTRAINT uk_grade_scale_min UNIQUE (school_id, min_percent),
    CONSTRAINT chk_grade_scale_min CHECK (min_percent >= 0 AND min_percent <= 100)
);
