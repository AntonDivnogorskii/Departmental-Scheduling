package com.andi.SchedulePlanning.repository;

import com.andi.SchedulePlanning.entity.StudentGroup;
import com.andi.SchedulePlanning.entity.enums.StudyForm;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentGroupRepository extends JpaRepository<StudentGroup, Integer> {

    List<StudentGroup> findAllByOrderByNameAsc();

    List<StudentGroup> findAllByStudyFormOrderByNameAsc(StudyForm studyForm);

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Integer id);
}
