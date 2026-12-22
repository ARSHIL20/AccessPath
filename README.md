<div align="center">
  <img src="app/src/main/res/drawable/ic_accesspath_logo_transparent.png" alt="AccessPath Logo" width="112" />

  <h1>AccessPath</h1>

  <p><strong>Beyond Barriers. Within Reach.</strong></p>

  <p>
    An accessibility-first Android application that helps people with disabilities discover accessible places,
    evaluate real-world barriers before visiting, plan trips with personalized requirements, and contribute
    community updates with a high-contrast Black &amp; Neon-Green interface.
  </p>

  <p>
    <img src="https://img.shields.io/badge/Platform-Android-39FF88?style=flat-square&logo=android&logoColor=080B0A" alt="Platform Android" />
    <img src="https://img.shields.io/badge/Kotlin-2.2.10-0E1311?style=flat-square&logo=kotlin&logoColor=39FF88" alt="Kotlin 2.2.10" />
    <img src="https://img.shields.io/badge/Jetpack_Compose-BOM_2024.09.00-0E1311?style=flat-square&logo=jetpackcompose&logoColor=39FF88" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/Material_3-Adaptive_UI-0E1311?style=flat-square&logo=materialdesign&logoColor=39FF88" alt="Material Design 3" />
    <img src="https://img.shields.io/badge/Room-2.7.0-0E1311?style=flat-square&logo=sqlite&logoColor=39FF88" alt="Room 2.7.0" />
    <img src="https://img.shields.io/badge/Firebase-BOM_34.17.0-0E1311?style=flat-square&logo=firebase&logoColor=39FF88" alt="Firebase BOM 34.17.0" />
    <img src="https://img.shields.io/badge/minSdk-24_%7C_targetSdk_36-0E1311?style=flat-square" alt="SDK 24 to 36" />
    <img src="https://img.shields.io/badge/Status-Active_Development-FFB84D?style=flat-square" alt="Status Active Development" />
  </p>

  <p>
    <a href="#overview">Overview</a> •
    <a href="#key-features">Features</a> •
    <a href="#system-architecture">Architecture</a> •
    <a href="#installation-and-setup">Setup</a> •
    <a href="https://github.com/ARSHIL20">Author GitHub</a>
  </p>
</div>

---

## Table of Contents

