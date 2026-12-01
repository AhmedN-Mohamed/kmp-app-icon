package io.github.ahmednmohamed.appicon

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AndroidAppIconManagerTest {
    private val config =
        appIconConfig {
            default(androidAlias = ".MainActivityDefault")
            alternate(id = "ramadan", androidAlias = ".MainActivityRamadan", iosIconName = "RamadanIcon")
            alternate(id = "dark", androidAlias = ".MainActivityDark", iosIconName = "DarkIcon")
        }

    @Test
    fun `resolves shorthand, simple, and fully qualified alias names`() {
        assertEquals("com.example.app.MainActivityDark", resolveAndroidAliasClassName("com.example.app", ".MainActivityDark"))
        assertEquals("com.example.app.MainActivityDark", resolveAndroidAliasClassName("com.example.app", "MainActivityDark"))
        assertEquals(
            "com.other.pkg.MainActivityDark",
            resolveAndroidAliasClassName("com.example.app", "com.other.pkg.MainActivityDark"),
        )
    }

    @Test
    fun `getCurrentIcon detects manifest default on fresh install`() {
        val fake = FakeAndroidComponentController(
            declaredAliases = setOf(".MainActivityDefault", ".MainActivityRamadan", ".MainActivityDark"),
            manifestEnabledAliases = setOf(".MainActivityDefault"),
        )
        val manager = AndroidAppIconManager(config, fake)

        assertTrue(manager.isSupported())
        assertEquals("default", manager.getCurrentIcon().id)
    }

    @Test
    fun `setIcon returns AlreadyActive when target is already active`() =
        runTest {
            val fake = FakeAndroidComponentController(
                declaredAliases = setOf(".MainActivityDefault", ".MainActivityRamadan", ".MainActivityDark"),
                manifestEnabledAliases = setOf(".MainActivityDefault"),
            )
            val manager = AndroidAppIconManager(config, fake)

            val result = manager.setIcon("default")
            assertIs<AppIconResult.AlreadyActive>(result)
            assertEquals("default", result.icon.id)
            assertTrue(fake.calls.isEmpty())
        }

    @Test
    fun `setIcon enables target before disabling others by default`() =
        runTest {
            val fake = FakeAndroidComponentController(
                declaredAliases = setOf(".MainActivityDefault", ".MainActivityRamadan", ".MainActivityDark"),
                manifestEnabledAliases = setOf(".MainActivityDefault"),
            )
            val manager = AndroidAppIconManager(config, fake)

            val result = manager.setIcon("ramadan")

            assertIs<AppIconResult.Changed>(result)
            assertEquals("ramadan", result.icon.id)
            assertEquals("ramadan", manager.getCurrentIcon().id)

            // First call MUST enable the target before disabling other aliases.
            assertEquals(Triple(".MainActivityRamadan", true, true), fake.calls.first())
            assertEquals(ComponentState.ENABLED, fake.getEnabledState(".MainActivityRamadan"))
            assertEquals(ComponentState.DISABLED, fake.getEnabledState(".MainActivityDefault"))
            assertEquals(ComponentState.DISABLED, fake.getEnabledState(".MainActivityDark"))
        }

    @Test
    fun `setIcon respects androidEnableBeforeDisable = false and androidDontKillApp = false`() =
        runTest {
            val fake = FakeAndroidComponentController(
                declaredAliases = setOf(".MainActivityDefault", ".MainActivityRamadan", ".MainActivityDark"),
                manifestEnabledAliases = setOf(".MainActivityDefault"),
            )
            val manager = AndroidAppIconManager(config, fake)

            val result =
                manager.setIcon(
                    iconId = "dark",
                    options = AppIconOptions(androidDontKillApp = false, androidEnableBeforeDisable = false),
                )

            assertIs<AppIconResult.Changed>(result)
            // Last call enables the target when androidEnableBeforeDisable = false.
            assertEquals(Triple(".MainActivityDark", true, false), fake.calls.last())
            assertTrue(fake.calls.all { (_, _, dontKillApp) -> !dontKillApp })
        }

    @Test
    fun `setIcon refuses to switch if target alias is missing from manifest`() =
        runTest {
            val fake = FakeAndroidComponentController(
                declaredAliases = setOf(".MainActivityDefault"),
                manifestEnabledAliases = setOf(".MainActivityDefault"),
            )
            val manager = AndroidAppIconManager(config, fake)

            val result = manager.setIcon("ramadan")

            assertIs<AppIconResult.Failure>(result)
            // Must NOT disable existing aliases when target does not exist!
            assertTrue(fake.calls.isEmpty())
            assertEquals("default", manager.getCurrentIcon().id)
        }

    @Test
    fun `setIcon returns Failure for unknown id`() =
        runTest {
            val fake = FakeAndroidComponentController(
                declaredAliases = setOf(".MainActivityDefault", ".MainActivityRamadan"),
                manifestEnabledAliases = setOf(".MainActivityDefault"),
            )
            val manager = AndroidAppIconManager(config, fake)

            assertIs<AppIconResult.Failure>(manager.setIcon("nonexistent"))
            assertTrue(fake.calls.isEmpty())
        }

    @Test
    fun `resetToDefault switches back to primary icon`() =
        runTest {
            val fake = FakeAndroidComponentController(
                declaredAliases = setOf(".MainActivityDefault", ".MainActivityRamadan", ".MainActivityDark"),
                manifestEnabledAliases = setOf(".MainActivityDefault"),
            )
            val manager = AndroidAppIconManager(config, fake)

            assertIs<AppIconResult.Changed>(manager.setIcon("ramadan"))
            assertEquals("ramadan", manager.getCurrentIcon().id)

            val resetResult = manager.resetToDefault()
            assertIs<AppIconResult.Changed>(resetResult)
            assertEquals("default", resetResult.icon.id)
            assertEquals("default", manager.getCurrentIcon().id)
        }

    private class FakeAndroidComponentController(
        private val declaredAliases: Set<String>,
        private val manifestEnabledAliases: Set<String>,
    ) : AndroidComponentController {
        private val states = mutableMapOf<String, ComponentState>()
        val calls = mutableListOf<Triple<String, Boolean, Boolean>>()

        override fun aliasExists(alias: String): Boolean = alias in declaredAliases

        override fun isManifestEnabled(alias: String): Boolean = alias in manifestEnabledAliases

        override fun getEnabledState(alias: String): ComponentState = states[alias] ?: ComponentState.DEFAULT

        override fun setEnabled(
            alias: String,
            enabled: Boolean,
            dontKillApp: Boolean,
        ) {
            calls += Triple(alias, enabled, dontKillApp)
            states[alias] = if (enabled) ComponentState.ENABLED else ComponentState.DISABLED
        }
    }
}
