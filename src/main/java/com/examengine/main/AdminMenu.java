package com.examengine.main;

import com.examengine.dao.*;
import com.examengine.model.*;
import com.examengine.util.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Admin menu — full control of the system.
 *
 * Admin can:
 * - View and manage students
 * - Add questions to question bank
 * - Create exams
 * - View all results and stats
 * - Export question bank to XML
 *
 * No login required for admin in this version.
 * In production, admin would have credentials too.
 */
public class AdminMenu {

    private final StudentDAO    studentDAO;
    private final QuestionDAO   questionDAO;
    private final ExamDAO       examDAO;
    private final AttemptDAO    attemptDAO;
    private final ResultDAO     resultDAO;
    private final Scanner       sc;

    public AdminMenu(Scanner sc) {
        this.sc          = sc;
        this.studentDAO  = new StudentDAO();
        this.questionDAO = new QuestionDAO();
        this.examDAO     = new ExamDAO();
        this.attemptDAO  = new AttemptDAO();
        this.resultDAO   = new ResultDAO();
    }

    // ─────────────────────────────────────────────────
    // ENTRY POINT
    // ─────────────────────────────────────────────────
    /**
     * Main loop for admin session.
     * Runs until admin chooses to exit.
     */
    public void start() {

        // Show system overview when admin logs in
        resultDAO.printSystemStats();

        boolean running = true;

        while (running) {
            printMenu();
            int choice = readInt("Choice");

            switch (choice) {

                // ── STUDENTS ──────────────────────
                case 1  -> viewAllStudents();
                case 2  -> viewStudentCount();

                // ── QUESTIONS ─────────────────────
                case 3  -> addQuestion();
                case 4  -> viewQuestions();
                case 5  -> exportQuestionBank();

                // ── EXAMS ─────────────────────────
                case 6  -> createExam();
                case 7  -> viewAllExams();
                case 8  -> viewExamStats();

                // ── RESULTS ───────────────────────
                case 9  -> viewTopperBoard();
                case 10 -> viewSystemStats();

                // ── EXIT ──────────────────────────
                case 0  -> running = false;

                default -> ConsolePrinter.warning(
                        "Invalid choice. Enter 0–10."
                );
            }
        }
    }

    // ─────────────────────────────────────────────────
    // MENU DISPLAY
    // ─────────────────────────────────────────────────
    private void printMenu() {
        System.out.println();
        ConsolePrinter.doubleDivider(45);
        System.out.println(
                "  🔐 ADMIN PANEL"
        );
        ConsolePrinter.doubleDivider(45);
        System.out.println(
                "  ── STUDENTS ─────────────────────"
        );
        System.out.println("  1.  View All Students");
        System.out.println("  2.  Student Count");
        System.out.println();
        System.out.println(
                "  ── QUESTIONS ────────────────────"
        );
        System.out.println("  3.  Add Question");
        System.out.println("  4.  View Questions by Subject");
        System.out.println("  5.  Export Question Bank (XML)");
        System.out.println();
        System.out.println(
                "  ── EXAMS ────────────────────────"
        );
        System.out.println("  6.  Create New Exam");
        System.out.println("  7.  View All Exams");
        System.out.println("  8.  Exam Statistics");
        System.out.println();
        System.out.println(
                "  ── REPORTS ──────────────────────"
        );
        System.out.println("  9.  Topper Board (per exam)");
        System.out.println("  10. System Overview");
        System.out.println();
        System.out.println("  0.  Back to Main Menu");
        ConsolePrinter.doubleDivider(45);
    }

    // ─────────────────────────────────────────────────
    // STUDENT FLOWS
    // ─────────────────────────────────────────────────
    private void viewAllStudents() {
        ConsolePrinter.header("All Registered Students");

        List<Student> students =
                studentDAO.getAllStudents();

        if (students.isEmpty()) {
            ConsolePrinter.empty("students");
            return;
        }

        System.out.printf(
                "  %-4s | %-22s | %s%n",
                "ID", "Name", "Email"
        );
        ConsolePrinter.divider(55);

        for (Student s : students) {
            System.out.printf(
                    "  %-4d | %-22s | %s%n",
                    s.getId(),
                    ConsolePrinter.truncate(
                            s.getName(), 22
                    ),
                    ConsolePrinter.truncate(
                            s.getEmail(), 28
                    )
            );
        }

        ConsolePrinter.divider(55);
        ConsolePrinter.info(
                "Total: " + students.size()
        );
    }

