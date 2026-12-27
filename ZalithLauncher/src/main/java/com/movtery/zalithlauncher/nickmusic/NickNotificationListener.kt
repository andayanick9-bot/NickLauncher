package com.movtery.zalithlauncher.nickmusic

import android.service.notification.NotificationListenerService

/**
 * Android only lets an app see what other players are playing when it holds "notification
 * access". This service exists for that permission alone and reads no notifications.
 */
class NickNotificationListener : NotificationListenerService()
