package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.RoomType;
import com.andi.SchedulePlanning.entity.StudentGroup;
import com.andi.SchedulePlanning.entity.Workload;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.Comparator;
import java.util.List;

/**
 * Учебная нагрузка. На вход нужны только идентификаторы (groupIds, а не groups);
 * поля *Name и groups заполняются только в ответе.
 * Для потока в groupIds несколько групп.
 * equipment не указано (null): особых требований к оборудованию нет.
 */
public record WorkloadDto(
        Integer id,

        @NotNull(message = "Укажите дисциплину")
        Integer disciplineId,
        String disciplineName,

        @NotNull(message = "Укажите вид занятий")
        Integer lessonTypeId,
        String lessonTypeName,

        @NotNull(message = "Укажите преподавателя")
        Integer teacherId,
        String teacherName,

        /** Не указано: подойдёт любой тип аудитории. */
        Integer requiredRoomTypeId,
        String requiredRoomTypeName,

        @NotNull(message = "Укажите общее число часов")
        @Positive(message = "Общее число часов должно быть больше нуля")
        Integer totalHours,

        @NotNull(message = "Укажите число часов на одно занятие")
        @Positive(message = "Число часов на занятие должно быть больше нуля")
        Integer hoursPerLesson,

        @NotEmpty(message = "Укажите хотя бы одну группу")
        List<Integer> groupIds,
        List<RefDto> groups,

        @Valid
        List<WorkloadEquipmentDto> equipment) {

    public static WorkloadDto from(Workload w) {
        List<StudentGroup> groups = w.getGroups().stream()
                .sorted(Comparator.comparing(StudentGroup::getName))
                .toList();
        RoomType roomType = w.getRequiredRoomType();
        return new WorkloadDto(w.getId(),
                w.getDiscipline().getId(), w.getDiscipline().getName(),
                w.getLessonType().getId(), w.getLessonType().getName(),
                w.getTeacher().getId(), w.getTeacher().getFullName(),
                roomType != null ? roomType.getId() : null,
                roomType != null ? roomType.getName() : null,
                w.getTotalHours(), w.getHoursPerLesson(),
                groups.stream().map(StudentGroup::getId).toList(),
                groups.stream().map(g -> new RefDto(g.getId(), g.getName())).toList(),
                w.getEquipmentRequirements().stream().map(WorkloadEquipmentDto::from).toList());
    }
}