    private void viewStudentCount() {
        List<Student> all = studentDAO.getAllStudents();
        ConsolePrinter.info(
                "Total registered students: "
                        + all.size()
        );
    }

    // ─────────────────────────────────────────────────
    // QUESTION FLOWS
    // ─────────────────────────────────────────────────
    private void addQuestion() {
        ConsolePrinter.header("Add New Question");

        String subject = readString("Subject " +
                "(e.g. Java, DBMS, Python)");

        System.out.println();
        System.out.println(
                "  Enter the question text:"
        );
        String questionText = readString("Question");

        System.out.println();
        System.out.println("  Enter the 4 options:");
        String optA = readString("Option A");
        String optB = readString("Option B");
        String optC = readString("Option C");
        String optD = readString("Option D");

        // Read correct option with validation
        char correct;
        while (true) {
            String input = readString(
                    "Correct option (A/B/C/D)"
            ).toUpperCase().trim();

            if (input.equals("A") ||
                    input.equals("B") ||
                    input.equals("C") ||
                    input.equals("D")) {
                correct = input.charAt(0);
                break;
            }
            ConsolePrinter.error(
                    "Enter A, B, C, or D only."
            );
        }

        // Read difficulty with validation
        String difficulty;
        while (true) {
            difficulty = readString(
                    "Difficulty (EASY/MEDIUM/HARD)"
            ).toUpperCase().trim();

            if (difficulty.equals("EASY") ||
                    difficulty.equals("MEDIUM") ||
                    difficulty.equals("HARD")) {
                break;
            }
            ConsolePrinter.error(
                    "Enter EASY, MEDIUM, or HARD."
            );
        }

        // Show preview before saving
        System.out.println();
        ConsolePrinter.subHeader("Preview");
        System.out.println(
                "  Subject    : " + subject
        );
        System.out.println(
                "  Question   : " + questionText
        );
        System.out.println("  A. " + optA);
        System.out.println("  B. " + optB);
        System.out.println("  C. " + optC);
        System.out.println("  D. " + optD);
        System.out.println(
                "  Correct    : " + correct
        );
        System.out.println(
                "  Difficulty : " + difficulty
        );

        String confirm = readString(
                "\n  Save question? (yes/no)"
        );

        if (!confirm.equalsIgnoreCase("yes")) {
            ConsolePrinter.info("Cancelled.");
            return;
        }

        Question q = new Question(
                subject, questionText,
                optA, optB, optC, optD,
                correct, difficulty
        );

        int id = questionDAO.addQuestion(q);

        if (id > 0) {
            ConsolePrinter.success(
                    "Question added! ID = " + id
            );
        }
        SessionLogger.questionAdded();
    }

    private void viewQuestions() {
        ConsolePrinter.header(
                "View Questions by Subject"
        );

        String subject = readString(
                "Enter subject name"
        );

        List<Question> questions =
                questionDAO.getQuestionsBySubject(subject);

        if (questions.isEmpty()) {
            ConsolePrinter.empty(
                    "questions for: " + subject
            );
            return;
        }

        ConsolePrinter.info(
                questions.size() +
                        " question(s) in: " + subject
        );
        System.out.println();

        int num = 1;
        for (Question q : questions) {
            System.out.printf(
                    "  [%d] ID:%-4d [%s] %s%n",
                    num++, q.getId(),
                    q.getDifficulty(),
                    ConsolePrinter.truncate(
                            q.getQuestionText(), 45
                    )
            );
            System.out.println(
                    "       A. " + ConsolePrinter
                            .truncate(q.getOptionA(), 40)
            );
            System.out.println(
                    "       B. " + ConsolePrinter
                            .truncate(q.getOptionB(), 40)
            );
            System.out.println(
                    "       C. " + ConsolePrinter
                            .truncate(q.getOptionC(), 40)
            );
            System.out.println(
                    "       D. " + ConsolePrinter
                            .truncate(q.getOptionD(), 40)
            );
            System.out.printf(
                    "       Correct: %s%n",
                    q.getCorrectOption()
            );
            System.out.println();
        }
    }

    private void exportQuestionBank() {
        ConsolePrinter.header(
                "Export Question Bank to XML"
        );

        ConsolePrinter.info(
                "Total questions: " +
                        questionDAO.getTotalCount()
        );

        String path = readString(
                "Output file path " +
                        "(e.g. C:\\question_bank.xml)"
        );

        questionDAO.exportToXML(path);
        SessionLogger.xmlExported();
    }

