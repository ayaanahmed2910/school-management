CREATE TABLE school_class (
    id             BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    version        BIGINT      NOT NULL DEFAULT 0,
    deleted        BOOLEAN     NOT NULL DEFAULT FALSE,

    school_id      BIGINT      NOT NULL,
    name           VARCHAR(50) NOT NULL,
    display_order  INT         NOT NULL,

    CONSTRAINT pk_school_class PRIMARY KEY (id),
    CONSTRAINT fk_school_class_school FOREIGN KEY (school_id)
        REFERENCES school (id) ON DELETE RESTRICT,
    CONSTRAINT uk_school_class_name UNIQUE (school_id, name),
    CONSTRAINT chk_school_class_order CHECK (display_order >= 0)
);
