package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.dto.SolverRunDto;
import com.andi.SchedulePlanning.service.ScheduleCalculationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** NEW: запуск гибридного алгоритма из интерфейса планировщика. */
@RestController
@RequestMapping("/api/solver-runs")
@RequiredArgsConstructor
public class ScheduleCalculationController {
    private final ScheduleCalculationService calculation;

    @PostMapping("/generate")
    public SolverRunDto generate() {
        return calculation.generate();
    }

    @PostMapping("/{id}/calculate")
    public SolverRunDto calculate(@PathVariable Integer id) {
        return calculation.calculatePrepared(id);
    }

    @PostMapping("/{id}/recalculate")
    public SolverRunDto recalculate(@PathVariable Integer id) {
        return calculation.recalculate(id);
    }
}
