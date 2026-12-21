package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.dto.BuildingDto;
import com.andi.SchedulePlanning.service.BuildingService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/buildings")
@RequiredArgsConstructor
@Tag(name = "Корпуса")
public class BuildingController {

    private final BuildingService service;

    @GetMapping
    public List<BuildingDto> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public BuildingDto get(@PathVariable Integer id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BuildingDto create(@Valid @RequestBody BuildingDto dto) {
        return service.create(dto);
    }

    @PutMapping("/{id}")
    public BuildingDto update(@PathVariable Integer id, @Valid @RequestBody BuildingDto dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }
}