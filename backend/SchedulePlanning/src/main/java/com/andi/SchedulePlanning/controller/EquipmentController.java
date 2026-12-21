package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.dto.EquipmentDto;
import com.andi.SchedulePlanning.service.EquipmentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/equipment")
@RequiredArgsConstructor
@Tag(name = "Оборудование")
public class EquipmentController {

    private final EquipmentService service;

    @GetMapping
    public List<EquipmentDto> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public EquipmentDto get(@PathVariable Integer id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EquipmentDto create(@Valid @RequestBody EquipmentDto dto) {
        return service.create(dto);
    }

    @PutMapping("/{id}")
    public EquipmentDto update(@PathVariable Integer id, @Valid @RequestBody EquipmentDto dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }
}