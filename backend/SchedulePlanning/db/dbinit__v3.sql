-- NEW: учётные записи и связь с расписанием преподавателя.
BEGIN;
CREATE TABLE IF NOT EXISTS schedule_account (
    login text PRIMARY KEY,
    password_hash text NOT NULL,
    full_name text NOT NULL,
    role text NOT NULL CHECK (role IN ('planner', 'dispatcher', 'teacher')),
    teacher_id integer NOT NULL UNIQUE REFERENCES teacher(id),
    subjects text NOT NULL DEFAULT ''
);
COMMIT;
