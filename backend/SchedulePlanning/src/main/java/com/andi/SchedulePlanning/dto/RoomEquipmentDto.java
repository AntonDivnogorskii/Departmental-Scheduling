package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.RoomEquipment;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Стационарное оборудование аудитории. equipmentName заполняется только в ответе. */
public record RoomEquipmentDto(
        @NotNull(message = "Укажите оборудование")
        Integer equipmentId,

        String equipmentName,

        @NotNull(message = "Укажите количество")
        @Positive(message = "Количество должно быть больше нуля")
        Integer quantity) {

    public static RoomEquipmentDto from(RoomEquipment re) {
        return new RoomEquipmentDto(re.getEquipment().getId(), re.getEquipment().getName(), re.getQuantity());
    }
}