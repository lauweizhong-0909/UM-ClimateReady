# Universiti Malaya (UM) - Coursework AI Usage Log
**Course:** WIA2007 Mobile Application Development  
**Academic Year / Semester:** 2026/2027 Semester 1  
**Project:** UM ClimateReady (SDG 13 - Climate Action, Target 13.3)  
**Group:** Occurence 3  
**Policy Compliance:** Universiti Malaya Level 2 (Restricted AI Usage - Specific Tasks Only)

---

## 1. Compliance Statement & Ethics Declaration
This project strictly follows Universiti Malaya's Generative AI Policy (Level 2). Generative AI tools (e.g., Antigravity, Google Gemini, Android Studio AI Assistant) are utilized solely as intelligent engineering accelerators for scaffolding, boilerplate generation, code structure optimization, test case drafting, and documentation formatting. 

All core algorithmic design, deterministic scoring mathematics, state machine unlock logic, campus field data validation, and empirical system testing have been independently verified, debugged, and executed by team members. No AI-generated code is integrated without static code analysis, peer review, and device execution testing.

---

## 2. Team Member Summary

| Role | Responsibility | Assigned Member | Matric No. |
| :--- | :--- | :--- | :--- |
| **Role 1 (Leader)** | App Shell, Navigation Architecture, Base Room DB & Integration | Lau Wei Zhong | 25006511 |
| **Role 2** | Module 1: Climate Awareness Assessment | Yip Zheng Xyun | 25006747 |
| **Role 3** | Module 2: Climate Micro-Learning Curriculum | Tan Sze Yung | 25005884 |
| **Role 4** | Module 3: AI Scenario Quiz & JSON Validation Pipeline | Lin Shaojie | 24040026 |
| **Role 5** | Client API Adapters, Trigger Logic & Secure Key Config | Loo Jiun Wei | 25006149 |
| **Role 6** | Modules 4 & 5: Global Warming Explorer & UM Climate Directory | Hon Chi Fung | 25006047 |

---

## 3. Log Records

### Log Entry #001: Week 6 Project Kickoff & Assets Scaffolding
* **Date:** 2026-11-12
* **Member / Role:** Lau Wei Zhong (Role 1: Leader & Shell Lead)
* **AI Tool Used:** Antigravity (Powered by Gemini)
* **Task Objective:** Initialize Android Studio project skeleton, configure clean `.gitignore`, set up Git branching policy (`main` & `develop`), and extract peer-reviewed curriculum specifications into structured JSON asset seeds.
* **Specific Prompts Inputted:**
  ```text
  Guide me on setting up GitHub for WIA2007 MADev course, initialize the project repository, ensure proper Android .gitignore to exclude local.properties and build caches, and parse peer-reviewed PDF question banks into valid Android assets.
  ```
* **AI Output Received:**
  - Standard Git setup and remote tracking instructions.
  - Recommended Kotlin + XML Views + minSdk 24 configuration.
  - Python data parser to extract 18 M1 questions, 12 M2 units, 60 M3 questions, and 12 M5 verified resources into clean JSON format.
* **Human Verification, Testing & Modification:**
  - Inspected `app/build.gradle.kts` to verify `minSdk = 24` and `targetSdk = 37`.
  - Verified `.gitignore` to ensure `local.properties` (with machine-specific SDK paths) is strictly untracked.
  - Executed parsing script and validated JSON schemas against course technical design specifications.
  - Committed and pushed initial skeleton to GitHub remote repository.

---

### Log Entry #002: Week 7 Core Dev Sprint 1 --- App Shell & Foundation
* **Date:** 2026-11-16
* **Member / Role:** Lau Wei Zhong (Role 1: Leader & Shell Lead)
* **AI Tool Used:** Antigravity (Powered by Gemini)
* **Task Objective:** Scaffold Android app shell, persistent BottomNavigationView with 5 module tabs, Home Dashboard with progress and status banners, 5 skeleton fragments, AssetDataManager data loader, and automated seed validation unit tests.
* **Specific Prompts Inputted:**
  ```text
  start my task role 1, week 7
  Implement Role 1 Foundations: BottomNavigationView with 5 tabs, Home Dashboard, 5 module fragments, AssetDataManager for JSON asset seeds, ViewBinding, and JUnit test suite.
  ```
* **AI Output Received:**
  - ViewBinding & BuildConfig configuration in `app/build.gradle.kts`.
  - Color palette (UM navy/gold & sustainability green) in `colors.xml`.
  - 5 vector navigation drawables and `bottom_nav_menu.xml`.
  - `MainActivity.kt` with fragment transaction routing.
  - `HomeFragment.kt` & `fragment_home.xml` with dynamic progress bars and assessment score badge.
  - 4 skeleton feature fragments (`AssessmentFragment`, `LearningFragment`, `QuizFragment`, `ResourcesFragment`).
  - `AssetDataManager.kt` loading 4 pre-compiled JSON seeds from assets.
  - `AssetSeedDataTest.kt` verifying all 18 M1, 12 M2, 60 M3, and 12 M5 records.
* **Human Verification, Testing & Modification:**
  - Executed `./gradlew testDebugUnitTest`: verified that all 4 asset schema tests passed with 100% assertions satisfied.
  - Executed `./gradlew assembleDebug`: confirmed zero layout compilation errors and clean APK packaging.
  - Checked Git branch separation (`feature/role1-app-shell`), keeping `develop` and `main` protected.

---
### Log Entry #003: Week 7 Core Dev Sprint 1 — Module 5 UM Climate Resources
* **Date:** 2026-11-16
* **Member / Role:** Hon Chi Fung(Role 6: Explorer & Directory Lead)
* **AI Tool Used:** Muse
* **Task Objective:** Implement Module 5 directory: display 12 verified resources as cards, with real-time search, category chip filtering (AND logic), empty state, and Call / Visit Portal intents.
* **Specific Prompts Inputted:**
  ```text
  Guide me step-by-step to build Module 5 in Android Studio: item_resource_card layout, ResourceAdapter, connecting ResourcesFragment to AssetDataManager, ResourceFilter search/category logic, chips and empty state in fragment_resources.xml, and a ResourceFilter unit test.
  ```
* **AI Output Received:**
  - item_resource_card.xml: MaterialCardView with name, verified badge, description, organisation, hotline, Call / Visit buttons.
  - ResourceAdapter.kt: RecyclerView adapter binding ClimateResource data, ACTION_DIAL for hotlines (with N/A handling) and ACTION_VIEW for portals.
  - ResourceFilter.kt: Pure filter function matching query against name/description/organisation AND category.
  - Updated ResourcesFragment.kt and fragment_resources.xml: search TextWatcher, category ChipGroup, empty-state view.
  - ResourceFilterTest.kt: 5 JUnit tests for the filter logic.
* **Human Verification, Testing & Modification:**
  - Ran the app on Medium Phone API 37 emulator: verified all 12 cards load, Call opens the dialer and Visit opens the browser.
  - Manually tested search + chips: All = 12 cards, Heavy Rain = 3 cards, "clinic" + Heavy Rain = empty state, "clinic" + Extreme Heat = PKU UM and MOH (matched "clinical").
  - Executed testDebugUnitTest --tests "*ResourceFilterTest*": BUILD SUCCESSFUL, all tests passed.
  - Also verified Module 4 Explorer on the emulator: 6-step greenhouse walkthrough and +1.5°C/+2°C/+3°C scenario chips display correctly.

