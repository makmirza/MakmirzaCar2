package com.makmirza.car.services

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class CarNotificationListener : NotificationListenerService() {

    companion object {
        @Volatile
        var connected: Boolean = false
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        connected = true
        try {
            LiveNavNotificationBridge.syncActive(applicationContext, activeNotifications)
        } catch (_: Throwable) { }
    }

    override fun onListenerDisconnected() {
        connected = false
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        LiveNavNotificationBridge.onNotificationPosted(applicationContext, sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        LiveNavNotificationBridge.onNotificationRemoved(sbn)
    }
}
