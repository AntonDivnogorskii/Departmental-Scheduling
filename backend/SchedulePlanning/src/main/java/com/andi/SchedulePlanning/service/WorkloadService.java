package com.andi.SchedulePlanning.service;

import com.andi.SchedulePlanning.dto.WorkloadDto;
import com.andi.SchedulePlanning.dto.WorkloadEquipmentDto;
import com.andi.SchedulePlanning.entity.Equipment;
import com.andi.SchedulePlanning.entity.StudentGroup;
import com.andi.SchedulePlanning.entity.Workload;
import com.andi.SchedulePlanning.entity.WorkloadEquipment;
import com.andi.SchedulePlanning.exception.BusinessRuleException;
import com.andi.SchedulePlanning.exception.NotFoundException;
import com.andi.SchedulePlanning.repository.WorkloadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkloadService {

    private static final Comparator<Workload> ORDER =
            Comparator.comparing((Workload w) -> w.getDiscipline().getName())
                    .thenComparing(Workload::getId);

    private final WorkloadRepository repository;
    private final DisciplineService disciplineService;
    private final LessonTypeService lessonTypeService;
    private final TeacherService teacherService;
    private final RoomTypeService roomTypeService;
    private final StudentGroupService studentGroupService;
    private final EquipmentService equipmentService;

    /** Фильтры необязательны и сочетаются: teacherId, groupId (в том числе группа в составе потока). */
    public List<WorkloadDto> findAll(Integer teacherId, Integer groupId) {
        List<Workload> workloads;
        if (teacherId != null) {
            workloads = repository.findAllByTeacherId(teacherId);
            if (groupId != null) {
                workloads = workloads.stream()
                        .filter(w -> w.getGroups().stream().anyMatch(g -> g.getId().equals(groupId)))
                        .toList();
            }
        } else if (groupId != null) {
            workloads = repository.findAllByGroupsId(groupId);
        } else {
            workloads = repository.findAllByOrderByDisciplineNameAscIdAsc();
        }
        return workloads.stream().sorted(ORDER).map(WorkloadDto::from).toList();
    }

    public WorkloadDto get(Integer id) {
        return WorkloadDto.from(getEntity(id));
    }

    public Workload getEntity(Integer id) {
        return repository.findWithDetailsById(id).orElseThrow(() -> NotFoundException.of("Нагрузка", id));
    }

    @Transactional
    public WorkloadDto create(WorkloadDto dto) {
        validate(dto);
        Workload workload = new Workload();
        apply(workload, dto);
        return WorkloadDto.from(repository.save(workload));
    }

    @Transactional
    public WorkloadDto update(Integer id, WorkloadDto dto) {
        Workload workload = getEntity(id);
        validate(dto);
        apply(workload, dto);
        return WorkloadDto.from(workload);
    }

    @Transactional
    public void delete(Integer id) {
        repository.delete(getEntity(id));
        repository.flush();
    }

    // ------------------------------------------------------------------

    /** Число занятий = total_hours / hours_per_lesson, поэтому часы должны делиться нацело. */
    private void validate(WorkloadDto dto) {
        if (dto.totalHours() % dto.hoursPerLesson() != 0) {
            throw new BusinessRuleException(
                    "Общее число часов (%d) должно делиться на число часов на одно занятие (%d) без остатка"
                            .formatted(dto.totalHours(), dto.hoursPerLesson()),
                    HttpStatus.BAD_REQUEST);
        }
    }

    private void apply(Workload workload, WorkloadDto dto) {
        workload.setDiscipline(disciplineService.getEntity(dto.disciplineId()));
        workload.setLessonType(lessonTypeService.getEntity(dto.lessonTypeId()));
        workload.setTeacher(teacherService.getEntity(dto.teacherId()));
        workload.setRequiredRoomType(dto.requiredRoomTypeId() != null
                ? roomTypeService.getEntity(dto.requiredRoomTypeId())
                : null);
        workload.setTotalHours(dto.totalHours());
        workload.setHoursPerLesson(dto.hoursPerLesson());
        syncGroups(workload, dto.groupIds());
        syncEquipment(workload, dto.equipment());
    }

    /** Приводит группы нагрузки к списку из запроса (повторы в списке игнорируются). */
    private void syncGroups(Workload workload, List<Integer> requestedIds) {
        Set<Integer> wanted = new LinkedHashSet<>(requestedIds);
        workload.getGroups().removeIf(g -> !wanted.contains(g.getId()));
        Set<Integer> present = workload.getGroups().stream()
                .map(StudentGroup::getId)
                .collect(Collectors.toSet());
        for (Integer groupId : wanted) {
            if (!present.contains(groupId)) {
                workload.getGroups().add(studentGroupService.getEntity(groupId));
            }
        }
    }

    /**
     * Приводит требования к оборудованию к списку из запроса: лишнее удаляет, у существующего
     * обновляет количество и признак «обязательно», недостающее добавляет
     * (очистить и добавить заново нельзя по той же причине, что и в RoomService).
     */
    private void syncEquipment(Workload workload, List<WorkloadEquipmentDto> requested) {
        Map<Integer, WorkloadEquipmentDto> wanted = new LinkedHashMap<>();
        if (requested != null) {
            for (WorkloadEquipmentDto item : requested) {
                if (wanted.put(item.equipmentId(), item) != null) {
                    throw new BusinessRuleException(
                            "Одно и то же оборудование указано в требованиях нагрузки дважды",
                            HttpStatus.BAD_REQUEST);
                }
            }
        }
        workload.getEquipmentRequirements().removeIf(r -> !wanted.containsKey(r.getEquipment().getId()));
        for (WorkloadEquipment requirement : workload.getEquipmentRequirements()) {
            WorkloadEquipmentDto item = wanted.remove(requirement.getEquipment().getId());
            checkQuantity(requirement.getEquipment(), item.quantity());
            requirement.setQuantity(item.quantity());
            requirement.setRequired(item.required());
        }
        // в wanted остались только новые позиции
        for (WorkloadEquipmentDto item : wanted.values()) {
            Equipment equipment = equipmentService.getEntity(item.equipmentId());
            checkQuantity(equipment, item.quantity());
            workload.addEquipmentRequirement(equipment, item.quantity(), item.required());
        }
    }

    /** Переносного оборудования у кафедры ограниченное число: больше его требовать бессмысленно. */
    private void checkQuantity(Equipment equipment, int quantity) {
        if (equipment.isPortable() && equipment.getTotalQuantity() != null
                && quantity > equipment.getTotalQuantity()) {
            throw new BusinessRuleException(
                    "Требуется %d шт. оборудования «%s», а у кафедры всего %d"
                            .formatted(quantity, equipment.getName(), equipment.getTotalQuantity()),
                    HttpStatus.BAD_REQUEST);
        }
    }
}