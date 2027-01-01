# BEYOND — A Multiverse Saga Watch Companion

**BEYOND** is a native Android application built with **Kotlin, Jetpack Compose, and Material 3 Expressive** to help viewers discover, prepare for, and track the full Marvel multiverse leading up to *Avengers: Secret Wars* (scheduled for December 17, 2027).

> **Disclaimer:** BEYOND is an unofficial fan-made companion. It is not affiliated with, endorsed by, or connected to Marvel Studios, Marvel Entertainment, or The Walt Disney Company.
>
> **TMDB Attribution:** This product uses the TMDB API but is not endorsed or certified by TMDB.

---

## Key Capabilities

- **Curated 2027 Multiverse Catalogue (`catalog_screen.json`, `catalog_comics.json`)**: 62 researched screen productions across MCU Phases 1–6 (including *The Fantastic Four: First Steps*, *Spider-Man: Brand New Day*, *VisionQuest*, *Avengers: Doomsday*, and upcoming *Avengers: Secret Wars*), Fox X-Men & Deadpool, Raimi & Webb Spider-Man, Sony Spider-Man Universe, and animated multiverse titles—plus 8 Secret Wars comic source arcs tracked separately so they never inflate screen stats.
- **Separate Relevance Tiers & Evidence Confidence**: Tier 1 (Essential) through Tier 4 (Bonus / Completionist) kept strictly distinct from Evidence Confidence (`Officially Confirmed`, `Strongly Supported`, `Contextual`, `Speculative / Unconfirmed`).
- **Signature Poster-Themed Detail Pages**: Dynamic ambient blurred poster backgrounds powered by Coil 3 + AndroidX Palette colour extraction cached in Room, 6 structured sections, spoiler-free synopsis with optional spoiler reveal, evidence-based *Why This Matters for Secret Wars*, clickable prerequisites/next items, isolated secure YouTube trailer embed (no autoplay, external fallback), episode-level series tracking (excluding unreleased episodes), ratings, private notes, and viewing history.
- **Intelligent Watch Paths**: Switch between **Essential**, **Expanded Multiverse**, and **Completionist** paths with 7 sorting modes (Recommended, Release Date, Chronological, MCU Phase, Universe, Importance, User Progress).
- **Real Analytics Engine**: Live-calculated progress rings, estimated watch time completed/remaining, phase/saga/universe/format/tier breakdowns, monthly activity bar chart, and personal rating highlights.
- **Offline-First Room + Firebase Auth (Credential Manager) + Cloud Firestore Sync**: Full guest mode with automatic guest-to-Google migration and timestamp-based conflict resolution, plus JSON backup/restore and CSV export.

---

## Setup & Build Instructions

### 1. Open in Android Studio
Open the `beyond-android` directory in **Android Studio** (Meerkat / Narwhal or newer with JDK 17 and Android SDK 36).

### 2. Configure Firebase Authentication & Cloud Firestore (Optional for Guest Mode)
Guest Mode works immediately out of the box with local Room persistence. To enable Google Sign-In and multi-device Cloud Firestore sync:
1. Create a Firebase project and register Android package `com.beyond.companion`.
2. Download `google-services.json` and place it at `app/google-services.json` (see `app/google-services.json.template`).
3. Enable **Google** sign-in in Firebase Authentication and copy your **Web Client ID**.
4. Deploy the included `firestore.rules` to your Firestore database.
5. Add the following to your root `local.properties` (never commit secrets):
   ```properties
   GOOGLE_WEB_CLIENT_ID=your-web-client-id.apps.googleusercontent.com
   TMDB_API_KEY=your-optional-tmdb-v3-api-key
   ```

### 3. Optional Official Poster & Rating Enrichment (TMDB)
BEYOND never fabricates poster URLs or external ratings. Adding your free `TMDB_API_KEY` to `local.properties` enables `TmdbMetadataClient` to fetch verified official posters and live TMDB community ratings on demand, while automatically extracting dominant colours for detail-page ambient themes.

### 4. Build & Run Tests
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew connectedDebugAndroidTest
```
