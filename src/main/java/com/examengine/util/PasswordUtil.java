package com.examengine.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Handles password hashing.
 *
 * Why hash passwords?
 * Storing plain passwords is a serious security issue.
 * If DB is ever breached → all passwords exposed.
 *
 * Hashing converts "mypassword123"
 * → "ef92b778bafe771207e1f847..."
 * One-way: you can't reverse the hash to get
 * the original password back.
 *
 * On login: hash what user typed →
 * compare with stored hash → match = correct password
 *
 * We use SHA-256 — simple, built into Java,
 * no external library needed.
 *
 * Note: In production, use BCrypt instead.
 * SHA-256 is fine for a portfolio project.
 */
public class PasswordUtil {

    /**
     * Converts a plain text password to SHA-256 hash.
     * Returns hex string representation of hash.
     *
     * e.g. hash("password123")
     *      → "ef92b778bafe771207e1f847..."
     */
    public static String hash(String plainPassword) {
        try {
            // Get SHA-256 digest instance
            MessageDigest md =
                    MessageDigest.getInstance("SHA-256");

            // Convert password string to bytes
            // then compute hash
            byte[] hashBytes =
                    md.digest(
                            plainPassword.getBytes()
                    );

            // Convert byte array to hex string
            // Each byte → 2 hex characters
            StringBuilder hexString =
                    new StringBuilder();

            for (byte b : hashBytes) {
                // %02x = at least 2 hex digits,
                // pad with 0 if needed
                hexString.append(
                        String.format("%02x", b)
                );
            }

            return hexString.toString();

        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is always available in Java
            // This exception should never happen
            throw new RuntimeException(
                    "SHA-256 not available: "
                            + e.getMessage()
            );
        }
    }

    /**
     * Verifies a plain password against stored hash.
     * Hashes the input and compares with stored hash.
     *
     * Usage:
     * verify("password123", storedHash) → true/false
     */
    public static boolean verify(String plainPassword,
                                 String storedHash) {
        return hash(plainPassword).equals(storedHash);
    }
}