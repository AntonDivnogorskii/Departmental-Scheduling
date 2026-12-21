package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.dto.RoomDto;
import com.andi.SchedulePlanning.service.RoomService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
@Tag(name = "Аудитории")
public class RoomController {

    private final RoomService service;

    @GetMapping
    public List<RoomDto> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public RoomDto get(@PathVariable Integer id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomDto create(@Valid @RequestBody RoomDto dto) {
        return service.create(dto);
    }

    @PutMapping("/{id}")
    public RoomDto update(@PathVariable Integer id, @Valid @RequestBody RoomDto dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }
}