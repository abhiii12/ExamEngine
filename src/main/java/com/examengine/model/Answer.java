package com.examengine.model;

/**
 * Represents one answer given by student
 * for one question in one attempt.
 *
 * chosenOption: 'A', 'B', 'C', 'D', or 0 if skipped
 * isCorrect: set by stored procedure after submission
 *
 * One attempt has many answers —
 * one per question in the exam.
 */
public class Answer {

    private int     id;
    private int     attemptId;
    private int     questionId;
    private char    chosenOption;
    private boolean isCorrect;

    // For recording answer during exam
    public Answer(int attemptId, int questionId,
                  char chosenOption) {
        this.attemptId    = attemptId;
        this.questionId   = questionId;
        this.chosenOption = chosenOption;
        this.isCorrect    = false;
        // isCorrect set by stored procedure later
    }

    // For reading from DB
    public Answer(int id, int attemptId,
                  int questionId, char chosenOption,
                  boolean isCorrect) {
        this.id           = id;
        this.attemptId    = attemptId;
        this.questionId   = questionId;
        this.chosenOption = chosenOption;
        this.isCorrect    = isCorrect;
    }

    public int     getId()           { return id; }
    public int     getAttemptId()    { return attemptId; }
    public int     getQuestionId()   { return questionId; }
    public char    getChosenOption() { return chosenOption; }
    public boolean isCorrect()       { return isCorrect; }
}