CREATE TABLE attendance (
    id               BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    version          BIGINT      NOT NULL DEFAULT 0,
    deleted          BOOLEAN     NOT NULL DEFAULT FALSE,

    school_id        BIGINT      NOT NULL,
    enrollment_id    BIGINT      NOT NULL,
    attendance_date  DATE        NOT NULL,
    status           VARCHAR(10) NOT NULL,
    marked_by        BIGINT      NOT NULL,   -- the user who last saved it

    CONSTRAINT pk_attendance PRIMARY KEY (id),
    CONSTRAINT fk_att_school     FOREIGN KEY (school_id)     REFERENCES school (id)       ON DELETE RESTRICT,
    CONSTRAINT fk_att_enrollment FOREIGN KEY (enrollment_id) REFERENCES enrollment (id)   ON DELETE RESTRICT,
    CONSTRAINT fk_att_marked_by  FOREIGN KEY (marked_by)     REFERENCES user_account (id) ON DELETE RESTRICT,
    CONSTRAINT uk_att_enrollment_date UNIQUE (enrollment_id, attendance_date),   -- once per day
    CONSTRAINT chk_att_status CHECK (status IN ('PRESENT', 'ABSENT', 'LATE', 'LEAVE'))
);
