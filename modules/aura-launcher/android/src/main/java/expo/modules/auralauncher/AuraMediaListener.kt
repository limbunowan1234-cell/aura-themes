package expo.modules.auralauncher

import android.service.notification.NotificationListenerService

/**
 * Exists only so Android lets Aura Home read the active music session (title, artist, play state)
 * after the user grants "Notification access". Aura never reads or stores notifications.
 */
class AuraMediaListener : NotificationListenerService()
