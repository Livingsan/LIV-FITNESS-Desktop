package org.example.gymmanagementapp;

import java.util.List;

public final class MemberApiService {
    public List<Member> findAll() {
        return FitlifeApiClient.getList("/api/admin/members", Member.class, true);
    }
    public Member findById(String id) {
        return findAll().stream().filter(m -> id != null && id.equals(m.getId())).findFirst().orElse(null);
    }
    public Member findByEmail(String email) {
        if (email == null) return null;
        return findAll().stream().filter(m -> email.equalsIgnoreCase(m.getEmail())).findFirst().orElse(null);
    }
    public Member findByUsername(String username) {
        if (username == null) return null;
        return findAll().stream().filter(m -> username.equalsIgnoreCase(m.getUsername())).findFirst().orElse(null);
    }
    public boolean save(Member member) {
        try {
            Member saved = FitlifeApiClient.postValue("/api/admin/members", member, Member.class);
            member.setId(saved.getId());
            return true;
        } catch (RuntimeException e) { return false; }
    }
    public boolean update(Member member) {
        try {
            Member saved = FitlifeApiClient.putValue("/api/admin/members/" + member.getId(), member, Member.class);
            member.setId(saved.getId());
            return true;
        } catch (RuntimeException e) { return false; }
    }
    public boolean delete(String id) {
        try { FitlifeApiClient.deleteValue("/api/admin/members/" + id); return true; }
        catch (RuntimeException e) { return false; }
    }
    public boolean deactivate(String id) {
        Member member = findById(id);
        if (member == null) return false;
        member.setStatus("SUSPENDED");
        return update(member);
    }
    public boolean hasBookings(String id, String name) {
        return FitlifeApiClient.getList("/api/admin/bookings", Booking.class, true).stream()
                .anyMatch(b -> !"CANCELLED".equalsIgnoreCase(b.getBookingStatus())
                        && ((id != null && id.equals(b.getMemberId())) || (name != null && name.equals(b.getFullName()))));
    }
    public long countTotalMembers() { return findAll().size(); }
    public long countActiveMembers() { return findAll().stream().filter(Member::isActive).count(); }
}
