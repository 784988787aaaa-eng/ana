package com.smartledger.activator.core

/**
 * Coordinates foreground/background auto-lock with bounded suppression for legitimate
 * in-app system activities (SAF document pickers, QR camera capture, share sheets).
 *
 * Security invariants:
 * - Leaving the app normally (Home, app switcher, screen off) ALWAYS locks immediately.
 * - Suppressing lock for an in-app picker is strictly one-shot and time-bounded (default 2 min).
 * - If the user stays away in the picker longer than the timeout, [onActivityResumed] locks
 *   immediately on return while preserving any staged backup import in ViewModel state.
 */
class AppLockPolicy(
    private val clockMs: () -> Long = System::currentTimeMillis,
    private val maxInAppFlowDurationMs: Long = DEFAULT_MAX_IN_APP_FLOW_MS
) {
    private var pendingInAppFlowDeadlineMs: Long? = null
    private var activeInAppFlowDeadlineMs: Long? = null

    fun allowNextInAppExternalFlow() {
        pendingInAppFlowDeadlineMs = clockMs() + maxInAppFlowDurationMs
    }

    /**
     * Called from Activity.onStop() when !isChangingConfigurations.
     * Returns true if the app MUST lock now, or false if this stop belongs to a valid
     * in-app external flow (SAF picker / camera / share sheet).
     */
    fun shouldLockOnStop(): Boolean {
        val now = clockMs()
        val deadline = pendingInAppFlowDeadlineMs
        pendingInAppFlowDeadlineMs = null
        if (deadline != null && now <= deadline) {
            activeInAppFlowDeadlineMs = deadline
            return false
        }
        activeInAppFlowDeadlineMs = null
        return true
    }

    /**
     * Called from Activity.onResume().
     * Returns true if an in-app external flow exceeded its safety timeout while backgrounded
     * and the app must now lock.
     */
    fun shouldLockOnResume(): Boolean {
        val now = clockMs()
        val activeDeadline = activeInAppFlowDeadlineMs
        activeInAppFlowDeadlineMs = null
        if (activeDeadline != null && now > activeDeadline) {
            pendingInAppFlowDeadlineMs = null
            return true
        }
        val pendingDeadline = pendingInAppFlowDeadlineMs
        if (pendingDeadline != null && now > pendingDeadline) {
            pendingInAppFlowDeadlineMs = null
        }
        return false
    }

    fun reset() {
        pendingInAppFlowDeadlineMs = null
        activeInAppFlowDeadlineMs = null
    }

    companion object {
        const val DEFAULT_MAX_IN_APP_FLOW_MS = 120_000L
    }
}
