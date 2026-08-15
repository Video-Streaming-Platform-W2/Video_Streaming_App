-- Run once against an existing database before starting this application version.
-- Existing videos and non-seeded plans receive FREE access. The two inspected
-- seeded Premium plans retain their previous all-content behavior.

ALTER TABLE videos
    ADD COLUMN access_level ENUM('FREE', 'ELITE', 'PREMIUM') NULL DEFAULT 'FREE'
        AFTER age_rating;
UPDATE videos SET access_level = 'FREE' WHERE access_level IS NULL;
ALTER TABLE videos
    MODIFY COLUMN access_level ENUM('FREE', 'ELITE', 'PREMIUM') NOT NULL DEFAULT 'FREE';

CREATE TABLE subscription_plan_video_levels (
    plan_id INT NOT NULL,
    access_level ENUM('FREE', 'ELITE', 'PREMIUM') NOT NULL,
    PRIMARY KEY (plan_id, access_level),
    CONSTRAINT fk_plan_video_levels_plan FOREIGN KEY (plan_id)
        REFERENCES subscription_plans(plan_id) ON DELETE CASCADE
);

INSERT IGNORE INTO subscription_plan_video_levels (plan_id, access_level)
SELECT plan_id, 'FREE' FROM subscription_plans;

INSERT IGNORE INTO subscription_plan_video_levels (plan_id, access_level)
SELECT plan_id, level.access_level
FROM subscription_plans
JOIN (
    SELECT 'ELITE' AS access_level
    UNION ALL SELECT 'PREMIUM'
) level
WHERE plan_name IN ('Monthly Premium', 'Yearly Premium');

ALTER TABLE streaming_sessions
    ADD COLUMN subscription_id INT NULL AFTER profile_id,
    ADD COLUMN device_id VARCHAR(100) NULL AFTER device_name,
    ADD COLUMN last_activity_at TIMESTAMP NULL AFTER ended_at;

UPDATE streaming_sessions
SET device_id = CONCAT('legacy-', session_id),
    last_activity_at = COALESCE(ended_at, started_at, CURRENT_TIMESTAMP)
WHERE device_id IS NULL OR last_activity_at IS NULL;

ALTER TABLE streaming_sessions
    MODIFY COLUMN device_id VARCHAR(100) NOT NULL,
    MODIFY COLUMN last_activity_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    MODIFY COLUMN session_status ENUM('ACTIVE', 'ENDED', 'EXPIRED', 'FAILED')
        NOT NULL DEFAULT 'ACTIVE',
    ADD CONSTRAINT fk_sessions_subscription FOREIGN KEY (subscription_id)
        REFERENCES subscriptions(subscription_id) ON DELETE SET NULL;

UPDATE streaming_sessions
SET session_status = 'EXPIRED', ended_at = CURRENT_TIMESTAMP
WHERE session_status = 'ACTIVE';

CREATE INDEX idx_streaming_subscription_device
    ON streaming_sessions(subscription_id, device_id, session_status);
CREATE INDEX idx_streaming_last_activity ON streaming_sessions(last_activity_at);
