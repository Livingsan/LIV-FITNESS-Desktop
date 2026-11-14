package org.example.gymmanagementapp;

import java.util.List;

public final class StaffApiService {
    public List<Staff> findAll() {
        return FitlifeApiClient.getList("/api/admin/staff", Staff.class, true);
    }
    public List<Staff> findAllTrainers() {
        return FitlifeApiClient.getList("/api/admin/staff/trainers", Staff.class, true);
    }
    public Staff findById(String id) {
        return findAll().stream().filter(s -> id != null && id.equals(s.getId())).findFirst().orElse(null);
    }
    public boolean save(Staff staff) {
        try { staff.setId(FitlifeApiClient.postValue("/api/admin/staff", staff, Staff.class).getId()); return true; }
        catch (RuntimeException e) { return false; }
    }
    public boolean update(Staff staff) {
        try { FitlifeApiClient.putValue("/api/admin/staff/" + staff.getId(), staff, Staff.class); return true; }
        catch (RuntimeException e) { return false; }
    }
    public boolean delete(String id) {
        try { FitlifeApiClient.deleteValue("/api/admin/staff/" + id); return true; }
        catch (RuntimeException e) { return false; }
    }
    public boolean isTrainerAssignedToPrograms(String id, String name) {
        return FitlifeApiClient.getList("/api/admin/programs", Program.class, true).stream()
                .anyMatch(p -> (id != null && id.equals(p.getTrainerId())) || (name != null && name.equals(p.getTrainer())));
    }
    public long countTotalStaff() { return findAll().size(); }
}
