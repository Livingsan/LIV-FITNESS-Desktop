package org.example.fitlife.api.auth;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.example.fitlife.api.security.ApiIdentity;
import org.example.fitlife.api.security.JwtTokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class AuthService {
    private static final int HASH_ITERATIONS = 10_000;
    private static final int CURRENT_HASH_ITERATIONS = 600_000;
    private final MongoTemplate mongo;
    private final JwtTokenService tokens;
    private final String adminUsername;
    private final String adminPassword;
    private final SecureRandom random = new SecureRandom();

    public AuthService(MongoTemplate mongo, JwtTokenService tokens,
                       @Value("${fitlife.admin.username:}") String adminUsername,
                       @Value("${fitlife.admin.password:}") String adminPassword) {
        this.mongo = mongo;
        this.tokens = tokens;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    public AuthRequests.AuthResponse login(AuthRequests.Login request) {
        String username = request.username().trim();
        if (matchesConfiguredAdmin(username, request.password())) {
            return response(new ApiIdentity(adminUsername, "ADMIN", null, null));
        }

        Document user = mongo.findOne(Query.query(Criteria.where("username").is(username)),
                Document.class, "login");
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password.");
        }
        if (user.getString("salt") == null || user.getString("salt").isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "This account uses a legacy password and must be reset by a gym administrator before sign-in.");
        }
        if (!verifyPassword(request.password(), user)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password.");
        }
        upgradePasswordHash(user, request.password());

        String roleValue = user.getString("role");
        if (roleValue == null || roleValue.isBlank()) roleValue = user.getString("type");
        String role;
        if ("ADMIN".equalsIgnoreCase(roleValue)) role = "ADMIN";
        else if ("MEMBER".equalsIgnoreCase(roleValue)) role = "MEMBER";
        else throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account has no valid assigned role.");
        ObjectId loginId = user.getObjectId("_id");
        ObjectId memberId = user.getObjectId("memberId");
        if ("MEMBER".equals(role)) {
            if (memberId == null && loginId != null) {
                Document member = mongo.findOne(Query.query(Criteria.where("loginId").is(loginId)),
                        Document.class, "members");
                if (member != null) memberId = member.getObjectId("_id");
            }
            if (memberId == null) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No member profile is linked to this account.");
            }
        }
        return response(new ApiIdentity(username, role, hex(loginId), hex(memberId)));
    }

    public void register(AuthRequests.Register request) {
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);
        if (!request.contactNumber().matches("[0-9+() .-]{9,30}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid contact number.");
        }
        if (mongo.exists(Query.query(Criteria.where("username").is(username)), "login")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken.");
        }
        if (mongo.exists(Query.query(emailCriteria(email)), "members")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered.");
        }

        ObjectId loginId = new ObjectId();
        ObjectId memberId = new ObjectId();
        String salt = createSalt();
        String fullName = request.firstName().trim() + " " + request.lastName().trim();
        java.time.LocalDate joinDate = java.time.LocalDate.now();
        Document member = new Document("_id", memberId)
                .append("loginId", loginId)
                .append("firstName", request.firstName().trim())
                .append("lastName", request.lastName().trim())
                .append("fullName", fullName)
                .append("email", email)
                .append("contactNumber", request.contactNumber().trim())
                .append("address", request.address() == null ? "" : request.address().trim())
                .append("username", username)
                .append("joinDate", joinDate.toString())
                .append("status", "ACTIVE")
                .append("membershipType", "MONTHLY")
                .append("membershipStartDate", joinDate.toString())
                .append("membershipEndDate", joinDate.plusMonths(1).toString())
                .append("membershipPrice", 5000.0)
                .append("active", true);
        try {
            mongo.insert(member, "members");
        } catch (RuntimeException failure) {
            if (mongo.exists(Query.query(emailCriteria(email)), "members")) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered.");
            }
            throw failure;
        }
        try {
            mongo.insert(new Document("memberId", memberId)
                    .append("membershipType", "MONTHLY")
                    .append("startDate", joinDate.toString())
                    .append("endDate", joinDate.plusMonths(1).toString())
                    .append("price", 5000.0)
                    .append("status", "ACTIVE"), "memberships");
            mongo.insert(new Document("_id", loginId)
                    .append("username", username)
                    .append("memberId", memberId)
                    .append("password", hashPassword(request.password(), salt, CURRENT_HASH_ITERATIONS))
                    .append("salt", salt)
                    .append("hashIterations", CURRENT_HASH_ITERATIONS)
                    .append("role", "MEMBER"), "login");
        } catch (RuntimeException failure) {
            try {
                mongo.remove(Query.query(Criteria.where("_id").is(loginId)), "login");
                mongo.remove(Query.query(Criteria.where("memberId").is(memberId)), "memberships");
                mongo.remove(Query.query(Criteria.where("_id").is(memberId)), "members");
            } catch (RuntimeException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
            if (mongo.exists(Query.query(Criteria.where("username").is(username)), "login")) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken.");
            }
            if (mongo.exists(Query.query(emailCriteria(email)), "members")) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered.");
            }
            throw failure;
        }
    }

    public Map<String, Object> getOwnMember(String memberId) {
        if (memberId == null || !ObjectId.isValid(memberId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Member profile is not linked to this account.");
        }
        Document member = mongo.findById(new ObjectId(memberId), Document.class, "members");
        if (member == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Member profile not found.");
        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("id", hex(member.getObjectId("_id")));
        for (String field : new String[]{"username", "fullName", "firstName", "lastName", "gender",
                "age", "contactNumber", "email", "address", "joinDate", "status", "membershipType",
                "membershipStartDate", "membershipEndDate", "membershipPrice", "active"}) {
            profile.put(field, member.get(field));
        }
        return profile;
    }

    public void updateOwnMember(String memberId, AuthRequests.ProfileUpdate request) {
        if (memberId == null || !ObjectId.isValid(memberId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Member profile is not linked to this account.");
        }
        if (!request.contactNumber().matches("[0-9+() .-]{9,30}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid contact number.");
        }
        Query target = Query.query(Criteria.where("_id").is(new ObjectId(memberId)));
        if (!mongo.exists(target, "members")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Member profile not found.");
        }
        String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);
        Query duplicateEmail = Query.query(emailCriteria(email)
                .and("_id").ne(new ObjectId(memberId)));
        if (mongo.exists(duplicateEmail, "members")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered.");
        }
        Update update = new Update()
                .set("fullName", request.fullName().trim())
                .set("contactNumber", request.contactNumber().trim())
                .set("email", email)
                .set("address", request.address() == null ? "" : request.address().trim());
        if (request.age() != null) update.set("age", request.age());
        mongo.updateFirst(target, update, "members");
    }

    public void resetMemberPassword(AuthRequests.PasswordReset request) {
        if (!ObjectId.isValid(request.loginId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid account identifier.");
        }
        ObjectId loginId = new ObjectId(request.loginId());
        Query target = Query.query(new Criteria().andOperator(
                Criteria.where("_id").is(loginId),
                new Criteria().orOperator(
                        Criteria.where("role").regex("(?i)^member$"),
                        Criteria.where("type").regex("(?i)^member$"))));
        if (!mongo.exists(target, "login")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Member login account not found.");
        }
        String salt = createSalt();
        mongo.updateFirst(target, new Update()
                .set("salt", salt)
                .set("password", hashPassword(request.newPassword(), salt, CURRENT_HASH_ITERATIONS))
                .set("hashIterations", CURRENT_HASH_ITERATIONS), "login");
    }

    private boolean matchesConfiguredAdmin(String username, String password) {
        return !adminUsername.isBlank() && !adminPassword.isBlank()
                && constantTimeEquals(adminUsername, username)
                && constantTimeEquals(adminPassword, password);
    }

    private Criteria emailCriteria(String normalizedEmail) {
        return Criteria.where("email").regex("(?i)^" + Pattern.quote(normalizedEmail) + "$");
    }

    private boolean verifyPassword(String provided, Document user) {
        String stored = user.getString("password");
        String salt = user.getString("salt");
        if (stored == null) return false;
        if (salt == null || salt.isBlank()) return constantTimeEquals(provided, stored);
        try {
            Object value = user.get("hashIterations");
            int iterations = value instanceof Number number ? number.intValue() : HASH_ITERATIONS;
            if (iterations < HASH_ITERATIONS || iterations > CURRENT_HASH_ITERATIONS) return false;
            return MessageDigest.isEqual(
                    Base64.getDecoder().decode(hashPassword(provided, salt, iterations)),
                    Base64.getDecoder().decode(stored));
        } catch (IllegalArgumentException malformedStoredHash) {
            return false;
        }
    }

    private String createSalt() {
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private void upgradePasswordHash(Document user, String password) {
        Object value = user.get("hashIterations");
        boolean needsUpgrade = !(value instanceof Number number) || number.intValue() < CURRENT_HASH_ITERATIONS;
        if (!needsUpgrade) return;
        String salt = createSalt();
        mongo.updateFirst(Query.query(Criteria.where("_id").is(user.getObjectId("_id"))),
                new Update().set("salt", salt)
                        .set("password", hashPassword(password, salt, CURRENT_HASH_ITERATIONS))
                        .set("hashIterations", CURRENT_HASH_ITERATIONS), "login");
    }

    private String hashPassword(String password, String saltText, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), Base64.getDecoder().decode(saltText),
                    iterations, 256);
            try {
                return Base64.getEncoder().encodeToString(
                        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded());
            } finally {
                spec.clearPassword();
            }
        } catch (Exception e) {
            throw new IllegalStateException("Password hashing is unavailable.", e);
        }
    }

    private boolean constantTimeEquals(String expected, String actual) {
        return expected != null && actual != null
                && MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
    }

    private AuthRequests.AuthResponse response(ApiIdentity identity) {
        return new AuthRequests.AuthResponse(tokens.issue(identity), identity.username(), identity.role(),
                identity.loginId(), identity.memberId());
    }

    private String hex(ObjectId id) {
        return id == null ? null : id.toHexString();
    }
}
