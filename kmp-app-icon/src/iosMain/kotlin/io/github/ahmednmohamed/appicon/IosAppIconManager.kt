package io.github.ahmednmohamed.appicon

import kotlinx.coroutines.suspendCancellableCoroutine
import platform.UIKit.UIApplication
import platform.UIKit.alternateIconName
import platform.UIKit.setAlternateIconName
import platform.UIKit.supportsAlternateIcons
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume

/**
 * iOS implementation of [AppIconManager] backed by `UIApplication.sharedApplication.setAlternateIconName`.
 *
 * Requires zero CocoaPods or external native dependencies.
 */
public class IosAppIconManager internal constructor(
    private val config: AppIconConfig,
    private val bridge: IosIconBridge,
) : AppIconManager {
    public constructor(config: AppIconConfig) : this(
        config = config,
        bridge = UIKitIconBridge,
    )

    override val availableIcons: List<AppIconDefinition>
        get() = config.icons

    override fun isSupported(): Boolean = bridge.supportsAlternateIcons()

    override fun getCurrentIcon(): AppIconDefinition {
        val activeName = bridge.currentAlternateIconName()
        return config.findByIosName(activeName) ?: config.defaultIcon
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

        if (!bridge.supportsAlternateIcons()) {
            return AppIconResult.Unsupported
        }

        if (bridge.currentAlternateIconName() == icon.iosIconName) {
            return AppIconResult.AlreadyActive(icon)
        }

        val errorMessage = bridge.setAlternateIconName(icon.iosIconName)
        return if (errorMessage == null) {
            AppIconResult.Changed(icon)
        } else {
            AppIconResult.Failure(reason = errorMessage)
        }
    }

    override suspend fun resetToDefault(options: AppIconOptions): AppIconResult =
        setIcon(config.defaultIcon, options)
}

/**
 * Creates an iOS [AppIconManager].
 */
public fun createAppIconManager(config: AppIconConfig): AppIconManager = IosAppIconManager(config)

internal interface IosIconBridge {
    fun supportsAlternateIcons(): Boolean

    fun currentAlternateIconName(): String?

    /**
     * Switches to [iconName] (`null` resets to primary icon).
     * Returns `null` on success, or an error description on failure.
     */
    suspend fun setAlternateIconName(iconName: String?): String?
}

private object UIKitIconBridge : IosIconBridge {
    override fun supportsAlternateIcons(): Boolean =
        UIApplication.sharedApplication.supportsAlternateIcons

    override fun currentAlternateIconName(): String? =
        UIApplication.sharedApplication.alternateIconName

    override suspend fun setAlternateIconName(iconName: String?): String? =
        suspendCancellableCoroutine { continuation ->
            dispatch_async(dispatch_get_main_queue()) {
                if (!continuation.isActive) return@dispatch_async
                UIApplication.sharedApplication.setAlternateIconName(iconName) { error ->
                    if (!continuation.isActive) return@setAlternateIconName
                    continuation.resume(error?.localizedDescription)
                }
            }
        }
}
