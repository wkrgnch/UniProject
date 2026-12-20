SET LOCAL search_path TO uniproject, public;

CREATE TABLE academic_groups (
    group_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    group_number varchar(30) NOT NULL UNIQUE,
    field_of_study varchar(200) NOT NULL,
    specialization varchar(200) NOT NULL,

    CONSTRAINT ck_group_number
        CHECK (group_number = btrim(group_number) AND group_number <> ''),
    CONSTRAINT ck_group_field
        CHECK (btrim(field_of_study) <> ''),
    CONSTRAINT ck_group_specialization
        CHECK (btrim(specialization) <> '')
);

ALTER TABLE students
    ADD COLUMN group_id bigint NOT NULL REFERENCES academic_groups(group_id),
    ADD COLUMN study_status varchar(20) NOT NULL DEFAULT 'studying',
    ADD CONSTRAINT ck_student_status
        CHECK (study_status IN (
            'studying', 'academic_leave', 'expelled', 'graduated'
        ));

CREATE INDEX idx_students_group ON students(group_id);

COMMENT ON TABLE academic_groups IS 'Учебные группы студентов';
COMMENT ON COLUMN academic_groups.group_number IS 'Номер учебной группы';
COMMENT ON COLUMN academic_groups.field_of_study IS 'Направление подготовки';
COMMENT ON COLUMN academic_groups.specialization IS 'Специализация';
COMMENT ON COLUMN students.group_id IS 'Учебная группа студента';
COMMENT ON COLUMN students.study_status IS 'Статус обучения';
