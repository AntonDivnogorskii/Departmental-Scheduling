package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.Building;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BuildingDto(
        Integer id,

        @NotBlank(message = "Название корпуса не может быть пустым")
        @Size(max = 255, message = "Название корпуса не длиннее 255 символов")
        String name) {

    public static BuildingDto from(Building b) {
        return new BuildingDto(b.getId(), b.getName());
    }
}