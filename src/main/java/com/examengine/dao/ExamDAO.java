package com.examengine.dao;

import com.examengine.model.Exam;
import com.examengine.model.Question;
import com.examengine.util.ConsolePrinter;
import com.examengine.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ExamDAO {

    // ─────────────────────────────────────────────────
    // 1. CREATE EXAM
    // ─────────────────────────────────────────────────
    /**
     * Creates a new exam in TWO steps inside ONE transaction:
     *
     * Step 1: INSERT into exams table → get exam_id back
     * Step 2: SELECT random questions for subject
     * Step 3: INSERT each question into exam_questions table
     *
     * Why one transaction for both steps?
     * If we insert the exam but fail linking questions:
     *   → exam exists with 0 questions
     *   → students see an empty exam ❌
     *
     * With transaction:
     *   → both succeed or both fail
     *   → no orphan exams ✅
     *
     * @param exam           exam details from admin
     * @param questionIds    list of question IDs to link
     *                       (admin picks or random)
     *
     * Returns created exam ID, or -1 if failed.
     */
    public int createExam(Exam exam,
                          List<Integer> questionIds) {

        // Add at the start of createExam() method
// Before any DB operations

// Check exam name not empty
        if (exam.getExamName() == null ||
                exam.getExamName().trim().isEmpty()) {
            ConsolePrinter.error(
                    "Exam name cannot be empty."
            );
            return -1;
        }

// Check question list not empty
        if (questionIds == null || questionIds.isEmpty()) {
            ConsolePrinter.error(
                    "Cannot create exam with 0 questions."
            );
            return -1;
        }

// Check time limit is positive
        if (exam.getTimeLimitMins() <= 0) {
            ConsolePrinter.error(
                    "Time limit must be greater than 0."
            );
            return -1;
        }

// Check total_questions matches actual list size
        if (exam.getTotalQuestions() !=
                questionIds.size()) {
            ConsolePrinter.warning(
                    "Question count mismatch. " +
                            "Adjusting to: " + questionIds.size()
            );
            // We proceed with actual list size
        }

        // We need manual connection for transaction
        Connection conn = null;

        try {
            conn = DBConnection.getConnection();

            // ── Step 1: Disable auto-commit ───────────
            conn.setAutoCommit(false);

            // ── Step 2: INSERT exam ───────────────────
            String insertExam =
                    "INSERT INTO exams " +
                            "(exam_name, subject, " +
                            " total_questions, time_limit_mins) " +
                            "VALUES (?, ?, ?, ?)";

            int examId = -1;

            try (PreparedStatement ps =
                         conn.prepareStatement(
                                 insertExam,
                                 // We need the generated exam ID
                                 // to link questions in next step
                                 Statement.RETURN_GENERATED_KEYS
                         )) {

                ps.setString(1, exam.getExamName());
                ps.setString(2, exam.getSubject());
                ps.setInt(3, exam.getTotalQuestions());
                ps.setInt(4, exam.getTimeLimitMins());
                ps.executeUpdate();

                // Get the generated exam ID
                try (ResultSet keys =
                             ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        examId = keys.getInt(1);
                    }
                }
            }

            // If exam insert failed → abort
            if (examId == -1) {
                throw new SQLException(
                        "Exam INSERT failed — " +
                                "no ID generated."
                );
            }

            // ── Step 3: Link questions to exam ────────
            // INSERT into exam_questions for each questionId
            String linkQuestion =
                    "INSERT INTO exam_questions " +
                            "(exam_id, question_id) " +
                            "VALUES (?, ?)";

            try (PreparedStatement ps =
                         conn.prepareStatement(
                                 linkQuestion
                         )) {

                for (int questionId : questionIds) {
                    ps.setInt(1, examId);
                    ps.setInt(2, questionId);
                    // Batch all links — one DB trip
                    ps.addBatch();
                }

                int[] results = ps.executeBatch();

                // Verify all links inserted
                for (int i = 0;
                     i < results.length; i++) {
                    if (results[i] ==
                            Statement.EXECUTE_FAILED) {
                        throw new SQLException(
                                "Failed to link question "
                                        + questionIds.get(i)
                                        + " to exam."
                        );
                    }
                }
            }

            // ── Step 4: Commit both operations ────────
            // Only reaches here if both exam INSERT
            // and all question links succeeded
            conn.commit();

            ConsolePrinter.success(
                    "Exam created! ID = " + examId +
                            " | Questions linked: " +
                            questionIds.size()
            );

            return examId;

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Exam creation failed: "
                            + e.getMessage()
            );
            // Roll back exam AND all question links
            rollback(conn);
            return -1;

        } finally {
            // Always restore auto-commit + close
            restoreAndClose(conn);
        }
    }

    // ─────────────────────────────────────────────────
    // 2. GET ALL EXAMS
    // ─────────────────────────────────────────────────
    /**
     * Returns all exams in the system.
     * Used by both Admin (to manage) and
     * Student (to see available exams).
     *
     * Ordered by newest first →
     * most recently created exam appears at top.
     */
    public List<Exam> getAllExams() {

        List<Exam> exams = new ArrayList<>();

        String sql =
                "SELECT id, exam_name, subject, " +
                        "total_questions, time_limit_mins " +
                        "FROM exams " +
                        "ORDER BY created_at DESC";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                exams.add(buildExam(rs));
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Fetch exams failed: "
                            + e.getMessage()
            );
        }

        return exams;
    }

    // ─────────────────────────────────────────────────
    // 3. GET EXAM BY ID
    // ─────────────────────────────────────────────────
    /**
     * Fetches one specific exam by ID.
     * Returns null if not found.
     *
     * Used when student picks an exam to attempt.
     * We verify the exam exists before starting.
     */
    public Exam getExamById(int examId) {

        String sql =
                "SELECT id, exam_name, subject, " +
                        "total_questions, time_limit_mins " +
                        "FROM exams WHERE id = ?";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setInt(1, examId);

            try (ResultSet rs = ps.executeQuery()) {
                // id is primary key → max 1 row
                if (rs.next()) {
                    return buildExam(rs);
                }
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Fetch exam failed: "
                            + e.getMessage()
            );
        }

        return null;
    }

    // ─────────────────────────────────────────────────
    // 4. GET EXAM QUESTIONS
    // ─────────────────────────────────────────────────
    /**
     * Fetches all questions linked to an exam.
     * Called when student is taking the exam.
     *
     * Uses JOIN:
     * exam_questions links exam_id to question_id.
     * We JOIN questions table to get full details.
     *
     * Why not store questions inside exams table?
     * One question can belong to many exams.
     * Storing separately and linking is correct
     * database normalisation (no data duplication).
     *
     * ORDER BY RAND() here too →
     * Questions appear in random order per attempt
     * (different from order they were added)
     */
    public List<Question> getExamQuestions(
            int examId) {

        List<Question> questions = new ArrayList<>();

        // JOIN exam_questions with questions table
        // to get full question details
        String sql =
                "SELECT q.id, q.subject, " +
                        "q.question_text, " +
                        "q.option_a, q.option_b, " +
                        "q.option_c, q.option_d, " +
                        "q.correct_option, q.difficulty " +
                        "FROM exam_questions eq " +
                        "JOIN questions q " +
                        "  ON eq.question_id = q.id " +
                        "WHERE eq.exam_id = ? " +
                        // Random order → different each attempt
                        "ORDER BY RAND()";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setInt(1, examId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    questions.add(new Question(
                            rs.getInt("id"),
                            rs.getString("subject"),
                            rs.getString("question_text"),
                            rs.getString("option_a"),
                            rs.getString("option_b"),
                            rs.getString("option_c"),
                            rs.getString("option_d"),
                            rs.getString("correct_option")
                                    .charAt(0),
                            rs.getString("difficulty")
                    ));
                }
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Fetch questions failed: "
                            + e.getMessage()
            );
        }

        return questions;
    }

    // ─────────────────────────────────────────────────
    // 5. GET EXAM STATS (for admin)
    // ─────────────────────────────────────────────────
    /**
     * Returns attempt count and average score
     * for each exam.
     *
     * Key SQL concepts:
     * LEFT JOIN → include exams with 0 attempts
     * COUNT(a.id) → count only non-null attempt rows
     *   (LEFT JOIN returns NULL for exams with 0
     *    attempts — COUNT(a.id) correctly returns 0)
     * AVG(a.score) → average score of completers
     * COALESCE(AVG, 0) → return 0 if AVG is NULL
     *   (NULL happens when no completed attempts yet)
     * GROUP BY → one row per exam
     */
    public void printExamStats() {

        String sql =
                "SELECT " +
                        "  e.id, " +
                        "  e.exam_name, " +
                        "  e.subject, " +
                        "  e.total_questions, " +
                        // COUNT(a.id) not COUNT(*) — important!
                        // COUNT(*) would count NULL rows from LEFT JOIN
                        // COUNT(a.id) skips NULL → correct 0 count
                        "  COUNT(a.id) AS total_attempts, " +
                        // COALESCE returns first non-null value
                        // If AVG is NULL (no attempts) → return 0
                        "  COALESCE(AVG(a.score), 0) " +
                        "    AS avg_score " +
                        "FROM exams e " +
                        // LEFT JOIN → exams with 0 attempts included
                        "LEFT JOIN attempts a " +
                        "  ON e.id = a.exam_id " +
                        "  AND a.status = 'COMPLETED' " +
                        "GROUP BY e.id, e.exam_name, " +
                        "         e.subject, e.total_questions " +
                        "ORDER BY e.created_at DESC";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println();
            System.out.printf(
                    "  %-4s | %-20s | %-10s | " +
                            "%5s | %8s | %s%n",
                    "ID", "Exam Name", "Subject",
                    "Qs", "Attempts", "Avg Score"
            );
            ConsolePrinter.divider(70);

            boolean hasData = false;

            while (rs.next()) {
                hasData = true;
                System.out.printf(
                        "  %-4d | %-20s | %-10s | " +
                                "%5d | %8d | %.1f%%%n",
                        rs.getInt("id"),
                        ConsolePrinter.truncate(
                                rs.getString("exam_name"), 20
                        ),
                        ConsolePrinter.truncate(
                                rs.getString("subject"), 10
                        ),
                        rs.getInt("total_questions"),
                        rs.getInt("total_attempts"),
                        rs.getDouble("avg_score")
                );
            }

            if (!hasData) {
                ConsolePrinter.empty("exams");
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Stats failed: " + e.getMessage()
            );
        }
    }

    // ─────────────────────────────────────────────────
    // PRIVATE HELPERS
    // ─────────────────────────────────────────────────

    /**
     * Builds an Exam object from the current
     * ResultSet row.
     * Same DRY principle as buildQuestion()
     * in QuestionDAO.
     */
    private Exam buildExam(ResultSet rs)
            throws SQLException {
        return new Exam(
                rs.getInt("id"),
                rs.getString("exam_name"),
                rs.getString("subject"),
                rs.getInt("total_questions"),
                rs.getInt("time_limit_mins")
        );
    }

    private void rollback(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
                ConsolePrinter.warning(
                        "Rolled back — exam not created."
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