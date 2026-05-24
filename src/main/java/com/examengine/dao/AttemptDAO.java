package com.examengine.dao;

import com.examengine.model.Answer;
import com.examengine.model.Attempt;
import com.examengine.util.ConsolePrinter;
import com.examengine.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AttemptDAO {

    // ─────────────────────────────────────────────────
    // 1. CHECK IF STUDENT ALREADY ATTEMPTED EXAM
    // ─────────────────────────────────────────────────
    /**
     * Checks if a student has already attempted an exam.
     *
     * The attempts table has a UNIQUE constraint:
     *   UNIQUE KEY unique_attempt (student_id, exam_id)
     *
     * This means DB itself prevents duplicates too.
     * But we check BEFORE attempting INSERT so we
     * can show a friendly message instead of a
     * raw SQL constraint error.
     *
     * Two-layer prevention:
     * Layer 1 → this check (friendly message)
     * Layer 2 → DB constraint (safety net)
     */
    public boolean hasAttempted(int studentId,
                                int examId) {

        String sql =
                "SELECT COUNT(*) AS total " +
                        "FROM attempts " +
                        "WHERE student_id = ? " +
                        "AND exam_id = ?";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setInt(1, studentId);
            ps.setInt(2, examId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("total") > 0;
                }
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Check failed: " + e.getMessage()
            );
        }

        return false;
    }

    // ─────────────────────────────────────────────────
    // 2. START ATTEMPT
    // ─────────────────────────────────────────────────
    /**
     * Creates a new attempt record for the student.
     *
     * Called when student decides to start an exam.
     * Status starts as 'IN_PROGRESS'.
     * Score starts at 0 (updated by stored proc later).
     *
     * Returns the generated attempt_id.
     * This ID ties all answers together.
     * Every answer INSERT will reference this ID.
     *
     * Returns -1 if creation failed.
     */
    public int startAttempt(int studentId,
                            int examId) {

        String sql =
                "INSERT INTO attempts " +
                        "(student_id, exam_id, " +
                        " score, status) " +
                        "VALUES (?, ?, 0, 'IN_PROGRESS')";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(
                             sql,
                             Statement.RETURN_GENERATED_KEYS
                     )) {

            ps.setInt(1, studentId);
            ps.setInt(2, examId);
            ps.executeUpdate();

            // Get the generated attempt_id
            try (ResultSet keys =
                         ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int attemptId = keys.getInt(1);
                    ConsolePrinter.info(
                            "Attempt started. " +
                                    "ID = " + attemptId
                    );
                    return attemptId;
                }
            }

        } catch (SQLIntegrityConstraintViolationException e) {
            // UNIQUE constraint fired →
            // student already attempted this exam
            ConsolePrinter.error(
                    "You have already attempted this exam."
            );

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Start attempt failed: "
                            + e.getMessage()
            );
        }

        return -1;
    }

    // ─────────────────────────────────────────────────
    // 3. SUBMIT ATTEMPT — TRANSACTION + BATCH + PROC
    // ─────────────────────────────────────────────────
    /**
     * This is the most important method in the project.
     * Saves ALL answers and calculates score atomically.
     *
     * FULL FLOW:
     * ──────────
     * Phase 1: TRANSACTION + BATCH
     *   → setAutoCommit(false)
     *   → Loop through answers → addBatch() each
     *   → executeBatch() → ONE DB trip for ALL answers
     *   → If batch fails → rollback → nothing saved
     *   → If batch succeeds → commit
     *
     * Phase 2: STORED PROCEDURE
     *   → {call calculate_score(?)}
     *   → Stored proc marks correct/wrong per answer
     *   → Updates score in attempts table
     *   → Sets status = 'COMPLETED'
     *
     * Why separate phases (not same transaction)?
     * The stored procedure does its own DB operations.
     * It's cleaner to commit answers first,
     * then let the procedure work on committed data.
     *
     * @param attemptId  the attempt being submitted
     * @param answers    list of Answer objects
     *                   (one per question answered)
     */
    public boolean submitAttempt(int attemptId,
                                 List<Answer> answers) {


        if (answers == null || answers.isEmpty()) {
            ConsolePrinter.error(
                    "No answers to submit. " +
                            "Answer at least one question."
            );
            return false;
        }

        // Warn if student skipped everything
        long skippedCount = answers.stream()
                .filter(a -> a.getChosenOption() == 0)
                .count();

        if (skippedCount == answers.size()) {
            ConsolePrinter.warning(
                    "All questions skipped. " +
                            "Submitting with score 0."
            );
            // Still allow submit — student chose to skip all
        }

        // ── PHASE 1: Save all answers ──────────────
        Connection conn = null;

        try {
            conn = DBConnection.getConnection();

            // Disable auto-commit → transaction starts
            conn.setAutoCommit(false);

            String insertAnswer =
                    "INSERT INTO answers " +
                            "(attempt_id, question_id, " +
                            " chosen_option, is_correct) " +
                            "VALUES (?, ?, ?, false)";
            // is_correct starts false →
            // stored procedure sets correct value

            PreparedStatement ps =
                    conn.prepareStatement(insertAnswer);

            // Queue all answer INSERTs as batch
            for (Answer answer : answers) {
                ps.setInt(1, attemptId);
                ps.setInt(2, answer.getQuestionId());

                // Handle skipped questions (0 = skipped)
                // If student skipped → store NULL
                if (answer.getChosenOption() == 0) {
                    // setNull for CHAR(1) column
                    ps.setNull(
                            3, java.sql.Types.CHAR
                    );
                } else {
                    ps.setString(
                            3,
                            String.valueOf(
                                    answer.getChosenOption()
                            )
                    );
                }

                // Add to batch queue
                ps.addBatch();
            }

            // Execute ALL answer INSERTs in one trip
            int[] results = ps.executeBatch();

            // Check every answer was saved
            for (int i = 0;
                 i < results.length; i++) {
                if (results[i] ==
                        Statement.EXECUTE_FAILED) {
                    throw new SQLException(
                            "Answer " + (i + 1) +
                                    " failed to save."
                    );
                }
            }

            // All answers saved → commit
            conn.commit();

            ConsolePrinter.info(
                    answers.size() +
                            " answers saved ✅"
            );

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Submit failed: " + e.getMessage()
            );
            rollback(conn);
            return false;

        } finally {
            restoreAndClose(conn);
        }

        // ── PHASE 2: Call stored procedure ────────
        // calculate_score() does:
        // 1. Marks is_correct for each answer
        // 2. Counts correct → updates score
        // 3. Sets status = 'COMPLETED'
        return calculateScore(attemptId);
    }

    // ─────────────────────────────────────────────────
    // 4. GET ATTEMPT BY ID
    // ─────────────────────────────────────────────────
    /**
     * Fetches one specific attempt by ID.
     * Used by ResultDAO to build scorecard.
     */
    public Attempt getAttemptById(int attemptId) {

        String sql =
                "SELECT id, student_id, exam_id, " +
                        "score, status " +
                        "FROM attempts WHERE id = ?";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setInt(1, attemptId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Attempt(
                            rs.getInt("id"),
                            rs.getInt("student_id"),
                            rs.getInt("exam_id"),
                            rs.getInt("score"),
                            rs.getString("status")
                    );
                }
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Fetch attempt failed: "
                            + e.getMessage()
            );
        }

        return null;
    }

    // ─────────────────────────────────────────────────
    // 5. GET ALL ATTEMPTS BY STUDENT
    // ─────────────────────────────────────────────────
    /**
     * Returns all exam attempts for a student.
     * Used in student menu to show their history.
     *
     * JOINs with exams table to show exam name —
     * attempt table only stores exam_id (number).
     * Without JOIN, student would see "Exam ID: 3"
     * not "Java Midterm" — confusing.
     */
    public void printStudentHistory(int studentId) {

        String sql =
                "SELECT " +
                        "  a.id, " +
                        "  e.exam_name, " +
                        "  e.subject, " +
                        "  e.total_questions, " +
                        "  a.score, " +
                        "  a.status, " +
                        "  a.start_time " +
                        "FROM attempts a " +
                        "JOIN exams e ON a.exam_id = e.id " +
                        "WHERE a.student_id = ? " +
                        "ORDER BY a.start_time DESC";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setInt(1, studentId);

            try (ResultSet rs = ps.executeQuery()) {

                System.out.printf(
                        "  %-4s | %-20s | %-8s | " +
                                "%5s | %8s | %s%n",
                        "ID", "Exam", "Subject",
                        "Score", "Status", "Date"
                );
                ConsolePrinter.divider(70);

                boolean hasData = false;

                while (rs.next()) {
                    hasData = true;

                    int    score    = rs.getInt("score");
                    int    total    = rs.getInt(
                            "total_questions");
                    String status   = rs.getString("status");

                    // Calculate percentage for display
                    double pct = total > 0
                            ? (double) score / total * 100
                            : 0.0;

                    // Status display with emoji
                    String statusDisplay =
                            switch (status) {
                                case "COMPLETED" ->
                                        "✅ Done";
                                case "IN_PROGRESS" ->
                                        "⏳ Active";
                                default ->
                                        "❌ Abandoned";
                            };

                    System.out.printf(
                            "  %-4d | %-20s | %-8s | " +
                                    "%3d/%-3d | %-12s | %s%n",
                            rs.getInt("id"),
                            ConsolePrinter.truncate(
                                    rs.getString("exam_name"),
                                    20
                            ),
                            ConsolePrinter.truncate(
                                    rs.getString("subject"), 8
                            ),
                            score, total,
                            statusDisplay,
                            rs.getTimestamp("start_time")
                                    .toLocalDateTime()
                                    .toLocalDate()
                    );
                }

                if (!hasData) {
                    ConsolePrinter.info(
                            "No attempts yet. " +
                                    "Take an exam first!"
                    );
                }
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "History fetch failed: "
                            + e.getMessage()
            );
        }
    }

    // ─────────────────────────────────────────────────
    // 6. ABANDON ATTEMPT
    // ─────────────────────────────────────────────────
    /**
     * Marks an attempt as ABANDONED.
     * Called when student exits exam midway
     * without submitting.
     *
     * Why track abandoned attempts?
     * The UNIQUE constraint means student can't
     * re-attempt even an abandoned exam.
     * Admin can see who abandoned and why.
     *
     * In a production system, you might allow
     * re-attempt of abandoned exams — that would
     * require deleting the abandoned record.
     * For this project, once started = counts.
     */
    public boolean abandonAttempt(int attemptId) {

        String sql =
                "UPDATE attempts " +
                        "SET status = 'ABANDONED', " +
                        "    end_time = NOW() " +
                        "WHERE id = ? " +
                        "AND status = 'IN_PROGRESS'";
        // Only update if still IN_PROGRESS
        // Prevents accidentally abandoning completed ones

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setInt(1, attemptId);
            int rows = ps.executeUpdate();

            return rows > 0;

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Abandon failed: " + e.getMessage()
            );
            return false;
        }
    }

    // ─────────────────────────────────────────────────
    // PRIVATE: CALCULATE SCORE VIA STORED PROCEDURE
    // ─────────────────────────────────────────────────
    /**
     * Calls the calculate_score stored procedure.
     *
     * The procedure (created in Day 1 schema):
     *   Step 1: UPDATE answers SET is_correct = ...
     *           by comparing chosen_option with
     *           correct_option from questions table
     *
     *   Step 2: UPDATE attempts SET
     *           score = COUNT(correct answers),
     *           end_time = NOW(),
     *           status = 'COMPLETED'
     *
     * Using CallableStatement because we're calling
     * a stored procedure — this is exactly what
     * CallableStatement is designed for.
     *
     * Syntax: {call procedure_name(?)}
     * The ? is the IN parameter (attempt_id).
     */
    private boolean calculateScore(int attemptId) {

        // Standard stored procedure call syntax
        String sql = "{call calculate_score(?)}";

        try (Connection conn =
                     DBConnection.getConnection();
             CallableStatement cs =
                     conn.prepareCall(sql)) {

            // Set IN parameter — attempt to score
            cs.setInt(1, attemptId);

            // execute() for stored procedures
            // (not executeQuery or executeUpdate)
            cs.execute();

            ConsolePrinter.success(
                    "Score calculated ✅"
            );
            return true;

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Score calculation failed: "
                            + e.getMessage()
            );
            return false;
        }
    }

    // ─────────────────────────────────────────────────
    // PRIVATE HELPERS
    // ─────────────────────────────────────────────────

    private void rollback(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
                ConsolePrinter.warning(
                        "Rolled back — " +
                                "answers not saved."
                );
            } catch (SQLException e) {
                ConsolePrinter.error(
                        "Rollback failed: "
                                + e.getMessage()
                );
            }
        }
    }

    private void restoreAndClose(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
                conn.close();
            } catch (SQLException e) {
                ConsolePrinter.error(
                        "Cleanup error: "
                                + e.getMessage()
                );
            }
        }
    }
}