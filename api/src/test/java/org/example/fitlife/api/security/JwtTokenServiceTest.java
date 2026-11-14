package org.example.fitlife.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenServiceTest {
    private final JwtTokenService tokens =
            new JwtTokenService(new JwtSettings(
                    java.util.UUID.randomUUID() + java.util.UUID.randomUUID().toString(), 3600), new ObjectMapper());

    @Test
    void verifiesSignedMemberTokenAndIdentityClaims() {
        ApiIdentity identity = new ApiIdentity("alice", "MEMBER", "login123", "member456");

        ApiIdentity verified = tokens.verify(tokens.issue(identity));

        assertEquals(identity, verified);
    }

    @Test
    void rejectsTokenWithTamperedPayload() {
        String[] parts = tokens.issue(new ApiIdentity("alice", "MEMBER", null, "member456")).split("\\.");
        char replacement = parts[1].charAt(0) == 'A' ? 'B' : 'A';
        parts[1] = replacement + parts[1].substring(1);

        assertNull(tokens.verify(String.join(".", parts)));
    }

    @Test
    void rejectsUnsupportedRole() {
        assertNull(tokens.verify(tokens.issue(new ApiIdentity("alice", "SUPERUSER", null, null))));
    }
}
