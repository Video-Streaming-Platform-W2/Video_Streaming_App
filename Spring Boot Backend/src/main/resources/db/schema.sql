CREATE DATABASE IF NOT EXISTS video_streaming_db;

USE video_streaming_db;

CREATE TABLE users (
    user_id INT PRIMARY KEY AUTO_INCREMENT,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    mobile VARCHAR(15) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'USER') NOT NULL DEFAULT 'USER',
    status ENUM('ACTIVE', 'BLOCKED', 'DELETED') NOT NULL DEFAULT 'ACTIVE',
    verified_status ENUM('PENDING', 'VERIFIED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE user_profiles (
    profile_id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    display_name VARCHAR(80) NOT NULL,
    avatar_name VARCHAR(255),
    age_rating_preference ENUM('KIDS', 'TEEN', 'ADULT', 'ALL') NOT NULL DEFAULT 'ALL',
    language_preference VARCHAR(50),
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_profiles_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE categories (
    category_id INT PRIMARY KEY AUTO_INCREMENT,
    category_name VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(255),
    status ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE videos (
    video_id INT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    content_type ENUM('MOVIE', 'WEB_SERIES', 'DOCUMENTARY', 'TRAILER') NOT NULL,
    release_year INT,
    duration_minutes INT,
    language VARCHAR(50),
    age_rating ENUM('KIDS', 'TEEN', 'ADULT', 'ALL') NOT NULL DEFAULT 'ALL',
    access_level ENUM('FREE', 'ELITE', 'PREMIUM') NOT NULL DEFAULT 'FREE',
    thumbnail_name VARCHAR(255),
    banner_name VARCHAR(255),
    video_url VARCHAR(500) NOT NULL,
    trailer_url VARCHAR(500),
    status ENUM('DRAFT', 'PUBLISHED', 'REMOVED') NOT NULL DEFAULT 'DRAFT',
    uploaded_by INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_videos_uploaded_by FOREIGN KEY (uploaded_by) REFERENCES users(user_id) ON DELETE SET NULL
);

CREATE TABLE video_categories (
    video_category_id INT PRIMARY KEY AUTO_INCREMENT,
    video_id INT NOT NULL,
    category_id INT NOT NULL,
    CONSTRAINT uq_video_category UNIQUE (video_id, category_id),
    CONSTRAINT fk_video_categories_video FOREIGN KEY (video_id) REFERENCES videos(video_id) ON DELETE CASCADE,
    CONSTRAINT fk_video_categories_category FOREIGN KEY (category_id) REFERENCES categories(category_id) ON DELETE CASCADE
);

CREATE TABLE series_seasons (
    season_id INT PRIMARY KEY AUTO_INCREMENT,
    video_id INT NOT NULL,
    season_number INT NOT NULL,
    title VARCHAR(150),
    description TEXT,
    release_year INT,
    status ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_series_season UNIQUE (video_id, season_number),
    CONSTRAINT fk_seasons_video FOREIGN KEY (video_id) REFERENCES videos(video_id) ON DELETE CASCADE
);

CREATE TABLE episodes (
    episode_id INT PRIMARY KEY AUTO_INCREMENT,
    season_id INT NOT NULL,
    episode_number INT NOT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    duration_minutes INT NOT NULL,
    thumbnail_name VARCHAR(255),
    video_url VARCHAR(500) NOT NULL,
    release_date DATE,
    status ENUM('DRAFT', 'PUBLISHED', 'REMOVED') NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_season_episode UNIQUE (season_id, episode_number),
    CONSTRAINT fk_episodes_season FOREIGN KEY (season_id) REFERENCES series_seasons(season_id) ON DELETE CASCADE
);

CREATE TABLE subscription_plans (
    plan_id INT PRIMARY KEY AUTO_INCREMENT,
    plan_name VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(255),
    price DECIMAL(10,2) NOT NULL,
    duration_days INT NOT NULL,
    max_screens INT NOT NULL DEFAULT 1,
    video_quality ENUM('SD', 'HD', 'FULL_HD', 'UHD') NOT NULL DEFAULT 'HD',
    status ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE subscriptions (
    subscription_id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    plan_id INT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    subscription_status ENUM('ACTIVE', 'EXPIRED', 'CANCELLED', 'PENDING') NOT NULL DEFAULT 'PENDING',
    auto_renew BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_subscriptions_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_subscriptions_plan FOREIGN KEY (plan_id) REFERENCES subscription_plans(plan_id)
);

CREATE TABLE subscription_plan_video_levels (
    plan_id INT NOT NULL,
    access_level ENUM('FREE', 'ELITE', 'PREMIUM') NOT NULL,
    PRIMARY KEY (plan_id, access_level),
    CONSTRAINT fk_plan_video_levels_plan FOREIGN KEY (plan_id)
        REFERENCES subscription_plans(plan_id) ON DELETE CASCADE
);

CREATE TABLE payments (
    payment_id INT PRIMARY KEY AUTO_INCREMENT,
    subscription_id INT,
    user_id INT NOT NULL,
    plan_id INT NOT NULL,
    auto_renew BOOLEAN NOT NULL DEFAULT FALSE,
    amount DECIMAL(10,2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    payment_method ENUM('UPI', 'CARD', 'NET_BANKING', 'WALLET', 'CASH', 'RAZORPAY') NOT NULL,
    payment_status ENUM('PENDING', 'SUCCESS', 'FAILED', 'REFUNDED') NOT NULL DEFAULT 'PENDING',
    transaction_id VARCHAR(120) UNIQUE,
    receipt VARCHAR(40) NOT NULL UNIQUE,
    razorpay_order_id VARCHAR(120) UNIQUE,
    razorpay_payment_id VARCHAR(120) UNIQUE,
    razorpay_signature VARCHAR(512),
    failure_code VARCHAR(120),
    failure_description VARCHAR(1000),
    verified_at DATETIME,
    webhook_processed BOOLEAN NOT NULL DEFAULT FALSE,
    payment_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_payments_subscription FOREIGN KEY (subscription_id) REFERENCES subscriptions(subscription_id) ON DELETE CASCADE,
    CONSTRAINT fk_payments_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_payments_plan FOREIGN KEY (plan_id) REFERENCES subscription_plans(plan_id)
);

CREATE TABLE watchlists (
    watchlist_id INT PRIMARY KEY AUTO_INCREMENT,
    profile_id INT NOT NULL,
    video_id INT NOT NULL,
    added_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_profile_watchlist UNIQUE (profile_id, video_id),
    CONSTRAINT fk_watchlists_profile FOREIGN KEY (profile_id) REFERENCES user_profiles(profile_id) ON DELETE CASCADE,
    CONSTRAINT fk_watchlists_video FOREIGN KEY (video_id) REFERENCES videos(video_id) ON DELETE CASCADE
);

CREATE TABLE watch_history (
    history_id INT PRIMARY KEY AUTO_INCREMENT,
    profile_id INT NOT NULL,
    video_id INT NOT NULL,
    episode_id INT,
    watched_seconds INT NOT NULL DEFAULT 0,
    total_seconds INT NOT NULL DEFAULT 0,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    last_watched_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_profile_video_episode UNIQUE (profile_id, video_id, episode_id),
    CONSTRAINT fk_history_profile FOREIGN KEY (profile_id) REFERENCES user_profiles(profile_id) ON DELETE CASCADE,
    CONSTRAINT fk_history_video FOREIGN KEY (video_id) REFERENCES videos(video_id) ON DELETE CASCADE,
    CONSTRAINT fk_history_episode FOREIGN KEY (episode_id) REFERENCES episodes(episode_id) ON DELETE CASCADE
);

CREATE TABLE video_likes (
    like_id INT PRIMARY KEY AUTO_INCREMENT,
    profile_id INT NOT NULL,
    video_id INT NOT NULL,
    liked BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_profile_video_like UNIQUE (profile_id, video_id),
    CONSTRAINT fk_likes_profile FOREIGN KEY (profile_id) REFERENCES user_profiles(profile_id) ON DELETE CASCADE,
    CONSTRAINT fk_likes_video FOREIGN KEY (video_id) REFERENCES videos(video_id) ON DELETE CASCADE
);

CREATE TABLE reviews (
    review_id INT PRIMARY KEY AUTO_INCREMENT,
    profile_id INT NOT NULL,
    video_id INT NOT NULL,
    rating INT NOT NULL,
    comment VARCHAR(500),
    status ENUM('VISIBLE', 'HIDDEN') NOT NULL DEFAULT 'VISIBLE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_profile_video_review UNIQUE (profile_id, video_id),
    CONSTRAINT chk_review_rating CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT fk_reviews_profile FOREIGN KEY (profile_id) REFERENCES user_profiles(profile_id) ON DELETE CASCADE,
    CONSTRAINT fk_reviews_video FOREIGN KEY (video_id) REFERENCES videos(video_id) ON DELETE CASCADE
);

CREATE TABLE search_history (
    search_id INT PRIMARY KEY AUTO_INCREMENT,
    profile_id INT NOT NULL,
    search_text VARCHAR(150) NOT NULL,
    searched_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_search_history_profile FOREIGN KEY (profile_id) REFERENCES user_profiles(profile_id) ON DELETE CASCADE
);

CREATE TABLE streaming_sessions (
    session_id INT PRIMARY KEY AUTO_INCREMENT,
    profile_id INT NOT NULL,
    subscription_id INT,
    video_id INT NOT NULL,
    episode_id INT,
    device_name VARCHAR(100),
    device_id VARCHAR(100) NOT NULL,
    ip_address VARCHAR(45),
    started_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMP NULL,
    last_activity_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    session_status ENUM('ACTIVE', 'ENDED', 'EXPIRED', 'FAILED') NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT fk_sessions_profile FOREIGN KEY (profile_id) REFERENCES user_profiles(profile_id) ON DELETE CASCADE,
    CONSTRAINT fk_sessions_subscription FOREIGN KEY (subscription_id) REFERENCES subscriptions(subscription_id) ON DELETE SET NULL,
    CONSTRAINT fk_sessions_video FOREIGN KEY (video_id) REFERENCES videos(video_id) ON DELETE CASCADE,
    CONSTRAINT fk_sessions_episode FOREIGN KEY (episode_id) REFERENCES episodes(episode_id) ON DELETE SET NULL
);

CREATE TABLE video_shares (
    share_id INT PRIMARY KEY AUTO_INCREMENT,
    profile_id INT NOT NULL,
    video_id INT NOT NULL,
    platform VARCHAR(50) NOT NULL,
    share_url VARCHAR(500) NOT NULL,
    shared_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_shares_profile FOREIGN KEY (profile_id) REFERENCES user_profiles(profile_id) ON DELETE CASCADE,
    CONSTRAINT fk_shares_video FOREIGN KEY (video_id) REFERENCES videos(video_id) ON DELETE CASCADE
);

CREATE TABLE notifications (
    notification_id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    message VARCHAR(255) NOT NULL,
    notification_type ENUM('SUBSCRIPTION', 'PAYMENT', 'CONTENT', 'ACCOUNT', 'SYSTEM') NOT NULL DEFAULT 'SYSTEM',
    status ENUM('UNREAD', 'READ') NOT NULL DEFAULT 'UNREAD',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_videos_title ON videos(title);
CREATE INDEX idx_videos_status ON videos(status);
CREATE INDEX idx_watch_history_profile ON watch_history(profile_id);
CREATE INDEX idx_watch_history_last_watched ON watch_history(last_watched_at);
CREATE INDEX idx_search_history_profile ON search_history(profile_id);
CREATE INDEX idx_streaming_sessions_status ON streaming_sessions(session_status);
CREATE INDEX idx_streaming_subscription_device ON streaming_sessions(subscription_id, device_id, session_status);
CREATE INDEX idx_streaming_last_activity ON streaming_sessions(last_activity_at);
CREATE INDEX idx_video_shares_video ON video_shares(video_id);

INSERT IGNORE INTO categories (category_name, description) VALUES
('Action', 'Action movies and series'),
('Drama', 'Drama movies and series'),
('Comedy', 'Comedy shows and movies'),
('Thriller', 'Suspense and thriller content'),
('Documentary', 'Educational and documentary videos');

INSERT IGNORE INTO subscription_plans (plan_name, description, price, duration_days, max_screens, video_quality) VALUES
('Monthly Basic', 'Monthly plan with one screen and HD quality', 199.00, 30, 1, 'HD'),
('Monthly Premium', 'Monthly plan with four screens and Full HD quality', 499.00, 30, 4, 'FULL_HD'),
('Yearly Premium', 'Yearly plan with four screens and UHD quality', 4999.00, 365, 4, 'UHD');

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
