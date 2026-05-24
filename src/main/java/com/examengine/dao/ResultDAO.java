package com.examengine.dao;

import com.examengine.util.ConsolePrinter;
import com.examengine.util.DBConnection;

import java.sql.*;

public class ResultDAO {

    // ─────────────────────────────────────────────────
    // 1. SCORECARD — Full Detailed Result
    // ─────────────────────────────────────────────────
    /**
     * Prints the complete scorecard for one attempt.
     *
     * The SQL here is the most complex in the project.
     * It JOINs THREE tables:
     *
     *   answers   → what the student chose
     *   questions → what the correct answer was
     *   attempts  → to get score and exam info
     *
     * Why three-table JOIN?
     * - answers table stores chosen_option ('A'/'B'/'C'/'D')
     *   and question_id, but NOT the option text
     * - questions table has the text for each option
     * - We need to show "Your answer: B — extends"
     *   not just "Your answer: B"
     * - To get the text of the chosen option,
     *   we use a CASE WHEN on the option columns
     *
     * CASE WHEN chosen_option = 'A' THEN option_a
     *      WHEN chosen_option = 'B' THEN option_b ...
     * This picks the right option text dynamically.
     *
     * @param attemptId   which attempt to show scorecard for
     */
    public void printScorecard(int attemptId) {



        // ── Step 1: Get attempt summary ───────────
        // Fetch score, exam name, student name first
        String summarySQL =
                "SELECT " +
                        "  a.score, " +
                        "  a.status, " +
                        "  e.exam_name, " +
                        "  e.total_questions, " +
                        "  s.name AS student_name " +
                        "FROM attempts a " +
                        "JOIN exams    e ON a.exam_id    = e.id " +
                        "JOIN students s ON a.student_id = s.id " +
                        "WHERE a.id = ?";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(summarySQL)) {

            ps.setInt(1, attemptId);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    ConsolePrinter.error(
                            "Attempt not found: "
                                    + attemptId
                    );
                    return;
                }

                // Extract summary values
                int    score       = rs.getInt("score");
                int    totalQs     = rs.getInt(
                        "total_questions");
                String examName    = rs.getString(
                        "exam_name");
                String studentName = rs.getString(
                        "student_name");
                String status      = rs.getString(
                        "status");

                // Calculate percentage
                double percentage = totalQs > 0
                        ? (double) score / totalQs * 100
                        : 0.0;

                // Determine pass/fail
                // 45% = minimum passing percentage
                boolean passed = percentage >= 45.0;

