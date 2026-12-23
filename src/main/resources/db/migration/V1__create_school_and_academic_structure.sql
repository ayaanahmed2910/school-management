CREATE TABLE school (
    id          BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version     BIGINT       NOT NULL DEFAULT 0,
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE,

    code        VARCHAR(30)  NOT NULL,
    name        VARCHAR(200) NOT NULL,

    CONSTRAINT pk_school PRIMARY KEY (id),
    CONSTRAINT uk_school_code UNIQUE (code)
);

CREATE TABLE academic_year (
    id          BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version     BIGINT       NOT NULL DEFAULT 0,
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE,

    school_id   BIGINT       NOT NULL,
    name        VARCHAR(50)  NOT NULL,
    start_date  DATE         NOT NULL,
    end_date    DATE         NOT NULL,
    is_current  BOOLEAN      NOT NULL DEFAULT FALSE,

    CONSTRAINT pk_academic_year PRIMARY KEY (id),
    CONSTRAINT fk_academic_year_school FOREIGN KEY (school_id)
        REFERENCES school (id) ON DELETE RESTRICT,
    CONSTRAINT uk_academic_year_school_name UNIQUE (school_id, name),
    CONSTRAINT chk_academic_year_dates CHECK (end_date > start_date)
);

-- At most one current year per school
CREATE UNIQUE INDEX uk_academic_year_current
    ON academic_year (school_id) WHERE is_current = TRUE;

CREATE TABLE subject (
    id          BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version     BIGINT       NOT NULL DEFAULT 0,
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE,

    school_id   BIGINT       NOT NULL,
    code        VARCHAR(30)  NOT NULL,
    name        VARCHAR(150) NOT NULL,

    CONSTRAINT pk_subject PRIMARY KEY (id),
    CONSTRAINT fk_subject_school FOREIGN KEY (school_id)
        REFERENCES school (id) ON DELETE RESTRICT,
    CONSTRAINT uk_subject_school_code UNIQUE (school_id, code)
);
