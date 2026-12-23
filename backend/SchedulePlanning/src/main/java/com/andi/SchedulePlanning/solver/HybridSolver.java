package com.andi.SchedulePlanning.solver;

import com.andi.SchedulePlanning.solver.constraint.Feasibility;
import com.andi.SchedulePlanning.solver.constraint.Penalty;
import com.andi.SchedulePlanning.solver.constraint.ScoreBreakdown;
import com.andi.SchedulePlanning.solver.constraint.Weights;
import com.andi.SchedulePlanning.solver.model.Need;
import com.andi.SchedulePlanning.solver.model.Problem;
import com.andi.SchedulePlanning.solver.model.Schedule;
import com.andi.SchedulePlanning.solver.model.Task;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;

/** NEW: параллельное построение расписания и локальная оптимизация. */
public final class HybridSolver {
    private static final int STARTS = 4;
    private static final int NODE_LIMIT = 12_000;
    private static final int TABU_ITERATIONS = 80;
    private static final int TABU_TENURE = 7;

    public record Result(Schedule schedule, ScoreBreakdown initialScore, ScoreBreakdown finalScore,
                         long backtrackingMs, long tabuMs, int starts, int nodes, int tabuMoves) {}

    private record Position(int period, int room) {}
    private record Assignment(int task, Position position) {}
    private record SearchResult(Schedule schedule, int nodes) {}
    private record RankedPosition(Position position, long cost) {}
    private record Move(Assignment first, Assignment second, int placed, long score) {}
    private record Optimized(Schedule schedule, int moves) {}

    private static final Position SKIP = new Position(-1, -1);

    private final Problem problem;
    private final Feasibility feasibility;
    private final Penalty penalty;
    private final int[][] overlappingPeriods;

    public HybridSolver(Problem problem, Weights weights, int[][] overlappingPeriods) {
        this.problem = problem;
        this.feasibility = new Feasibility(problem);
        this.penalty = new Penalty(problem, weights);
        this.overlappingPeriods = overlappingPeriods;
    }

