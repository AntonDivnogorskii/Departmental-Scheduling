-- =====================================================================
-- dbinit.sql: инициализация БД системы оперативного планирования
-- учебного процесса кафедры. PostgreSQL 14+.
--
-- Запуск на пустой БД в кодировке UTF8:
--   psql -U postgres -c "CREATE DATABASE timetable ENCODING 'UTF8'"
--   psql -U postgres -d timetable -f dbinit.sql
--
-- Допущения:
--   * В БД лежит один семестр (календарь и нагрузка относятся к нему).
--     Если понадобится несколько семестров, добавляется таблица semester.
--   * Ограничения «преподаватель/группа не заняты дважды» БД не проверяет:
--     это делают алгоритмы (backtracking, Tabu Search, генетический),
--     потому что связи идут через нагрузку и группы.
--   * Инвариант, который проверяет приложение, а не БД:
--     lesson.time_slot.day_of_week = COALESCE(calendar_day.works_as_day,
--                                             ISODOW(lesson.lesson_date)).
-- =====================================================================

BEGIN;

-- =====================================================================
-- 1. СПРАВОЧНИКИ
-- =====================================================================

CREATE TABLE teacher (
    id        integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name text NOT NULL
);

CREATE TABLE discipline (
    id   integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name text NOT NULL UNIQUE
);

-- Группа. Поток = одно занятие, связанное с несколькими группами (см. workload_group).
CREATE TABLE student_group (
    id         integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       text    NOT NULL UNIQUE,
    size       integer NOT NULL CHECK (size > 0),
    study_form text    NOT NULL DEFAULT 'full_time'
               CHECK (study_form IN ('full_time', 'part_time'))   -- очная / заочная
);

-- Вид занятия: лекция, практика, лабораторная...
CREATE TABLE lesson_type (
    id   integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name text NOT NULL UNIQUE
);

-- =====================================================================
-- 2. АУДИТОРНЫЙ ФОНД И ОБОРУДОВАНИЕ
-- =====================================================================

-- Тип аудитории: лекционная, компьютерный класс, лаборатория...
CREATE TABLE room_type (
    id   integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name text NOT NULL UNIQUE
);

CREATE TABLE building (
    id   integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name text NOT NULL UNIQUE
);

CREATE TABLE room (
    id           integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    building_id  integer NOT NULL REFERENCES building (id),
    number       text    NOT NULL,
    capacity     integer NOT NULL CHECK (capacity > 0),
    room_type_id integer NOT NULL REFERENCES room_type (id),
    UNIQUE (building_id, number)
    -- Принадлежность аудитории (кафедра / вуз) добавим позже отдельной миграцией.
);

-- Справочник оборудования.
--   is_portable = false: стационарное, привязывается к аудиториям через room_equipment.
--   is_portable = true : переносное (проекторы кафедры), total_quantity = сколько всего штук.
CREATE TABLE equipment (
    id             integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name           text    NOT NULL UNIQUE,
    is_portable    boolean NOT NULL DEFAULT false,
    total_quantity integer CHECK (total_quantity > 0),
    CHECK (NOT is_portable OR total_quantity IS NOT NULL)
);

-- Стационарное оборудование аудитории (одно и то же оборудование
-- можно привязать к любому числу аудиторий).
CREATE TABLE room_equipment (
    room_id      integer NOT NULL REFERENCES room (id)      ON DELETE CASCADE,
    equipment_id integer NOT NULL REFERENCES equipment (id) ON DELETE CASCADE,
    quantity     integer NOT NULL DEFAULT 1 CHECK (quantity > 0),
    PRIMARY KEY (room_id, equipment_id)
);

-- =====================================================================
-- 3. СЛОТЫ И КАЛЕНДАРЬ
-- =====================================================================

-- Слот-шаблон: день недели (1-5 пн-пт, 6 сб) + номер пары.
-- Чётность недели хранится в календаре, а не в слоте.
CREATE TABLE time_slot (
    id          integer  GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    day_of_week smallint NOT NULL CHECK (day_of_week BETWEEN 1 AND 6),
    pair_number smallint NOT NULL CHECK (pair_number > 0),
    start_time  time     NOT NULL,
    end_time    time     NOT NULL,
    CHECK (end_time > start_time),
    UNIQUE (day_of_week, pair_number)
);

