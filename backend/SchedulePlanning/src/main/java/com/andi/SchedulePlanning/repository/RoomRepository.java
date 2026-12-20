package com.andi.SchedulePlanning.repository;

import com.andi.SchedulePlanning.entity.Room;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Integer> {

    /** Список аудиторий: корпус и тип подтягиваются сразу, оборудование: пачками. */
    @EntityGraph(attributePaths = {"building", "roomType"})
    List<Room> findAllByOrderByBuildingNameAscNumberAsc();

    /** Уникальность (корпус, номер) из БД. */
    boolean existsByBuildingIdAndNumber(Integer buildingId, String number);

    boolean existsByBuildingIdAndNumberAndIdNot(Integer buildingId, String number, Integer id);
}
