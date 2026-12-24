-- Two new roles, and the link between parents and their children.

-- 1. PRINCIPAL sees everything in the school, PARENT sees only their own children
ALTER TABLE user_account DROP CONSTRAINT chk_user_account_role;
ALTER TABLE user_account ADD CONSTRAINT chk_user_account_role CHECK (role IN
    ('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','TEACHER','STUDENT','PARENT','ACCOUNTANT'));

-- 2. One parent can have many children, and one child can have many parents
CREATE TABLE parent_student (
    id              BIGINT GENERATED ALWAYS AS IDENTITY,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version         BIGINT       NOT NULL DEFAULT 0,
    deleted         BOOLEAN      NOT NULL DEFAULT FALSE,

    school_id       BIGINT       NOT NULL,
    parent_user_id  BIGINT       NOT NULL,     -- the login account of the parent
    student_id      BIGINT       NOT NULL,
    relation        VARCHAR(20)  NOT NULL,

    CONSTRAINT pk_parent_student PRIMARY KEY (id),
    CONSTRAINT fk_ps_school  FOREIGN KEY (school_id)      REFERENCES school (id)       ON DELETE RESTRICT,
    CONSTRAINT fk_ps_parent  FOREIGN KEY (parent_user_id) REFERENCES user_account (id) ON DELETE RESTRICT,
    CONSTRAINT fk_ps_student FOREIGN KEY (student_id)     REFERENCES student (id)      ON DELETE RESTRICT,
    CONSTRAINT chk_ps_relation CHECK (relation IN ('MOTHER','FATHER','GUARDIAN'))
);

-- The same parent and child are linked only once (removed links are left out)
CREATE UNIQUE INDEX uk_ps_parent_student ON parent_student (parent_user_id, student_id) WHERE deleted = FALSE;
CREATE INDEX idx_ps_student ON parent_student (student_id);
