-- Reuse exam_attempts for the daily XP reward instead of creating a second reward table.
ALTER TABLE learning.exam_attempts
    ADD COLUMN IF NOT EXISTS reward_date DATE;

CREATE UNIQUE INDEX IF NOT EXISTS uk_exam_attempt_daily_reward
    ON learning.exam_attempts(user_id, exam_id, reward_date)
    WHERE reward_date IS NOT NULL AND xp_earned > 0;
