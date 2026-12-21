package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.dto.StudentGroupDto;
import com.andi.SchedulePlanning.entity.enums.StudyForm;
import com.andi.SchedulePlanning.service.StudentGroupService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
@Tag(name = "Группы")
public class StudentGroupController {

    private final StudentGroupService service;

    /** Без параметра: все группы. */
    @GetMapping
    public List<StudentGroupDto> findAll(@RequestParam(required = false) StudyForm studyForm) {
        return service.findAll(studyForm);
    }

    @GetMapping("/{id}")
    public StudentGroupDto get(@PathVariable Integer id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudentGroupDto create(@Valid @RequestBody StudentGroupDto dto) {
        return service.create(dto);
    }

    @PutMapping("/{id}")
    public StudentGroupDto update(@PathVariable Integer id, @Valid @RequestBody StudentGroupDto dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }
}