package com.library.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Simulated e-mail channel - logs the message that would be sent. */
public class EmailNotificationObserver implements NotificationObserver {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationObserver.class);

    @Override
    public void onNotification(Notification n) {
        log.info("EMAIL to {} <{}>: [{}] {}", n.recipient().getName(), n.recipient().getEmail(), n.type(), n.message());
    }
}
