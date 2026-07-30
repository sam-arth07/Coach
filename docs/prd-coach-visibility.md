# PRD: Coach Profile Completeness & Online Visibility

Status: Draft v1
Owner: TBD
Last updated: 2026-07-31

## 1. Problem

Coaches on the platform can only fill out a static profile. They have no way to:
- Prove credibility (no certifications, no verified badge, no intro video)
- Know or improve how discoverable they are (no ranking signal, no analytics)
- Get found outside the app (no shareable link, no public/indexable page)
- Benefit from being responsive or active (no responsiveness signal feeds ranking)

Meanwhile coachees browsing `CoachList` have no reliable way to distinguish a serious, responsive, qualified coach from an empty shell profile — every coach looks roughly the same modulo bio text and price.

This is not a technical-innovation problem. It is the same problem every two-sided service marketplace has solved already: **make credibility legible, reward responsiveness, and let good profiles travel outside the app.** The rest of this document is a phased plan to close that gap, grounded in what already exists in the codebase and in how comparable marketplaces (Fiverr, Vinted, Psychology Today, BetterUp, Noomii, Google Local Services Ads, and **Playo** — the closest direct comp, an India sports-coaching marketplace this app's UI already takes inspiration from) actually drive bookings.

## 2. Current state (audited 2026-07-31)

Coach flow today, all backed by mock repositories (`Mock*Repository`), no real API/CDN, no networking library in the project:

**What exists**
- `CoachProfile` fields: `name`, `photoRef`, `galleryRefs` (portfolio photos, uploaded via `ProfileImageRepository`, visible to coachees on `CoachDetailScreen`), `bio`, `categoryIds`, `pricePerSession`, `packages`, `availabilitySet` (boolean toggle only), `sessionDays`, `audienceTypes`, `batchTypes`, `experienceYears`, `completionPercent`.
- Editing: `EditCoachProfileScreen` covers all of the above.
- Discovery: `CoachListScreen` (browse/filter by location, price, batch type, audience type), `CoachDetailScreen` (coachee-facing view, shows gallery, rating).
- Leads: `SendInterest` → `Queries` inbox (coach sees inbound interest, not real bookings).
- Reviews: `ReviewRepository` / `Review` model (rating 1–5, comment, timestamp) exists and renders on `CoachDetail`, but there's no prompt flow to generate reviews and no coach-reply capability.
- Routes already in place: `CoachHome`, `CoachProfile`, `EditCoachProfile`, `CoachList`, `CoachDetail`, `SendInterest`, `Queries`.

**What's explicitly missing (confirmed by code audit, not assumption)**
- No certifications/credentials field, no verified badge, no intro video/audio.
- No responsiveness tracking (response time/rate) anywhere in `QueriesRepository`.
- No real availability calendar — `availabilitySet` is a single boolean.
- No ranking logic — `CoachRepository.getFeaturedCoaches()` returns unranked results.
- No shareable link / deep link into a coach profile.
- No public, outside-the-app profile page.
- No verification/KYC workflow.
- No profile-view analytics (previously parked as v2 for exactly this reason — no event source existed).
- No booking/session model — `SendInterest` is a lead, not a booking.
- No networking layer at all — everything is in-memory mock, designed for a clean swap to a real API later.

This PRD assumes that swap has not happened yet for most items, and is explicit below about which features need it.

## 3. Market grounding

| Platform | What actually moves bookings | Source signal |
|---|---|---|
| Fiverr | Verified ID, portfolio, certifications, client reviews | ID verification + portfolio are gating for seller trust |
| Vinted | Seller score = rating (needs 4.5+) + **response time** + shipping speed + **profile completion** | Response time and completeness are direct ranking inputs, not just UI polish |
| Google Local Services Ads | Review score is the single most influential ranking factor; response time and profile quality follow | Reviews + responsiveness dominate over raw content |
| Psychology Today | Specialty tagging, listing completeness, intro video, photo — and it's brutal: in dense areas, 97.5% of profile views never reach top-5 placements | Completeness is a search-surfacing lever, not just trust — incomplete profiles are structurally invisible |
| Noomii / BetterUp | Free tier vs. paid "Elite" boosted placement; BetterUp explicitly ranks more responsive, higher-follow-up coaches higher in matching | Confirms both an organic responsiveness signal AND a monetizable boost tier are standard, not either/or |
| **Playo** (direct comp, sports coaching/venue marketplace, India) | Verified trainers, ratings surfaced prominently, "Skill Up" dedicated coaching discovery section, batch-based browsing | Same audience and UI language this app is already modeled on — verified badge + ratings-forward browsing is the local-market bar, not an assumption |
| Airbnb (Superhost) / Etsy (Star Seller) | A single composite badge, **recalculated periodically (not live)** from thresholds on rating + response rate + activity — not a raw "responds in X hours" ticker | Proven to move bookings (documented ranking boost + buyer trust), and operationally cheap: one batch job, one coarse tier, no real-time UI binding |

Conclusion used to prioritize this PRD: **completeness, responsiveness, and reviews are the three levers that actually move ranking and bookings across every comparable platform** — not clever new mechanics. Discovery-algorithm work only pays off once those three data sources exist to rank on. And per Airbnb/Etsy, "responsiveness" should ship as a **coarse, batch-computed badge tier**, not a live time-to-reply ticker — same signal, far less engineering, and it's the actually-proven version of this feature.

## 4. Goals

- G1: Give coaches concrete, credible signals to fill in (certifications, verified badge, intro video) that coachees can act on.
- G2: Make responsiveness and activity a first-class, trackable signal, not just a vibe.
- G3: Rank `CoachList`/discovery on real signal instead of insertion order, in a way that's boost-tier-ready without building the boost tier yet.
- G4: Let a coach's profile travel outside the app via a shareable deep link and a District-style shareable summary card.
- G5 (phase 2+): Make a coach's profile independently discoverable via Google, outside the mobile app.

## 5. Non-goals (this PRD)

- Building the paid boost/premium-placement tier itself (architecture must support it later — see §9).
- Building a real booking/scheduling engine (tracked separately; availability calendar here is discovery-facing, not a booking system).
- Backend/API implementation details — this PRD specifies contracts and data needs; actual server build is a separate eng project.
- Payouts, earnings dashboards.

## 6. Feature phases

### Phase 0 — Foundations (blocking, needed before ranking/analytics mean anything)
- Event capture for profile views and search impressions (currently nonexistent — this is why "profile views" was parked in v1).
- `ResponsivenessRepository` (or extend `QueriesRepository`): a **daily/weekly batch job**, not a live stream — computes reply rate (% of threads replied to) and a coarse reply-speed bucket per coach from `Queries` thread timestamps. No real-time tracking, no per-message latency UI binding.
- Extend `CoachProfileRepository`/`CoachProfile` model with the new fields listed in §8.
- Design the ranking scorer (§9) even though it can only run against mock data until real signal exists.

### Phase 1 — MVP (buildable now against current mock-repo architecture, no new backend required)
1. **Profile richness & credibility**
   - Certifications/credentials list (name, issuing body, optional file/image proof) — new repeatable field group in `EditCoachProfileScreen`.
   - Intro video or audio clip (short, e.g. 30–60s) — reuse the existing photo upload pattern (`ProfileImageRepository`-style ref) for a new `MediaRepository`.
   - Verified badge — v1 can be a manually-toggled/admin-set flag on `CoachProfile` (`verificationStatus: PENDING/VERIFIED/NONE`); real KYC pipeline is Phase 4.
   - Experience years already exists — surface it more prominently on `CoachDetail` next to the badge.
2. **Engagement & responsiveness (Airbnb Superhost / Etsy Star Seller model — batch, not live)**
   - "Active" recency badge on `CoachDetail` ("Active today" / "Active this week") — trivial, single `lastActiveAt` timestamp, no time-series computation. This alone covers most of what a live response-time ticker was trying to signal.
   - "Responsive Coach" tier badge — single boolean-ish tier, recalculated in a nightly/weekly batch job from thresholds (reply rate ≥ X%, rating ≥ Y, recent activity). Same pattern as Superhost/Star Seller: composite, periodic, coarse — not a granular hours-based claim.
   - Real availability: replace `availabilitySet: Boolean` with actual weekly time-slot data (still discovery-facing, not a booking engine).
3. **Discovery algorithm (boost-ready)**
   - Weighted ranking function combining completion %, responsiveness, rating, recency (see §9) — replaces the current unranked `getFeaturedCoaches()`.
   - Cold-start handling for coaches with no reviews yet (don't bury new coaches behind review-heavy ones).
   - Category-specific ranking (a coach's rank can differ per category/batch type).
4. **Shareable profile card + deep link**
   - Deep link into a specific coach's `CoachDetail` (e.g. `coach://profile/{coachId}` + associated universal/app link for Android App Links / iOS Universal Links).
   - A generated shareable card (reference: District-by-Zomato's booking share card — icon/category badge, key facts, branded footer) built client-side from existing profile data (photo, name, category, rating, price, verified badge) and pushed through the native share sheet.
   - This is the same "preview card" pattern coachees already understand from District — reuse that mental model, not a new UI language.

### Phase 2 — External/public reach
- Public, Google-indexable profile page per coach (`coach.app/u/{handle}`), in the spirit of Psychology Today's directory model.
- **Architecture**: ships as a separate server-rendered web project (its own repo, Next.js-class SSR/SSG stack), not a Compose Multiplatform web target and not part of `:shared`. Two independent reasons this is correct, not just permitted: (1) CLAUDE.md's "no web target" rule is scoped to `:shared`'s Gradle targets — a standalone web service reading the same backend API doesn't touch that at all; (2) a CMP web target renders client-side (Wasm/JS), which Google can't reliably index — the whole point of Phase 2 is SEO reach, so SSR is the only option that actually works, independent of the repo constraint. Reads from the same backend API once one exists.
- The deep link from Phase 1 should resolve to this public page when opened outside the app (standard universal-link fallback pattern), and into `CoachDetail` when opened inside it.

### Phase 3 — Boost-ready monetization hook
- Do not build a paid UI now. Do ensure the Phase 1 ranking scorer (§9) has a reserved, currently-zero `boostMultiplier` term so a future premium-placement tier (Noomii Elite-style) is a config/data change, not a re-architecture.

### Phase 4 — Backend-dependent full vision
- Real KYC/verification pipeline (replacing the Phase 1 manual flag).
- Server-side search/ranking service (once real API exists, move the Phase 1 client-side scorer server-side).
- Real profile-view analytics pipeline feeding the ranking scorer's recency/popularity terms.
- Push notifications for new queries (already identified as parked).
- Booking/session model (separate PRD).

## 7. New/changed data model (indicative, not final schema)

`CoachProfile` additions:
- `certifications: List<Certification>` — `Certification(name, issuer, proofRef: String?)`
- `introMediaRef: String?` — video/audio ref via new `MediaRepository`
- `verificationStatus: VerificationStatus` — `NONE | PENDING | VERIFIED`
- `availabilitySlots: List<AvailabilitySlot>` — replaces `availabilitySet: Boolean`
- `lastActiveAt: Instant`

New models:
- `ResponsivenessStats(coachId, replyRatePercent, responsiveTier: ResponsiveTier, computedAt: Instant)` — `computedAt` marks this as batch-derived, not live; `ResponsiveTier = STANDARD | RESPONSIVE` (Superhost/Star-Seller style coarse tier, not a minutes figure)
- `Certification(name, issuer, proofRef)`
- `AvailabilitySlot(dayOfWeek, startTime, endTime)`

New/extended repositories:
- `ResponsivenessRepository` (or fold into `QueriesRepository`)
- `MediaRepository` (video/audio, parallel to `ProfileImageRepository`)
- `VerificationRepository` (Phase 1: manual flag; Phase 4: real pipeline)
- `CoachRepository.getRankedCoaches(categoryId)` replacing unranked `getFeaturedCoaches()`

## 8. Ranking scorer (Phase 1 design, boost-ready)

```
score = w1*completionPercent
      + w2*responsivenessScore(replyRatePercent, responsiveTier)   // reads batch-computed tier, not live latency
      + w3*ratingScore(avgRating, reviewCount, coldStartFloor)
      + w4*recencyScore(lastActiveAt)
      + boostMultiplier   // reserved, = 0 until Phase 3
```
- Cold start: coaches with `reviewCount < N` get a floor score on the rating term so they aren't buried on day one (mirrors how BetterUp/Vinted avoid punishing new sellers).
- `responsivenessScore` and `recencyScore` both read pre-computed fields (`ResponsivenessStats`, `lastActiveAt`) — the scorer itself never touches raw message timestamps, keeping it cheap to run per list render.
- Runs client-side against mock data in Phase 1; the exact same function moves server-side in Phase 4 — keep it a pure function of a `CoachRankingInput` struct so the move is mechanical.

## 9. Navigation/routing additions

Per this repo's convention (`Routes.kt` + `entry<Routes.X>` in `App.kt`):
- `ShareCoachProfile(coachId)` — bottom sheet or share-card preview screen, triggered from `CoachDetail` and `CoachProfile` (coach's own view).
- Deep link handling for `coach://profile/{coachId}` resolving to `CoachDetail` (needs platform-level intent-filter/universal-link wiring in `androidApp`/`iosApp`, outside `:shared`).
- `EditCoachProfile` gains new sections for certifications and intro media (extends existing `section: String?` param pattern).

## 10. Success metrics

- % of coach profiles with completion ≥ 80% (baseline vs. post-launch)
- % of coaches holding the "Responsive Coach" tier (Phase 0/1 batch job makes this measurable for the first time)
- CTR from `CoachList` → `CoachDetail`, before/after ranking launch
- Share-card share rate (shares per profile view)
- % of coaches with at least one certification / verified badge

## 11. Risks / open questions

- Phase 2 public web page needs its own repo/owner decision before scoping further — it's a separate SSR project, not a `:shared` change, but still a new service someone has to build and host.
- Verified badge in Phase 1 is manual/trust-based (no KYC yet) — legal/trust implications of calling something "verified" without real ID checks should be reviewed before shipping copy that says "Verified."
- Ranking scorer weights (`w1..w4`) need real usage data to tune; ship with conservative defaults and expect iteration.
- Cold-start floor and boost-reserved term both need product sign-off on fairness (new coaches vs. established ones vs. future paying coaches).
