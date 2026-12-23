CREATE TABLE user_account (
    id             BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version        BIGINT       NOT NULL DEFAULT 0,
    deleted        BOOLEAN      NOT NULL DEFAULT FALSE,

    school_id      BIGINT,                 -- empty only for SUPER_ADMIN
    email          VARCHAR(150) NOT NULL,
    password_hash  VARCHAR(255) NOT NULL,  -- never the real password
    full_name      VARCHAR(150) NOT NULL,
    role           VARCHAR(20)  NOT NULL,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,

    CONSTRAINT pk_user_account PRIMARY KEY (id),
    CONSTRAINT fk_user_account_school FOREIGN KEY (school_id)
        REFERENCES school (id) ON DELETE RESTRICT,
    CONSTRAINT chk_user_account_role CHECK (role IN
        ('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER','STUDENT','ACCOUNTANT')),
    -- Super Admin has no school; everyone else must have one
    CONSTRAINT chk_user_account_school CHECK
        ((role = 'SUPER_ADMIN') = (school_id IS NULL))
);

-- One account per email (ignoring capital letters), deleted ones excluded
CREATE UNIQUE INDEX uk_user_account_email
    ON user_account (lower(email)) WHERE deleted = FALSE;
