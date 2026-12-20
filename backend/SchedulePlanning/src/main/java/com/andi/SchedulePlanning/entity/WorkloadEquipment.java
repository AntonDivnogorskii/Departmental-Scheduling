package com.andi.SchedulePlanning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Требование нагрузки к оборудованию. required = true: жёсткое, false: желательное (мягкое). */
@Entity
@Table(name = "workload_equipment")
@Getter @Setter @NoArgsConstructor
public class WorkloadEquipment {

    @EmbeddedId
    private WorkloadEquipmentId id = new WorkloadEquipmentId();

    @MapsId("workloadId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workload_id")
    private Workload workload;

    @MapsId("equipmentId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id")
    private Equipment equipment;

    @Column(name = "quantity", nullable = false)
    private Integer quantity = 1;

    @Column(name = "is_required", nullable = false)
    private boolean required;

    public WorkloadEquipment(Workload workload, Equipment equipment, int quantity, boolean required) {
        this.workload = workload;
        this.equipment = equipment;
        this.quantity = quantity;
        this.required = required;
    }
}
