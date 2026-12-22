package com.andi.SchedulePlanning.solver.constraint;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Итоговый штраф расписания с разбивкой по видам (уже умноженный на веса).
 * Чем меньше total, тем лучше расписание.
 */
public record ScoreBreakdown(
        long groupWindows,
        long teacherWindows,
        long groupDayLoad,
        long equipment,
        long evenness,
        long shift,
        long unplaced,
        int unplacedCount,
        long total) {

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("groupWindows", groupWindows);
        map.put("teacherWindows", teacherWindows);
        map.put("groupDayLoad", groupDayLoad);
        map.put("equipment", equipment);
        map.put("evenness", evenness);
        map.put("shift", shift);
        map.put("unplaced", unplaced);
        map.put("unplacedCount", unplacedCount);
        map.put("total", total);
        return map;
    }
}