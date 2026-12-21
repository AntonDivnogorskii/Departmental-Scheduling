package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.dto.DisciplineDto;
import com.andi.SchedulePlanning.service.DisciplineService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/disciplines")
@RequiredArgsConstructor
@Tag(name = "Дисциплины")
public class DisciplineController {

    private final DisciplineService service;

    @GetMapping
    public List<DisciplineDto> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public DisciplineDto get(@PathVariable Integer id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DisciplineDto create(@Valid @RequestBody DisciplineDto dto) {
        return service.create(dto);
    }

    @PutMapping("/{id}")
    public DisciplineDto update(@PathVariable Integer id, @Valid @RequestBody DisciplineDto dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }
}