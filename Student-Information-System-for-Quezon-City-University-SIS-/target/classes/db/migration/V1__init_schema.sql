-- ================================================================
--  QCU ENROLLMENT SYSTEM – DATABASE SCHEMA
--  Database : PostgreSQL 15+
--  Encoding : UTF-8
--
--  TABLE ORDER (respects FK dependencies):
--    1. departments
--    2. users
--    3. students
--    4. courses
--    5. enrollments
--    6. attendance
--    7. grades
-- ================================================================

-- ── Extensions ──────────────────────────────────────────────────
CREATE EXTENSION IF NOT EXISTS "pgcrypto";   -- gen_random_uuid()
CREATE EXTENSION IF NOT EXISTS "citext";     -- case-insensitive text

-- ================================================================
--  1. DEPARTMENTS
-- ================================================================
CREATE TABLE departments (
    dept_code   VARCHAR(10)  PRIMARY KEY,                  -- e.g. 'BSIT'
    dept_name   VARCHAR(100) NOT NULL UNIQUE,              -- e.g. 'Information Technology'
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

INSERT INTO departments (dept_code, dept_name) VALUES
    ('CS',   'Computer Science'),
    ('BSIT', 'Information Technology'),
    ('BSBA', 'Business Administration'),
    ('BSED', 'Education');

-- ================================================================
--  2. USERS  (authentication table – all roles share this)
-- ================================================================
CREATE TABLE users (
    user_id     UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    email       CITEXT       NOT NULL UNIQUE,
    password    TEXT         NOT NULL,                     -- BCrypt hash
    role        VARCHAR(20)  NOT NULL
                             CHECK (role IN ('ENROLLEE','STUDENT','PROFESSOR','ADMIN')),
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- Index: fast login lookup
CREATE INDEX idx_users_email ON users (email);

-- ================================================================
--  3. STUDENTS
-- ================================================================
CREATE TABLE students (
    student_id       VARCHAR(20)  PRIMARY KEY,             -- e.g. '24-1819'
    user_id          UUID         NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    first_name       VARCHAR(60)  NOT NULL,
    last_name        VARCHAR(60)  NOT NULL,
    middle_name      VARCHAR(60),
    date_of_birth    DATE,
    email            CITEXT       NOT NULL UNIQUE,
    contact_number   VARCHAR(20),
    address          TEXT,
    dept_code        VARCHAR(10)  NOT NULL REFERENCES departments(dept_code),
    year_level       VARCHAR(15)  NOT NULL
                                  CHECK (year_level IN ('1st Year','2nd Year','3rd Year','4th Year')),
    scholarship      VARCHAR(50)  NOT NULL DEFAULT 'None',
    student_type     VARCHAR(20)  NOT NULL DEFAULT 'Regular'
                                  CHECK (student_type IN ('Regular','Irregular','Transferee')),
    enrollment_status VARCHAR(15) NOT NULL DEFAULT 'Enrolled'
                                  CHECK (enrollment_status IN ('Enrolled','Pending','Dropped')),
    total_units      INT          NOT NULL DEFAULT 0,
    guardian_name    VARCHAR(100),
    guardian_relation VARCHAR(50),
    guardian_contact VARCHAR(20),
    enrolled_date    DATE         NOT NULL DEFAULT CURRENT_DATE,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- Indexes
CREATE INDEX idx_students_dept      ON students (dept_code);
CREATE INDEX idx_students_status    ON students (enrollment_status);
CREATE INDEX idx_students_year      ON students (year_level);
CREATE INDEX idx_students_fullname  ON students (last_name, first_name);

-- ================================================================
--  4. COURSES
-- ================================================================
CREATE TABLE courses (
    course_code     VARCHAR(10)  PRIMARY KEY,              -- e.g. 'IT301'
    course_name     VARCHAR(150) NOT NULL,
    dept_code       VARCHAR(10)  NOT NULL REFERENCES departments(dept_code),
    units           INT          NOT NULL CHECK (units > 0),
    max_slots       INT          NOT NULL DEFAULT 40,
    available_slots INT          NOT NULL DEFAULT 40,
    schedule        VARCHAR(60),                           -- e.g. 'MWF 7:30-9:00'
    instructor      VARCHAR(100),
    academic_year   VARCHAR(20)  NOT NULL DEFAULT '2025-2026',
    semester        VARCHAR(15)  NOT NULL DEFAULT '1st Semester',
    is_active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_slots CHECK (available_slots >= 0 AND available_slots <= max_slots)
);

-- Index
CREATE INDEX idx_courses_dept ON courses (dept_code);

-- Seed default courses (mirrors shared.js DEFAULT_COURSES)
INSERT INTO courses (course_code, course_name, dept_code, units, max_slots, available_slots, instructor) VALUES
    ('CS101', 'Introduction to Programming',  'CS',   3, 35, 35, 'Prof. Santos'),
    ('CS201', 'Data Structures & Algorithms', 'CS',   3, 28, 28, 'Prof. Santos'),
    ('CS301', 'Operating Systems',            'CS',   3, 22, 22, 'Prof. Dela Cruz'),
    ('CS401', 'Software Engineering',         'CS',   3, 18, 18, 'Prof. Reyes'),
    ('IT101', 'IT Fundamentals',              'BSIT', 3, 40, 40, 'Prof. Dela Cruz'),
    ('IT201', 'Network Administration',       'BSIT', 3, 32, 32, 'Prof. Dela Cruz'),
    ('IT301', 'Web Development',              'BSIT', 3, 30, 30, 'Prof. Reyes'),
    ('BA101', 'Principles of Management',     'BSBA', 3, 45, 45, 'Prof. Garcia'),
    ('BA201', 'Financial Accounting',         'BSBA', 3, 38, 38, 'Prof. Garcia'),
    ('BA301', 'Marketing Management',         'BSBA', 3, 42, 42, 'Prof. Torres'),
    ('ED101', 'Child Development',            'BSED', 3, 50, 50, 'Prof. Mendoza'),
    ('ED201', 'Curriculum & Instruction',     'BSED', 3, 44, 44, 'Prof. Mendoza');

-- ================================================================
--  5. ENROLLMENTS  (student ↔ course  M:N junction table)
-- ================================================================
CREATE TABLE enrollments (
    enrollment_id   UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    student_id      VARCHAR(20)  NOT NULL REFERENCES students(student_id) ON DELETE CASCADE,
    course_code     VARCHAR(10)  NOT NULL REFERENCES courses(course_code) ON DELETE RESTRICT,
    academic_year   VARCHAR(20)  NOT NULL DEFAULT '2025-2026',
    semester        VARCHAR(15)  NOT NULL DEFAULT '1st Semester',
    status          VARCHAR(15)  NOT NULL DEFAULT 'Active'
                                 CHECK (status IN ('Active','Dropped','Completed')),
    enrolled_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    UNIQUE (student_id, course_code, academic_year, semester)
);

CREATE INDEX idx_enrollments_student ON enrollments (student_id);
CREATE INDEX idx_enrollments_course  ON enrollments (course_code);

-- ── Trigger: decrement available_slots when a student enrolls ───
CREATE OR REPLACE FUNCTION trg_decrement_slots()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    UPDATE courses
       SET available_slots = available_slots - 1,
           updated_at      = NOW()
     WHERE course_code = NEW.course_code
       AND available_slots > 0;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'No available slots for course %', NEW.course_code;
    END IF;

    -- Also update total_units on the student record
    UPDATE students
       SET total_units = total_units + (SELECT units FROM courses WHERE course_code = NEW.course_code),
           updated_at  = NOW()
     WHERE student_id = NEW.student_id;

    RETURN NEW;
END;
$$;

CREATE TRIGGER after_enrollment_insert
AFTER INSERT ON enrollments
FOR EACH ROW EXECUTE FUNCTION trg_decrement_slots();

-- ── Trigger: restore available_slots when a student drops ───────
CREATE OR REPLACE FUNCTION trg_restore_slots()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.status = 'Dropped' AND OLD.status = 'Active' THEN
        UPDATE courses
           SET available_slots = available_slots + 1,
               updated_at      = NOW()
         WHERE course_code = OLD.course_code;

        UPDATE students
           SET total_units = total_units - (SELECT units FROM courses WHERE course_code = OLD.course_code),
               updated_at  = NOW()
         WHERE student_id = OLD.student_id;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER after_enrollment_update
AFTER UPDATE ON enrollments
FOR EACH ROW EXECUTE FUNCTION trg_restore_slots();

-- ================================================================
--  6. ATTENDANCE
-- ================================================================
CREATE TABLE attendance (
    attendance_id   UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    enrollment_id   UUID         NOT NULL REFERENCES enrollments(enrollment_id) ON DELETE CASCADE,
    session_date    DATE         NOT NULL,
    status          VARCHAR(10)  NOT NULL CHECK (status IN ('Present','Absent','Late','Excused')),
    remarks         VARCHAR(200),
    recorded_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_attendance_enrollment ON attendance (enrollment_id);
CREATE INDEX idx_attendance_date       ON attendance (session_date);

-- ================================================================
--  7. GRADES
-- ================================================================
CREATE TABLE grades (
    grade_id        UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    enrollment_id   UUID         NOT NULL UNIQUE REFERENCES enrollments(enrollment_id) ON DELETE CASCADE,
    prelim_score    NUMERIC(5,2) CHECK (prelim_score  BETWEEN 0 AND 100),
    midterm_score   NUMERIC(5,2) CHECK (midterm_score BETWEEN 0 AND 100),
    final_score     NUMERIC(5,2) CHECK (final_score   BETWEEN 0 AND 100),
    final_grade     NUMERIC(4,2),                      -- PH grading: 1.00 – 5.00
    remarks         VARCHAR(20)  CHECK (remarks IN ('Passed','Failed','Incomplete','Dropped')),
    submitted_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ── View: student transcript (handy for COR / grade reports) ────
CREATE OR REPLACE VIEW vw_student_transcript AS
SELECT
    s.student_id,
    s.first_name || ' ' || s.last_name   AS full_name,
    d.dept_name,
    s.year_level,
    c.course_code,
    c.course_name,
    c.units,
    c.schedule,
    c.instructor,
    e.status                              AS enrollment_status,
    g.prelim_score,
    g.midterm_score,
    g.final_score,
    g.final_grade,
    g.remarks
FROM students s
JOIN departments  d ON d.dept_code    = s.dept_code
JOIN enrollments  e ON e.student_id   = s.student_id
JOIN courses      c ON c.course_code  = e.course_code
LEFT JOIN grades  g ON g.enrollment_id = e.enrollment_id;

-- ── View: department enrollment summary (used by dashboard) ─────
CREATE OR REPLACE VIEW vw_dept_summary AS
SELECT
    d.dept_code,
    d.dept_name,
    COUNT(DISTINCT s.student_id)  AS enrolled_count,
    COUNT(DISTINCT c.course_code) AS course_count,
    SUM(c.available_slots)        AS total_slots_left
FROM departments d
LEFT JOIN students s ON s.dept_code = d.dept_code AND s.enrollment_status = 'Enrolled'
LEFT JOIN courses  c ON c.dept_code = d.dept_code AND c.is_active = TRUE
GROUP BY d.dept_code, d.dept_name;
