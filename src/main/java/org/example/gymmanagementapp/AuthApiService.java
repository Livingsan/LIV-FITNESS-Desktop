package org.example.gymmanagementapp;

public final class AuthApiService {
    public record LoginRequest(String username, String password) { }
    public record LoginResponse(String token, String username, String role, String loginId, String memberId) { }
    public record RegistrationRequest(String username, String password, String firstName, String lastName,
                                      String email, String contactNumber, String address) { }
    public record ApiMessage(String message) { }

    public LoginResponse login(String username, String password) {
        return FitlifeApiClient.postPublicValue("/api/auth/login", new LoginRequest(username, password), LoginResponse.class);
    }
    public ApiMessage register(RegistrationRequest request) {
        return FitlifeApiClient.postPublicValue("/api/auth/register", request, ApiMessage.class);
    }
}
