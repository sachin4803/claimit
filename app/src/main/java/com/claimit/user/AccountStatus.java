package com.claimit.user;

public enum AccountStatus {
    ACTIVE,
    /** Reported by several people. A paused user cannot log in. */
    PAUSED,
    /** Deleted by its owner. Only an empty row is left. */
    DELETED
}
