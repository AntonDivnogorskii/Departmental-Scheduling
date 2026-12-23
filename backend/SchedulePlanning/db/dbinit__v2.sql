-- NEW: входные данные для расчёта расписания группы 433 на 01.09–30.12.2026.
-- Запуск на БД timetable после dbinit.sql: psql -d timetable -f db/dbinit__v2.sql
-- Позиции из скриншотов нужны для подсчёта нагрузки. Занятия создаются без размещения.
\set ON_ERROR_STOP on
BEGIN;

CREATE TEMP TABLE imported_schedule_pattern (
    week_type text NOT NULL,
    weekday integer NOT NULL,
    pair_number integer NOT NULL,
    discipline text NOT NULL,
    lesson_type text NOT NULL,
    teacher text NOT NULL,
    PRIMARY KEY (week_type, weekday, pair_number)
) ON COMMIT DROP;

INSERT INTO imported_schedule_pattern VALUES
    ('even', 1, 1, 'Лингвист. и программ.', 'Лекция', 'Корниенко И. Г.'),
    ('even', 1, 2, 'Моделирование', 'Лекция', 'Полосин А. Н.'),
    ('even', 1, 3, 'Тестирование', 'Практика', 'Петров Д. Н.'),
    ('even', 1, 4, 'Автоматизация', 'Лабораторная работа', 'Смирнов И. А.'),
    ('even', 2, 2, 'ИИ', 'Практика', 'Новожилова И. В.'),
    ('even', 2, 3, 'Мобильные', 'Практика', 'Петров Д. Н.'),
    ('even', 2, 4, 'ИИ', 'Лекция', 'Новожилова И. В.'),
    ('even', 3, 3, 'Лингвист. и программ.', 'Практика', 'Корниенко И. Г.'),
    ('even', 3, 1, 'Физическая подготовка', 'Не указан', 'Не указан'),
    ('even', 3, 2, 'Автоматизация', 'Лекция', 'Новожилова И. В.'),
    ('even', 4, 1, '1С', 'Лекция', 'Плонский В. Ю.'),
    ('even', 4, 2, 'Мобильные', 'Лекция', 'Петров Д. Н.'),
    ('even', 4, 3, 'Физическая подготовка', 'Не указан', 'Не указан'),
    ('even', 4, 4, '1С', 'Практика', 'Плонский В. Ю.'),
    ('even', 5, 1, 'Инфобез', 'Лекция', 'Кузнецова Г. В.'),
    ('even', 5, 2, 'Инфобез', 'Практика', 'Макарук Р. В.'),
    ('even', 5, 3, 'Моделирование', 'Практика', 'Полосин А. Н.'),
    ('odd', 1, 3, 'Тестирование', 'Практика', 'Петров Д. Н.'),
    ('odd', 1, 4, 'Автоматизация', 'Лабораторная работа', 'Смирнов И. А.'),
    ('odd', 2, 1, 'ИИ', 'Практика', 'Новожилова И. В.'),
    ('odd', 2, 2, 'Тестирование', 'Лекция', 'Петров Д. Н.'),
    ('odd', 2, 3, 'Мобильные', 'Практика', 'Петров Д. Н.'),
    ('odd', 2, 4, 'Физическая подготовка', 'Не указан', 'Не указан'),
    ('odd', 3, 1, 'Лингвист. и программ.', 'Практика', 'Корниенко И. Г.'),
    ('odd', 3, 2, 'Автоматизация', 'Лекция', 'Новожилова И. В.'),
    ('odd', 4, 1, '1С', 'Практика', 'Плонский В. Ю.'),
    ('odd', 4, 2, '1С', 'Практика', 'Плонский В. Ю.'),
    ('odd', 5, 1, 'Инфобез', 'Лекция', 'Кузнецова Г. В.'),
    ('odd', 5, 2, 'Инфобез', 'Практика', 'Макарук Р. В.'),
    ('odd', 5, 3, 'Моделирование', 'Практика', 'Полосин А. Н.');

DO $import$
DECLARE
    first_date CONSTANT date := DATE '2026-09-01';
    last_date CONSTANT date := DATE '2026-12-30';
    group_name CONSTANT text := '433';
    group_size CONSTANT integer := 13;
    import_note CONSTANT text := 'Подготовка расчёта САПР v2: группа 433, 01.09–30.12.2026';
    imported_group student_group%ROWTYPE;
    imported_room room%ROWTYPE;
    building_key integer;
    room_type_key integer;
    run_key integer;
    task_count integer;
