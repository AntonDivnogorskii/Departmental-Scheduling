package com.andi.SchedulePlanning.service;

import com.andi.SchedulePlanning.dto.StudentGroupDto;
import com.andi.SchedulePlanning.entity.StudentGroup;
import com.andi.SchedulePlanning.entity.enums.StudyForm;
import com.andi.SchedulePlanning.exception.BusinessRuleException;
import com.andi.SchedulePlanning.exception.NotFoundException;
import com.andi.SchedulePlanning.repository.StudentGroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudentGroupService {

    private final StudentGroupRepository repository;

    /** studyForm = null: все группы. */
    public List<StudentGroupDto> findAll(StudyForm studyForm) {
        List<StudentGroup> groups = studyForm == null
                ? repository.findAllByOrderByNameAsc()
                : repository.findAllByStudyFormOrderByNameAsc(studyForm);
        return groups.stream().map(StudentGroupDto::from).toList();
    }

    public StudentGroupDto get(Integer id) {
        return StudentGroupDto.from(getEntity(id));
    }

    public StudentGroup getEntity(Integer id) {
        return repository.findById(id).orElseThrow(() -> NotFoundException.of("Группа", id));
    }

    @Transactional
    public StudentGroupDto create(StudentGroupDto dto) {
        String name = dto.name().trim();
        if (repository.existsByName(name)) {
            throw new BusinessRuleException("Группа с таким названием уже существует");
        }
        StudentGroup group = new StudentGroup();
        apply(group, dto);
        return StudentGroupDto.from(repository.save(group));
    }

    @Transactional
    public StudentGroupDto update(Integer id, StudentGroupDto dto) {
        StudentGroup group = getEntity(id);
        if (repository.existsByNameAndIdNot(dto.name().trim(), id)) {
            throw new BusinessRuleException("Группа с таким названием уже существует");
        }
        apply(group, dto);
        return StudentGroupDto.from(group);
    }

    @Transactional
    public void delete(Integer id) {
        repository.delete(getEntity(id));
        repository.flush();
    }

    private void apply(StudentGroup group, StudentGroupDto dto) {
        group.setName(dto.name().trim());
        group.setSize(dto.size());
        group.setStudyForm(dto.studyForm());
    }
}