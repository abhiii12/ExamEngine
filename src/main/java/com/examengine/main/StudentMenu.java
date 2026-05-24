package com.examengine.main;

import com.examengine.dao.*;
import com.examengine.model.*;
import com.examengine.util.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Student menu — exam taking interface.
 *
 * Student can:
 * - Register with name, email, password
 * - Login with email + password
 * - View available exams
 * - Attempt an exam (one attempt per exam)
 * - View scorecard after attempt
 * - View their performance history
 * - View their overall stats
 */
public class StudentMenu {

    private final StudentDAO   studentDAO;
    private final ExamDAO      examDAO;
    private final AttemptDAO   attemptDAO;
    private final ResultDAO    resultDAO;
    private final Scanner      sc;

    // Logged-in student stored here for session
    // null = not logged in
    private Student currentStudent = null;

    public StudentMenu(Scanner sc) {
        this.sc          = sc;
        this.studentDAO  = new StudentDAO();
        this.examDAO     = new ExamDAO();
        this.attemptDAO  = new AttemptDAO();
        this.resultDAO   = new ResultDAO();
    }

    // ─────────────────────────────────────────────────
    // ENTRY POINT
    // ─────────────────────────────────────────────────
    public void start() {

        boolean running = true;

        while (running) {

            // Show different menu based on login state
            if (currentStudent == null) {
                printGuestMenu();
                int choice = readInt("Choice");

                switch (choice) {
                    case 1  -> register();
                    case 2  -> login();
                    case 0  -> running = false;
                    default -> ConsolePrinter.warning(
                            "Invalid choice."
                    );
                }
            } else {
                // Student is logged in
                printStudentMenu();
                int choice = readInt("Choice");

                switch (choice) {
                    case 1  -> viewAvailableExams();
                    case 2  -> takeExam();
                    case 3  -> viewMyHistory();
                    case 4  -> viewMyStats();
                    case 0  -> {
                        // Logout
                        ConsolePrinter.info(
                                "Logged out. Goodbye, "
                                        + currentStudent.getName()
                                        + "! 👋"
                        );
                        currentStudent = null;
                    }
                    default -> ConsolePrinter.warning(
                            "Invalid choice."
                    );
                }
            }
        }
    }

    // ─────────────────────────────────────────────────
    // GUEST MENU (before login)
    // ─────────────────────────────────────────────────
    private void printGuestMenu() {
        System.out.println();
        ConsolePrinter.doubleDivider(40);
        System.out.println(
                "  🎓 STUDENT PORTAL"
        );
        ConsolePrinter.doubleDivider(40);
        System.out.println("  1. Register");
        System.out.println("  2. Login");
        System.out.println("  0. Back");
        ConsolePrinter.doubleDivider(40);
    }

    // ─────────────────────────────────────────────────
    // STUDENT MENU (after login)
    // ─────────────────────────────────────────────────
    private void printStudentMenu() {
        System.out.println();
        ConsolePrinter.doubleDivider(40);
        System.out.printf(
                "  👤 %s%n",
                currentStudent.getName()
        );
        ConsolePrinter.doubleDivider(40);
        System.out.println("  1. View Available Exams");
        System.out.println("  2. Take an Exam");
        System.out.println("  3. My Exam History");
        System.out.println("  4. My Performance Stats");
        System.out.println("  0. Logout");
        ConsolePrinter.doubleDivider(40);
    }

    // ─────────────────────────────────────────────────
    // REGISTER
    // ─────────────────────────────────────────────────
    private void register() {
        ConsolePrinter.header("Student Registration");

        // Validate name — letters and spaces only
        String name;
        while (true) {
            name = readString("Full name");
            if (name.trim().length() >= 2 &&
                    name.trim().matches("[a-zA-Z ]+")) {
                break;
            }
            ConsolePrinter.error(
                    "Name must be at least 2 letters. " +
                            "No numbers or symbols."
            );
        }

        // Validate email format
        String email;
        while (true) {
            email = readString("Email");
            if (email.matches(
                    "^[A-Za-z0-9+_.-]+@" +
                            "[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
            )) {
                break;
            }
            ConsolePrinter.error(
                    "Invalid email format."
            );
        }

        // Check if email already registered
        if (studentDAO.studentExists(email)) {
            ConsolePrinter.error(
                    "Email already registered. " +
                            "Try logging in instead."
            );
            return;
        }

        // Password with minimum length check
        String password;
        while (true) {
            password = readString(
                    "Password (min 6 characters)"
            );
            if (password.length() >= 6) break;
            ConsolePrinter.error(
                    "Password too short. Min 6 characters."
            );
        }

        // Confirm password
        String confirm = readString(
                "Confirm password"
        );
        if (!confirm.equals(password)) {
            ConsolePrinter.error(
                    "Passwords don't match. Try again."
            );
            return;
        }

        // Hash password before storing
        // NEVER store plain password
        String hash = PasswordUtil.hash(password);

        Student student = new Student(
                name.trim(),
                email.toLowerCase().trim(),
                hash
        );

        int id = studentDAO.registerStudent(student);

        if (id > 0) {
            ConsolePrinter.success(
                    "Registration successful! " +
                            "Welcome, " + name + "! 🎉"
            );
            ConsolePrinter.info(
                    "You can now login."
            );
        }
        SessionLogger.studentRegistered();
    }

