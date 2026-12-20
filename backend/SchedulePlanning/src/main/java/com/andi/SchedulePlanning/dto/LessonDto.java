package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.Lesson;
import com.andi.SchedulePlanning.entity.Room;
import com.andi.SchedulePlanning.entity.StudentGroup;
import com.andi.SchedulePlanning.entity.TimeSlot;
import com.andi.SchedulePlanning.entity.Workload;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Занятие. Если занятие не размещено (placed = false): lessonDate, timeSlot и room* пусты,
 * причина в unplacedReason.
 */
public record LessonDto(
        Integer id,
        Integer solverRunId,
        Integer workloadId,
        Integer seqNumber,

        String disciplineName,
        String lessonTypeName,
        RefDto teacher,
        List<RefDto> groups,

        LocalDate lessonDate,
        TimeSlotDto timeSlot,
        Integer roomId,
        String roomNumber,
        String buildingName,

        LocalDate originalDate,
        boolean fixed,
        boolean placed,
        String unplacedReason) {

    public static LessonDto from(Lesson l) {
        Workload w = l.getWorkload();
        TimeSlot slot = l.getTimeSlot();
        Room room = l.getRoom();
        List<RefDto> groups = w.getGroups().stream()
                .sorted(Comparator.comparing(StudentGroup::getName))
                .map(g -> new RefDto(g.getId(), g.getName()))
                .toList();
        return new LessonDto(l.getId(), l.getSolverRun().getId(), w.getId(), l.getSeqNumber(),
                w.getDiscipline().getName(), w.getLessonType().getName(),
                new RefDto(w.getTeacher().getId(), w.getTeacher().getFullName()),
                groups,
                l.getLessonDate(),
                slot != null ? TimeSlotDto.from(slot) : null,
                room != null ? room.getId() : null,
                room != null ? room.getNumber() : null,
                room != null ? room.getBuilding().getName() : null,
                l.getOriginalDate(), l.isFixed(), l.isPlaced(), l.getUnplacedReason());
    }
}