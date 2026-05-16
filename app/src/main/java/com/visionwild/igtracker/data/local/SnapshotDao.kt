package com.visionwild.igtracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface SnapshotDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(snapshots: List<SnapshotEntity>)

    @Query("SELECT * FROM follow_snapshots WHERE date = :date AND type = :type")
    suspend fun getSnapshot(date: String, type: String): List<SnapshotEntity>

    @Query("SELECT DISTINCT date FROM follow_snapshots ORDER BY date DESC LIMIT :limit")
    suspend fun getAvailableDates(limit: Int): List<String>

    @Query("DELETE FROM follow_snapshots WHERE date = :date AND type = :type")
    suspend fun deleteSnapshot(date: String, type: String)

    @Query("SELECT DISTINCT date FROM follow_snapshots ORDER BY date DESC LIMIT 2")
    suspend fun getLatestTwoDates(): List<String>

    @Query("DELETE FROM follow_snapshots WHERE date NOT IN (SELECT DISTINCT date FROM follow_snapshots ORDER BY date DESC LIMIT :keepDays)")
    suspend fun pruneOldSnapshots(keepDays: Int)
}
