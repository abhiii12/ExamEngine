package com.examengine.model;

/**
 * Represents one exam attempt by one student.
 *
 * status values:
 * IN_PROGRESS → exam started, not submitted yet
 * COMPLETED   → submitted and scored
 * ABANDONED   → started but never finished
 *
 * score is filled by stored procedure
 * after student submits.
 */
public class Attempt {

    private int    id;
    private int    studentId;
    private int    examId;
    private int    score;
    private String status;

    // For creating new attempt
    public Attempt(int studentId, int examId) {
        this.studentId = studentId;
        this.examId    = examId;
        this.status    = "IN_PROGRESS";
        this.score     = 0;
    }

    // For reading from DB
    public Attempt(int id, int studentId,
                   int examId, int score,
                   String status) {
        this.id        = id;
        this.studentId = studentId;
        this.examId    = examId;
        this.score     = score;
        this.status    = status;
    }

    public int    getId()        { return id; }
    public int    getStudentId() { return studentId; }
    public int    getExamId()    { return examId; }
    public int    getScore()     { return score; }
    public String getStatus()    { return status; }
}