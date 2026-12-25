# Backend integration handoff

Status: backend build complete, client integration **not started**.
Companion to `backend-implementation-guide.md` (the spec) — this doc describes what actually
got built (`C:\Users\Samarth\Desktop\coach-backend`) and exactly what the client needs to do to
stop using `Mock*Repository` and start hitting it. Read `backend-implementation-guide.md` §12
first — it explains the DI-swap seam this doc assumes.

## Current client state

Every repository interface (`CoachRepository`, `CoachProfileRepository`, `CoacheeProfileRepository`,
`ProfileImageRepository`, `InterestRepository`, `ReviewRepository`, `QueriesRepository`) is still
bound to its `Mock*Repository` in `di/AppModule.kt`. No `Remote*Repository` exists yet, no
networking library is in the client, and there's no Clerk client SDK integration. Opening the
app today shows the same hardcoded mock data it always has — this backend is fully built and
tested (`go build`/`go vet`/`go test` all green) but nothing on the client talks to it yet.

## What needs to happen, in order

1. **Add Ktor client** (or another HTTP client, but Ktor is what the guide recommends and
   shares code across Android/iOS). Add the dependency, build one shared `HttpClient` with a
   base URL that's swappable per environment (local/preprod/prod — see coach-backend's
   `render.yaml` for what preprod/prod URLs will look like once deployed).
2. **Add Clerk's client SDK** for the target platforms and wire the phone+OTP sign-in flow
   through it directly — **not** through this backend. This backend only ever verifies a Clerk
   session JWT it's handed; it has no `/auth/otp/send` or `/auth/otp/verify` endpoints (see
   "Auth" below for why — this is a deliberate deviation from §4 of the guide).
3. **Implement one `Remote*Repository` per interface** against the endpoints below. Guide §12's
   plan holds: this can land repository-by-repository, one DI binding swap at a time, no
   big-bang cutover.
4. **Handle the two real deviations from the guide** flagged below (pagination envelope,
   `CoachProfile` field gap) — these are not backend bugs, they're places the backend diverged
   on purpose and the guide itself says to flag rather than silently absorb.

## Auth — the biggest deviation from the guide

The guide's §4 spec (`POST /auth/otp/send`, `POST /auth/otp/verify`, backend-issued JWT) was
**not built**. Instead: **Clerk owns phone+OTP sign-in and session tokens directly** — the
client authenticates with Clerk's own SDK, never through this backend.

What this means for the client:
- Add Clerk's Kotlin Multiplatform / Compose client SDK, configure it with the app's
  **publishable** key (not the secret key — that's backend-only, already in coach-backend's
  `.env`, never put it in client code or config).
- Build the phone-entry → OTP → verify flow against Clerk's SDK directly. Clerk's dev instance
  supports a fixed test OTP code for any number in non-production mode, useful for
  testing without real SMS.
- After Clerk sign-in succeeds, every request to this backend needs
  `Authorization: Bearer <clerk-session-jwt>` — Clerk's client SDK exposes a way to get the
  current session's JWT (check its KMP SDK docs for the exact call, this changes across SDK
  versions).
- **Role selection is still this backend's job**, not Clerk's — Clerk has no concept of
  "coach vs coachee." After Clerk sign-in, call `GET /me` to see if the user already has roles;
  if this is their first sign-in, drive the existing role-selection screen and call
  `POST /me/role` to record it.
