package pharmacy.util;

import pharmacy.exception.InvalidInputException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

// Helper methods for validating inputs, parsing dates/numbers, and hashing passwords.
public class ValidationUtil {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static String clean(String value) {
        if (value == null) {
            return "";
        }
        return value.trim();
    }

    public static String requireText(String value, String fieldName, int minLength) throws InvalidInputException {
        String text = clean(value);
        if (text.length() < minLength) {
            throw new InvalidInputException(fieldName + " must be at least " + minLength + " characters.");
        }
        return text;
    }

    public static String validateUsername(String username) throws InvalidInputException {
        String text = clean(username).toLowerCase();
        if (!text.matches("[a-z0-9._]{3,30}")) {
            throw new InvalidInputException("Username must be 3-30 letters, numbers, dots, or underscores.");
        }
        return text;
    }

    public static String validateEmail(String email, boolean required) throws InvalidInputException {
        String text = clean(email).toLowerCase();
        if (text.isEmpty()) {
            if (required) {
                throw new InvalidInputException("Email is required.");
            }
            return "";
        }
        if (!text.matches("^[\\w.-]+@[\\w.-]+\\.[a-z]{2,}$")) {
            throw new InvalidInputException("Please enter a valid email address.");
        }
        return text;
    }

    public static String validatePhone(String phone) throws InvalidInputException {
        String text = clean(phone);
        if (!text.matches("[0-9+\\-\\s]{7,20}")) {
            throw new InvalidInputException("Phone number must be 7-20 digits.");
        }
        return text;
    }

    public static String validatePassword(String password) throws InvalidInputException {
        if (password == null || password.length() < 6) {
            throw new InvalidInputException("Password must be at least 6 characters.");
        }
        return password;
    }

    public static int parsePositiveInt(String raw, String fieldName) throws InvalidInputException {
        String text = clean(raw);
        if (text.isEmpty()) {
            throw new InvalidInputException(fieldName + " is required.");
        }
        try {
            int num = Integer.parseInt(text);
            if (num <= 0) {
                throw new InvalidInputException(fieldName + " must be greater than 0.");
            }
            return num;
        } catch (NumberFormatException e) {
            throw new InvalidInputException(fieldName + " must be a whole number.");
        }
    }

    public static int parseNonNegativeInt(String raw, String fieldName) throws InvalidInputException {
        String text = clean(raw);
        if (text.isEmpty()) {
            throw new InvalidInputException(fieldName + " is required.");
        }
        try {
            int num = Integer.parseInt(text);
            if (num < 0) {
                throw new InvalidInputException(fieldName + " cannot be negative.");
            }
            return num;
        } catch (NumberFormatException e) {
            throw new InvalidInputException(fieldName + " must be a whole number.");
        }
    }

    public static double parsePositiveDouble(String raw, String fieldName) throws InvalidInputException {
        String text = clean(raw);
        if (text.isEmpty()) {
            throw new InvalidInputException(fieldName + " is required.");
        }
        try {
            double num = Double.parseDouble(text);
            if (num <= 0) {
                throw new InvalidInputException(fieldName + " must be greater than 0.");
            }
            return Math.round(num * 100.0) / 100.0;
        } catch (NumberFormatException e) {
            throw new InvalidInputException(fieldName + " must be a valid number.");
        }
    }

    public static LocalDate parseDate(String raw, String fieldName) throws InvalidInputException {
        String text = clean(raw);
        if (text.isEmpty()) {
            throw new InvalidInputException(fieldName + " is required (yyyy-MM-dd).");
        }
        try {
            return LocalDate.parse(text, DATE_FORMAT);
        } catch (DateTimeParseException e) {
            throw new InvalidInputException(fieldName + " must use yyyy-MM-dd format (example: 2026-12-31).");
        }
    }

    // Hashes a password with SHA-256 to match the database format
    public static String hashPassword(String plainText) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(plainText.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < bytes.length; i++) {
                sb.append(String.format("%02x", bytes[i]));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}
