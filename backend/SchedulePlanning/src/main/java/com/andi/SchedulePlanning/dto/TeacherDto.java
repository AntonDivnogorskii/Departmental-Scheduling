package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.Teacher;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TeacherDto(
        Integer id,

        @NotBlank(message = "ФИО не может быть пустым")
        @Size(max = 255, message = "ФИО не длиннее 255 символов")
        String fullName) {

    public static TeacherDto from(Teacher t) {
        return new TeacherDto(t.getId(), t.getFullName());
    }
}