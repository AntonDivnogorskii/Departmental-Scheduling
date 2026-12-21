package com.andi.SchedulePlanning.service;

import com.andi.SchedulePlanning.dto.ConflictDto;
import com.andi.SchedulePlanning.dto.LessonDto;
import com.andi.SchedulePlanning.dto.LessonMoveRequest;
import com.andi.SchedulePlanning.entity.Lesson;
import com.andi.SchedulePlanning.entity.Room;
import com.andi.SchedulePlanning.entity.TimeSlot;
import com.andi.SchedulePlanning.entity.enums.SolverStatus;
import com.andi.SchedulePlanning.exception.BusinessRuleException;
import com.andi.SchedulePlanning.exception.NotFoundException;
import com.andi.SchedulePlanning.repository.LessonRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LessonService {

    private final LessonRepository repository;
    private final SolverRunService solverRunService;
    private final ConflictService conflictService;
    private final TimeSlotService timeSlotService;
    private final RoomService roomService;

    /**
     * Расписание запуска за период (границы включительно). Фильтры по преподавателю, аудитории
     * и группе необязательны и сочетаются. Неразмещённые занятия здесь не появляются: см. findUnplaced.
     */
    public List<LessonDto> findAll(Integer runId, LocalDate from, LocalDate to,
                                   Integer teacherId, Integer roomId, Integer groupId) {
        solverRunService.getEntity(runId);
        if (to.isBefore(from)) {
            throw new BusinessRuleException("Конец периода раньше его начала", HttpStatus.BAD_REQUEST);
        }

        List<Lesson> lessons;
        if (teacherId != null) {
            lessons = repository.findForTeacher(runId, teacherId, from, to);
        } else if (roomId != null) {
            lessons = repository.findForRoom(runId, roomId, from, to);
        } else if (groupId != null) {
            lessons = repository.findForGroup(runId, groupId, from, to);
        } else {
            lessons = repository.findInPeriod(runId, from, to);
        }

        // остальные фильтры применяем поверх основного запроса (в выборке за период занятия размещены)
        return lessons.stream()
                .filter(l -> roomId == null || l.getRoom().getId().equals(roomId))
                .filter(l -> groupId == null
                        || l.getWorkload().getGroups().stream().anyMatch(g -> g.getId().equals(groupId)))
                .map(LessonDto::from)
                .toList();
    }

    /** Список «не размещено» для запуска. */
    public List<LessonDto> findUnplaced(Integer runId) {
        solverRunService.getEntity(runId);
        return repository.findAllBySolverRunIdAndLessonDateIsNullOrderByIdAsc(runId).stream()
                .map(LessonDto::from)
                .toList();
    }

    public LessonDto get(Integer id) {
        return LessonDto.from(getEntity(id));
    }

    public Lesson getEntity(Integer id) {
        return repository.findById(id).orElseThrow(() -> NotFoundException.of("Занятие", id));
    }

    /** Конфликты занятия на его текущем месте (для индикации в расписании). */
    public List<ConflictDto> currentConflicts(Integer id) {
        return conflictService.checkCurrent(getEntity(id));
    }

    /** Предпросмотр: какие конфликты будут, если поставить занятие сюда (жёсткие и мягкие). Ничего не меняет. */
    public List<ConflictDto> checkMove(Integer id, LessonMoveRequest request) {
        Lesson lesson = getEntity(id);
        TimeSlot slot = timeSlotService.getEntity(request.timeSlotId());
        Room room = roomService.getEntity(request.roomId());
        return conflictService.check(lesson, request.lessonDate(), slot, room);
    }

    /**
     * Ручной перенос (в том числе из списка «не размещено» в сетку).
     * Жёсткие конфликты запрещают перенос (409 с перечнем причин), мягкие игнорируются.
     * Признак «зафиксировано» при переносе не меняется.
     */
    @Transactional
    public LessonDto move(Integer id, LessonMoveRequest request) {
        Lesson lesson = getEntity(id);
        ensureEditable(lesson);
        TimeSlot slot = timeSlotService.getEntity(request.timeSlotId());
        Room room = roomService.getEntity(request.roomId());

        List<ConflictDto> hard = conflictService.check(lesson, request.lessonDate(), slot, room).stream()
                .filter(ConflictDto::hard)
                .toList();
        if (!hard.isEmpty()) {
            throw new BusinessRuleException("Перенос невозможен: "
                    + hard.stream().map(ConflictDto::message).collect(Collectors.joining("; ")));
        }

        lesson.place(request.lessonDate(), slot, room);
        return LessonDto.from(lesson);
    }

    /** Зафиксировать («ручка») или снять фиксацию: зафиксированное занятие алгоритмы не двигают. */
    @Transactional
    public LessonDto setFixed(Integer id, boolean fixed) {
        Lesson lesson = getEntity(id);
        ensureEditable(lesson);
        if (fixed && !lesson.isPlaced()) {
            throw new BusinessRuleException("Зафиксировать можно только размещённое занятие");
        }
        lesson.setFixed(fixed);
        return LessonDto.from(lesson);
    }

    /** Снять занятие с расписания: оно попадает в список «не размещено». */
    @Transactional
    public LessonDto unplace(Integer id) {
        Lesson lesson = getEntity(id);
        ensureEditable(lesson);
        lesson.unplace("Снято с расписания вручную");
        return LessonDto.from(lesson);
    }

    /** Пока расчёт идёт или завершился ошибкой, расписание трогать нельзя. */
    private void ensureEditable(Lesson lesson) {
        if (lesson.getSolverRun().getStatus() != SolverStatus.FINISHED) {
            throw new BusinessRuleException(
                    "Расписание нельзя менять, пока расчёт не завершён успешно");
        }
    }
}