package com.dumpphone.launcher.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val SETTINGS_PACKAGE = "com.dumpphone.launcher.SETTINGS"

const val DEFAULT_BG = "#aab894"
const val DEFAULT_INK = "#1e2a1a"

@Serializable
data class EssentialSlot(
    val slot: Int,
    @SerialName("package") val packageName: String,
    @SerialName("user") val userSerial: Long? = null
)

@Serializable
data class EssentialsState(
    val slots: List<EssentialSlot> = emptyList()
)

@Serializable
data class ColorSettings(
    val bg: String = DEFAULT_BG,
    val ink: String = DEFAULT_INK
)

@Serializable
data class Provider(
    val id: String,
    val name: String,
    val endpoint: String
)

@Serializable
data class SettingsState(
    val clock24h: Boolean = true,
    val colors: ColorSettings = ColorSettings(),
    val searchProviders: List<Provider> = DefaultProviders.search,
    val searchProviderId: String = "google",
    val aiProviders: List<Provider> = DefaultProviders.ai,
    val aiProviderId: String = "claude",
    val showPinDigits: Boolean = false,
    val unlockWindowMinutes: Int = 0,
    val compactFromBottom: Boolean = false,
    val padBeep: Boolean = false,
    val allAppsSearch: Boolean = true
)

@Serializable
data class LauncherState(
    val version: Int = 1,
    val essentials: EssentialsState = EssentialsState(),
    val settings: SettingsState = SettingsState(),
    val essentialsInitialized: Boolean = false
)

object DefaultProviders {
    val search = listOf(
        Provider("google", "GOOGLE", "https://www.google.com/search?q=%s"),
        Provider("ddg", "DUCKDUCKGO", "https://duckduckgo.com/?q=%s")
    )

    val ai = listOf(
        Provider("claude", "CLAUDE", "https://claude.ai/new?q=%s"),
        Provider("chatgpt", "CHATGPT", "https://chatgpt.com/?q=%s")
    )
}

enum class ProviderKind { SEARCH, AI }

data class AppEntry(
    val packageName: String,
    val activityName: String?,
    val label: String,
    val isSettings: Boolean = false,
    val userSerial: Long? = null,
    val isWorkProfile: Boolean = false
) {
    val key: String get() = "$packageName@${userSerial ?: "current"}"

    companion object {
        val LauncherSettings = AppEntry(
            packageName = SETTINGS_PACKAGE,
            activityName = null,
            label = "LAUNCHER SETTINGS",
            isSettings = true
        )
    }
}

fun EssentialSlot.matches(entry: AppEntry): Boolean =
    packageName == entry.packageName &&
        (userSerial == entry.userSerial || (userSerial == null && !entry.isWorkProfile))

fun EssentialSlot.key(): String = "$packageName@${userSerial ?: "current"}"

fun AppEntry.isEssentialIn(slots: List<EssentialSlot>): Boolean = slots.any { it.matches(this) }

fun LauncherState.sanitized(): LauncherState {
    val settings = settings

    val parsedBg = parseHexToArgb(settings.colors.bg)
    val parsedInk = parseHexToArgb(settings.colors.ink)
    val colors = if (
        parsedBg == null || parsedInk == null ||
        contrastRatio(parsedBg, parsedInk) < 3.0
    ) {
        ColorSettings()
    } else {
        ColorSettings(argbToHex(parsedBg), argbToHex(parsedInk))
    }

    val searchProviders = settings.searchProviders
        .filter { it.id.isNotBlank() && it.name.isNotBlank() && it.endpoint.isNotBlank() }
        .distinctBy { it.id }
        .ifEmpty { DefaultProviders.search }

    val aiProviders = settings.aiProviders
        .filter { it.id.isNotBlank() && it.name.isNotBlank() && it.endpoint.isNotBlank() }
        .distinctBy { it.id }
        .ifEmpty { DefaultProviders.ai }

    val searchProviderId = if (searchProviders.any { it.id == settings.searchProviderId }) {
        settings.searchProviderId
    } else {
        searchProviders.first().id
    }

    val aiProviderId = if (aiProviders.any { it.id == settings.aiProviderId }) {
        settings.aiProviderId
    } else {
        aiProviders.first().id
    }

    val unlockWindow = if (settings.unlockWindowMinutes in listOf(0, 1, 5, 15)) {
        settings.unlockWindowMinutes
    } else {
        0
    }

    val slots = essentials.slots
        .filter { it.slot in 0..7 && it.packageName.isNotBlank() }
        .distinctBy { it.slot }
        .distinctBy { it.key() }
        .sortedBy { it.slot }

    return copy(
        version = 1,
        essentials = EssentialsState(slots),
        settings = settings.copy(
            colors = colors,
            searchProviders = searchProviders,
            searchProviderId = searchProviderId,
            aiProviders = aiProviders,
            aiProviderId = aiProviderId,
            unlockWindowMinutes = unlockWindow
        )
    )
}
