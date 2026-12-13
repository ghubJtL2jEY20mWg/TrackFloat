package com.example.media

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Enables MediaSessionManager.getActiveSessions() and addOnActiveSessionsChangedListener()
 * to observe external media players' MediaSession metadata and playback state in real time.
 */
class MediaNotificationListenerService : NotificationListenerService() {

  override fun onListenerConnected() {
    super.onListenerConnected()
    MediaSessionCoordinator.getInstance(applicationContext).onNotificationListenerStateChanged(true)
  }

  override fun onListenerDisconnected() {
    MediaSessionCoordinator.getInstance(applicationContext).onNotificationListenerStateChanged(false)
    super.onListenerDisconnected()
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    // Some media players update notification extras slightly before or alongside MediaSession
    if (sbn?.notification?.extras?.containsKey(android.app.Notification.EXTRA_MEDIA_SESSION) == true) {
      MediaSessionCoordinator.getInstance(applicationContext).refreshExternalSessions()
    }
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    if (sbn?.notification?.extras?.containsKey(android.app.Notification.EXTRA_MEDIA_SESSION) == true) {
      MediaSessionCoordinator.getInstance(applicationContext).refreshExternalSessions()
    }
  }
}
