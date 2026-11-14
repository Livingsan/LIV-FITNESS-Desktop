package org.example.gymmanagementapp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProgramScheduleTest {
    @Test
    void rejectsInvalidAndOverlappingProgramSchedulesBeforeSendingThemToApi() {
        Program program = new Program();
        program.setName("Strength");
        program.setSchedules(java.util.List.of(
                new ProgramSchedule("Monday", "06:00 PM", "07:00 PM", 10),
                new ProgramSchedule("Monday", "06:30 PM", "07:30 PM", 10)));

        assertEquals("Program schedule slots cannot overlap.", ProgramApiService.validateForPersistence(program));
    }

    @Test
    void validatesTheScheduleTimeRangeAndCapacity() {
        Program program = new Program();
        program.setName("Strength");
        program.setSchedules(java.util.List.of(new ProgramSchedule("Monday", "08:00 PM", "07:00 PM", 0)));

        assertEquals("Program schedule has invalid times or capacity.", ProgramApiService.validateForPersistence(program));
    }
}
