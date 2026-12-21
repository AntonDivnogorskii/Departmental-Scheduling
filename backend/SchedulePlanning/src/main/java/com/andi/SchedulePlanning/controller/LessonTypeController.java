package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.dto.LessonTypeDto;
import com.andi.SchedulePlanning.service.LessonTypeService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/lesson-types")
@RequiredArgsConstructor
@Tag(name = "Виды занятий")
public class LessonTypeController {

    private final LessonTypeService service;

    @GetMapping
    public List<LessonTypeDto> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public LessonTypeDto get(@PathVariable Integer id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LessonTypeDto create(@Valid @RequestBody LessonTypeDto dto) {
        return service.create(dto);
    }

    @PutMapping("/{id}")
    public LessonTypeDto update(@PathVariable Integer id, @Valid @RequestBody LessonTypeDto dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }
}