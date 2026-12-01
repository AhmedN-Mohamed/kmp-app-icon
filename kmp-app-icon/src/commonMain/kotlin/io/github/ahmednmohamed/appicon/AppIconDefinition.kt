package io.github.ahmednmohamed.appicon

/**
 * Describes a single launcher icon that can be activated on Android and iOS.
 *
 * @property id Stable identifier used in shared KMP code (e.g. `"default"`, `"dark"`, `"ramadan"`).
 * @property androidAlias `<activity-alias>` `android:name` declared in `AndroidManifest.xml`.
 *   Supports shorthand names starting with a dot (e.g. `".MainActivityDark"`) as well as fully
 *   qualified class names (e.g. `"com.example.app.MainActivityDark"`).
 * @property iosIconName Alternate icon key declared under `CFBundleAlternateIcons` in `Info.plist`,
 *   or `null` for the primary/default icon.
 * @property isDefault Whether this entry represents the app's primary/default launcher icon.
 */
public data class AppIconDefinition(
    public val id: String,
    public val androidAlias: String,
    public val iosIconName: String? = null,
    public val isDefault: Boolean = false,
) {
    public companion object {
        /**
         * Creates the primary/default icon definition (`iosIconName = null`, `isDefault = true`).
         */
        public fun default(
            androidAlias: String,
            id: String = DEFAULT_ID,
        ): AppIconDefinition =
            AppIconDefinition(
                id = id,
                androidAlias = androidAlias,
                iosIconName = null,
                isDefault = true,
            )

        /**
         * Creates an alternate icon definition (`isDefault = false`).
         */
        public fun alternate(
            id: String,
            androidAlias: String,
            iosIconName: String,
        ): AppIconDefinition =
            AppIconDefinition(
                id = id,
                androidAlias = androidAlias,
                iosIconName = iosIconName,
                isDefault = false,
            )

        public const val DEFAULT_ID: String = "default"
    }
}
