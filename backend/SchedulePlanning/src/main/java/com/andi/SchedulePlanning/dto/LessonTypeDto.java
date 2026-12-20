package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.LessonType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LessonTypeDto(
        Integer id,

        @NotBlank(message = "Название вида занятий не может быть пустым")
        @Size(max = 255, message = "Название вида занятий не длиннее 255 символов")
        String name) {

    public static LessonTypeDto from(LessonType t) {
        return new LessonTypeDto(t.getId(), t.getName());
    }
}