# Crimson Touch Privacy Policy

**Effective Date:** December 14, 2026  
**License:** GNU General Public License v3.0 (GPL-3.0)  
**App Version:** 1.0.0 (Open Source)

---

> [!NOTE]
> **Summary**: Crimson Touch is a client-only, open-source application. We do not operate our own backend servers or use analytics, advertising trackers, or background telemetry. App preferences, library data, and progress are stored locally on your device. The app communicates directly with third-party services when their features are used. Diagnostic logs may be transmitted to Firebase only with the user's explicit consent, if crash-report submission is enabled.
---

## 1. Information Stored Locally on Your Device

Crimson Touch operates on a **local-first architecture**. All app data remains strictly on your Android device:

| Data Type | Storage Location | Description |
| :--- | :--- | :--- |
| **Library & Preferences** | App-Private Storage | Local library entries, reading/viewing progress, bookmarks, and settings. |
| **OAuth Credentials** | Android Keystore | AniList access tokens encrypted via hardware-backed encryption. |
| **Incognito Mode** | Memory Only | Prevents logging of history or progress during active incognito sessions. |
| **Exported Backups** | User Selected Directory | JSON backups created manually by the user; never auto-uploaded anywhere. |
| **Crash Reports** | Local Device Storage | Diagnostic logs stored locally. They're transmitted to crash report submission. No crash reports are automatically uploaded without consent.|

---

## 2. Third-Party API Integrations

Crimson Touch communicates directly with trusted third-party APIs to deliver tracking and playback features:

### 🔹 AniList (Primary Metadata & Tracking)
* **Usage**: Catalogue browsing, search, user profile statistics, and list/progress synchronization.
* **Data Flow**: Connects directly to AniList GraphQL servers via OAuth 2.0 authentication.
* **Privacy Terms**: Governed by the [AniList Terms & Privacy Policy](https://anilist.co/terms).

### 🔹 AniSkip & Utilities
* **AniSkip**: Sends anime episode identifiers to retrieve opening/ending skip timestamp markers.
* **Google Translate**: Used on-device/network for live subtitle translation when requested by the user.

---

## 3. Third-Party Extension Repositories & External Sources

Crimson Touch supports modular third-party extension repositories for media playback and reading. Two default repository indexes (**Keiyoushi** and **Yuzono Anime**) are pre-configured for user convenience.

> [!WARNING]
> **External Network Traffic & Third-Party Policies**:
> * Network requests for extension repositories and media streams travel **directly** between your Android device and the third-party host servers.
> * Extension developers and media providers operate independently under their own privacy policies and terms.
> * We encourage users to review third-party source policies before installation or use.

---

## 4. Data Security, Analytics & Monetization

*  **NO Analytics / Advertising**: No background tracking scripts, Google Analytics, Firebase analytics, or ad SDKs.
*  **No Data Selling**: We do not collect, trade, monetise, or sell any user information.
*  **Hardware Security**: Sensitive tokens use Android Keystore encryption.

## AniList Authentication & Token Security

* **Encrypted Local Storage:** AniList access tokens are encrypted on the Android device using Android Keystore-backed cryptographic protection.
* **AniList Security:** Authentication and API requests are handled through AniList's services, subject to AniList's own security practices and policies.
* **No Developer-Operated Token Server:** Crimson Touch does not operate its own backend server to store or process AniList credentials.
* **Token Usage:** Tokens are used to authenticate requests to AniList API endpoints for supported account features.
---

## 5. Children's Privacy & Content Filtering

Crimson Touch is not directed at children under the age of 13. Adult/NSFW content filters are built into the app settings. Compliance with local content laws and age limits rests with third-party source providers and the user.

---

## 6. Your Data Rights & Control

You retain 100% control over your data:
* **Disconnect Accounts**: Unlink your AniList account anytime in settings to delete cached credentials.
* **Clear App Data**: Reset or uninstall the app to instantly purge all stored local databases.
* **Third-Party Data**: Manage or remove data on AniList directly through their web interface.

---

## 7. Contact & Open Source Transparency

Crimson Touch is developed independently by a single developer and released transparently to the community.

* **GitHub Repository**: [shadowk6x/Crimson-Touch-](https://github.com/shadowk6x/Crimson-Touch-)
* **Issue Tracker**: [Submit a Privacy Query or Issue](https://github.com/shadowk6x/Crimson-Touch-/issues)
