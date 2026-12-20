package com.library.notification;

/** Observer pattern: a delivery channel that is told about every notification. */
public interface NotificationObserver {
    void onNotification(Notification notification);
}
