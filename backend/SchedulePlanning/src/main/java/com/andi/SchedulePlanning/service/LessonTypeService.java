package com.andi.SchedulePlanning.service;

import com.andi.SchedulePlanning.dto.LessonTypeDto;
import com.andi.SchedulePlanning.entity.LessonType;
import com.andi.SchedulePlanning.exception.BusinessRuleException;
import com.andi.SchedulePlanning.exception.NotFoundException;
import com.andi.SchedulePlanning.repository.LessonTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LessonTypeService {

    private final LessonTypeRepository repository;

    public List<LessonTypeDto> findAll() {
        return repository.findAllByOrderByNameAsc().stream().map(LessonTypeDto::from).toList();
    }

    public LessonTypeDto get(Integer id) {
        return LessonTypeDto.from(getEntity(id));
    }

    public LessonType getEntity(Integer id) {
        return repository.findById(id).orElseThrow(() -> NotFoundException.of("Вид занятий", id));
    }

    @Transactional
    public LessonTypeDto create(LessonTypeDto dto) {
        String name = dto.name().trim();
        if (repository.existsByName(name)) {
            throw new BusinessRuleException("Вид занятий с таким названием уже существует");
        }
        LessonType lessonType = new LessonType();
        lessonType.setName(name);
        return LessonTypeDto.from(repository.save(lessonType));
    }

    @Transactional
    public LessonTypeDto update(Integer id, LessonTypeDto dto) {
        LessonType lessonType = getEntity(id);
        String name = dto.name().trim();
        if (repository.existsByNameAndIdNot(name, id)) {
            throw new BusinessRuleException("Вид занятий с таким названием уже существует");
        }
        lessonType.setName(name);
        return LessonTypeDto.from(lessonType);
    }

    @Transactional
    public void delete(Integer id) {
        repository.delete(getEntity(id));
        repository.flush();
    }
}