- A user can hold both `COACH` and `COACHEE` roles (`GET /me`'s `roles` array can have both) —
  this was modeled as a set from day one per the guide's own multi-role note (§4), even though
  today's UI only drives one "active" role at a time. That "active role" concept is still
  purely client-side state (`SessionManager.activeRole`, remembered on the phone) — the backend doesn't track it.

## Error contract (implemented exactly as spec'd, guide §8)

Every error response: `{"code": "STRING_ERROR_CODE", "message": "human-readable"}`.
Status codes: `401` = session missing/expired (re-auth), `403` = authenticated but forbidden
(e.g. wrong role, not a thread participant), `404` = not found, `422` = validation error.
Idempotency conflicts (duplicate `POST /threads`) are **not** errors — 200 with the existing
resource.

## Pagination — real deviation, needs a client-side change

Every list endpoint below marked **paginated** takes `?limit=` (default 20, max 100) and
`?offset=` (default 0), and returns `{"items": [...], "total": N}` — **not** a raw array like
the mocks return. This is deliberate (guide §9 requires pagination before real data volume
hits it) but it means every `Remote*Repository` method backing a paginated endpoint returns a
wrapper type, not a bare `List<T>` — either unwrap `.items` in the repository layer (simplest,
keeps the interface unchanged) or thread `total` up to the UI for real pagination controls
(bigger change, probably a v2 concern). Non-paginated endpoints (`GET /categories`,
`GET /coaches/featured`) still return a raw array.

## `CoachProfile` field gap — needs a product decision before coach self-publish works

`GET /coaches` (marketplace listing) only returns coaches with `deliveryMode` and
`pricePerSession` both set. But `CoachProfile` (the edit DTO, both in the guide's §3 spec and
in the actual client `core/model/CoachProfile.kt`) has **no** `deliveryMode`, `subcategory`, or
`location` fields. Concretely: a coach who signs up and only ever calls
`PUT /me/coach-profile` today can set their price and packages, but can never set
`deliveryMode`, so they can never appear in `GET /coaches` — the backend has no self-serve path
to satisfy its own visibility gate.

This needs one of:
- Add `deliveryMode`/`subcategory`/`location` fields to the client's `CoachProfile` model and
  the coach-profile edit screen, so `PUT /me/coach-profile` can actually set them (matches the
  DB columns, which already exist), **or**
- Change the marketplace visibility rule server-side to not require them.

Not a decision to make unilaterally on either side — flagging it here per the guide's own
"flag, don't silently absorb" instruction (§1). coach-backend's `CLAUDE.md` has the same note.

## Endpoint reference

Base path has no version prefix (e.g. `http://localhost:8080/coaches`, not `/v1/coaches`).
All endpoints marked 🔒 require `Authorization: Bearer <clerk-jwt>`.

### Coach discovery (`CoachRepository`)

| Client call | Method + path | Paginated | Notes |
|---|---|---|---|
| `getCategories()` | `GET /categories` | no | raw array |
| `getAllCoaches()` | `GET /coaches?categoryId=` | yes | `categoryId` optional filter |
| `getFeaturedCoaches()` | `GET /coaches/featured` | no | raw array |
| `getRankedCoaches(categoryId)` | `GET /coaches/ranked?categoryId=` | yes | **use this as the default discovery call**, not `getAllCoaches` |
| `getCoachById(id)` | `GET /coaches/{id}` | — | 404 if missing |
| `searchCoaches(query)` | `GET /coaches/search?q=` | yes | |

`Coach` JSON shape (all fields match guide §3 field-for-field):
```
{ id, name, photoUrl, photoGallery: [], categoryIds: [], subcategory, deliveryMode,
  pricePerSession, experienceYears, bio, isNew, rating: number|null, ratingCount, location,
  audienceTypes: [], batchTypes: [], sessionDays: [], packages: [SessionPackage],
  interestedCount, certifications: [Certification], verificationStatus, responsiveTier }
```
`rating: null` means "not yet rated" — the client's existing null-handling in
`CoachRatingStars` should already do the right thing, just confirm the deserializer treats it
as nullable, not defaults-to-0.

### Coach's own profile (`CoachProfileRepository`) 🔒 requires COACH role

| Client call | Method + path |
|---|---|
| `profile` (initial fetch) | `GET /me/coach-profile` |
| `update(profile)` | `PUT /me/coach-profile` |

`CoachProfile` JSON shape (no `id` — implicit via session):
```
{ name, photoRef, galleryRefs: [], bio, categoryIds: [], experienceYears: number|null,
  pricePerSession: number|null, availabilitySet, packages: [SessionPackage],
  sessionDays: [], audienceTypes: [], batchTypes: [], certifications: [Certification],
  verificationStatus }
```
First access before any save returns a zero-value template (empty strings/lists,
`verificationStatus: "NONE"`) with `200`, not a `404`.

### Coachee's own profile (`CoacheeProfileRepository`) 🔒 requires COACHEE role

| Client call | Method + path |
|---|---|
| initial fetch | `GET /me/coachee-profile` |
| `update(profile)` | `PUT /me/coachee-profile` |

`CoacheeProfile`: `{ name, photoRef, location }` — same "zero-value template on first access"
behavior as the coach profile.

### Media (`ProfileImageRepository`) 🔒

| Client call | Method + path |
|---|---|
| `upload(bytes)` → ref | `POST /media/presign` |

This is **not** a direct byte upload — the guide's recommended presigned-URL pattern was
built instead (guide §6). Request: `{"contentType": "image/jpeg"}` (allowed:
`image/jpeg`, `image/png`, `image/webp`). Response: `{"uploadUrl": "...", "ref": "..."}`.
Client flow: call this endpoint, `PUT` the raw image bytes directly to `uploadUrl` (no auth
header needed on that PUT, the URL is signed), then use `ref` as the value to send back
in `photoRef`/`galleryRefs`/etc. on the relevant profile update call. `ref` is immediately a
usable — no separate "confirm" step. Profile updates accept only photos the caller uploaded.

A `ref` or `uploadUrl` starting with `/` is relative to the API's base URL (`mediaUrl()` in the
app); otherwise it is a complete URL. To show a photo, pass its ref to `CoachPhoto`.

