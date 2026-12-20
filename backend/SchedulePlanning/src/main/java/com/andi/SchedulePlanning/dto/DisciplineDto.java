package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.Discipline;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DisciplineDto(
        Integer id,

        @NotBlank(message = "Название дисциплины не может быть пустым")
        @Size(max = 255, message = "Название дисциплины не длиннее 255 символов")
        String name) {

    public static DisciplineDto from(Discipline d) {
        return new DisciplineDto(d.getId(), d.getName());
    }
}
