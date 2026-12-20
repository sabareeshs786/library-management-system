package com.library.notification;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Keeps an in-app inbox per patron. */
public class InAppNotificationObserver implements NotificationObserver {

    private final Map<String, List<Notification>> inboxes = new ConcurrentHashMap<>();

    @Override
    public void onNotification(Notification n) {
        inboxes.computeIfAbsent(n.recipient().getId(), id -> Collections.synchronizedList(new ArrayList<>())).add(n);
    }

    public List<Notification> getInbox(String patronId) {
        return List.copyOf(inboxes.getOrDefault(patronId, List.of()));
    }
}
