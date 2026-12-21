# Product Requirements Document (PRD) — AccessPath

**Document Version:** 2.0  
**Last Updated:** December 15, 2026  
**Platform:** Android (Kotlin + Jetpack Compose + Material Design 3)  
**Application ID:** `com.aistudio.accesspath.trkqmn`

---

## 1. Executive Summary & Product Vision

**AccessPath** is an accessibility-first public venue discovery, suitability evaluation, visit-planning, and community barrier-tracking Android application. It helps people with mobility, vision, hearing, and sensory needs—as well as seniors and parents with strollers—answer a single crucial question before leaving home: **"Can I visit this place safely and comfortably today?"**

### Core Objectives
- **Actionable Suitability Verdicts:** Evaluate every venue against the user's personalized **Accessibility Passport** (`Essential` vs `Preferred` requirements) via `CanIVisitEngine`.
- **Journey-Level Clarity:** Break venues into 7 physical and sensory journey stages (`Transit & Arrival` to `Sensory & Emergency`) alongside live community barrier alerts.
- **Clutter-Free Adaptive Navigation:** Provide a clean 4-destination shell (`Explore`, `Map`, `Saved`, `Profile`) that adapts between a bottom `NavigationBar` (`< 600.dp`) and a side `NavigationRail` (`>= 600.dp`), supporting dynamic font scaling up to 200%.
- **Offline-First Reliability:** Persist user bookmarks, custom venues, reviews, barrier reports, visit checklists, passports, and cached summaries locally in Room v2 (`MIGRATION_1_2`).

---

## 2. Accessibility Profiles & Passport System

AccessPath supports **7 scoring perspectives** (`AccessibilityProfile` in `Place.kt`) paired with **customizable Accessibility Passports** (`AccessibilityPassport.kt`):

| Profile | Focus Weighting / Role | Typical Requirements |
| :--- | :--- | :--- |
| **General View** | Equal weighted average | Overall venue accessibility |
| **Wheelchair User** | 45% Step-Free, 35% Lifts, 20% Washrooms | Step-free entrance, elevator access, accessible restroom |
| **Senior / Walker / Cane** | 40% Seating, 35% Step-Free, 25% Lifts | Step-free entrance, frequent seating, elevators |
| **Low Vision / Blind** | 50% Wayfinding, 30% Step-Free, 20% Seating | Clear wayfinding, tactile/Braille cues, step-free paths |
| **Deaf / Hard of Hearing** | 55% Wayfinding, 25% Seating, 20% Washrooms | Visual displays, hearing loop, quiet ambient zones |
| **Sensory / Neurodivergent** | 40% Seating, 40% Wayfinding, 20% Washrooms | Quiet sensory space, low crowding, predictable layout |
| **Parent with Stroller** | 45% Step-Free, 35% Lifts, 20% Washrooms | Step-free doors, elevators, accessible/family restrooms |

Users can switch built-in passports or create custom named passports in **Profile -> Accessibility Passport**, marking any of the 7 `RequirementKey` dimensions as **Essential** or **Preferred**.

---

## 3. Implementation Status Summary (What Is Done)

