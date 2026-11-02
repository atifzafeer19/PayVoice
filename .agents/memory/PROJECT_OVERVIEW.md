# Project Overview

## Purpose
Native Android merchant payment notification reader and voice announcer for UPI payments (Google Pay, PhonePe, Paytm, BHIM, and banking applications). Automatically detects incoming payment notifications, extracts amounts and sender information, speaks announcements aloud via Android TextToSpeech, and maintains device-local payment history.

## Technology and runtime
- Languages/frameworks: Kotlin 2.2.10, Jetpack Compose (BOM 2026.02.01), Material 3, Android Architecture Components (MVVM, StateFlow, Coroutines).
- Runtime/deployment: Native Android (compileSdk 37, minSdk 28, targetSdk 37).
- Package manager/build system: Gradle 9.6.0 with Kotlin DSL, AGP 9.5.0, Foojay JDK 25 toolchain.
- Storage: Preferences DataStore (settings) + lightweight local JSON Lines file persistence (payments). Zero database.
- Speech: Android TextToSpeech API with FIFO queue and speech rate adjustment.
- Notifications: Android `NotificationListenerService`.

## Entry points
- Application entry point: `com.atif.payvoice.PayVoiceApplication` (coordinates shared lazy singletons).
- UI entry point: `com.atif.payvoice.MainActivity` -> `AppNavigation`.
- Background notification entry point: `com.atif.payvoice.service.PaymentNotificationService` (`NotificationListenerService`).

## Common commands
| Purpose | Exact command | Source of evidence | Tested in current environment? |
|---|---|---|---|
| Unit tests | `.\gradlew testDebugUnitTest` | Gradle test runner | Yes (166/166 passing) |
| Clean test | `.\gradlew clean testDebugUnitTest --no-daemon` | Gradle test runner | Yes (166/166 passing) |
| Build debug APK | `.\gradlew assembleDebug` | AGP output | Yes (`app-debug.apk` generated) |

## Important constraints
- Strictly NO Firebase, Supabase, backend server, or external network APIs.
- Strictly NO Room or SQLite databases.
- All data stored 100% locally on device.
- Never announce outgoing payments or debits as received payments.
- Deduplication prevents repeating announcements for notification updates.
