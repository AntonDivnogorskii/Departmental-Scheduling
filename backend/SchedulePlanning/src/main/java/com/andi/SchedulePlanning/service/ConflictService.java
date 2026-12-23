package com.andi.SchedulePlanning.service;

import com.andi.SchedulePlanning.dto.ConflictDto;
import com.andi.SchedulePlanning.dto.ConflictType;
import com.andi.SchedulePlanning.entity.CalendarDay;
import com.andi.SchedulePlanning.entity.Equipment;
import com.andi.SchedulePlanning.entity.Lesson;
import com.andi.SchedulePlanning.entity.Room;
import com.andi.SchedulePlanning.entity.RoomEquipment;
import com.andi.SchedulePlanning.entity.RoomType;
import com.andi.SchedulePlanning.entity.StudentGroup;
import com.andi.SchedulePlanning.entity.TimeSlot;
import com.andi.SchedulePlanning.entity.Workload;
import com.andi.SchedulePlanning.entity.WorkloadEquipment;
import com.andi.SchedulePlanning.entity.enums.NonStudyReason;
import com.andi.SchedulePlanning.repository.CalendarDayRepository;
import com.andi.SchedulePlanning.repository.LessonRepository;
import com.andi.SchedulePlanning.repository.RoomUnavailabilityRepository;
import com.andi.SchedulePlanning.repository.TeacherUnavailabilityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Проверка «можно ли поставить занятие в эту дату, пару и аудиторию».
 * Правила, которые не проверяет БД (двойная занятость, день недели слота, оснащение и т.д.).
 * Жёсткие нарушения (hard) запрещают постановку, мягкие (soft) только предупреждают.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConflictService {

    private static final Locale RU = Locale.forLanguageTag("ru");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final CalendarDayRepository calendarDayRepository;
    private final LessonRepository lessonRepository;
    private final TeacherUnavailabilityRepository teacherUnavailabilityRepository;
    private final RoomUnavailabilityRepository roomUnavailabilityRepository;

    /** Конфликты занятия на том месте, где оно стоит сейчас (у неразмещённого их нет). */
    public List<ConflictDto> checkCurrent(Lesson lesson) {
        if (!lesson.isPlaced()) {
            return List.of();
        }
        return check(lesson, lesson.getLessonDate(), lesson.getTimeSlot(), lesson.getRoom());
    }

    /** Конфликты при постановке занятия в (date, slot, room). Само занятие в сравнении не участвует. */
    public List<ConflictDto> check(Lesson lesson, LocalDate date, TimeSlot slot, Room room) {
        List<ConflictDto> conflicts = new ArrayList<>();
        Workload workload = lesson.getWorkload();

        // NEW: проверяем все пересекающиеся по времени занятия того же дня.
        List<Lesson> others = lessonRepository
                .findInPeriod(lesson.getSolverRun().getId(), date, date)
                .stream()
                .filter(other -> !other.getId().equals(lesson.getId()))
                .filter(other -> slot.getStartTime().isBefore(other.getTimeSlot().getEndTime())
                        && other.getTimeSlot().getStartTime().isBefore(slot.getEndTime()))
                .toList();

        checkCalendar(date, slot, conflicts);
        checkBusy(workload, room, others, conflicts);
        checkUnavailability(workload, date, slot, room, conflicts);
        checkRoom(workload, room, conflicts);
        checkEquipment(workload, room, others, conflicts);
        return conflicts;
    }

    public boolean hasHard(List<ConflictDto> conflicts) {
        return conflicts.stream().anyMatch(ConflictDto::hard);
    }

    // ------------------------------------------------------------------

    /** Дата должна быть учебной, а день недели слота совпадать с днём по календарю (с учётом рабочей субботы). */
    private void checkCalendar(LocalDate date, TimeSlot slot, List<ConflictDto> out) {
        CalendarDay day = calendarDayRepository.findById(date).orElse(null);
        if (day == null) {
            out.add(hard(ConflictType.NOT_STUDY_DAY, "Даты " + DATE.format(date) + " нет в календаре семестра"));
            return;
        }
        if (!day.isStudyDay()) {
            out.add(hard(ConflictType.NOT_STUDY_DAY,
                    "День " + DATE.format(date) + " не учебный: " + reasonText(day.getNonStudyReason())));
            return;
        }
        if (day.effectiveDayOfWeek() != slot.getDayOfWeek()) {
            out.add(hard(ConflictType.SLOT_DAY_MISMATCH,
                    "Слот относится к дню недели «%s», а дата %s по календарю: «%s»"
                            .formatted(dayName(slot.getDayOfWeek()), DATE.format(date),
                                    dayName(day.effectiveDayOfWeek()))));
        }
    }

    /** Преподаватель, группа (поток) и аудитория не могут вести два занятия в одну пару. */
    private void checkBusy(Workload workload, Room room, List<Lesson> others, List<ConflictDto> out) {
        Integer teacherId = workload.getTeacher().getId();
        Set<Integer> groupIds = workload.getGroups().stream()
                .map(StudentGroup::getId)
                .collect(Collectors.toSet());

        for (Lesson other : others) {
            Workload otherWorkload = other.getWorkload();
            String otherName = otherWorkload.getDiscipline().getName();

            if (otherWorkload.getTeacher().getId().equals(teacherId)) {
                out.add(hard(ConflictType.TEACHER_BUSY,
                        "Преподаватель %s уже ведёт «%s» в это время"
                                .formatted(workload.getTeacher().getFullName(), otherName),
                        other.getId()));
            }

            String sharedGroups = otherWorkload.getGroups().stream()
                    .filter(group -> groupIds.contains(group.getId()))
                    .map(StudentGroup::getName)
                    .sorted()
                    .collect(Collectors.joining(", "));
            if (!sharedGroups.isEmpty()) {
                out.add(hard(ConflictType.GROUP_BUSY,
                        "У группы (%s) уже есть занятие «%s» в это время".formatted(sharedGroups, otherName),
                        other.getId()));
            }

            if (other.getRoom() != null && other.getRoom().getId().equals(room.getId())) {
                out.add(hard(ConflictType.ROOM_BUSY,
                        "Аудитория %s занята: «%s»".formatted(roomLabel(room), otherName),
                        other.getId()));
            }
        }
    }

    private void checkUnavailability(Workload workload, LocalDate date, TimeSlot slot, Room room,
                                     List<ConflictDto> out) {
        if (teacherUnavailabilityRepository.isUnavailable(workload.getTeacher().getId(), date, slot.getId())) {
            out.add(hard(ConflictType.TEACHER_UNAVAILABLE,
                    "Преподаватель %s недоступен в это время".formatted(workload.getTeacher().getFullName())));
        }
        if (roomUnavailabilityRepository.isUnavailable(room.getId(), date, slot.getId())) {
            out.add(hard(ConflictType.ROOM_UNAVAILABLE,
                    "Аудитория %s недоступна в это время".formatted(roomLabel(room))));
        }
    }

    /** Вместимость (на всех студентов потока) и тип аудитории. */
    private void checkRoom(Workload workload, Room room, List<ConflictDto> out) {
        int students = workload.getGroups().stream().mapToInt(StudentGroup::getSize).sum();
        if (students > room.getCapacity()) {
            out.add(hard(ConflictType.ROOM_CAPACITY,
                    "В аудитории %s %d мест, а студентов %d".formatted(roomLabel(room), room.getCapacity(), students)));
        }
        RoomType required = workload.getRequiredRoomType();
        if (required != null && !required.getId().equals(room.getRoomType().getId())) {
            out.add(hard(ConflictType.ROOM_TYPE,
                    "Нужна аудитория типа «%s», а выбрана «%s»"
                            .formatted(required.getName(), room.getRoomType().getName())));
        }
    }

    /**
     * Оборудование. Обязательное требование: жёсткий конфликт, желательное: мягкий.
     * Стационарное оборудование ищем в самой аудитории; переносное (проекторы кафедры) делится
     * между всеми занятиями одной пары, поэтому из общего количества вычитаем потребности других занятий.
     */
    private void checkEquipment(Workload workload, Room room, List<Lesson> others, List<ConflictDto> out) {
        for (WorkloadEquipment need : workload.getEquipmentRequirements()) {
            Equipment equipment = need.getEquipment();
            String problem = equipment.isPortable()
                    ? portableShortage(need, others)
                    : stationaryShortage(need, room);
            if (problem != null) {
                out.add(need.isRequired()
                        ? ConflictDto.ofHard(ConflictType.EQUIPMENT, problem, null)
                        : ConflictDto.ofSoft(ConflictType.EQUIPMENT, problem, null));
            }
        }
    }

    private String stationaryShortage(WorkloadEquipment need, Room room) {
        Equipment equipment = need.getEquipment();
        int available = room.getEquipment().stream()
                .filter(item -> item.getEquipment().getId().equals(equipment.getId()))
                .mapToInt(RoomEquipment::getQuantity)
                .sum();
        if (available >= need.getQuantity()) {
            return null;
        }
        return available == 0
                ? "В аудитории %s нет оборудования «%s» (нужно %d)"
                .formatted(roomLabel(room), equipment.getName(), need.getQuantity())
                : "В аудитории %s не хватает оборудования «%s»: есть %d, нужно %d"
                .formatted(roomLabel(room), equipment.getName(), available, need.getQuantity());
    }

    private String portableShortage(WorkloadEquipment need, List<Lesson> others) {
        Equipment equipment = need.getEquipment();
        int total = equipment.getTotalQuantity() == null ? 0 : equipment.getTotalQuantity();
        // обязательное требование считаем только против обязательных потребностей других,
        // чтобы «желательное» никого не вытесняло
        int usedByOthers = others.stream()
                .flatMap(other -> other.getWorkload().getEquipmentRequirements().stream())
                .filter(item -> item.getEquipment().getId().equals(equipment.getId()))
                .filter(item -> !need.isRequired() || item.isRequired())
                .mapToInt(WorkloadEquipment::getQuantity)
                .sum();
        int free = total - usedByOthers;
        if (free >= need.getQuantity()) {
            return null;
        }
        return "Не хватает переносного оборудования «%s»: нужно %d, свободно %d"
                .formatted(equipment.getName(), need.getQuantity(), Math.max(free, 0));
    }

    // ------------------------------------------------------------------

    private static ConflictDto hard(ConflictType type, String message) {
        return ConflictDto.ofHard(type, message, null);
    }

    private static ConflictDto hard(ConflictType type, String message, Integer otherLessonId) {
        return ConflictDto.ofHard(type, message, otherLessonId);
    }

    private static String roomLabel(Room room) {
        return room.getBuilding().getName() + ", ауд. " + room.getNumber();
    }

    private static String dayName(int dayOfWeek) {
        return DayOfWeek.of(dayOfWeek).getDisplayName(TextStyle.FULL_STANDALONE, RU);
    }

    private static String reasonText(NonStudyReason reason) {
        if (reason == null) {
            return "нерабочий день";
        }
        return switch (reason) {
            case WEEKEND -> "выходной";
            case HOLIDAY -> "праздник";
            case VACATION -> "каникулы";
            case OTHER -> "нерабочий день";
        };
    }
}