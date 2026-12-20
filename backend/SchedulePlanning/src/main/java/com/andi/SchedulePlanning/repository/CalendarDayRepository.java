package com.andi.SchedulePlanning.repository;

import com.andi.SchedulePlanning.entity.CalendarDay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface CalendarDayRepository extends JpaRepository<CalendarDay, LocalDate> {

    List<CalendarDay> findAllByOrderByDateAsc();

    /** Календарь за период, границы включительно. */
    List<CalendarDay> findAllByDateBetweenOrderByDateAsc(LocalDate from, LocalDate to);
}
