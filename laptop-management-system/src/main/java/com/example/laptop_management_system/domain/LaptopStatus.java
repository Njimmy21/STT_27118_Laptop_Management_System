package com.example.laptop_management_system.domain;

import java.util.EnumSet;
import java.util.Set;

public enum LaptopStatus {
    AVAILABLE, ASSIGNED, UNDER_REPAIR, LOST, RETIRED;

    public Set<LaptopStatus> allowedNext() {
        return switch (this) {
            case AVAILABLE -> EnumSet.of(ASSIGNED, UNDER_REPAIR, LOST, RETIRED);
            case ASSIGNED -> EnumSet.of(AVAILABLE, UNDER_REPAIR, LOST);
            case UNDER_REPAIR -> EnumSet.of(AVAILABLE, RETIRED);
            case LOST -> EnumSet.of(AVAILABLE, RETIRED);
            case RETIRED -> EnumSet.noneOf(LaptopStatus.class);
        };
    }

    public boolean canTransitionTo(LaptopStatus next) {
        return allowedNext().contains(next);
    }
}