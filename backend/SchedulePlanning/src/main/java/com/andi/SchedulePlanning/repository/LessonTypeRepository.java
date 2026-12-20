package com.andi.SchedulePlanning.repository;

import com.andi.SchedulePlanning.entity.LessonType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LessonTypeRepository extends JpaRepository<LessonType, Integer> {

    List<LessonType> findAllByOrderByNameAsc();

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Integer id);
}
