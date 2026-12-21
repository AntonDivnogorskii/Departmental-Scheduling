package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.dto.RoomTypeDto;
import com.andi.SchedulePlanning.service.RoomTypeService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/room-types")
@RequiredArgsConstructor
@Tag(name = "Типы аудиторий")
public class RoomTypeController {

    private final RoomTypeService service;

    @GetMapping
    public List<RoomTypeDto> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public RoomTypeDto get(@PathVariable Integer id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomTypeDto create(@Valid @RequestBody RoomTypeDto dto) {
        return service.create(dto);
    }

    @PutMapping("/{id}")
    public RoomTypeDto update(@PathVariable Integer id, @Valid @RequestBody RoomTypeDto dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }
}