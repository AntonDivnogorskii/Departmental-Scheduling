package com.andi.SchedulePlanning.service;

import com.andi.SchedulePlanning.dto.SolverRunDto;
import com.andi.SchedulePlanning.entity.SolverRun;
import com.andi.SchedulePlanning.entity.enums.SolverStatus;
import com.andi.SchedulePlanning.exception.BusinessRuleException;
import com.andi.SchedulePlanning.exception.NotFoundException;
import com.andi.SchedulePlanning.repository.LessonRepository;
import com.andi.SchedulePlanning.repository.SolverRunRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

/**
 * Запуски расчёта (варианты расписания). Сам запуск алгоритма добавим вместе с пакетом solver/.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SolverRunService {

    private final SolverRunRepository repository;
    private final LessonRepository lessonRepository;
    private final JsonMapper jsonMapper;

    public List<SolverRunDto> findAll() {
        return repository.findAllByOrderByStartedAtDesc().stream().map(this::toDto).toList();
    }

    public SolverRunDto get(Integer id) {
        return toDto(getEntity(id));
    }

    public SolverRun getEntity(Integer id) {
        return repository.findById(id).orElseThrow(() -> NotFoundException.of("Запуск расчёта", id));
    }

    /** Утверждённым может быть только один запуск: прежний при этом перестаёт быть утверждённым. */
    @Transactional
    public SolverRunDto approve(Integer id) {
        SolverRun run = getEntity(id);
        if (run.isApproved()) {
            return toDto(run);
        }
        if (run.getStatus() != SolverStatus.FINISHED) {
            throw new BusinessRuleException("Утвердить можно только завершённый расчёт");
        }
        // NEW: в утверждённом варианте должна быть размещена вся нагрузка.
        if (lessonRepository.countBySolverRunIdAndLessonDateIsNull(id) > 0) {
            throw new BusinessRuleException("Сначала разместите все занятия варианта");
        }
        repository.findByApprovedTrue().ifPresent(previous -> previous.setApproved(false));
        // сначала снимаем признак у прежнего (частичный уникальный индекс в БД), потом ставим новый
        repository.flush();
        run.setApproved(true);
        return toDto(run);
    }

    /** Занятия запуска удаляются в БД каскадно. */
    @Transactional
    public void delete(Integer id) {
        SolverRun run = getEntity(id);
        if (run.isApproved()) {
            throw new BusinessRuleException(
                    "Нельзя удалить утверждённый запуск: сначала утвердите другой вариант расписания");
        }
        repository.delete(run);
        repository.flush();
    }

    private SolverRunDto toDto(SolverRun run) {
        return SolverRunDto.from(run, parseParams(run.getParams()),
                lessonRepository.countBySolverRunId(run.getId()),
                lessonRepository.countBySolverRunIdAndLessonDateIsNull(run.getId()));
    }

    private Map<String, Object> parseParams(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> params = jsonMapper.readValue(json, Map.class);
            return params;
        } catch (JacksonException e) {
            return Map.of();
        }
    }
}