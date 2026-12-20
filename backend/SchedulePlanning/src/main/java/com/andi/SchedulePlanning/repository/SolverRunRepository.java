package com.andi.SchedulePlanning.repository;

import com.andi.SchedulePlanning.entity.SolverRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SolverRunRepository extends JpaRepository<SolverRun, Integer> {

    List<SolverRun> findAllByOrderByStartedAtDesc();

    /** Утверждённый запуск (в БД он может быть только один: частичный уникальный индекс). */
    Optional<SolverRun> findByApprovedTrue();
}
