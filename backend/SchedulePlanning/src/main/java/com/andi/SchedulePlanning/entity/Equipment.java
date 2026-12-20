package com.andi.SchedulePlanning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Оборудование. portable = false: стационарное (привязывается к аудиториям),
 * portable = true: переносное, totalQuantity = сколько штук всего у кафедры.
 */
@Entity
@Table(name = "equipment")
@Getter @Setter @NoArgsConstructor
public class Equipment extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true)
    private String name;

    @Column(name = "is_portable", nullable = false)
    private boolean portable;

    @Column(name = "total_quantity")
    private Integer totalQuantity;
}