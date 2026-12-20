package com.andi.SchedulePlanning.repository;

import com.andi.SchedulePlanning.entity.TeacherUnavailability;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface TeacherUnavailabilityRepository extends JpaRepository<TeacherUnavailability, Integer> {

    @EntityGraph(attributePaths = {"teacher", "timeSlot"})
    List<TeacherUnavailability> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = {"teacher", "timeSlot"})
    List<TeacherUnavailability> findAllByTeacherIdOrderByDayDateAsc(Integer teacherId);

    /**
     * Недоступен ли преподаватель в эту дату и пару. Покрывает все три правила заполнения:
     * весь день (дата без слота), каждую неделю (слот без даты), конкретную пару конкретной даты.
     */
    @Query("""
            select case when count(u) > 0 then true else false end
            from TeacherUnavailability u
            where u.teacher.id = :teacherId
              and (u.dayDate = :date or u.dayDate is null)
              and (u.timeSlot.id = :slotId or u.timeSlot is null)
            """)
    boolean isUnavailable(@Param("teacherId") Integer teacherId,
                          @Param("date") LocalDate date,
                          @Param("slotId") Integer slotId);
}
