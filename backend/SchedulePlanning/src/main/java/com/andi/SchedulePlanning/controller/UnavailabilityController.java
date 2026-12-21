package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.dto.RoomUnavailabilityDto;
import com.andi.SchedulePlanning.dto.TeacherUnavailabilityDto;
import com.andi.SchedulePlanning.service.UnavailabilityService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Недоступность преподавателей и аудиторий. Правило заполнения:
 * только dayDate: недоступен весь день; только timeSlotId: каждую неделю в эту пару;
 * оба: конкретная пара конкретной даты.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Недоступность")
public class UnavailabilityController {

    private final UnavailabilityService service;

    // ===================== Преподаватели =====================

    /** Без параметра: недоступность всех преподавателей. */
    @GetMapping("/teacher-unavailabilities")
    public List<TeacherUnavailabilityDto> findTeacherUnavailabilities(
            @RequestParam(required = false) Integer teacherId) {
        return service.findTeacherUnavailabilities(teacherId);
    }

    @GetMapping("/teacher-unavailabilities/{id}")
    public TeacherUnavailabilityDto getTeacherUnavailability(@PathVariable Integer id) {
        return service.getTeacherUnavailability(id);
    }

    @PostMapping("/teacher-unavailabilities")
    @ResponseStatus(HttpStatus.CREATED)
    public TeacherUnavailabilityDto createTeacherUnavailability(
            @Valid @RequestBody TeacherUnavailabilityDto dto) {
        return service.createTeacherUnavailability(dto);
    }

    @PutMapping("/teacher-unavailabilities/{id}")
    public TeacherUnavailabilityDto updateTeacherUnavailability(
            @PathVariable Integer id, @Valid @RequestBody TeacherUnavailabilityDto dto) {
        return service.updateTeacherUnavailability(id, dto);
    }

    @DeleteMapping("/teacher-unavailabilities/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTeacherUnavailability(@PathVariable Integer id) {
        service.deleteTeacherUnavailability(id);
    }

    // ===================== Аудитории =====================

    /** Без параметра: недоступность всех аудиторий. */
    @GetMapping("/room-unavailabilities")
    public List<RoomUnavailabilityDto> findRoomUnavailabilities(
            @RequestParam(required = false) Integer roomId) {
        return service.findRoomUnavailabilities(roomId);
    }

    @GetMapping("/room-unavailabilities/{id}")
    public RoomUnavailabilityDto getRoomUnavailability(@PathVariable Integer id) {
        return service.getRoomUnavailability(id);
    }

    @PostMapping("/room-unavailabilities")
    @ResponseStatus(HttpStatus.CREATED)
    public RoomUnavailabilityDto createRoomUnavailability(@Valid @RequestBody RoomUnavailabilityDto dto) {
        return service.createRoomUnavailability(dto);
    }

    @PutMapping("/room-unavailabilities/{id}")
    public RoomUnavailabilityDto updateRoomUnavailability(
            @PathVariable Integer id, @Valid @RequestBody RoomUnavailabilityDto dto) {
        return service.updateRoomUnavailability(id, dto);
    }

    @DeleteMapping("/room-unavailabilities/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRoomUnavailability(@PathVariable Integer id) {
        service.deleteRoomUnavailability(id);
    }
}
