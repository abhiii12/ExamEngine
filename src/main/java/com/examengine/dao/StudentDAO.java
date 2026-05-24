package com.examengine.dao;

import com.examengine.model.Student;
import com.examengine.util.ConsolePrinter;
import com.examengine.util.DBConnection;
import com.examengine.util.PasswordUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class StudentDAO {

    // ─────────────────────────────────────────────
    // 1. REGISTER STUDENT
    // ─────────────────────────────────────────────
    /**
     * Inserts a new student into the DB.
     *
     * Important: password is ALREADY hashed
     * before this method is called.
     * Hashing happens in the menu flow,
     * not here in the DAO.
     *
     * Why hash in menu, not DAO?
     * DAO deals with DB operations only.
     * Password hashing is business logic.
     * Separation of concerns.
     *
     * Returns the auto-generated ID from DB,
     * or -1 if insert failed.
     *
     * Why return the ID?
     * After registration, we might want to
     * immediately log the student in.
     * We need their ID for that.
     */
    public int registerStudent(Student student) {

        String sql =
                "INSERT INTO students " +
                        "(name, email, password_hash) " +
                        "VALUES (?, ?, ?)";

        // RETURN_GENERATED_KEYS tells JDBC to give
        // us back the auto-incremented ID after INSERT
        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(
                             sql,
                             Statement.RETURN_GENERATED_KEYS
                     )) {

            ps.setString(1, student.getName());
            ps.setString(2, student.getEmail());
            ps.setString(3, student.getPasswordHash());

            int rows = ps.executeUpdate();

            if (rows == 0) {
                ConsolePrinter.error(
                        "Registration failed — " +
                                "no rows inserted."
                );
                return -1;
            }

            // Retrieve the auto-generated ID
            // that MySQL assigned to this new student
            try (ResultSet keys =
                         ps.getGeneratedKeys()) {
                if (keys.next()) {
                    // Column 1 = the generated ID
                    return keys.getInt(1);
                }
            }

        } catch (SQLIntegrityConstraintViolationException e) {
            // This fires when email is duplicate
            // (UNIQUE constraint on email column)
            ConsolePrinter.error(
                    "Email already registered: "
                            + student.getEmail()
            );

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Registration failed: "
                            + e.getMessage()
            );
        }

        return -1;
    }

    // ─────────────────────────────────────────────
    // 2. LOGIN
    // ─────────────────────────────────────────────
    /**
     * Verifies student login credentials.
     *
     * How it works step by step:
     * Step 1 → Find student by email in DB
     * Step 2 → If not found → return null
     * Step 3 → Hash the password the student typed
     * Step 4 → Compare with stored hash
     * Step 5 → Match → return Student object
     *           No match → return null
     *
     * Why not do "WHERE email=? AND password=?"?
     * Because we can't query by password hash directly
     * without first knowing what the hash is.
     * We fetch by email first, then compare hashes
     * in Java using PasswordUtil.verify().
     *
     * Returns Student if login succeeds, null if fails.
     * Caller must null-check the result.
     */
    public Student login(String email,
                         String plainPassword) {

        // Only fetch by email — password checked in Java
        String sql =
                "SELECT id, name, email, password_hash " +
                        "FROM students WHERE email = ?";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setString(1, email.toLowerCase().trim());

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    // No student found with this email
                    // Don't say "email not found" specifically
                    // — security best practice is to be vague
                    ConsolePrinter.error(
                            "Invalid email or password."
                    );
                    return null;
                }

                // Student found — now check password
                String storedHash =
                        rs.getString("password_hash");

                // PasswordUtil.verify() hashes the
                // plain input and compares with stored
                if (!PasswordUtil.verify(
                        plainPassword, storedHash)) {
                    ConsolePrinter.error(
                            "Invalid email or password."
                    );
                    return null;
                }

                // Password matches → build and return
                // the Student object (login success)
                return new Student(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        storedHash
                );
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Login failed: " + e.getMessage()
            );
        }

        return null;
    }

    // ─────────────────────────────────────────────
    // 3. GET STUDENT BY ID
    // ─────────────────────────────────────────────
    /**
     * Fetches one student by their ID.
     * Returns null if no student with that ID.
     *
     * Used by ResultDAO when building scorecards
     * to get the student's name.
     */
    public Student getStudentById(int id) {

        String sql =
                "SELECT id, name, email, password_hash " +
                        "FROM students WHERE id = ?";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                // if() not while() — id is primary key
                // so max 1 row will ever be returned
                if (rs.next()) {
                    return new Student(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getString("email"),
                            rs.getString("password_hash")
                    );
                }
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Student fetch failed: "
                            + e.getMessage()
            );
        }

        return null;
    }

    // ─────────────────────────────────────────────
    // 4. GET ALL STUDENTS
    // ─────────────────────────────────────────────
    /**
     * Returns all students in the system.
     * Used by Admin menu to see registered students.
     *
     * Returns empty List (never null) if none found.
     * Caller just checks list.isEmpty() — no null check.
     */
    public List<Student> getAllStudents() {

        List<Student> students = new ArrayList<>();

        String sql =
                "SELECT id, name, email, password_hash " +
                        "FROM students " +
                        "ORDER BY name ASC";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                students.add(new Student(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("password_hash")
                ));
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Fetch all failed: " + e.getMessage()
            );
        }

        return students;
    }

    // ─────────────────────────────────────────────
    // 5. STUDENT EXISTS (by email)
    // ─────────────────────────────────────────────
    /**
     * Checks if an email is already registered.
     * Called BEFORE registerStudent() in the menu
     * to give a cleaner error message.
     *
     * Why check here AND have the DB constraint?
     * DB constraint = last line of defence (safety net)
     * This check = first line of defence (better UX)
     *
     * This way user gets a clear message BEFORE
     * we even attempt the INSERT.
     */
    public boolean studentExists(String email) {

        String sql =
                "SELECT COUNT(*) AS total " +
                        "FROM students WHERE email = ?";

        try (Connection conn =
                     DBConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setString(
                    1, email.toLowerCase().trim()
            );

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("total") > 0;
                }
            }

        } catch (SQLException e) {
            ConsolePrinter.error(
                    "Existence check failed: "
                            + e.getMessage()
            );
        }

        return false;
    }
}