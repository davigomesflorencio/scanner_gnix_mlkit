package com.davi.dev.scannermlkit.domain.model

/** Result of asking whether a limited feature can be used right now. */
enum class UseCheck {
    ALLOWED,

    /** Only users signed in with Google can use the feature. */
    LOGIN_REQUIRED,

    /** The free uses are over. */
    LIMIT_REACHED,

    /** The count could not be confirmed with the server (never synced for this account, and offline). */
    OFFLINE,
}
