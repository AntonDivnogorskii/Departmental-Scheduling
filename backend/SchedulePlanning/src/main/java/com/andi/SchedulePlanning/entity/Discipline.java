package com.andi.SchedulePlanning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "discipline")
@Getter @Setter @NoArgsConstructor
public class Discipline extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true)
    private String name;
}
