package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.dto.WorkloadDto;
import com.andi.SchedulePlanning.service.WorkloadService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workloads")
@RequiredArgsConstructor
@Tag(name = "Учебная нагрузка")
public class WorkloadController {

    private final WorkloadService service;

    /** Фильтры необязательны и сочетаются: ?teacherId=1&groupId=2. */
    @GetMapping
    public List<WorkloadDto> findAll(@RequestParam(required = false) Integer teacherId,
                                     @RequestParam(required = false) Integer groupId) {
        return service.findAll(teacherId, groupId);
    }

    @GetMapping("/{id}")
    public WorkloadDto get(@PathVariable Integer id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WorkloadDto create(@Valid @RequestBody WorkloadDto dto) {
        return service.create(dto);
    }

    @PutMapping("/{id}")
    public WorkloadDto update(@PathVariable Integer id, @Valid @RequestBody WorkloadDto dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }
}