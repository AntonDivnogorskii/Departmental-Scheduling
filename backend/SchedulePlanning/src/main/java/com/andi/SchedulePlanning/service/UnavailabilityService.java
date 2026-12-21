package com.andi.SchedulePlanning.service;

import com.andi.SchedulePlanning.dto.RoomUnavailabilityDto;
import com.andi.SchedulePlanning.dto.TeacherUnavailabilityDto;
import com.andi.SchedulePlanning.entity.RoomUnavailability;
import com.andi.SchedulePlanning.entity.TeacherUnavailability;
import com.andi.SchedulePlanning.entity.TimeSlot;
import com.andi.SchedulePlanning.exception.BusinessRuleException;
import com.andi.SchedulePlanning.exception.NotFoundException;
import com.andi.SchedulePlanning.repository.RoomUnavailabilityRepository;
import com.andi.SchedulePlanning.repository.TeacherUnavailabilityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Недоступность преподавателей и аудиторий. Правило заполнения (как в БД):
 * только дата: недоступен весь день; только слот: каждую неделю в этот день и пару;
 * дата и слот: конкретная пара конкретной даты.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UnavailabilityService {

    private final TeacherUnavailabilityRepository teacherRepository;
    private final RoomUnavailabilityRepository roomRepository;
    private final TeacherService teacherService;
    private final RoomService roomService;
    private final TimeSlotService timeSlotService;
    private final CalendarService calendarService;

    // ===================== Преподаватели =====================

    /** teacherId = null: недоступность всех преподавателей. */
    public List<TeacherUnavailabilityDto> findTeacherUnavailabilities(Integer teacherId) {
        List<TeacherUnavailability> items = teacherId == null
                ? teacherRepository.findAllByOrderByIdAsc()
                : teacherRepository.findAllByTeacherIdOrderByDayDateAsc(teacherId);
        return items.stream().map(TeacherUnavailabilityDto::from).toList();
    }

    public TeacherUnavailabilityDto getTeacherUnavailability(Integer id) {
        return TeacherUnavailabilityDto.from(getTeacherEntity(id));
    }

    @Transactional
    public TeacherUnavailabilityDto createTeacherUnavailability(TeacherUnavailabilityDto dto) {
        TeacherUnavailability item = new TeacherUnavailability();
        applyTeacher(item, dto);
        return TeacherUnavailabilityDto.from(teacherRepository.save(item));
    }

    @Transactional
    public TeacherUnavailabilityDto updateTeacherUnavailability(Integer id, TeacherUnavailabilityDto dto) {
        TeacherUnavailability item = getTeacherEntity(id);
        applyTeacher(item, dto);
        return TeacherUnavailabilityDto.from(item);
    }

    @Transactional
    public void deleteTeacherUnavailability(Integer id) {
        teacherRepository.delete(getTeacherEntity(id));
    }

    // ===================== Аудитории =====================

    /** roomId = null: недоступность всех аудиторий. */
    public List<RoomUnavailabilityDto> findRoomUnavailabilities(Integer roomId) {
        List<RoomUnavailability> items = roomId == null
                ? roomRepository.findAllByOrderByIdAsc()
                : roomRepository.findAllByRoomIdOrderByDayDateAsc(roomId);
        return items.stream().map(RoomUnavailabilityDto::from).toList();
    }

    public RoomUnavailabilityDto getRoomUnavailability(Integer id) {
        return RoomUnavailabilityDto.from(getRoomEntity(id));
    }

    @Transactional
    public RoomUnavailabilityDto createRoomUnavailability(RoomUnavailabilityDto dto) {
        RoomUnavailability item = new RoomUnavailability();
        applyRoom(item, dto);
        return RoomUnavailabilityDto.from(roomRepository.save(item));
    }

    @Transactional
    public RoomUnavailabilityDto updateRoomUnavailability(Integer id, RoomUnavailabilityDto dto) {
        RoomUnavailability item = getRoomEntity(id);
        applyRoom(item, dto);
        return RoomUnavailabilityDto.from(item);
    }

    @Transactional
    public void deleteRoomUnavailability(Integer id) {
        roomRepository.delete(getRoomEntity(id));
    }

    // ===================== Общее =====================

    private TeacherUnavailability getTeacherEntity(Integer id) {
        return teacherRepository.findById(id)
                .orElseThrow(() -> NotFoundException.of("Недоступность преподавателя", id));
    }

    private RoomUnavailability getRoomEntity(Integer id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> NotFoundException.of("Недоступность аудитории", id));
    }

    private void applyTeacher(TeacherUnavailability item, TeacherUnavailabilityDto dto) {
        checkPeriod(dto.dayDate(), dto.timeSlotId());
        item.setTeacher(teacherService.getEntity(dto.teacherId()));
        item.setDayDate(dto.dayDate());
        item.setTimeSlot(resolveSlot(dto.timeSlotId()));
        item.setReason(clean(dto.reason()));
    }

    private void applyRoom(RoomUnavailability item, RoomUnavailabilityDto dto) {
        checkPeriod(dto.dayDate(), dto.timeSlotId());
        item.setRoom(roomService.getEntity(dto.roomId()));
        item.setDayDate(dto.dayDate());
        item.setTimeSlot(resolveSlot(dto.timeSlotId()));
        item.setReason(clean(dto.reason()));
    }

    /** Хотя бы одно из двух полей обязательно; указанная дата должна быть в календаре. */
    private void checkPeriod(LocalDate dayDate, Integer timeSlotId) {
        if (dayDate == null && timeSlotId == null) {
            throw new BusinessRuleException(
                    "Укажите дату, пару (слот) или и то и другое", HttpStatus.BAD_REQUEST);
        }
        if (dayDate != null) {
            calendarService.getEntity(dayDate);
        }
    }

    private TimeSlot resolveSlot(Integer timeSlotId) {
        return timeSlotId == null ? null : timeSlotService.getEntity(timeSlotId);
    }

    private String clean(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}