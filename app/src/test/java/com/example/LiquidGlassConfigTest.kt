package com.example

import com.example.data.datastore.UserSettings
import com.example.ui.components.LiquidGlassFrostType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassConfigTest {

    @Test
    fun frostTypeFromId_parsesKnownAndFallsBackToFrosted() {
        assertEquals(LiquidGlassFrostType.CLEAR, LiquidGlassFrostType.fromId("clear"))
        assertEquals(LiquidGlassFrostType.FROSTED, LiquidGlassFrostType.fromId("frosted"))
        assertEquals(LiquidGlassFrostType.CRYSTAL, LiquidGlassFrostType.fromId("CRYSTAL"))
        assertEquals(LiquidGlassFrostType.SMOKED, LiquidGlassFrostType.fromId("smoked"))
        assertEquals(LiquidGlassFrostType.FROSTED, LiquidGlassFrostType.fromId("unknown_type"))
    }

    @Test
    fun userSettings_defaultLiquidGlassValuesAreSafe() {
        val defaults = UserSettings()
        assertFalse(defaults.liquidGlassEnabled)
        assertEquals("frosted", defaults.liquidGlassFrostType)
        assertEquals(0.7f, defaults.liquidGlassEffectStrength, 0.0001f)
        assertFalse(defaults.liquidGlassChromaticAberration)
        assertTrue(defaults.glassBlurRadius in 0f..32f)
        assertTrue(defaults.glassAlpha in 0.15f..0.95f)
    }
}
