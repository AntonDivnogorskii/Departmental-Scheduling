package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.dto.SolverRunDto;
import com.andi.SchedulePlanning.service.SolverRunService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Запуски расчёта = варианты расписания. Запуск самого алгоритма появится вместе с солвером. */
@RestController
@RequestMapping("/api/solver-runs")
@RequiredArgsConstructor
@Tag(name = "Запуски расчёта")
public class SolverRunController {

    private final SolverRunService service;

    @GetMapping
    public List<SolverRunDto> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public SolverRunDto get(@PathVariable Integer id) {
        return service.get(id);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Утвердить расписание",
            description = "Утверждённым может быть только один запуск: прежний перестаёт быть утверждённым.")
    public SolverRunDto approve(@PathVariable Integer id) {
        return service.approve(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить запуск вместе с его занятиями",
            description = "Утверждённый запуск удалить нельзя.")
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }
}