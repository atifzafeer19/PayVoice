# Active Task: PayVoice Implementation

## Goal
Build a native Android app that monitors UPI payment notifications, extracts payment amounts, announces them via TTS, and maintains local payment history.

## Status
Plan written at `docs/superpowers/plans/2026-11-01-payvoice.md`. Awaiting user review and execution method selection.

## Key Project Facts
- AGP 9.5.0, Kotlin 2.2.10, Gradle 9.6.0, JDK 25 toolchain
- compileSdk release(37), minSdk 28, targetSdk 37
- Compose BOM 2026.02.01
- No git repository initialized — `git init` required before Task 1 commit
- No `kotlin-android` plugin at root or app level — AGP 9.x handles it via compose plugin
- Stock Android Studio template — no custom code beyond default Greeting composable
- `settings.gradle.kts` uses `RepositoriesMode.FAIL_ON_PROJECT_REPOS` — all repos declared centrally

## Plan: 17 Tasks
1. Domain Model + AmountExtractor
2. PaymentParser interface + GooglePayParser
3. PhonePe, Paytm, GenericUPI parsers
4. PaymentDetector with deduplication
5. PaymentLocalStorage (JSON Lines file)
6. SettingsLocalStorage (DataStore)
7. PaymentRepository
8. NotificationExtractor + NotificationListenerService
9. SpeechManager + AnnouncementBuilder
10. Wire Service to Speech
11. Navigation + Onboarding Screen
12. Home Dashboard
13. Payment History Screen
14. Settings Screen
15. Application class + singleton coordination
16. Theme, polish, final UI wiring
17. Final integration test

## Next Action
Wait for user review of the plan and execution method selection.
