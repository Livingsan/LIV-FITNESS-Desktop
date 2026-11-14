package org.example.fitlife.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Regression tests for BearerTokenFilter — specifically proving that
 * requests without a token are NOT rejected at the filter level (the filter
 * passes them through unauthenticated), leaving the rejection to Spring
 * Security's ExceptionTranslationFilter + the custom AuthenticationEntryPoint
 * that now returns HTTP 401 instead of the default 403.
 */
class BearerTokenFilterTest {

    private final JwtTokenService tokens = new JwtTokenService(
            new JwtSettings("regression-test-secret-long-enough-for-hmacsha256", 3600),
            new ObjectMapper());
    private final BearerTokenFilter filter = new BearerTokenFilter(tokens);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * A request with no Authorization header must pass through the filter
     * without setting any Authentication in the SecurityContext.
     * The downstream SecurityFilterChain (anyRequest().authenticated()) then
     * invokes the 401 AuthenticationEntryPoint — NOT the old 403 one.
     */
    @Test
    void noAuthorizationHeader_passesThrough_noAuthenticationSet() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/members/me");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(request, response, chain);

        verify(chain).doFilter(request, response);                    // filter did not short-circuit
        assertEquals(200, response.getStatus());                      // filter itself did not send an error
        assertNull(SecurityContextHolder.getContext().getAuthentication()); // no authentication set
    }

    /**
     * A request with a valid bearer token must set Authentication correctly so
     * that the subsequent @PreAuthorize("hasRole('MEMBER')") passes.
     */
    @Test
    void validBearerToken_setsAuthentication() throws Exception {
        ApiIdentity identity = new ApiIdentity("alice", "MEMBER", "login1", "member1");
        String token = tokens.issue(identity);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/members/me");
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(request, response, chain);

        verify(chain).doFilter(request, response);
        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertTrue(auth.isAuthenticated());
        assertEquals("alice", ((ApiIdentity) auth.getPrincipal()).username());
        assertTrue(auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MEMBER")));
    }

    /**
     * A request with a tampered (invalid) bearer token must receive HTTP 401
     * from the filter, and the filter chain must NOT continue.
     */
    @Test
    void invalidBearerToken_returns401_andDoesNotContinue() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/members/me");
        request.addHeader("Authorization", "Bearer invalid.token.here");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(request, response, chain);

        verifyNoInteractions(chain);                                  // chain was NOT called
        assertEquals(HttpServletResponse.SC_UNAUTHORIZED, response.getStatus()); // 401
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
