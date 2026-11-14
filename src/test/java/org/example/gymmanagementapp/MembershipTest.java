package org.example.gymmanagementapp;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class MembershipTest {
    @Test
    void retainsMembershipPricingAndTermRules() {
        LocalDate start = LocalDate.of(2026, 1, 31);
        assertEquals(LocalDate.of(2026, 4, 30), Membership.calculateEndDate(start, "QUARTERLY"));
        assertEquals(LocalDate.of(2027, 1, 31), Membership.calculateEndDate(start, "ANNUAL"));
        assertEquals(13_500.0, Membership.getDefaultPrice("QUARTERLY"));
        assertEquals(48_000.0, Membership.getDefaultPrice("ANNUAL"));
    }
}
