package org.example.fitlife.api.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthRequests {
    private AuthRequests() {}

    public record Login(@NotBlank @Size(max = 100) String username, @NotBlank @Size(max = 200) String password) {}

    public record Register(
            @NotBlank @Size(min = 3, max = 100) String username,
            @NotBlank @Size(min = 10, max = 200) String password,
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 30) String contactNumber,
            @Size(max = 500) String address) {}

    public record ProfileUpdate(
            @NotBlank @Size(max = 200) String fullName,
            @NotBlank @Size(max = 30) String contactNumber,
            @NotBlank @Email @Size(max = 254) String email,
            @Size(max = 500) String address,
            @jakarta.validation.constraints.Min(10) @jakarta.validation.constraints.Max(120) Integer age) {}

    public record PasswordReset(@NotBlank String loginId,
                                @NotBlank @Size(min = 12, max = 200) String newPassword) {}

    public record AuthResponse(String token, String username, String role, String loginId, String memberId) {}
    public record Message(String message) {}
}