BEGIN
    LOCK TABLE solver_run, teacher, time_slot IN SHARE ROW EXCLUSIVE MODE;
    SELECT id INTO run_key FROM solver_run WHERE note = import_note;
    IF FOUND THEN
        RAISE NOTICE 'Входные данные уже загружены в вариант %.', run_key;
        RETURN;
    END IF;

    IF EXISTS (
        SELECT 1 FROM teacher WHERE full_name IN (SELECT teacher FROM imported_schedule_pattern)
        GROUP BY full_name HAVING count(*) > 1
    ) THEN
        RAISE EXCEPTION 'Есть несколько преподавателей с одинаковым ФИО. Уточните записи перед импортом.';
    END IF;
    INSERT INTO teacher (full_name)
    SELECT DISTINCT pattern.teacher FROM imported_schedule_pattern AS pattern
    WHERE NOT EXISTS (SELECT 1 FROM teacher WHERE full_name = pattern.teacher);
    INSERT INTO discipline (name) SELECT DISTINCT discipline FROM imported_schedule_pattern
    ON CONFLICT (name) DO NOTHING;
    INSERT INTO lesson_type (name) SELECT DISTINCT lesson_type FROM imported_schedule_pattern
    ON CONFLICT (name) DO NOTHING;

    INSERT INTO student_group (name, size, study_form) VALUES (group_name, group_size, 'full_time')
    ON CONFLICT (name) DO NOTHING;
    SELECT * INTO STRICT imported_group FROM student_group WHERE name = group_name;
    IF imported_group.size <> group_size OR imported_group.study_form <> 'full_time' THEN
        RAISE EXCEPTION 'Параметры существующей группы % отличаются от данных импорта.', group_name;
    END IF;

    INSERT INTO building (name) VALUES ('СПбГТИ (ТУ)') ON CONFLICT (name) DO NOTHING;
    SELECT id INTO STRICT building_key FROM building WHERE name = 'СПбГТИ (ТУ)';
    INSERT INTO room_type (name) VALUES ('Компьютерный класс') ON CONFLICT (name) DO NOTHING;
    SELECT id INTO STRICT room_type_key FROM room_type WHERE name = 'Компьютерный класс';
    -- Вместимость в источнике отсутствует. Для исходных данных задан минимум для группы.
    INSERT INTO room (building_id, number, capacity, room_type_id)
    VALUES (building_key, 'САПР', group_size, room_type_key)
    ON CONFLICT (building_id, number) DO NOTHING;
    SELECT * INTO STRICT imported_room FROM room WHERE building_id = building_key AND number = 'САПР';
    IF imported_room.capacity < group_size THEN
        RAISE EXCEPTION 'Вместимость существующей аудитории САПР меньше численности группы.';
    END IF;

    CREATE TEMP TABLE imported_slot_times (
        pair_number integer PRIMARY KEY,
        start_time time NOT NULL,
        end_time time NOT NULL
    ) ON COMMIT DROP;
    INSERT INTO imported_slot_times VALUES
        (1, '09:30', '11:10'), (2, '11:30', '13:10'),
        (3, '14:00', '15:40'), (4, '16:00', '17:40');

    IF EXISTS (
        SELECT 1 FROM time_slot AS slot JOIN imported_slot_times AS times USING (pair_number)
        WHERE slot.day_of_week BETWEEN 1 AND 5
          AND (slot.start_time, slot.end_time) IS DISTINCT FROM (times.start_time, times.end_time)
          AND (EXISTS (SELECT 1 FROM lesson WHERE time_slot_id = slot.id)
               OR EXISTS (SELECT 1 FROM teacher_unavailability WHERE time_slot_id = slot.id)
               OR EXISTS (SELECT 1 FROM room_unavailability WHERE time_slot_id = slot.id))
    ) THEN
        RAISE EXCEPTION 'Существующие занятия или ограничения используют слоты с другим временем.';
    END IF;
    INSERT INTO time_slot (day_of_week, pair_number, start_time, end_time)
    SELECT weekday, times.pair_number, times.start_time, times.end_time
    FROM generate_series(1, 5) AS weekday CROSS JOIN imported_slot_times AS times
    ON CONFLICT (day_of_week, pair_number) DO UPDATE
    SET start_time = EXCLUDED.start_time, end_time = EXCLUDED.end_time
    WHERE (time_slot.start_time, time_slot.end_time) IS DISTINCT FROM (EXCLUDED.start_time, EXCLUDED.end_time);

    CREATE TEMP TABLE imported_dates ON COMMIT DROP AS
    SELECT first_date + offset_day AS day_date,
           EXTRACT(ISODOW FROM first_date + offset_day)::integer AS weekday,
           CASE WHEN ((offset_day + EXTRACT(ISODOW FROM first_date)::integer - 1) / 7) % 2 = 0
                THEN 'even' ELSE 'odd' END AS week_type
    FROM generate_series(0, last_date - first_date) AS offset_day;

    INSERT INTO calendar_day (day_date, is_study_day, non_study_reason, week_type)
    SELECT day_date, weekday <= 5, CASE WHEN weekday > 5 THEN 'weekend' END, week_type
    FROM imported_dates ON CONFLICT (day_date) DO NOTHING;

    IF EXISTS (
        SELECT 1 FROM imported_dates AS dates JOIN calendar_day AS cal USING (day_date)
        WHERE cal.week_type <> dates.week_type
    ) THEN
        RAISE EXCEPTION 'Чётность в существующем календаре отличается от данных импорта.';
    END IF;

    -- Слоты после четвёртой пары остаются в справочнике. Для САПР на эти даты они закрыты.
    INSERT INTO room_unavailability (room_id, day_date, time_slot_id, reason)
    SELECT imported_room.id, dates.day_date, slot.id, 'Сетка САПР на период расчёта'
    FROM imported_dates AS dates
    JOIN calendar_day AS cal USING (day_date)
    JOIN time_slot AS slot ON slot.day_of_week = COALESCE(cal.works_as_day, dates.weekday)
    WHERE cal.is_study_day AND slot.pair_number > 4
      AND NOT EXISTS (
          SELECT 1 FROM room_unavailability AS block
          WHERE block.room_id = imported_room.id
            AND (block.day_date IS NULL OR block.day_date = dates.day_date)
            AND (block.time_slot_id IS NULL OR block.time_slot_id = slot.id)
      );

    CREATE TEMP TABLE imported_load_items ON COMMIT DROP AS
    SELECT discipline.id AS discipline_id, lesson_type.id AS lesson_type_id, teacher.id AS teacher_id,
           count(*)::integer AS pair_count
    FROM imported_schedule_pattern AS pattern
    JOIN imported_dates AS dates ON dates.week_type = pattern.week_type
    JOIN calendar_day AS cal ON cal.day_date = dates.day_date
        AND COALESCE(cal.works_as_day, dates.weekday) = pattern.weekday
    JOIN discipline ON discipline.name = pattern.discipline
    JOIN lesson_type ON lesson_type.name = pattern.lesson_type
    JOIN teacher ON teacher.full_name = pattern.teacher
    WHERE cal.is_study_day AND cal.period_type = 'semester'
    GROUP BY discipline.id, lesson_type.id, teacher.id;

    CREATE TEMP TABLE imported_workloads (id integer PRIMARY KEY, pair_count integer NOT NULL) ON COMMIT DROP;

    -- Обновляем часы существующей нагрузки группы. Прежние варианты и занятия сохраняются.
    IF EXISTS (
        SELECT 1 FROM imported_load_items AS items
        JOIN workload AS load USING (discipline_id, lesson_type_id, teacher_id)
        JOIN workload_group AS membership ON membership.workload_id = load.id
        WHERE membership.group_id = imported_group.id
        GROUP BY items.discipline_id, items.lesson_type_id, items.teacher_id
        HAVING count(*) > 1 OR bool_or(EXISTS (
            SELECT 1 FROM workload_group AS other
            WHERE other.workload_id = load.id AND other.group_id <> imported_group.id
        ))
    ) THEN
        RAISE EXCEPTION 'Обнаружена дублирующая или общая нагрузка группы. Часы не изменены.';
    END IF;

    WITH updated AS (
        UPDATE workload AS load
        SET total_hours = items.pair_count * 2, hours_per_lesson = 2
        FROM imported_load_items AS items, workload_group AS membership
        WHERE membership.workload_id = load.id AND membership.group_id = imported_group.id
          AND (load.discipline_id, load.lesson_type_id, load.teacher_id) =
              (items.discipline_id, items.lesson_type_id, items.teacher_id)
        RETURNING load.id, items.pair_count
    )
    INSERT INTO imported_workloads SELECT * FROM updated;

    WITH added AS (
        INSERT INTO workload (discipline_id, lesson_type_id, teacher_id, total_hours, hours_per_lesson)
        SELECT discipline_id, lesson_type_id, teacher_id, pair_count * 2, 2
        FROM imported_load_items AS items
        WHERE NOT EXISTS (
            SELECT 1 FROM imported_workloads AS reused
            JOIN workload AS load ON load.id = reused.id
            WHERE (load.discipline_id, load.lesson_type_id, load.teacher_id) =
                  (items.discipline_id, items.lesson_type_id, items.teacher_id)
        )
        RETURNING id, total_hours
    )
    INSERT INTO imported_workloads SELECT id, total_hours / 2 FROM added;

    INSERT INTO workload_group (workload_id, group_id)
    SELECT id, imported_group.id FROM imported_workloads ON CONFLICT DO NOTHING;


    INSERT INTO solver_run (method, params, status, note)
    VALUES ('backtracking_tabu', jsonb_build_object('state', 'prepared', 'source', 'semester_pattern',
           'group', group_name, 'from', first_date, 'to', last_date), 'running', import_note)
    RETURNING id INTO run_key;

    INSERT INTO lesson (solver_run_id, workload_id, seq_number, unplaced_reason)
    SELECT run_key, load.id, sequence_number, 'Ожидает расчёта'
    FROM imported_workloads AS load CROSS JOIN LATERAL generate_series(1, load.pair_count) AS sequence_number;
    GET DIAGNOSTICS task_count = ROW_COUNT;
    RAISE NOTICE 'Вариант %, группа %, подготовлено неразмещённых занятий: %.', run_key, group_name, task_count;
END
$import$;

COMMIT;
