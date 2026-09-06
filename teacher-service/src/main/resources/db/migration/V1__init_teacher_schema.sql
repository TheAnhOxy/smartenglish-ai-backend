CREATE SCHEMA IF NOT EXISTS teacher;

CREATE TABLE IF NOT EXISTS teacher.classes (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(200),
    description     TEXT,
    teacher_id      BIGINT NOT NULL,
    join_code       VARCHAR(10) UNIQUE,
    max_students    SMALLINT,
    cefr_target     VARCHAR(5),
    status          VARCHAR(20) CHECK (status IN ('ACTIVE','ARCHIVED','SCHEDULED')),
    start_date      DATE,
    end_date        DATE
);

CREATE INDEX IF NOT EXISTS idx_teacher_classes_teacher ON teacher.classes (teacher_id);

CREATE TABLE IF NOT EXISTS teacher.class_members (
    class_id    BIGINT NOT NULL REFERENCES teacher.classes(id) ON DELETE CASCADE,
    user_id     BIGINT NOT NULL,
    role        VARCHAR(20) DEFAULT 'STUDENT' CHECK (role IN ('STUDENT','ASSISTANT_TEACHER')),
    joined_at   TIMESTAMPTZ DEFAULT now(),
    status      VARCHAR(20) CHECK (status IN ('ACTIVE','REMOVED','DROPPED')),
    PRIMARY KEY (class_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_teacher_class_members_user ON teacher.class_members (user_id);

CREATE TABLE IF NOT EXISTS teacher.assignments (
    id              BIGSERIAL PRIMARY KEY,
    class_id        BIGINT NOT NULL REFERENCES teacher.classes(id) ON DELETE CASCADE,
    teacher_id      BIGINT NOT NULL,
    assignment_type VARCHAR(20) CHECK (assignment_type IN ('QUIZ','VOCAB_DECK','WRITING','ROLEPLAY','READING')),
    reference_id    BIGINT,
    title           VARCHAR(200),
    instructions    TEXT,
    due_date        TIMESTAMPTZ,
    passing_score   DECIMAL(5,2),
    is_graded       BOOLEAN DEFAULT TRUE
);

CREATE INDEX IF NOT EXISTS idx_teacher_assignments_class ON teacher.assignments (class_id);

CREATE TABLE IF NOT EXISTS teacher.assignment_submissions (
    id                  BIGSERIAL PRIMARY KEY,
    assignment_id       BIGINT NOT NULL REFERENCES teacher.assignments(id) ON DELETE CASCADE,
    student_id          BIGINT NOT NULL,
    reference_result_id BIGINT,
    status              VARCHAR(20) DEFAULT 'NOT_SUBMITTED' CHECK (status IN ('NOT_SUBMITTED','SUBMITTED','GRADED','LATE')),
    score               DECIMAL(5,2),
    submitted_at        TIMESTAMPTZ,
    is_late             BOOLEAN DEFAULT FALSE,
    feedback_text       TEXT,
    graded_by           BIGINT,
    graded_at           TIMESTAMPTZ,
    UNIQUE (assignment_id, student_id)
);

CREATE INDEX IF NOT EXISTS idx_teacher_assignment_submissions_student ON teacher.assignment_submissions (student_id);
CREATE INDEX IF NOT EXISTS idx_teacher_assignment_submissions_assignment ON teacher.assignment_submissions (assignment_id, status);
