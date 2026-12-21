package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.dto.ConflictDto;
import com.andi.SchedulePlanning.dto.LessonDto;
import com.andi.SchedulePlanning.dto.LessonMoveRequest;
import com.andi.SchedulePlanning.service.LessonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/lessons")
@RequiredArgsConstructor
@Tag(name = "Расписание (занятия)")
public class LessonController {

    private final LessonService service;

    @GetMapping
    @Operation(summary = "Расписание запуска за период",
            description = "Границы включительно. Фильтры teacherId, roomId, groupId необязательны и сочетаются. "
                    + "Неразмещённые занятия сюда не попадают: см. /api/lessons/unplaced.")
    public List<LessonDto> findAll(
            @RequestParam Integer runId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Integer teacherId,
            @RequestParam(required = false) Integer roomId,
            @RequestParam(required = false) Integer groupId) {
        return service.findAll(runId, from, to, teacherId, roomId, groupId);
    }

    @GetMapping("/unplaced")
    @Operation(summary = "Список «не размещено» для запуска")
    public List<LessonDto> findUnplaced(@RequestParam Integer runId) {
        return service.findUnplaced(runId);
    }

    @GetMapping("/{id}")
    public LessonDto get(@PathVariable Integer id) {
        return service.get(id);
    }

    @GetMapping("/{id}/conflicts")
    @Operation(summary = "Конфликты занятия на его текущем месте",
            description = "Для индикации в расписании, например после объявления праздника.")
    public List<ConflictDto> currentConflicts(@PathVariable Integer id) {
        return service.currentConflicts(id);
    }

    @PostMapping("/{id}/check-move")
    @Operation(summary = "Предпросмотр переноса: какие будут конфликты",
            description = "Ничего не меняет. Возвращает жёсткие и мягкие конфликты. "
                    + "Пустой список: поставить можно без замечаний.")
    public List<ConflictDto> checkMove(@PathVariable Integer id, @Valid @RequestBody LessonMoveRequest request) {
        return service.checkMove(id, request);
    }

    @PatchMapping("/{id}/move")
    @Operation(summary = "Перенести занятие (в том числе из списка «не размещено»)",
            description = "Жёсткие конфликты запрещают перенос (409 с перечнем причин), мягкие пропускаются.")
    public LessonDto move(@PathVariable Integer id, @Valid @RequestBody LessonMoveRequest request) {
        return service.move(id, request);
    }

    @PostMapping("/{id}/fix")
    @Operation(summary = "Зафиксировать занятие (алгоритмы его не двигают)")
    public LessonDto fix(@PathVariable Integer id) {
        return service.setFixed(id, true);
    }

    @PostMapping("/{id}/unfix")
    @Operation(summary = "Снять фиксацию")
    public LessonDto unfix(@PathVariable Integer id) {
        return service.setFixed(id, false);
    }

    @PostMapping("/{id}/unplace")
    @Operation(summary = "Снять занятие с расписания (в список «не размещено»)")
    public LessonDto unplace(@PathVariable Integer id) {
        return service.unplace(id);
    }
}