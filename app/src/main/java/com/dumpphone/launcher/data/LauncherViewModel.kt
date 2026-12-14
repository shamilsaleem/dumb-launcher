package com.dumpphone.launcher.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val store = application.launcherDataStore
    private val repository = AppRepository(application)

    val state: StateFlow<LauncherState> = store.data
        .map { it.sanitized() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherState())

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _alwaysUnlocked = MutableStateFlow<Set<String>>(setOf(SETTINGS_PACKAGE))
    val alwaysUnlocked: StateFlow<Set<String>> = _alwaysUnlocked.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    init {
        refreshApps()
    }

    fun refreshApps() {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { repository.loadLaunchableApps() }
            val unlocked = withContext(Dispatchers.IO) { repository.alwaysUnlockedPackages() }

            _alwaysUnlocked.value = unlocked + SETTINGS_PACKAGE

            val entries = loaded.sortedWith(
                compareBy(
                    { it.label.lowercase(Locale.ROOT) },
                    { it.userSerial ?: Long.MIN_VALUE },
                    { it.packageName }
                )
            )
            _apps.value = entries

            if (loaded.isNotEmpty()) {
                store.updateData { current ->
                    val kept = current.essentials.slots.filter { slot ->
                        slot.packageName == SETTINGS_PACKAGE ||
                            loaded.any { slot.matches(it) }
                    }
                    var next = current.copy(essentials = EssentialsState(kept))
                    if (!current.essentialsInitialized) {
                        val slots = if (next.essentials.slots.isNotEmpty()) {
                            next.essentials.slots
                        } else {
                            repository.defaultEssentialEntries(loaded).mapIndexed { index, entry ->
                                EssentialSlot(index, entry.packageName, entry.userSerial)
                            }
                        }
                        next = next.copy(
                            essentials = EssentialsState(slots),
                            essentialsInitialized = true
                        )
                    }
                    if (next == current) current else next
                }
            }
        }
    }

    fun setClock24h(value: Boolean) = updateSettings { it.copy(clock24h = value) }

    fun setShowPinDigits(value: Boolean) = updateSettings { it.copy(showPinDigits = value) }

    fun setUnlockWindow(minutes: Int) =
        updateSettings { it.copy(unlockWindowMinutes = minutes) }

    fun setCompactFromBottom(value: Boolean) =
        updateSettings { it.copy(compactFromBottom = value) }

    fun setPadBeep(value: Boolean) = updateSettings { it.copy(padBeep = value) }

    fun setAllAppsSearch(value: Boolean) =
        updateSettings { it.copy(allAppsSearch = value) }

    fun setColors(bg: String, ink: String) {
        val normalizedBg = normalizeHex(bg) ?: return
        val normalizedInk = normalizeHex(ink) ?: return
        updateSettings {
            it.copy(colors = ColorSettings(normalizedBg, normalizedInk))
        }
    }

    fun resetColors() {
        updateSettings { it.copy(colors = ColorSettings()) }
    }

    fun addEssential(entry: AppEntry) {
        if (entry.isSettings || entry.packageName.isBlank()) return
        viewModelScope.launch {
            val current = state.value.essentials.slots
            if (current.any { it.matches(entry) }) return@launch

            val used = current.map { it.slot }.toSet()
            val free = (0..7).firstOrNull { it !in used }
            if (free == null) {
                _events.tryEmit("ESSENTIALS FULL")
                return@launch
            }

            store.updateData { currentState ->
                val slots = currentState.essentials.slots
                if (slots.any { it.matches(entry) } || slots.any { it.slot == free }) {
                    currentState
                } else {
                    currentState.copy(
                        essentials = EssentialsState(
                            (slots + EssentialSlot(free, entry.packageName, entry.userSerial))
                                .sortedBy { it.slot }
                        )
                    )
                }
            }
        }
    }

    fun removeEssential(entry: AppEntry) {
        viewModelScope.launch {
            store.updateData { current ->
                val filtered = current.essentials.slots
                    .filterNot { it.matches(entry) }
                val result = if (current.settings.compactFromBottom) {
                    filtered.sortedBy { it.slot }
                        .mapIndexed { index, slot -> slot.copy(slot = index) }
                } else {
                    filtered
                }
                current.copy(essentials = EssentialsState(result))
            }
        }
    }

    fun moveEssential(fromSlot: Int, toSlot: Int) {
        if (fromSlot == toSlot || fromSlot !in 0..7 || toSlot !in 0..7) return
        viewModelScope.launch {
            store.updateData { current ->
                val slots = current.essentials.slots.toMutableList()
                val fromIndex = slots.indexOfFirst { it.slot == fromSlot }
                if (fromIndex < 0) return@updateData current
                val toIndex = slots.indexOfFirst { it.slot == toSlot }
                if (toIndex >= 0) {
                    val fromItem = slots[fromIndex]
                    val toItem = slots[toIndex]
                    slots[fromIndex] = fromItem.copy(slot = toSlot)
                    slots[toIndex] = toItem.copy(slot = fromSlot)
                } else {
                    slots[fromIndex] = slots[fromIndex].copy(slot = toSlot)
                }
                current.copy(essentials = EssentialsState(slots.sortedBy { it.slot }))
            }
        }
    }

    fun selectProvider(kind: ProviderKind, id: String) {
        updateSettings { settings ->
            when (kind) {
                ProviderKind.SEARCH ->
                    if (settings.searchProviders.any { it.id == id }) {
                        settings.copy(searchProviderId = id)
                    } else {
                        settings
                    }
                ProviderKind.AI ->
                    if (settings.aiProviders.any { it.id == id }) {
                        settings.copy(aiProviderId = id)
                    } else {
                        settings
                    }
            }
        }
    }

    fun saveProvider(kind: ProviderKind, provider: Provider, editingId: String?) {
        updateSettings { settings ->
            val list = when (kind) {
                ProviderKind.SEARCH -> settings.searchProviders
                ProviderKind.AI -> settings.aiProviders
            }
            val updated = if (editingId == null) {
                list + provider
            } else {
                list.map { if (it.id == editingId) provider else it }
            }
            when (kind) {
                ProviderKind.SEARCH -> settings.copy(searchProviders = updated)
                ProviderKind.AI -> settings.copy(aiProviders = updated)
            }
        }
    }

    fun deleteProvider(kind: ProviderKind, id: String) {
        viewModelScope.launch {
            var refused = false
            store.updateData { current ->
                val settings = current.settings
                val list = when (kind) {
                    ProviderKind.SEARCH -> settings.searchProviders
                    ProviderKind.AI -> settings.aiProviders
                }
                if (list.size <= 1) {
                    refused = true
                    return@updateData current
                }
                val remaining = list.filterNot { it.id == id }
                val nextSettings = when (kind) {
                    ProviderKind.SEARCH -> settings.copy(
                        searchProviders = remaining,
                        searchProviderId = if (settings.searchProviderId == id) {
                            remaining.first().id
                        } else {
                            settings.searchProviderId
                        }
                    )
                    ProviderKind.AI -> settings.copy(
                        aiProviders = remaining,
                        aiProviderId = if (settings.aiProviderId == id) {
                            remaining.first().id
                        } else {
                            settings.aiProviderId
                        }
                    )
                }
                current.copy(settings = nextSettings)
            }
            if (refused) _events.tryEmit("CAN'T DELETE LAST PROVIDER")
        }
    }

    fun launchApp(entry: AppEntry): Boolean {
        if (entry.isSettings) return true
        val launched = repository.launch(entry)
        if (!launched) _events.tryEmit("CAN'T OPEN APP")
        return launched
    }

    fun openUrl(url: String) {
        if (!repository.openUrl(url)) _events.tryEmit("CAN'T OPEN LINK")
    }

    fun openAppInfo(entry: AppEntry) = repository.openAppInfo(entry)

    fun requestUsageAccess() = repository.requestUsageAccess()

    fun postMessage(message: String) {
        _events.tryEmit(message)
    }

    private fun updateSettings(transform: (SettingsState) -> SettingsState) {
        viewModelScope.launch {
            store.updateData { current ->
                current.copy(settings = transform(current.settings)).sanitized()
            }
        }
    }
}
