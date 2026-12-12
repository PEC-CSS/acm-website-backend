# ACM API

## Glossary

### Conventions

+ **Client** - Client application.
+ **Status** - HTTP status code of response.
+ All the possible responses are listed under ‘Responses’ for each method. Only one of them is issued per request
  server.
+ All responses are in JSON format.
+ All request parameters are mandatory unless explicitly marked as `[optional]`
+ The type of values accepted for a request parameter are shown the values column like this `[10|<any number>]` .The |
  symbol means OR. If the parameter is `[optional]`, the default value is shown in blue bold text, as 10 is written
  in `[10|<any number>]`.

### Status Codes

All status codes are standard HTTP status codes. The below ones are used in this API.

+ 2XX - Success of some kind
+ 4XX - Error occurred in client’s part
+ 5XX - Error occurred in server’s part

| Status Code | Description           |
|-------------|-----------------------|
| 200         | OK                    |
| 201         | Created               |
| 202         | Accepted (queued)     |
| 400         | Bad request           |
| 401         | Authentication Failed |
| 403         | Forbidden             |
| 404         | Not found             |
| 405         | Not allowed           |
| 409         | Conflict              |
| 412         | Precondition Failed   |
| 413         | Request too large     |
| 500         | Internal Server error |
| 501         | Not Implemented       |
| 503         | Service Unavailable   |

## Authentication

### Login

Authenticate the user with the system and obtain the auth_token

#### Request

| Method | URL             |
|--------|-----------------|
| POST   | `/user/login` |

| Type | Params     | Values |
|------|------------|--------|
| Body | `email`    | string |
| Body | `password` | string |

#### Response

| Status | Response                                          |
|--------|---------------------------------------------------|
| 200    | `{"jwtToken": <auth_key>, "user": <user object>}` |
| 400    | Bad request                                       |
| 401    | Incorect email or password                        |
| 404    | User with provided email not found                |
| 500    | Internal Server Error                             |

> auth_key (string) - all further API calls must have this key in header

### Register

Register new users to the platform

#### Request

| Method | URL       |
|--------|-----------|
| POST   | `/user` |

| Type | Params     | Values  |
|------|------------|---------|
| Body | `email`    | string  |
| Body | `password` | string  |
| Body | `name`     | string  |
| Body | `branch`   | string  |
| Body | `sid`      | integer |

#### Response

| Status | Response               |
|--------|------------------------|
| 200    | `<verification_token>` |
| 400    | Bad request            |
| 500    | Internal Server Error  |

> verification_token (string) - Token to verify email (will be sent via email by frontend SMTP)

### Verify

#### Request

| Method | URL             |
|--------|-----------------|
| POST   | `/user/login` |

| Type | Params     | Values |
|------|------------|--------|
| Body | `email`    | string |
| Body | `password` | string |

#### Response

| Status | Response                   |
|--------|----------------------------|
| 200    | `Verification Successful!` |
| 404    | Token not found            |
| 500    | Internal Server Error      |

## User

### Get User Info

### Get user by id

### Update user

### Get rank by score

### Get leaderboard

### Get leaderboard by batch

## Events

"Public" means no token is needed. "Member+" is any logged-in user; "EB+" is ExecutiveBody, Core or Admin; "Core+" is Core or Admin.

### Event object

Returned by every `/events` read, create and update endpoint.

```json
{
  "id": 1,
  "title": "Hackathon",
  "branch": "DEVELOPMENT",
  "startDate": "2030-01-01T10:00:00",
  "endDate": "2030-01-02T10:00:00",
  "description": null,
  "relatedLink": "",
  "venue": "L-26",
  "ended": false,
  "status": "UPCOMING",
  "participantCount": 40,
  "attendanceSheetLink": null,
  "coverImageUrl": "https://res.cloudinary.com/...",
  "images": [{"id": 1, "imageUrl": "https://res.cloudinary.com/...", "isCover": true, "displayOrder": 0}],
  "resources": [{"id": 1, "title": "Slides", "url": "https://example.com", "type": "SLIDE"}],
  "subgroups": [{"id": 2, "name": "DEV", "description": null, "logoUrl": null}],
  "organizers": [{"id": 3, "name": "Name", "dp": null}],
  "presenters": []
}
```

- `status` is one of `UPCOMING`, `ONGOING`, `COMPLETED`, `CANCELLED`. `UPCOMING`/`ONGOING` follow `startDate` unless the event was manually set to `ONGOING`.
- `attendanceSheetLink` is `null` for anyone below EB.

