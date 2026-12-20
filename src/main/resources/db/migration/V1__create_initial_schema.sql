SET LOCAL search_path TO uniproject, public;

CREATE TABLE roles (
    code varchar(20) PRIMARY KEY,
    name varchar(80) NOT NULL UNIQUE
);
INSERT INTO roles(code, name) VALUES
    ('student', 'Студент'), ('supervisor', 'Руководитель'),
    ('coordinator', 'Координатор'), ('customer', 'Внешний заказчик');

CREATE TABLE project_statuses (
    code varchar(20) PRIMARY KEY,
    name varchar(80) NOT NULL UNIQUE
);
INSERT INTO project_statuses(code, name) VALUES
    ('forming', 'Формирование команды'), ('in_progress', 'В работе'),
    ('completed', 'Завершён');

CREATE TABLE stage_statuses (
    code varchar(20) PRIMARY KEY,
    name varchar(80) NOT NULL UNIQUE
);
INSERT INTO stage_statuses(code, name) VALUES
    ('not_started', 'Не начат'), ('in_progress', 'В работе'),
    ('completed', 'Завершён');

CREATE TABLE users (
    user_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    role_code varchar(20) NOT NULL REFERENCES roles(code),
    full_name varchar(200) NOT NULL CHECK (btrim(full_name) <> ''),
    email varchar(254) NOT NULL UNIQUE,
    password_hash varchar(60) NOT NULL,
    CONSTRAINT ck_users_email CHECK (email = lower(btrim(email)) AND position('@' IN email) > 1),
    CONSTRAINT ck_users_password_hash CHECK (password_hash ~ '^\$2[aby]\$[0-9]{2}\$[./A-Za-z0-9]{53}$')
);

CREATE TABLE students (
    user_id bigint PRIMARY KEY REFERENCES users(user_id),
    admission_year smallint NOT NULL CHECK (admission_year BETWEEN 1900 AND 2200),
    education_level varchar(20) NOT NULL CHECK (education_level IN ('bachelor','specialist')),
    study_semesters smallint NOT NULL CHECK (study_semesters >= 2)
);
CREATE TABLE supervisors (
    user_id bigint PRIMARY KEY REFERENCES users(user_id)
);
CREATE TABLE coordinators (
    user_id bigint PRIMARY KEY REFERENCES users(user_id)
);
CREATE TABLE customers (
    user_id bigint PRIMARY KEY REFERENCES users(user_id),
    organization_name varchar(200) NOT NULL CHECK (btrim(organization_name) <> '')
);

CREATE TABLE project_periods (
    period_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    coordinator_id bigint NOT NULL REFERENCES coordinators(user_id),
    academic_year smallint NOT NULL CHECK (academic_year BETWEEN 1900 AND 2200),
    period_kind varchar(20) NOT NULL CHECK (period_kind IN ('year','autumn','spring')),
    start_date date NOT NULL,
    end_date date NOT NULL,
    registration_open date NOT NULL,
    registration_close date NOT NULL,
    CONSTRAINT uq_period_year_kind UNIQUE (academic_year, period_kind),
    CONSTRAINT ck_period_dates CHECK (start_date <= end_date),
    CONSTRAINT ck_period_registration CHECK (registration_open <= registration_close AND registration_close <= end_date),
    CONSTRAINT ck_period_academic_year CHECK (
        start_date >= make_date(academic_year, 8, 1)
        AND end_date < make_date(academic_year + 1, 8, 1)
    )
);

CREATE TABLE topics (
    topic_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    coordinator_id bigint NOT NULL REFERENCES coordinators(user_id),
    title varchar(250) NOT NULL CHECK (btrim(title) <> ''),
    description text NOT NULL CHECK (btrim(description) <> ''),
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_published boolean NOT NULL DEFAULT false
);

CREATE TABLE projects (
    project_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    topic_id bigint NOT NULL REFERENCES topics(topic_id),
    coordinator_id bigint NOT NULL REFERENCES coordinators(user_id),
    supervisor_id bigint REFERENCES supervisors(user_id),
    customer_id bigint REFERENCES customers(user_id),
    status_code varchar(20) NOT NULL DEFAULT 'forming' REFERENCES project_statuses(code),
    title varchar(250) NOT NULL CHECK (btrim(title) <> ''),
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    start_date date NOT NULL,
    planned_end_date date NOT NULL,
    actual_end_date date,
    CONSTRAINT ck_project_dates CHECK (planned_end_date >= start_date AND (actual_end_date IS NULL OR actual_end_date >= start_date)),
    CONSTRAINT ck_project_supervisor CHECK (status_code = 'forming' OR supervisor_id IS NOT NULL),
    CONSTRAINT ck_project_completion CHECK ((status_code = 'completed') = (actual_end_date IS NOT NULL))
);

CREATE TABLE project_memberships (
    membership_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_id bigint NOT NULL REFERENCES students(user_id),
    project_id bigint NOT NULL REFERENCES projects(project_id),
    period_id bigint NOT NULL REFERENCES project_periods(period_id),
    joined_on date NOT NULL,
    left_on date,
    CONSTRAINT uq_membership_episode UNIQUE (student_id, project_id, period_id, joined_on),
    CONSTRAINT ck_membership_dates CHECK (left_on IS NULL OR left_on >= joined_on)
);

