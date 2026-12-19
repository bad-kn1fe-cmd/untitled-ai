package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.data.datastore.UserSettings
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.PillNavigationHotbar
import com.example.ui.theme.AiRoleplayTheme
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class LiquidGlassRenderTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun renderLiquidGlassSurface_allFrostTypes_doesNotCrash() {
        val frostTypes = listOf("clear", "frosted", "crystal", "smoked")
        composeTestRule.setContent {
            AiRoleplayTheme {
                val outerBackdrop = rememberLayerBackdrop()
                CompositionLocalProvider(LocalLiquidBackdrop provides outerBackdrop) {
                    Box(modifier = Modifier.size(360.dp, 640.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .layerBackdrop(outerBackdrop)
                                .background(Color(0xFF1A1B2E))
                        ) {
                            Column {
                                frostTypes.forEach { frost ->
                                    val settings = UserSettings(
                                        glassmorphismEnabled = true,
                                        liquidGlassEnabled = true,
                                        liquidGlassFrostType = frost,
                                        liquidGlassEffectStrength = 0.85f,
                                        glassBlurRadius = 16f,
                                        glassAlpha = 0.65f,
                                        glassBorderGlow = true,
                                        glassSpecularIntensity = 0.85f,
                                        liquidGlassChromaticAberration = frost == "crystal"
                                    )
                                    val innerBackdrop = rememberLayerBackdrop()
                                    Box(modifier = Modifier.size(300.dp, 100.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .layerBackdrop(innerBackdrop)
                                                .background(Color.Blue)
                                        )
                                        LiquidGlassSurface(
                                            userSettings = settings,
                                            shape = RoundedCornerShape(16.dp),
                                            backdrop = innerBackdrop,
                                            modifier = Modifier.size(200.dp, 72.dp)
                                        ) {
                                            LiquidGlassPillButton(
                                                text = frost,
                                                onClick = {},
                                                userSettings = settings,
                                                backdrop = innerBackdrop
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        PillNavigationHotbar(
                            currentRoute = "vault_general",
                            onNavigate = {},
                            userSettings = UserSettings(
                                glassmorphismEnabled = true,
                                liquidGlassEnabled = true,
                                liquidGlassFrostType = "frosted"
                            )
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
    }
}
