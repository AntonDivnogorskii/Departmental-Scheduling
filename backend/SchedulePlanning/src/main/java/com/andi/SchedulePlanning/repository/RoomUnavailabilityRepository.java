package com.andi.SchedulePlanning.repository;

import com.andi.SchedulePlanning.entity.RoomUnavailability;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface RoomUnavailabilityRepository extends JpaRepository<RoomUnavailability, Integer> {

    @EntityGraph(attributePaths = {"room", "timeSlot"})
    List<RoomUnavailability> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = {"room", "timeSlot"})
    List<RoomUnavailability> findAllByRoomIdOrderByDayDateAsc(Integer roomId);

    /** Недоступна ли аудитория в эту дату и пару (те же три правила, что у преподавателя). */
    @Query("""
            select case when count(u) > 0 then true else false end
            from RoomUnavailability u
            where u.room.id = :roomId
              and (u.dayDate = :date or u.dayDate is null)
              and (u.timeSlot.id = :slotId or u.timeSlot is null)
            """)
    boolean isUnavailable(@Param("roomId") Integer roomId,
                          @Param("date") LocalDate date,
                          @Param("slotId") Integer slotId);
}
