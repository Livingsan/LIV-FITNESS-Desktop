package org.example.fitlife.api.auth;

import org.example.fitlife.api.security.ApiIdentity;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthControllerAuthorizationTest {
    private final AuthService service = mock(AuthService.class);
    private final AuthController controller = new AuthController(service);

    @Test
    void memberProfileReadUsesAuthenticatedMemberIdOnly() {
        ApiIdentity authenticated = new ApiIdentity("member-a", "MEMBER", "login-a", "member-a-id");
        when(service.getOwnMember("member-a-id")).thenReturn(Map.of("id", "member-a-id"));

        Object result = controller.myProfile(authenticated);

        assertEquals(Map.of("id", "member-a-id"), result);
        verify(service).getOwnMember("member-a-id");
        assertRoleGuard("myProfile", "hasRole('MEMBER')");
    }

    @Test
    void memberProfileUpdateUsesAuthenticatedMemberIdNotRequestIdentity() {
        ApiIdentity authenticated = new ApiIdentity("member-a", "MEMBER", "login-a", "member-a-id");
        AuthRequests.ProfileUpdate request =
                new AuthRequests.ProfileUpdate("Member A", "123456789", "a@example.test", "", 30);

        controller.updateMyProfile(authenticated, request);

        verify(service).updateOwnMember("member-a-id", request);
        assertRoleGuard("updateMyProfile", "hasRole('MEMBER')");
    }

    @Test
    void memberPasswordResetIsAdminOnly() {
        assertRoleGuard("resetMemberPassword", "hasRole('ADMIN')");
    }

    // ── regression tests for the 403 bug ──────────────────────────────────────
    // Root cause: without a custom AuthenticationEntryPoint, Spring Security's
    // Http403ForbiddenEntryPoint fires for unauthenticated requests to protected
    // routes (anyRequest().authenticated()), returning HTTP 403 instead of 401.
    // This made a missing/expired token look identical to a role-authorisation
    // failure, hiding the real problem from the client.
    // Fix: SecurityConfiguration now registers a custom entry point that returns
    // 401 for missing/invalid tokens, keeping 403 strictly for authorisation
    // failures.

    @Test
    void myProfile_nullIdentity_throws403() {
        // Simulates @AuthenticationPrincipal resolving to null when no valid token
        // reaches the controller — the inline null guard catches it.
        var ex = assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> controller.myProfile(null));
        assertEquals(org.springframework.http.HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void myProfile_identityWithNullMemberId_throws403() {
        // A JWT was issued for a login account with no linked member profile.
        // The controller must reject this rather than pass null into the service.
        ApiIdentity noProfile = new ApiIdentity("orphan", "MEMBER", "login-x", null);
        var ex = assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> controller.myProfile(noProfile));
        assertEquals(org.springframework.http.HttpStatus.FORBIDDEN, ex.getStatusCode());
        verifyNoInteractions(service);
    }

    @Test
    void myProfile_validIdentity_returnsProfile() {
        // Happy-path: a properly authenticated member with a linked profile succeeds.
        ApiIdentity identity = new ApiIdentity("alice", "MEMBER", "loginA", "memberA");
        when(service.getOwnMember("memberA")).thenReturn(Map.of("id", "memberA", "fullName", "Alice"));

        Object profile = controller.myProfile(identity);

        assertEquals(Map.of("id", "memberA", "fullName", "Alice"), profile);
        verify(service).getOwnMember("memberA");
    }

    private void assertRoleGuard(String methodName, String expected) {
        Method method = java.util.Arrays.stream(AuthController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(methodName))
                .findFirst().orElseThrow();
        PreAuthorize guard = method.getAnnotation(PreAuthorize.class);
        assertNotNull(guard);
        assertEquals(expected, guard.value());
    }
}
