package com.andi.SchedulePlanning.service;

import com.andi.SchedulePlanning.dto.RoomDto;
import com.andi.SchedulePlanning.dto.RoomEquipmentDto;
import com.andi.SchedulePlanning.entity.Room;
import com.andi.SchedulePlanning.entity.RoomEquipment;
import com.andi.SchedulePlanning.exception.BusinessRuleException;
import com.andi.SchedulePlanning.exception.NotFoundException;
import com.andi.SchedulePlanning.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoomService {

    private final RoomRepository repository;
    private final BuildingService buildingService;
    private final RoomTypeService roomTypeService;
    private final EquipmentService equipmentService;

    public List<RoomDto> findAll() {
        return repository.findAllByOrderByBuildingNameAscNumberAsc().stream().map(RoomDto::from).toList();
    }

    public RoomDto get(Integer id) {
        return RoomDto.from(getEntity(id));
    }

    public Room getEntity(Integer id) {
        return repository.findById(id).orElseThrow(() -> NotFoundException.of("Аудитория", id));
    }

    @Transactional
    public RoomDto create(RoomDto dto) {
        String number = dto.number().trim();
        if (repository.existsByBuildingIdAndNumber(dto.buildingId(), number)) {
            throw new BusinessRuleException("Аудитория с таким номером в этом корпусе уже существует");
        }
        Room room = new Room();
        apply(room, dto);
        return RoomDto.from(repository.save(room));
    }

    @Transactional
    public RoomDto update(Integer id, RoomDto dto) {
        Room room = getEntity(id);
        String number = dto.number().trim();
        if (repository.existsByBuildingIdAndNumberAndIdNot(dto.buildingId(), number, id)) {
            throw new BusinessRuleException("Аудитория с таким номером в этом корпусе уже существует");
        }
        apply(room, dto);
        return RoomDto.from(room);
    }

    @Transactional
    public void delete(Integer id) {
        repository.delete(getEntity(id));
        repository.flush();
    }

    private void apply(Room room, RoomDto dto) {
        room.setBuilding(buildingService.getEntity(dto.buildingId()));
        room.setRoomType(roomTypeService.getEntity(dto.roomTypeId()));
        room.setNumber(dto.number().trim());
        room.setCapacity(dto.capacity());
        syncEquipment(room, dto.equipment());
    }

    /**
     * Приводит оборудование аудитории к списку из запроса: лишнее удаляет, у существующего
     * обновляет количество, недостающее добавляет. Очистить список и добавить заново нельзя:
     * Hibernate выполнит INSERT раньше DELETE, и составной ключ (room_id, equipment_id)
     * совпадёт с ещё не удалённой строкой.
     */
    private void syncEquipment(Room room, List<RoomEquipmentDto> requested) {
        Map<Integer, Integer> wanted = new LinkedHashMap<>();
        if (requested != null) {
            for (RoomEquipmentDto item : requested) {
                if (wanted.put(item.equipmentId(), item.quantity()) != null) {
                    throw new BusinessRuleException(
                            "Одно и то же оборудование указано в аудитории дважды", HttpStatus.BAD_REQUEST);
                }
            }
        }
        room.getEquipment().removeIf(re -> !wanted.containsKey(re.getEquipment().getId()));
        for (RoomEquipment re : room.getEquipment()) {
            re.setQuantity(wanted.remove(re.getEquipment().getId()));
        }
        // в wanted остались только новые позиции
        wanted.forEach((equipmentId, quantity) ->
                room.addEquipment(equipmentService.getEntity(equipmentId), quantity));
    }
}