CREATE TABLE fee_structure (
    id                BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    version           BIGINT        NOT NULL DEFAULT 0,
    deleted           BOOLEAN       NOT NULL DEFAULT FALSE,

    school_id         BIGINT        NOT NULL,
    school_class_id   BIGINT        NOT NULL,
    academic_year_id  BIGINT        NOT NULL,
    fee_type          VARCHAR(50)   NOT NULL,      -- e.g. Tuition, Transport
    amount_per_term   NUMERIC(10,2) NOT NULL,      -- up to 99,999,999.99

    CONSTRAINT pk_fee_structure PRIMARY KEY (id),
    CONSTRAINT fk_fs_school FOREIGN KEY (school_id)        REFERENCES school (id)        ON DELETE RESTRICT,
    CONSTRAINT fk_fs_class  FOREIGN KEY (school_class_id)  REFERENCES school_class (id)  ON DELETE RESTRICT,
    CONSTRAINT fk_fs_year   FOREIGN KEY (academic_year_id) REFERENCES academic_year (id) ON DELETE RESTRICT,
    CONSTRAINT uk_fs_class_year_type UNIQUE (school_class_id, academic_year_id, fee_type),
    CONSTRAINT chk_fs_amount CHECK (amount_per_term > 0)
);
