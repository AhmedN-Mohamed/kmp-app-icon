package io.github.ahmednmohamed.appicon

/**
 * Outcome of an [AppIconManager.setIcon] or [AppIconManager.resetToDefault] call.
 */
public sealed interface AppIconResult {
    /** The launcher icon was successfully switched to [icon]. */
    public data class Changed(
        public val icon: AppIconDefinition,
    ) : AppIconResult

    /** The requested [icon] was already active; no platform change was triggered. */
    public data class AlreadyActive(
        public val icon: AppIconDefinition,
    ) : AppIconResult

    /** The current platform or OS configuration does not support alternate app icons. */
    public data object Unsupported : AppIconResult

    /** Switching failed because of a configuration or platform error. */
    public data class Failure(
        public val reason: String,
        public val cause: Throwable? = null,
    ) : AppIconResult

    /** Returns `true` when the requested icon is now active ([Changed] or [AlreadyActive]). */
    public val isSuccess: Boolean
        get() = this is Changed || this is AlreadyActive
}
