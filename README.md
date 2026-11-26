# Availo

<p align="center">
  <img src="assets/app-icon.png" alt="Availo app icon" width="140"/>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%2B)-blue.svg" alt="Android 8.0+"/>
  <img src="https://img.shields.io/badge/Target-Android%2014%20(API%2034)-09D3AC.svg" alt="Android 14 (API 34)"/>
  <img src="https://img.shields.io/badge/Privacy-100%25%20On--Device-purple.svg" alt="100% On-Device"/>
  <img src="https://img.shields.io/badge/License-MIT-green.svg" alt="MIT License"/>
  <img src="https://img.shields.io/badge/Language-Kotlin-orange.svg" alt="Kotlin"/>
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose%20M3-09D3AC.svg" alt="Jetpack Compose M3"/>
</p>

**Availo** is an open-source, 100% on-device Android communication gatekeeper and personal boundary automation engine. It guards your attention by filtering calls, letting chosen VIPs bypass Do Not Disturb, dropping unsaved spam before your phone rings, and dispatching automated custom responses over WhatsApp and WhatsApp Business — with zero cloud servers, zero external subscriptions, and zero telemetry.

---

## The 5 Peaceful Tabs Architecture

Availo organizes all features into 5 clean, uncluttered tabs with zero confusing floating buttons:

```
┌──────────────────────────────────────────────────────────────┐
│  [Overview]    [DND]    [Calls]    [Auto-Reply]    [Reports] │
└──────────────────────────────────────────────────────────────┘
```

### 1. Overview (Dashboard)
* **Master Defense Switch**: Turn all protection shields ON or pause everything with a single tap.
* **System Health Indicators**: Real-time audit of Notification Listener, Telecom Call Screening, and Battery Optimization.
* **Quick Stats**: At-a-glance telemetry of calls dropped, VIP bypasses, and auto-replies sent.

### 2. DND & VIP Pinhole
* **Handpicked Starred Contacts**: Android's native DND allows either ALL starred contacts or none. Availo lets you handpick exactly who belongs in your VIP circle so casual acquaintances never wake you.
* **Repeated Call Breakthrough**: If the same person calls twice within 5 minutes, their call breaks through silent mode for true family emergencies.
* **Google Calendar Focus Sync**: Automatically activates silent guard when you are in a scheduled busy event (Meeting, Doctor, Interview).

### 3. Call & Network Shield
* **Auto Call Reject**: Automatically disconnects calls from unsaved numbers and telemarketers before your phone rings. Includes a quick 1-hour pause button for food deliveries or ride shares.
* **Internet-Only (Switched Off) Mode**: 1-Tap shortcut to `*#*#4636#*#*` / Radio Info to game or study in Airplane Mode with full 4G/5G data while callers hear *"The number you are calling is switched off"*.

### 4. WhatsApp & Business Auto-Reply
* **Targeted Rules**: Configure custom replies for specific contacts or WhatsApp groups.
* **Sequential Multi-Message Variants**: Send up to 3 progressive messages to important colleagues or family.
* **Zero Group Spam**: WhatsApp groups stay 100% muted and ignored by default unless explicitly added.
* **Collapsible Advanced Settings**:
  * Configurable hourly reply limit per person (1, 3, 5, or Unlimited) with duplicate fingerprinting.
  * Optional fallback message for unlisted senders.

### 5. Activity Reports & Logs
* **Live Activity Ledger**: Real-time ledger of all intercepted calls, screened telemarketers, and auto-replies dispatched.
* **Filter Chips**: Filter by *All Events*, *Calls Screened*, *Auto-Replies*, or *VIP Bypasses*.
* **Zero-Cloud Audit**: Inspect the exact text and timestamps stored strictly on your local device.

---

## 100% On-Device Privacy by Design

* **Zero Cloud Servers**: No Firebase, no user tracking, no analytics, no external servers.
* **No Cloud API Bills**: Uses deterministic, reliable on-device rules and Android's native `RemoteInput` Notification Listener.
* **Local Storage**: All logs and rules are stored on-device using Room Database with Android Keystore encryption.
* **Google Play Policy Compliant**: No prohibited broad SMS permissions. All messaging and screening use Android's official `CallScreeningService` and `NotificationListenerService`.

---

## Building from Source

### Prerequisites
* Android Studio Ladybug (2024.2.1+) or Gradle CLI
* JDK 17 or JDK 21
* Android SDK Platform 34 (Android 14)

### Clone & Build
```bash
git clone https://github.com/karanraj-ux/availo.git
cd availo

# Run tests
gradle testDebugUnitTest

# Assemble APK
gradle assembleDebug
```
The compiled APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## License
Availo is licensed under the [MIT License](LICENSE).
