# AccessPath 2.0 — Project Walkthrough & PRD

## 1. Executive Summary & Overview
**AccessPath** is an advanced, production-grade Android application built with **Kotlin** and **Jetpack Compose** following Material Design 3 guidelines. It empowers visitors and people with diverse accessibility needs to evaluate, explore, navigate, and verify venues in **San Francisco, CA** and **Prayagraj, Uttar Pradesh**. 

---

## 2. Core Features & Navigation Architecture
AccessPath follows a clean 4-destination navigation architecture:
1. **Explore (Home):** Dual-city selector, search bar with recent searches, category filter chips (Step-Free, Accessible Washrooms, Hearing Loop, Quiet Zones, etc.), sorting options, and adaptive venue card grid with live access match scores.
2. **Map:** Interactive venue map supporting multi-city coordinates, custom canvas fallback, and location filtering.
3. **Saved:** Bookmarked venues, side-by-side comparison matrix (up to 3 venues), recently viewed history, and offline visit planning checklists.
4. **Profile:** Account session (Google Sign-In via Credential Manager + Guest mode), Accessibility Passport & Multi-Profile Family Mode, appearance mode (system/dark/light), localization (`en` / `hi`), privacy preferences, and scoring guides.

---

## 3. Tech Stack & Architecture
- **Language:** Kotlin 2.2.10
- **UI Framework:** Jetpack Compose (Material Design 3, Window Size Classes for compact, medium, and expanded layouts)
- **Architecture:** MVVM (Model-View-ViewModel) with StateFlow / StateFlowWithLifecycle, Clean Repository pattern
- **Local Persistence:** Room Database with KSP annotation processing
- **Cloud Persistence & Auth:** Firebase Firestore with zero-trust security rules + Google Sign-In via Jetpack Credential Manager
- **Security & Encryption:** `SecureVault` utilizing Android Keystore AES-256-GCM encryption for local tokens and preferences
- **Testing:** JUnit 4 + Robolectric UI/Unit test suites (`AccessPathUiTest.kt`)

---

## 4. Security & Hardening Summary
- **Zero-Trust Firestore Rules:** Strict authentication and data validation rules enforced at the database level.
- **Credential Security:** No hardcoded secrets or API keys. Secrets managed securely via AI Studio Secrets Panel and injected via `BuildConfig`.
- **Encrypted Local Vault:** Sensitive user tokens and preferences encrypted at rest via Android Keystore (`SecureVault`).
- **Data Privacy:** Explicit privacy toggle controls for location minimisation and profile sharing in reviews.
