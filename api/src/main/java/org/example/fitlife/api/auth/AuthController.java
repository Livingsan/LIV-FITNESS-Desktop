package org.example.fitlife.api.auth;

import jakarta.validation.Valid;
import org.example.fitlife.api.security.ApiIdentity;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/auth/login")
    public AuthRequests.AuthResponse login(@Valid @RequestBody AuthRequests.Login request) {
        return auth.login(request);
    }

    @PostMapping("/auth/register")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public AuthRequests.Message register(@Valid @RequestBody AuthRequests.Register request) {
        auth.register(request);
        return new AuthRequests.Message("Registration successful.");
    }

    @GetMapping("/members/me")
    @PreAuthorize("hasRole('MEMBER')")
    public Object myProfile(@AuthenticationPrincipal ApiIdentity identity) {
        if (identity == null || identity.memberId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No member profile is linked.");
        }
        return auth.getOwnMember(identity.memberId());
    }

    @org.springframework.web.bind.annotation.PutMapping("/members/me")
    @PreAuthorize("hasRole('MEMBER')")
    public AuthRequests.Message updateMyProfile(@AuthenticationPrincipal ApiIdentity identity,
                                                 @Valid @RequestBody AuthRequests.ProfileUpdate request) {
        if (identity == null || identity.memberId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No member profile is linked.");
        }
        auth.updateOwnMember(identity.memberId(), request);
        return new AuthRequests.Message("Profile updated.");
    }

    @GetMapping("/health")
    public AuthRequests.Message health() {
        return new AuthRequests.Message("FitLife API is running.");
    }

    @org.springframework.web.bind.annotation.PostMapping("/admin/member-password-reset")
    @PreAuthorize("hasRole('ADMIN')")
    public AuthRequests.Message resetMemberPassword(@Valid @RequestBody AuthRequests.PasswordReset request) {
        auth.resetMemberPassword(request);
        return new AuthRequests.Message("Member password reset.");
    }
}
