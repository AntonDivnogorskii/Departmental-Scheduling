package com.andi.SchedulePlanning.repository;

import com.andi.SchedulePlanning.entity.Workload;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkloadRepository extends JpaRepository<Workload, Integer> {

    @EntityGraph(attributePaths = {"discipline", "lessonType", "teacher", "requiredRoomType"})
    List<Workload> findAllByOrderByDisciplineNameAscIdAsc();

    @EntityGraph(attributePaths = {"discipline", "lessonType", "teacher", "requiredRoomType"})
    Optional<Workload> findWithDetailsById(Integer id);

    @EntityGraph(attributePaths = {"discipline", "lessonType", "teacher", "requiredRoomType"})
    List<Workload> findAllByTeacherId(Integer teacherId);

    /** Нагрузка конкретной группы (в том числе в составе потока). */
    @EntityGraph(attributePaths = {"discipline", "lessonType", "teacher", "requiredRoomType"})
    List<Workload> findAllByGroupsId(Integer groupId);
}
