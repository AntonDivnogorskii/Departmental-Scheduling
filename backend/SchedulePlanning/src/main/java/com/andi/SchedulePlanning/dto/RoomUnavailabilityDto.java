package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.RoomUnavailability;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** Недоступность аудитории. Правило заполнения dayDate / timeSlotId то же, что у преподавателя. */
public record RoomUnavailabilityDto(
        Integer id,

        @NotNull(message = "Укажите аудиторию")
        Integer roomId,
        String buildingName,
        String roomNumber,

        LocalDate dayDate,
        Integer timeSlotId,
        String reason) {

    public static RoomUnavailabilityDto from(RoomUnavailability u) {
        return new RoomUnavailabilityDto(u.getId(),
                u.getRoom().getId(), u.getRoom().getBuilding().getName(), u.getRoom().getNumber(),
                u.getDayDate(),
                u.getTimeSlot() != null ? u.getTimeSlot().getId() : null,
                u.getReason());
    }
}