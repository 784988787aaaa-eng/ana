# MASTER PLAN — الدفتر الذكي (`ana`) Production Hardening

**Branch:** `audit/production-hardening`
**Strategy:** Fix build baseline & design foundation first → UI/RTL/motion/microcopy → Financial core characterization → Architecture & hygiene → Backup/Restore/Notifications → Security & Offline-first Licensing + Standalone Companion Activator App → Release optimization, Merchant QA, and Final Verification.

> Every phase must end with passing relevant tests/lint/build (or honest `Unverified` note if environment-blocked), updated `docs/AUDIT_LOG.md` & `docs/MASTER_PLAN.md`, and a clean Git commit.

---

## Phase 0 — Discovery, Governance & Plan *(In Progress → Completing Now)*
- [x] Full read-only scan of `ana` (`248` main `.kt`, `100` unit test `.kt`, `3` androidTest `.kt`, `cloudflare/`, `app/src/main/assets/`, `res/`).
- [x] Isolated branch `audit/production-hardening` created from `main`.
- [x] `AGENTS.md` created as permanent repo constitution.
- [x] 4 modular rules created in `.agents/rules/`.
- [x] 6 specialized skills created in `.agents/skills/*/SKILL.md`.
- [x] `docs/MASTER_PLAN.md`, `docs/AUDIT_LOG.md`, `docs/USER_QA_REPORT.md` created.
- [ ] Baseline Gradle build/test diagnosis (currently blocked on resolving `org.jetbrains.kotlin.plugin.compose:2.2.10` in Gradle `9.3.1` — to fix in Phase 1).

## Phase 1 — Build Baseline & Zero-Regression Safety Net
- [ ] Diagnose and fix Gradle plugin/test execution (`testDebugUnitTest`) without breaking CI compatibility (check `settings.gradle.kts` / `gradle.properties` / proxy / plugin repo resolution).
- [ ] Run full baseline `testDebugUnitTest` (100 test files) and capture exact baseline pass/fail count.
- [ ] Run `lintDebug` and capture baseline warnings/errors.

## Phase 2 — Design System, Typography, Dark Contrast, Motion & Arabic RTL
*Already-identified real defects to address first:*
- [ ] **Typography (`res/font/cairo.ttf` & `ui/theme/Type.kt`):** Currently a single 33KB static Regular (`OS/2 usWeightClass = 400`) file mapped to 5 weights (`Normal`..`ExtraBold`). Check adding proper static Cairo weights (400/500/600/700) for crisp API 24+ Arabic hierarchy without bloating APK. Keep `letterSpacing = 0.sp`.
- [ ] **Dark-mode contrast (`ui/theme/Color.kt`):** Fix low-contrast `BrandPrimaryDark = 0xFF4B36A2` on `#121212`/`#1E1E1E` (leverage `BrandPrimaryLight` / accessible purple), and brighten `NeutralTextTertiaryLight` (`#888888` ≈ 3.54:1) & `NeutralTextTertiaryDark` (`#777777` ≈ 3.6:1) to meet WCAG AA `>= 4.5:1`.
- [ ] **Token unification (`DesignTokens.kt` vs `DialogTokens.kt`):** Eliminate conflicting enter/exit durations (`160/120` vs `150/110` vs stale KDoc `120/90`). Derive `MizanDialogTokens` motion from `MizanAnimationTokens` and align `buttonHeight` (`44.dp` → `MizanTouchTarget.minimum` `48.dp` where appropriate without breaking dialogs).
- [ ] **Zero hardcoded colors (9 hits found):** Replace raw `Color(0x...)` in `AppLockScreen.kt`, `SecuritySetupForm.kt`, `PasscodeKeypadContent.kt`, `CustomerAutoCommunicationSection.kt`, and `SmartAutoCommunicationToggles.kt` with semantic `MizanColors` tokens.
- [ ] **Dialog/sheet & screen audit:** Audit key dialogs (`MizanAnimatedDialog`, `AddCustomerPopup`, `AddTransactionPopup`, `CustomerHistoryOverlay`, `LicenseDialog`, `BackupRestoreBottomSheet`, `AppLockScreen`, `SettingsView`, `TrashScreen`) for keyboard overlap (`imePadding`), small-screen overflow/scroll, empty/loading/error/undo states, and responsive layout.
- [ ] **Reports & sharing polish:** Audit `PdfReportGenerator` / `data/serialization/pdf/` and `data/serialization/excel/` for clean merchant-ready Arabic RTL formatting and totals clarity.
- [ ] **Microcopy & dead strings:** Move any stray hardcoded UI text (`"0"`, emoji-only labels where clarity helps) cleanly, reconcile `.slb` vs `.sna` terminology across `strings.xml`/UI/README, and remove dead `admin_*` & `drawer_admin_licenses_label` strings (0 references in `app/src/main/java/`).

## Phase 3 — Financial Core & Data Integrity Audit
- [ ] Audit `FinancialPolicy.kt`, `HabayebFinancialCalculator.kt`, `ExchangeRateHelper.kt`, `CustomerHistoryCalculator.kt`, `MathEvaluator.kt`, `RecurringRepository.kt`, `RecurringScheduleCalculator.kt`, `HabayebMutationRepository.kt`, `BigDecimalConverter.kt`.
- [ ] Check atomic transactions (`database.withTransaction`), missing/zero rate guards, huge amounts, decimals, edits after save, delete/restore round-trip, timezone boundaries, and Arabic/Persian digit handling.
- [ ] Add characterization tests for any uncovered edge case discovered (zero behavioral regression).