- [Overview](#overview)
- [Problem Statement](#problem-statement)
- [Proposed Solution](#proposed-solution)
- [Key Features](#key-features)
- [Application Screenshots](#application-screenshots)
- [Accessibility Support](#accessibility-support)
- [Technology Stack](#technology-stack)
- [System Architecture](#system-architecture)
- [Application Workflow](#application-workflow)
- [Firebase Integration](#firebase-integration)
- [Database Structure](#database-structure)
- [Project Structure](#project-structure)
- [Installation and Setup](#installation-and-setup)
- [Environment Configuration](#environment-configuration)
- [Security and Privacy](#security-and-privacy)
- [Testing and Performance](#testing-and-performance)
- [Challenges and Solutions](#challenges-and-solutions)
- [Future Enhancements](#future-enhancements)
- [Contributing](#contributing)
- [Author](#author)
- [License](#license)

---

## Overview

**AccessPath** (`com.aistudio.accesspath.trkqmn`) is a native Android application built with Kotlin, Jetpack Compose, and Material Design 3. It is designed around a practical everyday question: *"Can I actually visit this place comfortably with my specific access needs?"*

Rather than hiding critical obstacles behind a single average star rating, AccessPath separates essential accessibility requirements (such as step-free entrances, working elevators, and accessible washrooms) from general ratings. Users can maintain personalized **Accessibility Passports** (including multi-profile **Family Mode**), inspect a **7-stage visit journey**, report and confirm temporary physical barriers, save offline visit checklists, and browse in English or Hindi across dual starter cities (**San Francisco** and **Prayagraj**).

### Who It Serves
- **Wheelchair and mobility-aid users** who need reliable step-free entry, ramp, lift, and washroom details.
- **Caregivers and families** planning visits around combined accessibility requirements via Family Mode.
- **People with sensory or fatigue considerations** looking for lighting, crowding, noise, and seating context.
- **Community contributors** who want to report temporary outages (such as a broken lift) and verify conditions for others.

---

## Problem Statement

People with disabilities frequently encounter friction before leaving home because general map and review platforms treat accessibility as a secondary checkbox:

- **Hidden critical barriers:** A high overall score (e.g., 4.7/5) can mask a broken elevator or stepped entrance that makes a venue unusable for specific visitors.
- **Incomplete facility details:** Listings often lack specific information about door widths, ramps, accessible washrooms, seating, wayfinding, or quiet spaces.
- **Stale information:** Temporary outages—construction detours, blocked ramps, or out-of-service lifts—are rarely surfaced before arrival.
- **Lack of personalization:** Access needs differ widely across mobility, visual, hearing, sensory, and family travel profiles, yet most directories apply a single generic view.
- **High-cognitive-load interfaces:** Visually cluttered screens, low-contrast text, small tap targets, and color-only indicators create unnecessary barriers inside accessibility tools themselves.

These gaps reduce predictability, increase planning effort, and limit independent travel.

---

## Proposed Solution

AccessPath combines structured data modeling, offline-first persistence, cloud sync readiness, and an inclusive interface into a single workflow:

| Area | Implemented Today | Planned / Requires External Setup |
| --- | --- | --- |
| **Suitability Matching** | `CanIVisitEngine` flags unmet essential requirements and active critical barriers so averages never hide dealbreakers. | Expanded verified municipal datasets. |
| **Discovery & Search** | Home quick actions, Explore catalog (Grid/List toggle, filters, sorting), city switcher (San Francisco & Prayagraj), Ask AccessPath query sheet. | Live crowdsourced city expansion beyond starter regions. |
| **Mapping & Location** | Google Maps Compose when `MAPS_API_KEY` is configured, interactive Canvas district map fallback, GPS via Android `LocationManager`, external Google Maps / `geo:` directions handoff. | In-app turn-by-turn step-free routing engine and offline vector tiles. |
| **Community Reporting** | Enhanced Add Venue form (15 categories, address/city/state/PIN/hours/contact/website, GPS, 15 tri-state accessibility features defaulting to `Unknown`), 5-category reviews, Quick Step Check, 7-stage journey tracking, barrier reports with confirm/dispute/resolve lifecycle and expiry. | Optional moderation dashboard. |
| **Multi-Photo Venue Uploads** | Camera capture (`CAMERA` runtime permission + `FileProvider`), zero-permission multi-select gallery (`PickMultipleVisualMedia`), max 10 photos / 10 MB each, WebP compression + EXIF/GPS stripping, 12 accessibility categories, cover selector, reorder, replace, remove, progress, retry, cancel, and append to existing venues. | Enabling Firebase Storage & deploying `storage.rules` in Firebase Console. |
| **Visit Planning** | Offline Room-backed bookmarks, up to 3-venue side-by-side comparison, visit plans with custom checklists. | Calendar reminders and shared group itineraries. |
| **AI Summaries** | Optional Gemini REST integration (`gemini-2.5-flash` / `gemini-1.5-flash` via OkHttp) with deterministic offline evidence synthesis fallback. | Production backend proxy to avoid client-side API key usage. |
| **Accounts & Sync** | Real Firebase Auth (Email/Password, Reset, Credential Manager Google Sign-In) and Firestore sync repository with security rules. | Enabling Email/Password provider in Firebase Console (Google Sign-In is provisioned). |

---

## Key Features

| Feature | Description | Implementation Status |
| --- | --- | --- |
| **Splash Screen & Startup Flow** | `#080B0A` native + Compose splash screen with transparent neon-green logo, subtle fade/scale animation (`0.95 → 1.0`), reduced-motion support, init retry state, and auth gating before navigation. | Implemented |
| **Firebase Authentication** | Email/Password login, registration with password policy, password reset email with 60s resend cooldown, `FirebaseConfigValidator`, sanitized `FirebaseAuthErrorMapper`, separated Auth vs. Firestore profile sync with offline queue recovery, concurrent submit `Mutex`, and `AuthStateListener` session resolution. | Implemented *(enable Email/Password provider in Firebase Console)* |
| **Google Sign-In** | Jetpack Credential Manager + Google ID token exchange with Firebase Auth. | Implemented |
| **Logout & Session Isolation** | Separated bottom `Log Out` button on Profile with confirmation dialog; signs out of Firebase, clears Credential Manager state (with timeout guard), wipes account-scoped Room tables & session vault keys, clears in-memory saved/planned caches, and returns to Login. | Implemented |
| **Home Screen** | Minimal task-focused layout with redesigned 16:9 automatic photo carousel cards, neon-green active dots, photo count badge, accessibility status/icons, bookmark, View Details, Directions, and `"View All"` link to Explore. | Implemented |
| **Explore Catalog** | Dedicated catalog with search, category & accessibility filters, sort options, Grid/List layout toggle, **Ask AccessPath** sheet, and **Add Venue** FAB with multi-photo upload. | Implemented |
| **Interactive Maps** | Live Google Maps Compose when `MAPS_API_KEY` is provided; automatic interactive Canvas fallback with safe-area header spacing, search bar, category filters, zoom, pan, recenter, fullscreen mode, and venue clustering when missing. | Implemented *(live tiles require `MAPS_API_KEY`)* |
| **GPS Integration** | Runtime `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` flow using Android `LocationManager` for nearest-venue distance labels, recentering, and Add Venue location selection. | Implemented |
| **Route Navigation** | Hands off selected venue coordinates to external map apps (`geo:` / Google Maps directions URL intent). In-app turn-by-turn routing is not built yet. | Partially Implemented |
| **Smart Automatic Image Carousels** | Reusable `HorizontalPager` carousel (Home cards, Explore/Search cards, Saved cards, Venue Details hero) with 3s right-to-left looping slide, manual swipe, prev/next, Play/Pause, neon-green active dots, counter, static 1-photo mode, `"No photos available."` empty state, preloading, and auto-pause on drag/background/off-screen/Reduced Motion/Settings toggle. | Implemented |
| **Place Details** | Smart photo carousel hero, `"Add Photos"` append flow, `Can I Visit?` suitability card, 7-stage journey breakdown, sensory notes, barrier reporting/verification, reviews, helpful votes, Quick Step Check, and visit planner. | Implemented |
| **Full-Screen Photo Gallery** | Black-background `HorizontalPager` with swipe, pinch/double-tap zoom, counter, prev/next arrows, category badge, description, upload date, Play/Pause slideshow (pauses on zoom/drag), and **Report Photo** dialog (`photo_reports`). | Implemented |
| **Saved, Recently Viewed & Compare** | Standardized safe-area headers, offline bookmarks, chronological **Recently Viewed** history (`Today` / `Yesterday` / `Earlier`, search, remove, clear-history dialog, per-account isolation), side-by-side comparison for up to 3 venues, and visit plans with checklists. | Implemented |
| **Barrier Reporting & Alerts** | Post, confirm, dispute, resolve, and expire temporary barriers across 7 journey stages; dedicated **Alerts** screen sorted by recency with severity badges. | Implemented |
| **Accessibility Passport & Family Mode** | Custom essential/preferred requirement profiles and combined Family Mode requirements driving suitability matching. | Implemented |
| **AI Accessibility Summaries** | OkHttp calls to Gemini REST API when `GEMINI_API_KEY` is set; deterministic local synthesis grounded in venue facts and alerts when offline or unconfigured. | Implemented *(cloud calls require `GEMINI_API_KEY`)* |
| **Dark, Light & High-Contrast Themes** | Default Black & Neon-Green dark mode (`#080B0A` / `#39FF88`), Light mode (`#F7FAF8` / `#087A43`), System mode, and High-Contrast overrides persisted in `SecureVault`. | Implemented |
| **In-App Localization (`en` / `hi`)** | Runtime English/Hindi language toggle using `LocalizedContextWrapper` preserving Activity ownership locals. | Implemented |
| **Responsive Adaptive Layout** | `WindowSizeClass`-style width breakpoints switching from bottom `NavigationBar` on phones to side `NavigationRail` on tablets/foldables (`≥ 600dp`), supporting portrait and landscape. | Implemented |
| **Voice Guidance Preference** | Toggle persisted in `SecureVault` on Profile settings; `TextToSpeech` spoken guidance engine is not wired yet. | Partially Implemented |
| **Push Notifications Preference** | Alerts toggle persisted in `SecureVault` on Profile settings; in-app Alerts screen works, while Firebase Cloud Messaging (FCM) push delivery is not integrated yet. | Partially Implemented |
| **Cloud Photo Upload** | WebP compression, EXIF stripping, Firebase Storage upload (`FirebaseStoragePhotoRepository.kt`), Firestore photo metadata, and `storage.rules` enforcement for user-contributed venue photos. | Implemented *(requires Firebase Storage enabled & rules deployed in Console)* |

---

## Application Screenshots

> **Asset status:** Live runtime screenshots are **not yet committed** to `docs/screenshots/` because this project environment does not provide an Android Emulator or ADB access for screen capture. No placeholder or stock images have been inserted.

When capturing screenshots from a physical device or Android Studio emulator, save them under `docs/screenshots/` using consistent portrait resolution (e.g., `1080×2400`) with personal information removed:

| Planned File | Screen | Focus |
| --- | --- | --- |
| `docs/screenshots/01_splash.png` | Splash Screen | `#080B0A` background, neon-green logo, wordmark, and tagline |
| `docs/screenshots/02_login.png` | Login | `Welcome Back` form, password visibility toggle, auth actions |
| `docs/screenshots/03_signup.png` | Sign Up | Account creation form and live password rules checklist |
| `docs/screenshots/04_home.png` | Home | Minimal search, map card, quick actions, and nearby previews |
| `docs/screenshots/05_explore.png` | Explore | Searchable catalog, filter chips, and Grid/List toggle |
| `docs/screenshots/06_map.png` | Navigate / Map | District map, marker clusters, and selected venue sheet |
| `docs/screenshots/07_place_details.png` | Place Details | AccessMatch suitability verdict and 7-stage journey card |
| `docs/screenshots/08_photo_gallery.png` | Photo Gallery | Full-screen swipeable viewer with pinch-to-zoom |
| `docs/screenshots/09_saved_compare.png` | Saved & Compare | Bookmarks, comparison table, and visit checklists |
| `docs/screenshots/10_alerts.png` | Alerts | Active barrier reports with severity badges |
| `docs/screenshots/11_profile.png` | Profile & Settings | Accessibility Passport, display toggles, and separated `Log Out` |

---

## Accessibility Support

Accessibility is treated as both the product domain and an engineering constraint inside the app itself:

- **Screen Reader Semantics:** Meaningful `contentDescription` strings on icons, images, logos, and navigation controls; `heading()` semantics on screen titles; `LiveRegionMode.Polite` on splash initialization error messages.
- **High-Contrast Mode:** Dedicated `HighContrastDarkColorScheme` (`#030504` bg, `#FFFFFF` text, crisp `#4F6459` borders) and `HighContrastLightColorScheme` (`#FFFFFF` bg, `#050806` text) selectable in Profile settings.
- **Non-Color Status Indicators:** Accessibility verdicts (`Suitable`, `Caution`, `Does Not Meet Essentials`, `Insufficient Info`) and barrier severities combine distinct icons with explicit text labels—never color alone.
- **Touch Target Sizing:** Interactive controls use `48.dp` minimum targets (`minimumInteractiveComponentSize()` / `heightIn(min = 48.dp)`), avoiding sub-48dp clickable overrides.
- **Typography & Scaling:** Local bundled `Plus Jakarta Sans` and `Inter` fonts (`app/src/main/res/font/`) sized in `sp` with layout resilience verified in test definitions at `200%` font scale on narrow (`340dp`) screens.
- **Reduced Motion:** `AccessPathTheme` observes both the system `ANIMATOR_DURATION_SCALE` setting and the in-app Reduced Motion toggle to disable or shorten splash, crossfade, and `NavHost` transitions.
- **Brand Color Contrast:** Dark theme primary neon-green buttons (`#39FF88`) pair with dark foreground text (`#051A0D`) rather than white text.
- **Clear Error & Validation Messaging:** Inline validation for email, password rules, confirm password, and explicit Firebase configuration messages when backend files are absent.
- **AccessMatch Evaluation:** `CanIVisitEngine` marks critical unmet essentials and active critical barriers separately from general review averages so visitors can assess risk transparently.
- **Important note:** Formal end-to-end TalkBack audits, Switch Access testing, and full WCAG compliance certification have **not** been executed on physical hardware yet; no formal certification is claimed.

---

## Technology Stack

Exact versions verified from `gradle/libs.versions.toml` and `app/build.gradle.kts`:

| Category | Technology | Version / Details | Purpose |
| --- | --- | --- | --- |
| **Platform & Build** | Android Gradle Plugin / Gradle | AGP `9.1.1`, `minSdk 24`, `targetSdk 36`, `compileSdk 36.1` | Android app compilation and packaging |
| **Language** | Kotlin | `2.2.10` | Exclusive application language |
| **UI Framework** | Jetpack Compose + Material 3 | Compose BOM `2024.09.00` | Declarative UI, adaptive layouts, dark/light/high-contrast theming |
| **Icons & Typography** | Material Icons Core/Extended + Local TTF Fonts | Bundled `Plus Jakarta Sans` & `Inter` | Consistent iconography and offline font rendering |
| **Splash Screen** | AndroidX Core SplashScreen | `1.2.0` | Native `#080B0A` launch handoff with transparent logo |
| **Navigation** | Navigation Compose | `2.8.9` | 5-tab navigation host and secondary detail/gallery/alerts routes |
| **State Management** | Lifecycle ViewModel + `StateFlow` | Lifecycle `2.8.7`, Coroutines `1.10.2` | MVVM reactive UI state with `collectAsStateWithLifecycle` |
| **Local Database** | Room (Runtime, KTX, KSP Compiler) | Room `2.7.0`, KSP `2.3.5` | Offline-first SQLite storage (`accesspath_local.db`, schema v2) |
| **Security Storage** | Android Keystore (`AES/GCM/NoPadding`) | `SecureVault.kt` | Encrypted local preferences & session metadata |
| **Authentication** | Firebase Auth + Credential Manager + Google ID | Firebase BOM `34.17.0`, Credentials `1.5.0`, Google ID `1.1.1` | Email/Password, Password Reset, and Google Sign-In |
| **Cloud Database & Storage** | Cloud Firestore + Firebase Storage | Firebase BOM `34.17.0` | Cloud sync (`firestore.rules`), WebP photo uploads (`storage.rules`) |
| **Maps & Location** | Maps Compose, Play Services Maps/Places, `LocationManager` | Maps Compose `6.4.1`, Play Services Maps `19.0.0`, Places `4.1.0`, Location `21.3.0` | Live map rendering (with Canvas fallback) & GPS distance/recenter |
| **Networking & AI** | OkHttp + `org.json` | OkHttp `4.10.0` | Optional Gemini REST API calls with offline synthesis fallback |
| **Image Loading** | Coil Compose | `2.7.0` | Efficient image loading in cards and gallery |
| **Build Config / Secrets** | Secrets Gradle Plugin + Google Services Plugin | Secrets `2.0.1`, Google Services `4.5.0` | Injects `.env` keys into `BuildConfig`, manifest placeholders & `google-services` |
| **Testing** | JUnit 4, Robolectric, Compose UI Test | JUnit `4.13.2`, Robolectric `4.16.1`, Coroutines Test `1.10.2` | Local JVM unit, database migration, auth, and Compose UI tests |

> **Not currently used:** Flutter, React Native, Retrofit, Moshi, DataStore, CameraX, Firebase Realtime Database, Firebase Cloud Messaging, and Firebase App Check are **not** active dependencies in `app/build.gradle.kts`.

---

## System Architecture

AccessPath follows a clean **MVVM + Repository** architecture separating Compose UI, state management, domain rules, local persistence, encrypted preferences, and remote services.

```mermaid
flowchart TB
    User([User]) --> UI

    subgraph Presentation["Presentation Layer (Jetpack Compose + Material 3)"]
        Main[MainActivity\nSplash handoff + LocalizedContextWrapper]
        UI[Screens & Reusable Components\nSplash, Auth, Home, Explore, Map, Saved, Profile, Detail, Gallery, Alerts]
    end

    subgraph State["State Management & Navigation"]
        VM[AccessPathViewModel\nStateFlow + viewModelScope]
        Nav[AccessPathApp\nCrossfade Auth Gate + 5-Tab NavHost]
    end

    subgraph Domain["Domain & Scoring Logic"]
        Engine[CanIVisitEngine\nSuitability + Barrier Checks]
        Models[Models\nPlace, Review, BarrierReport, AccessibilityPassport]
    end

    subgraph Data["Data & Security Layer"]
        Repo[AccessPathRepository & UserProfileRepository]
        AuthRepo[AuthRepository]
        Vault[SecureVault\nAndroid Keystore AES-256-GCM]
        RoomDB[(Room SQLite v2\naccesspath_local.db)]
        AI[GeminiAiService\nOkHttp + Offline Fallback]
    end

    subgraph External["External & Device Services"]
        FBAuth[Firebase Auth\n+ Credential Manager]
        Firestore[(Cloud Firestore\nfirestore.rules)]
        GPS[Android LocationManager\n+ Google Maps Compose / Canvas Fallback]
        Gemini[Gemini REST API\ngemini-2.5-flash / 1.5-flash]
    end

    Main --> Nav --> UI
    UI -->|Events / Actions| VM
    VM -->|StateFlow| UI
    VM --> Engine
    VM --> Repo
    VM --> AuthRepo
    VM --> Vault
    Repo --> RoomDB
    Repo --> Firestore
    Repo --> AI
    AuthRepo --> FBAuth
    AuthRepo --> Vault
    AuthRepo --> RoomDB
    AuthRepo --> Firestore
    UI --> GPS
    AI --> Gemini
```

### Architectural Notes
- **Data flow:** Unidirectional—screens observe immutable `StateFlow` snapshots via `collectAsStateWithLifecycle()` and dispatch events into `AccessPathViewModel`.
- **Authentication & recovery flow:** `AuthRepository` coordinates `AuthGateway` (`FirebaseAuthGateway`), `FirebaseConfigValidator`, and `FirebaseAuthErrorMapper`, resolving Firebase Auth before leaving `SPLASH`. During Email/Password registration and Google Sign-In, Firebase Auth creation is separated from Firestore `private_profile/main` persistence; if Firestore profile creation fails offline, the authenticated session is preserved and `retryPendingProfileSync()` retries automatically once synced.
- **Offline-first persistence:** Reads and writes hit Room immediately; Firestore and Storage sync methods run against the named Firestore database (`R.string.firestore_database_id`) and Storage bucket when an authenticated Firebase session is active.
- **Error handling:** Missing config keys, disabled Email/Password sign-in providers (`ERROR_OPERATION_NOT_ALLOWED`), missing `MAPS_API_KEY`, or missing `GEMINI_API_KEY` never crash the app—auth surfaces explicit recovery diagnostics without secret leakage, the map uses an interactive Canvas fallback, and AI summaries fall back to deterministic evidence synthesis.
- **Context safety:** `MainActivity` wraps resources in `LocalizedContextWrapper` and explicitly provides `LocalActivityResultRegistryOwner` and `LocalOnBackPressedDispatcherOwner` so permission launchers and `BackHandler` stay intact during in-app English/Hindi switching.

---

## Application Workflow

### Cold Launch, Authentication & Logout Flow

```mermaid
flowchart TD
    Launch([App Launch]) --> NativeSplash[Native Splash Screen\n#080B0A + Logo]
    NativeSplash --> ComposeSplash[Compose SplashScreen\nFade + Scale 0.95 to 1.0]
    ComposeSplash --> InitFB[Initialize Firebase & Check Session]

    InitFB -->|Unexpected Init Error| Retry[Show Retry Button on Splash]
    Retry --> InitFB

    InitFB -->|Authenticated Session| Home[Home Tab\n5-Tab Adaptive Shell]
    InitFB -->|Unauthenticated / No Config| Login[Login Screen\nWelcome Back]

    Login --> EmailLogin[Email / Password Sign In]
    Login --> GoogleLogin[Continue with Google\nif configured]
    Login --> SignUp[Sign Up Screen]
    Login --> Forgot[Forgot Password Screen]

    SignUp --> CreateAcct[Firebase Registration\n+ Display Name]
    Forgot --> ResetMail[Firebase Reset Email\n+ 60s Cooldown]
    ResetMail --> Login

    EmailLogin -->|Success| Home
    GoogleLogin -->|Success| Home
    CreateAcct -->|Success| Home

    Home --> Explore[Explore Catalog\nFilters / Ask / Add Place]
    Home --> Map[Navigate / Map\nGPS / Clusters / Directions]
    Home --> Saved[Saved & Compare\nVisit Checklists]
    Home --> Alerts[Alerts Screen\nActive Barriers]
    Home --> Profile[Profile & Settings\nPassport / Theme / Language]

    Explore --> Detail[Place Details\nCan I Visit? / Gallery / Barriers]
    Map --> Detail
    Saved --> Detail
    Alerts --> Detail

    Profile --> LogoutDialog[Log out of AccessPath?\nConfirmation Dialog]
    LogoutDialog -->|Confirm| SignOut[Firebase Sign Out\n+ Clear Vault & Room Data]
    SignOut --> Login
```

### Accessibility Matching (`CanIVisitEngine`) Flow

```mermaid
flowchart LR
    Passport[Active Passport / Family Mode\nEssential & Preferred Needs] --> Engine[CanIVisitEngine]
    Venue[Venue Amenities &\nSensory Details] --> Engine
    Barriers[Active Community\nBarrier Reports] --> Engine
    Reviews[5-Category\nAccessibility Reviews] --> Engine

    Engine --> Verdict{Evaluate Essentials\n& Critical Barriers}
    Verdict -->|Critical barrier or unmet essential| Fail[Does Not Meet Essentials\n+ Smart Alternatives]
    Verdict -->|Missing verified data| Unknown[Insufficient Info\n+ Prompt Verification]
    Verdict -->|Essentials met, minor caution| Caution[Suitable with Caution]
    Verdict -->|All essentials met| Pass[Suitable Match]
```

---

## Firebase Integration

AccessPath integrates **Firebase Authentication**, **Cloud Firestore** (named database), and **Firebase Cloud Storage** (via Firebase BOM `34.17.0`).

| Service | Status in Repository | Role |
| --- | --- | --- |
| **Firebase Authentication** | Integrated (`AuthRepository.kt`, `AuthGateway.kt`, `FirebaseConfigValidator.kt`) | Email/Password login & registration, password reset emails, Google Sign-In via Credential Manager, session tracking, error mapping, and account deletion. |
| **Cloud Firestore** | Integrated (`FirestoreSyncRepository.kt`, `firestore.rules`, `firebase-blueprint.json`) | Owner-isolated user profiles, preferences, bookmarks, visit plans, and authenticated community venues, photos, photo reports, reviews, and barrier reports. |
| **Firebase Cloud Storage** | Integrated (`FirebaseStoragePhotoRepository.kt`, `VenuePhotoProcessor.kt`, `storage.rules`) | Compressed WebP venue accessibility photograph uploads (max 10 photos, 10 MB each, EXIF stripped). |
| **Firebase Realtime Database** | Not integrated | Not used. |
| **Firebase Cloud Messaging (FCM)** | Not integrated | Not used (alerts screen uses Room/Firestore state; notification toggle is local preference only). |
| **Firebase App Check** | Commented out in Gradle | Not active in this build. |

### Configuration Status in This Workspace
This workspace is connected to Firebase project **`gen-lang-client-0105447914`** for Android package `com.aistudio.accesspath.trkqmn`:
- `app/google-services.json` **is present** with matching `package_name` and debug `SHA-1` certificate hash.
- `app/src/main/res/values/firebase_applet_config.xml` **is present** and configures the named Firestore database ID (`R.string.firestore_database_id`).
- `processDebugGoogleServices` injects `project_id`, `google_app_id`, `google_api_key`, and `default_web_client_id`, enabling **Google Sign-In**.
- **Action needed in Firebase Console for live Email/Password Sign-Up:** Under *Firebase Console → Project `gen-lang-client-0105447914` → Authentication → Sign-in method*, **enable the Email/Password provider**. While disabled, Firebase returns `ERROR_OPERATION_NOT_ALLOWED` (`RecaptchaAction(action=signUpPassword)`); the app catches this, explains the Console setting, and offers immediate **Continue with Google** or retry.

### Deploying / Re-configuring Firebase
1. In **Firebase Console** (`gen-lang-client-0105447914`, or your own cloned Firebase project for package `com.aistudio.accesspath.trkqmn`), ensure both **Email/Password** and **Google** providers are enabled under *Authentication → Sign-in method*.
2. Deploy Firestore and Storage security rules using Firebase CLI:
   ```bash
   firebase deploy --only firestore:rules,storage
   ```
3. If targeting your own Firebase project, register your debug/release **SHA-1** and **SHA-256** fingerprints, replace `app/google-services.json`, and update `app/src/main/res/values/firebase_applet_config.xml` with your Firestore database ID.

---

## Database Structure

AccessPath uses **two complementary stores**: **Cloud Firestore** for authenticated cloud sync and **Room SQLite (`accesspath_local.db`, v2)** for fast offline-first persistence.

### 1. Cloud Firestore Collections (from `firebase-blueprint.json` & `firestore.rules`)

| Collection Path | Access Control | Key Fields |
| --- | --- | --- |
| `/users/{userId}/private_profile/{docId}` | Owner read/write (`request.auth.uid == userId`) | `userId`, `fullName`, `email`, `phone`, `location`, `bio`, `avatarIndex`, `preferredProfileId`, `createdAt`, `updatedAt` |
| `/users/{userId}/accessibility_preferences/{docId}` | Owner read/write | `userId`, `activeProfileId`, `essentialRequirements[]`, `preferredRequirements[]`, `familyModeEnabled`, `minimizeLocationCollection`, `shareProfileInReviews`, `hidePersonalChecklistNotes`, `preferredLanguage`, `createdAt`, `updatedAt` |
| `/users/{userId}/bookmarks/{placeId}` | Owner read/create/delete (`update: false`) | `userId`, `placeId`, `createdAt` |
| `/users/{userId}/visit_plans/{placeId}` | Owner read/write | `userId`, `placeId`, `plannedDateLabel`, `notes`, `checklistItems[]`, `createdAt`, `updatedAt` |
| `/community_venues/{venueId}` | Authenticated read/create; author update/delete | `authorUid`, `name`, `category`, `address`, `neighborhood`, `description`, `openingHours`, `lat`, `lng`, `supportedTags[]`, `amenityDetails[]`, `city`, `state`, `pinCode`, `contactPhone`, `website`, `coverPhotoId`, `photoCount`, `accessibilityFeatures`, `potentialBarriersNote`, `verificationStatus`, `createdAt`, `updatedAt` |
| `/community_venues/{venueId}/photos/{photoId}` | Authenticated read/create (`moderationStatus == 'pending'`); uploader update/delete | `venueId`, `storagePath`, `downloadUrl`, `category`, `description`, `uploadedBy`, `uploaderName`, `displayOrder`, `isCover`, `moderationStatus`, `uploadedAt` |
| `/photo_reports/{reportId}` | Authenticated read/create | `reporterUid`, `venueId`, `photoId`, `reason`, `details`, `createdAt` |
| `/community_reviews/{reviewId}` | Authenticated read/create; author edit or ±1 `helpfulCount` | `authorUid`, `placeId`, `authorDisplayName`, `authorRole`, `stepFreeRating`..`wayfindingRating` (`1..5`), `comment`, `helpfulCount`, `createdAt`, `updatedAt` |
| `/barrier_reports/{reportId}` | Authenticated read/create; terminal lock once `RESOLVED` | `authorUid`, `placeId`, `stageId`, `title`, `description`, `severityName`, `statusName`, `confirmationsCount`, `disputesCount`, `expiresAtMillis`, `createdAt`, `updatedAt` |

### 2. Local Room Database Tables (`accesspath_local.db`, schema v2)

| Table Name | Primary Key | Purpose |
| --- | --- | --- |
| `bookmarked_places` | `placeId` | Offline bookmarked venue IDs and timestamps |
| `user_places` | `id` | User-submitted venues with JSON-encoded amenities, sensory details, and requirements |
| `user_reviews` | `id` | User-submitted 5-category accessibility reviews |
| `helpful_review_marks` | `reviewId` | Local helpful-vote deltas and toggle state |
| `barrier_reports` | `id` | Active and historical barrier reports with expiry metadata |
| `saved_visit_plans` | `placeId` | Offline date labels, notes, and JSON checklist items |
| `user_profile_state` | `id` (`"primary_user"`) | Cached profile metadata and contribution counts |
| `accessibility_passport_state` | `id` (`"primary_passport"`) | Serialized passport profiles and privacy controls |
| `cached_ai_summaries` | `placeId` | Cached AI/deterministic summaries keyed by profile context |

### Entity Relationship Diagram

```mermaid
erDiagram
    USER ||--o| PRIVATE_PROFILE : owns
    USER ||--o| ACCESSIBILITY_PREFERENCES : configures
    USER ||--o{ BOOKMARK : saves
    USER ||--o{ VISIT_PLAN : plans
    USER ||--o{ COMMUNITY_VENUE : submits
    USER ||--o{ COMMUNITY_REVIEW : writes
    USER ||--o{ BARRIER_REPORT : reports

    COMMUNITY_VENUE ||--o{ COMMUNITY_REVIEW : receives
    COMMUNITY_VENUE ||--o{ BARRIER_REPORT : tracks
    COMMUNITY_VENUE ||--o{ BOOKMARK : referenced_by
    COMMUNITY_VENUE ||--o{ VISIT_PLAN : targeted_by

    COMMUNITY_VENUE {
        string venueId PK
        string authorUid
        string name
        string category
        number lat
        number lng
    }
    COMMUNITY_REVIEW {
        string reviewId PK
        string placeId FK
        string authorUid
        int stepFreeRating
        int liftsRating
        int washroomsRating
        int seatingRating
        int wayfindingRating
        int helpfulCount
    }
    BARRIER_REPORT {
        string reportId PK
        string placeId FK
        string stageId
        string severityName
        string statusName
        int confirmationsCount
        int disputesCount
        int expiresAtMillis
    }
```

### Sanitized Sample Barrier Report Document
```json
{
  "authorUid": "sanitized_uid_example",
  "placeId": "place_11",
  "stageId": "lifts",
  "title": "Main lobby lift temporarily out of service",
  "description": "Maintenance crew on site; east service elevator remains available with staff assistance.",
  "severityName": "CRITICAL",
  "statusName": "ACTIVE",
  "confirmationsCount": 1,
  "disputesCount": 0,
  "expiresAtMillis": 1766320000000
}
```

---

## Project Structure

Generated directly from the workspace layout (excluding build outputs, caches, and keystores):

```text
AccessPath/
├── app/
│   ├── build.gradle.kts                  # App config, SDK versions, signing, dependencies
│   ├── google-services.json              # Provisioned Firebase Android config (gen-lang-client-0105447914)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml       # Permissions, Maps meta-data, FileProvider, splash theme
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt       # Native splash handoff, edge-to-edge, LocalizedContextWrapper
│       │   │   ├── data/
│       │   │   │   ├── AccessPathRepository.kt
│       │   │   │   ├── GeminiAiService.kt
│       │   │   │   ├── SamplePlacesData.kt
│       │   │   │   ├── UserProfileRepository.kt
│       │   │   │   ├── local/            # Room DB, DAO, Entities, MIGRATION_1_2
│       │   │   │   └── remote/           # FirestoreSyncRepository, FirebaseStoragePhotoRepository, VenuePhotoProcessor, FirestoreErrorHandler
│       │   │   ├── model/                # Domain models, CanIVisitEngine, City/Passport/Photo models
│       │   │   ├── security/
│       │   │   │   └── SecureVault.kt    # Android Keystore AES-256-GCM preferences & pending sync vault
│       │   │   └── ui/
│       │   │       ├── AccessPathApp.kt  # Auth Crossfade gate + 5-tab adaptive NavHost
│       │   │       ├── AccessPathViewModel.kt
│       │   │       ├── auth/             # AuthRepository, AuthGateway, FirebaseConfigValidator
│       │   │       ├── components/       # Cards, photo carousels, uploader, map, dialogs, shared controls
│       │   │       ├── screens/          # Splash, Auth, Home, Explore, Map, Saved, RecentlyViewed, Profile, Detail, Gallery, Alerts
│       │   │       └── theme/            # Color, Type, DesignTokens, Theme (Dark/Light/HC)
│       │   └── res/
│       │       ├── drawable/             # Transparent logo, splash/launcher layers, sample venue photos
│       │       ├── font/                 # Bundled plus_jakarta_sans.ttf & inter.ttf
│       │       ├── mipmap-*/             # Adaptive, round, monochrome, and density launcher icons
│       │       ├── values/               # colors.xml, firebase_applet_config.xml, strings.xml, themes.xml
│       │       ├── values-hi/            # Hindi localization strings
│       │       └── xml/                  # backup_rules, data_extraction_rules, file_paths, network_security_config
│       ├── test/java/com/example/        # Auth, UI, layout/recently-viewed, venue photo/carousel, Robolectric & unit tests
│       └── androidTest/java/com/example/ # Android template instrumentation test
├── gradle/libs.versions.toml             # Centralized version catalog
├── firebase-blueprint.json               # Firestore schema blueprint
├── firestore.rules                       # Zero-trust Firestore security rules
├── storage.rules                         # Firebase Cloud Storage image upload & ownership rules
├── firestore.test.js                     # Firestore rules test suite
├── firebase.json                         # Firebase CLI configuration
├── .env.example                          # Placeholder API keys template
├── build.gradle.kts                      # Root Gradle build script
├── settings.gradle.kts                   # Project name ("AccessPath") and repositories
└── README.md
```

---

## Installation and Setup

### 1. Prerequisites
- **Android Studio** (recent release supporting **AGP `9.1.1`** and **Kotlin `2.2.10`**)
- **JDK 11+** (compile options target Java 11)
- **Android SDK** with **API 36.1** (`compileSdk 36`, minor level `1`) installed and `minSdk 24` device/emulator
- *(Optional)* **Firebase CLI** & **Node.js** for deploying/testing `firestore.rules`

### 2. Clone the Repository
```bash
git clone <repository-url>
cd AccessPath
```

### 3. Configure Environment Keys & Firebase
1. Copy `.env.example` to `.env` (git-ignored) and fill in optional keys if testing live Maps or Gemini summaries:
   ```properties
   GEMINI_API_KEY=your_gemini_api_key
   MAPS_API_KEY=your_android_restricted_maps_api_key
   ```
   Restrict `MAPS_API_KEY` in Google Cloud Console to package `com.aistudio.accesspath.trkqmn` plus your SHA-1 fingerprint.
2. Add your `app/google-services.json` from Firebase Console (see [Firebase Integration](#firebase-integration)) to enable live Email/Password Auth, Password Reset, Google Sign-In, and Cloud Firestore sync.

### 4. Build and Run
Open the project in Android Studio and click **Run**, or use the Gradle wrapper from the repository root:

```bash
# Build debug APK
./gradlew :app:assembleDebug

# Compile unit tests
./gradlew :app:compileDebugUnitTestKotlin

# Run local JVM / Robolectric unit tests (requires internet on first run if Robolectric jars are not cached)
./gradlew :app:testDebugUnitTest
```

### 5. Release Build Notes
`app/build.gradle.kts` reads signing credentials from environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) with key alias `upload`. Do **not** commit keystores or signing passwords.

---

## Environment Configuration

| Variable / File | Location | Required? | Purpose |
| --- | --- | --- | --- |
| `app/google-services.json` | `app/` | Provisioned (`gen-lang-client-0105447914`) | Connects app to Firebase Auth, Firestore, and Storage |
| `firebase_applet_config.xml` | `app/src/main/res/values/` | Provisioned | Supplies the named Cloud Firestore `firestore_database_id` |
| `default_web_client_id` | Generated by `google-services` | Provisioned | Enables Credential Manager Google Sign-In |
| `MAPS_API_KEY` | `.env` → `BuildConfig` & Manifest | Optional | Enables live Google Maps tiles & Places; falls back to Canvas map |
| `GEMINI_API_KEY` | `.env` → `BuildConfig` | Optional | Enables Gemini cloud summaries; falls back to offline synthesis |

---

## Security and Privacy

### Implemented Protections
- **Zero-Trust Firestore & Storage Rules (`firestore.rules`, `storage.rules`):** Default-deny catch-all (`allow read, write: if false`); owner-only isolation under `/users/{userId}/*`; strict field allowlists, type/length validation, `request.time` timestamp checks, immutable `authorUid`/`createdAt`, ±1 `helpfulCount` delta enforcement, terminal status locking once a barrier report is `RESOLVED`, and authenticated image type/size (`<= 10 MB`) rules for venue photos.
- **Encrypted Local Preferences (`SecureVault.kt`):** Uses hardware-backed **Android Keystore (`AES/GCM/NoPadding`, 256-bit key)** to encrypt language, theme, city, guest state, recent searches, pending profile sync keys, and display preferences.
- **Database Secure Deletion:** Room opens with `PRAGMA secure_delete = ON` so deleted rows are overwritten in SQLite pages.
- **Network & Backup Hardening:** `AndroidManifest.xml` enforces `android:allowBackup="false"` and `android:usesCleartextTraffic="false"` with explicit `network_security_config.xml`.
- **Clean Session Logout:** `AuthRepository.signOut()` signs out of Firebase, clears Credential Manager state (with timeout safety), deletes account-scoped Room data via `clearAccountScopedData()`, clears session vault secrets (while preserving device display/language preferences), and resets ViewModel transient/saved/planned state before navigating back to Login.
- **No Plaintext Password Storage or Secret Logging:** Passwords pass directly to Firebase Auth without trimming or persistence; `FirebaseConfigValidator` and `FirebaseAuthErrorMapper` never log API keys, ID tokens, or credentials.
- **PII Minimization:** `GeminiAiService` omits reviewer names from prompts; `AccessibilityPassport` exposes user-controlled privacy toggles (`minimizeLocationCollection`, `shareProfileInReviews`, `hidePersonalChecklistNotes`); `VenuePhotoProcessor` strips EXIF/GPS tags before photo upload.
- **Least-Privilege Runtime Permissions:** Location (`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`) and Camera (`CAMERA`) permissions are requested only when explicitly invoked, and gallery multi-selection uses Android's zero-permission Photo Picker.

### Known Security Limitations
- **Client-side `GEMINI_API_KEY`:** As noted inside `GeminiAiService.kt`, direct `BuildConfig.GEMINI_API_KEY` usage is intended only for local development testing. Production builds should proxy Gemini requests through an authenticated backend service with rate limiting.
- **App Check not enabled:** Firebase App Check dependencies are currently commented out in `app/build.gradle.kts`.
- **Email/Password Provider & Emulator Rules Pending Live Test:** Google Sign-In is configured in `google-services.json`, while the **Email/Password** provider in Firebase Console (`gen-lang-client-0105447914`) must be enabled by the project owner, and `@firebase/rules-unit-testing` requires Node dependencies + Firebase Emulator Suite to execute `firestore.test.js`.

---

## Testing and Performance

Verification status reported from the current workspace (**51 / 51 JVM & Robolectric tests passing**, zero failures):

| Test Category | Test Suite / Check | Status |
| --- | --- | --- |
| **App Compilation** | `compile_applet` (`assembleDebug` pipeline) | **Passed** cleanly |
| **Authentication & Registration Audit** | `AuthRegistrationAuditTest.kt` (`10 / 10` tests: resource/missing-key validation, form validation, trimmed signup + password preservation, all 11 Firebase SDK error codes + `ERROR_OPERATION_NOT_ALLOWED` retry recovery, partial Firestore failure sync retry, double-submit `Mutex`, session restore/logout cleanup, `320dp` & `768dp` layouts) | **Passed** (`10/10`) |
| **Core Compose UI & Accessibility Tests** | `AccessPathUiTest.kt` (`13 / 13` tests: Splash, Login, SignUp banner, Forgot Password, 5-tab/rail switching, Add & Rate venue, Place Detail, invalid coords, empty search, `200%` font scale dark mode) | **Passed** (`13/13`) |
| **Layout, Map, Saved & Recently Viewed Tests** | `LayoutAndRecentlyViewedTest.kt` (`8 / 8` tests: `320dp` & `768dp` Map headers, Saved search/empty/undo states, chronological Recently Viewed grouping, per-account history isolation & clear dialog) | **Passed** (`8/8`) |
| **Multi-Photo & Carousel Tests** | `VenuePhotoAndCarouselTest.kt` (`6 / 6` tests: 15 venue categories, tri-state `Unknown` defaults, cover-first/flagged filtering, single/multi/empty carousel controls) | **Passed** (`6/6`) |
| **Domain Logic & Room Migration Tests** | `ExampleRobolectricTest.kt` (`13 / 13` tests) & `ExampleUnitTest.kt` (`1 / 1` test) | **Passed** (`14/14`) |
| **Firestore Security Rules Tests** | `firestore.test.js` | **Not Executed** (`@firebase/rules-unit-testing` / Firebase Emulator Suite not installed locally) |
| **Live Firebase Email/Password Network & Device Tests** | Physical device or Android Emulator (`adb` / TalkBack / live Firebase Console `createUserWithEmailAndPassword`) | **Blocked / Not Executed** (no Android Emulator/ADB in container; Email/Password provider disabled in Firebase Console for `gen-lang-client-0105447914`) |
| **Performance Benchmarks** | Startup time, frame drops, memory profiling | Not measured yet |

---

## Challenges and Solutions

| Challenge | Root Cause | Solution Implemented |
| --- | --- | --- |
| **Crash after in-app locale wrapping** | Wrapping `LocalContext` caused `rememberLauncherForActivityResult` to throw `IllegalStateException: No ActivityResultRegistryOwner was provided`. | Created `LocalizedContextWrapper` extending `ContextWrapper` and explicitly provided `LocalActivityResultRegistryOwner` and `LocalOnBackPressedDispatcherOwner` in `MainActivity.kt`. |
| **Average ratings hiding critical obstacles** | A single average score could rate a venue 4.5+ even when its only lift was broken. | Built `CanIVisitEngine` to evaluate essential requirements and active `CRITICAL` barriers first, surfacing `DOES_NOT_MEET_ESSENTIALS` with smart alternatives instead of hiding risk. |
| **Seamless cold-launch splash without white flash** | Default light window theme and unaligned native/Compose splash layers caused flashing or jarring transitions. | Switched `Theme.AccessPath` to a dark parent with `#080B0A` `windowBackground`, created a smooth transparent-alpha neon-green logo asset, matched the native splash icon canvas (`66dp` inside `108dp`), and handed off smoothly to the animated Compose `SplashScreen`. |
| **Preventing premature Home/Login flashes** | Launching straight into `MAIN_APP` or `SIGN_IN` risked flashing the wrong screen before Firebase resolved session state. | Added `AuthEntryDestination.SPLASH` + `StartupAuthState`, awaited Firebase's initial `AuthStateListener` callback (bounded with `withTimeoutOrNull`), guarded one-shot splash completion in `AuthRepository`, and disabled Back-to-Home bypass on root Login. |
| **Map usability without an API key** | Running the app without `MAPS_API_KEY` would otherwise show a blank grey map box. | Implemented a dual-mode `InteractiveVenuesMap` that mounts Google Maps Compose when a key is present and falls back to an interactive zoomable/pannable Canvas district map otherwise. |
| **Preventing cross-account local data leaks** | Switching accounts on a shared device could expose cached bookmarks, visit plans, or searches. | `AuthRepository.signOut()` invokes `dao?.clearAccountScopedData()`, clears session vault keys, and resets ViewModel transient caches before returning to Login. |

---

## Future Enhancements

### Short-Term
- [ ] Enable the **Email/Password** sign-in provider in Firebase Console (`gen-lang-client-0105447914` → Authentication → Sign-in method) and complete live device testing for registration, login, and Google Sign-In.
- [ ] Deploy `firestore.rules` and `storage.rules` and verify live Firebase Cloud Storage photo uploads on a physical device or emulator.
- [ ] Capture and commit real device/emulator screenshots in `docs/screenshots/`.
- [ ] Install Firebase Emulator / `@firebase/rules-unit-testing` in CI to execute `firestore.test.js`.

### Medium-Term
- [ ] Wire Android `TextToSpeech` to the existing **Voice Guidance** toggle for spoken accessibility summaries and map announcements.
- [ ] Integrate **Firebase Cloud Messaging (FCM)** for real-time barrier outage push alerts matching the existing Alerts preference toggle.
- [ ] Move Gemini summary requests behind an authenticated backend proxy and enable **Firebase App Check**.
- [ ] Add community moderation workflows and verified accessibility reviewer badges.

### Long-Term
- [ ] In-app step-free turn-by-turn route planning (accounting for curb cuts, slopes, and active barriers).
- [ ] Offline downloadable vector map regions for low-connectivity travel.
- [ ] Indoor navigation cues for transit hubs, hospitals, and large civic venues.
- [ ] Accessible public transport integration (elevator status feeds and low-floor vehicle info).
- [ ] Image-assisted accessibility checks (detecting stairs, narrow doors, or missing ramps) and quick emergency assistance shortcuts.

---

## Contributing

Contributions that improve accessibility, reliability, or documentation are welcome:

1. Fork the repository.
2. Create a feature branch (`git checkout -b feature/your-feature-name`).
3. Keep changes focused and preserve accessibility conventions (`48.dp` touch targets, `contentDescription` labels, non-color indicators).
4. Run compilation and tests before opening a PR:
   ```bash
   ./gradlew :app:assembleDebug
   ./gradlew :app:testDebugUnitTest
   ```
5. Submit a pull request describing what changed, why, and how you tested it (including screenshots for UI updates).

---

## Author

**Arshil Anwar**
- GitHub: [github.com/ARSHIL20](https://github.com/ARSHIL20)

---

## License

No `LICENSE` file is currently included in this repository. All rights remain reserved by the author unless a license is explicitly added.
