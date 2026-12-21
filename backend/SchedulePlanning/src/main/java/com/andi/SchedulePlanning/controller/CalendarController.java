package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.dto.CalendarDayDto;
import com.andi.SchedulePlanning.service.CalendarService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/calendar")
@RequiredArgsConstructor
@Tag(name = "Календарь семестра")
public class CalendarController {

    private final CalendarService service;

    /** Без параметров: весь календарь. Для периода нужны оба: ?from=2027-02-08&to=2027-02-21. */
    @GetMapping
    public List<CalendarDayDto> findAll(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.findAll(from, to);
    }

    @GetMapping("/{date}")
    public CalendarDayDto get(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.get(date);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CalendarDayDto create(@Valid @RequestBody CalendarDayDto dto) {
        return service.create(dto);
    }

    /** Например, объявить праздник: studyDay=false, nonStudyReason=HOLIDAY. */
    @PutMapping("/{date}")
    public CalendarDayDto update(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @Valid @RequestBody CalendarDayDto dto) {
        return service.update(date, dto);
    }

    @DeleteMapping("/{date}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        service.delete(date);
    }
}