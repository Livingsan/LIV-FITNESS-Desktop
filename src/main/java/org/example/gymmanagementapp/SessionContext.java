package org.example.gymmanagementapp;

public final class SessionContext {
    private static String username;
    private static String role;
    private static String loginId;
    private static String memberId;
    private static String accessToken;

    private SessionContext() { }

    public static void login(String signedInUsername, String signedInRole, String signedInLoginId, String signedInMemberId) {
        username = signedInUsername;
        role = signedInRole != null ? signedInRole.trim().toUpperCase() : null;
        loginId = signedInLoginId;
        memberId = signedInMemberId;
    }
    public static void login(String signedInUsername, String signedInRole, String signedInMemberId) {
        login(signedInUsername, signedInRole, null, signedInMemberId);
    }
    public static void start(String signedInUsername, String signedInRole, String signedInLoginId, String signedInMemberId) {
        login(signedInUsername, signedInRole, signedInLoginId, signedInMemberId);
    }
    public static void logout() { clear(); }
    public static void clear() {
        username = role = loginId = memberId = accessToken = null;
    }
    public static boolean isLoggedIn() { return username != null && !username.isBlank(); }
    public static boolean isAdmin() { return "ADMIN".equalsIgnoreCase(role); }
    public static boolean isMember() { return "MEMBER".equalsIgnoreCase(role); }
    public static String getCurrentUser() { return username; }
    public static String getUsername() { return username; }
    public static String getRole() { return role; }
    public static String getLoginId() { return loginId; }
    public static String getMemberId() { return memberId; }
    public static String getCurrentMemberId() { return memberId; }
    public static void loginFromApi(String signedInUsername, String signedInRole, String signedInLoginId,
                                    String signedInMemberId, String token) {
        login(signedInUsername, signedInRole, signedInLoginId, signedInMemberId);
        accessToken = token;
    }
    public static String getAccessToken() { return accessToken; }
}
