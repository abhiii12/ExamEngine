package com.examengine.util;

/**
 * All console formatting for ExamEngine.
 * Same concept as TablePrinter in EduTrack —
 * centralised display logic.
 */
public class ConsolePrinter {

    public static final int WIDE   = 60;
    public static final int NORMAL = 50;
    public static final int NARROW = 35;

    // ── DIVIDERS ──────────────────────────────
    public static void divider(int width) {
        System.out.println("─".repeat(width));
    }

    public static void doubleDivider(int width) {
        System.out.println("═".repeat(width));
    }

    // ── HEADERS ───────────────────────────────
    public static void header(String title) {
        System.out.println();
        doubleDivider(NORMAL);
        System.out.printf("  %s%n",
                title.toUpperCase());
        doubleDivider(NORMAL);
    }

    public static void subHeader(String title) {
        System.out.println();
        divider(NORMAL);
        System.out.printf("  %s%n", title);
        divider(NORMAL);
    }

    // ── STATUS ────────────────────────────────
    public static void success(String msg) {
        System.out.println("  ✅ " + msg);
    }

    public static void error(String msg) {
        System.out.println("  ❌ " + msg);
    }

    public static void warning(String msg) {
        System.out.println("  ⚠️  " + msg);
    }

    public static void info(String msg) {
        System.out.println("  ℹ️  " + msg);
    }

    // ── EXAM SPECIFIC ─────────────────────────
    /**
     * Prints a question during exam attempt.
     * Large clear format — easy to read.
     *
     * Example output:
     * ─────────────────────────────────────
     *  Question 3 of 10
     * ─────────────────────────────────────
     *  What is polymorphism in Java?
     *
     *  A. A way to create objects
     *  B. Ability of object to take many forms
     *  C. A type of loop
     *  D. A design pattern
     * ─────────────────────────────────────
     */
    public static void printQuestion(int current,
                                     int total,
                                     String questionText,
                                     String optA,
                                     String optB,
                                     String optC,
                                     String optD) {
        System.out.println();
        divider(WIDE);
        System.out.printf(
                "  Question %d of %d%n", current, total
        );
        divider(WIDE);
        System.out.println();
        System.out.println("  " + questionText);
        System.out.println();
        System.out.println("  A. " + optA);
        System.out.println("  B. " + optB);
        System.out.println("  C. " + optC);
        System.out.println("  D. " + optD);
        System.out.println();
    }

    /**
     * Progress bar for exam score.
     * [████████████████░░░░]  80.0%
     */
    public static void scoreBar(double percentage) {
        int total  = 20;
        int filled = (int) Math.min(
                percentage / 100 * total, total
        );
        int empty  = total - filled;

        String status;
        if      (percentage >= 75) status = "✅ PASS";
        else if (percentage >= 45) status = "⚠️  PASS";
        else                       status = "❌ FAIL";

        System.out.printf(
                "%n  Score  [%s%s]  %.1f%%  %s%n%n",
                "█".repeat(filled),
                "░".repeat(empty),
                percentage,
                status
        );
    }

    // ── TEXT UTIL ─────────────────────────────
    public static String truncate(String text,
                                  int max) {
        if (text == null) return "";
        if (text.length() <= max) return text;
        return text.substring(0, max - 3) + "...";
    }

    public static void empty(String context) {
        System.out.println();
        divider(NARROW);
        System.out.println("  No " + context + ".");
        divider(NARROW);
    }
}