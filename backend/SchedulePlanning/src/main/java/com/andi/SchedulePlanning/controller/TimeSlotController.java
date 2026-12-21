package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.dto.TimeSlotDto;
import com.andi.SchedulePlanning.service.TimeSlotService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/time-slots")
@RequiredArgsConstructor
@Tag(name = "Слоты (пары)")
public class TimeSlotController {

    private final TimeSlotService service;

    @GetMapping
    public List<TimeSlotDto> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public TimeSlotDto get(@PathVariable Integer id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TimeSlotDto create(@Valid @RequestBody TimeSlotDto dto) {
        return service.create(dto);
    }

    @PutMapping("/{id}")
    public TimeSlotDto update(@PathVariable Integer id, @Valid @RequestBody TimeSlotDto dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }
}