package com.andi.SchedulePlanning.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Embeddable
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode
public class WorkloadEquipmentId implements Serializable {

    @Column(name = "workload_id")
    private Integer workloadId;

    @Column(name = "equipment_id")
    private Integer equipmentId;
}
