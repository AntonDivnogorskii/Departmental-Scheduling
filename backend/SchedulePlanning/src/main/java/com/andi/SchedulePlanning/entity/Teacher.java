package com.andi.SchedulePlanning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "teacher")
@Getter @Setter @NoArgsConstructor
public class Teacher extends BaseEntity {

    @Column(name = "full_name", nullable = false)
    private String fullName;
}
