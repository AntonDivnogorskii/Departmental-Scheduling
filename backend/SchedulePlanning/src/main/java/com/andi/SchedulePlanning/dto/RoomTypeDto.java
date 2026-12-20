package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.RoomType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RoomTypeDto(
        Integer id,

        @NotBlank(message = "Название типа аудитории не может быть пустым")
        @Size(max = 255, message = "Название типа аудитории не длиннее 255 символов")
        String name) {

    public static RoomTypeDto from(RoomType t) {
        return new RoomTypeDto(t.getId(), t.getName());
    }
}