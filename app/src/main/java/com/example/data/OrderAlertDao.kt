package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderAlertDao {
    @Query("SELECT * FROM order_alerts ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<OrderAlertEntity>>

    @Query("SELECT COUNT(*) FROM order_alerts WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alert: OrderAlertEntity): Long

    @Query("UPDATE order_alerts SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("UPDATE order_alerts SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllRead()

    @Query("DELETE FROM order_alerts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM order_alerts")
    suspend fun clearAll()
}
