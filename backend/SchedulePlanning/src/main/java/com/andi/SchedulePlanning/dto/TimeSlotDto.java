package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.TimeSlot;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalTime;

/** Слот-шаблон. Правило «конец позже начала» проверяет TimeSlotService. */
public record TimeSlotDto(
        Integer id,

        @NotNull(message = "Укажите день недели")
        @Min(value = 1, message = "День недели: от 1 (пн) до 6 (сб)")
        @Max(value = 6, message = "День недели: от 1 (пн) до 6 (сб)")
        Integer dayOfWeek,

        @NotNull(message = "Укажите номер пары")
        @Positive(message = "Номер пары должен быть больше нуля")
        Integer pairNumber,

        @NotNull(message = "Укажите время начала")
        LocalTime startTime,

        @NotNull(message = "Укажите время окончания")
        LocalTime endTime) {

    public static TimeSlotDto from(TimeSlot s) {
        return new TimeSlotDto(s.getId(), s.getDayOfWeek(), s.getPairNumber(), s.getStartTime(), s.getEndTime());
    }
}