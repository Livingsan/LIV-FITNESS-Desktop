package org.example.gymmanagementapp;

public final class MemberProfileApiService {
    public record ProfileUpdate(String fullName, String contactNumber, String email, String address, Integer age) { }
    public record ApiMessage(String message) { }

    public Member load() {
        return FitlifeApiClient.getValue("/api/members/me", Member.class, true);
    }
    public void update(ProfileUpdate request) {
        FitlifeApiClient.putValue("/api/members/me", request, ApiMessage.class);
    }
}