| Area | Status | Key Implemented Capabilities |
| :--- | :--- | :--- |
| **Navigation & Adaptive Shell** | **Done** | 4 primary destinations (`Explore`, `Map`, `Saved`, `Profile`) via `NavHost`; responsive `NavigationBar` / `NavigationRail` (`>= 600.dp`); preserved scroll, filters, and selected map pins; removed legacy repetitive footer; `BackHandler` support |
| **Design System & Typography** | **Done** | Centralized `DesignTokens.kt`, `Color.kt`, `Type.kt`, `Theme.kt` (`Plus Jakarta Sans` headings 28/24/20/18sp, `Inter` body 16/15/14/12sp, 8dp/4dp spacing grid, 16–20dp card radii, light/dark themes, reduced motion preference, 200% font scaling) |
| **Explore Directory** | **Done** | Compact header, personalized suitability summary pill, search bar, `AccessibilityCategory` filter chips, `Only Suitable` toggle, sort selector (`Recommended`, `Highest Rated`, `Most Reviewed`, `Distance`), static high-res venue cards (`Coil`), single `Add Venue` FAB |
| **Can I Visit? Engine** | **Done** | Deterministic assessment (`SUITABLE`, `PARTIALLY_SUITABLE`, `DOES_NOT_MEET_ESSENTIALS`, `INSUFFICIENT_INFO`), requirement breakdown, `ConfidenceLevel` (`HIGH`, `MODERATE`, `LOW`), and active barrier impact checks |
| **Venue Details (10-Section Layout)** | **Done** | Manual 3-photo gallery (`Prev`/`Next`), venue metadata + `Pre-seeded Sample Data` disclosure + Compare button, 7-profile score breakdown, `CanIVisitCard`, `ActiveBarriersCard` + `ReportBarrierSheet`, `AccessibilityJourneyCard`, Facilities/Sensory Environment/Amenities, `AiSummaryCard`, filterable Community Reviews, and bottom bar with single `View on Map`, `Plan Visit`, and `Rate Venue` |
| **Interactive Map** | **Done** | Illustrative district canvas (`Illustrative District Map • Not live routing`) with `+`/`−` zoom, pinch/double-tap/wheel zoom, pan, recenter, fullscreen toggle, score-colored pins, marker clustering, invalid coordinate banner, GPS permission handling, and detail preview card |
| **Saved, Comparison & Visit Plans** | **Done** | Saved venues list, side-by-side **Compare Venues** table (up to 3 venues across score, step-free, lifts, washrooms, seating, wayfinding, quiet space, hearing loop, active alerts), and customizable **Visit Plans & Checklists** |
| **Profile, Privacy & Help** | **Done** | Editable personal info, avatar palette, community impact stats, **Accessibility Passport** manager, Privacy switches (`minimizeLocationCollection`, `shareProfileInReviews`, `hidePersonalChecklistNotes`), and expandable Scoring Guide, About, and Help sections |
| **AI Accessibility Summary** | **Done** | `GeminiAiService` (REST API when `BuildConfig.GEMINI_API_KEY` is present + deterministic `Offline Local Summary` fallback), transparent source badge (`Cloud AI Summary` vs `Offline Local Summary`), loading/error/retry UI, Room caching |
| **Local Persistence (Room v2)** | **Done** | `AccessPathDatabase` v2 with `MIGRATION_1_2`, DAOs for user venues, reviews, bookmarks, barrier reports, visit plans & checklist items, passport profiles, privacy preferences, and AI summary cache |
| **Automated Test Suite** | **Done** | Unit, Room `MIGRATION_1_2`, `CanIVisitEngine`, and Robolectric Compose UI tests (`ExampleRobolectricTest.kt` + `AccessPathUiTest.kt`) |

---

## 4. Tech Stack & Dependencies

| Layer | Technology / Library | Version / Notes |
| :--- | :--- | :--- |
| **Language** | Kotlin | `2.2.10` |
| **UI Framework** | Jetpack Compose + Material Design 3 | Compose BOM `2024.09.00` |
| **Navigation** | Navigation Compose | `2.8.9` |
| **Typography** | Bundled Google Fonts (`Plus Jakarta Sans`, `Inter`) | Local `.ttf` in `app/src/main/res/font/` |
| **Architecture** | MVVM + `StateFlow` (`collectAsStateWithLifecycle`) | `androidx.lifecycle` `2.8.7` |
| **Local Database** | Room (`room-runtime`, `room-ktx`, `room-compiler`) | `2.8.4` (`version = 2`, `MIGRATION_1_2`) |
| **Async / Concurrency** | Kotlin Coroutines & Flow | `1.10.2` |
| **Networking (AI)** | OkHttp (`4.10.0`) + `org.json` | Gemini REST API + offline local synthesis fallback |
| **Image Loading** | Coil (`coil-compose`) | `2.7.0` |
| **Secrets Management** | Secrets Gradle Plugin (`2.0.1`) | Reads `.env` / `.env.example` into `BuildConfig` |
| **Build System** | Android Gradle Plugin (`9.1.1`), KSP (`2.3.5`) | `compileSdk = 36`, `minSdk = 24`, `targetSdk = 36` |
| **Testing** | JUnit 4 (`4.13.2`), Robolectric (`4.16.1`), Room Testing | Local JVM + Compose UI tests (`testDebugUnitTest`) |

---

