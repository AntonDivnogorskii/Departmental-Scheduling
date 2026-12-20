package com.andi.SchedulePlanning.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record LessonMoveRequest(
        @NotNull(message = "Укажите дату")
        LocalDate lessonDate,

        @NotNull(message = "Укажите пару (слот)")
        Integer timeSlotId,

        @NotNull(message = "Укажите аудиторию")
        Integer roomId) {
}