package com.andi.SchedulePlanning.solver;

import com.andi.SchedulePlanning.entity.CalendarDay;
import com.andi.SchedulePlanning.entity.Equipment;
import com.andi.SchedulePlanning.entity.Lesson;
import com.andi.SchedulePlanning.entity.Room;
import com.andi.SchedulePlanning.entity.RoomEquipment;
import com.andi.SchedulePlanning.entity.RoomUnavailability;
import com.andi.SchedulePlanning.entity.StudentGroup;
import com.andi.SchedulePlanning.entity.TeacherUnavailability;
import com.andi.SchedulePlanning.entity.TimeSlot;
import com.andi.SchedulePlanning.entity.Workload;
import com.andi.SchedulePlanning.entity.enums.PeriodType;
import com.andi.SchedulePlanning.entity.enums.StudyForm;
import com.andi.SchedulePlanning.repository.CalendarDayRepository;
import com.andi.SchedulePlanning.repository.EquipmentRepository;
import com.andi.SchedulePlanning.repository.LessonRepository;
import com.andi.SchedulePlanning.repository.RoomRepository;
import com.andi.SchedulePlanning.repository.RoomUnavailabilityRepository;
import com.andi.SchedulePlanning.repository.TeacherUnavailabilityRepository;
import com.andi.SchedulePlanning.repository.TimeSlotRepository;
import com.andi.SchedulePlanning.solver.model.Need;
import com.andi.SchedulePlanning.solver.model.Problem;
import com.andi.SchedulePlanning.solver.model.RoomInfo;
import com.andi.SchedulePlanning.solver.model.StudyPeriod;
import com.andi.SchedulePlanning.solver.model.Task;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Загружает из БД всё, что нужно для расчёта, и превращает в Problem: задачу в памяти,
 * где вместо идентификаторов компактные номера, а допустимые периоды и аудитории каждого занятия
 * посчитаны заранее. Занятия берутся из строк таблицы lesson указанного запуска
 * (размещённые и нет), поэтому запуск должен быть создан вместе с занятиями.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProblemLoader {

    /** Пара, начинающаяся до этого времени, считается дневной (очная форма), с него: вечерней (заочная). */
    public static final LocalTime EVENING_START = LocalTime.of(18, 0);

    /** Номер пары хранится битом в int-маске дня. */
    private static final int MAX_PAIR_NUMBER = 30;

    private final CalendarDayRepository calendarDayRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final RoomRepository roomRepository;
    private final EquipmentRepository equipmentRepository;
    private final LessonRepository lessonRepository;
    private final TeacherUnavailabilityRepository teacherUnavailabilityRepository;
    private final RoomUnavailabilityRepository roomUnavailabilityRepository;

    /** Расписание строится на учебные дни семестра. */
    public Problem load(Integer runId) {
        return load(runId, EnumSet.of(PeriodType.SEMESTER));
    }

    public Problem load(Integer runId, Set<PeriodType> periodTypes) {
        return load(runId, periodTypes, null, null);
    }

    /** NEW: ограничивает периоды календарём конкретного варианта. */
    public Problem load(Integer runId, Set<PeriodType> periodTypes, LocalDate from, LocalDate to) {
        PeriodGrid grid = buildPeriods(periodTypes, from, to);
        StudyPeriod[] periods = grid.periods();
        int periodCount = periods.length;

        // ---------- оборудование и аудитории ----------
        List<Equipment> equipment = equipmentRepository.findAllByOrderByNameAsc();
        int equipmentCount = equipment.size();
        Map<Integer, Integer> equipmentIndex = new HashMap<>();
        boolean[] portable = new boolean[equipmentCount];
        int[] portableTotal = new int[equipmentCount];
        for (int i = 0; i < equipmentCount; i++) {
            Equipment item = equipment.get(i);
            equipmentIndex.put(item.getId(), i);
            portable[i] = item.isPortable();
            portableTotal[i] = item.getTotalQuantity() == null ? 0 : item.getTotalQuantity();
        }

        List<Room> roomEntities = roomRepository.findAllByOrderByBuildingNameAscNumberAsc();
        RoomInfo[] rooms = new RoomInfo[roomEntities.size()];
        Map<Integer, Integer> roomIndex = new HashMap<>();
        for (int i = 0; i < rooms.length; i++) {
            Room room = roomEntities.get(i);
            int[] stationary = new int[equipmentCount];
            for (RoomEquipment item : room.getEquipment()) {
                stationary[equipmentIndex.get(item.getEquipment().getId())] += item.getQuantity();
            }
            rooms[i] = new RoomInfo(i, room.getId(),
                    room.getBuilding().getName() + ", ауд. " + room.getNumber(),
                    room.getCapacity(), room.getRoomType().getId(), stationary);
            roomIndex.put(room.getId(), i);
        }

        // ---------- занятия запуска и всё, на что они ссылаются ----------
        List<Lesson> lessons = lessonRepository.findAllBySolverRunId(runId).stream()
                .sorted(Comparator.comparing((Lesson l) -> l.getWorkload().getId())
                        .thenComparing(Lesson::getSeqNumber))
                .toList();

        Map<Integer, Integer> teacherIndex = new HashMap<>();
        Map<Integer, Integer> groupIndex = new HashMap<>();
        Map<Integer, Integer> workloadIndex = new HashMap<>();
        List<Integer> workloadSize = new ArrayList<>();
        for (Lesson lesson : lessons) {
            Workload workload = lesson.getWorkload();
            teacherIndex.computeIfAbsent(workload.getTeacher().getId(), id -> teacherIndex.size());
            for (StudentGroup group : sortedGroups(workload)) {
                groupIndex.computeIfAbsent(group.getId(), id -> groupIndex.size());
            }
            Integer index = workloadIndex.get(workload.getId());
            if (index == null) {
                index = workloadIndex.size();
                workloadIndex.put(workload.getId(), index);
                workloadSize.add(0);
            }
            workloadSize.set(index, workloadSize.get(index) + 1);
        }

        // ---------- недоступность ----------
        boolean[][] teacherBlocked = new boolean[teacherIndex.size()][periodCount];
        for (TeacherUnavailability item : teacherUnavailabilityRepository.findAllByOrderByIdAsc()) {
            Integer teacher = teacherIndex.get(item.getTeacher().getId());
            if (teacher != null) {
                markBlocked(teacherBlocked[teacher], periods, item.getDayDate(), item.getTimeSlot());
            }
        }
        boolean[][] roomBlocked = new boolean[rooms.length][periodCount];
        for (RoomUnavailability item : roomUnavailabilityRepository.findAllByOrderByIdAsc()) {
            Integer room = roomIndex.get(item.getRoom().getId());
            if (room != null) {
                markBlocked(roomBlocked[room], periods, item.getDayDate(), item.getTimeSlot());
            }
        }

        // ---------- занятия -> задачи ----------
        int weekCount = grid.weekCount();
        Task[] tasks = new Task[lessons.size()];
        int[] rank = new int[workloadSize.size()];
        List<List<Integer>> workloadTasks = new ArrayList<>();
        for (int i = 0; i < workloadSize.size(); i++) {
            workloadTasks.add(new ArrayList<>());
        }

        for (int i = 0; i < tasks.length; i++) {
            Lesson lesson = lessons.get(i);
            Workload workload = lesson.getWorkload();
            int workloadNumber = workloadIndex.get(workload.getId());
            int seq = ++rank[workloadNumber];
            int teacher = teacherIndex.get(workload.getTeacher().getId());

            List<StudentGroup> groupList = sortedGroups(workload);
            int[] groups = new int[groupList.size()];
            int students = 0;
            boolean allDaytime = true;
            boolean allEvening = true;
            for (int k = 0; k < groups.length; k++) {
                StudentGroup group = groupList.get(k);
                groups[k] = groupIndex.get(group.getId());
                students += group.getSize();
                if (group.getStudyForm() == StudyForm.FULL_TIME) {
                    allEvening = false;
                } else {
                    allDaytime = false;
                }
            }

            Need[] needs = workload.getEquipmentRequirements().stream()
                    .map(r -> new Need(equipmentIndex.get(r.getEquipment().getId()), r.getQuantity(), r.isRequired()))
                    .toArray(Need[]::new);
            int requiredRoomType = workload.getRequiredRoomType() == null
                    ? -1 : workload.getRequiredRoomType().getId();

            // допустимые периоды: очная форма учится днём, заочная вечером; преподаватель доступен
            boolean[] periodAllowed = new boolean[periodCount];
            int periodsFound = 0;
            for (StudyPeriod period : periods) {
                boolean formOk = period.daytime() ? allDaytime : allEvening;
                boolean ok = formOk && !teacherBlocked[teacher][period.index()];
                periodAllowed[period.index()] = ok;
                if (ok) {
                    periodsFound++;
                }
            }

            // допустимые аудитории: вместимость, тип, обязательное оборудование
            boolean[] roomAllowed = new boolean[rooms.length];
            int[] roomSoftMiss = new int[rooms.length];
            int roomsFound = 0;
            for (RoomInfo room : rooms) {
                boolean ok = room.capacity() >= students
                        && (requiredRoomType < 0 || room.roomTypeId() == requiredRoomType);
                int miss = 0;
                for (Need need : needs) {
                    if (portable[need.equipment()]) {
                        if (need.required() && need.quantity() > portableTotal[need.equipment()]) {
                            ok = false;
                        }
                    } else if (room.stationaryQty()[need.equipment()] < need.quantity()) {
                        if (need.required()) {
                            ok = false;
                        } else {
                            miss++;
                        }
                    }
                }
                roomAllowed[room.index()] = ok;
                roomSoftMiss[room.index()] = miss;
                if (ok) {
                    roomsFound++;
                }
            }

            String blockReason = null;
            if (roomsFound == 0) {
                blockReason = "Нет аудитории, подходящей по вместимости, типу и обязательному оборудованию";
            } else if (periodsFound == 0) {
                blockReason = "Нет доступного времени: преподаватель недоступен или нет пар для формы обучения группы";
            }

            // где занятие стоит сейчас; если место пропало (например, день стал нерабочим), занятие свободно
            int initialPeriod = -1;
            int initialRoom = -1;
            if (lesson.isPlaced()) {
                Integer periodIdx = grid.indexByKey().get(periodKey(lesson.getLessonDate(), lesson.getTimeSlot().getId()));
                Integer roomIdx = roomIndex.get(lesson.getRoom().getId());
                if (periodIdx != null && roomIdx != null) {
                    initialPeriod = periodIdx;
                    initialRoom = roomIdx;
                }
            }
            long originalEpochDay = lesson.getOriginalDate() == null
                    ? Task.NO_ORIGINAL : lesson.getOriginalDate().toEpochDay();

            // «идеальная» неделя: занятия нагрузки равномерно по семестру
            int n = workloadSize.get(workloadNumber);
            int idealWeek = weekCount == 0 ? 0 : (int) Math.max(0, Math.min(weekCount - 1,
                    Math.round((seq - 0.5) * weekCount / n - 0.5)));

            tasks[i] = new Task(i, lesson.getId(), workloadNumber, seq, teacher, groups, students,
                    requiredRoomType, needs, lesson.isFixed() && initialPeriod >= 0,
                    initialPeriod, initialRoom, originalEpochDay, idealWeek,
                    indices(periodAllowed), indices(roomAllowed), periodAllowed, roomAllowed, roomSoftMiss,
                    blockReason);
            workloadTasks.get(workloadNumber).add(i);
        }

        int[][] workloadTaskArrays = workloadTasks.stream()
                .map(list -> list.stream().mapToInt(Integer::intValue).toArray())
                .toArray(int[][]::new);

        return new Problem(periods, grid.dayCount(), weekCount, rooms, teacherIndex.size(), groupIndex.size(),
                equipmentCount, portable, portableTotal, roomBlocked, tasks, workloadTaskArrays);
    }

    // ------------------------------------------------------------------

    /** Периоды: учебные дни календаря × слоты, относящиеся к дню недели этого дня (с учётом рабочей субботы). */
    private PeriodGrid buildPeriods(Set<PeriodType> periodTypes, LocalDate from, LocalDate to) {
        List<CalendarDay> days = calendarDayRepository.findAllByOrderByDateAsc().stream()
                .filter(day -> day.isStudyDay() && periodTypes.contains(day.getPeriodType()))
                .filter(day -> from == null || !day.getDate().isBefore(from))
                .filter(day -> to == null || !day.getDate().isAfter(to))
                .toList();

        Map<Integer, List<TimeSlot>> slotsByWeekday = new HashMap<>();
        for (TimeSlot slot : timeSlotRepository.findAllByOrderByDayOfWeekAscPairNumberAsc()) {
            if (slot.getPairNumber() > MAX_PAIR_NUMBER) {
                throw new IllegalStateException("Номер пары " + slot.getPairNumber() + " слишком велик (максимум "
                        + MAX_PAIR_NUMBER + ")");
            }
            slotsByWeekday.computeIfAbsent(slot.getDayOfWeek(), k -> new ArrayList<>()).add(slot);
        }
        slotsByWeekday.values().forEach(list -> list.sort(Comparator.comparing(TimeSlot::getStartTime)));

        List<StudyPeriod> periods = new ArrayList<>();
        Map<Long, Integer> indexByKey = new HashMap<>();
        Map<Long, Integer> weekIndex = new HashMap<>();
        int dayCount = 0;
        for (CalendarDay day : days) {
            List<TimeSlot> daySlots = slotsByWeekday.get(day.effectiveDayOfWeek());
            if (daySlots == null || daySlots.isEmpty()) {
                continue;
            }
            long weekKey = day.getDate().with(DayOfWeek.MONDAY).toEpochDay();
            int week = weekIndex.computeIfAbsent(weekKey, k -> weekIndex.size());
            for (TimeSlot slot : daySlots) {
                int index = periods.size();
                periods.add(new StudyPeriod(index, day.getDate(), slot.getId(), dayCount, week,
                        slot.getPairNumber(), slot.getStartTime().isBefore(EVENING_START)));
                indexByKey.put(periodKey(day.getDate(), slot.getId()), index);
            }
            dayCount++;
        }
        return new PeriodGrid(periods.toArray(new StudyPeriod[0]), dayCount, weekIndex.size(), indexByKey);
    }

    /** Помечает периоды, подпадающие под недоступность: только дата, только слот или оба сразу. */
    private static void markBlocked(boolean[] blocked, StudyPeriod[] periods, LocalDate date, TimeSlot slot) {
        for (StudyPeriod period : periods) {
            boolean dateMatches = date == null || period.date().equals(date);
            boolean slotMatches = slot == null || period.slotId() == slot.getId();
            if (dateMatches && slotMatches) {
                blocked[period.index()] = true;
            }
        }
    }

    private static List<StudentGroup> sortedGroups(Workload workload) {
        return workload.getGroups().stream().sorted(Comparator.comparing(StudentGroup::getId)).toList();
    }

    private static long periodKey(LocalDate date, int slotId) {
        return date.toEpochDay() * 1_000_000L + slotId;
    }

    private static int[] indices(boolean[] flags) {
        int count = 0;
        for (boolean flag : flags) {
            if (flag) {
                count++;
            }
        }
        int[] result = new int[count];
        int next = 0;
        for (int i = 0; i < flags.length; i++) {
            if (flags[i]) {
                result[next++] = i;
            }
        }
        return result;
    }

    private record PeriodGrid(StudyPeriod[] periods, int dayCount, int weekCount, Map<Long, Integer> indexByKey) {
    }
}