package com.fieldops.organisation;

import com.fieldops.common.BaseEntity;
import com.fieldops.workorder.WorkOrderPriority;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "organisations")
public class Organisation extends BaseEntity {

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_priority", nullable = false, length = 20)
    private WorkOrderPriority defaultPriority = WorkOrderPriority.MEDIUM;

    @Column(name = "default_due_days", nullable = false)
    private int defaultDueDays = 7;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public WorkOrderPriority getDefaultPriority() {
        return defaultPriority;
    }

    public void setDefaultPriority(WorkOrderPriority defaultPriority) {
        this.defaultPriority = defaultPriority;
    }

    public int getDefaultDueDays() {
        return defaultDueDays;
    }

    public void setDefaultDueDays(int defaultDueDays) {
        this.defaultDueDays = defaultDueDays;
    }
}
