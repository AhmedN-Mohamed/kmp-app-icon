package io.github.ahmednmohamed.appicon

/**
 * Validated registry of all launcher icons supported by an application.
 *
 * Construct directly or with the [appIconConfig] DSL:
 * ```kotlin
 * val config = appIconConfig {
 *     default(androidAlias = ".MainActivityDefault")
 *     alternate(id = "dark", androidAlias = ".MainActivityDark", iosIconName = "DarkIcon")
 * }
 * ```
 */
public class AppIconConfig(
    public val icons: List<AppIconDefinition>,
) {
    /** The single primary/default icon in [icons]. */
    public val defaultIcon: AppIconDefinition

    private val byId: Map<String, AppIconDefinition>
    private val byIosName: Map<String, AppIconDefinition>

    init {
        require(icons.isNotEmpty()) { "AppIconConfig must contain at least one AppIconDefinition." }

        val defaults = icons.filter { it.isDefault }
        require(defaults.size == 1) {
            "AppIconConfig must contain exactly one default icon (found ${defaults.size})."
        }
        defaultIcon = defaults.first()
        require(defaultIcon.iosIconName == null) {
            "Default icon '${defaultIcon.id}' must have iosIconName = null (iOS uses null for the primary icon)."
        }

        val seenIds = mutableSetOf<String>()
        val seenAliases = mutableSetOf<String>()
        val seenIosNames = mutableSetOf<String>()

        for (icon in icons) {
            require(icon.id.isNotBlank()) { "AppIconDefinition.id must not be blank." }
            require(seenIds.add(icon.id)) { "Duplicate AppIconDefinition.id '${icon.id}'." }

            require(icon.androidAlias.isNotBlank()) {
                "AppIconDefinition.androidAlias must not be blank for icon '${icon.id}'."
            }
            require(seenAliases.add(icon.androidAlias)) {
                "Duplicate AppIconDefinition.androidAlias '${icon.androidAlias}'."
            }

            if (!icon.isDefault) {
                val iosName = icon.iosIconName
                require(!iosName.isNullOrBlank()) {
                    "Alternate icon '${icon.id}' must define a non-blank iosIconName."
                }
                require(seenIosNames.add(iosName)) {
                    "Duplicate AppIconDefinition.iosIconName '$iosName'."
                }
            }
        }

        byId = icons.associateBy { it.id }
        byIosName = icons.mapNotNull { icon -> icon.iosIconName?.let { it to icon } }.toMap()
    }

    /** Looks up a configured icon by its [AppIconDefinition.id]. */
    public fun findById(id: String): AppIconDefinition? = byId[id]

    /**
     * Looks up a configured icon by its iOS alternate icon name.
     * Passing `null` returns [defaultIcon].
     */
    public fun findByIosName(iosIconName: String?): AppIconDefinition? =
        if (iosIconName == null) defaultIcon else byIosName[iosIconName]

    /** Returns `true` if [icon] matches a configured icon in this registry. */
    public operator fun contains(icon: AppIconDefinition): Boolean = byId[icon.id] == icon

    override fun equals(other: Any?): Boolean =
        this === other || (other is AppIconConfig && icons == other.icons)

    override fun hashCode(): Int = icons.hashCode()

    override fun toString(): String = "AppIconConfig(icons=$icons)"
}

/**
 * DSL builder for constructing an [AppIconConfig].
 */
public class AppIconConfigBuilder {
    private val icons = mutableListOf<AppIconDefinition>()

    /** Registers the primary/default icon. */
    public fun default(
        androidAlias: String,
        id: String = AppIconDefinition.DEFAULT_ID,
    ) {
        icons += AppIconDefinition.default(androidAlias = androidAlias, id = id)
    }

    /** Registers an alternate icon. */
    public fun alternate(
        id: String,
        androidAlias: String,
        iosIconName: String,
    ) {
        icons += AppIconDefinition.alternate(id = id, androidAlias = androidAlias, iosIconName = iosIconName)
    }

    /** Registers a pre-constructed [AppIconDefinition]. */
    public fun icon(definition: AppIconDefinition) {
        icons += definition
    }

    public fun build(): AppIconConfig = AppIconConfig(icons.toList())
}

/**
 * Builds a validated [AppIconConfig] using a Kotlin DSL.
 */
public fun appIconConfig(block: AppIconConfigBuilder.() -> Unit): AppIconConfig =
    AppIconConfigBuilder().apply(block).build()