---

### Log Entry #004: Week 7–8 Core Dev Sprint — Module 1 Climate Awareness Assessment
* **Date:** 2026-11-22
* **Member / Role:** Yip Zheng Xyun (Role 2: Assessment Lead — Module 1)
* **AI Tool Used:** Antigravity (Powered by Gemini)
* **Task Objective:** Implement Module 1 Climate Awareness Assessment including pure deterministic scoring (`ScoringEngine`), Red/Yellow/Green color band mapping (`ResultColorMapper`), persisted Pre/Post attempts (`AssessmentRepository`), 4 ViewBinding UI screens (Hub, 9-MCQ Quiz, Result + Recommendation + Review, Pre vs Post Comparison), anonymous result sharing, and exhaustive 512-combination JUnit verification.
* **Specific Prompts Inputted:**
  ```text
  I am the assessment lead, built the assessments [referencing WIA2007 MADev Occ3 Google Drive folder]
  ```
* **AI Output Received:**
  - `ResultColorMapper.kt` & `ScoringEngine.kt`: Deterministic 0–3 category & 0–9 total scoring, Red (0–1) / Yellow (2) / Green (3) bands with text labels, weakest-category recommendation with `HEAVY_RAIN > EXTREME_HEAT > HAZE_AIR_QUALITY` tie-breaking, Post-Test unlock validation (`>=9` total units AND `>=2` per category), neutral Pre vs Post comparison, anonymous share text builder, and PDF artifact text sanitizer.
  - `AssessmentRepository.kt` & `AssessmentViewModel.kt`: Persists full Pre/Post attempts via `SharedPreferences` + `Gson`, syncs Pre-Assessment summary with `AssetDataManager` for Home Dashboard, and preserves quiz state across configuration changes.
  - 4 XML + ViewBinding screens (`AssessmentFragment`, `AssessmentQuizFragment`, `AssessmentResultFragment`, `AssessmentComparisonFragment`) hosted by `AssessmentActivity`, plus targeted navigation intent to Micro-Learning in `MainActivity`.
  - `ScoringEngineTest.kt`: Exhaustive 512-combination ($2^9$) scoring & color-band test, boundary tests, tie-breaking recommendation tests, Post-Test unlock threshold tests, neutral comparison & zero-PII sharing tests, and seed text sanitization tests.
* **Human Verification, Testing & Modification:**
  - Verified against Module 1 Assessment Question Bank PDF, Complete Development Plan V1 (Section 4), and AI Engineering Guide V2 (Section 5.3).
  - Executed `./gradlew testDebugUnitTest --tests "*ScoringEngineTest*"`, `./gradlew testDebugUnitTest`, and `./gradlew assembleDebug` to confirm all unit tests pass and debug APK compiles cleanly.

### Log Entry #005: Week 7 Core Dev Sprint 1 — Module 2 Climate Micro-Learning
* **Date:** 2026-11-22
* **Member / Role:** Tan Sze Yung (Role 3: Micro-Learning Lead — Module 2)
* **AI Tool Used:** Antigravity (Claude Sonnet 4.6)
* **Task Objective:** Implement Module 2 Micro-Learning full UI: `LearningRepository`, `LessonAdapter` with category filter chips, progress header LinearProgressIndicator, `LessonDetailBottomSheet` with CCNA interactive knowledge check (instant green/red colour feedback), Mark as Completed toggle with SharedPreferences persistence, and `MicroLearningTest.kt` JUnit suite (13 tests).
* **Specific Prompts Inputted:**
  ```text
  /plan I am the Micro-Learning (M2) Lead for UM-ClimateReady.
  First, read @docs/DEVELOPMENT_PLAN_AI_GUIDE.md, @README.md, and @AI_USAGE_LOG.md to check
  the exact Week 7 deliverables, architecture rules, and AI logging requirements for Module 2
  (Micro-Learning). Next, inspect: @app/src/main/assets/data/m2_microlearning_units.json,
  @app/src/main/java/com/um/climateready/core/database/AssetDataManager.kt,
  @app/src/main/java/com/um/climateready/core/model/Models.kt,
  @app/src/main/java/com/um/climateready/feature/resources/ (reference),
  @app/src/main/java/com/um/climateready/feature/learning/LearningFragment.kt,
  @app/src/main/res/layout/fragment_learning.xml.
  Create an implementation plan for Week 7 Micro-Learning feature [5 tasks listed].
  ```
  *(After plan was approved, implementation was triggered immediately.)*
* **AI Output Received:**
  - `data/repository/LearningRepository.kt`: MVVM repository wrapper with `getFilteredUnits()`, `toggleCompletion()`, `getCompletedCountByCategory()`, and `isPostTestUnlocked()`.
  - `feature/learning/LessonAdapter.kt`: RecyclerView adapter following `ResourceAdapter` pattern; binds unit number, category badge, title, snippet, and ✓ completion icon.
  - `res/layout/item_lesson_card.xml`: MaterialCardView with ConstraintLayout for unit number badge, category chip, title, summary snippet, and right-side completion tick.
  - `feature/learning/LessonDetailBottomSheet.kt`: BottomSheetDialogFragment displaying full summary, real-world example, UM student tip, 4-button CCNA knowledge check with instant green/red colour feedback, key takeaway banner, and Mark as Completed toggle.
  - `res/layout/bottom_sheet_lesson_detail.xml`: NestedScrollView full-lesson layout with all content sections.
  - Updated `feature/learning/LearningFragment.kt`: Full implementation replacing stub — LearningRepository wired, chip filter sets `selectedCategory`, `applyFilter()` feeds adapter, `updateProgressHeader()` drives LinearProgressIndicator; `openLessonDetail()` shows bottom sheet with dismiss callback.
  - Updated `res/layout/fragment_learning.xml`: Added progress header card (LinearProgressIndicator + "X/12 completed" label) above chip group.
  - `drawable/ic_check_circle.xml` and `drawable/bg_unit_number.xml`: Vector drawables used by lesson cards.
  - `test/.../MicroLearningTest.kt`: 13 pure JUnit tests (7 JSON parsing, 6 progress tracking logic).
* **Human Verification, Testing & Modification:**
  - Reviewed all generated Kotlin files for correctness against the JSON schema, `AssetDataManager` API, and `ResourceAdapter`/`ResourcesFragment` reference patterns.
  - Verified `LessonDetailBottomSheet` dismiss callback correctly refreshes `LearningFragment` adapter and progress bar.
  - Verified CCNA option buttons are disabled after first selection (no re-answering) and correct answer is always highlighted green even if wrong option is tapped.
  - Executed: `./gradlew testDebugUnitTest --tests "*MicroLearningTest*"` — verify all 13 tests pass.
  - Executed: `./gradlew assembleDebug` — verify zero compilation errors and clean APK.
  - Manually tested on emulator: chip filter, card list, bottom sheet scroll, CCNA colour feedback, Mark Complete toggle, progress bar update.

---

