# Backend Implementation Guide

Status: Draft v1
Audience: backend engineer(s) building the API this app currently mocks
Last updated: 2026-08-01

## 1. Context

The "Coach" app (Kotlin Multiplatform + Compose, Android/iOS) has **zero backend today**. Every data source is an in-memory `Mock*Repository` behind a `suspend`-based interface in `shared/src/commonMain/kotlin/com/example/coach/core/data/`. This was deliberate: the client was built API-shaped from day one so a real backend slots in by swapping the DI bindings in `di/AppModule.kt` — no ViewModel, Contract, or Screen code should need to change.

This document is the contract for that swap: every repository interface below **is** the API surface the client expects. Treat each interface as a spec, not a suggestion — the client's `Mock*` implementation shows the exact expected latency-free behavior; your real implementation needs to match the method shapes exactly (or the client needs a compensating change, which should be flagged, not silently absorbed on the backend).

There is no networking library in the client yet (no Ktor/Retrofit) — that's part of this work. Recommend Ktor client (idiomatic for Kotlin Multiplatform, shares code across Android/iOS) unless there's a strong reason otherwise.

## 2. Current state / what's fake right now

- **Auth**: `VerifyOtpViewModel.verifyOtp()` does `delay(1500)` and unconditionally succeeds — there is no real OTP generation, no SMS send, no code validation. `InMemoryUserSessionRepository` holds role + phone number in memory only, lost on process death.
- **Identity**: there is exactly one pretend signed-in coach and one pretend signed-in coachee, globally, for the whole app (`CoachProfileRepository.profile` / `CoacheeProfileRepository.profile` are singletons, not keyed by user id). Multi-user support does not exist client-side yet — see §9.
- **Discovery data**: `MockCoachRepository` seeds 10 hardcoded coaches in memory.
- **Messaging**: `MockQueriesRepository` seeds 3 hardcoded threads.
- **Media**: `MockProfileImageRepository` stores bytes in an in-memory map; refs look like `"img://profile/1"`.
- **No pagination anywhere.** Every list-returning method returns the full set. This will not survive a real dataset and needs to be designed now even if v1 ships without it client-side.
- **No error states beyond "not found."** Mocks essentially can't fail. Real backend failure modes (timeout, 500, validation error, auth expiry) have no client-side handling to lean on yet — build your error responses in a shape the client can adopt (see §8).

## 3. Domain model

