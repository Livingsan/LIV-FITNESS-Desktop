package org.example.fitlife.api.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class JwtTokenService {
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
    private final JwtSettings settings;
    private final ObjectMapper mapper;

    public JwtTokenService(JwtSettings settings, ObjectMapper mapper) {
        this.settings = settings;
        this.mapper = mapper;
    }

    public String issue(ApiIdentity identity) {
        try {
            String header = encode(mapper.writeValueAsBytes(Map.of("alg", "HS256", "typ", "JWT")));
            Map<String, Object> claims = new LinkedHashMap<>();
            claims.put("sub", identity.username());
            claims.put("role", identity.role());
            claims.put("loginId", identity.loginId());
            claims.put("memberId", identity.memberId());
            claims.put("exp", Instant.now().getEpochSecond() + settings.lifetimeSeconds());
            String payload = encode(mapper.writeValueAsBytes(claims));
            String signingInput = header + "." + payload;
            return signingInput + "." + encode(sign(signingInput));
        } catch (Exception e) {
            throw new IllegalStateException("Could not issue access token.", e);
        }
    }

    public ApiIdentity verify(String token) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3) return null;
            String signingInput = parts[0] + "." + parts[1];
            byte[] expected = sign(signingInput);
            byte[] supplied = DECODER.decode(parts[2]);
            if (!MessageDigest.isEqual(expected, supplied)) return null;

            Map<String, Object> header = mapper.readValue(DECODER.decode(parts[0]), new TypeReference<>() {});
            if (!"HS256".equals(header.get("alg"))) return null;
            Map<String, Object> claims = mapper.readValue(DECODER.decode(parts[1]), new TypeReference<>() {});
            Object exp = claims.get("exp");
            if (!(exp instanceof Number expires) || expires.longValue() <= Instant.now().getEpochSecond()) return null;
            String username = stringClaim(claims, "sub");
            String role = stringClaim(claims, "role");
            if (username == null || !("ADMIN".equals(role) || "MEMBER".equals(role))) return null;
            return new ApiIdentity(username, role, stringClaim(claims, "loginId"), stringClaim(claims, "memberId"));
        } catch (Exception e) {
            return null;
        }
    }

    private String stringClaim(Map<String, Object> claims, String name) {
        Object value = claims.get(name);
        return value instanceof String text ? text : null;
    }

    private byte[] sign(String value) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(settings.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return mac.doFinal(value.getBytes(StandardCharsets.US_ASCII));
    }

    private String encode(byte[] value) {
        return ENCODER.encodeToString(value);
    }
}