-- Календарь семестра: одна строка на дату.
--   is_study_day / non_study_reason: учебный день или нет, и почему (выходной, праздник, каникулы).
--   week_type: чётная / нечётная неделя. Для рабочей субботы ставится
--              тип недели того дня, который она заменяет.
--   period_type: семестр или сессия.
--   works_as_day: для рабочей субботы - на какой день недели (1-5) она похожа.
--                 NULL = обычный день, день недели берётся из самой даты.
CREATE TABLE calendar_day (
    day_date         date     PRIMARY KEY,
    is_study_day     boolean  NOT NULL,
    non_study_reason text     CHECK (non_study_reason IN ('weekend', 'holiday', 'vacation', 'other')),
    week_type        text     NOT NULL CHECK (week_type IN ('even', 'odd')),
    period_type      text     NOT NULL DEFAULT 'semester'
                     CHECK (period_type IN ('semester', 'session')),
    works_as_day     smallint CHECK (works_as_day BETWEEN 1 AND 5),
    note             text,
    CONSTRAINT chk_calendar_reason CHECK (
        (is_study_day AND non_study_reason IS NULL)
        OR (NOT is_study_day AND non_study_reason IS NOT NULL)
    ),
    CONSTRAINT chk_calendar_works_as CHECK (works_as_day IS NULL OR is_study_day)
);

-- =====================================================================
-- 4. УЧЕБНАЯ НАГРУЗКА (ЧТО НУЖНО ПРОВЕСТИ ЗА СЕМЕСТР)
-- =====================================================================

-- Одна строка = дисциплина + вид занятий + преподаватель.
-- Число занятий = total_hours / hours_per_lesson (считает приложение).
CREATE TABLE workload (
    id                    integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    discipline_id         integer NOT NULL REFERENCES discipline (id),
    lesson_type_id        integer NOT NULL REFERENCES lesson_type (id),
    teacher_id            integer NOT NULL REFERENCES teacher (id),
    required_room_type_id integer REFERENCES room_type (id),   -- NULL = любой тип
    total_hours           integer NOT NULL CHECK (total_hours > 0),
    hours_per_lesson      integer NOT NULL DEFAULT 2 CHECK (hours_per_lesson > 0)
);

-- Группы нагрузки (многие ко многим): для потока здесь несколько групп.
CREATE TABLE workload_group (
    workload_id integer NOT NULL REFERENCES workload (id)      ON DELETE CASCADE,
    group_id    integer NOT NULL REFERENCES student_group (id),
    PRIMARY KEY (workload_id, group_id)
);

-- Требования нагрузки к оборудованию.
-- is_required = true : жёсткое ограничение, false : желательное (мягкое).
CREATE TABLE workload_equipment (
    workload_id  integer NOT NULL REFERENCES workload (id)  ON DELETE CASCADE,
    equipment_id integer NOT NULL REFERENCES equipment (id),
    quantity     integer NOT NULL DEFAULT 1 CHECK (quantity > 0),
    is_required  boolean NOT NULL DEFAULT false,
    PRIMARY KEY (workload_id, equipment_id)
);

-- =====================================================================
-- 5. НЕДОСТУПНОСТЬ (ЖЁСТКИЕ ОГРАНИЧЕНИЯ)
-- =====================================================================
-- Правило заполнения:
--   только day_date            : недоступен весь день
--   только time_slot_id        : недоступен каждую неделю в этот день и пару
--   day_date + time_slot_id    : недоступен в конкретную пару конкретной даты

CREATE TABLE teacher_unavailability (
    id           integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    teacher_id   integer NOT NULL REFERENCES teacher (id) ON DELETE CASCADE,
    day_date     date    REFERENCES calendar_day (day_date),
    time_slot_id integer REFERENCES time_slot (id),
    reason       text,
    CHECK (day_date IS NOT NULL OR time_slot_id IS NOT NULL)
);

CREATE TABLE room_unavailability (
    id           integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    room_id      integer NOT NULL REFERENCES room (id) ON DELETE CASCADE,
    day_date     date    REFERENCES calendar_day (day_date),
    time_slot_id integer REFERENCES time_slot (id),
    reason       text,
    CHECK (day_date IS NOT NULL OR time_slot_id IS NOT NULL)
);

-- =====================================================================
-- 6. ЗАПУСКИ РАСЧЁТА И РАСПИСАНИЕ
-- =====================================================================

-- Один запуск алгоритма = один вариант расписания.
-- Метод и параметры хранятся здесь, чтобы запуски можно было воспроизвести и сравнить.
-- base_run_id: оперативный пересчёт строится на основе другого запуска
--              (копия утверждённого расписания, из которой сняты затронутые занятия).
CREATE TABLE solver_run (
    id            integer     GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    method        text        NOT NULL
                  CHECK (method IN ('backtracking', 'backtracking_tabu', 'genetic')),
    params        jsonb       NOT NULL DEFAULT '{}'::jsonb,
    status        text        NOT NULL DEFAULT 'running'
                  CHECK (status IN ('running', 'finished', 'failed')),
    started_at    timestamptz NOT NULL DEFAULT now(),
    finished_at   timestamptz,
    total_penalty numeric(14, 2),
    base_run_id   integer     REFERENCES solver_run (id),
    is_approved   boolean     NOT NULL DEFAULT false,
    note          text,
    CHECK (NOT is_approved OR status = 'finished')
);

