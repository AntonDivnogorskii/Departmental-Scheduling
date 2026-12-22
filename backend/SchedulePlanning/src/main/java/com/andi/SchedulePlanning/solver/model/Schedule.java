package com.andi.SchedulePlanning.solver.model;

import java.util.Arrays;

/**
 * Решение: для каждого занятия период и аудитория (или «не размещено»).
 * Вместе с размещением поддерживаются индексы занятости, поэтому проверка и оценка
 * постановки занятия занимают время, не зависящее от размера расписания.
 * Объект не потокобезопасен: у каждого потока своя копия (copy()).
 */
public final class Schedule {

    private final Problem problem;
    private final int periodCount;
    private final int dayCount;
    private final int equipmentCount;

    private final int[] period;
    private final int[] room;

    /** Сколько занятий у преподавателя / группы / в аудитории в данный период: [объект * периодов + период]. */
    private final int[] teacherBusy;
    private final int[] groupBusy;
    private final int[] roomBusy;

    /** Занятые пары в дне (бит = номер пары): [объект * дней + день]. */
    private final int[] teacherMask;
    private final int[] groupMask;

    /** Расход переносного оборудования в период: все требования и только обязательные. [период * оборудования + оборудование]. */
    private final int[] portableAll;
    private final int[] portableRequired;

    private int placedCount;

    public Schedule(Problem problem) {
        this.problem = problem;
        this.periodCount = problem.periodCount();
        this.dayCount = problem.dayCount();
        this.equipmentCount = problem.equipmentCount();

        this.period = new int[problem.taskCount()];
        this.room = new int[problem.taskCount()];
        Arrays.fill(period, -1);
        Arrays.fill(room, -1);

        this.teacherBusy = new int[problem.teacherCount() * periodCount];
        this.groupBusy = new int[problem.groupCount() * periodCount];
        this.roomBusy = new int[problem.roomCount() * periodCount];
        this.teacherMask = new int[problem.teacherCount() * dayCount];
        this.groupMask = new int[problem.groupCount() * dayCount];
        this.portableAll = new int[periodCount * equipmentCount];
        this.portableRequired = new int[periodCount * equipmentCount];
    }

    private Schedule(Schedule other) {
        this.problem = other.problem;
        this.periodCount = other.periodCount;
        this.dayCount = other.dayCount;
        this.equipmentCount = other.equipmentCount;
        this.period = other.period.clone();
        this.room = other.room.clone();
        this.teacherBusy = other.teacherBusy.clone();
        this.groupBusy = other.groupBusy.clone();
        this.roomBusy = other.roomBusy.clone();
        this.teacherMask = other.teacherMask.clone();
        this.groupMask = other.groupMask.clone();
        this.portableAll = other.portableAll.clone();
        this.portableRequired = other.portableRequired.clone();
        this.placedCount = other.placedCount;
    }

    public Schedule copy() {
        return new Schedule(this);
    }

    public Problem problem() {
        return problem;
    }

    // ---------- размещение ----------

    public boolean isPlaced(int task) {
        return period[task] >= 0;
    }

    public int period(int task) {
        return period[task];
    }

    public int room(int task) {
        return room[task];
    }

    public int placedCount() {
        return placedCount;
    }

    public int unplacedCount() {
        return period.length - placedCount;
    }

    /** Ставит занятие без проверок: допустимость проверяет вызывающий (см. Feasibility.canPlace). */
    public void place(int taskIndex, int p, int r) {
        if (period[taskIndex] >= 0) {
            throw new IllegalStateException("Занятие " + taskIndex + " уже размещено");
        }
        Task task = problem.tasks()[taskIndex];
        StudyPeriod pe = problem.periods()[p];
        int bit = 1 << pe.pair();

        period[taskIndex] = p;
        room[taskIndex] = r;

        if (teacherBusy[task.teacher() * periodCount + p]++ == 0) {
            teacherMask[task.teacher() * dayCount + pe.day()] |= bit;
        }
        for (int g : task.groups()) {
            if (groupBusy[g * periodCount + p]++ == 0) {
                groupMask[g * dayCount + pe.day()] |= bit;
            }
        }
        roomBusy[r * periodCount + p]++;
        for (Need need : task.needs()) {
            if (problem.equipmentPortable()[need.equipment()]) {
                portableAll[p * equipmentCount + need.equipment()] += need.quantity();
                if (need.required()) {
                    portableRequired[p * equipmentCount + need.equipment()] += need.quantity();
                }
            }
        }
        placedCount++;
    }

    /** Снимает занятие с расписания. Для неразмещённого занятия ничего не делает. */
    public void unplace(int taskIndex) {
        int p = period[taskIndex];
        if (p < 0) {
            return;
        }
        int r = room[taskIndex];
        Task task = problem.tasks()[taskIndex];
        StudyPeriod pe = problem.periods()[p];
        int bit = 1 << pe.pair();

        if (--teacherBusy[task.teacher() * periodCount + p] == 0) {
            teacherMask[task.teacher() * dayCount + pe.day()] &= ~bit;
        }
        for (int g : task.groups()) {
            if (--groupBusy[g * periodCount + p] == 0) {
                groupMask[g * dayCount + pe.day()] &= ~bit;
            }
        }
        roomBusy[r * periodCount + p]--;
        for (Need need : task.needs()) {
            if (problem.equipmentPortable()[need.equipment()]) {
                portableAll[p * equipmentCount + need.equipment()] -= need.quantity();
                if (need.required()) {
                    portableRequired[p * equipmentCount + need.equipment()] -= need.quantity();
                }
            }
        }
        period[taskIndex] = -1;
        room[taskIndex] = -1;
        placedCount--;
    }

    // ---------- индексы занятости (только чтение) ----------

    public int teacherBusy(int teacher, int p) {
        return teacherBusy[teacher * periodCount + p];
    }

    public int groupBusy(int group, int p) {
        return groupBusy[group * periodCount + p];
    }

    public int roomBusy(int roomIndex, int p) {
        return roomBusy[roomIndex * periodCount + p];
    }

    public int teacherMask(int teacher, int day) {
        return teacherMask[teacher * dayCount + day];
    }

    public int groupMask(int group, int day) {
        return groupMask[group * dayCount + day];
    }

    public int portableAll(int p, int equipment) {
        return portableAll[p * equipmentCount + equipment];
    }

    public int portableRequired(int p, int equipment) {
        return portableRequired[p * equipmentCount + equipment];
    }
}