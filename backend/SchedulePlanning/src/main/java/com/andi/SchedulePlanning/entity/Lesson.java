package com.andi.SchedulePlanning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Одно проведение пары в рамках запуска.
 * Размещено: lessonDate, timeSlot, room заполнены. Не размещено: все три null.
 */
@Entity
@Table(name = "lesson")
@Getter @Setter @NoArgsConstructor
public class Lesson extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solver_run_id", nullable = false)
    private SolverRun solverRun;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workload_id", nullable = false)
    private Workload workload;

    @Column(name = "seq_number", nullable = false)
    private Integer seqNumber;

    @Column(name = "lesson_date")
    private LocalDate lessonDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "time_slot_id")
    private TimeSlot timeSlot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id")
    private Room room;

    /** Дата первого размещения (для штрафа за смещение при переносе). */
    @Column(name = "original_date")
    private LocalDate originalDate;

    /** Зафиксировано вручную: алгоритмы такое занятие не двигают. */
    @Column(name = "is_fixed", nullable = false)
    private boolean fixed;

    @Column(name = "unplaced_reason")
    private String unplacedReason;

    public boolean isPlaced() {
        return lessonDate != null;
    }

    /** Размещает занятие; держит в согласии CHECK-ограничения таблицы. */
    public void place(LocalDate date, TimeSlot slot, Room room) {
        this.lessonDate = date;
        this.timeSlot = slot;
        this.room = room;
        this.unplacedReason = null;
        if (this.originalDate == null) {
            this.originalDate = date;
        }
    }

    /** Снимает занятие с расписания (в «не размещено»). */
    public void unplace(String reason) {
        this.lessonDate = null;
        this.timeSlot = null;
        this.room = null;
        this.fixed = false;
        this.unplacedReason = reason;
    }
}