### Create Event

| Method | URL | Auth |
| :--- | :--- | :--- |
| POST | `/events` | EB+ |

```json
{
  "title": "Hackathon",
  "branch": "DEVELOPMENT",
  "startDate": "2030-01-01T10:00:00",
  "endDate": "2030-01-02T10:00:00",
  "description": "Optional",
  "relatedLink": "https://example.com",
  "venue": "L-26",
  "status": "UPCOMING",
  "participantCount": 40,
  "attendanceSheetLink": "https://example.com/sheet",
  "organizerIds": [3],
  "presenterIds": [4],
  "subgroupIds": [2]
}
```

Only `title` is mandatory. `status` cannot be `COMPLETED`; use End Event. Returns `201` with the event, or `400` for invalid values or unknown ids.

### Update Event

| Method | URL | Auth |
| :--- | :--- | :--- |
| PUT | `/events/{eventId}` | EB+ |

Same body as Create Event. `title`, `branch`, `startDate`, `endDate`, `description`, `relatedLink` and `venue` are replaced. `status`, `participantCount`, `attendanceSheetLink` and the id lists are left unchanged when omitted; send `[]` to clear a list, or `""` to clear the link. `ended` cannot be set here.

### Delete Event

| Method | URL | Auth |
| :--- | :--- | :--- |
| DELETE | `/events/{eventId}` | Core+ |

Also removes the event's images, resources, review and comments. Returns `400` if the event cannot be deleted, for example when XP has already been awarded for it.

### End Event

| Method | URL | Auth |
| :--- | :--- | :--- |
| POST | `/events/{eventId}/end`, `/events/{eventId}/end/sid` | Core+ |

Awards XP and sets `status` to `COMPLETED`. Cancelled events cannot be ended.

### Get all events

| Method | URL | Auth |
| :--- | :--- | :--- |
| GET | `/events?eventsFrom=&eventsTill=&subgroupId=&offset=&pageSize=` | Public |

All parameters are optional.

### Get ongoing events

| Method | URL | Auth |
| :--- | :--- | :--- |
| GET | `/events/ongoing?offset=&pageSize=` | Public |

Events that have not ended and are not cancelled.

### Get single event

| Method | URL | Auth |
| :--- | :--- | :--- |
| GET | `/events/{eventId}` | Public |

### Get events by branch

| Method | URL | Auth |
| :--- | :--- | :--- |
| GET | `/events/branches/{branch}?offset=&pageSize=` | Public |

### Get Event by role

| Method | URL | Auth |
| :--- | :--- | :--- |
| GET | `/events/{eventId}/user?role=&offset=&pageSize=` | Member+ |

### Get next event

| Method | URL | Auth |
| :--- | :--- | :--- |
| GET | `/events/next?date=YYYY-MM-DD` | Public |

### Search events by title

| Method | URL | Auth |
| :--- | :--- | :--- |
| GET | `/events/search/pattern?query=` | Member+ |

## Subgroups

| Method | URL | Auth | Notes |
| :--- | :--- | :--- | :--- |
| GET | `/subgroups` | Member+ | Seeded with ML, DEV, CYBER, CP, ACM SOCIALS, WIT |
| POST | `/subgroups` | Core+ | Body `{"name", "description", "logoUrl"}`; only `name` is mandatory. `409` if the name exists |

## Event Images and Resources

Image uploads need the `CLOUDINARY_URL` environment variable.

| Method | URL | Auth | Notes |
| :--- | :--- | :--- | :--- |
| POST | `/events/{eventId}/images` | EB+ | `multipart/form-data`: `file` (JPEG, PNG, WEBP or GIF, max 10 MB), optional `isCover`, `displayOrder`. The first image becomes the cover. `413` too large, `502` upload failed, `503` not configured |
| DELETE | `/events/{eventId}/images/{imageId}` | EB+ | If the cover is deleted, the next image becomes the cover |
| PATCH | `/events/{eventId}/images/{imageId}/cover` | EB+ | Makes this image the cover |
| POST | `/events/{eventId}/resources` | EB+ | Body `{"title", "url", "type"}`; `type` is `LINK`, `DOC`, `SLIDE` or `OTHER` (default) |

## Post-Event Review

One per event.

| Method | URL | Auth | Notes |
| :--- | :--- | :--- | :--- |
| GET | `/events/{eventId}/review` | Member+ | `404` if there is none |
| POST | `/events/{eventId}/review` | Core+ | Body `{"wentWell", "problemsFaced", "improvements", "generalNotes"}`. `409` if one exists |
| PUT | `/events/{eventId}/review` | Core+ | Replaces all four fields |

