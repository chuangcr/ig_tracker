# IG Tracker

> **語言切換**：[English](README_EN.md)

一款 Android 追蹤者分析工具（Kotlin + Jetpack Compose）——查看誰沒有回追你、追蹤變化趨勢，支援深色主題與繁體中文／英文介面。

<p align="center">
  <img src="screenshots/home.png" alt="主畫面" width="280"/>
</p>

---

## ⚠️ 重要免責聲明

本應用程式使用 Instagram **非官方私有 API**：

- **違反 Instagram 服務條款**（ToS 第 3.2 條），未獲 Meta 授權
- Instagram 可能隨時變更 API，導致應用程式失效
- 風險包含：Session 失效、帳號驗證關卡、**嚴重情況下帳號停權**

**降低風險的建議：**
- 每天同步不超過 2–3 次
- 遇到限流錯誤後至少等待 30 分鐘再重試
- 取消同步後請勿立即重試

使用本軟體即代表您完全自行承擔風險，作者不對帳號限制或資料遺失負責。

---

## 功能

| 功能 | 說明 |
|------|------|
| 追蹤分析 | 未回追 / 未被回追 / 互相追蹤 |
| 變化追蹤 | 新增與流失追蹤者的每日快照 |
| 關係時長 | 追蹤每位使用者追蹤你多久了 |
| 同步取消 | 可中止同步，不損壞本地資料 |
| 限流保護 | 偵測 IG 限流信號並強制冷卻 |
| 主題／語言 | 深色／淺色／系統，繁中／英文即時切換 |

---

## 技術架構

| 層級 | 技術 |
|------|------|
| 語言 | Kotlin |
| UI | Jetpack Compose + Material 3 |
| 架構 | MVVM + StateFlow |
| 資料庫 | Room (SQLite) |
| 網路 | OkHttp |
| 安全儲存 | EncryptedSharedPreferences (AES-256-GCM) |

---

## 安裝與執行

**需求：** Android Studio Hedgehog (2023.1.1)+，Android SDK 26+

```bash
git clone https://github.com/YOUR_USERNAME/ig-tracker.git
```

在 Android Studio 開啟專案 → Sync Gradle → 執行。無需任何額外設定。

---

## 安全說明

- Session ID 以 AES-256-GCM 加密儲存（Android Keystore）
- `android:allowBackup="false"` 防止備份洩漏
- WebView 遠端除錯僅限 Debug 版本
- Release 版本透過 ProGuard 移除所有 Log
- 不傳送任何資料至外部伺服器

---

## 已知限制

- 僅能讀取自己帳號的追蹤者資料（不支援他人私人帳號）
- 追蹤者超過 7,500 人同步時間較長
- Instagram 可能隨時變更 API

---

## 授權條款

Copyright (c) 2025 — **IG Tracker Non-Commercial License**

- **個人／非商業用途**：免費，詳見 [LICENSE](LICENSE)
- **商業用途**：需書面授權，聯絡：john608440227@gmail.com

---

## 法律聲明

本專案與 Instagram 或 Meta Platforms, Inc. 無任何關聯。「Instagram」為 Meta Platforms, Inc. 的商標。
