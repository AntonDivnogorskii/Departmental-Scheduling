package com.andi.SchedulePlanning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Недоступность аудитории (правило заполнения то же, что у TeacherUnavailability). */
@Entity
@Table(name = "room_unavailability")
@Getter @Setter @NoArgsConstructor
public class RoomUnavailability extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(name = "day_date")
    private LocalDate dayDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "time_slot_id")
    private TimeSlot timeSlot;

    @Column(name = "reason")
    private String reason;
}
