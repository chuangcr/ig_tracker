package com.visionwild.igtracker.data.local

// dbValue 保留原本小寫字串，避免動到 Room schema / 既有 snapshot 資料
enum class SnapshotType(val dbValue: String) {
    FOLLOWERS("followers"),
    FOLLOWING("following")
}
