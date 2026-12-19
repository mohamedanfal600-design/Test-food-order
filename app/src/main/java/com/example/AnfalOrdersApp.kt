package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.OrderAlertRepository
import com.example.data.SettingsRepository
import com.example.notifications.OrderNotificationManager

class AnfalOrdersApp : Application() {
    lateinit var database: AppDatabase
        private set
    lateinit var orderAlertRepository: OrderAlertRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var notificationManager: OrderNotificationManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        orderAlertRepository = OrderAlertRepository(database.orderAlertDao())
        settingsRepository = SettingsRepository(this)
        notificationManager = OrderNotificationManager(this).apply {
            ensureChannels()
        }
    }
}
