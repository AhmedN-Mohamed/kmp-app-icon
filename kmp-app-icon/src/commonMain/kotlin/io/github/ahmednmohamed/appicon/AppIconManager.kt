package io.github.ahmednmohamed.appicon

/**
 * Cross-platform controller for reading and switching the app's launcher icon on Android and iOS.
 */
public interface AppIconManager {
    /** All icons configured in the underlying [AppIconConfig]. */
    public val availableIcons: List<AppIconDefinition>

    /** Returns `true` if the current device and OS support switching app icons. */
    public fun isSupported(): Boolean

    /**
     * Returns the currently active icon, falling back to [AppIconConfig.defaultIcon] if the
     * active platform icon is unrecognized.
     */
    public fun getCurrentIcon(): AppIconDefinition

    /**
     * Switches the launcher icon to the configured icon with [iconId].
     * Returns [AppIconResult.Failure] if [iconId] is not registered in [availableIcons].
     */
    public suspend fun setIcon(
        iconId: String,
        options: AppIconOptions = AppIconOptions(),
    ): AppIconResult

    /**
     * Switches the launcher icon to [icon].
     * Returns [AppIconResult.Failure] if [icon] is not registered in [availableIcons].
     */
    public suspend fun setIcon(
        icon: AppIconDefinition,
        options: AppIconOptions = AppIconOptions(),
    ): AppIconResult

    /** Resets the launcher icon back to [AppIconConfig.defaultIcon]. */
    public suspend fun resetToDefault(
        options: AppIconOptions = AppIconOptions(),
    ): AppIconResult
}
