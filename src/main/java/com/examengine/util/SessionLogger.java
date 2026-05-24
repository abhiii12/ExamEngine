package com.examengine.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Tracks activity during the current session.
 * Displayed when app exits.
 *
 * Shows admin/student what happened this session.
 * Small touch that makes the app feel complete.
 */
public class SessionLogger {

    private static final LocalDateTime startTime =
            LocalDateTime.now();

    // Activity counters
    private static int studentsRegistered = 0;
    private static int questionsAdded     = 0;
    private static int examsCreated       = 0;
    private static int examsAttempted     = 0;
    private static int scorecardsViewed   = 0;
    private static int xmlExports         = 0;

    // ── INCREMENT METHODS ─────────────────────────
    // Call these from menu flow methods

    public static void studentRegistered() {
        studentsRegistered++;
    }

    public static void questionAdded() {
        questionsAdded++;
    }

    public static void examCreated() {
        examsCreated++;
    }

    public static void examAttempted() {
        examsAttempted++;
    }

    public static void scorecardViewed() {
        scorecardsViewed++;
    }

    public static void xmlExported() {
        xmlExports++;
    }

    // ── PRINT SUMMARY ─────────────────────────────
    public static void printSummary() {

        LocalDateTime end = LocalDateTime.now();
        DateTimeFormatter fmt =
                DateTimeFormatter.ofPattern(
                        "HH:mm:ss"
                );

        System.out.println();
        ConsolePrinter.doubleDivider(45);
        System.out.println(
                "  📋 SESSION SUMMARY"
        );
        ConsolePrinter.doubleDivider(45);
        System.out.printf(
                "  Started            : %s%n",
                startTime.format(fmt)
        );
        System.out.printf(
                "  Ended              : %s%n",
                end.format(fmt)
        );
        ConsolePrinter.divider(45);
        System.out.printf(
                "  Students Registered: %d%n",
                studentsRegistered
        );
        System.out.printf(
                "  Questions Added    : %d%n",
                questionsAdded
        );
        System.out.printf(
                "  Exams Created      : %d%n",
                examsCreated
        );
        System.out.printf(
                "  Exams Attempted    : %d%n",
                examsAttempted
        );
        System.out.printf(
                "  Scorecards Viewed  : %d%n",
                scorecardsViewed
        );
        System.out.printf(
                "  XML Exports        : %d%n",
                xmlExports
        );
        ConsolePrinter.doubleDivider(45);
    }
}