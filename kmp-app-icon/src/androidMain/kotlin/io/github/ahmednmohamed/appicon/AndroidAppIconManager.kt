package io.github.ahmednmohamed.appicon

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * Android implementation of [AppIconManager] backed by `<activity-alias>` components
 * and [PackageManager.setComponentEnabledSetting].
 */
public class AndroidAppIconManager internal constructor(
    private val config: AppIconConfig,
    private val controller: AndroidComponentController,
) : AppIconManager {
    public constructor(
        context: Context,
        config: AppIconConfig,
    ) : this(
        config = config,
        controller = PackageManagerComponentController(context.applicationContext),
    )

    override val availableIcons: List<AppIconDefinition>
        get() = config.icons

    override fun isSupported(): Boolean = true

    override fun getCurrentIcon(): AppIconDefinition {
        // 1. Prefer an alias explicitly enabled at runtime.
        for (icon in config.icons) {
            if (controller.getEnabledState(icon.androidAlias) == ComponentState.ENABLED) {
                return icon
            }
        }

        // 2. On fresh install, aliases report DEFAULT; check which one is enabled in the manifest.
        for (icon in config.icons) {
            if (controller.getEnabledState(icon.androidAlias) == ComponentState.DEFAULT &&
                controller.isManifestEnabled(icon.androidAlias)
            ) {
                return icon
            }
        }

        return config.defaultIcon
    }

    override suspend fun setIcon(
        iconId: String,
        options: AppIconOptions,
    ): AppIconResult {
        val target =
            config.findById(iconId)
                ?: return AppIconResult.Failure("Unknown icon id '$iconId'.")
        return setIcon(target, options)
    }

    override suspend fun setIcon(
        icon: AppIconDefinition,
        options: AppIconOptions,
    ): AppIconResult {
        if (icon !in config) {
            return AppIconResult.Failure("Icon '${icon.id}' is not registered in AppIconConfig.")
        }

        if (!controller.aliasExists(icon.androidAlias)) {
            return AppIconResult.Failure(
                "Android activity-alias '${icon.androidAlias}' is not declared in AndroidManifest.xml.",
            )
        }

        if (getCurrentIcon().id == icon.id) {
            return AppIconResult.AlreadyActive(icon)
        }

        val otherAliases = config.icons.filter { it.id != icon.id }.map { it.androidAlias }

        return runCatching {
            if (options.androidEnableBeforeDisable) {
                controller.setEnabled(icon.androidAlias, enabled = true, dontKillApp = options.androidDontKillApp)
                for (alias in otherAliases) {
                    if (controller.aliasExists(alias)) {
                        controller.setEnabled(alias, enabled = false, dontKillApp = options.androidDontKillApp)
                    }
                }
            } else {
                for (alias in otherAliases) {
                    if (controller.aliasExists(alias)) {
                        controller.setEnabled(alias, enabled = false, dontKillApp = options.androidDontKillApp)
                    }
                }
                controller.setEnabled(icon.androidAlias, enabled = true, dontKillApp = options.androidDontKillApp)
            }
            AppIconResult.Changed(icon)
        }.getOrElse { throwable ->
            AppIconResult.Failure(
                reason = throwable.message ?: "Failed to switch Android app icon to '${icon.id}'.",
                cause = throwable,
            )
        }
    }

    override suspend fun resetToDefault(options: AppIconOptions): AppIconResult =
        setIcon(config.defaultIcon, options)
}

/**
 * Creates an Android [AppIconManager] using [context]'s application context.
 */
public fun createAppIconManager(
    context: Context,
    config: AppIconConfig,
): AppIconManager = AndroidAppIconManager(context = context, config = config)

internal enum class ComponentState {
    DEFAULT,
    ENABLED,
    DISABLED,
}

internal interface AndroidComponentController {
    fun aliasExists(alias: String): Boolean

    fun isManifestEnabled(alias: String): Boolean

    fun getEnabledState(alias: String): ComponentState

    fun setEnabled(
        alias: String,
        enabled: Boolean,
        dontKillApp: Boolean,
    )
}

internal fun resolveAndroidAliasClassName(
    packageName: String,
    alias: String,
): String =
    when {
        alias.startsWith(".") -> "$packageName$alias"
        alias.contains(".") -> alias
        else -> "$packageName.$alias"
    }

private class PackageManagerComponentController(
    private val appContext: Context,
) : AndroidComponentController {
    private val packageManager: PackageManager = appContext.packageManager
    private val packageName: String = appContext.packageName

    private fun componentName(alias: String): ComponentName =
        ComponentName(packageName, resolveAndroidAliasClassName(packageName, alias))

    private fun getActivityInfoOrNull(alias: String) =
        runCatching {
            val component = componentName(alias)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getActivityInfo(
                    component,
                    PackageManager.ComponentInfoFlags.of(PackageManager.MATCH_DISABLED_COMPONENTS.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getActivityInfo(component, PackageManager.MATCH_DISABLED_COMPONENTS)
            }
        }.getOrNull()

    override fun aliasExists(alias: String): Boolean = getActivityInfoOrNull(alias) != null

    override fun isManifestEnabled(alias: String): Boolean = getActivityInfoOrNull(alias)?.enabled == true

    override fun getEnabledState(alias: String): ComponentState =
        when (packageManager.getComponentEnabledSetting(componentName(alias))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> ComponentState.ENABLED
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED,
            -> ComponentState.DISABLED
            else -> ComponentState.DEFAULT
        }

    override fun setEnabled(
        alias: String,
        enabled: Boolean,
        dontKillApp: Boolean,
    ) {
        val state =
            if (enabled) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
        val flags = if (dontKillApp) PackageManager.DONT_KILL_APP else 0
        packageManager.setComponentEnabledSetting(componentName(alias), state, flags)
    }
}
