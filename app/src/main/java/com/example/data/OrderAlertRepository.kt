package com.example.data

import kotlinx.coroutines.flow.Flow

class OrderAlertRepository(private val dao: OrderAlertDao) {
    val allAlerts: Flow<List<OrderAlertEntity>> = dao.observeAll()
    val unreadCount: Flow<Int> = dao.observeUnreadCount()

    suspend fun recordAlert(
        title: String,
        body: String,
        source: AlertSource,
        url: String = "",
    ): Long {
        return dao.insert(
            OrderAlertEntity(
                title = title.trim().ifEmpty { "New food order" },
                body = body.trim().ifEmpty { "Open the shop portal to view order details." },
                source = source.label,
                url = url,
                timestamp = System.currentTimeMillis(),
                isRead = false,
            )
        )
    }

    suspend fun markRead(id: Long) = dao.markRead(id)

    suspend fun markAllRead() = dao.markAllRead()

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun clearAll() = dao.clearAll()
}
