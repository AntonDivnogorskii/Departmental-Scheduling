package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.TeacherUnavailability;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Недоступность преподавателя. Должно быть указано хотя бы одно из dayDate / timeSlotId
 * (проверяет UnavailabilityService):
 * только dayDate: весь день; только timeSlotId: каждую неделю в эту пару;
 * оба: конкретная пара конкретной даты.
 */
public record TeacherUnavailabilityDto(
        Integer id,

        @NotNull(message = "Укажите преподавателя")
        Integer teacherId,
        String teacherName,

        LocalDate dayDate,
        Integer timeSlotId,
        String reason) {

    public static TeacherUnavailabilityDto from(TeacherUnavailability u) {
        return new TeacherUnavailabilityDto(u.getId(),
                u.getTeacher().getId(), u.getTeacher().getFullName(),
                u.getDayDate(),
                u.getTimeSlot() != null ? u.getTimeSlot().getId() : null,
                u.getReason());
    }
}