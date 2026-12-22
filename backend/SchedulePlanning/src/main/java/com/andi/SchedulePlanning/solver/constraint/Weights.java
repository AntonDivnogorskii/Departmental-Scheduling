package com.andi.SchedulePlanning.solver.constraint;

import java.util.Map;

/**
 * Веса мягких ограничений (штрафные баллы за единицу нарушения).
 * Читаются из params запуска: {"weights": {"groupWindow": 10, ...}}; не указанные берутся по умолчанию.
 *
 * @param groupWindow      за одно «окно» (свободную пару между занятиями) у группы
 * @param teacherWindow    за одно «окно» у преподавателя
 * @param groupDayLoad     за каждое занятие группы сверх maxLessonsPerDay в день
 * @param maxLessonsPerDay сколько занятий в день у группы считается нормой
 * @param stationaryMiss   за каждое невыполненное желательное требование к оборудованию аудитории
 * @param portableOverload за каждую единицу переносного оборудования, которой не хватает в пару
 * @param evenness         за каждую неделю отклонения занятия от «идеальной» недели
 * @param shift            за единицу смещения от первоначальной даты (при оперативном пересчёте)
 * @param unplaced         за каждое неразмещённое занятие
 */
public record Weights(
        int groupWindow,
        int teacherWindow,
        int groupDayLoad,
        int maxLessonsPerDay,
        int stationaryMiss,
        int portableOverload,
        int evenness,
        int shift,
        int unplaced) {

    public static Weights defaults() {
        return new Weights(10, 5, 15, 4, 8, 8, 3, 20, 10_000);
    }

    public static Weights from(Map<String, Object> params) {
        Weights d = defaults();
        if (params == null || !(params.get("weights") instanceof Map<?, ?> map)) {
            return d;
        }
        return new Weights(
                intValue(map, "groupWindow", d.groupWindow),
                intValue(map, "teacherWindow", d.teacherWindow),
                intValue(map, "groupDayLoad", d.groupDayLoad),
                intValue(map, "maxLessonsPerDay", d.maxLessonsPerDay),
                intValue(map, "stationaryMiss", d.stationaryMiss),
                intValue(map, "portableOverload", d.portableOverload),
                intValue(map, "evenness", d.evenness),
                intValue(map, "shift", d.shift),
                intValue(map, "unplaced", d.unplaced));
    }

    private static int intValue(Map<?, ?> map, String key, int defaultValue) {
        return map.get(key) instanceof Number number ? number.intValue() : defaultValue;
    }
}