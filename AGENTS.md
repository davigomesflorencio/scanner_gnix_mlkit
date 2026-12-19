# AGENTS.md

Guidelines, architecture patterns, and style rules for **Scanner MLKIT** (`com.davi.dev.scannermlkit`).

---

## 1. Tech Stack & SDK Targets

- **Language / Build:** Kotlin `2.2.21`, Android Gradle Plugin `9.0.0`, Gradle `9.2.1`, KSP `2.3.15`
- **Android SDK:** `minSdk = 34`, `compileSdk = 36`, `targetSdk = 36`
- **Java Toolchain:** `JavaVersion.VERSION_11` bytecode target; **JDK 21** is required when running Robolectric tests against `targetSdk = 36`
- **UI:** Jetpack Compose (BOM `2026.02.00`), Material 3 (`1.4.0`), Adaptive Navigation Suite, Navigation 3 (`androidx.navigation3`)
- **PDF & Scanning:** Google ML Kit Document Scanner & Barcode Scanning, CameraX, iTextPDF `9.5.0`, PdfBox-Android
- **Data & Backend:** Room (with KSP and exported schemas under `app/schemas/`), DataStore Preferences, Supabase (`auth-kt`, `postgrest-kt`), Google Play Billing `9.1.0`
- **Dependencies:** Manage all versions and library coordinates in `gradle/libs.versions.toml` (do not hardcode versions in `app/build.gradle.kts`).

---

## 2. Project Structure & Architecture

The app follows a layered Clean Architecture package layout under `app/src/main/java/com/davi/dev/scannermlkit/`:

- `domain/` — Pure business models (`model/`), enums (`enums/`), repository interfaces (`repository/`), PDF/QR/date utilities (`pdf/`, `qrcode/`, `date/`), and extensions (`extensions/`). Keep `domain` free of Compose UI composables and framework-heavy implementations.
- `data/` — Room database/DAOs (`local/`), Paging sources (`paging/`), and repository implementations (`repository/`).
- `presentation/` —
  - `screens/` — Feature screens grouped by feature (`home/`, `account/`, `mergePdf/`, `splitPdf/`, `protectPdf/`, `compressPdf/`, `watermarkPdf/`, `history/`, `paywall/`, `signIn/`, `signUp/`, `welcome/`, `legal/`, `loginRequired/`, `signaturepad/`, `allPdf/`, `viewDocumentPdf/`, `selectDocumentPdf/`, `scannerDocument/`, `scannerQrCode/`).
  - `screens/viewModel/` — `ViewModel` / `AndroidViewModel` classes owning screen state and business orchestration.
  - `components/` — Reusable UI components (`appBar/`, `bottomBar/`, `camera/`, `feedback/`, etc.).
  - `navigation/` — Navigation 3 routes (`Routes`), top-level `Destination`, `AppNavHost`, and navigation helpers (`BackStackExt`, `UseBlocked`).
  - `theme/` — Material 3 theme, colors, and typography.

### Architectural Rules
- Depend on interfaces from `domain/repository/` in ViewModels (e.g., `UserPreferencesRepository`, `AppLocaleManager`, `UsageRepository`, `BillingRepository`, `AuthRepository`) so ViewModels remain testable with fakes.
- Never hardcode secrets (`SUPABASE_URL`, `SUPABASE_KEY`, `GOOGLE_CLIENT_ID`) in source files; they are injected via `BuildConfig` from `local.properties` or CI environment variables.
- Keep `MainActivityKt.supabase` lazy/isolated from unit tests: tests must not trigger `MainActivityKt.supabase` initialization when `local.properties` is absent (such as in CI).

---

## 3. Code Style & Formatting

- **Formatter:** Spotless + `ktlint` configured in `build.gradle.kts` (`ktlint_standard_max-line-length` is disabled).
- **File Length Limit:** Every `.kt` file under `app/src/` **must not exceed 500 lines**, enforced by `./gradlew checkFileLength`. Split large screens or helpers into focused files before hitting the limit.
- **Comments & Docstrings:** Keep comments concise and explain *why*, not *what*. Preserve existing unrelated comments and docstrings.
- **Run before pushing:**
  ```bash
  ./gradlew spotlessCheck checkFileLength --console=plain
  ```
  To auto-format Kotlin files:
  ```bash
  ./gradlew spotlessApply
  ```

---

## 4. Localization & Resources

- **Supported Languages:**
  - `app/src/main/res/values/strings.xml` — English (default fallback)
  - `app/src/main/res/values-es/strings.xml` — Spanish
  - `app/src/main/res/values-pt/strings.xml` — Portuguese
- **Per-App Language Config:** Declared in `app/src/main/res/xml/locales_config.xml` and referenced via `android:localeConfig="@xml/locales_config"` in `AndroidManifest.xml`.
- **Runtime Switching:** Managed through `AppLocaleManager` / `AndroidAppLocaleManager` using `android.app.LocaleManager` (guarded with `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU`).
- **Rule:** Never hardcode user-facing strings in Kotlin/Compose code. Every new string or plural key added to `values/strings.xml` must also be added to `values-es/strings.xml` and `values-pt/strings.xml`.

---

## 5. Testing & Coverage Standards

- **Frameworks:** JUnit 4, Robolectric `4.16`, `androidx.test:core`, `androidx.paging:paging-testing`, `ktor-client-mock`, and Compose UI Test (`androidx.compose.ui:ui-test-junit4`) for JVM E2E tests.
- **Test Location:** Put unit tests and Robolectric/Compose E2E tests under `app/src/test/java/com/davi/dev/scannermlkit/`:
  - Unit tests mirror the production package (`domain/...`, `data/...`, `presentation/screens/viewModel/...`).
  - E2E Compose UI tests live under `presentation/e2e/`.
- **Coverage Gate:** JaCoCo (`:app:jacocoTestCoverageVerification`) enforces **>= 70% line coverage per class** for all verified classes.
- **Run locally:**
  ```bash
  ./gradlew :app:jacocoTestCoverageVerification --console=plain
  ```
  HTML report output: `app/build/reports/jacoco/jacocoTestReport/html/index.html`.

---

## 6. Git & CI/CD Workflow

- **Branches:** Create feature/fix/docs branches from an up-to-date `main` (e.g., `feat/...`, `fix/...`, `ci/...`, `docs/...`).
- **Commits:** Use Conventional Commits (`feat:`, `fix:`, `ci:`, `docs:`, `refactor:`, `test:`, `perf:`).
- **Pull Request Checks (required before merge):**
  1. **Build Debug** (`.github/workflows/build_debug.yml`) — `./gradlew :app:assembleDebug`
  2. **Lint** (`.github/workflows/lint.yml`) — `./gradlew spotlessCheck checkFileLength`
  3. **Test Coverage** (`.github/workflows/test_coverage.yml`) — `./gradlew :app:jacocoTestReport` + PR coverage comment + `./gradlew :app:jacocoTestCoverageVerification` (>= 70% per class)
  4. **Gemini Review** (`.github/workflows/gemini_review.yml`) — Automated PR review
- **Release Workflows (tags on `main`):**
  - `beta-*` (`.github/workflows/release_beta.yml`) — Runs `bundle exec fastlane beta` to publish an AAB to Google Play closed testing (`alpha` by default).
  - `v*` (`.github/workflows/release_production.yml`) — Runs lint, unit & E2E tests, 70% coverage verification, and `bundle exec fastlane production` to publish an AAB to Google Play `production`.
