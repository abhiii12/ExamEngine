USE examengine;

DELIMITER $$

-- ─────────────────────────────────────────
-- PROCEDURE: calculate_score
--
-- Called AFTER student submits exam.
-- Does two things inside DB in one call:
--
-- Step 1: Updates is_correct for every answer
--         by comparing chosen_option with
--         correct_option from questions table
--
-- Step 2: Counts correct answers → updates
--         score in attempts table
--
-- Why do this in DB instead of Java?
-- Score calculation is data logic, not app logic.
-- Keeping it in DB means:
-- - Any app (mobile, web, CLI) gets same result
-- - No round-trip: fetch answers → calculate → update
-- - One stored procedure call does everything
-- ─────────────────────────────────────────
DROP PROCEDURE IF EXISTS calculate_score $$

CREATE PROCEDURE calculate_score(
    IN p_attempt_id INT
)
BEGIN
    -- Step 1: Mark each answer as correct or wrong
    -- JOIN answers with questions to compare options
    UPDATE answers a
    JOIN questions q ON a.question_id = q.id
    SET a.is_correct = (
        a.chosen_option = q.correct_option
    )
    WHERE a.attempt_id = p_attempt_id;

    -- Step 2: Count correct answers → store as score
    UPDATE attempts
    SET
        score    = (
            SELECT COUNT(*)
            FROM answers
            WHERE attempt_id = p_attempt_id
              AND is_correct  = TRUE
        ),
        end_time = NOW(),
        status   = 'COMPLETED'
    WHERE id = p_attempt_id;

END $$

DELIMITER ;