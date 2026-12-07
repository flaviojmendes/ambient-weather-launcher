package com.ambient.weatherlauncher

import com.ambient.weatherlauncher.data.model.BoundWidgetConfig
import com.ambient.weatherlauncher.data.model.DrawerAppItem
import com.ambient.weatherlauncher.data.model.DrawerBuiltInWidgetType
import com.ambient.weatherlauncher.data.model.DrawerCommandWidgetItem
import com.ambient.weatherlauncher.data.model.DrawerIconStyle
import com.ambient.weatherlauncher.data.model.DrawerPageConfig
import com.ambient.weatherlauncher.data.model.DrawerWeatherWidgetItem
import com.ambient.weatherlauncher.data.model.DrawerWorkspaceConfig
import com.ambient.weatherlauncher.data.model.DrawerWorkspaceDefaults
import com.ambient.weatherlauncher.data.model.EcosystemTheme
import com.ambient.weatherlauncher.data.model.MiniWidgetVisualStyle
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.data.model.WidgetFrameStyle
import com.ambient.weatherlauncher.data.model.WidgetGlobalStyleMapper
import com.ambient.weatherlauncher.ui.theme.visualSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class EcosystemThemeAndDragTest {

    @Test
    fun allEcosystemThemesHaveCompleteSpecsAndBilingualMetadata() {
        val themes = EcosystemTheme.entries
        assertTrue(themes.size >= 8)

        val ptLocale = Locale.Builder().setLanguage("pt").setRegion("BR").build()
        themes.forEach { theme ->
            assertTrue(theme.label(Locale.US).isNotBlank())
            assertTrue(theme.label(ptLocale).isNotBlank())
            assertTrue(theme.tagline(Locale.US).isNotBlank())
            assertTrue(theme.tagline(ptLocale).isNotBlank())

            val spec = theme.visualSpec()
            assertTrue("cardCornerRadiusDp should be non-negative", spec.cardCornerRadiusDp >= 0)
            assertTrue("iconCornerRadiusDp should be non-negative", spec.iconCornerRadiusDp >= 0)
            assertTrue("borderStrokeDp should be positive", spec.borderStrokeDp > 0f)
        }
    }

    @Test
    fun widgetGlobalStyleMapperPreservesGeometryWhenApplyingThemePreset() {
        val weather = listOf(
            WeatherWidgetKind.CURRENT_WEATHER.toDefaultConfig().copy(
                xFraction = 0.25f,
                yFraction = 0.40f,
                widthDp = 310,
                heightDp = 175
            )
        )
        val bound = listOf(
            BoundWidgetConfig(
                appWidgetId = 42,
                label = "Sample",
                xFraction = 0.15f,
                yFraction = 0.55f,
                widthDp = 260,
                heightDp = 140
            )
        )
        val cyberSpec = EcosystemTheme.CYBER_HUD.dataPreset.widgetSpec

        val styledWeather = WidgetGlobalStyleMapper.applyStyleToWeatherWidgets(weather, cyberSpec)
        val styledBound = WidgetGlobalStyleMapper.applyStyleToBoundWidgets(bound, cyberSpec)

        assertEquals(WidgetFrameStyle.NEON_HUD, styledWeather.single().frameStyle)
        assertEquals(0.25f, styledWeather.single().xFraction, 0.0001f)
        assertEquals(0.40f, styledWeather.single().yFraction, 0.0001f)
        assertEquals(310, styledWeather.single().widthDp)
        assertEquals(175, styledWeather.single().heightDp)

        assertEquals(WidgetFrameStyle.NEON_HUD, styledBound.single().frameStyle)
        assertEquals(0.15f, styledBound.single().xFraction, 0.0001f)
        assertEquals(260, styledBound.single().widthDp)
    }

    @Test
    fun drawerWorkspaceApplyEcosystemThemeUnifiesAppsAndWidgets() {
        val samplePage = DrawerPageConfig(
            id = "page_test",
            name = "Test",
            apps = listOf(
                DrawerAppItem(
                    id = "app_1",
                    packageName = "com.example.app",
                    activityName = "MainActivity",
                    xFraction = 0.2f,
                    yFraction = 0.3f,
                    styleOverride = DrawerIconStyle.NEON_WIRE
                )
            ),
            commandWidgets = listOf(
                DrawerCommandWidgetItem(
                    id = "cmd_1",
                    type = DrawerBuiltInWidgetType.DEVICE_TELEMETRY,
                    xFraction = 0.1f,
                    yFraction = 0.1f,
                    frameStyle = WidgetFrameStyle.GLASS_LIGHT
                )
            ),
            weatherWidgets = listOf(
                DrawerWeatherWidgetItem(
                    id = "dw_mini",
                    config = WeatherWidgetKind.MINI_BATTERY.toDefaultConfig()
                ),
                DrawerWeatherWidgetItem(
                    id = "dw_bar",
                    config = WeatherWidgetKind.ANDROID_STATUS_BAR.toDefaultConfig()
                )
            ),
            androidWidgets = listOf(
                BoundWidgetConfig(
                    appWidgetId = 99,
                    label = "Sys"
                )
            )
        )
        val workspace = DrawerWorkspaceConfig(
            activePageId = "page_test",
            pages = listOf(samplePage)
        )

        val updated = DrawerWorkspaceDefaults.applyEcosystemTheme(workspace, EcosystemTheme.SWISS_MODERNIST)
        val updatedPage = updated.pages.single()

        assertEquals(EcosystemTheme.SWISS_MODERNIST.dataPreset.drawerIconStyle, updated.appearance.iconStyle)
        assertNull("App styleOverride should be cleared", updatedPage.apps.single().styleOverride)
        assertEquals(WidgetFrameStyle.MIDNIGHT_SOLID, updatedPage.commandWidgets.single().frameStyle)
        assertEquals(WidgetFrameStyle.MIDNIGHT_SOLID, updatedPage.androidWidgets.single().frameStyle)

        val updatedMini = updatedPage.weatherWidgets.first { it.id == "dw_mini" }.config
        val updatedBar = updatedPage.weatherWidgets.first { it.id == "dw_bar" }.config
        assertEquals(MiniWidgetVisualStyle.BAR_METER, updatedMini.miniVisualStyle)
        assertEquals(EcosystemTheme.SWISS_MODERNIST.dataPreset.statusBarVisualMode, updatedBar.statusBarConfig.visualMode)
    }
}
