package com.visionwild.igtracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface RelationshipDao {

    // IGNORE — 已存在的列保留原本 firstSeenAt（不覆寫成 now）
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(rows: List<RelationshipEntity>)

    @Query("SELECT * FROM relationship_tracking WHERE type = :type")
    suspend fun getByType(type: String): List<RelationshipEntity>

    @Query("DELETE FROM relationship_tracking WHERE type = :type AND userPk IN (:userPks)")
    suspend fun deleteByPks(type: String, userPks: List<String>)
}
