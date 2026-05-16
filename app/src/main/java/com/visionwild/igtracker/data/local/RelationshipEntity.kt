package com.visionwild.igtracker.data.local

import androidx.room.Entity

/**
 * 記錄每個 follower/following 第一次被本 App sync 看到的時間。
 *
 * 「追蹤多久」就是 now - firstSeenAt。注意這是從「資料第一次同步進 App」起算，
 * 不是 IG 上真實的追蹤起始時間（IG API 不提供）。
 *
 * 對方取消追蹤後該列會被移除；若日後再度追蹤，firstSeenAt 會重新計算。
 */
@Entity(tableName = "relationship_tracking", primaryKeys = ["userPk", "type"])
data class RelationshipEntity(
    val userPk: String,
    val type: String,        // SnapshotType.dbValue: "followers" | "following"
    val firstSeenAt: Long
)
