package com.andi.SchedulePlanning.dto;

import com.andi.SchedulePlanning.entity.SolverRun;
import com.andi.SchedulePlanning.entity.enums.SolverMethod;
import com.andi.SchedulePlanning.entity.enums.SolverStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/**
 * Запуск расчёта. params приходит уже разобранным JSON-объектом (в БД это jsonb-текст);
 * разбор делает SolverRunService. totalLessons и unplacedLessons считает сервис.
 */
public record SolverRunDto(
        Integer id,
        SolverMethod method,
        Map<String, Object> params,
        SolverStatus status,
        Instant startedAt,
        Instant finishedAt,
        BigDecimal totalPenalty,
        Integer baseRunId,
        boolean approved,
        String note,
        Long totalLessons,
        Long unplacedLessons) {

    public static SolverRunDto from(SolverRun r, Map<String, Object> params,
                                    Long totalLessons, Long unplacedLessons) {
        return new SolverRunDto(r.getId(), r.getMethod(), params, r.getStatus(),
                r.getStartedAt(), r.getFinishedAt(), r.getTotalPenalty(),
                r.getBaseRun() != null ? r.getBaseRun().getId() : null,
                r.isApproved(), r.getNote(), totalLessons, unplacedLessons);
    }
}