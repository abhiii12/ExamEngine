# 🎓 ExamEngine — Online Exam Simulator

![Java](https://img.shields.io/badge/Java-17%2B-orange?logo=java)
![MySQL](https://img.shields.io/badge/MySQL-8.0-blue?logo=mysql)
![JDBC](https://img.shields.io/badge/JDBC-Pure%20Java-green)
![HikariCP](https://img.shields.io/badge/HikariCP-5.1.0-yellow)
![License](https://img.shields.io/badge/License-MIT-lightgrey)

A **command-line online exam simulator** built with
Pure Java and JDBC — no frameworks.

Two roles: **Admin** builds question banks and creates
exams. **Students** register, attempt exams, and get
instant scorecards showing every answer vs correct answer.

Built as a deep-dive JDBC project covering transactions,
batch processing, stored procedures, CLOB streaming,
connection pooling, and security best practices.

---

## ✨ Features

### 🔐 Admin Panel
- Add questions to question bank (MCQ with difficulty)
- Create exams with random question selection
- View exam statistics — attempts + average scores
- Topper board per exam with 🥇🥈🥉 medals
- Export entire question bank to XML via CLOB streaming
- System overview dashboard

### 🎓 Student Portal
- Register with email + hashed password (SHA-256)
- Login with credential verification
- View available exams with attempt status
- Take MCQ exams question by question
- Skip questions or exit exam midway
- **Re-attempt prevention** — one attempt per exam
- Instant scorecard: your answer vs correct answer
- Full exam history with scores
- Personal performance stats with progress bar

### 🛡️ Security & Integrity
- Passwords hashed with SHA-256 — never stored plain
- SQL injection prevented via PreparedStatement
- Re-attempt blocked at both app and DB level
  (UNIQUE constraint)
- Scorecard access verified — students see only
  their own results
- Transaction rollback on any exam submission failure

---

## 🛠 Tech Stack

| Technology | Version | Purpose |
|---|---|---|
| Java | 17+ | Core language |
| JDBC | 4.0 | Database connectivity |
| MySQL | 8.0 | Relational database |
| HikariCP | 5.1.0 | Connection pooling |
| Maven | 3.x | Dependency management |
| SHA-256 | Built-in | Password hashing |

> No Spring. No Hibernate. No ORM.
> Every DB call is raw JDBC — intentionally.

---

## 🗄 Database Schema

         ┌─────────────┐             ┌─────────────────┐
         │  students   │             │    questions    │
         ├─────────────┤             ├─────────────────┤
         │ id (PK)     │             │ id (PK)         │
         │ name        │             │ subject         │
         │ email UNIQUE│             │ question_text   │
         │password_hash│             │ option_a/b/c/d  │
         │ created_at  │             │ correct_option  │
         └──────┬──────┘             │ difficulty      │
                │                    └────────┬────────┘
                │                             │
                │                    ┌────────┴────────┐
                │                    │     exams       │
                │                    ├─────────────────┤
                │                    │ id (PK)         │
                │                    │ exam_name       │
                │                    │ subject         │
                │                    │ total_questions │
                │                    │ time_limit_mins │
                │                    └────────┬────────┘
                │                             │
                │                    ┌────────┴────────┐
                │                    │ exam_questions  │
                │                    ├─────────────────┤
                │                    │ exam_id (FK)    │
                │                    │ question_id(FK) │
                │                    └─────────────────┘
                │
                │    ┌─────────────────────────┐
                └─── │       attempts          │
                     ├─────────────────────────┤
                     │ id (PK)                 │
                     │ student_id (FK)         │
                     │ exam_id (FK)            │
                     │ score                   │
                     │ status                  │
                     │ UNIQUE(student,exam) ←──── re-attempt lock
                     └──────────┬──────────────┘
                                │
                     ┌──────────┴──────────────┐
                     │        answers          │
                     ├─────────────────────────┤
                     │ id (PK)                 │
                     │ attempt_id (FK)         │
                     │ question_id (FK)        │
                     │ chosen_option           │
                     │ is_correct              │
                     └─────────────────────────┘


---

## 📖 JDBC Concepts Covered

| Concept | Where Used |
|---|---|
| `PreparedStatement` | Every query — SQL injection prevention |
| `CallableStatement` | `calculate_score` stored procedure |
| `Stored Procedure` | Auto-scores exam after submission |
| `Transactions` | Exam creation + answer submission |
| `Batch Processing` | Saving all answers in one DB trip |
| `RETURN_GENERATED_KEYS` | Getting IDs after INSERT |
| `CLOB / setCharacterStream` | Question bank XML export |
| `Connection Pooling` | HikariCP — production grade |
| `SQLException` subclasses | Specific error handling |
| `JOIN` queries (3 tables) | Scorecard — answers+questions |
| `CASE WHEN` in SQL | Option text in scorecard |
| `COALESCE` | Null-safe aggregate calculations |
| `ORDER BY RAND()` | Random question selection |
| `UNIQUE` constraint | Re-attempt prevention at DB level |
| `SHA-256` hashing | Password security |
| DAO Pattern | Separate DAO per table |

---

## 📁 Project Structure

     src/main/java/com/examengine/
     ├── model/
     │   ├── Student.java
     │   ├── Question.java
     │   ├── Exam.java
     │   ├── Attempt.java
     │   └── Answer.java
     ├── dao/
     │   ├── StudentDAO.java
     │   ├── QuestionDAO.java
     │   ├── ExamDAO.java
     │   ├── AttemptDAO.java
     │   └── ResultDAO.java
     ├── util/
     │   ├── DBConnection.java
     │   ├── PasswordUtil.java
     │   ├── ConsolePrinter.java
     │   ├── InputValidator.java
     │   ├── WelcomeScreen.java
     │   └── SessionLogger.java
     └── main/
     ├── AdminMenu.java
     ├── StudentMenu.java
     └── ExamEngineApp.java
     src/main/resources/
     └── db.properties.example
     db/
     ├── schema.sql
     ├── stored_procedures.sql
     └── seed_data.sql

---

## 🚀 Setup & Run

### Prerequisites

    ✅ Java 17 or higher
    ✅ MySQL 8.0 running locally
    ✅ Maven 3.x
    ✅ IntelliJ IDEA (recommended)

### Step 1 — Clone
```bash
git clone https://github.com/YOUR_USERNAME/ExamEngine.git
cd ExamEngine
```

### Step 2 — Create Database
```bash
mysql -u root -p
source db/schema.sql
source db/stored_procedures.sql
source db/seed_data.sql
```

### Step 3 — Configure Credentials
```bash
cp src/main/resources/db.properties.example \
   src/main/resources/db.properties

# Edit db.properties with your MySQL credentials
```

### Step 4 — Run
```bash
mvn compile exec:java \
  -Dexec.mainClass="com.examengine.main.ExamEngineApp"
```

Or in IntelliJ:
  Open ExamEngineApp.java → click ▶ Run

---

## 🖥 Screenshots

### Scorecard (The Showstopper Feature)

    ══════════════════════════════════════════════════════════
    SCORECARD — Java Basics Quiz
    ══════════════════════════════════════════════════════════
    Student     : Rahul Sharma
    Score       : 4 / 5
    Percentage  : 80.0%
    Result      : ✅ PASS
    ══════════════════════════════════════════════════════════
    Q1. What is polymorphism in Java?
    Your answer  : B — Ability of object to take many forms
    Correct      : B ✅
    Q2. What does JVM stand for?
    Your answer  : A — Java Virtual Memory
    Correct      : C — Java Virtual Machine ❌
    Q3. Which keyword is used to inherit?
    Your answer  : B — extends
    Correct      : B ✅
    Q4. Which is NOT a Java primitive?
    Your answer  : C — String
    Correct      : C ✅
    Q5. Output of 10 % 3?
    Your answer  : B — 1
    Correct      : B ✅
    ──────────────────────────────────────────────────────────
    Score  [████████████████░░░░]  80.0%  ✅ PASS
    ══════════════════════════════════════════════════════════
    
    ### Topper Board
    ══════════════════════════════════════════════════
    TOPPER BOARD — Java Basics Quiz
    ══════════════════════════════════════════════════
    Rank  | Student                 | Score    | Pct
    ──────────────────────────────────────────────────
    🥇  1 | Rahul Sharma            | 4/5      | 80.0%
    🥈  2 | Priya Singh             | 3/5      | 60.0%
    🥉  3 | Arjun Mehta             | 2/5      | 40.0%
    ──────────────────────────────────────────────────

---

## 💡 What I Learned

**Stored procedures belong in the DB, not Java**
Calculating exam scores in Java would mean:
fetch all answers → loop → count correct → update DB.
A stored procedure does all this in ONE DB call.
Faster, cleaner, and the logic stays with the data.

**Transactions protect exam integrity**
If saving answer 8 of 10 fails and we've already
committed answers 1-7, the score is wrong forever.
Wrapping all answers in one transaction means
either the full attempt saves or nothing saves.

**UNIQUE constraints are business logic too**
Preventing re-attempts is an application rule.
Enforcing it only in Java means a clever user
could bypass it. Enforcing it at DB level with a
UNIQUE constraint makes it truly impossible.

**Password hashing is non-negotiable**
Storing plain passwords is a career-ending mistake
in production. SHA-256 hashing takes 3 lines of
code and makes your users' data genuinely secure.

**CASE WHEN in SQL is powerful**
The scorecard shows "Your answer: B — extends".
Getting the option text for a chosen letter
requires CASE WHEN in SQL. Without it, you'd
need a separate query per question — very slow.

---

## 📄 License

MIT — free to use, learn from, build on.

---

## 🤝 Connect

Built by Abhishek

https://abhiishekyadav.netlify.app/

*If this project helped you understand JDBC deeply,
a ⭐ means a lot!*