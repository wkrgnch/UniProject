SET LOCAL search_path TO uniproject, public;

ALTER TABLE evaluations
    ADD COLUMN evaluation_id bigint GENERATED ALWAYS AS IDENTITY,
    ADD COLUMN assessment_id bigint NOT NULL REFERENCES assessments(assessment_id),
    ADD COLUMN student_id bigint NOT NULL REFERENCES students(user_id);

ALTER TABLE evaluations
    DROP COLUMN result_id,
    ADD PRIMARY KEY (evaluation_id),
    ADD CONSTRAINT uq_student_assessment UNIQUE (assessment_id, student_id);

CREATE INDEX idx_evaluations_student ON evaluations(student_id);

COMMENT ON TABLE evaluations IS 'Индивидуальные оценки студентов за аттестацию';