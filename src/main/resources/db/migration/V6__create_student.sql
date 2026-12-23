CREATE TABLE student (
    id              BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version         BIGINT       NOT NULL DEFAULT 0,
    deleted         BOOLEAN      NOT NULL DEFAULT FALSE,

    school_id       BIGINT       NOT NULL,
    user_id         BIGINT       NOT NULL,
    admission_no    VARCHAR(30)  NOT NULL,
    date_of_birth   DATE         NOT NULL,
    gender          VARCHAR(10)  NOT NULL,
    guardian_name   VARCHAR(150) NOT NULL,
    guardian_phone  VARCHAR(20)  NOT NULL,

    CONSTRAINT pk_student PRIMARY KEY (id),
    CONSTRAINT fk_student_school FOREIGN KEY (school_id)
        REFERENCES school (id) ON DELETE RESTRICT,
    CONSTRAINT fk_student_user FOREIGN KEY (user_id)
        REFERENCES user_account (id) ON DELETE RESTRICT,
    CONSTRAINT uk_student_user UNIQUE (user_id),              -- 1 account = 1 student (1:1)
    CONSTRAINT uk_student_admission UNIQUE (school_id, admission_no),
    CONSTRAINT chk_student_gender CHECK (gender IN ('MALE','FEMALE','OTHER'))
);