## Event Comments

| Method | URL | Auth | Notes |
| :--- | :--- | :--- | :--- |
| GET | `/events/{eventId}/comments?offset=&pageSize=` | Member+ | Oldest first; `offset` is a page number |
| POST | `/events/{eventId}/comments` | Member+ | Body `{"content"}`, max 2000 characters |
| PUT | `/events/{eventId}/comments/{commentId}` | Author only | |
| DELETE | `/events/{eventId}/comments/{commentId}` | Author or EB+ | |

## Project Showcase

All endpoints need a logged-in Member+. Project, image, review and comment ids are UUIDs. Image uploads go through the `ImageStorage` interface (currently backed by Cloudinary, so they need the `CLOUDINARY_URL` environment variable).

### Projects

| Method | URL | Auth | Notes |
| :--- | :--- | :--- | :--- |
| GET | `/projects?query=&openToCollaboration=&techStack=&ownerId=&offset=&pageSize=` | Member+ | Newest first; `offset` is a page number. `query` searches title and description, ignoring case. `techStack` matches one technology, ignoring case |
| GET | `/projects/{projectId}` | Member+ | |
| POST | `/projects` | Member+ | Body `{"title", "description", "techStack": [], "repoUrl", "demoUrl", "openToCollaboration"}`; only `title` is mandatory. Links must be http(s), max 20 technologies |
| PUT | `/projects/{projectId}` | Owner only | Replaces all fields. An empty link clears it |
| DELETE | `/projects/{projectId}` | Owner or EB+ | Also removes its images, reviews, comments and upvotes |

A project looks like `{"id", "title", "description", "techStack", "repoUrl", "demoUrl", "openToCollaboration", "owner": {"id", "name", "dp"}, "coverImageUrl", "images": [], "upvoteCount", "upvotedByMe", "averageRating", "reviewCount", "createdAt", "updatedAt"}`. `averageRating` is `null` until the first review.

### Project Images

| Method | URL | Auth | Notes |
| :--- | :--- | :--- | :--- |
| POST | `/projects/{projectId}/images` | Owner only | `multipart/form-data`: `file` (JPEG, PNG, WEBP or GIF, max 10 MB), optional `isCover`, `displayOrder`. The first image becomes the cover. Max 10 images. `413` too large, `502` upload failed, `503` not configured |
| DELETE | `/projects/{projectId}/images/{imageId}` | Owner only | If the cover is deleted, the next image becomes the cover |
| PATCH | `/projects/{projectId}/images/{imageId}/cover` | Owner only | Makes this image the cover |

### Project Reviews

One review per user per project.

| Method | URL | Auth | Notes |
| :--- | :--- | :--- | :--- |
| GET | `/projects/{projectId}/reviews?offset=&pageSize=` | Member+ | Newest first |
| POST | `/projects/{projectId}/reviews` | Member+ | Body `{"rating", "feedback"}`; `rating` is 1 to 5, `feedback` is optional (max 2000 characters). `403` on your own project, `409` if you already reviewed it |
| PUT | `/projects/{projectId}/reviews/{reviewId}` | Author only | Replaces both fields |
| DELETE | `/projects/{projectId}/reviews/{reviewId}` | Author or EB+ | |

### Project Comments

| Method | URL | Auth | Notes |
| :--- | :--- | :--- | :--- |
| GET | `/projects/{projectId}/comments?offset=&pageSize=` | Member+ | Oldest first; `offset` is a page number |
| POST | `/projects/{projectId}/comments` | Member+ | Body `{"content"}`, max 2000 characters |
| PUT | `/projects/{projectId}/comments/{commentId}` | Author only | |
| DELETE | `/projects/{projectId}/comments/{commentId}` | Author or EB+ | |

### Project Upvotes

| Method | URL | Auth | Notes |
| :--- | :--- | :--- | :--- |
| POST | `/projects/{projectId}/upvote` | Member+ | Returns the updated project. `409` if already upvoted |
| DELETE | `/projects/{projectId}/upvote` | Member+ | Returns the updated project. `404` if you have not upvoted |

## Attendance

Backend system supporting automated rotating QR-based attendance tracking and manual administrative check-ins for PEC ACM events.

### Security & Token Architecture