    public Result solve() {
        Schedule fixed = new Schedule(problem);
        for (Task task : problem.tasks()) {
            if (!task.fixed()) continue;
            Position position = new Position(task.initialPeriod(), task.initialRoom());
            if (!canPlace(fixed, task.index(), position)) {
                throw new IllegalArgumentException("Проверьте зафиксированное занятие №" + task.lessonId());
            }
            place(fixed, task.index(), position);
        }

        List<List<Position>> domains = new ArrayList<>();
        for (Task task : problem.tasks()) {
            List<Position> positions = new ArrayList<>();
            if (!task.fixed()) {
                for (int period : task.periods()) {
                    for (int room : task.rooms()) {
                        Position position = new Position(period, room);
                        if (canPlace(fixed, task.index(), position)) positions.add(position);
                    }
                }
            }
            domains.add(List.copyOf(positions));
        }

        List<Callable<SearchResult>> searches = new ArrayList<>();
        for (int start = 0; start < STARTS; start++) {
            int seed = start;
            searches.add(() -> backtrack(fixed.copy(), domains, seed));
        }

        long started = System.nanoTime();
        SearchResult initial = null;
        int nodes = 0;
        try (var pool = Executors.newFixedThreadPool(Math.min(STARTS, Runtime.getRuntime().availableProcessors()))) {
            for (var future : pool.invokeAll(searches)) {
                SearchResult result = future.get();
                nodes += result.nodes();
                Schedule candidate = result.schedule();
                if (initial == null || better(candidate.placedCount(), penalty.evaluate(candidate).total(),
                        initial.schedule().placedCount(), penalty.evaluate(initial.schedule()).total())) {
                    initial = result;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Расчёт прерван", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Ошибка поиска с возвратом", e.getCause());
        }

        Schedule initialSchedule = initial.schedule();
        long backtrackingMs = elapsedMs(started);
        started = System.nanoTime();
        Optimized optimized = tabu(initialSchedule, domains);
        return new Result(optimized.schedule(), penalty.evaluate(initialSchedule), penalty.evaluate(optimized.schedule()),
                backtrackingMs, elapsedMs(started), STARTS, nodes, optimized.moves());
    }

    private SearchResult backtrack(Schedule current, List<List<Position>> domains, int seed) {
        Random random = new Random(433L + seed);
        List<Integer> order = new ArrayList<>();
        for (Task task : problem.tasks()) {
            if (!task.fixed() && !domains.get(task.index()).isEmpty()) order.add(task.index());
        }
        Collections.shuffle(order, random);
        order.sort(Comparator.comparingInt(task -> domains.get(task).size()));

        // Каждый уровень перебирает допустимые назначения и ветвь «пропустить занятие».
        List<Iterator<Position>> frames = new ArrayList<>();
        Schedule best = current.copy();
        long cutoff = System.nanoTime() + Duration.ofSeconds(2).toNanos();
        int maximum = current.placedCount() + order.size();
        int depth = 0;
        int nodes = 0;
        while (depth >= 0 && nodes < NODE_LIMIT && System.nanoTime() < cutoff) {
            if (Thread.currentThread().isInterrupted() || best.placedCount() == maximum) break;
            if (depth == order.size()) {
                depth--;
                continue;
            }
            int task = order.get(depth);
            if (frames.size() == depth) {
                if (current.placedCount() + order.size() - depth <= best.placedCount()) {
                    depth--;
                    continue;
                }
                List<RankedPosition> ranked = new ArrayList<>();
                for (Position position : domains.get(task)) {
                    if (canPlace(current, task, position)) {
                        long cost = penalty.placementCost(current, task, position.period(), position.room());
                        ranked.add(new RankedPosition(position, cost + (seed == 0 ? 0 : random.nextInt(8))));
                    }
                }
                ranked.sort(Comparator.comparingLong(RankedPosition::cost));
                List<Position> choices = new ArrayList<>(ranked.stream().map(RankedPosition::position).toList());
                choices.add(SKIP);
                frames.add(choices.iterator());
            }

            // При возврате текущий уровень заново пробует следующее назначение.
            current.unplace(task);
            Iterator<Position> frame = frames.get(depth);
            if (!frame.hasNext()) {
                frames.remove(depth);
                depth--;
                continue;
            }
            Position choice = frame.next();
            if (choice != SKIP) place(current, task, choice);
            nodes++;
            if (current.placedCount() > best.placedCount()) best = current.copy();
            depth++;
        }
        return new SearchResult(best, nodes);
    }

    private Optimized tabu(Schedule initial, List<List<Position>> domains) {
        Schedule current = initial.copy();
        Schedule best = initial.copy();
        long currentScore = penalty.evaluate(current).total();
        long bestScore = currentScore;
        Map<Assignment, Integer> tabuUntil = new HashMap<>();
        long cutoff = System.nanoTime() + Duration.ofSeconds(4).toNanos();
        int moves = 0;
        for (int iteration = 0; iteration < TABU_ITERATIONS && System.nanoTime() < cutoff; iteration++) {
            if (Thread.currentThread().isInterrupted()) break;
            Move selected = null;
            for (Task task : problem.tasks()) {
                if (System.nanoTime() >= cutoff) break;
                int a = task.index();
                if (task.fixed() || domains.get(a).isEmpty()) continue;
                Position oldA = position(current, a);
                long withoutA = remove(current, a, oldA);
                for (Position destination : domains.get(a)) {
                    if (destination.equals(oldA) || !canPlace(current, a, destination)) continue;
                    Assignment first = new Assignment(a, destination);
                    long score = currentScore + withoutA + addition(current, first);
                    selected = choose(selected, first, null, current.placedCount() + 1, score,
                            tabuUntil, iteration, best.placedCount(), bestScore);
                }
                for (int b = oldA == SKIP ? 0 : a + 1; b < problem.taskCount(); b++) {
                    if (System.nanoTime() >= cutoff) break;
                    if (problem.tasks()[b].fixed() || !current.isPlaced(b)) continue;
                    Position oldB = position(current, b);
                    long withoutB = remove(current, b, oldB);
                    if (canPlace(current, a, oldB)) {
                        Assignment first = new Assignment(a, oldB);
                        long score = currentScore + withoutA + withoutB + addition(current, first);
                        place(current, a, oldB);
                        if (oldA == SKIP || canPlace(current, b, oldA)) {
                            Assignment second = new Assignment(b, oldA);
                            selected = choose(selected, first, second, current.placedCount() + (oldA == SKIP ? 0 : 1),
                                    score + addition(current, second), tabuUntil, iteration, best.placedCount(), bestScore);
                        }
                        current.unplace(a);
                    }
                    place(current, b, oldB);
                }
                if (oldA != SKIP) place(current, a, oldA);
            }

            if (selected == null) break;
            apply(current, selected, tabuUntil, iteration);
            currentScore = selected.score();
            moves++;
            if (better(current.placedCount(), currentScore, best.placedCount(), bestScore)) {
                best = current.copy();
                bestScore = currentScore;
            }
            int step = iteration;
            tabuUntil.values().removeIf(until -> until <= step);
        }
        return new Optimized(best, moves);
    }

    private static Move choose(Move selected, Assignment first, Assignment second, int placed, long score,
                               Map<Assignment, Integer> tabu, int iteration, int bestPlaced, long bestScore) {
        boolean forbidden = tabu.getOrDefault(first, -1) > iteration
                || (second != null && tabu.getOrDefault(second, -1) > iteration);
        if (forbidden && !better(placed, score, bestPlaced, bestScore)) return selected;
        return selected == null || better(placed, score, selected.placed(), selected.score())
                ? new Move(first, second, placed, score) : selected;
    }

    private void apply(Schedule schedule, Move move, Map<Assignment, Integer> tabuUntil, int iteration) {
        List<Assignment> assignments = move.second() == null
                ? List.of(move.first()) : List.of(move.first(), move.second());
        for (Assignment assignment : assignments) {
            int task = assignment.task();
            tabuUntil.put(new Assignment(task, position(schedule, task)), iteration + TABU_TENURE + 1);
            schedule.unplace(task);
        }
        for (Assignment assignment : assignments) {
            if (assignment.position() != SKIP) place(schedule, assignment.task(), assignment.position());
        }
    }

    private long remove(Schedule schedule, int task, Position position) {
        if (position == SKIP) return 0;
        schedule.unplace(task);
        return -addition(schedule, new Assignment(task, position));
    }

    private long addition(Schedule schedule, Assignment assignment) {
        Position p = assignment.position();
        return p == SKIP ? 0 : penalty.placementCost(schedule, assignment.task(), p.period(), p.room())
                - penalty.weights().unplaced();
    }

    private static Position position(Schedule schedule, int task) {
        return schedule.isPlaced(task) ? new Position(schedule.period(task), schedule.room(task)) : SKIP;
    }

    private boolean canPlace(Schedule schedule, int index, Position position) {
        int p = position.period();
        int room = position.room();
        if (p < 0 || room < 0 || !feasibility.canPlace(schedule, index, p, room)) return false;

        Task task = problem.tasks()[index];
        for (int other : overlappingPeriods[p]) {
            if (schedule.teacherBusy(task.teacher(), other) != 0 || schedule.roomBusy(room, other) != 0) return false;
            for (int group : task.groups()) {
                if (schedule.groupBusy(group, other) != 0) return false;
            }
        }
        for (Need need : task.needs()) {
            if (!need.required() || !problem.equipmentPortable()[need.equipment()]) continue;
            int used = schedule.portableRequired(p, need.equipment()) + need.quantity();
            for (int other : overlappingPeriods[p]) used += schedule.portableRequired(other, need.equipment());
            if (used > problem.portableTotal()[need.equipment()]) return false;
        }
        return true;
    }

    private static void place(Schedule schedule, int task, Position position) {
        schedule.place(task, position.period(), position.room());
    }

    private static boolean better(int placed, long score, int otherPlaced, long otherScore) {
        return placed > otherPlaced || (placed == otherPlaced && score < otherScore);
    }

    private static long elapsedMs(long started) {
        return Duration.ofNanos(System.nanoTime() - started).toMillis();
    }
}
