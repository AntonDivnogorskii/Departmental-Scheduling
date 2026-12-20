package com.andi.SchedulePlanning.entity;

import com.andi.SchedulePlanning.entity.enums.SolverMethod;
import com.andi.SchedulePlanning.entity.enums.SolverStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnTransformer;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

/** Один запуск алгоритма = один вариант расписания. */
@Entity
@Table(name = "solver_run")
@Getter @Setter @NoArgsConstructor
public class SolverRun extends BaseEntity {

    @Convert(converter = SolverMethod.DbConverter.class)
    @Column(name = "method", nullable = false)
    private SolverMethod method;

    /** Параметры метода: JSON-текст (колонка jsonb). */
    @Column(name = "params", nullable = false, columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    private String params = "{}";

    @Convert(converter = SolverStatus.DbConverter.class)
    @Column(name = "status", nullable = false)
    private SolverStatus status = SolverStatus.RUNNING;

    @CreationTimestamp
    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "total_penalty", precision = 14, scale = 2)
    private BigDecimal totalPenalty;

    /** Оперативный пересчёт строится на основе другого запуска. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "base_run_id")
    private SolverRun baseRun;

    @Column(name = "is_approved", nullable = false)
    private boolean approved;

    @Column(name = "note")
    private String note;
}
