package com.examengine.model;

/**
 * Represents an exam created by admin.
 * An exam has a name, subject, number of questions,
 * and a time limit.
 *
 * Questions are linked via exam_questions table —
 * not stored here directly.
 */
public class Exam {

    private int    id;
    private String examName;
    private String subject;
    private int    totalQuestions;
    private int    timeLimitMins;

    // For creating new exam
    public Exam(String examName, String subject,
                int totalQuestions,
                int timeLimitMins) {
        this.examName       = examName;
        this.subject        = subject;
        this.totalQuestions = totalQuestions;
        this.timeLimitMins  = timeLimitMins;
    }

    // For reading from DB
    public Exam(int id, String examName,
                String subject, int totalQuestions,
                int timeLimitMins) {
        this(examName, subject,
                totalQuestions, timeLimitMins);
        this.id = id;
    }

    public int    getId()             { return id; }
    public String getExamName()       { return examName; }
    public String getSubject()        { return subject; }
    public int    getTotalQuestions() { return totalQuestions; }
    public int    getTimeLimitMins()  { return timeLimitMins; }
}