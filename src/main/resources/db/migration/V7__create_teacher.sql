CREATE TABLE teacher (
    id            BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    version       BIGINT      NOT NULL DEFAULT 0,
    deleted       BOOLEAN     NOT NULL DEFAULT FALSE,

    school_id     BIGINT      NOT NULL,
    user_id       BIGINT      NOT NULL,
    employee_no   VARCHAR(30) NOT NULL,
    phone         VARCHAR(20) NOT NULL,
    joining_date  DATE        NOT NULL,

    CONSTRAINT pk_teacher PRIMARY KEY (id),
    CONSTRAINT fk_teacher_school FOREIGN KEY (school_id)
        REFERENCES school (id) ON DELETE RESTRICT,
    CONSTRAINT fk_teacher_user FOREIGN KEY (user_id)
        REFERENCES user_account (id) ON DELETE RESTRICT,
    CONSTRAINT uk_teacher_user UNIQUE (user_id),
    CONSTRAINT uk_teacher_employee UNIQUE (school_id, employee_no)
);
