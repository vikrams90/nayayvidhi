package com.foliopress.magazine.viewmodel

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class SyncSignalDisposition {
    EXECUTED,
    COALESCED_INTO_PENDING,
    IGNORED_STALE
}

/**
 * Single-flight coalescing coordinator for backend sync signals.
 *
 * Guarantees:
 * 1. Never runs multiple syncs concurrently.
 * 2. If 2+ signals arrive while a sync is already running, they collapse into
 *    a single follow-up pass ("pendingAnotherPass = true") and all extra signals are ignored.
 * 3. Duplicate or older signal versions already covered by the latest sync are ignored.
 */
class SyncSignalCoalescer {

    private val mutex = Mutex()
    private var inFlight = false
    private var pendingAnotherPass = false
    private var highestKnownVersion = 0L
    private var lastCompletedVersion = 0L

    suspend fun currentCompletedVersion(): Long = mutex.withLock { lastCompletedVersion }

    suspend fun enqueue(
        signalVersion: Long? = null,
        force: Boolean = false,
        executeSync: suspend (targetVersion: Long) -> Long?
    ): SyncSignalDisposition {
        val shouldStart = mutex.withLock {
            if (signalVersion != null && signalVersion > highestKnownVersion) {
                highestKnownVersion = signalVersion
            }

            if (!force && signalVersion != null && !inFlight && signalVersion <= lastCompletedVersion) {
                return@withLock null // IGNORED_STALE
            }

            if (inFlight) {
                if (!force && signalVersion != null && signalVersion <= lastCompletedVersion) {
                    return@withLock null // IGNORED_STALE
                }
                pendingAnotherPass = true
                return@withLock false // COALESCED_INTO_PENDING
            }

            inFlight = true
            pendingAnotherPass = false
            true
        }

        if (shouldStart == null) return SyncSignalDisposition.IGNORED_STALE
        if (!shouldStart) return SyncSignalDisposition.COALESCED_INTO_PENDING

        try {
            while (true) {
                val targetVersion = mutex.withLock { highestKnownVersion }
                val syncedVersion = executeSync(targetVersion)

                val runAnother = mutex.withLock {
                    if (syncedVersion != null && syncedVersion > lastCompletedVersion) {
                        lastCompletedVersion = syncedVersion
                        if (syncedVersion > highestKnownVersion) {
                            highestKnownVersion = syncedVersion
                        }
                    }
                    if (pendingAnotherPass) {
                        pendingAnotherPass = false
                        true
                    } else {
                        inFlight = false
                        false
                    }
                }
                if (!runAnother) break
            }
        } finally {
            mutex.withLock {
                inFlight = false
                pendingAnotherPass = false
            }
        }
        return SyncSignalDisposition.EXECUTED
    }
}