                // ── Print Header ──────────────────
                System.out.println();
                ConsolePrinter.doubleDivider(
                        ConsolePrinter.WIDE
                );
                System.out.printf(
                        "  SCORECARD — %s%n", examName
                );
                ConsolePrinter.doubleDivider(
                        ConsolePrinter.WIDE
                );
                System.out.printf(
                        "  %-12s: %s%n",
                        "Student", studentName
                );
                System.out.printf(
                        "  %-12s: %d / %d%n",
                        "Score", score, totalQs
                );
                System.out.printf(
                        "  %-12s: %.1f%%%n",
                        "Percentage", percentage
                );
                System.out.printf(
                        "  %-12s: %s%n",
                        "Result",
                        passed ? "✅ PASS" : "❌ FAIL"
                );
                ConsolePrinter.doubleDivider(
                        ConsolePrinter.WIDE
                );
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Scorecard header failed: "
                            + e.getMessage()
            );
            return;
        }

        // ── Step 2: Get detailed Q&A ──────────────
        // Show each question with your answer
        // vs the correct answer
        String detailSQL =
                "SELECT " +
                        "  q.question_text, " +
                        "  a.chosen_option, " +
                        "  a.is_correct, " +
                        "  q.correct_option, " +
                        // CASE WHEN picks text of chosen option
                        // This is how we show "B — extends"
                        // instead of just "B"
                        "  CASE a.chosen_option " +
                        "    WHEN 'A' THEN q.option_a " +
                        "    WHEN 'B' THEN q.option_b " +
                        "    WHEN 'C' THEN q.option_c " +
                        "    WHEN 'D' THEN q.option_d " +
                        "    ELSE 'Skipped' " +
                        "  END AS chosen_text, " +
                        // Same CASE for correct option text
                        "  CASE q.correct_option " +
                        "    WHEN 'A' THEN q.option_a " +
                        "    WHEN 'B' THEN q.option_b " +
                        "    WHEN 'C' THEN q.option_c " +
                        "    WHEN 'D' THEN q.option_d " +
                        "  END AS correct_text " +
                        "FROM answers ans " +
                        // JOIN answers with questions for option text
                        "JOIN questions q " +
                        "  ON ans.question_id = q.id " +
                        // Reusing alias 'a' causes conflict
                        // so we alias answers table as 'ans'
                        // and the chosen_option comes from ans
                        // but CASE uses 'a' — fix this:
                        "JOIN attempts a " +
                        "  ON ans.attempt_id = a.id " +
                        "WHERE ans.attempt_id = ? " +
                        "ORDER BY ans.id ASC";

        // Note: SQL above has a naming conflict.
        // Let's rewrite cleanly without the JOIN on attempts:
        String cleanDetailSQL =
                "SELECT " +
                        "  q.question_text, " +
                        "  ans.chosen_option, " +
                        "  ans.is_correct, " +
                        "  q.correct_option, " +
                        "  CASE ans.chosen_option " +
                        "    WHEN 'A' THEN q.option_a " +
                        "    WHEN 'B' THEN q.option_b " +
                        "    WHEN 'C' THEN q.option_c " +
                        "    WHEN 'D' THEN q.option_d " +
                        "    ELSE 'Skipped' " +
                        "  END AS chosen_text, " +
                        "  CASE q.correct_option " +
                        "    WHEN 'A' THEN q.option_a " +
                        "    WHEN 'B' THEN q.option_b " +
                        "    WHEN 'C' THEN q.option_c " +
                        "    WHEN 'D' THEN q.option_d " +
                        "  END AS correct_text " +
                        "FROM answers ans " +
                        "JOIN questions q " +
                        "  ON ans.question_id = q.id " +
                        "WHERE ans.attempt_id = ? " +
                        "ORDER BY ans.id ASC";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(
                             cleanDetailSQL
                     )) {

            ps.setInt(1, attemptId);

            try (ResultSet rs = ps.executeQuery()) {

                int qNum = 1;

                while (rs.next()) {

                    String questionText =
                            rs.getString("question_text");
                    String chosenOption =
                            rs.getString("chosen_option");
                    boolean isCorrect =
                            rs.getBoolean("is_correct");
                    String correctOption =
                            rs.getString("correct_option");
                    String chosenText  =
                            rs.getString("chosen_text");
                    String correctText =
                            rs.getString("correct_text");

                    System.out.println();
                    System.out.printf(
                            "  Q%d. %s%n",
                            qNum++,
                            questionText
                    );

                    // Show what student chose
                    if (chosenOption == null) {
                        // Student skipped this question
                        System.out.printf(
                                "      %-15s: %s%n",
                                "Your answer",
                                "⏭️  Skipped"
                        );
                    } else {
                        System.out.printf(
                                "      %-15s: %s — %s%n",
                                "Your answer",
                                chosenOption,
                                chosenText
                        );
                    }

                    // Show correct answer
                    // If student was right → ✅
                    // If wrong → ❌ and show correct
                    if (isCorrect) {
                        System.out.printf(
                                "      %-15s: %s ✅%n",
                                "Correct",
                                correctOption
                        );
                    } else {
                        System.out.printf(
                                "      %-15s: %s — %s ❌%n",
                                "Correct",
                                correctOption,
                                correctText
                        );
                    }
                }
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Scorecard detail failed: "
                            + e.getMessage()
            );
            return;
        }

        // ── Step 3: Print score bar ───────────────
        // Fetch percentage again for the bar
        String pctSQL =
                "SELECT score, total_questions " +
                        "FROM attempts a " +
                        "JOIN exams e ON a.exam_id = e.id " +
                        "WHERE a.id = ?";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(pctSQL)) {

            ps.setInt(1, attemptId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int score  = rs.getInt("score");
                    int total  = rs.getInt(
                            "total_questions");
                    double pct = total > 0
                            ? (double) score / total * 100
                            : 0.0;

                    System.out.println();
                    ConsolePrinter.divider(
                            ConsolePrinter.WIDE
                    );
                    ConsolePrinter.scoreBar(pct);
                    ConsolePrinter.doubleDivider(
                            ConsolePrinter.WIDE
                    );
                }
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Score bar failed: "
                            + e.getMessage()
            );
        }
    }

    // ─────────────────────────────────────────────────
    // 2. TOPPER BOARD — Ranked Students Per Exam
    // ─────────────────────────────────────────────────
    /**
     * Shows ranked students for a specific exam.
     *
     * Only COMPLETED attempts are ranked.
     * IN_PROGRESS and ABANDONED don't count.
     *
     * Ranked by score DESC → highest score = rank 1.
     * Rank assigned in Java (loop counter)
     * not SQL RANK() — simpler and works across
     * all MySQL versions.
     */
    public void printTopperBoard(int examId) {

        // First get exam name for display
        String examNameSQL =
                "SELECT exam_name, total_questions " +
                        "FROM exams WHERE id = ?";

        String examName    = "Unknown Exam";
        int    totalQs     = 0;

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(examNameSQL)) {

            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    examName = rs.getString("exam_name");
                    totalQs  = rs.getInt("total_questions");
                }
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Exam fetch failed: " + e.getMessage()
            );
        }

        // Now get ranked attempts
        String rankSQL =
                "SELECT " +
                        "  s.name, " +
                        "  a.score, " +
                        "  a.start_time " +
                        "FROM attempts a " +
                        "JOIN students s " +
                        "  ON a.student_id = s.id " +
                        "WHERE a.exam_id = ? " +
                        // Only show completed attempts
                        "AND a.status = 'COMPLETED' " +
                        // Highest score first
                        "ORDER BY a.score DESC, " +
                        // Tie-breaker: earlier submission wins
                        "         a.start_time ASC";

        ConsolePrinter.header(
                "Topper Board — " + examName
        );

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(rankSQL)) {

            ps.setInt(1, examId);

            try (ResultSet rs = ps.executeQuery()) {

                System.out.printf(
                        "  %-5s | %-22s | %8s | %s%n",
                        "Rank", "Student",
                        "Score", "Percentage"
                );
                ConsolePrinter.divider(55);

                int rank    = 1;
                boolean any = false;

                while (rs.next()) {
                    any = true;

                    int score = rs.getInt("score");
                    double pct = totalQs > 0
                            ? (double) score / totalQs * 100
                            : 0.0;

                    // Medal for top 3
                    String rankDisplay =
                            switch (rank) {
                                case 1 -> "🥇  1";
                                case 2 -> "🥈  2";
                                case 3 -> "🥉  3";
                                default -> "    " + rank;
                            };

                    System.out.printf(
                            "  %-5s | %-22s | %4d/%-3d | " +
                                    "%.1f%%%n",
                            rankDisplay,
                            ConsolePrinter.truncate(
                                    rs.getString("name"), 22
                            ),
                            score, totalQs,
                            pct
                    );

                    rank++;
                }

                if (!any) {
                    ConsolePrinter.info(
                            "No completed attempts yet " +
                                    "for this exam."
                    );
                }

                ConsolePrinter.divider(55);
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Topper board failed: "
                            + e.getMessage()
            );
        }
    }

    // ─────────────────────────────────────────────────
    // 3. MY STATS — Student's Own Performance
    // ─────────────────────────────────────────────────
    /**
     * Shows a student's performance across all exams.
     *
     * Aggregates:
     * - Total exams attempted
     * - Total exams completed
     * - Average score across all completed exams
     * - Best score (highest %)
     *
     * Gives student a sense of overall progress.
     */
    public void printMyStats(int studentId) {

        String sql =
                "SELECT " +
                        "  COUNT(*)  AS total_attempts, " +
                        // Only count completed ones
                        "  SUM(CASE WHEN status = 'COMPLETED' " +
                        "      THEN 1 ELSE 0 END) AS completed, " +
                        // AVG score only on completed exams
                        "  COALESCE(AVG(CASE " +
                        "    WHEN status = 'COMPLETED' " +
                        "    THEN (a.score * 100.0 / " +
                        "          e.total_questions) " +
                        "    END), 0) AS avg_pct, " +
                        // MAX percentage across all exams
                        "  COALESCE(MAX(CASE " +
                        "    WHEN status = 'COMPLETED' " +
                        "    THEN (a.score * 100.0 / " +
                        "          e.total_questions) " +
                        "    END), 0) AS best_pct " +
                        "FROM attempts a " +
                        "JOIN exams e ON a.exam_id = e.id " +
                        "WHERE a.student_id = ?";

        ConsolePrinter.header("My Performance Stats");

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setInt(1, studentId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    int    total     =
                            rs.getInt("total_attempts");
                    int    completed =
                            rs.getInt("completed");
                    double avgPct    =
                            rs.getDouble("avg_pct");
                    double bestPct   =
                            rs.getDouble("best_pct");

                    if (total == 0) {
                        ConsolePrinter.info(
                                "No exams attempted yet!"
                        );
                        return;
                    }

                    ConsolePrinter.divider(
                            ConsolePrinter.NORMAL
                    );
                    System.out.printf(
                            "  %-20s : %d%n",
                            "Total Attempts", total
                    );
                    System.out.printf(
                            "  %-20s : %d%n",
                            "Completed", completed
                    );
                    System.out.printf(
                            "  %-20s : %d%n",
                            "Abandoned",
                            total - completed
                    );
                    ConsolePrinter.divider(
                            ConsolePrinter.NORMAL
                    );
                    System.out.printf(
                            "  %-20s : %.1f%%%n",
                            "Average Score", avgPct
                    );
                    System.out.printf(
                            "  %-20s : %.1f%%%n",
                            "Best Score", bestPct
                    );
                    ConsolePrinter.divider(
                            ConsolePrinter.NORMAL
                    );

                    // Visual bars
                    ConsolePrinter.scoreBar(avgPct);
                }
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Stats failed: " + e.getMessage()
            );
        }
    }

    // ─────────────────────────────────────────────────
    // 4. SYSTEM STATS — Admin Dashboard
    // ─────────────────────────────────────────────────
    /**
     * Prints a summary of the entire system.
     * Shows at admin startup.
     *
     * One query with subqueries fetches everything
     * in a single DB trip — same pattern as EduTrack.
     */
    public void printSystemStats() {

        String sql =
                "SELECT " +
                        "  (SELECT COUNT(*) " +
                        "   FROM students)          AS students, " +
                        "  (SELECT COUNT(*) " +
                        "   FROM questions)         AS questions, " +
                        "  (SELECT COUNT(*) " +
                        "   FROM exams)             AS exams, " +
                        "  (SELECT COUNT(*) " +
                        "   FROM attempts " +
                        "   WHERE status='COMPLETED') AS attempts";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                System.out.println();
                ConsolePrinter.doubleDivider(
                        ConsolePrinter.NORMAL
                );
                System.out.println(
                        "  📊 EXAMENGINE OVERVIEW"
                );
                ConsolePrinter.doubleDivider(
                        ConsolePrinter.NORMAL
                );
                System.out.printf(
                        "  %-20s : %d%n",
                        "Registered Students",
                        rs.getInt("students")
                );
                System.out.printf(
                        "  %-20s : %d%n",
                        "Questions in Bank",
                        rs.getInt("questions")
                );
                System.out.printf(
                        "  %-20s : %d%n",
                        "Exams Available",
                        rs.getInt("exams")
                );
                System.out.printf(
                        "  %-20s : %d%n",
                        "Exams Completed",
                        rs.getInt("attempts")
                );
                ConsolePrinter.doubleDivider(
                        ConsolePrinter.NORMAL
                );
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "System stats failed: "
                            + e.getMessage()
            );
        }
    }

    public boolean attemptBelongsToStudent(int attemptId, int studentId) {
        String sql =
                "SELECT COUNT(*) AS total " +
                        "FROM attempts " +
                        "WHERE id = ? AND student_id = ?";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setInt(1, attemptId);
            ps.setInt(2, studentId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("total") > 0;
                }
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Security check failed: "
                            + e.getMessage()
            );
        }

        return false;
    }
}