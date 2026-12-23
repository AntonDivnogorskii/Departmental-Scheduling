package com.andi.SchedulePlanning.service;

import com.andi.SchedulePlanning.dto.SolverRunDto;
import com.andi.SchedulePlanning.entity.Lesson;
import com.andi.SchedulePlanning.entity.Room;
import com.andi.SchedulePlanning.entity.SolverRun;
import com.andi.SchedulePlanning.entity.TimeSlot;
import com.andi.SchedulePlanning.entity.Workload;
import com.andi.SchedulePlanning.entity.enums.SolverMethod;
import com.andi.SchedulePlanning.entity.enums.SolverStatus;
import com.andi.SchedulePlanning.exception.BusinessRuleException;
import com.andi.SchedulePlanning.exception.NotFoundException;
import com.andi.SchedulePlanning.repository.LessonRepository;
import com.andi.SchedulePlanning.repository.SolverRunRepository;
import com.andi.SchedulePlanning.repository.TimeSlotRepository;
import com.andi.SchedulePlanning.repository.WorkloadRepository;
import com.andi.SchedulePlanning.solver.HybridSolver;
import com.andi.SchedulePlanning.solver.ProblemLoader;
import com.andi.SchedulePlanning.solver.constraint.Weights;
import com.andi.SchedulePlanning.solver.model.Problem;
import com.andi.SchedulePlanning.solver.model.StudyPeriod;
import com.andi.SchedulePlanning.solver.model.Task;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate; // NEW
import java.util.ArrayList;
import java.util.Set; // NEW
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** NEW: создание, расчёт и атомарное сохранение варианта расписания. */
@Service
@RequiredArgsConstructor
public class ScheduleCalculationService {
    private final SolverRunRepository runs;
    private final LessonRepository lessons;
    private final WorkloadRepository workloads;
    private final TimeSlotRepository slots;
    private final ProblemLoader loader;
    private final SolverRunService runService;
    private final EntityManager entityManager;
    private final JsonMapper jsonMapper;

    @Transactional
    public SolverRunDto generate() {
        List<Workload> input = workloads.findAllByOrderByDisciplineNameAscIdAsc();
        if (input.isEmpty()) throw new BusinessRuleException("Добавьте учебную нагрузку перед расчётом");

        SolverRun run = createRun(null);
        List<Lesson> tasks = new ArrayList<>();
        for (Workload load : input) {
            if (load.getGroups().isEmpty() || load.getTotalHours() % load.getHoursPerLesson() != 0) {
                throw new BusinessRuleException("Проверьте группы и количество часов нагрузки №" + load.getId());
            }
            int count = load.getTotalHours() / load.getHoursPerLesson();
            for (int seq = 1; seq <= count; seq++) {
                tasks.add(createTask(run, load, seq));
            }
        }
        lessons.saveAllAndFlush(tasks);
        // NEW: новый расчёт наследует даты загруженного семестра.
        Map<String, Object> period = runService.findAll().stream()
                .map(SolverRunDto::params)
                .filter(params -> "semester_pattern".equals(params.get("source")))
                .findFirst()
                .map(params -> Map.of("from", params.get("from"), "to", params.get("to"),
                        "source", params.get("source")))
                .orElseGet(Map::of);
        return calculate(run, period);
    }

    @Transactional
    public SolverRunDto calculatePrepared(Integer id) {
        SolverRun run = lockRun(id);
        Map<String, Object> params = runService.get(id).params();
        if (run.isApproved() || run.getStatus() != SolverStatus.RUNNING || !"prepared".equals(params.get("state"))) {
            throw new BusinessRuleException("Вариант уже рассчитан или не подготовлен к запуску");
        }
        // NEW: после правки часов нужен новый набор задач.
        Map<Workload, Long> counts = lessons.findAllBySolverRunId(id).stream()
                .collect(Collectors.groupingBy(Lesson::getWorkload, Collectors.counting()));
        if (counts.size() != workloads.count() || counts.entrySet().stream().anyMatch(entry ->
                entry.getValue() * entry.getKey().getHoursPerLesson() != entry.getKey().getTotalHours())) {
            throw new BusinessRuleException("Нагрузка изменилась. Выберите «Составить новое расписание»");
        }
        return calculate(run, params);
    }

    @Transactional
    public SolverRunDto recalculate(Integer id) {
        SolverRun source = lockRun(id);
        if (source.getStatus() != SolverStatus.FINISHED) {
            throw new BusinessRuleException("Для пересчёта выберите завершённый вариант");
        }
        SolverRun run = createRun(source);
        List<Lesson> copies = new ArrayList<>();
        for (Lesson previous : lessons.findAllBySolverRunId(id)) {
            Lesson copy = createTask(run, previous.getWorkload(), previous.getSeqNumber());
            if (previous.isPlaced()) {
                copy.place(previous.getLessonDate(), previous.getTimeSlot(), previous.getRoom());
                copy.setOriginalDate(previous.getOriginalDate());
                copy.setFixed(previous.isFixed());
            }
            copies.add(copy);
        }
        lessons.saveAllAndFlush(copies);
        Map<String, Object> previousParams = runService.get(id).params();
        Map<String, Object> params = new LinkedHashMap<>();
        // NEW: пересчёт остаётся в календаре исходного варианта.
        for (String key : List.of("weights", "from", "to")) {
            if (previousParams.containsKey(key)) params.put(key, previousParams.get(key));
        }
        return calculate(run, params);
    }

