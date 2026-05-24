-- ─────────────────────────────────────────
-- CREATE DATABASE
-- ─────────────────────────────────────────
CREATE DATABASE IF NOT EXISTS examengine;
USE examengine;

-- ─────────────────────────────────────────
-- STUDENTS TABLE
-- Stores student login credentials + info
-- password_hash → we never store plain password
-- ─────────────────────────────────────────
CREATE TABLE students (
    id            INT PRIMARY KEY AUTO_INCREMENT,
    name          VARCHAR(100)  NOT NULL,
    email         VARCHAR(100)  UNIQUE NOT NULL,
    password_hash VARCHAR(64)   NOT NULL,
    created_at    TIMESTAMP     DEFAULT CURRENT_TIMESTAMP
);

-- ─────────────────────────────────────────
-- QUESTIONS TABLE
-- The question bank — all MCQ questions
-- correct_option stores 'A', 'B', 'C', or 'D'
-- ─────────────────────────────────────────
CREATE TABLE questions (
    id             INT PRIMARY KEY AUTO_INCREMENT,
    subject        VARCHAR(50)   NOT NULL,
    question_text  TEXT          NOT NULL,
    option_a       VARCHAR(255)  NOT NULL,
    option_b       VARCHAR(255)  NOT NULL,
    option_c       VARCHAR(255)  NOT NULL,
    option_d       VARCHAR(255)  NOT NULL,
    correct_option CHAR(1)       NOT NULL,
    difficulty     VARCHAR(10)   DEFAULT 'MEDIUM',
    CHECK (correct_option IN ('A','B','C','D')),
    CHECK (difficulty IN ('EASY','MEDIUM','HARD'))
);

-- ─────────────────────────────────────────
-- EXAMS TABLE
-- An exam is a named collection of questions
-- from a subject with a time limit
-- ─────────────────────────────────────────
CREATE TABLE exams (
    id               INT PRIMARY KEY AUTO_INCREMENT,
    exam_name        VARCHAR(100)  NOT NULL,
    subject          VARCHAR(50)   NOT NULL,
    total_questions  INT           NOT NULL,
    time_limit_mins  INT           NOT NULL,
    created_at       TIMESTAMP     DEFAULT CURRENT_TIMESTAMP
);

-- ─────────────────────────────────────────
-- EXAM_QUESTIONS TABLE
-- Links which questions belong to which exam
-- Many-to-many: one exam has many questions,
-- one question can be in many exams
-- ─────────────────────────────────────────
CREATE TABLE exam_questions (
    exam_id      INT NOT NULL,
    question_id  INT NOT NULL,
    PRIMARY KEY (exam_id, question_id),
    FOREIGN KEY (exam_id)
        REFERENCES exams(id),
    FOREIGN KEY (question_id)
        REFERENCES questions(id)
);

-- ─────────────────────────────────────────
-- ATTEMPTS TABLE
-- Records each exam attempt by a student
-- status: IN_PROGRESS / COMPLETED / ABANDONED
-- score filled in after submission
-- ─────────────────────────────────────────
CREATE TABLE attempts (
    id          INT PRIMARY KEY AUTO_INCREMENT,
    student_id  INT           NOT NULL,
    exam_id     INT           NOT NULL,
    start_time  TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    end_time    TIMESTAMP     NULL,
    score       INT           DEFAULT 0,
    status      VARCHAR(15)   DEFAULT 'IN_PROGRESS',
    FOREIGN KEY (student_id)
        REFERENCES students(id),
    FOREIGN KEY (exam_id)
        REFERENCES exams(id),
    -- Unique constraint: one student, one exam
    -- This PREVENTS re-attempts at DB level
    UNIQUE KEY unique_attempt (student_id, exam_id)
);

-- ─────────────────────────────────────────
-- ANSWERS TABLE
-- Every answer a student gave in an attempt
-- is_correct calculated and stored at submit time
-- ─────────────────────────────────────────
CREATE TABLE answers (
    id              INT PRIMARY KEY AUTO_INCREMENT,
    attempt_id      INT     NOT NULL,
    question_id     INT     NOT NULL,
    chosen_option   CHAR(1),      -- NULL if skipped
    is_correct      BOOLEAN DEFAULT FALSE,
    FOREIGN KEY (attempt_id)
        REFERENCES attempts(id),
    FOREIGN KEY (question_id)
        REFERENCES questions(id)
);