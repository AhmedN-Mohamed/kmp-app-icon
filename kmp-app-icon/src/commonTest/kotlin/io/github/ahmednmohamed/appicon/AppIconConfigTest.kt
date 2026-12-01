package io.github.ahmednmohamed.appicon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppIconConfigTest {
    @Test
    fun `dsl builds valid config with default and alternates`() {
        val config =
            appIconConfig {
                default(androidAlias = ".MainActivityDefault")
                alternate(id = "ramadan", androidAlias = ".MainActivityRamadan", iosIconName = "RamadanIcon")
                alternate(id = "dark", androidAlias = ".MainActivityDark", iosIconName = "DarkIcon")
            }

        assertEquals(3, config.icons.size)
        assertEquals("default", config.defaultIcon.id)
        assertNull(config.defaultIcon.iosIconName)
        assertTrue(config.defaultIcon.isDefault)
        assertEquals("ramadan", config.findById("ramadan")?.id)
        assertEquals("dark", config.findByIosName("DarkIcon")?.id)
        assertEquals(config.defaultIcon, config.findByIosName(null))
        assertNull(config.findById("unknown"))
        assertNull(config.findByIosName("UnknownIcon"))
    }

    @Test
    fun `fails when empty`() {
        assertFailsWith<IllegalArgumentException> {
            AppIconConfig(emptyList())
        }
    }

    @Test
    fun `fails when no default icon is provided`() {
        assertFailsWith<IllegalArgumentException> {
            AppIconConfig(
                listOf(
                    AppIconDefinition.alternate("dark", ".MainActivityDark", "DarkIcon"),
                ),
            )
        }
    }

    @Test
    fun `fails when multiple default icons are provided`() {
        assertFailsWith<IllegalArgumentException> {
            appIconConfig {
                default(androidAlias = ".MainActivityA", id = "a")
                default(androidAlias = ".MainActivityB", id = "b")
            }
        }
    }

    @Test
    fun `fails when default icon specifies non-null iosIconName`() {
        assertFailsWith<IllegalArgumentException> {
            AppIconConfig(
                listOf(
                    AppIconDefinition(
                        id = "default",
                        androidAlias = ".MainActivityDefault",
                        iosIconName = "AppIcon",
                        isDefault = true,
                    ),
                ),
            )
        }
    }

    @Test
    fun `fails when duplicate ids exist`() {
        assertFailsWith<IllegalArgumentException> {
            appIconConfig {
                default(androidAlias = ".MainActivityDefault", id = "main")
                alternate(id = "main", androidAlias = ".MainActivityAlt", iosIconName = "AltIcon")
            }
        }
    }

    @Test
    fun `fails when duplicate android aliases exist`() {
        assertFailsWith<IllegalArgumentException> {
            appIconConfig {
                default(androidAlias = ".MainActivitySame")
                alternate(id = "alt", androidAlias = ".MainActivitySame", iosIconName = "AltIcon")
            }
        }
    }

    @Test
    fun `fails when duplicate ios names exist`() {
        assertFailsWith<IllegalArgumentException> {
            appIconConfig {
                default(androidAlias = ".MainActivityDefault")
                alternate(id = "a", androidAlias = ".MainActivityA", iosIconName = "SameIcon")
                alternate(id = "b", androidAlias = ".MainActivityB", iosIconName = "SameIcon")
            }
        }
    }

    @Test
    fun `fails when alternate icon has blank ios name`() {
        assertFailsWith<IllegalArgumentException> {
            appIconConfig {
                default(androidAlias = ".MainActivityDefault")
                alternate(id = "alt", androidAlias = ".MainActivityAlt", iosIconName = "   ")
            }
        }
    }

    @Test
    fun `result isSuccess reflects Changed and AlreadyActive only`() {
        val icon = AppIconDefinition.default(".MainActivityDefault")
        assertTrue(AppIconResult.Changed(icon).isSuccess)
        assertTrue(AppIconResult.AlreadyActive(icon).isSuccess)
        assertFalse(AppIconResult.Unsupported.isSuccess)
        assertFalse(AppIconResult.Failure("boom").isSuccess)
    }
}
