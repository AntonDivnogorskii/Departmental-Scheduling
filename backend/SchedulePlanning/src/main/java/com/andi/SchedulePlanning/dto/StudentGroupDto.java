package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.StudentGroup;
import com.andi.SchedulePlanning.entity.enums.StudyForm;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record StudentGroupDto(
        Integer id,

        @NotBlank(message = "Название группы не может быть пустым")
        @Size(max = 100, message = "Название группы не длиннее 100 символов")
        String name,

        @NotNull(message = "Укажите численность группы")
        @Positive(message = "Численность группы должна быть больше нуля")
        Integer size,

        @NotNull(message = "Укажите форму обучения")
        StudyForm studyForm) {

    public static StudentGroupDto from(StudentGroup g) {
        return new StudentGroupDto(g.getId(), g.getName(), g.getSize(), g.getStudyForm());
    }
}