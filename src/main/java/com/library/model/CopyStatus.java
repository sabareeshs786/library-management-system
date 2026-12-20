package com.library.model;

public enum CopyStatus {
    /** On the shelf and can be borrowed by anyone. */
    AVAILABLE,
    /** Checked out by a patron. */
    BORROWED,
    /** Returned, but held on the shelf for the patron at the head of the reservation queue. */
    ON_HOLD
}
