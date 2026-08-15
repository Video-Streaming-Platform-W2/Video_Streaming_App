USE video_streaming_db;

-- Replace missing or legacy episode image names with the parent series thumbnail.
-- Valid uploaded image URLs are preserved.
UPDATE episodes AS episode
JOIN series_seasons AS season ON season.season_id = episode.season_id
JOIN videos AS video ON video.video_id = season.video_id
SET episode.thumbnail_name = video.thumbnail_name
WHERE episode.thumbnail_name IS NULL
   OR episode.thumbnail_name = ''
   OR episode.thumbnail_name NOT LIKE '/api/user/media/images/%';

-- Audit the media references after the repair.
SELECT video_id, title, video_url, thumbnail_name, banner_name
FROM videos
ORDER BY video_id;

SELECT episode_id, title, video_url, thumbnail_name
FROM episodes
ORDER BY episode_id;
