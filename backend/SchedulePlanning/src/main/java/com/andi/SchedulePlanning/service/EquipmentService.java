package com.andi.SchedulePlanning.service;

import com.andi.SchedulePlanning.dto.EquipmentDto;
import com.andi.SchedulePlanning.entity.Equipment;
import com.andi.SchedulePlanning.exception.BusinessRuleException;
import com.andi.SchedulePlanning.exception.NotFoundException;
import com.andi.SchedulePlanning.repository.EquipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EquipmentService {

    private final EquipmentRepository repository;

    public List<EquipmentDto> findAll() {
        return repository.findAllByOrderByNameAsc().stream().map(EquipmentDto::from).toList();
    }

    public EquipmentDto get(Integer id) {
        return EquipmentDto.from(getEntity(id));
    }

    public Equipment getEntity(Integer id) {
        return repository.findById(id).orElseThrow(() -> NotFoundException.of("Оборудование", id));
    }

    @Transactional
    public EquipmentDto create(EquipmentDto dto) {
        if (repository.existsByName(dto.name().trim())) {
            throw new BusinessRuleException("Оборудование с таким названием уже существует");
        }
        Equipment equipment = new Equipment();
        apply(equipment, dto);
        return EquipmentDto.from(repository.save(equipment));
    }

    @Transactional
    public EquipmentDto update(Integer id, EquipmentDto dto) {
        Equipment equipment = getEntity(id);
        if (repository.existsByNameAndIdNot(dto.name().trim(), id)) {
            throw new BusinessRuleException("Оборудование с таким названием уже существует");
        }
        apply(equipment, dto);
        return EquipmentDto.from(equipment);
    }

    @Transactional
    public void delete(Integer id) {
        repository.delete(getEntity(id));
        repository.flush();
    }

    /**
     * Переносное оборудование: общее количество обязательно (ограничение БД).
     * Стационарное: количество не хранится, оно задаётся при привязке к аудиториям.
     */
    private void apply(Equipment equipment, EquipmentDto dto) {
        if (dto.portable() && dto.totalQuantity() == null) {
            throw new BusinessRuleException(
                    "Для переносного оборудования укажите общее количество", HttpStatus.BAD_REQUEST);
        }
        equipment.setName(dto.name().trim());
        equipment.setPortable(dto.portable());
        equipment.setTotalQuantity(dto.portable() ? dto.totalQuantity() : null);
    }
}