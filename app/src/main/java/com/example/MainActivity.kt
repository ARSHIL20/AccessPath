package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.security.SecureVault
import com.example.ui.AccessPathApp
import com.example.ui.theme.AccessPathTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        var isBootReady = false
        splashScreen.setKeepOnScreenCondition { !isBootReady }

        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val vault = SecureVault(this)
        val initialLang = vault.getString(SecureVault.KEY_LANGUAGE_CODE, "en").ifBlank { "en" }
        val initialAppearance = vault.getString(SecureVault.KEY_APPEARANCE_MODE, "dark").ifBlank { "dark" }
        val initialHighContrast = vault.getBoolean(SecureVault.KEY_HIGH_CONTRAST_MODE, false)
        val initialReducedMotion = vault.getBoolean(SecureVault.KEY_REDUCED_MOTION_MODE, false)
        val initialNotifications = vault.getBoolean(SecureVault.KEY_NOTIFICATIONS_ENABLED, true)
        val initialVoiceGuidance = vault.getBoolean(SecureVault.KEY_VOICE_GUIDANCE_ENABLED, false)
        val initialAutoPlayCarousels = vault.getBoolean(SecureVault.KEY_AUTO_PLAY_CAROUSELS, true)
        isBootReady = true

        setContent {
            var languageCode by remember { mutableStateOf(initialLang) }
            var appearanceMode by remember { mutableStateOf(initialAppearance) }
            var highContrast by remember { mutableStateOf(initialHighContrast) }
            var reducedMotion by remember { mutableStateOf(initialReducedMotion) }
            var notificationsEnabled by remember { mutableStateOf(initialNotifications) }
            var voiceGuidanceEnabled by remember { mutableStateOf(initialVoiceGuidance) }
            var autoPlayCarousels by remember { mutableStateOf(initialAutoPlayCarousels) }

            val baseContext = LocalContext.current
            val currentConfiguration = LocalConfiguration.current
            val localizedConfiguration = remember(currentConfiguration, languageCode) {
                createLocalizedConfiguration(currentConfiguration, languageCode)
            }
            val localizedContext = remember(baseContext, localizedConfiguration) {
                val configContext = baseContext.createConfigurationContext(localizedConfiguration)
                LocalizedContextWrapper(
                    base = baseContext,
                    localizedResourcesContext = configContext
                )
            }

            val darkTheme = when (appearanceMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            SideEffect {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfiguration,
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity
            ) {
                AccessPathTheme(
                    darkTheme = darkTheme,
                    highContrast = highContrast,
                    reducedMotionOverride = if (reducedMotion) true else null,
                    autoPlayCarousels = autoPlayCarousels
                ) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        AccessPathApp(
                            appearanceMode = appearanceMode,
                            onAppearanceModeChanged = { next ->
                                appearanceMode = next
                                vault.putString(SecureVault.KEY_APPEARANCE_MODE, next)
                            },
                            languageCode = languageCode,
                            onLanguageCodeChanged = { next ->
                                languageCode = next
                                vault.putString(SecureVault.KEY_LANGUAGE_CODE, next)
                            },
                            highContrast = highContrast,
                            onHighContrastChanged = { next ->
                                highContrast = next
                                vault.putBoolean(SecureVault.KEY_HIGH_CONTRAST_MODE, next)
                            },
                            reducedMotionEnabled = reducedMotion,
                            onReducedMotionChanged = { next ->
                                reducedMotion = next
                                vault.putBoolean(SecureVault.KEY_REDUCED_MOTION_MODE, next)
                            },
                            notificationsEnabled = notificationsEnabled,
                            onNotificationsEnabledChanged = { next ->
                                notificationsEnabled = next
                                vault.putBoolean(SecureVault.KEY_NOTIFICATIONS_ENABLED, next)
                            },
                            voiceGuidanceEnabled = voiceGuidanceEnabled,
                            onVoiceGuidanceChanged = { next ->
                                voiceGuidanceEnabled = next
                                vault.putBoolean(SecureVault.KEY_VOICE_GUIDANCE_ENABLED, next)
                            },
                            autoPlayCarouselsEnabled = autoPlayCarousels,
                            onAutoPlayCarouselsChanged = { next ->
                                autoPlayCarousels = next
                                vault.putBoolean(SecureVault.KEY_AUTO_PLAY_CAROUSELS, next)
                            }
                        )
                    }
                }
            }
        }
    }

    private fun createLocalizedConfiguration(
        baseConfig: Configuration,
        languageCode: String
    ): Configuration {
        val locale = if (languageCode == "hi") Locale.forLanguageTag("hi") else Locale.ENGLISH
        Locale.setDefault(locale)
        return Configuration(baseConfig).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
    }
}

/**
 * Wraps the Activity context so ActivityResultRegistryOwner, OnBackPressedDispatcherOwner,
 * startActivity(), and findActivity() continue resolving to the host ComponentActivity while
 * resource lookups use the selected in-app locale.
 */
private class LocalizedContextWrapper(
    base: Context,
    private val localizedResourcesContext: Context
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResourcesContext.resources
    override fun getAssets(): AssetManager = localizedResourcesContext.assets
}
