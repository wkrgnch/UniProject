SET LOCAL search_path TO uniproject, public;

CREATE TABLE assessment_periods (
    assessment_period_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    coordinator_id bigint NOT NULL REFERENCES coordinators(user_id),
    academic_year smallint NOT NULL CHECK (academic_year BETWEEN 1900 AND 2200),
    semester varchar(10) NOT NULL CHECK (semester IN ('autumn', 'spring')),
    submission_deadline timestamptz NOT NULL,
    closed_at timestamptz,

    CONSTRAINT uq_assessment_period UNIQUE (academic_year, semester),
    CONSTRAINT ck_assessment_closure
        CHECK (closed_at IS NULL OR closed_at >= submission_deadline)
);

CREATE TABLE assessments (
    assessment_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    project_id bigint NOT NULL REFERENCES projects(project_id),
    assessment_period_id bigint NOT NULL
        REFERENCES assessment_periods(assessment_period_id),

    CONSTRAINT uq_project_assessment UNIQUE (project_id, assessment_period_id)
);

CREATE INDEX idx_assessments_period ON assessments(assessment_period_id);

-- У существующих результатов нельзя автоматически определить семестр.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM results) THEN
        RAISE EXCEPTION 'Existing results require a semester assignment before V3';
    END IF;
END $$;

ALTER TABLE results
    DROP COLUMN project_id,
    ADD COLUMN assessment_id bigint NOT NULL UNIQUE
        REFERENCES assessments(assessment_id);

COMMENT ON TABLE assessment_periods IS 'Общие сроки семестровых аттестаций';
COMMENT ON COLUMN assessment_periods.academic_year IS 'Год начала учебного года';
COMMENT ON COLUMN assessment_periods.closed_at IS 'Момент закрытия оценивания';
COMMENT ON TABLE assessments IS 'Аттестации проектов по семестрам';
COMMENT ON TABLE results IS 'Общие результаты команды за аттестацию';
COMMENT ON COLUMN results.assessment_id IS 'Аттестация проекта';