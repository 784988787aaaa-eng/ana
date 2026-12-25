# USER QA REPORT — الدفتر الذكي (`ana`)

Simulated busy non-technical Arabic merchant review & negative Play Store review prevention tracker.

**Persona:** Shopkeeper handling customers one-handed on a budget Android phone (API 24–29), sometimes offline, sometimes with large system font (`1.3x`), entering debts (`عليه`) and payments (`له` / `سداد`) quickly.

| ID | User Journey / Scenario | Predicted 1–2★ Review Risk | Status | Evidence / Fix Plan |
|---|---|---|---|---|
| UQ-01 | Typing Arabic digits (`١٢٣٫٤٥`) in amount fields | "التطبيق لا يقبل الأرقام العربية أو الفاصلة!" | Protected (re-verify Phase 3/7) | Covered by `NegativeReviewPreventionContractTest` (`StringUtils.normalizeDigits` + `CurrencyConfig.parseBigDecimalOrNull`). |
| UQ-02 | Customer owes foreign currency only (USD/SAR) on YER ledger | "العميل اختفى أو ظهر رصيده صفر وهو عليه مبلغ!" | Protected (re-verify Phase 3/7) | Covered by `unexchangedForeignBalances_keepCustomerVisibleInLists_preventingFalseZeroBalanceImpression`. |
| UQ-03 | Dark mode readability of purple actions & subtle labels | "النص باهت في الوضع الليلي ولا أرى التفاصيل" | Open — Phase 2 | `BrandPrimaryDark` (`#4B36A2`) and tertiary text grays fail WCAG AA `4.5:1` contrast. Fix in `Color.kt`. |
| UQ-04 | Visual hierarchy with Cairo font | "الخط كله بنفس السماكة وصعب تمييز العنوان والمبلغ بسرعة" | Open — Phase 2 | `res/font/cairo.ttf` is a single Regular 400 static file. Add proper static weights if compact & API 24+ safe. |
| UQ-05 | Tapping daily backup notification | "أضغط على إشعار النسخة الاحتياطية ولا يفتح شيء أو يغلق التطبيق!" | Open — Phase 4 | `BackupNotificationManager` sends `ACTION_VIEW` with custom MIME without resolving handler. Guard + fallback to `MainActivity`. |
| UQ-06 | Restoring a backup fails midway or overwrites today's backup | "حاولت أسترجع نسخة فاختفت نسختي اليومية!" | Open — Phase 4 | `BackupEngine.restoreBytes` calls `createAutomatic()` which overwrites today's file. Use separate pre-restore snapshot. |
| UQ-07 | Backup extension confusion (`.sna` vs `.slb`) | "الشرح يقول slb والتطبيق يحفظ sna — أي ملف أرسل؟" | Open — Phase 2/4 | Reconcile documentation & UI strings consistently while preserving legacy import if supported. |
| UQ-08 | Trial ends at 100 transactions | "التطبيق حبس بياناتي ولا أستطيع قراءة ديوني!" | Verify Phase 6/7 | Ensure read/export/backup remain unlocked with polite Arabic explanation & easy `SLD-...` copy + `SLK1...` paste. |
| UQ-09 | Keyboard stays stuck after closing dialog / hides save button | "الكيبورد يخفي زر الحفظ ولا يغلق بعد الإضافة!" | Verify Phase 2/7 | Audit all dialogs for `imePadding`, scrollability, and `KeyboardFocus` cleanup. |
| UQ-10 | Small buttons in dialogs on hurried taps | "الأزرار صغيرة وأضغط خطأ وسط الزبائن" | Open — Phase 2 | `MizanDialogTokens.buttonHeight = 44.dp` vs `48.dp` min touch target. Audit in Phase 2. |
