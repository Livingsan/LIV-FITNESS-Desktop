package org.example.fitlife.api.auth;

import org.bson.Document;
import org.example.fitlife.api.security.JwtTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuthServiceLegacyPasswordTest {
    @Test
    void plaintextLegacyPasswordIsRejectedAndNoTokenIsIssued() {
        MongoTemplate mongo = mock(MongoTemplate.class);
        JwtTokenService tokens = mock(JwtTokenService.class);
        when(mongo.findOne(any(Query.class), eq(Document.class), eq("login")))
                .thenReturn(new Document("_id", new org.bson.types.ObjectId())
                        .append("username", "legacy")
                        .append("password", "old-plaintext")
                        .append("role", "MEMBER"));
        AuthService service = new AuthService(mongo, tokens, "", "");

        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> service.login(new AuthRequests.Login("legacy", "old-plaintext")));

        assertEquals(403, failure.getStatusCode().value());
        assertTrue(failure.getReason().contains("must be reset"));
        verify(tokens, never()).issue(any());
    }

    @Test
    void registrationStoresAHashAndCreatesLinkedMembershipRecords() {
        MongoTemplate mongo = mock(MongoTemplate.class);
        JwtTokenService tokens = mock(JwtTokenService.class);
        when(mongo.exists(any(Query.class), anyString())).thenReturn(false);
        when(mongo.insert(any(Document.class), anyString())).thenAnswer(call -> call.getArgument(0));
        when(tokens.issue(any())).thenReturn("signed-token");
        AuthService service = new AuthService(mongo, tokens, "", "");
        AuthRequests.Register registration = new AuthRequests.Register("new-member", "a-strong-password",
                "New", "Member", "new@example.test", "+1 555 123 4567", null);

        service.register(registration);

        org.mockito.ArgumentCaptor<Document> stored = org.mockito.ArgumentCaptor.forClass(Document.class);
        verify(mongo, times(3)).insert(stored.capture(), anyString());
        List<Document> records = stored.getAllValues();
        Document member = records.get(0), membership = records.get(1), login = records.get(2);
        assertNotEquals(registration.password(), login.getString("password"));
        assertNotNull(login.getString("salt"));
        assertEquals(600_000, login.getInteger("hashIterations"));
        assertEquals(member.getObjectId("_id"), membership.getObjectId("memberId"));
        assertEquals(member.getObjectId("_id"), login.getObjectId("memberId"));
        assertEquals("MONTHLY", member.getString("membershipType"));
        assertEquals("MONTHLY", membership.getString("membershipType"));

        when(mongo.findOne(any(Query.class), eq(Document.class), eq("login"))).thenReturn(login);
        assertEquals("MEMBER", service.login(new AuthRequests.Login("new-member", registration.password())).role());
        verify(tokens).issue(any());
    }
}
