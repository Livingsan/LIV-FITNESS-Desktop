package org.example.gymmanagementapp;

import java.util.List;

public final class MembershipApiService {
    public Membership findLatestByMemberId(String memberId) {
        return findByMemberId(memberId).stream()
                .sorted(java.util.Comparator.comparing(Membership::getStartDate,
                        java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())))
                .findFirst().orElse(null);
    }
    public List<Membership> findByMemberId(String memberId) {
        if (!SessionContext.isAdmin()) return FitlifeApiClient.getList("/api/members/me/memberships", Membership.class, true);
        return FitlifeApiClient.getList("/api/admin/memberships", Membership.class, true).stream()
                .filter(m -> memberId != null && memberId.equals(m.getMemberId())).toList();
    }
    public List<Membership> findAll() {
        return FitlifeApiClient.getList("/api/admin/memberships", Membership.class, true);
    }
    public boolean save(Membership membership) {
        try {
            String route = "/api/admin/members/" + membership.getMemberId() + "/memberships";
            membership.setId(FitlifeApiClient.postValue(route, membership, Membership.class).getId());
            return true;
        } catch (RuntimeException e) { return false; }
    }
    public boolean update(Membership membership) {
        try {
            FitlifeApiClient.putValue("/api/admin/memberships/" + membership.getId(), membership, Membership.class);
            return true;
        } catch (RuntimeException e) { return false; }
    }
    public boolean delete(String id) {
        try { FitlifeApiClient.deleteValue("/api/admin/memberships/" + id); return true; }
        catch (RuntimeException e) { return false; }
    }
}