All types below are Kotlin data classes in `core/model/`. Field names are given verbatim — match them (or your DTO layer's mapping) to avoid client-side renaming churn.

### Coach (marketplace-facing read model — what a coachee browses)
```
Coach(
  id: String,
  name: String,
  photoUrl: String?,
  photoGallery: List<String>,          // opaque media refs, see §6
  categoryIds: List<String>,
  subcategory: String?,
  deliveryMode: DeliveryMode,          // REMOTE | IN_PERSON | BOTH
  pricePerSession: Int,
  experienceYears: Int,
  bio: String,
  isNew: Boolean,
  rating: Double?,                     // null = "not yet rated", NOT 0
  ratingCount: Int,
  location: String,
  audienceTypes: List<AudienceType>,   // ADULTS | KIDS
  batchTypes: List<BatchType>,         // ONE_ON_ONE | GROUP | ONLINE
  sessionDays: List<DayOfWeek>,
  packages: List<SessionPackage>,
  interestedCount: Int,
  certifications: List<Certification>,
  verificationStatus: VerificationStatus,  // NONE | PENDING | VERIFIED
  responsiveTier: ResponsiveTier           // STANDARD | RESPONSIVE
)
```
**Critical nullability rule**: `rating == null` is a distinct, meaningful state ("no reviews yet") from `rating == 0.0` ("rated zero"). Never coalesce these server-side — the client's `CoachRatingStars` component renders them differently ("--" vs "0"). Same idea applies wherever you see a nullable numeric field.

### CoachProfile (the signed-in coach's own editable profile — superset-ish of `Coach`, different shape because it's edit-oriented not display-oriented)
```
CoachProfile(
  name: String,
  photoRef: String?,                   // onboarding selfie
  galleryRefs: List<String>,           // portfolio photos
  bio: String,
  categoryIds: List<String>,
  experienceYears: Int?,
  pricePerSession: Int?,
  availabilitySet: Boolean,            // coarse toggle today, see §9 roadmap note
  packages: List<SessionPackage>,
  sessionDays: List<DayOfWeek>,
  audienceTypes: List<AudienceType>,
  batchTypes: List<BatchType>,
  certifications: List<Certification>,
  verificationStatus: VerificationStatus
)
```
`CoachProfile` and `Coach` are **not the same backend entity read two ways by accident** — they diverged because one is an edit form's state and one is a marketplace card. Your `coaches` table should be the source of truth for both; don't let them drift into two separately-maintained tables.

### Supporting types
```
Category(id: String, name: String)

SessionPackage(name: String, hourlyPrice: Int, monthlyPrice: Int, note: String?)

Certification(name: String, issuer: String, proofRef: String?)  // proofRef: opaque media ref, currently unused by any UI — reserve the column

CoacheeProfile(name: String, photoRef: String?, location: String)  // deliberately sparse

Review(id: String, coachId: String, coacheeName: String, rating: Int, comment: String, createdAtEpochMs: Long)

InterestRequest(id: String, coachId: String, serviceName: String, message: String, consentGiven: Boolean, createdAtEpochMs: Long)
// consentGiven is a real compliance field — it's the "I agree to share my contact details" checkbox. Store it, don't drop it.

QueryThread(id: String, coachId: String, coachName: String, coacheeName: String, lastMessagePreview: String, lastMessageAtEpochMs: Long, unread: Boolean)

QueryMessage(id: String, threadId: String, senderIsCoach: Boolean, text: String, sentAtEpochMs: Long)
```

### Enums
```
DeliveryMode: REMOTE | IN_PERSON | BOTH
AudienceType: ADULTS | KIDS
BatchType: ONE_ON_ONE | GROUP | ONLINE
VerificationStatus: NONE | PENDING | VERIFIED
ResponsiveTier: STANDARD | RESPONSIVE
UserRole: COACH | COACHEE | GUEST
```

## 4. Authentication & session

Client flow today (all fake, but the flow shape is real and shouldn't change): phone number entry → 6-digit OTP → verify → role selection (coach/coachee) → home. No passwords anywhere in this app.

**What the backend needs to own:**
- **OTP send**: `POST /auth/otp/send { phoneNumber }` → triggers real SMS via a provider (India-market app based on seed data locations — MSG91, Twilio Verify, or similar; confirm with product which regions to support). Rate-limit this hard per phone number (the client's 30s resend timer is a UX nicety, not a security control — enforce server-side too).
- **OTP verify**: `POST /auth/otp/verify { phoneNumber, otp }` → on success, issue a session token (JWT recommended, short-lived access token + refresh token pair) and either create or fetch the user record keyed by phone number.
- **Session**: client's `UserSessionRepository` currently holds `activeRole: UserRole?` and `phoneNumber: String?` in memory, lost on app restart. Real backend should return the user's role(s) on login so the client can restore session state without re-onboarding. The existing doc comment on `UserSessionRepository` explicitly flags: *"Kept as a single `activeRole` so a future dual-role feature can add `availableRoles` without breaking existing readers"* — i.e., a phone number may eventually be both a coach and a coachee. Design your user table with a phone number as the stable identity and roles as a separate joined concept (not a single enum column), even though the client only asks for one active role at a time today.
- **Every other endpoint requires this session token.** There is currently no client-side handling for token expiry/401 — build a clean 401 contract (see §8) so client-side interceptor logic (to be built) has something reliable to react to.

## 5. API surface

One resource group per repository interface. REST paths are a suggestion (GraphQL works equally well if the team prefers it) — the important thing is the operation set and shapes match.

### 5.1 Coach discovery (`CoachRepository`)
| Client call | Suggested endpoint | Notes |
|---|---|---|
| `getCategories()` | `GET /categories` | Static-ish, cache aggressively |
| `getAllCoaches()` | `GET /coaches` | **Needs pagination** (see §9) — mock returns everything, real backend must not |
| `getFeaturedCoaches()` | `GET /coaches/featured` | Currently client-mocked as `experienceYears >= 7`; this is a product decision to own server-side, likely editorial/curated rather than a fixed rule |
| `getCoachesByCategory(categoryId)` | `GET /coaches?categoryId=` | |
| `getRankedCoaches(categoryId)` | `GET /coaches/ranked?categoryId=` | See §6 — this is the ranking-scored, sorted variant. **This should be the default discovery endpoint**, not `getAllCoaches`/`getCoachesByCategory` |
| `getCoachById(id)` | `GET /coaches/{id}` | |
| `searchCoaches(query)` | `GET /coaches/search?q=` | Naive `ILIKE` on name/subcategory/category is fine for v1; plan for a real search index (Elasticsearch/Meilisearch/Algolia) once catalog size grows — see §9 |

### 5.2 Coach's own profile (`CoachProfileRepository`)
| Client call | Suggested endpoint |
|---|---|
| `profile: StateFlow<CoachProfile>` (live) | `GET /me/coach-profile` for initial fetch; see §7 for how "live" is achieved without a true StateFlow over HTTP |
| `update(profile)` | `PUT /me/coach-profile` |

### 5.3 Coachee's own profile (`CoacheeProfileRepository`)
Same shape as above: `GET /me/coachee-profile`, `PUT /me/coachee-profile`.

### 5.4 Media (`ProfileImageRepository`)
| Client call | Suggested endpoint |
|---|---|
| `upload(bytes)` → `String` ref | `POST /media` (multipart) or presigned-URL flow (see §6) — returns an opaque ref |
| `load(ref)` → `ByteArray?` | `GET /media/{ref}` or the ref *is* a CDN URL and the client fetches it directly (recommended — see §6) |

### 5.5 Leads (`InterestRepository`)
| Client call | Suggested endpoint |
|---|---|
| `submit(coachId, coachName, serviceName, message, consent)` | `POST /interests` |

### 5.6 Reviews (`ReviewRepository`)
| Client call | Suggested endpoint |
|---|---|
| `submitReview(coachId, coacheeName, rating, comment)` | `POST /coaches/{id}/reviews` |
| `getReviewsForCoach(coachId)` | `GET /coaches/{id}/reviews` — paginate |

### 5.7 Messaging (`QueriesRepository`)
| Client call | Suggested endpoint | Notes |
|---|---|---|
| `threads(asCoach): StateFlow<List<QueryThread>>` | `GET /me/threads?as=coach\|coachee` (initial) + live updates, see §7 | |
| `getMessages(threadId)` | `GET /threads/{id}/messages` | **Side effect**: opening a thread marks it read (mock does this — see `MockQueriesRepository.getMessages`, it mutates `unread`). Preserve this semantic server-side, but also expose a way to check reply status *without* marking read — the client added `hasCoachReplied(threadId)` for exactly this reason (used by the reply-rate stat on the coach dashboard); mirror this as a separate read-only endpoint, e.g. `GET /threads/{id}/has-reply`, don't make callers choose between "check status" and "accidentally mark read." |
| `sendMessage(threadId, text, senderIsCoach)` | `POST /threads/{id}/messages` | |
| `createThread(coachId, coachName, coacheeName, firstMessage)` | `POST /threads` | **Must be idempotent** per `(coachId, coacheeName)` pair — the mock explicitly guards against forking a duplicate thread on repeated "send interest" taps; enforce this with a unique constraint or upsert-on-conflict server-side, not just client-side discipline |

## 6. Media & file storage

Recommend S3-compatible object storage (S3 itself, Cloudflare R2, or similar) behind a CDN. Two viable upload patterns:

1. **Direct multipart upload through your API** (`POST /media`) — simplest, your server proxies bytes to storage. Fine for v1, adds server load/latency for large files.
2. **Presigned URL pattern** (recommended once video/audio intro clips ship — see the product PRD's Phase 1 richness items) — client requests a presigned upload URL from your API, uploads directly to storage, then confirms the ref with your API. Keeps large binaries off your app servers.

Either way: **the client only ever holds an opaque `String` ref** (`ProfileImageRepository`'s doc comment is explicit about this: *"Swapping the mock for a real remote implementation must not touch any consumer"*). Simplest real-world choice: make the ref *be* the final CDN URL directly, so `load(ref)` is just an HTTP GET the client already knows how to do, and your `ProfileImageRepository` implementation's `load()` can be closer to a no-op passthrough.

`Certification.proofRef` exists in the model but no UI currently uploads to it — reserve the column/field, don't build upload plumbing for it until a feature actually needs it.

## 7. "Live" data over HTTP

Several client repositories expose `StateFlow` (`CoachProfileRepository.profile`, `CoacheeProfileRepository.profile`, `QueriesRepository.threads`) — in the mock world this means "instantly reflects any local write." Over a real network you have three honest options, roughly in order of effort:

1. **Poll on a timer / on screen focus.** Simplest, fine for a v1 backend — the coach home screen re-fetching on each navigation entry (it already does this per its own comments) covers most of the "freshness" need without new infra.
2. **Long-polling or SSE for the inbox specifically** (`QueryThread` list) — this is the one place near-real-time actually matters (new message notification). Don't build this for every StateFlow-shaped repository, just messaging.
3. **WebSocket** — only justified if/when push-style real-time becomes a real product requirement (e.g. typing indicators, live delivery receipts). Overkill for v1.

Recommend starting with (1) everywhere and (2) for messaging once the "push notifications for new queries" item (already flagged as a known parked feature) gets prioritized.

## 8. Error contract

Mocks can't fail, so the client currently has minimal error-handling muscle. Give it something clean to build against:
- Consistent JSON error body: `{ "code": "STRING_ERROR_CODE", "message": "human-readable" }` — the client already threads a `message` string into snackbars (`CoachSnackbarType.Error`) in several ViewModels, so a stable `message` field is directly usable without a client-side error-code-to-copy mapping table, at least for v1.
- `401` → session expired, distinct from `403` → authorized but forbidden (e.g. editing someone else's profile) — the client will need different handling for each (re-auth vs. just show an error) but doesn't have either yet, so get the status codes right now rather than retrofitting later.
- `404` for missing resources should map cleanly to the client's existing "not found" states (e.g. `CoachDetailContract.State.error = "Coach not found"` already exists as a pattern to extend, not invent).
- Idempotency conflicts (e.g. duplicate `createThread`) should **not** be errors — return the existing resource, per §5.7.

## 9. Non-functional requirements

- **Pagination.** Every list endpoint in §5 needs cursor or offset+limit pagination before real data volume hits it. This is a client-side change too (none of the current ViewModels page anything) — flag this explicitly to whoever picks up the client-side follow-up, it's not backend-only work.
- **Multi-user / dual-role.** As noted in §4, the client today has exactly one hardcoded "signed-in coach" and one hardcoded "signed-in coachee" concept, not truly keyed by authenticated user. Your backend should be correctly multi-tenant from day one (every write scoped to the authenticated user's id) even though the current client doesn't yet stress-test that — building it single-tenant now to match the client would be the wrong call, since the client-side fix is coming and shouldn't require a backend rewrite.
- **Rate limiting**, especially OTP send (§4) and message send (basic anti-spam on `POST /threads/{id}/messages`).
- **Consent/compliance data**: `InterestRequest.consentGiven` and phone numbers are the two pieces of real PII/compliance-relevant data in this model today. Don't let `consentGiven=false` requests get treated the same as consented ones anywhere downstream (e.g. don't expose a coachee's contact info to a coach off the back of a non-consented interest — confirm this rule with product, the client UI implies but doesn't enforce it).
- **Ranking (`CoachRankingScorer`)**: currently a pure client-side Kotlin function scoring `completeness + responsiveness + rating + verification`, run against the local mock list. Port the same scoring function server-side for `getRankedCoaches` — see `shared/src/commonMain/kotlin/com/example/coach/core/model/CoachRankingScorer.kt` for the exact formula and weights, and `docs/prd-coach-visibility.md` §8 for the design rationale (notably: it's boost-ready with a reserved, currently-zero `boostMultiplier` term for a future paid-placement tier — don't build the paid tier, just don't design the scorer in a way that forecloses it).
- **Responsiveness tier (`ResponsiveTier`)**: deliberately *not* a live computation — it's meant to be a periodically recomputed batch job (daily/weekly), Airbnb-Superhost-style, not calculated per-request from raw message timestamps. Recompute it as a scheduled job, not inline in `getCoachById`/`getRankedCoaches`.
- **Verification (`VerificationStatus`)**: v1 is manual/admin-set (no real KYC pipeline exists yet, client-side or otherwise). Build an internal admin action (even a basic authenticated endpoint or admin panel) to flip a coach to `VERIFIED` — don't build a self-serve "verify yourself" flow, that's explicitly out of scope per the product PRD.

## 10. Suggested schema sketch (relational)

Not prescriptive, but a reasonable starting normalization:

```
users(id, phone_number UNIQUE, created_at)
user_roles(user_id FK, role ENUM[COACH,COACHEE])          -- supports dual-role
coach_profiles(user_id FK PK, name, bio, price_per_session, experience_years,
                availability_set, verification_status, photo_ref)
coachee_profiles(user_id FK PK, name, location, photo_ref)
coaches_media(coach_user_id FK, media_ref, position)        -- galleryRefs, ordered
categories(id, name)
coach_categories(coach_user_id FK, category_id FK)
certifications(id, coach_user_id FK, name, issuer, proof_ref)
session_packages(id, coach_user_id FK, name, hourly_price, monthly_price, note)
session_days(coach_user_id FK, day_of_week)
reviews(id, coach_user_id FK, coachee_user_id FK, rating, comment, created_at)
interests(id, coach_user_id FK, coachee_user_id FK, service_name, message, consent_given, created_at)
threads(id, coach_user_id FK, coachee_user_id FK, last_message_preview, last_message_at, UNIQUE(coach_user_id, coachee_user_id))
messages(id, thread_id FK, sender_is_coach, text, sent_at)
responsiveness_stats(coach_user_id FK PK, reply_rate_percent, responsive_tier, computed_at)  -- batch-job-written, see §9
```

The `UNIQUE(coach_user_id, coachee_user_id)` on `threads` is what enforces the idempotent-`createThread` requirement from §5.7 at the data layer instead of relying on application-level check-then-insert races.

## 11. Suggested stack (non-binding)

- **Language/framework**: pick what your team already runs well — Kotlin+Ktor server is a natural fit given the client is already Kotlin (shared DTOs/serialization possible via `kotlinx-serialization`, which the client already uses for routes), but Node/NestJS, Go, or anything else works equally if the team has more depth there. Don't pick Ktor server *just* for language symmetry if it costs you velocity.
- **DB**: Postgres — the relational shape above has real foreign keys and a uniqueness constraint that matters (§10); don't reach for a document store without a specific reason.
- **Object storage**: S3-compatible + CDN (§6).
- **Auth**: JWT access + refresh tokens; OTP via a real SMS provider (§4).
- **Background jobs**: something simple (cron + a job table, or a lightweight queue like Postgres-backed `pgboss`/Sidekiq-equivalent) is enough for the responsiveness batch job (§9) — no need for a heavyweight stream-processing system for v1 volume.

## 12. Migration seam on the client side (for coordination, not backend work)

Every `Mock*Repository` in `core/data/` is bound in `di/AppModule.kt` as `single<XRepository> { MockXRepository(...) }`. The swap is: implement a `RemoteXRepository(httpClient: HttpClient) : XRepository`, change one line per repository in `AppModule.kt`, done — no ViewModel/Contract/Screen changes required, by design. This means backend work can proceed and land incrementally, repository-by-repository, without a big-bang cutover: e.g. ship `CoachRepository` against the real API first while `QueriesRepository` stays mocked, and so on.
