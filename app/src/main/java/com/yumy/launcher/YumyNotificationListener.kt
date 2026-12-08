package com.yumy.launcher

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class YumyNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // Notification access is opt-in in Android Settings. The first release does not
        // persist notification content; this service is the extension point for badges.
    }
}
