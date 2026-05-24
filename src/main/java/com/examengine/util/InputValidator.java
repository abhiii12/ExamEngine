package com.examengine.util;

/**
 * Centralised input validation for ExamEngine.
 *
 * Same concept as EduTrack's InputValidator.
 * One place for all validation rules.
 * Change a rule once → applies everywhere.
 */
public class InputValidator {

    // ── NAME ──────────────────────────────────────
    /**
     * Valid name: letters + spaces, 2–100 chars.
     * No numbers, no symbols.
     */
    public static boolean isValidName(String name) {
        if (name == null ||
                name.trim().isEmpty()) return false;
        String t = name.trim();
        return t.length() >= 2 &&
                t.length() <= 100 &&
                t.matches("[a-zA-Z ]+");
    }

    // ── EMAIL ──────────────────────────────────────
    /**
     * Basic email: something@something.something
     * Handles 99% of real email formats.
     */
    public static boolean isValidEmail(
            String email) {
        if (email == null ||
                email.trim().isEmpty()) return false;
        return email.trim().matches(
                "^[A-Za-z0-9+_.-]+@" +
                        "[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
        );
    }

    // ── PASSWORD ───────────────────────────────────
    /**
     * Password: min 6 characters.
     * In production: require uppercase + number.
     * Keeping it simple for portfolio project.
     */
    public static boolean isValidPassword(
            String password) {
        return password != null &&
                password.length() >= 6;
    }

    // ── EXAM NAME ──────────────────────────────────
    public static boolean isValidExamName(
            String name) {
        if (name == null ||
                name.trim().isEmpty()) return false;
        String t = name.trim();
        return t.length() >= 3 &&
                t.length() <= 100;
    }

    // ── SUBJECT ────────────────────────────────────
    public static boolean isValidSubject(
            String subject) {
        if (subject == null ||
                subject.trim().isEmpty()) return false;
        return subject.trim().length() >= 2 &&
                subject.trim().length() <= 50;
    }

    // ── MCQ OPTION ─────────────────────────────────
    /**
     * Valid MCQ answer: A, B, C, or D only.
     * Case insensitive.
     */
    public static boolean isValidOption(
            String option) {
        if (option == null ||
                option.trim().isEmpty()) return false;
        String upper = option.trim().toUpperCase();
        return upper.equals("A") ||
                upper.equals("B") ||
                upper.equals("C") ||
                upper.equals("D");
    }

    // ── DIFFICULTY ─────────────────────────────────
    public static boolean isValidDifficulty(
            String difficulty) {
        if (difficulty == null ||
                difficulty.trim().isEmpty()) return false;
        String upper =
                difficulty.trim().toUpperCase();
        return upper.equals("EASY")  ||
                upper.equals("MEDIUM") ||
                upper.equals("HARD");
    }

    // ── POSITIVE INT ───────────────────────────────
    /**
     * Any positive integer (id, count, time).
     * 0 and negative not valid.
     */
    public static boolean isPositive(int value) {
        return value > 0;
    }

    // ── QUESTION COUNT ─────────────────────────────
    /**
     * Questions for exam must be between
     * 1 and the available count.
     */
    public static boolean isValidQuestionCount(
            int count,
            int available) {
        return count >= 1 && count <= available;
    }
}