package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.Equipment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * portable = true (переносное): totalQuantity обязательно, это сколько штук всего у кафедры.
 * portable = false (стационарное): totalQuantity не нужно. Это правило проверяет EquipmentService.
 */
public record EquipmentDto(
        Integer id,

        @NotBlank(message = "Название оборудования не может быть пустым")
        @Size(max = 255, message = "Название оборудования не длиннее 255 символов")
        String name,

        boolean portable,

        @Positive(message = "Общее количество должно быть больше нуля")
        Integer totalQuantity) {

    public static EquipmentDto from(Equipment e) {
        return new EquipmentDto(e.getId(), e.getName(), e.isPortable(), e.getTotalQuantity());
    }
}