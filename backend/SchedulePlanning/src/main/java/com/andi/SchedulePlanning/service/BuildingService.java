package com.andi.SchedulePlanning.service;

import com.andi.SchedulePlanning.dto.BuildingDto;
import com.andi.SchedulePlanning.entity.Building;
import com.andi.SchedulePlanning.exception.BusinessRuleException;
import com.andi.SchedulePlanning.exception.NotFoundException;
import com.andi.SchedulePlanning.repository.BuildingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BuildingService {

    private final BuildingRepository repository;

    public List<BuildingDto> findAll() {
        return repository.findAllByOrderByNameAsc().stream().map(BuildingDto::from).toList();
    }

    public BuildingDto get(Integer id) {
        return BuildingDto.from(getEntity(id));
    }

    public Building getEntity(Integer id) {
        return repository.findById(id).orElseThrow(() -> NotFoundException.of("Корпус", id));
    }

    @Transactional
    public BuildingDto create(BuildingDto dto) {
        String name = dto.name().trim();
        if (repository.existsByName(name)) {
            throw new BusinessRuleException("Корпус с таким названием уже существует");
        }
        Building building = new Building();
        building.setName(name);
        return BuildingDto.from(repository.save(building));
    }

    @Transactional
    public BuildingDto update(Integer id, BuildingDto dto) {
        Building building = getEntity(id);
        String name = dto.name().trim();
        if (repository.existsByNameAndIdNot(name, id)) {
            throw new BusinessRuleException("Корпус с таким названием уже существует");
        }
        building.setName(name);
        return BuildingDto.from(building);
    }

    @Transactional
    public void delete(Integer id) {
        repository.delete(getEntity(id));
        repository.flush();
    }
}