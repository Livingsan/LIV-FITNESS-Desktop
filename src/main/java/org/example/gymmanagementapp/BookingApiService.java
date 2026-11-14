package org.example.gymmanagementapp;

import java.time.LocalDate;
import java.util.List;

public final class BookingApiService {
    public List<Booking> findAll() {
        return FitlifeApiClient.getList(SessionContext.isAdmin() ? "/api/admin/bookings" : "/api/bookings/mine", Booking.class, true);
    }
    public List<Booking> findByMemberId(String ignored) {
        List<Booking> rows = findAll();
        return SessionContext.isAdmin() ? rows.stream().filter(b -> ignored != null && ignored.equals(b.getMemberId())).toList() : rows;
    }
    public boolean isCapacityReached(String programName, LocalDate date) {
        Program program = new ProgramApiService().findByName(programName);
        return program == null || availability(program, date, null, null);
    }
    public boolean isCapacityReached(String programName, LocalDate date, String slot) {
        Program program = new ProgramApiService().findByName(programName);
        return program == null || availability(program, date, slot, null);
    }
    public boolean isCapacityReached(String id, String name, LocalDate date, String slot, String excluded) {
        Program program = id == null ? null : new ProgramApiService().findById(id);
        if (program == null && name != null) program = new ProgramApiService().findByName(name);
        return program == null || availability(program, date, slot, excluded);
    }
    private boolean availability(Program program, LocalDate date, String slot, String excluded) {
        if (date == null) return true;
        try {
            String query = "?date=" + java.net.URLEncoder.encode(date.toString(), java.nio.charset.StandardCharsets.UTF_8);
            if (slot != null) query += "&timeSlot=" + java.net.URLEncoder.encode(slot, java.nio.charset.StandardCharsets.UTF_8);
            if (excluded != null) query += "&excludeBookingId=" + java.net.URLEncoder.encode(excluded, java.nio.charset.StandardCharsets.UTF_8);
            AvailabilityResult result = FitlifeApiClient.getValue("/api/programs/" + program.getId() + "/availability" + query,
                    AvailabilityResult.class, false);
            return !result.available;
        } catch (RuntimeException e) { return true; }
    }
    public boolean hasDuplicateBooking(String memberId, String memberName, String programId, String programName,
                                       LocalDate date, String slot, String ignoredBookingId) {
        return findAll().stream().anyMatch(b -> !"CANCELLED".equalsIgnoreCase(b.getBookingStatus())
                && date != null && date.equals(b.getStartDate()) && slot != null && slot.equals(b.getTimeSlot())
                && ((memberId != null && memberId.equals(b.getMemberId())) || memberName.equals(b.getFullName()))
                && ((programId != null && programId.equals(b.getProgramId())) || programName.equals(b.getProgram()))
                && (ignoredBookingId == null || !ignoredBookingId.equals(b.getId())));
    }
    public boolean save(Booking booking) {
        try {
            if (booking.getProgramId() == null) {
                Program p = new ProgramApiService().findByName(booking.getProgram());
                if (p == null) return false;
                booking.setProgramId(p.getId());
                booking.setTrainer(p.getTrainer());
            }
            booking.setId(FitlifeApiClient.postValue("/api/bookings", booking, Booking.class).getId());
            return true;
        } catch (RuntimeException e) { return false; }
    }
    public boolean update(Booking booking) {
        try {
            String route = SessionContext.isAdmin() ? "/api/admin/bookings/" + booking.getId() : "/api/bookings/" + booking.getId();
            FitlifeApiClient.putValue(route, booking, Booking.class);
            return true;
        } catch (RuntimeException e) { return false; }
    }
    public boolean delete(String id) {
        try {
            FitlifeApiClient.deleteValue((SessionContext.isAdmin() ? "/api/admin/bookings/" : "/api/bookings/") + id);
            return true;
        } catch (RuntimeException e) { return false; }
    }
    public boolean cancel(String id) {
        try {
            if (SessionContext.isAdmin())
                FitlifeApiClient.putValue("/api/admin/bookings/" + id, java.util.Map.of("bookingStatus", "CANCELLED"), Booking.class);
            else
                FitlifeApiClient.deleteValue("/api/bookings/" + id);
            return true;
        } catch (RuntimeException e) { return false; }
    }
    public long countTotalBookings() { return findAll().size(); }
    public long countConfirmedBookings() { return findAll().stream().filter(Booking::isConfirmed).count(); }
    public double calculateTotalRevenue() { return findAll().stream().mapToDouble(Booking::getAmountPaid).sum(); }
}
