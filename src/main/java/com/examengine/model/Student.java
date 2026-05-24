package com.examengine.model;

/**
 * Represents a student in the system.
 * password_hash is stored — never plain password.
 *
 * Two constructors:
 * 1. For registration (no id yet — DB assigns it)
 * 2. For reading from DB (has id)
 */
public class Student {

    private int    id;
    private String name;
    private String email;
    private String passwordHash;

    // For registration — DB assigns ID
    public Student(String name, String email,
                   String passwordHash) {
        this.name         = name;
        this.email        = email;
        this.passwordHash = passwordHash;
    }

    // For reading from DB — ID known
    public Student(int id, String name,
                   String email, String passwordHash) {
        this.id           = id;
        this.name         = name;
        this.email        = email;
        this.passwordHash = passwordHash;
    }

    public int    getId()           { return id; }
    public String getName()         { return name; }
    public String getEmail()        { return email; }
    public String getPasswordHash() { return passwordHash; }
}