    // ─────────────────────────────────────────────────
    // LOGIN
    // ─────────────────────────────────────────────────
    private void login() {
        ConsolePrinter.header("Student Login");

        String email    = readString("Email");
        String password = readString("Password");

        // login() returns Student if success, null if fail
        // Error message already printed inside DAO
        Student student = studentDAO.login(
                email, password
        );

        if (student != null) {
            // Store in session variable
            currentStudent = student;
            ConsolePrinter.success(
                    "Welcome back, " +
                            student.getName() + "! 👋"
            );
        }
    }

    // ─────────────────────────────────────────────────
    // VIEW AVAILABLE EXAMS
    // ─────────────────────────────────────────────────
    private void viewAvailableExams() {
        ConsolePrinter.header("Available Exams");

        List<Exam> exams = examDAO.getAllExams();

        if (exams.isEmpty()) {
            ConsolePrinter.info(
                    "No exams available yet. " +
                            "Check back later!"
            );
            return;
        }

        System.out.printf(
                "  %-4s | %-22s | %-10s | %4s | " +
                        "%6s | %s%n",
                "ID", "Exam Name", "Subject",
                "Qs", "Time", "Status"
        );
        ConsolePrinter.divider(70);

        for (Exam e : exams) {
            // Show if student already attempted this
            boolean done = attemptDAO.hasAttempted(
                    currentStudent.getId(), e.getId()
            );

            System.out.printf(
                    "  %-4d | %-22s | %-10s | " +
                            "%4d | %5d m | %s%n",
                    e.getId(),
                    ConsolePrinter.truncate(
                            e.getExamName(), 22
                    ),
                    ConsolePrinter.truncate(
                            e.getSubject(), 10
                    ),
                    e.getTotalQuestions(),
                    e.getTimeLimitMins(),
                    done ? "✅ Done" : "🔵 Available"
            );
        }

        ConsolePrinter.divider(70);
    }

    // ─────────────────────────────────────────────────
    // TAKE AN EXAM
    // ─────────────────────────────────────────────────
    /**
     * The core student experience.
     * Walks student through exam question by question.
     *
     * Full flow:
     * 1. Student picks exam
     * 2. System checks re-attempt
     * 3. Confirm start
     * 4. Loop through questions → collect answers
     * 5. Submit → batch save → stored procedure
     * 6. Show scorecard immediately
     */
    private void takeExam() {
        ConsolePrinter.header("Take an Exam");

        // Show available exams first
        List<Exam> exams = examDAO.getAllExams();

        if (exams.isEmpty()) {
            ConsolePrinter.info(
                    "No exams available."
            );
            return;
        }

        // Only show exams student hasn't done yet
        List<Exam> available = new ArrayList<>();
        for (Exam e : exams) {
            if (!attemptDAO.hasAttempted(
                    currentStudent.getId(),
                    e.getId()
            )) {
                available.add(e);
            }
        }

        if (available.isEmpty()) {
            ConsolePrinter.success(
                    "You have completed all " +
                            "available exams! 🎉"
            );
            return;
        }

        System.out.println("  Available exams:");
        for (Exam e : available) {
            System.out.printf(
                    "  [%d] %-22s | %s | " +
                            "%d Qs | %d mins%n",
                    e.getId(),
                    e.getExamName(),
                    e.getSubject(),
                    e.getTotalQuestions(),
                    e.getTimeLimitMins()
            );
        }

        int examId = readInt("\n  Enter exam ID");

        // Verify chosen exam is in available list
        Exam chosenExam = null;
        for (Exam e : available) {
            if (e.getId() == examId) {
                chosenExam = e;
                break;
            }
        }

        if (chosenExam == null) {
            ConsolePrinter.error(
                    "Invalid exam ID or " +
                            "already attempted."
            );
            return;
        }

        // Confirm before starting
        System.out.println();
        System.out.printf(
                "  Exam     : %s%n",
                chosenExam.getExamName()
        );
        System.out.printf(
                "  Subject  : %s%n",
                chosenExam.getSubject()
        );
        System.out.printf(
                "  Questions: %d%n",
                chosenExam.getTotalQuestions()
        );
        System.out.printf(
                "  Time     : %d minutes%n",
                chosenExam.getTimeLimitMins()
        );
        System.out.println();
        ConsolePrinter.warning(
                "Once started, this attempt is recorded. " +
                        "You cannot re-attempt."
        );

        String confirm = readString(
                "Start exam? (yes/no)"
        );
        if (!confirm.equalsIgnoreCase("yes")) {
            ConsolePrinter.info("Exam cancelled.");
            return;
        }

        // ── START ATTEMPT ─────────────────────────
        int attemptId = attemptDAO.startAttempt(
                currentStudent.getId(), examId
        );

        if (attemptId == -1) {
            ConsolePrinter.error(
                    "Could not start exam. Try again."
            );
            return;
        }

        // ── FETCH QUESTIONS ───────────────────────
        List<Question> questions =
                examDAO.getExamQuestions(examId);

        if (questions.isEmpty()) {
            ConsolePrinter.error(
                    "No questions found for this exam."
            );
            attemptDAO.abandonAttempt(attemptId);
            return;
        }

        // ── ANSWER LOOP ───────────────────────────
        List<Answer> answers = new ArrayList<>();

        System.out.println();
        ConsolePrinter.success(
                "Exam started! Answer each question."
        );
        ConsolePrinter.info(
                "Press S to skip a question."
        );

        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);

