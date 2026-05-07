# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Install

```bash
# Debug build
ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleDebug

# Release build (signed with sms-bridge.jks, password smsbridge123)
ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleRelease

# Install to connected device
adb -s <device_id> install -r app/build/outputs/apk/debug/app-debug.apk

# Grant SMS permissions (required after install)
adb shell pm grant com.example.smsbridge android.permission.RECEIVE_SMS
adb shell pm grant com.example.smsbridge android.permission.READ_SMS
```

Signing config read from `keystore.properties` (gitignored, see `keystore.properties.example` for template).

## Architecture

**Data flow:** SMS arrives → `SmsReceiver` (parses PDU, checks toggle) → WorkManager schedules `ForwardSmsWorker` → reads `ConfigRepository` (EncryptedSharedPreferences) → `SmtpSender` sends via Jakarta Mail (163 SMTP: SSL port 465, AUTH LOGIN).

**Key decisions:**
- minSdk 30, Kotlin + Compose, single Activity
- Receiver is **manifest-registered** (SMS_RECEIVED_ACTION is exempt from background limits), toggle check happens inside `onReceive()`
- `SmtpSender` uses explicit `SSLSocketFactory` (not `mail.smtp.ssl.enable`) for 163 compatibility, with `AUTH LOGIN` mechanism forced
- `SmsData` is defined in `mail/SmtpSender.kt`, `SmtpConfig` in `data/ConfigRepository.kt`
- All text field changes persist immediately to EncryptedSharedPreferences — no separate "save" step needed (the Save button exists but is redundant for most fields)
- Test send uses `SmtpSender.send()` directly from the ViewModel, bypassing WorkManager
