package com.andi.SchedulePlanning.repository;

import com.andi.SchedulePlanning.entity.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TeacherRepository extends JpaRepository<Teacher, Integer> {

    List<Teacher> findAllByOrderByFullNameAsc();
}