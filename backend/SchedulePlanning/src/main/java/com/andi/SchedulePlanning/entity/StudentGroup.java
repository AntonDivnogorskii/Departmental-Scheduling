package com.andi.SchedulePlanning.entity;

import com.andi.SchedulePlanning.entity.enums.StudyForm;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "student_group")
@Getter @Setter @NoArgsConstructor
public class StudentGroup extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true)
    private String name;

    @Column(name = "size", nullable = false)
    private Integer size;

    @Convert(converter = StudyForm.DbConverter.class)
    @Column(name = "study_form", nullable = false)
    private StudyForm studyForm = StudyForm.FULL_TIME;
}