    // ─────────────────────────────────────────────────
    // EXAM FLOWS
    // ─────────────────────────────────────────────────
    private void createExam() {
        ConsolePrinter.header("Create New Exam");

        String examName = readString("Exam name");
        String subject  = readString(
                "Subject (must match questions subject)"
        );

        // Check how many questions exist for subject
        List<Question> available =
                questionDAO.getQuestionsBySubject(subject);

        if (available.isEmpty()) {
            ConsolePrinter.error(
                    "No questions found for: " + subject +
                            "\nAdd questions first (option 3)."
            );
            return;
        }

        ConsolePrinter.info(
                available.size() +
                        " questions available for: " + subject
        );

        int numQuestions;
        while (true) {
            numQuestions = readInt(
                    "Number of questions for this exam " +
                            "(max " + available.size() + ")"
            );
            if (numQuestions > 0 &&
                    numQuestions <= available.size()) {
                break;
            }
            ConsolePrinter.error(
                    "Must be between 1 and " +
                            available.size()
            );
        }

        int timeLimitMins = readInt(
                "Time limit in minutes"
        );

        // Fetch random questions for this exam
        List<Question> selected =
                questionDAO.getRandomQuestions(
                        subject, numQuestions
                );

        // Extract IDs from selected questions
        List<Integer> questionIds = new ArrayList<>();
        for (Question q : selected) {
            questionIds.add(q.getId());
        }

        // Preview exam before creating
        System.out.println();
        ConsolePrinter.subHeader("Exam Preview");
        System.out.println(
                "  Name       : " + examName
        );
        System.out.println(
                "  Subject    : " + subject
        );
        System.out.println(
                "  Questions  : " + numQuestions
        );
        System.out.println(
                "  Time       : " + timeLimitMins +
                        " minutes"
        );
        System.out.println();
        System.out.println(
                "  Selected questions:"
        );
        for (Question q : selected) {
            System.out.printf(
                    "  [%d] %s%n",
                    q.getId(),
                    ConsolePrinter.truncate(
                            q.getQuestionText(), 50
                    )
            );
        }

        String confirm = readString(
                "\n  Create exam? (yes/no)"
        );
        if (!confirm.equalsIgnoreCase("yes")) {
            ConsolePrinter.info("Cancelled.");
            return;
        }

        Exam exam = new Exam(
                examName, subject,
                numQuestions, timeLimitMins
        );

        int examId = examDAO.createExam(
                exam, questionIds
        );

        if (examId > 0) {
            ConsolePrinter.success(
                    "Exam created! ID = " + examId
            );
        }
        SessionLogger.examCreated();
    }

    private void viewAllExams() {
        ConsolePrinter.header("All Exams");

        List<Exam> exams = examDAO.getAllExams();

        if (exams.isEmpty()) {
            ConsolePrinter.empty("exams");
            return;
        }

        System.out.printf(
                "  %-4s | %-22s | %-10s | %4s | %s%n",
                "ID", "Name", "Subject",
                "Qs", "Time"
        );
        ConsolePrinter.divider(60);

        for (Exam e : exams) {
            System.out.printf(
                    "  %-4d | %-22s | %-10s | %4d | %d mins%n",
                    e.getId(),
                    ConsolePrinter.truncate(
                            e.getExamName(), 22
                    ),
                    ConsolePrinter.truncate(
                            e.getSubject(), 10
                    ),
                    e.getTotalQuestions(),
                    e.getTimeLimitMins()
            );
        }

        ConsolePrinter.divider(60);
    }

    private void viewExamStats() {
        ConsolePrinter.header("Exam Statistics");
        examDAO.printExamStats();
    }

    // ─────────────────────────────────────────────────
    // REPORT FLOWS
    // ─────────────────────────────────────────────────
    private void viewTopperBoard() {
        ConsolePrinter.header("Topper Board");

        List<Exam> exams = examDAO.getAllExams();

        if (exams.isEmpty()) {
            ConsolePrinter.empty("exams");
            return;
        }

        // Show available exams first
        System.out.println("  Available exams:");
        for (Exam e : exams) {
            System.out.printf(
                    "  [%d] %s — %s%n",
                    e.getId(),
                    e.getExamName(),
                    e.getSubject()
            );
        }

        int examId = readInt(
                "\n  Enter exam ID"
        );

        resultDAO.printTopperBoard(examId);
    }

    private void viewSystemStats() {
        resultDAO.printSystemStats();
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