- **Rotating Token Window**: Tokens rotate every 5 seconds using an HMAC-SHA256 signature generated from the session's secret key, session ID, and current 5-second epoch window.
- **Grace Period**: Server accepts tokens from the current window and configurable recent windows (default 5-second grace period) to tolerate scanning latency and network jitter.
- **Constant-Time Verification**: Signatures are compared using `MessageDigest.isEqual` to prevent timing attacks.
- **Anti-Replay & Concurrency**: Uniqueness is enforced at the database level across `(event_id, user_id)` preventing duplicate records even across simultaneous concurrent requests.
- **Authentication**: Attendance is tied to the caller's JWT authentication token; client cannot impersonate other users.
- **Verification Rule**: The participant's account must have `verified = true`. Unverified users are rejected with `403 Forbidden`.
- **SID Validation**: Student IDs for manual entry must be valid 8-digit numbers (`10000000`–`99999999`) matching PEC standard format.
- **Database Migration**: For environments running with `ddl-auto: validate` or `none`, execute `src/main/resources/attendance_schema.sql` to create `attendance_sessions` and `attendance_records` tables, unique constraints, and query indexes.

---

### Start Attendance Session

Starts a new attendance session for an event and generates a session secret. Any existing active session for the event is stopped.

#### Request

| Method | URL | Auth Role |
|--------|-----|-----------|
| POST | `/attendance/sessions/start` | EB, Core, Admin |

| Type | Params | Type | Description |
|------|--------|------|-------------|
| Body | `eventId` | integer | Mandatory. Event ID to start session for. |
| Body | `durationMinutes` | integer | Optional (default: 15). Session validity in minutes. |
| Body | `tokenExpirySeconds` | integer | Optional (default: 5). QR rotation frequency in seconds. |
| Body | `gracePeriodSeconds` | integer | Optional (default: 5). Verification grace window in seconds. |
| Body | `participantXp` | integer | Optional (default: 1). Custom XP awarded to participants. |

#### Response

| Status | Description |
|--------|-------------|
| 201 | Created. Returns `AttendanceSessionResponse`. |
| 400 | Bad request (missing eventId or event ended). |
| 401 | Unauthorized. |
| 403 | Forbidden (insufficient permissions). |
| 404 | Event not found. |

---

### Stop Attendance Session

Manually stops an ongoing attendance session.

#### Request

| Method | URL | Auth Role |
|--------|-----|-----------|
| POST | `/attendance/sessions/{sessionId}/stop` | EB, Core, Admin |

#### Response

| Status | Description |
|--------|-------------|
| 200 | OK. Returns updated `AttendanceSessionResponse` with `STOPPED` status. |
| 401 | Unauthorized. |
| 403 | Forbidden. |
| 404 | Session not found. |

---

### Get Session By ID

Fetches details and attendee count for a specific attendance session.

#### Request

| Method | URL | Auth Role |
|--------|-----|-----------|
| GET | `/attendance/sessions/{sessionId}` | EB, Core, Admin |

#### Response

| Status | Description |
|--------|-------------|
| 200 | OK. Returns `AttendanceSessionResponse`. |
| 404 | Session not found. |

---

### Get Active Session for Event

Fetches the currently active attendance session for an event.

#### Request

| Method | URL | Auth Role |
|--------|-----|-----------|
| GET | `/attendance/sessions/active/{eventId}` | EB, Core, Admin |

#### Response

| Status | Description |
|--------|-------------|
| 200 | OK. Returns active `AttendanceSessionResponse`. |
| 404 | No active session or session expired. |

---

### Get All Sessions for Event

Fetches all attendance sessions (active, stopped, expired) created for an event.

#### Request

| Method | URL | Auth Role |
|--------|-----|-----------|
| GET | `/attendance/events/{eventId}/sessions` | EB, Core, Admin |

#### Response

| Status | Description |
|--------|-------------|
| 200 | OK. Returns list of `AttendanceSessionResponse`. |
| 404 | Event not found. |

---

### Get Rotating Attendance Token

Fetches the current rotating token for projection or display on the organizer screen. Rotates every ~5 seconds.

#### Request

| Method | URL | Auth Role |
|--------|-----|-----------|
| GET | `/attendance/sessions/{sessionId}/token` | EB, Core, Admin |

#### Response

| Status | Response |
|--------|----------|
| 200 | `{"token": "<string>", "sessionId": 100, "eventId": 10, "expiresInSeconds": 4, "windowSeconds": 5, "serverTimeEpochMillis": 1729424345000, "remainingMillisInWindow": 3450}` |
| 400 | Session inactive or expired. |
| 404 | Session not found. |

