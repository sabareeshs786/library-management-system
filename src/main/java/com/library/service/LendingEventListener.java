package com.library.service;

import com.library.model.BookCopy;
import com.library.model.LendingRecord;

/**
 * Observer pattern: lets other components react to lending events without the
 * {@link LendingService} knowing about them (e.g. reservations react to returns).
 */
public interface LendingEventListener {

    default void onCheckout(LendingRecord record, BookCopy copy) {
    }

    default void onReturn(LendingRecord record, BookCopy copy) {
    }
}
