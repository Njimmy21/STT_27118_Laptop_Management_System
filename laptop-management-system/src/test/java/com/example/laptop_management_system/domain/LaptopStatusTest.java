package com.example.laptop_management_system.domain;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LaptopStatusTest {

    @Test
    @DisplayName("UT-01 AVAILABLE can move to ASSIGNED, UNDER_REPAIR, LOST and RETIRED")
    void availableTransitions() {
        assertEquals(
                EnumSet.of(LaptopStatus.ASSIGNED, LaptopStatus.UNDER_REPAIR, LaptopStatus.LOST, LaptopStatus.RETIRED),
                LaptopStatus.AVAILABLE.allowedNext());
    }

    @Test
    @DisplayName("UT-02 ASSIGNED, UNDER_REPAIR and LOST allow only their defined next statuses")
    void otherTransitions() {
        assertEquals(EnumSet.of(LaptopStatus.AVAILABLE, LaptopStatus.UNDER_REPAIR, LaptopStatus.LOST),
                LaptopStatus.ASSIGNED.allowedNext());
        assertEquals(EnumSet.of(LaptopStatus.AVAILABLE, LaptopStatus.RETIRED),
                LaptopStatus.UNDER_REPAIR.allowedNext());
        assertEquals(EnumSet.of(LaptopStatus.AVAILABLE, LaptopStatus.RETIRED),
                LaptopStatus.LOST.allowedNext());
    }

    @Test
    @DisplayName("UT-03 RETIRED is final: no status can follow it")
    void retiredIsFinal() {
        assertTrue(LaptopStatus.RETIRED.allowedNext().isEmpty());
        for (LaptopStatus next : LaptopStatus.values()) {
            assertFalse(LaptopStatus.RETIRED.canTransitionTo(next));
        }
    }

    @Test
    @DisplayName("UT-04 Disallowed pairs are rejected")
    void disallowedPairs() {
        assertFalse(LaptopStatus.ASSIGNED.canTransitionTo(LaptopStatus.RETIRED));
        assertFalse(LaptopStatus.UNDER_REPAIR.canTransitionTo(LaptopStatus.ASSIGNED));
        assertFalse(LaptopStatus.LOST.canTransitionTo(LaptopStatus.ASSIGNED));
        assertFalse(LaptopStatus.AVAILABLE.canTransitionTo(LaptopStatus.AVAILABLE));
    }
}