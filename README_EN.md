# IG Tracker

> **Language**: [繁體中文](README.md)

An Android follower analytics app (Kotlin + Jetpack Compose) — see who doesn't follow back, track changes over time, with dark theme and English/Traditional Chinese UI.

<p align="center">
  <img src="screenshots/home.png" alt="Home Screen" width="280"/>
</p>

---

## ⚠️ Important Disclaimer

This app uses Instagram's **unofficial private API**:

- **Violates Instagram's Terms of Service** (ToS Section 3.2), not authorized by Meta
- Instagram may change the API at any time, breaking the app
- Risks include: session invalidation, account checkpoint, **account suspension in severe cases**

**Recommendations to reduce risk:**
- Sync no more than 2–3 times per day
- Wait at least 30 minutes after a rate-limit error before retrying
- Do not cancel and immediately retry a sync

By using this software you accept all risks. The author is not responsible for account restrictions or data loss.

---

## Features

| Feature | Description |
|---------|-------------|
| Follow Analysis | Not following back / Not followed back / Mutual |
| Change Tracking | Daily snapshot of new and lost followers |
| Relationship Duration | Tracks how long each person has followed you |
| Sync Cancellation | Abort sync without corrupting local data |
| Rate Limit Protection | Detects IG throttle signals and enforces cooldown |
| Theme / Language | Dark/Light/System, EN/ZH hot-swappable |

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM + StateFlow |
| Database | Room (SQLite) |
| Networking | OkHttp |
| Secure Storage | EncryptedSharedPreferences (AES-256-GCM) |

---

## Setup

**Requirements:** Android Studio Hedgehog (2023.1.1)+, Android SDK 26+

```bash
git clone https://github.com/YOUR_USERNAME/ig-tracker.git
```

Open in Android Studio → Sync Gradle → Run. No additional configuration needed.

---

## Security

- Session ID encrypted with AES-256-GCM (Android Keystore)
- `android:allowBackup="false"` prevents backup leakage
- WebView remote debugging only in Debug builds
- All logs stripped from Release builds via ProGuard
- No user data sent to any external server

---

## Known Limitations

- Only works with your own account (cannot read other private accounts)
- Accounts with 7,500+ followers take longer to sync
- Instagram may change the API at any time

---

## License

Copyright (c) 2025 — **IG Tracker Non-Commercial License**

- **Personal / Non-commercial use**: Free — see [LICENSE](LICENSE)
- **Commercial use**: Requires written permission — contact: john608440227@gmail.com

---

## Legal Notice

This project is not affiliated with Instagram or Meta Platforms, Inc. "Instagram" is a trademark of Meta Platforms, Inc.
