package com.examengine.model;

/**
 * Represents one MCQ question in the question bank.
 *
 * correctOption stores 'A', 'B', 'C', or 'D'.
 * difficulty stores 'EASY', 'MEDIUM', or 'HARD'.
 *
 * Two constructors:
 * 1. For adding new question (no id)
 * 2. For reading from DB (has id)
 */
public class Question {

    private int    id;
    private String subject;
    private String questionText;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    private char   correctOption;
    private String difficulty;

    // For inserting new question
    public Question(String subject,
                    String questionText,
                    String optionA, String optionB,
                    String optionC, String optionD,
                    char correctOption,
                    String difficulty) {
        this.subject       = subject;
        this.questionText  = questionText;
        this.optionA       = optionA;
        this.optionB       = optionB;
        this.optionC       = optionC;
        this.optionD       = optionD;
        this.correctOption = correctOption;
        this.difficulty    = difficulty;
    }

    // For reading from DB
    public Question(int id, String subject,
                    String questionText,
                    String optionA, String optionB,
                    String optionC, String optionD,
                    char correctOption,
                    String difficulty) {
        this(subject, questionText,
                optionA, optionB,
                optionC, optionD,
                correctOption, difficulty);
        this.id = id;
    }

    public int    getId()            { return id; }
    public String getSubject()       { return subject; }
    public String getQuestionText()  { return questionText; }
    public String getOptionA()       { return optionA; }
    public String getOptionB()       { return optionB; }
    public String getOptionC()       { return optionC; }
    public String getOptionD()       { return optionD; }
    public char   getCorrectOption() { return correctOption; }
    public String getDifficulty()    { return difficulty; }
}