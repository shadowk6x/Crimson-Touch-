# 🔌 Crimson Touch Third-Party Service Disclosure

**Effective Date:** November 22, 2026  
**License:** GNU General Public License v3.0 (GPL-3.0)  
**App:** Crimson Touch (Open Source)

---

> [!NOTE]
> Crimson Touch is an open-source Android client application focused on providing a modern UI for tracking, reading, and watching anime and manga. This document details all third-party APIs, services, and default extension repositories integrated or pre-configured in the App.

---

## 📊 1. Primary Tracking & Catalogue Service

| Service | Purpose & Function | Data Flow & Policy |
| :--- | :--- | :--- |
| **AniList** | Primary catalogue engine for anime/manga search, discovery, metadata, user stats, and list progress sync. | Interacts via official AniList GraphQL API (OAuth 2.0). Data handled per [AniList Terms](https://anilist.co/terms). |

*Crimson Touch currently relies on AniList as its total primary tracking and catalogue backend.*

---

## 📦 2. Default Extension Repositories

Crimson Touch includes pre-configured repository index links during initial setup for user convenience:

| Repository Name | Index URL | Description |
| :--- | :--- | :--- |
| **Keiyoushi Repository** | `https://raw.githubusercontent.com/keiyoushi/extensions/repo/index.pb` | Manga & media extension index repository. |
| **Yuzono Anime Repository** | `https://raw.githubusercontent.com/yuzono/anime-repo/repo/index.min.json` | Anime streaming extension index repository. |

> [!WARNING]
> ### **Extension Repositories & Extension Disclaimers**
> * **Independent Operation**: Extension repositories and extensions are created, hosted, and maintained by third-party community developers. Crimson Touch has no ownership or control over these repositories.
> * **Zero Liability for Non-Working Extensions**: Crimson Touch **DOES NOT** take responsibility for any third-party app or extension installed by the user, nor for extensions that fail, break, go offline, or stop fetching content.
> * **User Control**: Users can add, disable, or delete extension repositories and installed extensions at any time in App Settings.

---

## 🛠️ 3. Utility & Enhancement Services

| Service | Purpose in App | Execution Details |
| :--- | :--- | :--- |
| **AniSkip** | Anime opening & ending skip timestamps | Sends media IDs to fetch skip interval metadata during anime playback. |
| **Google Translate** | Subtitle translation | Initiated on-device/network when user enables subtitle translation in player. |

---

## 🛡️ 4. Architecture & Operational Boundaries

* 💻 **Original Codebase**: Crimson Touch is built independently from the ground up. We did **not** copy any other project's codebase.
* 🌐 **No Developer Servers**: Crimson Touch operates without central developer servers, proxies, or telemetry collection.
* 📺 **No Media Hosting**: Crimson Touch does **not** host, upload, or store video streams, manga files, or images. All media content is loaded dynamically from third-party sources selected by the user.
