package com.andi.SchedulePlanning.repository;

import com.andi.SchedulePlanning.entity.TimeSlot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TimeSlotRepository extends JpaRepository<TimeSlot, Integer> {

    List<TimeSlot> findAllByOrderByDayOfWeekAscPairNumberAsc();

    /** Уникальность (день недели, номер пары) из БД. */
    boolean existsByDayOfWeekAndPairNumber(Integer dayOfWeek, Integer pairNumber);

    boolean existsByDayOfWeekAndPairNumberAndIdNot(Integer dayOfWeek, Integer pairNumber, Integer id);
}
