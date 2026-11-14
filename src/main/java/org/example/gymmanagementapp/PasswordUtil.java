package org.example.gymmanagementapp;

import java.security.NoSuchAlgorithmException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PasswordUtil {

    private static final int ITERATIONS = 600000;
    private static final int KEY_LENGTH = 256;
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";

    /**
     * Generates a random 16-byte Base64 encoded salt.
     */
    public static String generateSalt() {
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /**
     * Hashes a plain-text password using PBKDF2WithHmacSHA256 and the given salt.
     */
    public static String hashPassword(String password, String saltStr) {
        PBEKeySpec spec = null;
        try {
            byte[] salt = Base64.getDecoder().decode(saltStr);
            spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH);
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            byte[] hash = factory.generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new RuntimeException("Error hashing password", e);
        } finally {
            if (spec != null) {
                spec.clearPassword();
            }
        }
    }

    /**
     * Verifies a plain-text password against a stored hash and salt.
     * Unsalted legacy credentials are rejected and must be reset by an administrator.
     */
    public static boolean verifyPassword(String providedPassword, String storedHash, String storedSalt) {
        if (providedPassword == null || storedHash == null || storedSalt == null || storedSalt.isBlank()) {
            return false;
        }
        try {
            byte[] calculatedHash = Base64.getDecoder().decode(hashPassword(providedPassword, storedSalt));
            byte[] expectedHash = Base64.getDecoder().decode(storedHash);
            return MessageDigest.isEqual(calculatedHash, expectedHash);
        } catch (IllegalArgumentException malformedStoredHash) {
            return false;
        }
    }
}
