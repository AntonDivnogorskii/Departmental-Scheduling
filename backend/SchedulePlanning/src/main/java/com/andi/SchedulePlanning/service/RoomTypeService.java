package com.andi.SchedulePlanning.service;

import com.andi.SchedulePlanning.dto.RoomTypeDto;
import com.andi.SchedulePlanning.entity.RoomType;
import com.andi.SchedulePlanning.exception.BusinessRuleException;
import com.andi.SchedulePlanning.exception.NotFoundException;
import com.andi.SchedulePlanning.repository.RoomTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoomTypeService {

    private final RoomTypeRepository repository;

    public List<RoomTypeDto> findAll() {
        return repository.findAllByOrderByNameAsc().stream().map(RoomTypeDto::from).toList();
    }

    public RoomTypeDto get(Integer id) {
        return RoomTypeDto.from(getEntity(id));
    }

    public RoomType getEntity(Integer id) {
        return repository.findById(id).orElseThrow(() -> NotFoundException.of("Тип аудитории", id));
    }

    @Transactional
    public RoomTypeDto create(RoomTypeDto dto) {
        String name = dto.name().trim();
        if (repository.existsByName(name)) {
            throw new BusinessRuleException("Тип аудитории с таким названием уже существует");
        }
        RoomType roomType = new RoomType();
        roomType.setName(name);
        return RoomTypeDto.from(repository.save(roomType));
    }

    @Transactional
    public RoomTypeDto update(Integer id, RoomTypeDto dto) {
        RoomType roomType = getEntity(id);
        String name = dto.name().trim();
        if (repository.existsByNameAndIdNot(name, id)) {
            throw new BusinessRuleException("Тип аудитории с таким названием уже существует");
        }
        roomType.setName(name);
        return RoomTypeDto.from(roomType);
    }

    @Transactional
    public void delete(Integer id) {
        repository.delete(getEntity(id));
        repository.flush();
    }
}