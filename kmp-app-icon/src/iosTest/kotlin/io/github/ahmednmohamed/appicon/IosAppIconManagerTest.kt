package io.github.ahmednmohamed.appicon

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class IosAppIconManagerTest {
    private val config =
        appIconConfig {
            default(androidAlias = ".MainActivityDefault")
            alternate(id = "ramadan", androidAlias = ".MainActivityRamadan", iosIconName = "RamadanIcon")
            alternate(id = "dark", androidAlias = ".MainActivityDark", iosIconName = "DarkIcon")
        }

    @Test
    fun `getCurrentIcon returns default when alternateIconName is null`() {
        val bridge = FakeIosIconBridge(supported = true, activeName = null)
        val manager = IosAppIconManager(config, bridge)

        assertTrue(manager.isSupported())
        assertEquals("default", manager.getCurrentIcon().id)
    }

    @Test
    fun `setIcon returns Unsupported when device does not support alternate icons`() =
        runTest {
            val bridge = FakeIosIconBridge(supported = false, activeName = null)
            val manager = IosAppIconManager(config, bridge)

            assertFalse(manager.isSupported())
            assertEquals(AppIconResult.Unsupported, manager.setIcon("ramadan"))
            assertTrue(bridge.requestedNames.isEmpty())
        }

    @Test
    fun `setIcon returns AlreadyActive when active icon matches target`() =
        runTest {
            val bridge = FakeIosIconBridge(supported = true, activeName = "RamadanIcon")
            val manager = IosAppIconManager(config, bridge)

            val result = manager.setIcon("ramadan")
            assertIs<AppIconResult.AlreadyActive>(result)
            assertEquals("ramadan", result.icon.id)
            assertTrue(bridge.requestedNames.isEmpty())
        }

    @Test
    fun `setIcon switches to alternate and resets back to null for default`() =
        runTest {
            val bridge = FakeIosIconBridge(supported = true, activeName = null)
            val manager = IosAppIconManager(config, bridge)

            val changeResult = manager.setIcon("ramadan")
            assertIs<AppIconResult.Changed>(changeResult)
            assertEquals("ramadan", manager.getCurrentIcon().id)
            assertEquals(listOf<String?>("RamadanIcon"), bridge.requestedNames)

            val resetResult = manager.resetToDefault()
            assertIs<AppIconResult.Changed>(resetResult)
            assertEquals("default", manager.getCurrentIcon().id)
            assertEquals(listOf<String?>("RamadanIcon", null), bridge.requestedNames)
        }

    @Test
    fun `setIcon propagates UIKit NSError message as Failure`() =
        runTest {
            val bridge =
                FakeIosIconBridge(
                    supported = true,
                    activeName = null,
                    errorToReturn = "The file doesn't exist.",
                )
            val manager = IosAppIconManager(config, bridge)

            val result = manager.setIcon("dark")
            assertIs<AppIconResult.Failure>(result)
            assertEquals("The file doesn't exist.", result.reason)
            assertEquals("default", manager.getCurrentIcon().id)
        }

    @Test
    fun `setIcon returns Failure for unknown icon id`() =
        runTest {
            val bridge = FakeIosIconBridge(supported = true, activeName = null)
            val manager = IosAppIconManager(config, bridge)

            assertIs<AppIconResult.Failure>(manager.setIcon("missing"))
            assertTrue(bridge.requestedNames.isEmpty())
        }

    private class FakeIosIconBridge(
        private val supported: Boolean,
        private var activeName: String?,
        private val errorToReturn: String? = null,
    ) : IosIconBridge {
        val requestedNames = mutableListOf<String?>()

        override fun supportsAlternateIcons(): Boolean = supported

        override fun currentAlternateIconName(): String? = activeName

        override suspend fun setAlternateIconName(iconName: String?): String? {
            requestedNames += iconName
            if (errorToReturn != null) return errorToReturn
            activeName = iconName
            return null
        }
    }
}