### Leads (`InterestRepository`) 🔒

| Client call | Method + path |
|---|---|
| `submit(coachId, coachName, serviceName, message, consent)` | `POST /interests` |

Body: `{"coachId", "coachName", "serviceName", "message", "consentGiven"}`. `coachName` is
accepted but not persisted (`InterestRequest` per guide §3 has no such field — send it anyway,
it's harmless, just don't expect it back). Response is the created
`{id, coachId, serviceName, message, consentGiven, createdAtEpochMs}`. `consentGiven: false` is
stored as-sent, never coerced.

### Reviews (`ReviewRepository`)

| Client call | Method + path | Auth | Paginated |
|---|---|---|---|
| `submitReview(coachId, coacheeName, rating, comment)` | `POST /coaches/{id}/reviews` | 🔒 | — |
| `getReviewsForCoach(coachId)` | `GET /coaches/{id}/reviews` | public | yes |

`Review`: `{id, coachId, coacheeName, rating, comment, createdAtEpochMs}`. `rating` must be
1-5 or the request 422s.

### Messaging (`QueriesRepository`) 🔒 everything here requires auth

| Client call | Method + path | Notes |
|---|---|---|
| `threads(asCoach)` | `GET /me/threads?as=coach\|coachee` | paginated; caller must hold that role |
| `messages(threadId)` | `GET /threads/{id}/messages?after=<message id>` | polled while the chat is open and the app is on screen; `after` returns only later messages. **side effect**: marks read for caller's side only |
| `hasCoachReplied(threadId)` | `GET /threads/{id}/has-reply` | read-only, no side effect — returns `{"hasReply": bool}` |
| `sendMessage(threadId, text, senderIsCoach)` | `POST /threads/{id}/messages` | body is just `{"text"}` — **`senderIsCoach` is ignored if sent; it's derived server-side** from which side of the thread the caller's session actually is. Don't rely on client-side `senderIsCoach` for anything the server returns. |
| `createThread(coachId, coachName, coacheeName, firstMessage)` | `POST /threads` | idempotent per (coachId, caller) — repeat calls return the existing thread (200), first call returns 201. Requires COACHEE role. |

`QueryThread`: `{id, coachId, coachName, coacheeName, lastMessagePreview, lastMessageAtEpochMs, unread}`.
`QueryMessage`: `{id, threadId, senderIsCoach, text, sentAtEpochMs}`.

`threads()` being a `StateFlow` in the mock: the "live" behavior needs to become polling
client-side (guide §7's recommendation) — re-fetch `GET /me/threads` on screen focus / a timer,
same as the coach home screen already does per its own existing pattern.

### Admin (not part of any client repository interface — internal ops only)

`PATCH /admin/coaches/{coachId}/verification` and `POST /admin/jobs/responsiveness/run`, both
gated by an `X-Admin-Key` header, not Clerk. Not something the app calls — mentioned here only
so it's not mistaken for a missing client feature.

## Testing against a local backend

```
cd coach-backend
docker compose up -d postgres
migrate -path db/migrations -database "$DATABASE_URL" up
go run ./cmd/seed     # 7 categories, 10 coaches, 2 coachees, 3 threads
go run ./cmd/api      # listens on :8080
```

Point the client's dev-environment base URL at `http://localhost:8080` (use `10.0.2.2:8080`
instead of `localhost` if testing from an Android emulator). Seeded coach/coachee identities
are fake (no real Clerk account behind them) — sign in as yourself via real Clerk phone auth
to test authenticated flows; the seed data is for browse/read-path testing (discovery, reviews,
search) without needing multiple real accounts.