## 5. Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                           # Edge-to-edge activity host + dark/reduced motion prefs
├── data/
│   ├── local/
│   │   ├── AccessPathDao.kt                  # Room DAOs for venues, reviews, barriers, plans, passports, AI cache
│   │   ├── AccessPathDatabase.kt             # Room v2 database + explicit MIGRATION_1_2
│   │   └── AccessPathEntities.kt             # Normalized Room entities & converters
│   ├── AccessPathRepository.kt               # Single source of truth for venues, barriers, visits, bookmarks, AI cache
│   ├── GeminiAiService.kt                    # Gemini REST client + deterministic offline synthesis
│   ├── SamplePlacesData.kt                   # 15 pre-seeded venues, starter reviews, journey stages, barriers
│   └── UserProfileRepository.kt              # Reactive user profile, passports, and privacy preferences
├── model/
│   ├── AccessibilityCategory.kt              # 5 core categories & Material icons
│   ├── AccessibilityPassport.kt              # Passport profiles, Essential vs Preferred requirements
│   ├── AiSummary.kt                          # Structured AI summary + source attribution
│   ├── CanIVisitEngine.kt                    # Deterministic suitability, confidence & barrier evaluation engine
│   ├── JourneyAndBarriers.kt                 # 7 journey stages, barrier reports, visit plans & checklists
│   ├── Place.kt                              # Venue model, 7 scoring perspectives, sensory metadata, photos
│   ├── Review.kt                             # Structured community review model
│   └── UserProfile.kt                        # User profile & privacy settings model
└── ui/
    ├── AccessPathApp.kt                      # 4-tab NavHost + adaptive NavigationBar / NavigationRail
    ├── AccessPathViewModel.kt                # Unified MVVM StateFlow coordinator
    ├── components/
    │   ├── AccessibilityBadge.kt             # Semantic score badge & confidence tags
    │   ├── AddPlaceDialog.kt                 # Modal sheet for adding community venues
    │   ├── AiSummaryCard.kt                  # Cloud/Offline AI summary card with retry state
    │   ├── CanIVisitAndJourneyCards.kt       # Can I Visit card, Active Barriers, Barrier Report sheet, 7-stage Journey
    │   ├── CategoryRatingRow.kt              # Category progress bars & star rating inputs
    │   ├── FilterChipRow.kt                  # Accessibility category chips
    │   ├── InteractiveVenuesMap.kt           # Pan/zoom/cluster/GPS canvas & preview card
    │   ├── ReviewCard.kt                     # Community review card & helpful vote toggle
    │   └── ReviewSubmissionDialog.kt         # Modal sheet for structured star + text reviews
    ├── screens/
    │   ├── HomeScreen.kt                     # Explore directory, search/filter/sort, venue cards, Add Venue FAB
    │   ├── MapScreen.kt                      # Map host with filter chips, fullscreen toggle, and list switch
    │   ├── PlaceDetailScreen.kt              # 10-section venue detail audit & Visit Plan sheet
    │   ├── SavedScreen.kt                    # Saved bookmarks, venue comparison table, visit checklists
    │   └── UserProfileScreen.kt              # Profile editor, Passport builder, Privacy, Scoring Guide, About, Help
    └── theme/
        ├── Color.kt                          # Light/dark teal palette & high-contrast semantic status colors
        ├── DesignTokens.kt                   # Spacing (8dp/4dp), elevation, adaptive layout spec, ReducedMotion
        ├── Theme.kt                          # Material 3 theme setup
        └── Type.kt                           # Plus Jakarta Sans & Inter typography hierarchy
```

---

## 6. Verification & Testing

Tests reside in `app/src/test/java/com/example/`:
- **`ExampleRobolectricTest.kt`:** App name resource verification, review rating math, 15 sample venues & image resolution, `CanIVisitEngine` verdicts/confidence/Deaf profile checks, barrier lifecycle transitions, AI summary fallback, map coordinate validation/clustering, adaptive layout thresholds, and Room v1 -> v2 `MIGRATION_1_2` persistence verification.
- **`AccessPathUiTest.kt`:** 4-tab navigation switching & footer removal check, Add Venue & Rate Venue sheets, tablet `NavigationRail` layout, 200% font scale dark-mode rendering, empty search recovery, `PlaceDetailScreen` gallery + single `View on Map` navigation, long venue title resilience, and invalid map coordinate handling.

---

## 7. Future Roadmap (Not Yet Implemented)

1. **Cloud Sync & Authentication:** Optional Firebase Firestore + Google Sign-In (`CredentialManager`) for multi-device sync of passports, bookmarks, and community barrier updates.
2. **Backend Gemini Proxy:** Move Gemini requests behind an authenticated server proxy for production Play Store releases.
3. **Live Tile Map Integration:** Optional upgrade from the illustrative district canvas to live map tiles and turn-by-turn accessible routing.
4. **Community Photo Contributions:** Allow verified visitors to upload venue accessibility photos via the zero-permission Android Photo Picker (`PickVisualMedia`).
