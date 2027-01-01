package com.nadinee.christmasmagic.desktop

import java.io.File
import java.util.Properties

enum class WeatherMode(val label: String) {
    CALM("Тихий снег"),
    BLIZZARD("Метель"),
    AURORA("Сияние")
}

data class OverlaySettings(
    val scaleMultiplier: Float = 0.85f,
    val showSnow: Boolean = true,
    val weatherMode: WeatherMode = WeatherMode.CALM,
    val showGarland: Boolean = false,
    val showIcicles: Boolean = false,
    val showCountdown: Boolean = false,
    val soundEnabled: Boolean = true,
    val nightModeEnabled: Boolean = true,
    val walkOnWindows: Boolean = true,
    val autoScenesEnabled: Boolean = false,
    val playerScore: Int = 0,
    val charsScore: Int = 0,
    val bestStreak: Int = 0,
    val dockXDp: Float? = null,
    val dockYDp: Float? = null,
    val countdownXDp: Float = 28f,
    val countdownYDp: Float = 44f,
    val visibleSanta: Boolean = true,
    val visibleSnowman: Boolean = true,
    val visibleTree: Boolean = true,
    val visibleReindeer: Boolean = true
)

object AppSettingsStorage {
    private val settingsFile: File by lazy {
        val dir = File(System.getProperty("user.home"), ".christmas-magic-desktop")
        if (!dir.exists()) dir.mkdirs()
        File(dir, "settings.properties")
    }

    fun load(): OverlaySettings {
        if (!settingsFile.exists()) return OverlaySettings()
        return runCatching {
            val props = Properties()
            settingsFile.inputStream().use { props.load(it) }
            val weatherName = props.getProperty("weatherMode", WeatherMode.CALM.name)
            val weather = WeatherMode.values().firstOrNull { it.name == weatherName } ?: WeatherMode.CALM
            OverlaySettings(
                scaleMultiplier = props.getProperty("scaleMultiplier")?.toFloatOrNull()?.coerceIn(0.6f, 1.3f) ?: 0.85f,
                showSnow = props.getProperty("showSnow")?.toBooleanStrictOrNull() ?: true,
                weatherMode = weather,
                showGarland = props.getProperty("showGarland")?.toBooleanStrictOrNull() ?: false,
                showIcicles = props.getProperty("showIcicles")?.toBooleanStrictOrNull() ?: false,
                showCountdown = props.getProperty("showCountdown")?.toBooleanStrictOrNull() ?: false,
                soundEnabled = props.getProperty("soundEnabled")?.toBooleanStrictOrNull() ?: true,
                nightModeEnabled = props.getProperty("nightModeEnabled")?.toBooleanStrictOrNull() ?: true,
                walkOnWindows = props.getProperty("walkOnWindows")?.toBooleanStrictOrNull() ?: true,
                autoScenesEnabled = props.getProperty("autoScenesEnabled")?.toBooleanStrictOrNull() ?: false,
                playerScore = props.getProperty("playerScore")?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                charsScore = props.getProperty("charsScore")?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                bestStreak = props.getProperty("bestStreak")?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                dockXDp = props.getProperty("dockXDp")?.toFloatOrNull(),
                dockYDp = props.getProperty("dockYDp")?.toFloatOrNull(),
                countdownXDp = props.getProperty("countdownXDp")?.toFloatOrNull() ?: 28f,
                countdownYDp = props.getProperty("countdownYDp")?.toFloatOrNull() ?: 44f,
                visibleSanta = props.getProperty("visibleSanta")?.toBooleanStrictOrNull() ?: true,
                visibleSnowman = props.getProperty("visibleSnowman")?.toBooleanStrictOrNull() ?: true,
                visibleTree = props.getProperty("visibleTree")?.toBooleanStrictOrNull() ?: true,
                visibleReindeer = props.getProperty("visibleReindeer")?.toBooleanStrictOrNull() ?: true
            )
        }.getOrDefault(OverlaySettings())
    }

    fun save(settings: OverlaySettings) {
        runCatching {
            val props = Properties().apply {
                setProperty("scaleMultiplier", settings.scaleMultiplier.toString())
                setProperty("showSnow", settings.showSnow.toString())
                setProperty("weatherMode", settings.weatherMode.name)
                setProperty("showGarland", settings.showGarland.toString())
                setProperty("showIcicles", settings.showIcicles.toString())
                setProperty("showCountdown", settings.showCountdown.toString())
                setProperty("soundEnabled", settings.soundEnabled.toString())
                setProperty("nightModeEnabled", settings.nightModeEnabled.toString())
                setProperty("walkOnWindows", settings.walkOnWindows.toString())
                setProperty("autoScenesEnabled", settings.autoScenesEnabled.toString())
                setProperty("playerScore", settings.playerScore.toString())
                setProperty("charsScore", settings.charsScore.toString())
                setProperty("bestStreak", settings.bestStreak.toString())
                settings.dockXDp?.let { setProperty("dockXDp", it.toString()) }
                settings.dockYDp?.let { setProperty("dockYDp", it.toString()) }
                setProperty("countdownXDp", settings.countdownXDp.toString())
                setProperty("countdownYDp", settings.countdownYDp.toString())
                setProperty("visibleSanta", settings.visibleSanta.toString())
                setProperty("visibleSnowman", settings.visibleSnowman.toString())
                setProperty("visibleTree", settings.visibleTree.toString())
                setProperty("visibleReindeer", settings.visibleReindeer.toString())
            }
            settingsFile.outputStream().use { props.store(it, "Christmas Magic Desktop settings") }
        }
    }
}
