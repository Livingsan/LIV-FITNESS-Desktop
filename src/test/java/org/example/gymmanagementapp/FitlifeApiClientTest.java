package org.example.gymmanagementapp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FitlifeApiClientTest {
    @Test
    void allowsHttpForLocalDevelopmentAndHttpsForRemoteApi() {
        assertEquals("http://localhost:8080", FitlifeApiClient.normalizeBaseUrl("http://localhost:8080/"));
        assertEquals("http://127.0.0.1:8080", FitlifeApiClient.normalizeBaseUrl("http://127.0.0.1:8080"));
        assertEquals("https://api.example.test", FitlifeApiClient.normalizeBaseUrl("https://api.example.test/"));
    }

    @Test
    void rejectsRemoteHttpAndAmbiguousBaseUrls() {
        assertThrows(IllegalArgumentException.class,
                () -> FitlifeApiClient.normalizeBaseUrl("http://api.example.test"));
        assertThrows(IllegalArgumentException.class,
                () -> FitlifeApiClient.normalizeBaseUrl("https://user:password@example.test"));
        assertThrows(IllegalArgumentException.class,
                () -> FitlifeApiClient.normalizeBaseUrl("https://api.example.test?token=secret"));
    }
}
