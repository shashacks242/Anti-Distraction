package com.studylock;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** Hides notifications from blocked apps until the session ends. */
public class NotificationBlocker extends NotificationListenerService {
    static NotificationBlocker instance;

    @Override
    public void onListenerConnected() {
        instance = this;
        hideExisting();
    }

    @Override
    public void onListenerDisconnected() {
        instance = null;
    }

    void hideExisting() {
        StatusBarNotification[] all = getActiveNotifications();
        if (all == null) return;
        for (StatusBarNotification n : all) onNotificationPosted(n);
    }

    @Override
    public void onNotificationPosted(StatusBarNotification n) {
        if (Session.isBlocked(this, n.getPackageName())) {
            snoozeNotification(n.getKey(), Session.remaining(this));
        }
    }
}