CREATE TABLE stages (
    stage_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    project_id bigint NOT NULL REFERENCES projects(project_id),
    status_code varchar(20) NOT NULL DEFAULT 'not_started' REFERENCES stage_statuses(code),
    title varchar(250) NOT NULL CHECK (btrim(title) <> ''),
    due_date date NOT NULL,
    completed_on date,
    CONSTRAINT ck_stage_completion CHECK ((status_code = 'completed') = (completed_on IS NOT NULL))
);

CREATE TABLE results (
    result_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    project_id bigint NOT NULL UNIQUE REFERENCES projects(project_id),
    submitted_by bigint NOT NULL REFERENCES students(user_id),
    content text NOT NULL CHECK (btrim(content) <> ''),
    submitted_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE evaluations (
    result_id bigint PRIMARY KEY REFERENCES results(result_id),
    supervisor_id bigint NOT NULL REFERENCES supervisors(user_id),
    score smallint NOT NULL CHECK (score BETWEEN 1 AND 5),
    evaluated_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE comments (
    result_id bigint PRIMARY KEY REFERENCES results(result_id),
    customer_id bigint NOT NULL REFERENCES customers(user_id),
    comment_text text NOT NULL CHECK (btrim(comment_text) <> ''),
    commented_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_users_role ON users(role_code);
CREATE INDEX idx_periods_coordinator ON project_periods(coordinator_id);
CREATE INDEX idx_topics_coordinator ON topics(coordinator_id);
CREATE INDEX idx_projects_topic ON projects(topic_id);
CREATE INDEX idx_projects_coordinator ON projects(coordinator_id);
CREATE INDEX idx_projects_supervisor_status ON projects(supervisor_id, status_code);
CREATE INDEX idx_projects_customer ON projects(customer_id);
CREATE INDEX idx_projects_status ON projects(status_code);
CREATE INDEX idx_memberships_project_period ON project_memberships(project_id, period_id);
CREATE INDEX idx_memberships_period ON project_memberships(period_id);
CREATE INDEX idx_stages_project ON stages(project_id);
CREATE INDEX idx_stages_status ON stages(status_code);
CREATE INDEX idx_results_student ON results(submitted_by);
CREATE INDEX idx_evaluations_supervisor ON evaluations(supervisor_id);
CREATE INDEX idx_comments_customer ON comments(customer_id);

COMMENT ON TABLE roles IS 'Роли системы UniProject';
COMMENT ON COLUMN roles.code IS 'Стабильный код справочного значения';
COMMENT ON COLUMN roles.name IS 'Отображаемое название';
COMMENT ON TABLE users IS 'Пользователи системы UniProject';
COMMENT ON COLUMN users.user_id IS 'Идентификатор пользователя; в таблицах категорий также внешний ключ на users';
COMMENT ON COLUMN users.role_code IS 'Код роли пользователя';
COMMENT ON COLUMN users.full_name IS 'Фамилия, имя, отчество пользователя';
COMMENT ON COLUMN users.email IS 'Уникальный email для входа в систему';
COMMENT ON COLUMN users.password_hash IS 'Хеш пароля BCrypt, не исходный пароль';
COMMENT ON TABLE students IS 'Студенты системы UniProject';
COMMENT ON COLUMN students.user_id IS 'Идентификатор пользователя; в таблицах категорий также внешний ключ на users';
COMMENT ON COLUMN students.admission_year IS 'Год поступления студента';
COMMENT ON COLUMN students.education_level IS 'Уровень образования: бакалавриат или специалитет';
COMMENT ON COLUMN students.study_semesters IS 'Нормативная продолжительность обучения в семестрах';
COMMENT ON TABLE supervisors IS 'Руководители системы UniProject';
COMMENT ON COLUMN supervisors.user_id IS 'Идентификатор пользователя; в таблицах категорий также внешний ключ на users';
COMMENT ON TABLE coordinators IS 'Координаторы системы UniProject';
COMMENT ON COLUMN coordinators.user_id IS 'Идентификатор пользователя; в таблицах категорий также внешний ключ на users';
COMMENT ON TABLE customers IS 'Внешние заказчики системы UniProject';
COMMENT ON COLUMN customers.user_id IS 'Идентификатор пользователя; в таблицах категорий также внешний ключ на users';
COMMENT ON COLUMN customers.organization_name IS 'Организация внешнего заказчика';
COMMENT ON TABLE project_periods IS 'Периоды ПД системы UniProject';
COMMENT ON COLUMN project_periods.period_id IS 'Идентификатор периода проектной деятельности';
COMMENT ON COLUMN project_periods.coordinator_id IS 'Координатор, создавший объект';
COMMENT ON COLUMN project_periods.academic_year IS 'Год начала учебного года, например 2026 для 2026/2027';
COMMENT ON COLUMN project_periods.period_kind IS 'Тип периода: учебный год, осенний или весенний семестр';
COMMENT ON COLUMN project_periods.start_date IS 'Дата начала периода или проекта';
COMMENT ON COLUMN project_periods.end_date IS 'Последний день периода';
COMMENT ON COLUMN project_periods.registration_open IS 'Дата открытия записи';
COMMENT ON COLUMN project_periods.registration_close IS 'Последний день записи';
COMMENT ON TABLE topics IS 'Темы системы UniProject';
COMMENT ON COLUMN topics.topic_id IS 'Идентификатор темы проекта';
COMMENT ON COLUMN topics.coordinator_id IS 'Координатор, создавший объект';
COMMENT ON COLUMN topics.title IS 'Название объекта';
COMMENT ON COLUMN topics.description IS 'Описание темы';
COMMENT ON COLUMN topics.created_at IS 'Дата и время создания записи';
COMMENT ON COLUMN topics.is_published IS 'Доступность темы для просмотра студентами';
COMMENT ON TABLE project_statuses IS 'Статусы проектов системы UniProject';
COMMENT ON COLUMN project_statuses.code IS 'Стабильный код справочного значения';
COMMENT ON COLUMN project_statuses.name IS 'Отображаемое название';
COMMENT ON TABLE projects IS 'Проекты системы UniProject';
COMMENT ON COLUMN projects.project_id IS 'Идентификатор проекта';
COMMENT ON COLUMN projects.topic_id IS 'Идентификатор темы проекта';
COMMENT ON COLUMN projects.coordinator_id IS 'Координатор, создавший объект';
COMMENT ON COLUMN projects.supervisor_id IS 'Идентификатор руководителя';
COMMENT ON COLUMN projects.customer_id IS 'Идентификатор внешнего заказчика';
COMMENT ON COLUMN projects.status_code IS 'Код статуса из соответствующего справочника';
COMMENT ON COLUMN projects.title IS 'Название объекта';
COMMENT ON COLUMN projects.created_at IS 'Дата и время создания записи';
COMMENT ON COLUMN projects.start_date IS 'Дата начала периода или проекта';
COMMENT ON COLUMN projects.planned_end_date IS 'Плановая дата завершения проекта';
COMMENT ON COLUMN projects.actual_end_date IS 'Фактическая дата завершения проекта';
COMMENT ON TABLE project_memberships IS 'Участие в проектах системы UniProject';
COMMENT ON COLUMN project_memberships.membership_id IS 'Идентификатор отдельного периода участия студента';
COMMENT ON COLUMN project_memberships.student_id IS 'Идентификатор студента';
COMMENT ON COLUMN project_memberships.project_id IS 'Идентификатор проекта';
COMMENT ON COLUMN project_memberships.period_id IS 'Идентификатор периода проектной деятельности';
COMMENT ON COLUMN project_memberships.joined_on IS 'Дата начала участия студента в проекте';
COMMENT ON COLUMN project_memberships.left_on IS 'Последний день участия, NULL пока запись явно не завершена';
COMMENT ON TABLE stage_statuses IS 'Статусы этапов системы UniProject';
COMMENT ON COLUMN stage_statuses.code IS 'Стабильный код справочного значения';
COMMENT ON COLUMN stage_statuses.name IS 'Отображаемое название';
COMMENT ON TABLE stages IS 'Этапы системы UniProject';
COMMENT ON COLUMN stages.stage_id IS 'Идентификатор этапа проекта';
COMMENT ON COLUMN stages.project_id IS 'Идентификатор проекта';
COMMENT ON COLUMN stages.status_code IS 'Код статуса из соответствующего справочника';
COMMENT ON COLUMN stages.title IS 'Название объекта';
COMMENT ON COLUMN stages.due_date IS 'Плановая дата выполнения этапа';
COMMENT ON COLUMN stages.completed_on IS 'Фактическая дата выполнения этапа';
COMMENT ON TABLE results IS 'Результаты системы UniProject';
COMMENT ON COLUMN results.result_id IS 'Идентификатор итогового результата';
COMMENT ON COLUMN results.project_id IS 'Идентификатор проекта';
COMMENT ON COLUMN results.submitted_by IS 'Студент, сдавший итоговый результат';
COMMENT ON COLUMN results.content IS 'Содержание результата, включая текст или ссылку';
COMMENT ON COLUMN results.submitted_at IS 'Дата и время сдачи результата';
COMMENT ON TABLE evaluations IS 'Оценки системы UniProject';
COMMENT ON COLUMN evaluations.result_id IS 'Идентификатор итогового результата';
COMMENT ON COLUMN evaluations.supervisor_id IS 'Идентификатор руководителя';
COMMENT ON COLUMN evaluations.score IS 'Итоговый балл от 1 до 5';
COMMENT ON COLUMN evaluations.evaluated_at IS 'Дата и время выставления оценки';
COMMENT ON TABLE comments IS 'Комментарии системы UniProject';
COMMENT ON COLUMN comments.result_id IS 'Идентификатор итогового результата';
COMMENT ON COLUMN comments.customer_id IS 'Идентификатор внешнего заказчика';
COMMENT ON COLUMN comments.comment_text IS 'Текст итогового комментария заказчика';
COMMENT ON COLUMN comments.commented_at IS 'Дата и время сохранения комментария';
