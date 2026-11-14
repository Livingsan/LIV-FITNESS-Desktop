package org.example.gymmanagementapp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * The desktop application's HTTP boundary. Database credentials and database
 * connections belong exclusively to the separately deployed API.
 */
public final class FitlifeApiClient {
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(LocalDate.class, (com.google.gson.JsonSerializer<LocalDate>)
                    (date, type, context) -> new com.google.gson.JsonPrimitive(date.toString()))
            .registerTypeAdapter(LocalDate.class, (com.google.gson.JsonDeserializer<LocalDate>)
                    (json, type, context) -> LocalDate.parse(json.getAsString(), DateTimeFormatter.ISO_LOCAL_DATE))
            .create();
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private FitlifeApiClient() {}

    private static String configuredBaseUrl() {
        String configured = System.getenv("FITLIFE_API_URL");
        if (configured == null || configured.isBlank()) {
            configured = "http://localhost:8080";
        }
        return normalizeBaseUrl(configured);
    }

    static String normalizeBaseUrl(String configured) {
        String normalized = configured == null ? "" : configured.trim().replaceAll("/+$", "");
        final URI uri;
        try {
            uri = URI.create(normalized);
        } catch (IllegalArgumentException invalidUrl) {
            throw new IllegalArgumentException("FITLIFE_API_URL must be a valid HTTP(S) URL.", invalidUrl);
        }
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (host == null || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null) {
            throw new IllegalArgumentException("FITLIFE_API_URL must be a valid HTTP(S) base URL.");
        }
        boolean localHost = "localhost".equalsIgnoreCase(host)
                || "127.0.0.1".equals(host)
                || "[::1]".equals(host)
                || "::1".equals(host);
        if ("https".equalsIgnoreCase(scheme) || ("http".equalsIgnoreCase(scheme) && localHost)) {
            return normalized;
        }
        throw new IllegalArgumentException("FITLIFE_API_URL must use HTTPS except for localhost development.");
    }

    public static <T> java.util.List<T> getList(String path, Class<T> type, boolean authenticated) {
        JsonElement response = request("GET", path, null, authenticated);
        java.util.List<T> values = new java.util.ArrayList<>();
        if (response != null && response.isJsonArray()) {
            for (JsonElement element : response.getAsJsonArray()) values.add(GSON.fromJson(element, type));
        }
        return values;
    }

    public static <T> T getValue(String path, Class<T> type, boolean authenticated) {
        return GSON.fromJson(request("GET", path, null, authenticated), type);
    }

    public static <T> T postValue(String path, Object body, Class<T> type) {
        return GSON.fromJson(request("POST", path, body, true), type);
    }

    public static <T> T postPublicValue(String path, Object body, Class<T> type) {
        return GSON.fromJson(request("POST", path, body, false), type);
    }

    public static <T> T putValue(String path, Object body, Class<T> type) {
        return GSON.fromJson(request("PUT", path, body, true), type);
    }

    public static void deleteValue(String path) {
        request("DELETE", path, null, true);
    }

    private static JsonElement request(String method, String path, Object body, boolean authenticated) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl() + path))
                    .timeout(Duration.ofSeconds(15)).header("Accept", "application/json");
            if (authenticated) {
                String token = SessionContext.getAccessToken();
                if (token == null || token.isBlank()) throw new IOException("Please sign in again.");
                builder.header("Authorization", "Bearer " + token);
            }
            if (body != null) builder.header("Content-Type", "application/json");
            HttpRequest.BodyPublisher publisher = body == null ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(GSON.toJson(body));
            builder.method(method, publisher);
            HttpResponse<String> response = HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            JsonElement payload = response.body() == null || response.body().isBlank()
                    ? new JsonObject() : JsonParser.parseString(response.body());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String message = "The FitLife API request failed (" + response.statusCode() + ").";
                if (payload.isJsonObject()) {
                    JsonObject object = payload.getAsJsonObject();
                    for (String field : new String[]{"message", "detail", "error"}) {
                        if (object.has(field) && !object.get(field).isJsonNull()) {
                            message = object.get(field).getAsString();
                            break;
                        }
                    }
                }
                throw new IOException(message);
            }
            return payload;
        } catch (IOException e) {
            throw new IllegalStateException(e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("The FitLife API request was interrupted.", e);
        } catch (RuntimeException e) {
            if (e instanceof IllegalStateException) throw e;
            throw new IllegalStateException("The FitLife API returned an invalid response.", e);
        }
    }

    private static String baseUrl() {
        return configuredBaseUrl();
    }

}
