package com.andi.SchedulePlanning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "room_type")
@Getter @Setter @NoArgsConstructor
public class RoomType extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true)
    private String name;
}
