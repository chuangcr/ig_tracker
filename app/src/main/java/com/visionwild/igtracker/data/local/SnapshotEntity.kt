package com.visionwild.igtracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "follow_snapshots")
data class SnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,           // "yyyy-MM-dd"
    val type: String,           // "followers" | "following"
    val userPk: String,
    val username: String,
    val fullName: String,
    val profilePicUrl: String
)
