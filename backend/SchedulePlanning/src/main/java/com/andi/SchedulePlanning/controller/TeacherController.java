package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.dto.TeacherDto;
import com.andi.SchedulePlanning.service.TeacherService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teachers")
@RequiredArgsConstructor
@Tag(name = "Преподаватели")
public class TeacherController {

    private final TeacherService service;

    @GetMapping
    public List<TeacherDto> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public TeacherDto get(@PathVariable Integer id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeacherDto create(@Valid @RequestBody TeacherDto dto) {
        return service.create(dto);
    }

    @PutMapping("/{id}")
    public TeacherDto update(@PathVariable Integer id, @Valid @RequestBody TeacherDto dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }
}