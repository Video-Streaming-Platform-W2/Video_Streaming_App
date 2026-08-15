USE video_streaming_db;

-- Short filenames avoid Windows MAX_PATH extraction failures when the project
-- is unpacked inside a deeply nested folder. Each update is idempotent and
-- only replaces the known media reference shipped with this project.
UPDATE videos
SET video_url = '/api/user/media/video-1-cars.mp4'
WHERE video_id = 1
  AND video_url IN (
      '/api/user/media/889363f4-82f8-4f9f-ae88-f345374c8427_vidssave.com_Mack_Falls_Asleep____Pixar_Cars____disneyjr_480P.mp4',
      '/api/user/media/video-1-cars.mp4'
  );

UPDATE videos
SET video_url = '/api/user/media/video-2-suits.mp4'
WHERE video_id = 2
  AND video_url IN (
      '/api/user/media/c9264b04-8d4a-46ab-b770-79832fc1156a_vidssave.com_Introducing_Donna_s_Replacement__The_Amazing_And_Experienced_Gretchen____Suits_720P.mp4',
      '/api/user/media/video-2-suits.mp4'
  );

UPDATE videos
SET video_url = '/api/user/media/video-3-john-wick.mp4'
WHERE video_id = 3
  AND video_url IN (
      '/api/user/media/cc53fa77-8595-4980-866e-9b348e14c9ed_John_Wick__Chapter_5___The_Last_Name___Keanu_Reeves__Denzel_Washington__John_Cena___Concept_Trailer.mp4',
      '/api/user/media/video-3-john-wick.mp4'
  );

UPDATE videos
SET video_url = '/api/user/media/video-4-breaking-bad.mp4'
WHERE video_id = 4
  AND video_url IN (
      '/api/user/media/9e213c61-27cd-4f59-b6ef-ff98f5f02cdb__I_Am_the_Danger____Cornered___Breaking_Bad.mp4',
      '/api/user/media/video-4-breaking-bad.mp4'
  );

UPDATE videos
SET video_url = '/api/user/media/video-5-savarkar.mp4'
WHERE video_id = 5
  AND video_url IN (
      '/api/user/media/12d872b1-62f2-4865-b6ae-1b2ab2569e21_Swatantrya_Veer_Savarkar___Date_Announcement___22_March___Randeep_Hooda___Ankita_L___Amit_S.mp4',
      '/api/user/media/video-5-savarkar.mp4'
  );

UPDATE videos
SET video_url = '/api/user/media/video-6-demo.mp4'
WHERE video_id = 6
  AND video_url IN (
      '/api/user/media/29ec6572-0d00-4ef9-a2e9-672c25b4381f_Jagga_Jiteya_-_Full_Video___URI___Vicky_Kaushal___Yami_Gautam___Daler_Mehndi__Dee_MC___Shashwat_S.mp4',
      '/api/user/media/video-6-demo.mp4'
  );

UPDATE episodes
SET video_url = '/api/user/media/episode-1-suits-pilot.mp4'
WHERE episode_id = 1
  AND video_url IN (
      '/api/user/media/513bab7d-9064-4c44-8d8b-b356dfa57357_vidssave.com_Introducing_Donna_s_Replacement__The_Amazing_And_Experienced_Gretchen____Suits_720P.mp4',
      '/api/user/media/episode-1-suits-pilot.mp4'
  );

UPDATE episodes
SET video_url = '/api/user/media/episode-2-breaking-bad.mp4'
WHERE episode_id = 2
  AND video_url IN (
      '/api/user/media/4656c390-6b05-4905-9257-fa978273e9a7__I_Am_the_Danger____Cornered___Breaking_Bad.mp4',
      '/api/user/media/episode-2-breaking-bad.mp4'
  );

SELECT video_id, title, video_url
FROM videos
ORDER BY video_id;

SELECT episode_id, title, video_url
FROM episodes
ORDER BY episode_id;
