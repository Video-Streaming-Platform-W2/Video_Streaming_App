# Video Streaming App Backend

Spring Boot backend for a Netflix-style video streaming application with JWT authentication,
admin-only content management, subscription-based playback, profiles with secure photo upload, watchlists, watch history,
likes, reviews, shares, notifications, payments, and streaming-session limits.

## Requirements

- Java 17
- Maven 3.9+
- MySQL 8+
- Postman

## Run

1. Start MySQL.
2. Set `DB_PASSWORD`, `JWT_SECRET`, and `ADMIN_PASSWORD` in your shell. Set
   `DB_USERNAME` and `ADMIN_EMAIL` when their defaults are not appropriate.
3. Run:

```powershell
mvn spring-boot:run
```

The application creates `video_streaming_db`, creates all required tables, and seeds categories,
subscription plans, and the default administrator.

The administrator email defaults to `admin@gmail.com`, but its password has no
committed default. `ADMIN_PASSWORD` and `JWT_SECRET` are required runtime secrets.

## Security Model

- `/api/auth/**`: registration and login only.
- `/api/admin/**`: JWT with `ADMIN` role; uploads and all content management live here.
- `/api/content/**`: authenticated catalogue browsing.
- `/api/user/**`: authenticated user operations.
- `/api/user/media/**`: authenticated playback with an active subscription.

Uploaded videos are stored in `uploads/videos`. Thumbnails and banners are stored in
`uploads/thumbnails` and `uploads/banners`. Profile photos are stored separately in
`uploads/profile-photos`; only the profile owner can upload or read them. Profile photos accept
JPG, PNG, or WEBP files up to 5 MB.

The deployment package keeps existing demonstration assets in `demo-media`; the Docker image
copies them to `/app/uploads`. Local runtime uploads remain ignored by Git. For a different
working directory or production deployment, configure absolute paths with
`UPLOAD_DIR`, `THUMBNAIL_DIR`, `BANNER_DIR`, and `PROFILE_PHOTO_DIR`.

Profile-sensitive catalogue and protected-media requests require `X-Profile-Id`. The backend
verifies that the profile belongs to the JWT user and filters or denies content using the
profile's `ageRatingPreference`. Admin endpoints remain profile-independent.

## Postman

Import `postman/VideoStreamingApp.postman_collection.json`.

See `postman/AGE_RATING_TEST_GUIDE.md` for the KIDS, TEEN, ADULT, and ALL access matrix test.

Run requests in this order:

1. `Authentication / Register User`
2. `Authentication / Admin Login`
3. `Content / List Plans`
4. `Admin / Upload Media File`
5. `Admin / Create Video`
6. `User / List Profiles`
7. `User / Upload Profile Photo`
8. `User / Subscribe`
9. The remaining watchlist, playback, like, review, and share requests

Login requests automatically save `userToken` and `adminToken`. List/create requests also save
IDs such as `profileId`, `planId`, `videoId`, `seasonId`, `sessionId`, and `notificationId`.
