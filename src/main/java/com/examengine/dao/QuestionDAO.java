package com.examengine.dao;

import com.examengine.model.Question;
import com.examengine.util.ConsolePrinter;
import com.examengine.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class QuestionDAO {

    // ─────────────────────────────────────────────
    // 1. ADD SINGLE QUESTION
    // ─────────────────────────────────────────────
    /**
     * Inserts one question into the question bank.
     *
     * Returns the DB-generated ID of the new question.
     * Returns -1 if insert failed.
     *
     * Why return the ID?
     * After adding a question, admin might want
     * to add it directly to an exam.
     * We need the ID for that.
     */
    public int addQuestion(Question question) {

        String sql =
                "INSERT INTO questions " +
                        "(subject, question_text, option_a, " +
                        " option_b, option_c, option_d, " +
                        " correct_option, difficulty) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(
                             sql,
                             Statement.RETURN_GENERATED_KEYS
                     )) {

            ps.setString(1, question.getSubject());
            ps.setString(2, question.getQuestionText());
            ps.setString(3, question.getOptionA());
            ps.setString(4, question.getOptionB());
            ps.setString(5, question.getOptionC());
            ps.setString(6, question.getOptionD());

            // correctOption is char — setString
            // with String.valueOf converts char to "A"
            ps.setString(7, String.valueOf(
                    question.getCorrectOption()
            ));
            ps.setString(8, question.getDifficulty());

            int rows = ps.executeUpdate();

            if (rows == 0) return -1;

            // Get the auto-generated question ID
            try (ResultSet keys =
                         ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Add question failed: "
                            + e.getMessage()
            );
        }

        return -1;
    }

    // ─────────────────────────────────────────────
    // 2. ADD MULTIPLE QUESTIONS — BATCH
    // ─────────────────────────────────────────────
    /**
     * Inserts multiple questions in one batch.
     * Much faster than calling addQuestion() in a loop.
     *
     * Used when admin seeds the question bank
     * with many questions at once.
     *
     * Returns number of questions successfully inserted.
     *
     * Uses transaction → if batch fails midway,
     * none are saved (prevents partial question bank).
     */
    public int addQuestionsBatch(
            List<Question> questions) {

        if (questions == null || questions.isEmpty()) {
            ConsolePrinter.error(
                    "No questions provided."
            );
            return 0;
        }

        String sql =
                "INSERT INTO questions " +
                        "(subject, question_text, option_a, " +
                        " option_b, option_c, option_d, " +
                        " correct_option, difficulty) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        Connection conn = null;

        try {
            conn = DBConnection.getConnection();

            // Turn off auto-commit → transaction starts
            conn.setAutoCommit(false);

            PreparedStatement ps =
                    conn.prepareStatement(sql);

            // Add each question to batch queue
            for (Question q : questions) {
                ps.setString(1, q.getSubject());
                ps.setString(2, q.getQuestionText());
                ps.setString(3, q.getOptionA());
                ps.setString(4, q.getOptionB());
                ps.setString(5, q.getOptionC());
                ps.setString(6, q.getOptionD());
                ps.setString(7, String.valueOf(
                        q.getCorrectOption()
                ));
                ps.setString(8, q.getDifficulty());

                // Queue this INSERT — not sent yet
                ps.addBatch();
            }

            // Send ALL queued INSERTs in one DB trip
            int[] results = ps.executeBatch();

            // Verify every insert worked
            int successCount = 0;
            for (int result : results) {
                if (result != Statement.EXECUTE_FAILED) {
                    successCount++;
                }
            }

            // All good → save permanently
            conn.commit();

            ConsolePrinter.success(
                    successCount + " questions added ✅"
            );
            return successCount;

        } catch (SQLException e) {
            // Any failure → rollback everything
            ConsolePrinter.error(
                    "Batch failed: " + e.getMessage()
            );
            rollback(conn);
            return 0;

        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    ConsolePrinter.error(
                            "Cleanup error: " + e.getMessage()
                    );
                }
            }
        }
    }

    // ─────────────────────────────────────────────
    // 3. GET QUESTIONS BY SUBJECT
    // ─────────────────────────────────────────────
    /**
     * Fetches all questions for a specific subject.
     * Used when admin wants to review questions
     * in a particular subject.
     */
    public List<Question> getQuestionsBySubject(
            String subject) {

        List<Question> questions = new ArrayList<>();

        String sql =
                "SELECT id, subject, question_text, " +
                        "option_a, option_b, option_c, option_d, " +
                        "correct_option, difficulty " +
                        "FROM questions " +
                        "WHERE subject = ? " +
                        "ORDER BY id ASC";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setString(1, subject);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    questions.add(buildQuestion(rs));
                }
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Fetch by subject failed: "
                            + e.getMessage()
            );
        }

        return questions;
    }

    // ─────────────────────────────────────────────
    // 4. GET ALL QUESTIONS
    // ─────────────────────────────────────────────
    /**
     * Returns every question in the bank.
     * Used by admin to review entire question bank
     * and by XMLExporter to build the XML.
     */
    public List<Question> getAllQuestions() {

        List<Question> questions = new ArrayList<>();

        String sql =
                "SELECT id, subject, question_text, " +
                        "option_a, option_b, option_c, option_d, " +
                        "correct_option, difficulty " +
                        "FROM questions " +
                        "ORDER BY subject, id";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                questions.add(buildQuestion(rs));
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Fetch all failed: " + e.getMessage()
            );
        }

        return questions;
    }

    // ─────────────────────────────────────────────
    // 5. GET RANDOM QUESTIONS FOR EXAM
    // ─────────────────────────────────────────────
    /**
     * Fetches N random questions from a subject.
     * Used when creating a new exam.
     *
     * ORDER BY RAND() is MySQL's way of returning
     * rows in random order every time.
     * LIMIT restricts to exactly N questions.
     *
     * Why random?
     * If every student gets same questions in same order
     * → easy to cheat by sharing answers.
     * Random selection makes each exam unique.
     *
     * @param subject  which subject to pick from
     * @param count    how many questions to pick
     */
    public List<Question> getRandomQuestions(
            String subject,
            int count) {

        List<Question> questions = new ArrayList<>();

        // ORDER BY RAND() → MySQL shuffles rows randomly
        // LIMIT count → take only first N after shuffle
        String sql =
                "SELECT id, subject, question_text, " +
                        "option_a, option_b, option_c, option_d, " +
                        "correct_option, difficulty " +
                        "FROM questions " +
                        "WHERE subject = ? " +
                        "ORDER BY RAND() " +
                        "LIMIT ?";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setString(1, subject);
            ps.setInt(2, count);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    questions.add(buildQuestion(rs));
                }
            }

            // Warn if we couldn't get enough questions
            if (questions.size() < count) {
                ConsolePrinter.warning(
                        "Only " + questions.size() +
                                " questions available for " +
                                subject + " (requested " +
                                count + ")"
                );
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Random fetch failed: "
                            + e.getMessage()
            );
        }

        return questions;
    }

    // ─────────────────────────────────────────────
    // 6. GET TOTAL COUNT
    // ─────────────────────────────────────────────
    /**
     * Returns total questions in the bank.
     * Used in system overview / admin dashboard.
     */
    public int getTotalCount() {

        String sql =
                "SELECT COUNT(*) AS total " +
                        "FROM questions";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt("total");
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Count failed: " + e.getMessage()
            );
        }

        return 0;
    }

    // ─────────────────────────────────────────────
    // 7. EXPORT QUESTION BANK TO XML VIA CLOB
    // ─────────────────────────────────────────────
    /**
     * Exports entire question bank as XML.
     * Stores XML in DB as CLOB, then writes to file.
     *
     * Full flow:
     * Step 1 → Fetch all questions from questions table
     * Step 2 → Build XML string in Java
     * Step 3 → Store XML string in DB as CLOB
     *           (in a separate xml_exports table)
     * Step 4 → Retrieve CLOB back from DB
     * Step 5 → Write CLOB content to .xml file
     *
     * Why go DB → file instead of directly to file?
     * The CLOB chapter (Chapter 14) taught us:
     * storing large text in DB means it's backed up,
     * retrievable from anywhere, and demonstrating
     * CLOB streaming — which is the whole point.
     *
     * @param outputFilePath where to save the XML file
     */
    public boolean exportToXML(String outputFilePath) {

        // Step 1: Get all questions
        List<Question> questions = getAllQuestions();

        if (questions.isEmpty()) {
            ConsolePrinter.error(
                    "No questions to export."
            );
            return false;
        }

        // Step 2: Build XML string
        String xmlContent = buildXMLString(questions);

        // Step 3: Store in DB as CLOB
        // We'll create xml_exports table if needed
        boolean stored = storeXMLAsClob(xmlContent);

        if (!stored) {
            ConsolePrinter.error(
                    "Failed to store XML in DB."
            );
            return false;
        }

        // Step 4 + 5: Retrieve CLOB and write to file
        return retrieveClobAndWriteFile(outputFilePath);
    }

    // ─────────────────────────────────────────────
    // PRIVATE HELPERS
    // ─────────────────────────────────────────────

    /**
     * Builds a Question object from the current
     * ResultSet row.
     *
     * Why extract this into a method?
     * We read questions from DB in 3 different methods
     * (getAllQuestions, getBySubject, getRandom).
     * Without this helper, the same 10 lines
     * of rs.getString() calls repeat 3 times.
     * One method = one place to update if column
     * names change.
     */
    private Question buildQuestion(ResultSet rs)
            throws SQLException {
        return new Question(
                rs.getInt("id"),
                rs.getString("subject"),
                rs.getString("question_text"),
                rs.getString("option_a"),
                rs.getString("option_b"),
                rs.getString("option_c"),
                rs.getString("option_d"),
                // getString returns "A" → charAt(0) = 'A'
                rs.getString("correct_option").charAt(0),
                rs.getString("difficulty")
        );
    }

    /**
     * Builds XML string from list of questions.
     * Groups questions by subject for clean structure.
     *
     * Uses StringBuilder — much faster than
     * String concatenation in a loop.
     * Each + creates a new String object in memory.
     * StringBuilder reuses same buffer → efficient.
     */
    private String buildXMLString(
            List<Question> questions) {

        StringBuilder xml = new StringBuilder();

        xml.append("<?xml version=\"1.0\" ")
                .append("encoding=\"UTF-8\"?>\n");
        xml.append("<QuestionBank>\n");
        xml.append("  <ExportDate>")
                .append(java.time.LocalDate.now())
                .append("</ExportDate>\n");
        xml.append("  <TotalQuestions>")
                .append(questions.size())
                .append("</TotalQuestions>\n");

        // Track current subject for grouping
        String currentSubject = "";

        for (Question q : questions) {

            // When subject changes → close old tag,
            // open new subject tag
            if (!q.getSubject().equals(currentSubject)) {
                // Close previous subject tag
                // (skip for very first question)
                if (!currentSubject.isEmpty()) {
                    xml.append("  </Subject>\n");
                }
                currentSubject = q.getSubject();
                xml.append("  <Subject name=\"")
                        .append(currentSubject)
                        .append("\">\n");
            }

            // Build question XML block
            xml.append("    <Question id=\"")
                    .append(q.getId())
                    .append("\" difficulty=\"")
                    .append(q.getDifficulty())
                    .append("\">\n");

            xml.append("      <Text>")
                    .append(escapeXML(q.getQuestionText()))
                    .append("</Text>\n");

            xml.append("      <OptionA>")
                    .append(escapeXML(q.getOptionA()))
                    .append("</OptionA>\n");

            xml.append("      <OptionB>")
                    .append(escapeXML(q.getOptionB()))
                    .append("</OptionB>\n");

            xml.append("      <OptionC>")
                    .append(escapeXML(q.getOptionC()))
                    .append("</OptionC>\n");

            xml.append("      <OptionD>")
                    .append(escapeXML(q.getOptionD()))
                    .append("</OptionD>\n");

            xml.append("      <CorrectOption>")
                    .append(q.getCorrectOption())
                    .append("</CorrectOption>\n");

            xml.append("    </Question>\n");
        }

        // Close last subject tag
        if (!currentSubject.isEmpty()) {
            xml.append("  </Subject>\n");
        }

        xml.append("</QuestionBank>");

        return xml.toString();
    }

    /**
     * Escapes special XML characters in text.
     *
     * Why needed?
     * If question text contains < or & characters,
     * they break XML structure.
     * e.g. "What is 5 < 10?" in XML would be
     *      interpreted as an opening tag.
     *
     * Must replace with XML entities:
     * &  → &amp;
     * <  → &lt;
     * >  → &gt;
     * "  → &quot;
     * '  → &apos;
     */
    private String escapeXML(String text) {
        if (text == null) return "";
        return text
                .replace("&",  "&amp;")
                .replace("<",  "&lt;")
                .replace(">",  "&gt;")
                .replace("\"", "&quot;")
                .replace("'",  "&apos;");
    }

    /**
     * Creates xml_exports table if not exists,
     * then stores XML content as CLOB (LONGTEXT).
     *
     * Each export replaces the previous one —
     * we only keep latest export in DB.
     */
    private boolean storeXMLAsClob(String xmlContent) {

        // Create table if it doesn't exist yet
        String createTable =
                "CREATE TABLE IF NOT EXISTS xml_exports (" +
                        "  id          INT PRIMARY KEY " +
                        "              AUTO_INCREMENT, " +
                        "  export_name VARCHAR(100), " +
                        "  content     LONGTEXT, " +  // CLOB type
                        "  exported_at TIMESTAMP " +
                        "              DEFAULT CURRENT_TIMESTAMP" +
                        ")";

        // Delete previous export — keep only latest
        String deleteOld =
                "DELETE FROM xml_exports " +
                        "WHERE export_name = 'question_bank'";

        // Insert new XML content
        String insertXml =
                "INSERT INTO xml_exports " +
                        "(export_name, content) VALUES (?, ?)";

        try (Connection conn =
                     DBConnection.getConnection()) {

            // Create table
            conn.createStatement()
                    .executeUpdate(createTable);

            // Delete old export
            conn.createStatement()
                    .executeUpdate(deleteOld);

            // Insert new CLOB content
            try (PreparedStatement ps =
                         conn.prepareStatement(insertXml)) {

                ps.setString(1, "question_bank");

                // setCharacterStream for large text
                // More memory-efficient than setString
                // for very large XML content
                java.io.StringReader reader =
                        new java.io.StringReader(xmlContent);
                ps.setCharacterStream(
                        2, reader, xmlContent.length()
                );

                ps.executeUpdate();
                return true;
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "CLOB store failed: " + e.getMessage()
            );
            return false;
        }
    }

    /**
     * Retrieves XML CLOB from DB and writes to file.
     *
     * Retrieval flow:
     * 1. SELECT content from xml_exports
     * 2. Get CLOB via getCharacterStream()
     * 3. Read character by character
     * 4. Write to output file using FileWriter
     */
    private boolean retrieveClobAndWriteFile(
            String outputFilePath) {

        String sql =
                "SELECT content FROM xml_exports " +
                        "WHERE export_name = 'question_bank' " +
                        "ORDER BY exported_at DESC LIMIT 1";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (!rs.next()) {
                ConsolePrinter.error(
                        "No XML export found in DB."
                );
                return false;
            }

            // getCharacterStream reads CLOB
            // as a Reader stream
            java.io.Reader clobReader =
                    rs.getCharacterStream("content");

            if (clobReader == null) {
                ConsolePrinter.error(
                        "CLOB content is null."
                );
                return false;
            }

            // Write CLOB content to file
            // FileWriter creates/overwrites the file
            try (java.io.FileWriter fileWriter =
                         new java.io.FileWriter(
                                 outputFilePath)) {

                int character;

                // Read one character at a time
                // -1 means end of stream
                while ((character =
                        clobReader.read()) != -1) {
                    fileWriter.write(character);
                }

                ConsolePrinter.success(
                        "Question bank exported to: "
                                + outputFilePath
                );
                return true;
            }

        } catch (SQLException |
                 java.io.IOException e) {
            ConsolePrinter.error(
                    "Export failed: " + e.getMessage()
            );
            return false;
        }
    }

    /**
     * Safely rolls back a transaction.
     * Same pattern as EduTrack DAOs.
     */
    private void rollback(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
                ConsolePrinter.warning(
                        "Rolled back — no questions saved."
                );
            } catch (SQLException e) {
                ConsolePrinter.error(
                        "Rollback failed: "
                                + e.getMessage()
                );
            }
        }
    }
}