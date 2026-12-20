package com.andi.SchedulePlanning.repository;

import com.andi.SchedulePlanning.entity.Lesson;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface LessonRepository extends JpaRepository<Lesson, Integer> {

    /** Все занятия запуска, размещённые и нет (для солвера и копирования запуска). */
    @EntityGraph(attributePaths = {"workload", "timeSlot", "room"})
    List<Lesson> findAllBySolverRunId(Integer runId);

    /** Список «не размещено». */
    @EntityGraph(attributePaths = {"workload"})
    List<Lesson> findAllBySolverRunIdAndLessonDateIsNullOrderByIdAsc(Integer runId);

    /** Занятия одной пары одного дня: кандидаты на конфликт при переносе. */
    @EntityGraph(attributePaths = {"workload", "room"})
    List<Lesson> findAllBySolverRunIdAndLessonDateAndTimeSlotId(Integer runId, LocalDate date, Integer timeSlotId);

    long countBySolverRunId(Integer runId);

    long countBySolverRunIdAndLessonDateIsNull(Integer runId);

    // ---- Просмотр расписания за период (границы включительно) ----

    /** Всё расписание запуска за период. */
    @EntityGraph(attributePaths = {"workload", "timeSlot", "room"})
    @Query("""
            select l from Lesson l
            where l.solverRun.id = :runId
              and l.lessonDate between :from and :to
            order by l.lessonDate, l.timeSlot.startTime, l.id
            """)
    List<Lesson> findInPeriod(@Param("runId") Integer runId,
                              @Param("from") LocalDate from,
                              @Param("to") LocalDate to);

    /** Расписание преподавателя. */
    @EntityGraph(attributePaths = {"workload", "timeSlot", "room"})
    @Query("""
            select l from Lesson l
            where l.solverRun.id = :runId
              and l.workload.teacher.id = :teacherId
              and l.lessonDate between :from and :to
            order by l.lessonDate, l.timeSlot.startTime, l.id
            """)
    List<Lesson> findForTeacher(@Param("runId") Integer runId,
                                @Param("teacherId") Integer teacherId,
                                @Param("from") LocalDate from,
                                @Param("to") LocalDate to);

    /** Расписание аудитории. */
    @EntityGraph(attributePaths = {"workload", "timeSlot", "room"})
    @Query("""
            select l from Lesson l
            where l.solverRun.id = :runId
              and l.room.id = :roomId
              and l.lessonDate between :from and :to
            order by l.lessonDate, l.timeSlot.startTime, l.id
            """)
    List<Lesson> findForRoom(@Param("runId") Integer runId,
                             @Param("roomId") Integer roomId,
                             @Param("from") LocalDate from,
                             @Param("to") LocalDate to);

    /** Расписание группы (занятия потока тоже попадают сюда). */
    @EntityGraph(attributePaths = {"workload", "timeSlot", "room"})
    @Query("""
            select l from Lesson l
              join l.workload w
              join w.groups g
            where l.solverRun.id = :runId
              and g.id = :groupId
              and l.lessonDate between :from and :to
            order by l.lessonDate, l.timeSlot.startTime, l.id
            """)
    List<Lesson> findForGroup(@Param("runId") Integer runId,
                              @Param("groupId") Integer groupId,
                              @Param("from") LocalDate from,
                              @Param("to") LocalDate to);
}
