# UM ClimateReady 🌧️☀️🌿

**Educational Android Application for Climate Preparedness and Awareness**  
Aligned with **United Nations Sustainable Development Goal 13 (Climate Action - Target 13.3)**

* **Course:** WIA2007 Mobile Application Development (Occurrence 3)
* **Institution:** Universiti Malaya (UM), Faculty of Computer Science & Information Technology (FCSIT)
* **Team:** 6 Members | **Platform:** Native Android (Kotlin + XML + ViewBinding + Material Design 3)
* **SDK Range:** Min SDK `24` (Android 7.0) | Compile & Target SDK `37`

---

## 📌 Quick Links & Core Project Documents

* 📖 **[AI-Native Development Plan & Architecture Guide (docs/DEVELOPMENT_PLAN_AI_GUIDE.md)](docs/DEVELOPMENT_PLAN_AI_GUIDE.md)**  
  *Complete specifications for all 5 modules, implemented package architecture, sprint roadmap, and role playbooks.*
* 📝 **[Coursework AI Usage Log (AI_USAGE_LOG.md)](AI_USAGE_LOG.md)**  
  *Mandatory transparent audit trail adhering to Universiti Malaya Level 2 (Restricted) AI Policy.*
* 📦 **[Offline JSON Asset Seeds (app/src/main/assets/data/)](app/src/main/assets/data/)**  
  *Pre-loaded peer-reviewed datasets (M1: 18 MCQs, M2: 12 Units + 72 offline visuals, M3: 60 Scenarios + 50 illustrations, M5: 12 Verified Resources).*

---

## 📱 Five Core Modules (Current Implementation)

1. **Climate Awareness Assessment**
   - First-launch diagnostic Pre-Assessment onboarding with automatic draft progress saving on exit.
   - 9-MCQ Pre-Test and equivalent 9-MCQ Post-Test with pure deterministic scoring (0–3 per category, 0–9 total), animated circular score progress ring, Red/Yellow/Green band mapping, weakest-category lesson recommendation, Pre vs. Post comparison, and zero-PII anonymous result sharing.
   - Post-Assessment automatically unlocks once the learner completes at least 9 of 12 micro-learning units (including >= 2 in each climate category).

2. **Climate Micro-Learning**
   - 12 bite-sized offline units (Heavy Rain, Extreme Heat, Haze & AQI) enriched with 72 offline visual illustrations, captions, and accessibility descriptions.
   - Collapsible `CoordinatorLayout` + `AppBarLayout` header keeping category filter chips pinned while scrolling.
   - 3-tab lesson detail bottom sheet (`Overview`, `Campus Tip`, `Quiz`) with highlighted UM campus action tips, mandatory CCNA-style Knowledge Check verification before completion, one-tap jump-to-Quiz unlock banner, and Assessment deep-linking.

3. **AI Scenario Quiz & Custom Extra Practice**
   - **Live Weather & 12-Hour Prediction Card:** Real-time area weather and air quality via Open-Meteo (`Temp`, `Humidity`, `Rain`, `PM2.5`, 12h forecast chart) with automatic hazard focus classification (`-` / balanced all themes when conditions are normal).
   - **Mode 1 — AI Real-Time Weather Quiz (8 Questions, No Timer):** Auto-generates 3 live AI scenario questions on app open (Gemini `gemini-3.5-flash-lite`, strict 8-second timeout, JSON schema validation, 1-hour cooldown with cached reuse) merged with 5 non-repeating offline bank questions and seamless 8-question offline fallback.
   - **Mode 2 — Custom Extra Practice (5–20 Questions, 100% Offline):** Configurable `− / direct input / +` quantity stepper (clamped to `5..20`) and multi-theme selection (`Heavy Rain`, `Extreme Heat`, `Haze & AQI`) with instant validation.
   - **Session UX & History:** Full-width top progress bar, mid-quiz exit confirmation dialog, bundled scenario illustrations, `[THEORY]` / `[SITUATION]` & `AI LIVE` / `BANK` badges, slide-up explanation bottom sheet, and dedicated `QuizHistoryActivity` with per-question color-coded review cards.

4. **Global Warming Explorer**
   - Segmented top view switcher separating **3D Earth Simulator** and **Mechanism & Scenarios** to eliminate scrolling clutter and gesture conflicts.
   - **3D Earth Spheroid & Climate Factor Simulator:** Interactive 3D globe (`EarthGlobeView`, Choreographer VSync) with pinch-to-zoom, double-tap focus, 14 selectable regions (5 oceans, 7 continents, Malaysia, Universiti Malaya), and 4 Material 3 sliders (`CO₂`, `CH₄`, `Deforestation`, `Clean Energy`) plus Net-Zero / Current / High-Fossil presets dynamically updating regional multi-dimensional impacts.
   - **Mechanism & Scenarios:** 6-step horizontal `ViewPager2` greenhouse carousel and interactive IPCC AR6 warming scenario slider (`+1.5°C`, `+2.0°C`, `+3.0°C`) with animated risk badges and severity bars.