## Phase 4 — Backup, Restore, Notifications & Scheduling Hardening
- [ ] **`BackupEngine.kt`:** Protect existing daily auto-backup from being silently overwritten during `restoreBytes` pre-restore safety snapshot; ensure clean rollback safety and clear errors.
- [ ] **`BackupScheduler.kt`:** Fix `ExistingPeriodicWorkPolicy.UPDATE` pushing back the 23:55 daily backup timer on every cold launch; ensure reboot persistence & idempotency.
- [ ] **`BackupNotificationManager.kt`:**
  - Verify `R.drawable.ic_splash_logo` suitability as notification small icon (add proper monochrome vector icon if needed).
  - Guard `PendingIntent` (`ACTION_VIEW` custom MIME) against missing handler / `ActivityNotFoundException` (fallback to opening `MainActivity`).
  - Move hardcoded Arabic channel/description strings to `res/values/strings.xml`.
- [ ] Audit `DailyBackupWorker.kt`, `TrashCleanupWorker.kt`, `LicenseVerificationWorker.kt`, `CloudArchiveStore.kt` (also fix empty `catch` blocks found at lines 220 & 460).

## Phase 5 — Architecture, Code Hygiene & Performance
- [ ] Clean all 7 empty `catch` blocks found (`PrivacyPolicyDialog.kt:100`, `HabayebFinanceViewModel.kt:464`, `MasterBookletPdfEngine.kt:137,194`, `CloudArchiveStore.kt:220,460`, `TrashJsonSerializer.kt:74`).
- [ ] Remove dead `admin_*` strings in `res/values/strings.xml` and dead `hasAdminPin`/`validateAdminPin`/`PREF_ADMIN_PIN_HASH` in `AppSecurityManager.kt`.
- [ ] Audit `AppSecurityManager.kt` (migrate deprecated `MasterKeys.getOrCreate` → `MasterKey.Builder`).
- [ ] Audit `FinanceApplication.kt` startup path, main-thread work, unused imports, duplicate helpers, and Lint warnings across modules.
- [ ] Audit `app/proguard-rules.pro` & `app/build.gradle.kts` release shrinking/minification settings (verify `assembleRelease` succeeds and doesn't break Room/WorkManager/crypto).

## Phase 6 — Security Hardening, Local Licensing & Companion Activator App
- [ ] **`LicenseStore.kt`:** Fix `clearAccountSession()` resetting `lastSeenAt = 0L` (clock-rollback bypass vector!).
- [ ] **`LicenseCrypto.kt` & `LicenseRepository.kt`:**
  - Review missing `license_account_public.pem` asset handling (graceful error instead of raw `FileNotFoundException` if account JWT ever hits offline path).
  - Verify `DeviceIdentity.kt` privacy, stability, and Mod-32 check-character contract.
  - Ensure expired/revoked state never blocks viewing/exporting/backing up user data.
  - Review `LicenseDialog.kt` copy/paste UX & clear status messaging.
- [ ] **AndroidManifest & least privilege audit:** Verify permissions (`READ_CONTACTS`, `POST_NOTIFICATIONS`, legacy storage `maxSdkVersion="28"`), `file_paths.xml`, `allowBackup="false"`.
- [ ] **Build Standalone Companion License Activator App (`tools/license-activator/`):**
  - Completely isolated from `:app` APK (`settings.gradle.kts` does not bundle it into `:app`).
  - Clean local web/desktop or JVM/HTML-or-Compose-free zero-dependency Arabic RTL app + CLI/library (e.g., Node.js/Python or pure JVM Gradle subproject — pick the cleanest option requiring zero brittle setup, with an offline Arabic RTL GUI + automated cross-check against `app`'s `LicenseCrypto` & `DeviceIdentity` contract!).
  - Features:
    1. Generate & manage local ECDSA P-256 (`secp256r1`) keypairs (never commits real production private key to Git; `.gitignore` guards `keys/`, `*.pem` private, `registry.json`).
    2. Export `# kid: LOCALx` public key PEM ready to paste into `app/src/main/assets/license_local_ec_public.pem`.
    3. Validate customer `SLD-XXXX-XXXX-XXXX` device codes (identical Mod-32 check-character algorithm).
    4. Issue compact signed `SLK1.<b64url-payload>.<b64url-p1363-sig>` tokens (`LIFETIME` or `TRIAL` with configurable duration).
    5. Local issuance registry (customer name, business, device code, plan, licenseId, issuedAt, notes) — kept strictly out of the token & out of Git.
    6. WhatsApp-ready share message + copy token button.
    7. Full automated test suite proving token verification round-trip compatibility with `LicenseCrypto.kt`.
- [ ] Document owner key-generation & key-rotation SOP cleanly in `tools/license-activator/README.md`.

## Phase 7 — Real-World Merchant QA & Final Verification
- [ ] Trace all 8 busy-merchant journeys in code and record predicted negative reviews + fixes in `docs/USER_QA_REPORT.md`.
- [ ] Run final `testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`, and activator app test suite.
- [ ] Verify clean `git status` (zero untracked secrets/keys/artifacts), update `docs/AUDIT_LOG.md` & `docs/MASTER_PLAN.md`, and write final concise Arabic executive summary (including exact manual device QA checklist).
