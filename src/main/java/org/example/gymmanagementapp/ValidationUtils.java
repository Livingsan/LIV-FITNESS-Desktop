package org.example.gymmanagementapp;

import java.util.regex.Pattern;

/**
 * Centralized validation utility for consistent data safety and format checks across FitLife Gym.
 */
public class ValidationUtils {

    // RFC 5322 compatible email pattern
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    // Sri Lankan & international standard phone pattern (10 digits or with + prefix)
    private static final Pattern PHONE_PATTERN = Pattern.compile(
            "^(\\+?[0-9]{1,3})?[0-9]{9,11}$"
    );

    /**
     * Checks if email string is valid.
     */
    public static boolean isValidEmail(String email) {
        if (email == null || email.isBlank()) return false;
        return EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    /**
     * Checks if phone / contact number is valid.
     * Accepts formats like: 0771234567, 0112345678, +94771234567
     */
    public static boolean isValidPhone(String phone) {
        if (phone == null || phone.isBlank()) return false;
        String clean = phone.trim().replaceAll("[\\s-]", "");
        return PHONE_PATTERN.matcher(clean).matches();
    }

    /**
     * Checks if string is a valid positive double.
     */
    public static boolean isPositiveDouble(String text) {
        if (text == null || text.isBlank()) return false;
        try {
            double val = Double.parseDouble(text.trim());
            return val > 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Checks if string is a valid non-negative double (>= 0).
     */
    public static boolean isNonNegativeDouble(String text) {
        if (text == null || text.isBlank()) return false;
        try {
            double val = Double.parseDouble(text.trim());
            return val >= 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Checks if string is a valid positive integer (> 0).
     */
    public static boolean isPositiveInteger(String text) {
        if (text == null || text.isBlank()) return false;
        try {
            int val = Integer.parseInt(text.trim());
            return val > 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Checks if age is within reasonable gym membership bounds (10 to 120).
     */
    public static boolean isValidAge(int age) {
        return age >= 10 && age <= 120;
    }
}
