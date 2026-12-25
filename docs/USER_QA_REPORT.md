# USER QA REPORT — الدفتر الذكي (`ana`)

Busy non-technical Arabic merchant QA & negative Play Store review prevention summary.

| ID | User Journey / Scenario | Predicted 1–2★ Review Risk | Status | Resolution / Evidence |
|---|---|---|---|---|
| UQ-01 | Typing Arabic digits (`١٢٣٫٤٥`) in amount fields | "التطبيق لا يقبل الأرقام العربية أو الفاصلة!" | Protected ✅ | Verified by `NegativeReviewPreventionContractTest`. |
| UQ-02 | Customer owes foreign currency only (USD/SAR) on YER ledger | "العميل اختفى أو ظهر رصيده صفر وهو عليه مبلغ!" | Protected ✅ | Verified by `NegativeReviewPreventionContractTest` & `FullThreeCurrencyLifecycleContractTest`. |
| UQ-03 | Dark mode readability of purple actions & subtle labels | "النص باهت في الوضع الليلي ولا أرى التفاصيل" | Fixed ✅ | `BrandPrimaryDark` (`#9F90FF` / `#1A103D` onPrimary), light/dark tertiary grays now WCAG AA `>= 4.5:1`. |
| UQ-04 | Visual hierarchy with Cairo font | "الخط كله بنفس السماكة وصعب تمييز العنوان والمبلغ بسرعة" | Fixed ✅ | Installed official static Cairo v31 weights `400/500/600/700` mapped in `Type.kt`. |
| UQ-05 | Tapping daily backup notification / status bar icon | "أضغط على إشعار النسخة الاحتياطية ولا يفتح شيء، والأيقونة مربع أبيض!" | Fixed ✅ | Added monochrome `ic_notification_backup.xml` + `resolveActivity` guard falling back safely to `MainActivity`. |
| UQ-06 | Restoring a backup overwrites today's daily backup | "حاولت أسترجع نسخة فاختفت نسختي اليومية!" | Fixed ✅ | `BackupEngine.restoreBytes` now writes safety snapshot to `backups/safety/pre_restore_latest.sna`. |
| UQ-07 | Backup extension confusion (`.sna` vs `.slb`) | "الشرح يقول slb والتطبيق يحفظ sna — أي ملف أرسل؟" | Fixed ✅ | `README.md` reconciled to `.sna` (noting legacy `.slb` import support). |
| UQ-08 | Trial ends at 100 transactions | "التطبيق حبس بياناتي ولا أستطيع قراءة ديوني!" | Verified ✅ | Read/backup/export remain decoupled; compact WhatsApp-safe `SLK1` tokens issued by `tools/license-activator/`. |
| UQ-09 | Keyboard stays stuck after closing dialog / hides save button | "الكيبورد يخفي زر الحفظ ولا يغلق بعد الإضافة!" | Protected ✅ | `MizanAnimatedDialog` + `Keyboard*ContractTest` passing; real OEM keyboard spot-check listed in manual QA. |
| UQ-10 | Small buttons in dialogs on hurried taps | "الأزرار صغيرة وأضغط خطأ وسط الزبائن" | Fixed ✅ | `MizanDialogTokens.buttonHeight` raised from `44.dp` → `48.dp` (`MizanTouchTarget.minimum`). |
| UQ-11 | Silent duplicate folders in Google Drive after network glitch | "انشأ التطبيق عدة مجلدات نسخ احتياطي في درايف!" | Fixed ✅ | `CloudArchiveStore` now throws on lookup error instead of silently creating a new folder. |
