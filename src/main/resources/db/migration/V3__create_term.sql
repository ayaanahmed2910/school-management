CREATE TABLE term (
    id               BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    version          BIGINT      NOT NULL DEFAULT 0,
    deleted          BOOLEAN     NOT NULL DEFAULT FALSE,

    school_id        BIGINT      NOT NULL,
    academic_year_id BIGINT      NOT NULL,
    name             VARCHAR(50) NOT NULL,
    start_date       DATE        NOT NULL,
    end_date         DATE        NOT NULL,

    CONSTRAINT pk_term PRIMARY KEY (id),
    CONSTRAINT fk_term_school FOREIGN KEY (school_id)
        REFERENCES school (id) ON DELETE RESTRICT,
    CONSTRAINT fk_term_academic_year FOREIGN KEY (academic_year_id)
        REFERENCES academic_year (id) ON DELETE RESTRICT,
    CONSTRAINT uk_term_year_name UNIQUE (academic_year_id, name),
    CONSTRAINT chk_term_dates CHECK (end_date > start_date)
);