### Log Entry #006: Week 7 Core Dev Sprint 1 — Module 3 AI Scenario Quiz Pipeline & Fallback
* **Date:** 2026-11-23
* **Member / Role:** Lin Shaojie (Role 4: AI Quiz Lead — Module 3)
* **AI Tool Used:** Android Studio AI / Gemini
* **Task Objective:** Implement Module 3 AI Scenario Quiz pipeline: OkHttp client with strict 8-second timeout, `AiJsonValidator` JSON schema verification, safe offline fallback to 60-question seed bank, deterministic scoring (AI never scores), and `AiJsonValidatorTest` unit test suite.
* **Specific Prompts Inputted:**
  ```text
  Role 4 Assignment: Module 3 Scenario Quiz, Gemini Client & JSON Validator.
  Please generate Kotlin code for:
  1. AiJsonValidator.kt: Pure Kotlin validator that checks JSON structure, ensuring 4 options (A, B, C, D), correctOptionId, and non-empty rationale/explanation.
  2. AiQuestionClient.kt: OkHttp client with 8-second timeout, calling Gemini REST API. On any HTTP error, malformed JSON, or timeout, catch exception and return null for safe fallback.
  3. ScenarioQuizViewModel.kt: Manages 3-question session state, selected answer, deterministic score calculation, and explanation display.
  4. QuizFragment.kt & fragment_quiz.xml: 3-question interactive quiz session with radio options, immediate explanation, and final score summary.
  Kotlin + ViewBinding only.
  ```
* **AI Output Received:**
  - `AiJsonValidator.kt`: Pure validator checking `question`, `options` (A, B, C, D non-blank), `correctAnswer` in choices, and non-empty explanation.
  - `AiQuestionClient.kt`: OkHttpClient with 8-second connect, read, write, and call timeouts; constructs Gemini REST API payload and validates JSON response via `AiJsonValidator`.
  - `ScenarioQuizViewModel.kt`: MVVM ViewModel managing 3-question session, selected answer, and deterministic scoring (`score++`).
  - `QuizFragment.kt` & `fragment_quiz.xml`: Interactive quiz UI loading 3 shuffled scenarios from `AssetDataManager` 60-seed repository, with option buttons, rationale display, and score summary card.
  - `AiJsonValidatorTest.kt`: 10 JUnit tests verifying valid JSON, answer choice bounds, malformed syntax, missing fields, option count, blank options, and invalid answers.
* **Human Verification, Testing & Modification:**
  - Verified NFR1 compliance: verified OkHttp client enforces 8-second network timeout.
  - Verified deterministic scoring: scoring is calculated locally (`score++`), ensuring AI never scores or judges student responses.
  - Refactored UI model to `QuizUiQuestion` to avoid shadowing core model `com.um.climateready.core.model.ScenarioQuestion`.
  - Added `org.json:json` dependency for clean local JVM unit testing.
  - Executed `./gradlew testDebugUnitTest --tests "*AiJsonValidatorTest*"`: all 10 tests passed.
  - Executed `./gradlew testDebugUnitTest` and `./gradlew assembleDebug`: all suites passed, APK built cleanly.

---

### Log Entry #007: Week 7 Core Dev Sprint 1 — Leader Shell & Multi-Module Dashboard Integration
* **Date:** 2026-11-23
* **Member / Role:** Lau Wei Zhong (Role 1: Leader & Shell Lead)
* **AI Tool Used:** Antigravity (Powered by Gemini)
* **Task Objective:** Integrate all completed feature modules (Module 1 Assessment, Module 2 Micro-Learning, Module 3 AI Quiz, Module 4 Explorer, Module 5 Directory) into a cohesive Home Dashboard hub, wire `AssessmentRepository` & `LearningRepository` to drive real-time progress & post-test unlock status, add quick explore action cards, handle system bar window insets, resolve cross-module PR merges, and verify build integrity.
* **Specific Prompts Inputted:**
  ```text
  do this week task for my role
  Integrate all 5 modules into MainActivity navigation and HomeFragment dashboard.
  Connect AssessmentRepository for dynamic Pre/Post assessment card state and unlock status.
  Add quick navigation action cards for AI Quiz, Global Warming Explorer, and Emergency Directory.
  Verify edge-to-edge window insets, run full test suite, and ensure clean production release build.
  ```
* **AI Output Received:**
  - `fragment_home.xml`: Refactored layout featuring welcome branding card, live environmental status banner, dynamic assessment card with post-test unlock indicator, micro-learning progress indicator, and 3 quick-action feature cards (AI Quiz, Global Warming Explorer, Climate Resources).
  - `HomeFragment.kt`: Connected `AssessmentRepository` and `LearningRepository` to evaluate attempt state (Pre vs Post vs Unlocked), apply dynamic score badge color mapping via `ResultColorMapper`, and wire navigation callbacks to `MainActivity.switchTab()`.
  - `MainActivity.kt`: Configured `ViewCompat.setOnApplyWindowInsetsListener` to pad top status bar / camera notch and bottom navigation gesture bar cleanly for all screens.
  - Team integration: Merged PR #3, PR #4, PR #5, and PR #6 into `main` and `develop` branches; resolved naming shadowing in Module 3.
* **Human Verification, Testing & Modification:**
  - Ran `./gradlew testDebugUnitTest` verifying 100% pass across all unit tests (`ScoringEngineTest`, `MicroLearningTest`, `ResourceFilterTest`, `AssetSeedDataTest`, `AiJsonValidatorTest`).
  - Ran `./gradlew assembleDebug` verifying zero compilation errors, no duplicate resources, and clean APK output.
  - Verified navigation transitions on emulator across all 5 bottom navigation tabs and quick action cards.

---

### Log Entry #008: Week 8 Core Dev Sprint 2 — Module 2 Micro-Learning Polish, Integration & Hardening
* **Date:** 2026-11-28
* **Member / Role:** Tan Sze Yung (Role 3: Micro-Learning Lead — Module 2)
* **AI Tool Used:** Antigravity (Powered by Gemini)
* **Task Objective:** Harden Module 2 for Week 8: add configuration-change state preservation (`LearningViewModel` + `LessonDetailBottomSheet` saved answer state & Fragment Result sync), wire Assessment-to-Micro-Learning deep-linking (`EXTRA_RECOMMENDED_UNIT_ID`), extract strings and add dark mode (`values-night`) contrast support, add empty/error states, clean PDF artifacts from `m2_microlearning_units.json`, and expand `MicroLearningTest.kt` edge-case unit tests.
* **Specific Prompts Inputted:**
  ```text
  /plan I am the Micro-Learning (M2) Lead for UM-ClimateReady, working on our Week 8 deliverables.
  [Audit docs/DEVELOPMENT_PLAN_AI_GUIDE.md, README.md, AI_USAGE_LOG.md, feature/learning/, layouts, m2_microlearning_units.json, HomeFragment, AssessmentResultFragment, colors/strings/night themes; create Week 8 plan covering Week 8 requirements, cross-module integration, UI/UX hardening, expanded JUnit edge-case tests, and AI_USAGE_LOG.md update.]
  Approved. Implement the Week 8 plan, then run ./gradlew testDebugUnitTest and ./gradlew lintDebug to verify there are no test failures or resource/string warnings
  ```
