package com.library.notification;

import com.library.model.Patron;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/** Subject in the Observer pattern: broadcasts notifications to all subscribed channels. */
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final List<NotificationObserver> observers = new CopyOnWriteArrayList<>();
    private final Clock clock;

    public NotificationService(Clock clock) {
        this.clock = Objects.requireNonNull(clock);
    }

    public void subscribe(NotificationObserver observer) {
        observers.add(Objects.requireNonNull(observer));
    }

    public void unsubscribe(NotificationObserver observer) {
        observers.remove(observer);
    }

    public void notify(Patron recipient, Notification.NotificationType type, String message) {
        Notification notification = new Notification(recipient, type, message, LocalDateTime.now(clock));
        for (NotificationObserver observer : observers) {
            try {
                observer.onNotification(notification);
            } catch (RuntimeException e) {
                // One failing channel must not stop the others.
                log.error("Notification channel {} failed for patron {}",
                        observer.getClass().getSimpleName(), recipient.getId(), e);
            }
        }
    }
}
