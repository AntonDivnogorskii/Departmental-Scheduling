package com.andi.SchedulePlanning.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Учебная нагрузка: дисциплина + вид занятий + преподаватель (+ группы). */
@Entity
@Table(name = "workload")
@Getter @Setter @NoArgsConstructor
public class Workload extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "discipline_id", nullable = false)
    private Discipline discipline;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_type_id", nullable = false)
    private LessonType lessonType;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;

    /** null: подойдёт любой тип аудитории. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "required_room_type_id")
    private RoomType requiredRoomType;

    @Column(name = "total_hours", nullable = false)
    private Integer totalHours;

    @Column(name = "hours_per_lesson", nullable = false)
    private Integer hoursPerLesson = 2;

    /** Группы нагрузки; для потока их несколько (таблица workload_group). */
    @ManyToMany
    @JoinTable(name = "workload_group",
            joinColumns = @JoinColumn(name = "workload_id"),
            inverseJoinColumns = @JoinColumn(name = "group_id"))
    private Set<StudentGroup> groups = new HashSet<>();

    /** Требования к оборудованию (обязательные и желательные). */
    @Setter(AccessLevel.NONE)
    @OneToMany(mappedBy = "workload", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WorkloadEquipment> equipmentRequirements = new ArrayList<>();

    public void addEquipmentRequirement(Equipment equipment, int quantity, boolean required) {
        equipmentRequirements.add(new WorkloadEquipment(this, equipment, quantity, required));
    }
}