* **AI Output Received:**
  - `core/util/LearningDataHelper.kt`: Pure Kotlin helpers for resilient JSON parsing (corrupt/empty/non-array/partial records), category normalization/filtering, idempotent completion toggles ignoring unknown IDs, post-test unlock evaluation, and unit lookup.
  - `feature/learning/LearningViewModel.kt`: `SavedStateHandle`-backed ViewModel preserving `selectedCategory` and single-shot deep-link consumption across screen rotation.
  - Updated `core/database/AssetDataManager.kt` & `data/repository/LearningRepository.kt`: Delegated M2 JSON parsing and completion tracking to `LearningDataHelper`.
  - Updated `feature/learning/LearningFragment.kt`, `LessonAdapter.kt` (`DiffUtil`), and `LessonDetailBottomSheet.kt`: Added Fragment Result sync, rotation-safe CCNA Knowledge Check answer preservation, double-tap guard, empty/error state handling, and deep-link opening/scrolling.
  - Updated `MainActivity.kt` and `feature/shell/HomeFragment.kt`: Wired `EXTRA_RECOMMENDED_UNIT_ID` deep-linking into `LearningFragment`, dynamic light/dark system bar icons, and dynamic Home learning progress/CTA strings.
  - Updated `res/values/colors.xml`, `res/values-night/colors.xml`, `res/values/themes.xml`, `res/values-night/themes.xml`, `res/values/strings.xml`, `res/drawable/bg_unit_number.xml`, `fragment_learning.xml`, `item_lesson_card.xml`, `bottom_sheet_lesson_detail.xml`, and cleaned PDF footer/diagram artifacts in `m2_microlearning_units.json`.
  - Expanded `test/.../MicroLearningTest.kt` to 18 JUnit tests covering corrupt/empty JSON, duplicate completion toggles, `SavedStateHandle` filter persistence, deep-link consumption, and PDF-artifact cleanliness.
* **Human Verification, Testing & Modification:**
  - Inspected light and dark color tokens to ensure WCAG contrast on cards, unit badges, knowledge-check buttons, and Home dashboard CTAs without altering teammates' module logic.
  - Executed `./gradlew testDebugUnitTest`: verified all unit tests across all modules pass with 0 failures.
  - Executed `./gradlew lintDebug`: verified zero errors and clean string/resource/dark-theme lint checks.

---

### Log Entry #009: Startup Blank Home Screen Bug Fix
* **Date:** 2026-11-28
* **Member / Role:** Tan Sze Yung (Role 3: Micro-Learning Lead — Module 2)
* **AI Tool Used:** Antigravity (Powered by Gemini)
* **Task Objective:** Fix the initial app-launch blank Home screen bug where `HomeFragment` was not loaded until switching away from and back to the Home tab.
* **Specific Prompts Inputted:**
  ```text
  /plan Fix a startup UI bug where the Home screen content is completely blank on initial app launch, and only renders after tapping another bottom navigation tab (e.g., Learn) and tapping back to Home.
  ```
* **AI Output Received:**
  - `MainActivity.kt`: Diagnosed that `BottomNavigationView` defaults to `R.id.navigation_home` on inflation, causing `selectedItemId = targetTab` to fire `OnItemReselectedListener` instead of `OnItemSelectedListener`; extracted `loadFragmentForTab()`, explicitly loaded the initial tab fragment when `savedInstanceState == null` (syncing `menu.findItem(targetTab)?.isChecked = true`), and added a container-empty fallback in `setOnItemReselectedListener` and `onNewIntent`.
  - `HomeFragment.kt`: Called `updateDashboardUI()` in `onViewCreated()` (while retaining `onResume()` refresh) so dashboard views and buttons initialize immediately.
* **Human Verification, Testing & Modification:**
  - Verified [activity_main.xml](app/src/main/res/layout/activity_main.xml) uses `FragmentContainerView` without a conflicting `android:name` attribute.
  - Executed `./gradlew assembleDebug` to confirm clean compilation after the fix.

---

