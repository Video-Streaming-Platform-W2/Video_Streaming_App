-- Read-only verification for the FrameHouse Aiven migration.
-- Run after selecting the migrated database:
--   USE video_streaming_db;

SELECT DATABASE() AS current_database, VERSION() AS mysql_version;

SELECT COUNT(*) AS table_count
FROM information_schema.tables
WHERE table_schema = DATABASE()
  AND table_type = 'BASE TABLE';

SELECT 'users' AS table_name, COUNT(*) AS row_count FROM users
UNION ALL SELECT 'user_profiles', COUNT(*) FROM user_profiles
UNION ALL SELECT 'categories', COUNT(*) FROM categories
UNION ALL SELECT 'videos', COUNT(*) FROM videos
UNION ALL SELECT 'video_categories', COUNT(*) FROM video_categories
UNION ALL SELECT 'series_seasons', COUNT(*) FROM series_seasons
UNION ALL SELECT 'episodes', COUNT(*) FROM episodes
UNION ALL SELECT 'subscription_plans', COUNT(*) FROM subscription_plans
UNION ALL SELECT 'subscriptions', COUNT(*) FROM subscriptions
UNION ALL SELECT 'subscription_plan_video_levels', COUNT(*) FROM subscription_plan_video_levels
UNION ALL SELECT 'payments', COUNT(*) FROM payments
UNION ALL SELECT 'watchlists', COUNT(*) FROM watchlists
UNION ALL SELECT 'watch_history', COUNT(*) FROM watch_history
UNION ALL SELECT 'video_likes', COUNT(*) FROM video_likes
UNION ALL SELECT 'reviews', COUNT(*) FROM reviews
UNION ALL SELECT 'search_history', COUNT(*) FROM search_history
UNION ALL SELECT 'streaming_sessions', COUNT(*) FROM streaming_sessions
UNION ALL SELECT 'video_shares', COUNT(*) FROM video_shares
UNION ALL SELECT 'notifications', COUNT(*) FROM notifications
ORDER BY table_name;

SELECT table_name, constraint_name, column_name,
       referenced_table_name, referenced_column_name
FROM information_schema.key_column_usage
WHERE table_schema = DATABASE()
  AND referenced_table_name IS NOT NULL
ORDER BY table_name, constraint_name, ordinal_position;

SELECT table_name, index_name, non_unique,
       GROUP_CONCAT(column_name ORDER BY seq_in_index) AS indexed_columns
FROM information_schema.statistics
WHERE table_schema = DATABASE()
GROUP BY table_name, index_name, non_unique
ORDER BY table_name, index_name;

SELECT table_name, auto_increment
FROM information_schema.tables
WHERE table_schema = DATABASE()
  AND auto_increment IS NOT NULL
ORDER BY table_name;

CHECK TABLE users, user_profiles, categories, videos, video_categories,
    series_seasons, episodes, subscription_plans, subscriptions,
    subscription_plan_video_levels, payments, watchlists, watch_history,
    video_likes, reviews, search_history, streaming_sessions, video_shares,
    notifications;