-- Утверждённым может быть только один запуск.
CREATE UNIQUE INDEX uq_solver_run_single_approved
    ON solver_run (is_approved) WHERE is_approved;

-- Занятие = одно проведение пары в рамках запуска.
--   Размещено: lesson_date, time_slot_id, room_id заполнены.
--   Не размещено: все три NULL, причина (по возможности) в unplaced_reason.
--   original_date : дата первого размещения, нужна для штрафа за смещение при переносе.
--   is_fixed      : зафиксировано («ручка»), алгоритмы такое занятие не двигают.
CREATE TABLE lesson (
    id              integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    solver_run_id   integer NOT NULL REFERENCES solver_run (id) ON DELETE CASCADE,
    workload_id     integer NOT NULL REFERENCES workload (id),
    seq_number      integer NOT NULL CHECK (seq_number > 0),
    lesson_date     date    REFERENCES calendar_day (day_date),
    time_slot_id    integer REFERENCES time_slot (id),
    room_id         integer REFERENCES room (id),
    original_date   date    REFERENCES calendar_day (day_date),
    is_fixed        boolean NOT NULL DEFAULT false,
    unplaced_reason text,
    UNIQUE (solver_run_id, workload_id, seq_number),
    CONSTRAINT chk_lesson_placement CHECK (
        (lesson_date IS NOT NULL AND time_slot_id IS NOT NULL
            AND room_id IS NOT NULL AND unplaced_reason IS NULL)
        OR (lesson_date IS NULL AND time_slot_id IS NULL AND room_id IS NULL)
    ),
    CONSTRAINT chk_lesson_fixed_is_placed CHECK (NOT is_fixed OR lesson_date IS NOT NULL)
);

-- =====================================================================
-- 7. ИНДЕКСЫ
-- =====================================================================

CREATE INDEX idx_room_type             ON room (room_type_id);
CREATE INDEX idx_workload_teacher      ON workload (teacher_id);
CREATE INDEX idx_workload_discipline   ON workload (discipline_id);
CREATE INDEX idx_workload_group_group  ON workload_group (group_id);
CREATE INDEX idx_teacher_unavail       ON teacher_unavailability (teacher_id, day_date);
CREATE INDEX idx_room_unavail          ON room_unavailability (room_id, day_date);
CREATE INDEX idx_lesson_run_place      ON lesson (solver_run_id, lesson_date, time_slot_id);
CREATE INDEX idx_lesson_room           ON lesson (room_id);
CREATE INDEX idx_lesson_workload       ON lesson (workload_id);

-- =====================================================================
-- 8. НАЧАЛЬНЫЕ ДАННЫЕ
-- =====================================================================

INSERT INTO lesson_type (name) VALUES
    ('Лекция'), ('Практика'), ('Лабораторная работа');

INSERT INTO room_type (name) VALUES
    ('Лекционная'), ('Семинарская'), ('Компьютерный класс'), ('Лаборатория');

-- Сетка пар: дни 1-6 (пн-сб), шесть пар в день.
-- ВНИМАНИЕ: время пар типовое, замените на реальное расписание звонков вуза.
-- Вечерние пары для заочной формы добавляются позже обычными INSERT.
INSERT INTO time_slot (day_of_week, pair_number, start_time, end_time)
SELECT d, p.num, p.st, p.en
FROM generate_series(1, 6) AS d
CROSS JOIN (VALUES
    (1, TIME '09:00', TIME '10:30'),
    (2, TIME '10:40', TIME '12:10'),
    (3, TIME '12:40', TIME '14:10'),
    (4, TIME '14:20', TIME '15:50'),
    (5, TIME '16:00', TIME '17:30'),
    (6, TIME '17:40', TIME '19:10')
) AS p (num, st, en);

-- Календарь семестра (шаблон). Замените даты и чётность первой недели,
-- раскомментируйте и выполните. Праздники и рабочие субботы потом
-- вносятся обычным UPDATE / INSERT в calendar_day.
--
-- INSERT INTO calendar_day (day_date, is_study_day, non_study_reason, week_type, period_type)
-- SELECT d::date,
--        EXTRACT(ISODOW FROM d) <= 5,
--        CASE WHEN EXTRACT(ISODOW FROM d) > 5 THEN 'weekend' END,
--        CASE WHEN ((d::date - DATE '2027-02-08') / 7) % 2 = 0 THEN 'odd' ELSE 'even' END,
--        'semester'
-- FROM generate_series(DATE '2027-02-08', DATE '2027-06-27', INTERVAL '1 day') AS d;

COMMIT;
