package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.Room;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Comparator;
import java.util.List;

/**
 * Аудитория. buildingName и roomTypeName заполняются только в ответе.
 * equipment не указано (null): оборудование аудитории считается пустым.
 */
public record RoomDto(
        Integer id,

        @NotNull(message = "Укажите корпус")
        Integer buildingId,

        String buildingName,

        @NotBlank(message = "Номер аудитории не может быть пустым")
        @Size(max = 50, message = "Номер аудитории не длиннее 50 символов")
        String number,

        @NotNull(message = "Укажите вместимость")
        @Positive(message = "Вместимость должна быть больше нуля")
        Integer capacity,

        @NotNull(message = "Укажите тип аудитории")
        Integer roomTypeId,

        String roomTypeName,

        @Valid
        List<RoomEquipmentDto> equipment) {

    public static RoomDto from(Room r) {
        List<RoomEquipmentDto> equipment = r.getEquipment().stream()
                .map(RoomEquipmentDto::from)
                .sorted(Comparator.comparing(RoomEquipmentDto::equipmentName))
                .toList();
        return new RoomDto(r.getId(),
                r.getBuilding().getId(), r.getBuilding().getName(),
                r.getNumber(), r.getCapacity(),
                r.getRoomType().getId(), r.getRoomType().getName(),
                equipment);
    }
}