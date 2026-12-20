package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.WorkloadEquipment;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Требование нагрузки к оборудованию. required = true: жёсткое, false: желательное (мягкое). */
public record WorkloadEquipmentDto(
        @NotNull(message = "Укажите оборудование")
        Integer equipmentId,

        String equipmentName,

        @NotNull(message = "Укажите количество")
        @Positive(message = "Количество должно быть больше нуля")
        Integer quantity,

        boolean required) {

    public static WorkloadEquipmentDto from(WorkloadEquipment we) {
        return new WorkloadEquipmentDto(we.getEquipment().getId(), we.getEquipment().getName(),
                we.getQuantity(), we.isRequired());
    }
}