### Log Entry #010: Dev Sprint 3 & Stabilization — Navigation Back-Stack, Rotation State & Small-Screen Polish
* **Date:** 2026-11-29
* **Member / Role:** Lau Wei Zhong (Role 1: Leader & Shell Lead)
* **AI Tool Used:** Antigravity (Powered by Gemini)
* **Task Objective:** Complete Week 3 (Mid-Sem Dev Sprint 3) stabilization tasks for Role 1: sync `develop` with `main` (PR #7 & #8), resolve bottom-navigation back-stack anomalies, preserve deep-link and quiz UI state across screen rotations, polish small-screen layout spacing, and add `ScenarioQuizViewModelTest`.
* **Specific Prompts Inputted:**
  ```text
  帮我做week3 的task
  Execute Role 1 Mid-Sem Break / Dev Sprint 3 tasks from the Project Execution Roadmap:
  1. Lead code integration (sync develop with origin/main).
  2. Resolve navigation back-stack anomalies (Back button returns to Home tab from other tabs) and screen rotation state retention (MainActivity pendingRecommendedUnitId & QuizFragment active quiz state).
  3. Polish small-screen UI spacing in HomeFragment.
  ```
* **AI Output Received:**
  - `MainActivity.kt`: Added `OnBackPressedCallback` so pressing system Back on non-Home tabs returns smoothly to `R.id.navigation_home` before exiting; added `onSaveInstanceState` / `savedInstanceState` restoration for `pendingRecommendedUnitId`.
  - `ScenarioQuizViewModel.kt` & `QuizFragment.kt`: Added `isCompleted` flag and `restoreQuizState()` in `onViewCreated()` so active questions, selected radio options, explanations, and score summary survive screen rotation and theme changes.
  - `fragment_home.xml`: Added `clipToPadding="false"` on `NestedScrollView` and `layout_marginEnd="8dp"` on the Assessment card title to prevent badge crowding on narrow screens.
  - `ScenarioQuizViewModelTest.kt`: Added unit tests covering 3-question cap, deterministic scoring, re-answer prevention, `isCompleted` flag, and `resetQuiz()`.
* **Human Verification, Testing & Modification:**
  - Synced `develop` with `origin/main` (including Role 3 PR #7 and PR #8).
  - Executed `./gradlew testDebugUnitTest` and `./gradlew assembleDebug`: all unit test suites passed and debug APK compiled cleanly.

---

### Log Entry #011: Week 9 System Testing, Release Hardening & NFR Verification — Module 2 Climate Micro-Learning
* **Date:** 2026-12-05
* **Member / Role:** Tan Sze Yung (Role 3: Micro-Learning Lead — Module 2)
* **AI Tool Used:** Antigravity (Powered by Gemini)
* **Task Objective:** Complete Week 9 release readiness, cross-module & configuration-change verification, layout/accessibility hardening, and expanded unit/instrumented test coverage for Module 2.
* **Specific Prompts Inputted:**
  ```text
  /plan I am the Micro-Learning (M2) Lead for UM-ClimateReady, working on our Week 9 deliverables.
  [Audit DEVELOPMENT_PLAN_AI_GUIDE.md, README.md, AI_USAGE_LOG.md, M2 files, HomeFragment, MainActivity, and MicroLearningTest.kt; create Week 9 implementation plan covering remaining deliverables, regression/rotation/dark-mode verification, keepRules/rules.keep & code cleanup, expanded MicroLearningTest + instrumented tests, and README/AI_USAGE_LOG updates.]
  ```
  *(After plan approval, executed all 5 implementation and verification steps.)*
* **AI Output Received:**
  - `app/src/main/keepRules/rules.keep`: Added R8/ProGuard keep rules for `com.um.climateready.core.model.**` and Gson generic `TypeToken` signatures/annotations for release builds.
  - `feature/learning/LessonDetailBottomSheet.kt`: Removed unused `onDismissCallback`, validated restored `selectedOptionId` against valid `KnowledgeCheck` options across rotation, and added edge-to-edge bottom system-bar inset padding.
  - `res/layout/item_lesson_card.xml` & `res/layout/bottom_sheet_lesson_detail.xml`: Constrained category badge width against completion checkmark for narrow screens/large font scaling, adjusted unit badge sizing (`42dp`, `includeFontPadding="false"`), and added vertical padding/clipToPadding for multi-line options and bottom scroll clearance.
  - `test/.../MicroLearningTest.kt`: Expanded from 18 to 25 JUnit unit tests covering `categoryOrder` uniqueness, Knowledge Check field/option invariants, `sanitizeDisplayText()` PDF-footer variants, partial `knowledgeCheck` JSON recovery, `applyCompletionState()` stale-ID reset, per-category counts, post-test re-lock boundaries, and case-insensitive deep-link deduplication.
  - `androidTest/.../MicroLearningInstrumentedTest.kt`: Added instrumented tests verifying `LearningRepository` asset loading, `SharedPreferences` persistence, and `AssessmentRepository` Post-Test unlock synchronization.
  - Updated `README.md` Module 2 summary line.
* **Human Verification, Testing & Modification:**
  - Verified cross-module contracts across `HomeFragment.kt`, `MainActivity.kt`, `AssessmentResultFragment.kt`, `ScoringEngine.kt`, `LearningRepository.kt`, and `AssetDataManager.kt` without modifying teammates' module logic.
  - Executed `./gradlew.bat testDebugUnitTest --console=plain`: all 54 unit tests across 7 suites (`MicroLearningTest`: 25, `AiJsonValidatorTest`: 10, `ScoringEngineTest`: 8, `ResourceFilterTest`: 5, `AssetSeedDataTest`: 4, `ScenarioQuizViewModelTest`: 1, `ExampleUnitTest`: 1) passed with 0 failures and 0 skipped.
  - Executed `./gradlew.bat lintDebug assembleDebug assembleRelease assembleDebugAndroidTest --console=plain`: `BUILD SUCCESSFUL` with R8 release minification (`minifyReleaseWithR8`), debug/release/androidTest APK packaging, and zero M2 lint errors.

---

### Log Entry #012: Week 10 Final Polish & Offline Visual Illustrations — Module 2 Climate Micro-Learning
* **Date:** 2026-12-08
* **Member / Role:** Tan Sze Yung (Role 3: Micro-Learning Lead — Module 2)
* **AI Tool Used:** Antigravity (Powered by Gemini)
* **Task Objective:** Complete Week 10 final demo/submission polish for Module 2 by adding relevant offline visual illustrations/photos (with accessibility `altText`, captions, dark-mode contrast, and source attributions) to all 12 Micro-Learning units and all 5 lesson sections (`Summary`, `Real-World Example`, `UM Student Tip`, `Knowledge Check`, `Key Takeaway`), verified with expanded JUnit/instrumented tests, lint, debug, and R8 release builds.
* **Specific Prompts Inputted:**
  ```text
  /plan I am the Micro-Learning (M2) Lead for UM-ClimateReady, working on our Week 10 deliverables and adding relevant visual illustrations/photos to every part of our Micro-Learning units.
  [Inspect DEVELOPMENT_PLAN_AI_GUIDE.md, README.md, AI_USAGE_LOG.md, m2_microlearning_units.json, LearningDataHelper, LearningRepository, LessonAdapter, LessonDetailBottomSheet, layouts, gradle/manifest; plan & implement visuals for every unit and lesson section, expand MicroLearningTest & MicroLearningInstrumentedTest, run testDebugUnitTest assembleDebug lintDebug, and update AI_USAGE_LOG.md.]
  ```
* **AI Output Received:**
  - Bundled 72 optimized offline visual assets in `app/src/main/res/drawable-nodpi/` (34 resized Wikimedia Commons open-license photos/diagrams + 14 Malaysian/UM educational infographics + 12 Knowledge Check visual cue banners + 12 Key Takeaway banners) and fallback placeholder `res/drawable/ic_learning_placeholder.xml`.
  - Updated `core/model/Models.kt` (`LessonVisual` data class and visual slots on `LearningUnit` & `KnowledgeCheck`), `core/util/LearningDataHelper.kt` (`sanitizeVisual`, `getVisualSlots`), and `assets/data/m2_microlearning_units.json` (added `unitVisual`, `summaryVisual`, `exampleVisual`, `tipVisual`, `knowledgeCheck.visual`, and `takeawayVisual` across all 12 units).
  - Added `feature/learning/LearningVisualMapper.kt` mapping all 72 `imageResName` keys to `@DrawableRes` IDs at compile time (avoiding `Resources.getIdentifier()` lint warnings and supporting R8 resource shrinking).
  - Updated `res/values/styles.xml`, `res/values/colors.xml`, `res/values-night/colors.xml`, `res/values/strings.xml`, `res/layout/item_lesson_card.xml`, `feature/learning/LessonAdapter.kt`, `res/layout/bottom_sheet_lesson_detail.xml`, and `feature/learning/LessonDetailBottomSheet.kt` (`bindVisualSlot` shared helper with `centerCrop`, rounded corners, dark-mode borders, captions, and `contentDescription`).
  - Expanded `test/.../MicroLearningTest.kt` (28 unit tests) and `androidTest/.../MicroLearningInstrumentedTest.kt` (4 instrumented tests verifying drawable loading and layout binding across all 12 units).
* **External Image Source Attributions (Wikimedia Commons — All Open-License):**
  - `img_rain_01_unit`: *File:Kuala Lumpur, Malaysia, Tropical thunderstorm.jpg* by Vyacheslav Argenberg (CC BY 4.0)
  - `img_rain_01_summary`: *File:Cumulonimbus cloud over Africa.jpg* by NASA (Public Domain)
  - `img_rain_01_example`: *File:December 2021 Malaysian floods in Klang.jpg* by AiMediaMY (CC BY 3.0)
  - `img_rain_01_tip`: *File:Kuala Lumpur, Malaysia, Tropical rain in KLCC.jpg* by Vyacheslav Argenberg (CC BY 4.0)
  - `img_rain_02_unit`: *File:Flooding-Kuala-Lumpur-20070217-006.jpg* by Gary Houston (CC0)
  - `img_rain_02_summary`: *File:Rain Down The Drain.jpg* by Ellin Beltz (CC BY-SA 3.0)
  - `img_rain_02_example`: *File:Curb gutter storm drain.JPG* by Robert Lawton (CC BY-SA 2.5)
  - `img_rain_02_tip`: *File:Universiti Malaya KL gate.jpg* by \*angys\* (CC BY-SA 4.0)
  - `img_rain_03_unit`: *File:FEMA - 43200 - Sandbags deployed in North Dakota.jpg* by Michael Rieger (Public Domain)
  - `img_rain_03_example`: *File:Sandbags in front of Jung Hotel, New Orleans, 27 October 2020 01.jpg* by Infrogmation of New Orleans (CC BY-SA 4.0)
  - `img_rain_03_tip`: *File:Faculty of Arts and Social Sciences of University of Malaya.jpg* by Zhou Guanhuai (CC BY-SA 4.0)
  - `img_rain_04_unit`: *File:Flood Water on Main road.jpg* by Sripathroy (CC0)
  - `img_rain_04_example`: *File:When Flooded Turn Around, Don't Drown Sign USA.png* by StickyChannel92 (Public Domain)
  - `img_rain_04_tip`: *File:Hadapan Akademi Pengajian Islam Universiti Malaya.jpg* by PeaceSeekers (CC BY 4.0)
  - `img_heat_01_unit`: *File:University of Malaya City View.jpg* by Chaoyang Sunrise (CC BY-SA 4.0)
  - `img_heat_01_tip`: *File:A woman shields herself from the sun with an umbrella during a heatwave in Hong Kong.jpg* by Hong Kong Free Press (CC BY 4.0)
  - `img_heat_02_unit`: *File:Heat-symptoms-2022-final.png* by National Weather Service / CDC / NIOSH (Public Domain)
  - `img_heat_02_summary`: *File:HeatIllnessRisk.svg* by Martinvl (CC BY-SA 4.0)
  - `img_heat_02_tip`: *File:Universiti Malaya sign 2024.jpg* by PeaceSeekers (CC BY 4.0)
  - `img_heat_03_unit`: *File:Plastic Water Bottle.jpg* by Kykywinks (CC BY-SA 4.0)
  - `img_heat_03_tip`: *File:Kuala Lumpur Malaysia National-Library-of-Malaysia-01.jpg* by CEphoto, Uwe Aranas (CC BY-SA 3.0)
  - `img_heat_04_unit`: *File:Urban heat island.svg* by TheNewPhobia (Public Domain)
  - `img_heat_04_example`: *File:Path near Beaver Lake in Mount Royal Park.JPG* by Kevstan (CC BY-SA 3.0)
  - `img_heat_04_tip`: *File:Overhead covered walkway.jpg* by Downtowngal (CC BY-SA 3.0)
  - `img_haze_01_unit`: *File:Haze in Kuala Lumpur.jpg* by servus / Wikimedia Commons (CC BY-SA 2.0)
  - `img_haze_01_summary`: *File:PM2.5 size.jpg* by U.S. EPA OAQPS (Public Domain)
  - `img_haze_01_example`: *File:Fires and Smoke in Sumatra (14651).jpg* by Jesse Allen / NASA Earth Observatory (Public Domain)
  - `img_haze_02_unit`: *File:HazeAmpangKualaLumpur.JPG* via Wikimedia Commons (CC BY-SA 3.0)
  - `img_haze_02_example`: *File:Satellite image of 2013 Southeast Asian haze - 20130619.jpg* by Jeff Schmaltz / NASA Earth Observatory (Public Domain)
  - `img_haze_03_unit`: *File:Alveoli.svg* by helix84 (CC BY 2.5)
  - `img_haze_03_example`: *File:An Asthma patient taking medication using an inhaler.png* by myUpchar (CC BY-SA 4.0)
  - `img_haze_04_unit`: *File:3M 9132 N95 Mask.jpg* by ASHillocks (CC BY-SA 4.0)
  - `img_haze_04_summary`: *File:FFP and Surgical Face masks used during Coronavirus pandemic COVID-19.jpg* by NurseTogether (CC BY 4.0)
  - `img_haze_04_example`: *File:HEPA Filter diagram en.svg* by LadyofHats (Public Domain)
* **Human Verification, Testing & Modification:**
  - Visually inspected downloaded Wikimedia photos and custom-rendered diagrams for clarity, Malaysian/UM relevance, degree-symbol typography, and zero text clipping.
  - Verified no files in `feature/assessment`, `feature/explorer`, `feature/quiz`, or `feature/resources` were altered.
  - Executed `./gradlew.bat testDebugUnitTest assembleDebug lintDebug --console=plain`: `BUILD SUCCESSFUL` with all 57 unit tests passing across 7 suites (`MicroLearningTest`: 28/28, `AiJsonValidatorTest`: 10/10, `ScoringEngineTest`: 8/8, `ResourceFilterTest`: 5/5, `AssetSeedDataTest`: 4/4, `ScenarioQuizViewModelTest`: 1/1, `ExampleUnitTest`: 1/1; 0 failures, 0 skipped) and 0 lint errors/warnings on Module 2 layouts, Kotlin sources, or drawables.
  - Executed `./gradlew.bat assembleDebugAndroidTest assembleRelease --console=plain`: `BUILD SUCCESSFUL` including `minifyReleaseWithR8` and `convertShrunkResourcesToBinaryRelease`.

---

### Log Entry #013: Week 9 Cross-Module Integration, Conflict Resolution & Full System Verification
* **Date:** 2026-12-11
* **Member / Role:** Lau Wei Zhong (Role 1: Leader & Shell Lead — Integration)
* **AI Tool Used:** Antigravity (Powered by Gemini)
* **Task Objective:** Consolidate all pending team feature branches (`feature/role6-explorer-resources`, `feature/role3-microlearning-module`, and `feature/role4-ai-quiz-pipeline`) into `main`, resolve build/manifest merge conflicts between Role 4 and Role 5, add missing unit tests for Role 5's environmental status and AI client guard, sync `develop` with `main`, and verify the unified build and unit test suite.
* **Specific Prompts Inputted:**
  ```text
  track each person task
  u solve all for them
  ```
* **AI Output Received:**
  - Merged `origin/feature/role6-explorer-resources` (Week 8–9 Explorer impact matrix, rotation state, landscape directory polish, `ExplorerScenariosTest`, expanded `ResourceFilterTest`), `origin/feature/role3-microlearning-module` (Week 10 offline visual illustrations and tests), and `origin/feature/role4-ai-quiz-pipeline` (async AI quiz client, strict JSON validation, balanced category selection, `QuizQuestionProviderTest`) into `main`.
  - Resolved merge conflicts in `app/build.gradle.kts` (supporting `AI_API_KEY` from both `local.properties` and Gradle properties) and `app/src/main/AndroidManifest.xml` (deduplicated `INTERNET` permission).
  - Removed unused `FormBody` import and commented stub code from `feature/quiz/AiQuestionClient.kt`.
  - Added `app/src/test/java/com/um/climateready/EnvironmentAndAiClientTest.kt` (4 unit tests verifying `DataSourceStatus` badges, `EnvironmentalStatus` station attribution/fallback messages, and `AiQuestionClient` blank-key guard).
* **Human Verification, Testing & Modification:**
  - Verified rotation state retention in `QuizFragment.kt` and environmental status banner binding in `HomeFragment.kt` after merging all branches.
  - Executed `./gradlew.bat testDebugUnitTest assembleDebug --console=plain`: `BUILD SUCCESSFUL` with all **88 unit tests passing across 10 suites** (`MicroLearningTest`: 28/28, `AiJsonValidatorTest`: 21/21, `ResourceFilterTest`: 10/10, `ScoringEngineTest`: 8/8, `QuizQuestionProviderTest`: 7/7, `AssetSeedDataTest`: 4/4, `EnvironmentAndAiClientTest`: 4/4, `ExplorerScenariosTest`: 4/4, `ScenarioQuizViewModelTest`: 1/1, `ExampleUnitTest`: 1/1; 0 failures, 0 errors, 0 skipped).
  - Synced `develop` with `main` so all 6 roles share a single verified integration baseline.

---

### Log Entry #014: Role 5 Client API Adapters, Environmental Status Engine & Trigger Logic
* **Date:** 2026-12-12
* **Member / Role:** Loo Jiun Wei (Role 5: Backend/APIs & Triggers Lead)
* **AI Tool Used:** Android Studio AI Agent / Gemini
* **Task Objective:** Implement Role 5 client API adapters, secure build config key injection (`AI_API_KEY` from `local.properties`), `EnvironmentalStatus` data model (`LIVE`, `CACHED`, `UNAVAILABLE`), `EnvironmentRepository` with robust OkHttp error handling and SharedPreferences fallback caching, and Home Dashboard environmental status banner binding in `HomeFragment.kt`.
* **Specific Prompts Inputted:**
  ```text
  Role 5 Assignment: Environmental Data Adapter & Status Model.
  Please create:
  1. EnvironmentalStatus.kt: Data model containing status (LIVE, CACHED, UNAVAILABLE), temperature/rain/API value, station name ("Petaling Jaya Station"), and observed timestamp.
  2. EnvironmentRepository.kt: Fetches weather/air quality data with caching and error handling. If offline or error, gracefully returns cached snapshot with CACHED badge, or UNAVAILABLE badge.
  3. UI Helper to bind environmental status banner into Home Dashboard.
  Kotlin + ViewBinding.
  ```
* **AI Output Received:**
  - `core/model/EnvironmentalStatus.kt`: Data model and `DataSourceStatus` enum (`LIVE`, `CACHED`, `UNAVAILABLE`).
  - `data/repository/EnvironmentRepository.kt`: Repository fetching environmental data with 5-second OkHttp timeouts and SharedPreferences fallback caching.
  - `feature/shell/HomeFragment.kt`: Wired `EnvironmentRepository` to dynamically bind live, cached, or unavailable environmental status readings and badges into the Home dashboard banner (`tv_status_badge` and `tv_status_desc`).
* **Human Verification, Testing & Modification:**
  - Executed `./gradlew assembleDebug`: confirmed zero compilation errors and clean APK packaging.
  - Executed `./gradlew testDebugUnitTest`: verified all unit tests passed successfully.

---

### Log Entry #015: Week 9–10 Major Feature Expansion — Dual-Mode AI Quiz, 3D Earth Spheroid Simulator & UX Overhaul
* **Date:** 2026-12-11 – 2026-12-12
* **Member / Role:** Lau Wei Zhong (Role 1: Leader & Integration)
* **AI Tool Used:** Antigravity (Powered by Gemini)
* **Task Objective:** Expand core interactive capabilities across Modules 1–4: first-launch mandatory Pre-Assessment & draft persistence, 3-tab Micro-Learning detail sheet with mandatory Knowledge Check completion gate, live 12-hour weather forecast chart, dual-mode AI Scenario Quiz (8-question AI Real-Time Quiz with 1-hour startup auto-generation cooldown + Custom Extra Practice + Quiz History + 50 extracted scenario illustrations), and interactive 3D Earth Spheroid & Climate Factor Simulator (`CO₂`, `CH₄`, `Deforestation`, `Clean Energy`) covering 14 global/local regions.
* **Specific Prompts Inputted:**
  ```text
  Implement comprehensive UI/UX scannability overhaul across Modules 2, 3, and 4 (strictly Kotlin + XML + ViewBinding + Material 3, no Compose, no quiz timers):
  - Module 1: save draft progress on exit and enforce pre-assessment on first launch.
  - Module 2: 3-tab bottom sheet (Overview, Campus Tip, Quiz) and require answering Knowledge Check before marking complete.
  - Module 3: live weather + 12h prediction chart, 8-question AI Real-Time Quiz (3 auto-generated AI questions with 1-hour cooldown + 5 fresh bank questions), Custom Extra Practice mode, 50 bundled scenario illustrations, and QuizHistoryActivity.
  - Module 4: interactive 3D Earth spheroid with 5 oceans, 7 continents, Malaysia, and Universiti Malaya, dynamic climate factor simulation, 6-step ViewPager2 greenhouse carousel, and IPCC AR6 warming slider.
  ```
* **AI Output Received:**
  - `data/repository/AiQuizCacheRepository.kt` & `QuizHistoryRepository.kt`: 1-hour AI batch caching with concurrency guard (`AtomicBoolean`), startup prefetch in `MainActivity`, and persistent quiz review history.
  - `feature/quiz/ScenarioQuizActivity.kt`, `QuizHistoryActivity.kt`, `WeatherForecastChartView.kt`, and 50 extracted `drawable-nodpi/ic_quiz_sq_*.jpg` illustrations.
  - `feature/explorer/EarthGlobeView.kt`, `ClimateSimulatorEngine.kt`, `EarthRegionsData.kt`, `GreenhouseStepAdapter.kt`, and `GreenhouseDiagramView.kt`.
  - Updated `AssessmentRepository.kt`, `LessonDetailBottomSheet.kt`, `QuizFragment.kt`, `ExplorerFragment.kt`, and Settings API key input + connection test.
* **Human Verification, Testing & Modification:**
  - Verified first-launch Pre-Assessment flow, draft restoration, 1-hour AI cooldown countdown, offline bank fallback, and 3D globe region selection on emulator (`Medium Phone API 37`).
  - Executed `./gradlew assembleDebug` and `./gradlew testDebugUnitTest`: all builds and unit tests passed.

---

### Log Entry #016: Week 10 Location Detection, WorkManager Weather Alerts & Code Quality Overhaul
* **Date:** 2026-12-13 – 2026-12-14
* **Member / Role:** Lau Wei Zhong (Role 1: Leader & Integration)
* **AI Tool Used:** Antigravity (Powered by Gemini)
* **Task Objective:** Add phone location area detection (`DeviceLocationProvider`) and WorkManager background weather/morning notifications (`WeatherAlertWorker`, `MorningWeatherWorker`), and execute a full codebase quality overhaul: split `EnvironmentRepository` into focused components, add full MVVM ViewModels for all remaining fragments, eliminate all `DrawAllocation`, `Overdraw`, `UnusedResources`, and `ContentDescription` lint warnings, and secure local API key preferences from cloud backup.
* **Specific Prompts Inputted:**
  ```text
  Add phone location area detection and WorkManager notifications for next-hour rain, current high temperature, and conditional morning weather briefings.
  Review and fix code quality issues: split EnvironmentRepository into WeatherApiClient/WeatherForecastParser/WeatherCacheStore, add ViewModels for Home/Quiz/Explorer/Resources, eliminate DrawAllocation in EarthGlobeView, fix overdraw/unused resources/contentDescriptions, cache AI cooldown batch in memory, and exclude API key prefs from backup rules.
  ```
* **AI Output Received:**
  - `core/util/DeviceLocationProvider.kt` and `core/notification/` (`WeatherAlertEvaluator.kt`, `WeatherNotificationHelper.kt`, `WeatherAlertWorker.kt`, `MorningWeatherWorker.kt`, `WeatherAlertScheduler.kt`).
  - Split weather data layer into `WeatherApiClient.kt`, `WeatherForecastParser.kt`, and `WeatherCacheStore.kt`.
  - Added `HomeViewModel.kt`, `QuizHubViewModel.kt`, `ExplorerViewModel.kt`, and `ResourcesViewModel.kt`.
  - Preallocated `Paint`/`Path`/`RectF` fields in `EarthGlobeView.kt` (28 → 0 `DrawAllocation` warnings), added `res/raw/keep.xml` (59 → 0 `UnusedResources`), removed root overdraw (16 → 0), added `contentDescription` / `importantForAccessibility="no"` (7 → 0), and updated `backup_rules.xml` & `data_extraction_rules.xml`.
  - Added `WeatherAlertEvaluatorTest.kt` and `FontScalePreferencesTest.kt`, expanding unit tests to **110 passing tests across 12 suites**.
* **Human Verification, Testing & Modification:**
  - Verified all alert evaluation thresholds (next-hour rain, `>= 34°C` heat, abnormal morning briefing) via JUnit tests.
  - Executed `./gradlew testDebugUnitTest`, `./gradlew lintDebug`, and `./gradlew assembleDebug`: 110/110 tests passed with 0 Kotlin compiler warnings.

---

### Log Entry #017: Week 10 Accessibility (WCAG 2.1), Dark Mode Cold-Start Fix, Globe Multi-Touch & Release Hardening
* **Date:** 2026-12-15
* **Member / Role:** Lau Wei Zhong (Role 1: Leader & Integration)
* **AI Tool Used:** Antigravity (Powered by Gemini)
* **Task Objective:** Harden inclusive UX and runtime stability: implement WCAG 2.1 `48dp` touch targets and 4-stop in-app text-only font scaling (`FontScalePreferences`), eliminate Dark Mode cold-launch white window background flashes (`ClimateReadyApp`), fix 3D globe pinch-to-zoom camera jump and double-tap focus, fix Greenhouse carousel large-font clipping, replace Custom Practice quantity chips with a `5..20` stepper + direct input, clean up `Module 1–5` UI prefixes, and verify R8 release minification.
* **Specific Prompts Inputted:**
  ```text
  Implement WCAG 2.1 dynamic font scaling (text-only 4-stop horizontal Slider), fix Dark Mode white background on launch, fix EarthGlobeView pinch-to-zoom jumping and double-tap zoom, fix Greenhouse carousel bottom badge clipping under large font, replace Custom Practice quantity selector with 5..20 +/- stepper and direct number input, remove Module 1-5 subtitle labels, and audit/fix runtime and R8 release bugs.
  ```
* **AI Output Received:**
  - `ClimateReadyApp.kt` & `core/util/FontScalePreferences.kt` (text-only `fontScale` context wrapper preserving Dark Mode `uiMode`).
  - Updated `EarthGlobeView.kt` (`hadMultiTouchInGesture` guard, `isQuickScaleEnabled = false`, `onSingleTapConfirmed` pin tap handling).
  - Updated `ExplorerFragment.kt` (dynamic `fontScale`-aware `ViewPager2` height), `QuizFragment.kt` (`5..20` quantity stepper with auto-clamp to 20), and `EnvironmentRepository.kt` (`-` Live Focus & balanced all-theme quiz when weather is normal).
  - Fixed 6 runtime/Dark Mode/Slider/R8/Gson bugs across Activities and ProGuard keep rules.
* **Human Verification, Testing & Modification:**
  - Verified on `Medium Phone API 37` emulator in Light Mode, Dark Mode, and 100%–140% font scales.
  - Executed `./gradlew assembleDebug`, `./gradlew assembleRelease` (with R8 minification), and `./gradlew testDebugUnitTest` (110/110 tests passing).

---

### Log Entry #018: Week 10 Final UI/UX Polish, Emergency Quick-Dial, Explorer Split & Documentation Sync
* **Date:** 2026-12-16
* **Member / Role:** Lau Wei Zhong (Role 1: Leader & Integration)
* **AI Tool Used:** Antigravity (Powered by Gemini)
* **Task Objective:** Execute final UI/UX polish across all 5 modules and sync project documentation (`README.md`, `docs/DEVELOPMENT_PLAN_AI_GUIDE.md`, `AI_USAGE_LOG.md`) with the finalized codebase.
* **Specific Prompts Inputted:**
  ```text
  Implement selected UI/UX polish recommendations:
  1. Compact Settings dialog (horizontal theme toggle + live font-size preview card).
  2. Pinned 24/7 Emergency Quick-Dial bar (999 / UM Security) and phone/portal icons in Directory.
  3. Unified rounded pill badges, circular Assessment Result score ring, and Material 3 Snackbars.
  4. Collapsible Micro-Learning header (CoordinatorLayout + AppBarLayout), stabilized BottomSheet height, and tap-to-jump Quiz unlock banner.
  5. Updated Quiz History copy, illustrated empty state with CTA, and color-bordered question review cards.
  6. Quiz session top LinearProgressIndicator and mid-quiz exit confirmation dialog.
  7. Explorer top segmented toggle (3D Earth Simulator vs. Mechanism & Scenarios) and Material 3 Sliders.
  8. Follow device system display refresh rate and remove duplicate live weather metrics in AI Quiz header.
  9. Update all project documentation to match the current app state.
  ```
* **AI Output Received:**
  - Updated layouts and controllers across `HomeFragment`, `ResourcesFragment`, `ResourceAdapter`, `AssessmentResultFragment`, `LearningFragment`, `LessonDetailBottomSheet`, `QuizFragment`, `QuizHistoryActivity`, `ScenarioQuizActivity`, `ExplorerFragment`, `ExplorerViewModel`, and `DisplayRefreshHelper`.
  - Added vector drawables `ic_phone_call.xml`, `ic_open_external.xml`, and `bg_box_rounded_10dp.xml`.
  - Updated `README.md`, `docs/DEVELOPMENT_PLAN_AI_GUIDE.md`, and `AI_USAGE_LOG.md` to match the final verified codebase.
* **Human Verification, Testing & Modification:**
  - Resolved Windows `ReadOnly` directory attribute lock on `app\build` and verified clean `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` (100% pass, 0 warnings).
  - Verified updated UI screens on `Medium Phone API 37` emulator and pushed all commits to both `main` and `develop`.

---

*(Team members: please append your sprint log entries below following this standard template after each completed feature)*

### Log Entry Template (Copy for new entries):
```markdown
### Log Entry #[Number]: [Sprint / Module Title]
* **Date:** YYYY-MM-DD
* **Member / Role:** [Your Name] (Role [X]: [Module])
* **AI Tool Used:** [Antigravity / Android Studio AI / Gemini]
* **Task Objective:** [Brief 1-sentence goal]
* **Specific Prompts Inputted:**
  ```text
  [Paste exact prompt used here]
  ```
* **AI Output Received:**
  [Brief summary of code snippets / boilerplate generated]
* **Human Verification, Testing & Modification:**
  [Explain how you reviewed, modified, and tested the code on emulator / unit tests to ensure it met course specifications]
```

