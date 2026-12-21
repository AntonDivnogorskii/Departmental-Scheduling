package com.andi.SchedulePlanning.service;

import com.andi.SchedulePlanning.dto.TeacherDto;
import com.andi.SchedulePlanning.entity.Teacher;
import com.andi.SchedulePlanning.exception.NotFoundException;
import com.andi.SchedulePlanning.repository.TeacherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeacherService {

    private final TeacherRepository repository;

    public List<TeacherDto> findAll() {
        return repository.findAllByOrderByFullNameAsc().stream().map(TeacherDto::from).toList();
    }

    public TeacherDto get(Integer id) {
        return TeacherDto.from(getEntity(id));
    }

    public Teacher getEntity(Integer id) {
        return repository.findById(id).orElseThrow(() -> NotFoundException.of("Преподаватель", id));
    }

    @Transactional
    public TeacherDto create(TeacherDto dto) {
        Teacher teacher = new Teacher();
        teacher.setFullName(dto.fullName().trim());
        return TeacherDto.from(repository.save(teacher));
    }

    @Transactional
    public TeacherDto update(Integer id, TeacherDto dto) {
        Teacher teacher = getEntity(id);
        teacher.setFullName(dto.fullName().trim());
        return TeacherDto.from(teacher);
    }

    @Transactional
    public void delete(Integer id) {
        repository.delete(getEntity(id));
        repository.flush();
    }
}