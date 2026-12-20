package com.library.notification;

import com.library.model.Patron;

import java.time.LocalDateTime;

public record Notification(Patron recipient, NotificationType type, String message, LocalDateTime sentAt) {

    public enum NotificationType { RESERVATION_READY, RESERVATION_CANCELLED, OVERDUE }
}
