package com.andi.SchedulePlanning.solver.constraint;

import com.andi.SchedulePlanning.solver.model.Need;
import com.andi.SchedulePlanning.solver.model.Problem;
import com.andi.SchedulePlanning.solver.model.Schedule;
import com.andi.SchedulePlanning.solver.model.Task;

/**
 * Жёсткие ограничения. Всё, что не зависит от других занятий (допустимые периоды и аудитории
 * занятия), уже учтено в Task; здесь то, что зависит от текущего расписания:
 * преподаватель, группа и аудитория не заняты, переносного оборудования хватает.
 */
public final class Feasibility {

    /** Нарушения жёстких ограничений в готовом расписании (для проверки и оценки недопустимых решений). */
    public record Violations(int domain, int teacherBusy, int groupBusy, int roomBusy, int equipment) {

        public int total() {
            return domain + teacherBusy + groupBusy + roomBusy + equipment;
        }
    }

    private final Problem problem;

    public Feasibility(Problem problem) {
        this.problem = problem;
    }

    /** Можно ли поставить сейчас не размещённое занятие в период p и аудиторию r. */
    public boolean canPlace(Schedule s, int taskIndex, int p, int r) {
        Task task = problem.tasks()[taskIndex];
        if (!task.periodAllowed()[p] || !task.roomAllowed()[r] || problem.roomBlocked()[r][p]) {
            return false;
        }
        if (s.roomBusy(r, p) != 0 || s.teacherBusy(task.teacher(), p) != 0) {
            return false;
        }
        for (int g : task.groups()) {
            if (s.groupBusy(g, p) != 0) {
                return false;
            }
        }
        for (Need need : task.needs()) {
            if (need.required() && problem.equipmentPortable()[need.equipment()]
                    && s.portableRequired(p, need.equipment()) + need.quantity()
                    > problem.portableTotal()[need.equipment()]) {
                return false;
            }
        }
        return true;
    }

    /**
     * Начальное расписание из того, что уже стоит в БД: сначала зафиксированные занятия,
     * затем остальные; занятие остаётся на месте, только если это допустимо.
     * Для нового расчёта с нуля вернёт пустое расписание.
     */
    public Schedule initialSchedule() {
        Schedule schedule = new Schedule(problem);
        for (boolean fixedPass : new boolean[]{true, false}) {
            for (Task task : problem.tasks()) {

                if (task.fixed() == fixedPass && task.initialPeriod() >= 0
                        && canPlace(schedule, task.index(), task.initialPeriod(), task.initialRoom())) {
                    schedule.place(task.index(), task.initialPeriod(), task.initialRoom());
                }
            }
        }
        return schedule;
    }

    /** Подсчёт нарушений с нуля, не опираясь на индексы расписания (годится и для недопустимых решений). */
    public Violations violations(Schedule s) {
        int periods = problem.periodCount();
        int equipments = problem.equipmentCount();
        int[] teacherUse = new int[problem.teacherCount() * periods];
        int[] groupUse = new int[problem.groupCount() * periods];
        int[] roomUse = new int[problem.roomCount() * periods];
        int[] portable = new int[periods * equipments];
        int domain = 0;

        for (Task task : problem.tasks()) {
            if (!s.isPlaced(task.index())) {
                continue;
            }
            int p = s.period(task.index());
            int r = s.room(task.index());
            if (!task.periodAllowed()[p] || !task.roomAllowed()[r] || problem.roomBlocked()[r][p]) {
                domain++;
            }
            teacherUse[task.teacher() * periods + p]++;
            for (int g : task.groups()) {
                groupUse[g * periods + p]++;
            }
            roomUse[r * periods + p]++;
            for (Need need : task.needs()) {
                if (need.required() && problem.equipmentPortable()[need.equipment()]) {
                    portable[p * equipments + need.equipment()] += need.quantity();
                }
            }
        }

        int equipmentOver = 0;
        for (int p = 0; p < periods; p++) {
            for (int e = 0; e < equipments; e++) {
                equipmentOver += Math.max(0, portable[p * equipments + e] - problem.portableTotal()[e]);
            }
        }
        return new Violations(domain, overbooked(teacherUse), overbooked(groupUse), overbooked(roomUse),
                equipmentOver);
    }

    private static int overbooked(int[] use) {
        int sum = 0;
        for (int count : use) {
            sum += Math.max(0, count - 1);
        }
        return sum;
    }
}
