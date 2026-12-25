# AUDIT LOG — الدفتر الذكي (`ana`)

Live per-file/per-module tracker so work can resume seamlessly across sessions without repeating completed checks.

**Legend:** `Healthy` (no edit needed) | `Defect Found` (queued) | `Improved` (fixed & verified) | `Deferred` (documented reason) | `Unverified` (needs real device / env)

| Module / File | Area | Status | Finding / Action | Verification |
|---|---|---|---|---|
| `build.gradle.kts`, `settings.gradle.kts`, `gradle/libs.versions.toml` | Build | Defect Found | `testDebugUnitTest` failed in Phase 0 due to `org.jetbrains.kotlin.plugin.compose:2.2.10` resolution failure (`plugins.gradle.org` returns HTTP 200 via `curl`, investigate in Phase 1). | Phase 1 |
| `app/build.gradle.kts` | Build/Release | Healthy (review Phase 5) | `minSdk=24`, `targetSdk=36`, `isMinifyEnabled=true`, `isShrinkResources=true`, `localeFilters=["ar"]`. | Pending Phase 5 |
| `app/proguard-rules.pro` | Build/R8 | Defect Found (minor) | Review `-verbose` flag and broad keeps in Phase 5. | Pending Phase 5 |
| `app/src/main/AndroidManifest.xml` | Security | Healthy (review Phase 6) | `allowBackup=false`, `maxSdkVersion=28` on storage perms, `FileProvider` non-exported. Check `READ_CONTACTS` rationale & WorkManager initializer removal. | Pending Phase 6 |
| `app/src/main/res/font/cairo.ttf` | Typography | Defect Found | Single static 33 KB file (`OS/2 usWeightClass = 400`, no `fvar`). All 5 Compose weights (`Normal`..`ExtraBold`) point to same Regular weight. | Pending Phase 2 |
| `app/src/main/ui/theme/Type.kt` | Typography | Defect Found | `letterSpacing = 0.sp` & `ArabicLineHeightStyle` are clean; weight mapping needs real font weights in Phase 2. | Pending Phase 2 |
| `app/src/main/java/.../ui/theme/Color.kt` | Design/Contrast | Defect Found | `BrandPrimaryDark` equals `BrandPrimary` (`#4B36A2`, low contrast on dark surfaces). `NeutralTextTertiaryLight` (`#888888`) & `NeutralTextTertiaryDark` (`#777777`) below WCAG AA 4.5:1. | Pending Phase 2 |
| `app/src/main/java/.../ui/theme/DesignTokens.kt` | Design/Motion | Defect Found | Conflicting dialog motion durations vs `DialogTokens.kt` (`160/120` vs `150/110` vs KDoc `120/90`). | Pending Phase 2 |
| `app/src/main/java/.../ui/theme/DialogTokens.kt` | Design/Motion | Defect Found | Stale KDoc (`120/90`), duplicate motion values, `buttonHeight = 44.dp` (< `48.dp` touch target min). | Pending Phase 2 |
| `app/src/main/java/.../ui/theme/Theme.kt` | Design | Healthy (review Phase 2) | Clean Material 3 light/dark scheme wiring, edge-to-edge system bar appearance, custom ripple. | Pending Phase 2 |
| `ui/screens/AppLockScreen.kt` | UI/Colors | Defect Found | 2 hardcoded `Color(0x...)` at line 222-224. | Pending Phase 2 |
| `ui/screens/security/components/SecuritySetupForm.kt` | UI/Colors | Defect Found | 2 hardcoded `Color(0xFF10B981)` at lines 162, 258. | Pending Phase 2 |
| `ui/screens/security/lock/PasscodeKeypadContent.kt` | UI/Colors | Defect Found | 2 hardcoded error colors at lines 128, 136. | Pending Phase 2 |
| `ui/screens/habayeb/components/CustomerAutoCommunicationSection.kt` | UI/Colors | Defect Found | 1 hardcoded `WhatsAppBrandGreen = Color(0xFF25D366)` at line 28 (already in `Color.kt`). | Pending Phase 2 |
| `ui/screens/habayeb/components/SmartAutoCommunicationToggles.kt` | UI/Colors | Defect Found | 2 hardcoded colors (`0xFF25D366`, `0xFF3B82F6`) at lines 89, 136. | Pending Phase 2 |
| `app/src/main/res/values/strings.xml` | Microcopy/Hygiene | Defect Found | Dead `admin_auth_*`, `admin_manager_*`, `drawer_admin_licenses_label` strings (0 refs in code); `.sna` vs README `.slb` mismatch. | Pending Phase 2/5 |
| `ui/components/PrivacyPolicyDialog.kt` | Hygiene | Defect Found | Empty `catch (_: Exception) {}` at line 100. | Pending Phase 5 |
| `ui/viewmodel/HabayebFinanceViewModel.kt` | Hygiene | Defect Found | Empty `catch (_: Exception) {}` at line 464. | Pending Phase 5 |
| `data/serialization/pdf/MasterBookletPdfEngine.kt` | Hygiene | Defect Found | Empty `catch (t: Throwable) {}` at lines 137, 194 (`close()` cleanup). | Pending Phase 5 |
| `data/cloud/CloudArchiveStore.kt` | Hygiene | Defect Found | Empty `catch (_: Exception) {}` at lines 220, 460. | Pending Phase 4/5 |
| `data/repository/TrashJsonSerializer.kt` | Hygiene | Defect Found | Empty `catch (_: Exception) {}` at line 74. | Pending Phase 5 |
| `data/backup/BackupEngine.kt` | Backup | Defect Found | `restoreBytes()` line 116 calls `runCatching { createAutomatic() }` which can silently clobber today's daily auto-backup file and swallows failure. Payload validation & atomic `withTransaction` are strong. | Pending Phase 4 |
| `data/backup/BackupScheduler.kt` | Backup/Work | Defect Found | Uses `ExistingPeriodicWorkPolicy.UPDATE` on every cold start from `FinanceApplication.onCreate()`, resetting periodic window. | Pending Phase 4 |
| `platform/notifications/BackupNotificationManager.kt` | Notifications | Defect Found | Hardcoded Arabic strings; `ACTION_VIEW` custom MIME `PendingIntent` lacks missing-handler guard; verify `ic_splash_logo` monochrome suitability. | Pending Phase 4 |
| `platform/security/AppSecurityManager.kt` | Security/Hygiene | Defect Found | Uses deprecated `MasterKeys.getOrCreate`; contains dead `hasAdminPin`/`validateAdminPin`/`PREF_ADMIN_PIN_HASH`. | Pending Phase 5/6 |
| `data/license/LicenseStore.kt` | Licensing/Security | Defect Found | `clearAccountSession()` resets `lastSeenAt = 0L`, enabling clock-rollback guard bypass. | Pending Phase 6 |
| `platform/license/LicenseCrypto.kt` | Licensing/Security | Defect Found | Well-built ECDSA P-256 `SLK1` verifier with keyring; note `accountRsaPublicKey()` throws if `license_account_public.pem` asset is absent (asset is absent in repo). | Pending Phase 6 |
| `platform/license/DeviceIdentity.kt` | Licensing | Healthy (review Phase 6) | Deterministic `SLD-XXXX-XXXX-XXXX` with Mod-32 check char and Keystore RSA proof key. | Pending Phase 6 |
| `data/license/LicenseRepository.kt` | Licensing | Healthy (review Phase 6) | Clean validation-before-mutation, `Mutex` on trial creation counter, fallback endpoints hardcoded at line 445. | Pending Phase 6 |
| `tools/license-activator/` | Licensing Tool | Not Created Yet | Standalone Companion License Activator App (isolated from `:app`) to be built & tested in Phase 6. | Pending Phase 6 |
| `app/src/test/java/.../BuildHygieneContractTest.kt` | Tests | Healthy | Enforces no legacy migrations, no `ALWAYS_VISIBLE` IME, no private keys/admin secrets, valid EC public key asset. | Pending Phase 1 run |
| `app/src/test/java/.../TypographyAndContentContractTest.kt` | Tests | Healthy | Enforces `letterSpacing = 0.sp` and canonical Arabic terms. | Pending Phase 1 run |
| `app/src/test/java/.../WindowMotionContractTest.kt` | Tests | Healthy | Enforces short deterministic dialog/standard animation durations. | Pending Phase 1 run |
| `app/src/test/java/.../LocalLicenseSecurityContractTest.kt` | Tests | Healthy | Covers SLK1 ECDSA P-256, tamper rejection, device binding, trial/expiry/clock rollback, key rotation, backup round-trip. | Pending Phase 1 run |
| `app/src/test/java/.../NegativeReviewPreventionContractTest.kt` | Tests | Healthy | Covers Arabic digits, comma decimal, unexchanged foreign balance visibility, zero rate rejection, math eval, formatting, search. | Pending Phase 1 run |
