package com.andi.SchedulePlanning.solver.model;

/**
 * Задача планирования в памяти: всё, что нужно алгоритмам, без обращений к БД и без JPA.
 * После построения не меняется, поэтому её безопасно использовать из нескольких потоков.
 *
 * @param dayCount          число учебных дней, в которых есть пары
 * @param weekCount         число учебных недель
 * @param equipmentPortable по номеру оборудования: true, если оно переносное
 * @param portableTotal     по номеру оборудования: сколько штук переносного оборудования у кафедры
 * @param roomBlocked       [аудитория][период]: аудитория недоступна
 * @param workloadTasks     по номеру нагрузки: номера её занятий (по возрастанию seq)
 */
public record Problem(
        StudyPeriod[] periods,
        int dayCount,
        int weekCount,
        RoomInfo[] rooms,
        int teacherCount,
        int groupCount,
        int equipmentCount,
        boolean[] equipmentPortable,
        int[] portableTotal,
        boolean[][] roomBlocked,
        Task[] tasks,
        int[][] workloadTasks) {

    public int periodCount() {
        return periods.length;
    }

    public int roomCount() {
        return rooms.length;
    }

    public int taskCount() {
        return tasks.length;
    }

    public int workloadCount() {
        return workloadTasks.length;
    }
}