package com.andi.SchedulePlanning.service;

import com.andi.SchedulePlanning.dto.TimeSlotDto;
import com.andi.SchedulePlanning.entity.TimeSlot;
import com.andi.SchedulePlanning.exception.BusinessRuleException;
import com.andi.SchedulePlanning.exception.NotFoundException;
import com.andi.SchedulePlanning.repository.TimeSlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TimeSlotService {

    private final TimeSlotRepository repository;

    public List<TimeSlotDto> findAll() {
        return repository.findAllByOrderByDayOfWeekAscPairNumberAsc().stream().map(TimeSlotDto::from).toList();
    }

    public TimeSlotDto get(Integer id) {
        return TimeSlotDto.from(getEntity(id));
    }

    public TimeSlot getEntity(Integer id) {
        return repository.findById(id).orElseThrow(() -> NotFoundException.of("Слот", id));
    }

    @Transactional
    public TimeSlotDto create(TimeSlotDto dto) {
        validate(dto);
        if (repository.existsByDayOfWeekAndPairNumber(dto.dayOfWeek(), dto.pairNumber())) {
            throw new BusinessRuleException("В этот день уже есть пара с таким номером");
        }
        TimeSlot slot = new TimeSlot();
        apply(slot, dto);
        return TimeSlotDto.from(repository.save(slot));
    }

    @Transactional
    public TimeSlotDto update(Integer id, TimeSlotDto dto) {
        TimeSlot slot = getEntity(id);
        validate(dto);
        if (repository.existsByDayOfWeekAndPairNumberAndIdNot(dto.dayOfWeek(), dto.pairNumber(), id)) {
            throw new BusinessRuleException("В этот день уже есть пара с таким номером");
        }
        apply(slot, dto);
        return TimeSlotDto.from(slot);
    }

    @Transactional
    public void delete(Integer id) {
        repository.delete(getEntity(id));
        repository.flush();
    }

    private void validate(TimeSlotDto dto) {
        if (!dto.endTime().isAfter(dto.startTime())) {
            throw new BusinessRuleException(
                    "Время окончания пары должно быть позже времени начала", HttpStatus.BAD_REQUEST);
        }
    }

    private void apply(TimeSlot slot, TimeSlotDto dto) {
        slot.setDayOfWeek(dto.dayOfWeek());
        slot.setPairNumber(dto.pairNumber());
        slot.setStartTime(dto.startTime());
        slot.setEndTime(dto.endTime());
    }
}