---

### Stream Rotating Attendance Tokens (SSE)

Real-time Server-Sent Events (SSE) push stream for projector screens. Pushes updated tokens at window intervals without client polling.

#### Request

| Method | URL | Auth Role | Headers |
|--------|-----|-----------|---------|
| GET | `/attendance/sessions/{sessionId}/token/stream` | EB, Core, Admin | `Accept: text/event-stream` |

#### Events

- `event: token`: Emits `AttendanceTokenResponse` JSON object with current token, expiry, and clock sync info.
- `event: session-stopped`: Emits notification when the session is stopped or expires, followed by stream closure.

#### Response

| Status | Description |
|--------|-------------|
| 200 | OK. Establishes long-lived SSE stream (`text/event-stream`). |
| 400 | Session inactive or expired. |
| 404 | Session not found. |

---

### Scan Attendance (QR Code)

Validates the scanned rotating token and marks attendance for the logged-in member.

#### Request

| Method | URL | Auth Role |
|--------|-----|-----------|
| POST | `/attendance/scan` | Member and above |

| Type | Params | Type | Description |
|------|--------|------|-------------|
| Body | `token` | string | Mandatory. Token scanned from rotating QR code. |

#### Response

| Status | Description |
|--------|-------------|
| 200 | OK. Returns `AttendanceRecordResponse` (`method: QR_SCAN`). |
| 400 | Invalid, expired, or tampered token / session stopped. |
| 401 | Unauthorized (JWT missing or expired). |
| 403 | Forbidden (user account unverified). |
| 409 | Conflict (attendance already marked for this event). |

---

### Check Member Attendance Status

Checks if the authenticated member has already marked attendance for an event.

#### Request

| Method | URL | Auth Role |
|--------|-----|-----------|
| GET | `/attendance/events/{eventId}/my-status` | Member and above |

#### Response

| Status | Description |
|--------|-------------|
| 200 | OK. Returns `AttendanceRecordResponse` with check-in timestamp and method. |
| 204 | No Content. User has not yet marked attendance for this event. |
| 401 | Unauthorized. |

---

### Manual Attendance Marking

Allows an administrator to manually record attendance for a participant via SID (8 digits) or email.

#### Request

| Method | URL | Auth Role |
|--------|-----|-----------|
| POST | `/attendance/sessions/{sessionId}/manual` | EB, Core, Admin |

| Type | Params | Type | Description |
|------|--------|------|-------------|
| Body | `sid` | integer | Optional (must be 8-digit PEC format e.g. `21103001` if supplied). |
| Body | `email` | string | Optional if SID supplied. Student email address. |

#### Response

| Status | Description |
|--------|-------------|
| 200 | OK. Returns `AttendanceRecordResponse` (`method: MANUAL_ADMIN`, with `markedByAdminId`). |
| 400 | Bad request (invalid SID length, missing SID/email, or student unverified). |
| 404 | Student or session not found. |
| 409 | Conflict (attendance already recorded for this event). |

---

### Get Session Attendees (Paginated)

Retrieves paginated list of attendees marked in a specific session.

#### Request

| Method | URL | Auth Role |
|--------|-----|-----------|
| GET | `/attendance/sessions/{sessionId}/attendees` | EB, Core, Admin |

| Type | Params | Default | Description |
|------|--------|---------|-------------|
| Query | `offset` | 0 | Page index (0-based). |
| Query | `pageSize` | 20 | Page size. |

#### Response

| Status | Description |
|--------|-------------|
| 200 | OK. Returns Spring `Page<AttendanceRecordResponse>`. |
| 404 | Session not found. |

---

### Search Participants

Autocomplete search for participants by name, email, or SID prefix.

#### Request

| Method | URL | Auth Role |
|--------|-----|-----------|
| GET | `/attendance/participants/search?query={query}` | EB, Core, Admin |

#### Response

| Status | Description |
|--------|-------------|
| 200 | OK. Returns `List<EventUserDetails>` (`id`, `name`, `email`, `dp`). |

---

### Export Attendee Emails

Exports a deduplicated list of attendee email addresses for an event.

#### Request

| Method | URL | Auth Role |
|--------|-----|-----------|
| GET | `/attendance/events/{eventId}/attendee-emails` | EB, Core, Admin |

#### Response

| Status | Description |
|--------|-------------|
| 200 | OK. Returns `List<String>` of unique email addresses. |

---

### Award Participant XP

