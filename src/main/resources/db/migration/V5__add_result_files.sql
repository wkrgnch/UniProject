SET LOCAL search_path TO uniproject, public;

CREATE TABLE result_files (
    file_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    result_id bigint NOT NULL REFERENCES results(result_id),
    file_kind varchar(20) NOT NULL,
    file_name varchar(255) NOT NULL CHECK (btrim(file_name) <> ''),
    file_type varchar(100) NOT NULL,
    file_data bytea NOT NULL CHECK (octet_length(file_data) > 0),
    file_size bigint GENERATED ALWAYS AS (octet_length(file_data)) STORED,
    uploaded_by bigint NOT NULL REFERENCES students(user_id),
    uploaded_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_result_file_kind UNIQUE (result_id, file_kind),
    CONSTRAINT ck_result_file_format CHECK (
        (file_kind = 'report' AND lower(file_name) LIKE '%.pdf'
            AND file_type = 'application/pdf')
        OR
        (file_kind = 'presentation' AND lower(file_name) LIKE '%.pptx'
            AND file_type = 'application/vnd.openxmlformats-officedocument.presentationml.presentation')
    )
);

CREATE INDEX idx_result_files_student ON result_files(uploaded_by);

COMMENT ON TABLE result_files IS 'Материалы команды для аттестации';
COMMENT ON COLUMN result_files.file_size IS 'Размер файла в байтах';