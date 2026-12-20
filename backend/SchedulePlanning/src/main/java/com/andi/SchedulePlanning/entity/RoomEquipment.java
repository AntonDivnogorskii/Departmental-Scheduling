package com.andi.SchedulePlanning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "room_equipment")
@Getter @Setter @NoArgsConstructor
public class RoomEquipment {

    @EmbeddedId
    private RoomEquipmentId id = new RoomEquipmentId();

    @MapsId("roomId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id")
    private Room room;

    @MapsId("equipmentId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id")
    private Equipment equipment;

    @Column(name = "quantity", nullable = false)
    private Integer quantity = 1;

    public RoomEquipment(Room room, Equipment equipment, int quantity) {
        this.room = room;
        this.equipment = equipment;
        this.quantity = quantity;
    }
}