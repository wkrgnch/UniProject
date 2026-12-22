SET LOCAL search_path TO uniproject, public;

ALTER TABLE project_memberships
    ADD COLUMN leave_reason varchar(30),
    ADD CONSTRAINT ck_membership_reason CHECK (
        leave_reason IN ('expelled', 'final_semester', 'period_end', 'added_by_mistake')
    ),
    ADD CONSTRAINT ck_membership_end CHECK (
        (left_on IS NULL) = (leave_reason IS NULL)
    );

-- После исправления ошибки студента можно добавить заново в тот же день.
CREATE UNIQUE INDEX uq_valid_membership_episode
    ON project_memberships(student_id, project_id, period_id, joined_on)
    WHERE leave_reason IS DISTINCT FROM 'added_by_mistake';

ALTER TABLE project_memberships DROP CONSTRAINT uq_membership_episode;

COMMENT ON COLUMN project_memberships.leave_reason IS 'Причина завершения участия';