Awards XP in bulk to all event attendees who have not yet received XP. Idempotent.

#### Request

| Method | URL | Auth Role |
|--------|-----|-----------|
| POST | `/attendance/events/{eventId}/award-xp` | Core, Admin |

| Type | Params | Default | Description |
|------|--------|---------|-------------|
| Query | `xpAmount` | [session XP / 1] | Optional override XP amount per participant. |

#### Response

| Status | Response |
|--------|----------|
| 200 | `{"awardedCount": <int>, "message": "Attendance XP successfully awarded"}` |
| 400 | Bad request (invalid XP amount or event not ended). |
| 404 | Event not found. |

---

## Hackathon Team Matching

Skill profiles, hackathon team formation, invitations/join requests, and discovery filtering.

- **Database Migration**: For environments running with `ddl-auto: validate` or `none`, run `src/main/resources/hackathon_matching_schema.sql` to create `skill_profiles`, `skill_profile_skills`, `hackathon_teams`, `hackathon_team_needed_skills`, `team_members`, and `team_requests`.
- **Rules & Constraints**:
  - Verified account (`verified = true`) required for all mutating operations.
  - One team per user per hackathon (`UNIQUE (event_id, user_id)` on `team_members`).
  - Teams stop accepting invites/join requests once full or once the event starts/ends/cancels (`event.getEffectiveStatus() != UPCOMING`).

### Skill Profiles

#### Upsert My Skill Profile

| Method | URL | Auth Role |
|--------|-----|-----------|
| PUT | `/profiles/me` | Member and above |

| Type | Params | Values |
|------|--------|--------|
| Body | `skills` | `string[]` (1–15 items, normalized to lowercase) |
| Body | `experienceLevel` | `BEGINNER` \| `INTERMEDIATE` \| `ADVANCED` |
| Body | `bio` | `string` [optional, max 500 chars] |
| Body | `lookingForTeam` | `boolean` [optional, defaults to `true` on create] |

#### Get My / User Skill Profile

| Method | URL | Auth Role |
|--------|-----|-----------|
| GET | `/profiles/me` | Member and above |
| GET | `/profiles/{userId}` | Member and above |

#### Search Teammates by Skill

| Method | URL | Auth Role |
|--------|-----|-----------|
| GET | `/profiles/search` | Member and above |

| Type | Params | Default | Description |
|------|--------|---------|-------------|
| Query | `skills` | - | Comma-separated or repeated skill tags |
| Query | `experienceLevel` | - | `BEGINNER`, `INTERMEDIATE`, `ADVANCED` |
| Query | `lookingForTeam` | `true` | Filter by availability |
| Query | `excludeEventId` | - | Exclude users already in a team for this event |
| Query | `offset` | `0` | Page index |
| Query | `pageSize` | `20` | Page size (1–50) |

### Teams & Requests

| Method | URL | Auth Role | Description |
|--------|-----|-----------|-------------|
| POST | `/teams` | Member and above | Create a team (`name`, `eventId`, `description`, `neededSkills`, `membersNeeded`) |
| GET | `/teams` | Member and above | Browse open teams (`eventId`, `skills`, `minOpenSpots`, `maxSize`, `offset`, `pageSize`) |
| GET | `/teams/my` | Member and above | List caller's teams |
| GET | `/teams/{teamId}` | Member and above | Get team details & members |
| PUT | `/teams/{teamId}` | Member (Lead only) | Update team details, `membersNeeded`, or `status` |
| DELETE | `/teams/{teamId}` | Member (Lead only) | Disband team |
| DELETE | `/teams/{teamId}/leave` | Member (Non-lead) | Leave team |
| POST | `/teams/{teamId}/invites` | Member (Lead only) | Invite user (`userId`, optional `message`) |
| POST | `/teams/{teamId}/join-requests` | Member and above | Request to join open team (optional `message`) |
| GET | `/teams/{teamId}/requests` | Member (Lead only) | List team invites & join requests (optional `status` filter) |
| GET | `/teams/requests/me` | Member and above | List caller's incoming invites & outgoing join requests (optional `status`) |
| POST | `/teams/requests/{requestId}/accept` | Member (Invitee or Lead) | Accept invite (invitee) or join request (lead) |
| POST | `/teams/requests/{requestId}/decline` | Member (Invitee or Lead) | Decline invite (invitee) or join request (lead) |
| DELETE | `/teams/requests/{requestId}` | Member (Sender) | Cancel pending invite (lead) or join request (requester) |


