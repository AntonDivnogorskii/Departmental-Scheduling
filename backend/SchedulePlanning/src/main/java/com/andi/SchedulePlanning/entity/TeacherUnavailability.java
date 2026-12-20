package com.andi.SchedulePlanning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Недоступность преподавателя. Хотя бы одно из dayDate / timeSlot заполнено:
 * только dayDate: весь день; только timeSlot: каждую неделю в эту пару;
 * оба: конкретная пара конкретной даты.
 */
@Entity
@Table(name = "teacher_unavailability")
@Getter @Setter @NoArgsConstructor
public class TeacherUnavailability extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;

    @Column(name = "day_date")
    private LocalDate dayDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "time_slot_id")
    private TimeSlot timeSlot;

    @Column(name = "reason")
    private String reason;
}
