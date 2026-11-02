# Active Task: PayVoice Implementation

## Goal
Build a native Android app that monitors UPI payment notifications, extracts payment amounts, announces them via TTS, and maintains local payment history.

## Status
Core PayVoice application complete + Phase 1 Natural Voice Engine upgrade completed and verified (commit `f77fc98`).

## Key Project Facts
- AGP 9.5.0, Kotlin 2.2.10, Gradle 9.6.0, JDK 25 toolchain via Foojay
- compileSdk release(37), minSdk 28, targetSdk 37
- Compose BOM 2026.02.01
- Git repository active on branch `main` at HEAD `f77fc98`
- Test command: `.\gradlew testDebugUnitTest` (175/175 unit tests passing, 100% pass rate)
- Build command: `.\gradlew assembleDebug` (Debug APK generated at `app/build/outputs/apk/debug/app-debug.apk`)
- Voice Engine Upgrade (Phase 1):
  - Explicit targeting of Google Speech Services (`com.google.android.tts`).
  - Native Indian English (`en-IN`) language preference with fallback.
  - Neural/local high-quality Indian voice profile selection.
  - Attention chime (`ToneGenerator`) to wake phone amplifier and eliminate clipped words.
  - Indian numbering converter (`NumberToWordsConverter`) supporting thousands, lakhs, crores, and paise.

## Plan: 17 Tasks (All Completed)
1. [x] Domain Model + AmountExtractor (commit `41a7c0e`)
2. [x] PaymentParser interface + GooglePayParser (commit `43943ef`)
3. [x] PhonePe, Paytm, GenericUPI parsers (commit `6985af1`)
4. [x] PaymentDetector with deduplication (commit `1ae16e3`)
5. [x] PaymentLocalStorage (JSON Lines file) (commit `8cf785f`)
6. [x] SettingsLocalStorage (DataStore) (commit `e5873bf`)
7. [x] PaymentRepository (commit `89f4215`)
8. [x] NotificationExtractor + NotificationListenerService (commit `8633955`)
9. [x] SpeechManager + AnnouncementBuilder (commit `366b7d3`)
10. [x] Wire Service to Speech (commit `54a6950`)
11. [x] Navigation + Onboarding Screen (commit `2ef43d1`)
12. [x] Home Dashboard (commit `d822f97`)
13. [x] Payment History Screen (commit `2b49d1d`)
14. [x] Settings Screen (commit `d178fb6`)
15. [x] Application class + singleton coordination (commit `a3599a0`)
16. [x] Theme, polish, final UI wiring (commit `3bafb5d`)
17. [x] Final integration test (commit `e8b8d12`)
18. [x] Phase 1 Voice Quality Upgrade (commit `f77fc98`)

## Next Action
Ready for testing on device or emulator.
