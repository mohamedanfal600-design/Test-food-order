package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "order_alerts")
data class OrderAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val source: String,
    val url: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
)

enum class AlertSource(val label: String) {
    WEB_NOTIFICATION("Web Alert"),
    AUDIO_BELL("Sound Bell"),
    PAGE_TITLE("Title Update"),
    DOM_ORDER("Live Order"),
    BACKGROUND_SYNC("Background"),
    TEST_ALERT("Test Alert"),
}
