package com.andi.SchedulePlanning.solver.model;

/**
 * Одно занятие, которое нужно поставить в расписание (строка таблицы lesson).
 * Допустимые периоды и аудитории посчитаны один раз при загрузке: всё, что не зависит
 * от других занятий (недоступность преподавателя, форма обучения, вместимость, тип, оборудование).
 *
 * @param index            номер занятия (позиция в Problem.tasks)
 * @param lessonId         идентификатор занятия в БД
 * @param workload         номер нагрузки (занятия одной нагрузки взаимозаменяемы)
 * @param seq              порядковый номер занятия внутри нагрузки (1..n)
 * @param teacher          номер преподавателя
 * @param groups           номера групп (для потока их несколько)
 * @param students         суммарная численность групп
 * @param requiredRoomType идентификатор требуемого типа аудитории или -1 (подойдёт любой)
 * @param fixed            зафиксировано: алгоритмы такое занятие не двигают
 * @param initialPeriod    период, в котором занятие стоит в БД, или -1
 * @param initialRoom      аудитория, в которой занятие стоит в БД, или -1
 * @param originalEpochDay дата первого размещения (для штрафа за смещение) или NO_ORIGINAL
 * @param idealWeek        неделя, на которую занятие «хочется» поставить для равномерности
 * @param periods          допустимые периоды (по возрастанию)
 * @param rooms            допустимые аудитории (по возрастанию номера)
 * @param periodAllowed    то же, что periods, в виде таблицы для проверки за O(1)
 * @param roomAllowed      то же, что rooms
 * @param roomSoftMiss     по номеру аудитории: сколько желательных требований к стационарному
 *                         оборудованию в ней не выполнено
 * @param blockReason      почему занятие нельзя поставить вообще (null, если можно)
 */
public record Task(
        int index,
        int lessonId,
        int workload,
        int seq,
        int teacher,
        int[] groups,
        int students,
        int requiredRoomType,
        Need[] needs,
        boolean fixed,
        int initialPeriod,
        int initialRoom,
        long originalEpochDay,
        int idealWeek,
        int[] periods,
        int[] rooms,
        boolean[] periodAllowed,
        boolean[] roomAllowed,
        int[] roomSoftMiss,
        String blockReason) {

    public static final long NO_ORIGINAL = Long.MIN_VALUE;

    public boolean hasOriginal() {
        return originalEpochDay != NO_ORIGINAL;
    }
}