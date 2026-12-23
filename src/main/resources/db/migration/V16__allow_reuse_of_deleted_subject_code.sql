-- A deleted subject is only hidden (deleted = TRUE), so the old rule still counted its code as used.
-- New rule: a code must be unique in a school only among subjects that are NOT deleted.
ALTER TABLE subject DROP CONSTRAINT uk_subject_school_code;

CREATE UNIQUE INDEX uk_subject_school_code ON subject (school_id, code) WHERE deleted = FALSE;
