# Profile Age-Rating Postman Test

Import `VideoStreamingApp.postman_collection.json`, run `User Login`, and keep the generated
`userToken`. Run `Admin Login` before creating the test videos.

## 1. Create four profiles

Call `POST {{baseUrl}}/api/user/profiles` four times with the user bearer token:

```json
{
  "displayName": "Kids Test",
  "ageRatingPreference": "KIDS",
  "languagePreference": "English",
  "defaultProfile": false
}
```

Repeat with `TEEN`, `ADULT`, and `ALL`. Record each returned `profileId`.

## 2. Create four published videos

Use the existing admin upload/create requests. Create one `PUBLISHED` video for each
`ageRating`: `KIDS`, `TEEN`, `ADULT`, and `ALL`. Assign all four to the same test category.
Record the ADULT video's `videoId` and media filename.

## 3. Test the catalogue matrix

Set the collection variable `profileId` to each profile and run `List Published Videos`.
The request already sends:

```text
Authorization: Bearer {{userToken}}
X-Profile-Id: {{profileId}}
```

Expected visible test videos:

| Profile | Visible ratings |
| --- | --- |
| KIDS | KIDS, ALL |
| TEEN | KIDS, TEEN, ALL |
| ADULT | KIDS, TEEN, ADULT, ALL |
| ALL | KIDS, TEEN, ADULT, ALL |

Repeat with `Search Videos`, `Movies`, `Web Series`, and `Videos By Category`. Each list must
follow the same matrix. The category itself remains visible; only its videos are filtered.

## 4. Test direct denial

Set `profileId` to the KIDS profile and `videoId` to the ADULT video. Run `Video Details`.
Expected status and body:

```text
HTTP 403
```

```json
{
  "success": false,
  "message": "This content is not available for the selected profile",
  "data": null
}
```

Run the video categories, reviews, and seasons requests with the same IDs. They must also
return `403` before exposing metadata.

## 5. Test protected media

First activate a subscription for the user. Then send:

```http
GET {{baseUrl}}/api/user/media/<adult-file-name>
Authorization: Bearer {{userToken}}
X-Profile-Id: <kids-profile-id>
```

Expected: `HTTP 403` with the same restriction message. Change the header to the ADULT or ALL
profile ID and the media request should be allowed when the subscription is active.

Finally, try another user's profile ID. The backend must return `403` with
`Profile does not belong to the logged in user`.
