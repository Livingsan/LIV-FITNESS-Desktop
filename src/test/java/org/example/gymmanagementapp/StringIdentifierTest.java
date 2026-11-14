package org.example.gymmanagementapp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StringIdentifierTest {
    @Test
    void desktopModelsAndSessionKeepApiIdentifiersAsStrings() {
        String id = "507f1f77bcf86cd799439011";
        Member member = new Member();
        member.setId(id);
        Program program = new Program();
        program.setId(id);

        SessionContext.loginFromApi("alex", "MEMBER", "login-1", id, "token");

        assertEquals(id, member.getId());
        assertEquals(id, program.getId());
        assertEquals(id, SessionContext.getCurrentMemberId());
        assertEquals("token", SessionContext.getAccessToken());
        SessionContext.clear();
    }
}
