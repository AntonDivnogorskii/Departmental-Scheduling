package com.andi.SchedulePlanning.solver.constraint;

import com.andi.SchedulePlanning.solver.model.Need;
import com.andi.SchedulePlanning.solver.model.Problem;
import com.andi.SchedulePlanning.solver.model.Schedule;
import com.andi.SchedulePlanning.solver.model.StudyPeriod;
import com.andi.SchedulePlanning.solver.model.Task;

/**
 * Целевая функция: суммарный штраф за нарушение мягких ограничений (чем меньше, тем лучше).
 * Общая для всех методов, поэтому результаты алгоритмов можно честно сравнивать.
 *
 * <p>Два способа подсчёта дают одинаковый результат:
 * <ul>
 *   <li>placementCost: сколько штрафа добавит постановка одного занятия (быстро, по индексам);</li>
 *   <li>evaluate: полный пересчёт расписания с нуля (для итога и проверки).</li>
 * </ul>
 */
public final class Penalty {

    private final Problem problem;
    private final Weights weights;

    public Penalty(Problem problem, Weights weights) {
        this.problem = problem;
        this.weights = weights;
    }

    public Weights weights() {
        return weights;
    }

    /** Штраф за все неразмещённые занятия расписания. */
    public long unplacedPenalty(Schedule s) {
        return (long) weights.unplaced() * s.unplacedCount();
    }

    /**
     * Насколько вырастет штраф за мягкие ограничения, если сейчас не размещённое занятие поставить
     * в период p и аудиторию r (штраф за неразмещённость сюда не входит). Для переноса занятия
     * его сначала снимают, и разность cost(новое место) - cost(старое место) даёт изменение штрафа.
     */
    public long placementCost(Schedule s, int taskIndex, int p, int r) {
        Task task = problem.tasks()[taskIndex];
        StudyPeriod period = problem.periods()[p];
        int bit = 1 << period.pair();
        long cost = 0;

        int teacherMask = s.teacherMask(task.teacher(), period.day());
        cost += (long) weights.teacherWindow() * (gaps(teacherMask | bit) - gaps(teacherMask));

        for (int g : task.groups()) {
            int groupMask = s.groupMask(g, period.day());
            cost += (long) weights.groupWindow() * (gaps(groupMask | bit) - gaps(groupMask));
            if (Integer.bitCount(groupMask) >= weights.maxLessonsPerDay()) {
                cost += weights.groupDayLoad();
            }
        }

        cost += (long) weights.stationaryMiss() * task.roomSoftMiss()[r];
        for (Need need : task.needs()) {
            if (problem.equipmentPortable()[need.equipment()]) {
                int total = problem.portableTotal()[need.equipment()];
                int used = s.portableAll(p, need.equipment());
                cost += (long) weights.portableOverload()
                        * (Math.max(0, used + need.quantity() - total) - Math.max(0, used - total));
            }
        }

        cost += (long) weights.evenness() * Math.abs(period.week() - task.idealWeek());
        if (task.hasOriginal()) {
            cost += (long) weights.shift() * shiftUnits(period.epochDay() - task.originalEpochDay());
        }
        return cost;
    }

    /** Полный пересчёт штрафа расписания с нуля. */
    public ScoreBreakdown evaluate(Schedule s) {
        int days = problem.dayCount();
        int periods = problem.periodCount();
        int equipments = problem.equipmentCount();
        int[] teacherMask = new int[problem.teacherCount() * days];
        int[] groupMask = new int[problem.groupCount() * days];
        int[] portableAll = new int[periods * equipments];

        long stationaryMiss = 0;
        long evennessUnits = 0;
        long shiftUnits = 0;
        int unplaced = 0;

        for (Task task : problem.tasks()) {
            if (!s.isPlaced(task.index())) {
                unplaced++;
                continue;
            }
            int p = s.period(task.index());
            int r = s.room(task.index());
            StudyPeriod period = problem.periods()[p];
            int bit = 1 << period.pair();

            teacherMask[task.teacher() * days + period.day()] |= bit;
            for (int g : task.groups()) {
                groupMask[g * days + period.day()] |= bit;
            }
            stationaryMiss += task.roomSoftMiss()[r];
            for (Need need : task.needs()) {
                if (problem.equipmentPortable()[need.equipment()]) {
                    portableAll[p * equipments + need.equipment()] += need.quantity();
                }
            }
            evennessUnits += Math.abs(period.week() - task.idealWeek());
            if (task.hasOriginal()) {
                shiftUnits += shiftUnits(period.epochDay() - task.originalEpochDay());
            }
        }

        long teacherWindows = 0;
        for (int mask : teacherMask) {
            teacherWindows += gaps(mask);
        }
        long groupWindows = 0;
        long overload = 0;
        for (int mask : groupMask) {
            groupWindows += gaps(mask);
            overload += Math.max(0, Integer.bitCount(mask) - weights.maxLessonsPerDay());
        }
        long portableOver = 0;
        for (int p = 0; p < periods; p++) {
            for (int e = 0; e < equipments; e++) {
                portableOver += Math.max(0, portableAll[p * equipments + e] - problem.portableTotal()[e]);
            }
        }

        long wGroupWindows = weights.groupWindow() * groupWindows;
        long wTeacherWindows = weights.teacherWindow() * teacherWindows;
        long wGroupDayLoad = weights.groupDayLoad() * overload;
        long wEquipment = weights.stationaryMiss() * stationaryMiss + weights.portableOverload() * portableOver;
        long wEvenness = weights.evenness() * evennessUnits;
        long wShift = weights.shift() * shiftUnits;
        long wUnplaced = (long) weights.unplaced() * unplaced;
        long total = wGroupWindows + wTeacherWindows + wGroupDayLoad + wEquipment + wEvenness + wShift + wUnplaced;
        return new ScoreBreakdown(wGroupWindows, wTeacherWindows, wGroupDayLoad, wEquipment, wEvenness,
                wShift, wUnplaced, unplaced, total);
    }

    /** «Окна»: свободные пары между первой и последней занятой парой дня. */
    private static int gaps(int mask) {
        if (mask == 0) {
            return 0;
        }
        int low = Integer.numberOfTrailingZeros(mask);
        int high = 31 - Integer.numberOfLeadingZeros(mask);
        return (high - low + 1) - Integer.bitCount(mask);
    }

    /** Смещение от первоначальной даты: 0 в тот же день, иначе 1 + число полных недель сдвига. */
    private static long shiftUnits(long diffDays) {
        long days = Math.abs(diffDays);
        return days == 0 ? 0 : 1 + days / 7;
    }
}