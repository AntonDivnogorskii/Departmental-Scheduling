package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.CalendarDay;
import com.andi.SchedulePlanning.entity.enums.NonStudyReason;
import com.andi.SchedulePlanning.entity.enums.PeriodType;
import com.andi.SchedulePlanning.entity.enums.WeekType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Правила, которые проверяет CalendarService (они же заданы CHECK-ограничениями в БД):
 * studyDay = true: nonStudyReason пусто; studyDay = false: nonStudyReason обязательно;
 * worksAsDay (рабочая суббота) допустимо только для учебного дня.
 * periodType не указан: по умолчанию SEMESTER.
 */
public record CalendarDayDto(
        @NotNull(message = "Укажите дату")
        LocalDate date,

        boolean studyDay,

        NonStudyReason nonStudyReason,

        @NotNull(message = "Укажите чётность недели")
        WeekType weekType,

        PeriodType periodType,

        @Min(value = 1, message = "worksAsDay: от 1 (пн) до 5 (пт)")
        @Max(value = 5, message = "worksAsDay: от 1 (пн) до 5 (пт)")
        Integer worksAsDay,

        String note) {

    public static CalendarDayDto from(CalendarDay d) {
        return new CalendarDayDto(d.getDate(), d.isStudyDay(), d.getNonStudyReason(),
                d.getWeekType(), d.getPeriodType(), d.getWorksAsDay(), d.getNote());
    }
}