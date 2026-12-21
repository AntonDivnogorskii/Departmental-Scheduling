package com.andi.SchedulePlanning.service;

import com.andi.SchedulePlanning.dto.DisciplineDto;
import com.andi.SchedulePlanning.entity.Discipline;
import com.andi.SchedulePlanning.exception.BusinessRuleException;
import com.andi.SchedulePlanning.exception.NotFoundException;
import com.andi.SchedulePlanning.repository.DisciplineRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DisciplineService {

    private final DisciplineRepository repository;

    public List<DisciplineDto> findAll() {
        return repository.findAllByOrderByNameAsc().stream().map(DisciplineDto::from).toList();
    }

    public DisciplineDto get(Integer id) {
        return DisciplineDto.from(getEntity(id));
    }

    public Discipline getEntity(Integer id) {
        return repository.findById(id).orElseThrow(() -> NotFoundException.of("Дисциплина", id));
    }

    @Transactional
    public DisciplineDto create(DisciplineDto dto) {
        String name = dto.name().trim();
        if (repository.existsByName(name)) {
            throw new BusinessRuleException("Дисциплина с таким названием уже существует");
        }
        Discipline discipline = new Discipline();
        discipline.setName(name);
        return DisciplineDto.from(repository.save(discipline));
    }

    @Transactional
    public DisciplineDto update(Integer id, DisciplineDto dto) {
        Discipline discipline = getEntity(id);
        String name = dto.name().trim();
        if (repository.existsByNameAndIdNot(name, id)) {
            throw new BusinessRuleException("Дисциплина с таким названием уже существует");
        }
        discipline.setName(name);
        return DisciplineDto.from(discipline);
    }

    @Transactional
    public void delete(Integer id) {
        repository.delete(getEntity(id));
        repository.flush();
    }
}