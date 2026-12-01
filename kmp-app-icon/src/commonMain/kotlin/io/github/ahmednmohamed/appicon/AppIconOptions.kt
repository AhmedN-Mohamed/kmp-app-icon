package io.github.ahmednmohamed.appicon

/**
 * Optional platform behavior flags for [AppIconManager.setIcon].
 *
 * @property androidDontKillApp When `true` (default), passes `PackageManager.DONT_KILL_APP` on
 *   Android so the system avoids terminating the process immediately when toggling aliases.
 * @property androidEnableBeforeDisable When `true` (default), enables the new `<activity-alias>`
 *   before disabling the previous aliases so the app always retains an active launcher entry even
 *   if interrupted mid-switch.
 */
public data class AppIconOptions(
    public val androidDontKillApp: Boolean = true,
    public val androidEnableBeforeDisable: Boolean = true,
)