5. **UM Climate Resources & Emergency Directory**
   - Pinned **24/7 Emergency Quick-Dial** bar at the top for immediate one-tap dialing (`999 Emergency` and `UM Security 24h`).
   - 12 verified campus (BKU, JPPHB, PKU UM, OSH UM, UMSDC) and national/international contacts (NADMA, MET Malaysia, MOH, APIMS, ASMC, NRES, UN SDG 13) with conjunctive real-time search + category chip filters and icon-labeled `Call Hotline` / `Visit Portal` actions.

---

## ✨ App-Wide Polish, Accessibility & Smart Alerts

* **Appearance & Accessibility (WCAG 2.1):** System / Light / Dark theme toggle (applied in `ClimateReadyApp.onCreate` to prevent cold-start white flashes), in-app 4-stop **Text Size (Font Only)** slider (`System / 100% / 120% / 140%`) with real-time preview, `48dp` touch targets, and system-native display refresh rate support (60 / 90 / 120 Hz / LTPO adaptive).
* **Location & Background Alerts:** Phone GPS area detection (`DeviceLocationProvider` with Petaling Jaya / UM fallback) and WorkManager background workers (`WeatherAlertWorker`, `MorningWeatherWorker`) for next-hour rain warnings, extreme heat alerts (`>= 34°C`), and abnormal/rainy 7:30 AM briefings.
* **Secure API Key Management:** Supports `AI_API_KEY` via `local.properties` (`BuildConfig`) or in-app Settings with a live connection test button; user key preferences are strictly excluded from Android Auto Backup and device transfer rules.

---

## 🛠️ Architecture & Tech Stack

* **Language:** 100% Native Kotlin
* **UI Framework:** Android XML Layouts + ViewBinding + Material Design 3 (No Jetpack Compose)
* **Architecture Pattern:** MVVM (`HomeViewModel`, `AssessmentViewModel`, `LearningViewModel`, `QuizHubViewModel`, `ScenarioQuizViewModel`, `ExplorerViewModel`, `ResourcesViewModel`) + Repository Pattern
* **Local Persistence & Seeds:** `SharedPreferences` + `Gson` + Pre-packaged JSON Asset Seeding (`app/src/main/assets/data/`)
* **Networking & Background Work:** OkHttp `4.12.0` (Open-Meteo Weather & Air Quality APIs, Gemini REST API), WorkManager `2.10.0`, Kotlin Coroutines
* **Release & Testing:** R8 minification & resource shrinking (`assembleRelease`), **110 unit tests across 12 JUnit suites** (`testDebugUnitTest`)

---

## ⚙️ Build & Test

1. *(Optional)* Add your Gemini API key to `local.properties` (untracked by Git), or enter it directly inside the app's **Settings** dialog:
   ```properties
   AI_API_KEY=your_gemini_api_key_here
   ```
2. Build and run unit tests:
   ```bash
   ./gradlew assembleDebug
   ./gradlew testDebugUnitTest
   ```

---

## 👥 Team Roles & Ownership

| Role | Domain / Module | Assigned Member | Matric No. |
| :--- | :--- | :--- | :--- |
| **Role 1 (Leader)** | App Shell, Navigation Architecture, Integration, Settings, Alerts & Polish | Lau Wei Zhong | 25006511 |
| **Role 2** | Module 1: Climate Awareness Assessment | Yip Zheng Xyun | 25006747 |
| **Role 3** | Module 2: Climate Micro-Learning Curriculum & Offline Visuals | Tan Sze Yung | 25005884 |
| **Role 4** | Module 3: AI Scenario Quiz & JSON Validation Pipeline | Lin Shaojie | 24040026 |
| **Role 5** | Client API Adapters, Environmental Status Engine & Trigger Logic | Loo Jiun Wei | 25006149 |
| **Role 6** | Modules 4 & 5: Global Warming Explorer & UM Climate Directory | Hon Chi Fung | 25006047 |

---

## 🚀 Branching & Workflow

* `main`: Production-ready release branch (demo & submission).
* `develop`: Integration branch synced with `main`.
* `feature/role[X]-[name]`: Individual feature branches for each role.
