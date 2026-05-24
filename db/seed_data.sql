USE examengine;

-- ── JAVA QUESTIONS ────────────────────────────
INSERT INTO questions
(subject, question_text, option_a, option_b,
 option_c, option_d, correct_option, difficulty)
VALUES
('Java',
 'What is polymorphism in Java?',
 'A way to create objects',
 'Ability of an object to take many forms',
 'A type of loop structure',
 'A database design pattern',
 'B', 'MEDIUM'),

('Java',
 'Which keyword is used to inherit a class?',
 'implements', 'extends', 'inherits', 'super',
 'B', 'EASY'),

('Java',
 'What does JVM stand for?',
 'Java Virtual Memory',
 'Java Variable Machine',
 'Java Virtual Machine',
 'Java Verified Module',
 'C', 'EASY'),

('Java',
 'Which of these is NOT a Java primitive type?',
 'int', 'boolean', 'String', 'char',
 'C', 'MEDIUM'),

('Java',
 'What is the output of 10 % 3 in Java?',
 '3', '1', '0', '2',
 'B', 'EASY'),

('Java',
 'Which interface does HashMap implement?',
 'List', 'Set', 'Map', 'Collection',
 'C', 'MEDIUM'),

('Java',
 'What is a NullPointerException?',
 'Using an array out of bounds',
 'Dividing by zero',
 'Accessing a method on null object reference',
 'Running out of memory',
 'C', 'MEDIUM'),

('Java',
 'Which keyword prevents method overriding?',
 'static', 'final', 'private', 'abstract',
 'B', 'HARD'),

-- ── DBMS QUESTIONS ────────────────────────────
('DBMS',
 'What does SQL stand for?',
 'Structured Query Language',
 'Simple Query Language',
 'Sequential Query Logic',
 'Standard Question Language',
 'A', 'EASY'),

('DBMS',
 'Which SQL command retrieves data?',
 'INSERT', 'UPDATE', 'SELECT', 'DELETE',
 'C', 'EASY'),

('DBMS',
 'What is a PRIMARY KEY?',
 'A key used for encryption',
 'Uniquely identifies each row in a table',
 'First column in any table',
 'A foreign key reference',
 'B', 'EASY'),

('DBMS',
 'Which JOIN returns only matching rows from both tables?',
 'LEFT JOIN', 'RIGHT JOIN',
 'FULL JOIN', 'INNER JOIN',
 'D', 'MEDIUM'),

('DBMS',
 'What does ACID stand for in transactions?',
 'Array, Class, Index, Data',
 'Atomicity, Consistency, Isolation, Durability',
 'Access, Control, Index, Database',
 'Aggregate, Count, Insert, Delete',
 'B', 'HARD'),

('DBMS',
 'Which clause filters groups after GROUP BY?',
 'WHERE', 'HAVING', 'ORDER BY', 'LIMIT',
 'B', 'MEDIUM'),

('DBMS',
 'What is a FOREIGN KEY?',
 'A key stored in another database',
 'Primary key of same table',
 'References primary key of another table',
 'An encrypted key',
 'C', 'MEDIUM'),

('DBMS',
 'Which SQL function counts rows?',
 'SUM()', 'AVG()', 'COUNT()', 'MAX()',
 'C', 'EASY');