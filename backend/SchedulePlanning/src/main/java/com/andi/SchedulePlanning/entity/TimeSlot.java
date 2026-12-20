package com.andi.SchedulePlanning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalTime;

/** Слот-шаблон: день недели (1-5 пн-пт, 6 сб) + номер пары. */
@Entity
@Table(name = "time_slot")
@Getter @Setter @NoArgsConstructor
public class TimeSlot extends BaseEntity {

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "day_of_week", nullable = false)
    private Integer dayOfWeek;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "pair_number", nullable = false)
    private Integer pairNumber;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;
}
