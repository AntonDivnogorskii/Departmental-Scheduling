package com.andi.SchedulePlanning.solver.model;

import java.time.LocalDate;

/**
 * Один период расписания: учебная дата + слот (пара) того же дня недели.
 * Все периоды семестра пронумерованы подряд по возрастанию даты и времени начала.
 *
 * @param index   номер периода (его позиция в Problem.periods)
 * @param day     номер учебного дня (подряд, учитываются только дни, где есть пары)
 * @param week    номер недели (подряд, учитываются только недели с учебными днями)
 * @param pair    номер пары в дне (1, 2, ...): по нему считаются «окна»
 * @param daytime true: пара начинается до 18:00 (очная форма), false: вечерняя (заочная)
 */
public record StudyPeriod(int index, LocalDate date, int slotId, int day, int week, int pair, boolean daytime) {

    public long epochDay() {
        return date.toEpochDay();
    }
}