            // Print question using ConsolePrinter
            // helper — clean formatted output
            ConsolePrinter.printQuestion(
                    i + 1,
                    questions.size(),
                    q.getQuestionText(),
                    q.getOptionA(),
                    q.getOptionB(),
                    q.getOptionC(),
                    q.getOptionD()
            );

            // Read answer with validation
            char chosen;
            while (true) {
                String input = readString(
                        "Your answer (A/B/C/D / S=skip / X=exit)"
                ).toUpperCase().trim();

                if (input.equals("X")) {
                    // Student wants to exit midway
                    System.out.println();
                    ConsolePrinter.warning(
                            "Exiting exam. This attempt will " +
                                    "be marked as ABANDONED."
                    );
                    ConsolePrinter.warning(
                            "You will NOT be able to re-attempt."
                    );

                    String exitConfirm = readString(
                            "Are you sure? (yes/no)"
                    );

                    if (exitConfirm.equalsIgnoreCase("yes")) {
                        // Mark attempt as abandoned
                        attemptDAO.abandonAttempt(attemptId);
                        ConsolePrinter.info(
                                "Exam abandoned. Returning to menu."
                        );
                        return;
                    }
                    // If no → continue exam
                    continue;
                }

                if (input.equals("A") ||
                        input.equals("B") ||
                        input.equals("C") ||
                        input.equals("D")) {
                    chosen = input.charAt(0);
                    break;
                } else if (input.equals("S")) {
                    // 0 = skipped (null in DB)
                    chosen = 0;
                    ConsolePrinter.info("Skipped.");
                    break;
                }
                ConsolePrinter.error(
                        "Enter A, B, C, D, S, or X."
                );
            }

            answers.add(new Answer(
                    attemptId, q.getId(), chosen
            ));
        }

        // ── SUBMIT ────────────────────────────────
        System.out.println();
        ConsolePrinter.info(
                "Submitting your answers..."
        );

        boolean submitted = attemptDAO.submitAttempt(
                attemptId, answers
        );

        if (!submitted) {
            ConsolePrinter.error(
                    "Submission failed. " +
                            "Please contact admin."
            );
            return;
        }

        // ── SHOW SCORECARD ────────────────────────
        // Small pause before showing results
        // feels natural — like real exam systems
        try { Thread.sleep(800); }
        catch (InterruptedException ignored) {}

        resultDAO.printScorecard(attemptId);
        SessionLogger.examAttempted();

    }

    // ─────────────────────────────────────────────────
    // MY EXAM HISTORY
    // ─────────────────────────────────────────────────
    private void viewMyHistory() {
        ConsolePrinter.header("My Exam History");

        attemptDAO.printStudentHistory(
                currentStudent.getId()
        );

        // Ask if they want to see a scorecard
        System.out.println();
        String viewScore = readString(
                "View scorecard for an attempt? (yes/no)"
        );

        if (viewScore.equalsIgnoreCase("yes")) {
            int attemptId = readInt("Enter attempt ID");

            // Security check — verify this attempt
            // belongs to the logged-in student
            if (!resultDAO.attemptBelongsToStudent(
                    attemptId,
                    currentStudent.getId()
            )) {
                ConsolePrinter.error(
                        "Attempt ID " + attemptId +
                                " not found in your history."
                );
                return;
            }

            resultDAO.printScorecard(attemptId);
        }
        SessionLogger.scorecardViewed();
    }

    // ─────────────────────────────────────────────────
    // MY STATS
    // ─────────────────────────────────────────────────
    private void viewMyStats() {
        resultDAO.printMyStats(
                currentStudent.getId()
        );
    }

    // ─────────────────────────────────────────────────
    // INPUT HELPERS
    // ─────────────────────────────────────────────────
    private int readInt(String prompt) {
        while (true) {
            System.out.print("  " + prompt + ": ");
            String input = sc.nextLine().trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                ConsolePrinter.warning(
                        "Enter a valid number."
                );
            }
        }
    }

    private String readString(String prompt) {
        while (true) {
            System.out.print("  " + prompt + ": ");
            String input = sc.nextLine().trim();
            if (!input.isEmpty()) return input;
            ConsolePrinter.warning(
                    "This field cannot be empty."
            );
        }
    }
}