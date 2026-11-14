package org.example.gymmanagementapp;

import java.util.List;

public final class ProgramApiService {
    public static String validateForPersistence(Program program) {
        if (program == null || program.getName() == null || program.getName().isBlank()) return "Program name is required.";
        if (program.getFee() < 0 || program.getMaxCapacity() < 1) return "Fee and capacity must be valid.";
        if (program.getStartDate() != null && program.getEndDate() != null
                && program.getEndDate().isBefore(program.getStartDate())) return "Program end date must not precede its start date.";
        for (int i = 0; i < program.getSchedules().size(); i++) {
            ProgramSchedule first = program.getSchedules().get(i);
            if (!first.isValidTimeRange() || first.getCapacity() < 1) return "Program schedule has invalid times or capacity.";
            for (int j = i + 1; j < program.getSchedules().size(); j++)
                if (first.overlapsWith(program.getSchedules().get(j))) return "Program schedule slots cannot overlap.";
        }
        return null;
    }
    private String collectionPath() { return SessionContext.isAdmin() ? "/api/admin/programs" : "/api/programs"; }
    public List<Program> findAll() { return FitlifeApiClient.getList(collectionPath(), Program.class, true); }
    public List<Program> findAllActive() {
        return FitlifeApiClient.getList("/api/programs", Program.class, false);
    }
    public Program findById(String id) {
        return findAll().stream().filter(p -> id != null && id.equals(p.getId())).findFirst().orElse(null);
    }
    public Program findByName(String name) {
        return findAll().stream().filter(p -> name != null && name.equalsIgnoreCase(p.getName())).findFirst().orElse(null);
    }
    public boolean save(Program program) {
        try { program.setId(FitlifeApiClient.postValue("/api/admin/programs", program, Program.class).getId()); return true; }
        catch (RuntimeException e) { return false; }
    }
    public boolean update(Program program) {
        try { FitlifeApiClient.putValue("/api/admin/programs/" + program.getId(), program, Program.class); return true; }
        catch (RuntimeException e) { return false; }
    }
    public boolean delete(String id) {
        try { FitlifeApiClient.deleteValue("/api/admin/programs/" + id); return true; }
        catch (RuntimeException e) { return false; }
    }
    public boolean deactivate(String id) {
        Program program = findById(id);
        if (program == null) return false;
        program.setStatus("INACTIVE");
        return update(program);
    }
    public boolean hasBookings(String name) {
        return FitlifeApiClient.getList("/api/admin/bookings", Booking.class, true).stream()
                .anyMatch(b -> name != null && name.equalsIgnoreCase(b.getProgram())
                        && !"CANCELLED".equalsIgnoreCase(b.getBookingStatus()));
    }
    public AvailabilityResult getAvailability(Program program) {
        if (program == null || program.getId() == null) return new AvailabilityResult();
        try {
            return FitlifeApiClient.getValue("/api/programs/" + program.getId() + "/availability/next",
                    AvailabilityResult.class, false);
        } catch (RuntimeException e) {
            return new AvailabilityResult();
        }
    }
    public int getAvailableSlots(Program program) { return getAvailability(program).remaining; }
    public long countTotalPrograms() { return findAll().size(); }
    public long countActivePrograms() { return findAll().stream().filter(Program::isActive).count(); }
}