    private SolverRunDto calculate(SolverRun run, Map<String, Object> params) {
        // NEW: архивные учебные даты не участвуют в расчёте нового семестра.
        LocalDate from = params.get("from") instanceof String value ? LocalDate.parse(value) : null;
        LocalDate to = params.get("to") instanceof String value ? LocalDate.parse(value) : null;
        Problem problem = loader.load(run.getId(), Set.of(com.andi.SchedulePlanning.entity.enums.PeriodType.SEMESTER), from, to);
        if (problem.taskCount() == 0) throw new BusinessRuleException("В варианте нет занятий для расчёта");
        if (problem.periodCount() == 0 || problem.roomCount() == 0) {
            throw new BusinessRuleException("Для расчёта нужны учебные даты, пары и аудитории");
        }

        Map<Integer, Lesson> byId = lessons.findAllBySolverRunId(run.getId()).stream()
                .collect(Collectors.toMap(Lesson::getId, Function.identity()));
        for (Task task : problem.tasks()) {
            if (byId.get(task.lessonId()).isFixed() && !task.fixed()) {
                throw new BusinessRuleException("Недоступно исходное место зафиксированного занятия №" + task.lessonId());
            }
        }

        HybridSolver.Result result;
        try {
            result = new HybridSolver(problem, Weights.from(params), overlappingPeriods(problem)).solve();
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException(e.getMessage());
        }

        for (Task task : problem.tasks()) {
            Lesson lesson = byId.get(task.lessonId());
            if (lesson.isFixed()) continue;
            if (result.schedule().isPlaced(task.index())) {
                StudyPeriod period = problem.periods()[result.schedule().period(task.index())];
                int roomId = problem.rooms()[result.schedule().room(task.index())].id();
                lesson.place(period.date(), entityManager.getReference(TimeSlot.class, period.slotId()),
                        entityManager.getReference(Room.class, roomId));
            } else {
                lesson.unplace(task.blockReason() == null
                        ? "Поиск не нашёл допустимого размещения" : task.blockReason());
            }
        }

        Map<String, Object> report = new LinkedHashMap<>(params);
        report.put("state", "finished");
        report.put("hoursAudit", auditHours(byId, problem, result)); // NEW
        report.put("backtracking", Map.of("durationMs", result.backtrackingMs(), "starts", result.starts(),
                "nodes", result.nodes(), "score", result.initialScore().toMap()));
        report.put("tabu", Map.of("durationMs", result.tabuMs(), "moves", result.tabuMoves(),
                "score", result.finalScore().toMap()));
        run.setMethod(SolverMethod.BACKTRACKING_TABU);
        run.setParams(jsonMapper.writeValueAsString(report));
        run.setFinishedAt(Instant.now());
        run.setTotalPenalty(BigDecimal.valueOf(result.finalScore().total()));
        run.setStatus(SolverStatus.FINISHED);
        entityManager.flush();
        return runService.get(run.getId());
    }

    // NEW: сохраняем в варианте сверку часов на момент расчёта.
    private record HoursKey(String discipline, String lessonType) {}

    private static List<Map<String, Object>> auditHours(Map<Integer, Lesson> byId, Problem problem,
                                                        HybridSolver.Result result) {
        Map<HoursKey, long[]> totals = new LinkedHashMap<>();
        for (Task task : problem.tasks()) {
            Workload load = byId.get(task.lessonId()).getWorkload();
            HoursKey key = new HoursKey(load.getDiscipline().getName(), load.getLessonType().getName());
            long[] hours = totals.computeIfAbsent(key, ignored -> new long[2]);
            hours[0] += load.getHoursPerLesson();
            if (result.schedule().isPlaced(task.index())) hours[1] += load.getHoursPerLesson();
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        totals.forEach((key, hours) -> rows.add(Map.of(
                "discipline", key.discipline(), "lessonType", key.lessonType(),
                "planned", hours[0], "placed", hours[1])));
        return rows;
    }

    private int[][] overlappingPeriods(Problem problem) {
        Map<Integer, TimeSlot> byId = slots.findAll().stream()
                .collect(Collectors.toMap(TimeSlot::getId, Function.identity()));
        Map<Integer, List<StudyPeriod>> byDay = new HashMap<>();
        for (StudyPeriod period : problem.periods()) {
            byDay.computeIfAbsent(period.day(), key -> new ArrayList<>()).add(period);
        }
        int[][] overlaps = new int[problem.periodCount()][];
        for (StudyPeriod period : problem.periods()) {
            TimeSlot slot = byId.get(period.slotId());
            overlaps[period.index()] = byDay.get(period.day()).stream()
                    .filter(other -> other.index() != period.index())
                    .filter(other -> {
                        TimeSlot candidate = byId.get(other.slotId());
                        return slot.getStartTime().isBefore(candidate.getEndTime())
                                && candidate.getStartTime().isBefore(slot.getEndTime());
                    })
                    .mapToInt(StudyPeriod::index).toArray();
        }
        return overlaps;
    }

    private SolverRun lockRun(Integer id) {
        SolverRun run = entityManager.find(SolverRun.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (run == null) throw NotFoundException.of("Запуск расчёта", id);
        return run;
    }

    private SolverRun createRun(SolverRun source) {
        SolverRun run = new SolverRun();
        run.setMethod(SolverMethod.BACKTRACKING_TABU);
        run.setBaseRun(source);
        return runs.saveAndFlush(run);
    }

    private static Lesson createTask(SolverRun run, Workload load, int seq) {
        Lesson lesson = new Lesson();
        lesson.setSolverRun(run);
        lesson.setWorkload(load);
        lesson.setSeqNumber(seq);
        lesson.setUnplacedReason("Ожидает расчёта");
        return lesson;
    }
}
