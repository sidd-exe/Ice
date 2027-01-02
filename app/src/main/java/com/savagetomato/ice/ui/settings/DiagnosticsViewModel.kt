package com.savagetomato.ice.ui.settings

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.savagetomato.ice.data.local.SettingsDataStore
import com.savagetomato.ice.diagnostics.CrashReport
import com.savagetomato.ice.diagnostics.CrashReports
import com.savagetomato.ice.domain.model.UpdatePreferences
import com.savagetomato.ice.domain.util.runSuspendCatching
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal val LocalUpdates = staticCompositionLocalOf<AppUpdatesViewModel> { error("Missing update host") }
internal const val OPEN_UPDATE = "com.savagetomato.ice.OPEN_UPDATE"

internal abstract class DiagnosticsViewModel(
    protected val context: Application,
    private val store: SettingsDataStore
) : ViewModel() {
    var preferences by mutableStateOf(UpdatePreferences())
        protected set
    var error by mutableStateOf<String?>(null)
        protected set
    var prompt by mutableStateOf(false)

    protected fun observePreferences(onChange: (UpdatePreferences, Boolean) -> Unit) {
        viewModelScope.launch {
            reports = CrashReports.load(context)
            report = reports.firstOrNull { it.fresh }
            var first = true
            store.settingsFlow.map { it.updates }.distinctUntilChanged().collect { next ->
                onChange(next, first)
                first = false
            }
        }
    }

    var reports by mutableStateOf(emptyList<CrashReport>())
        private set
    var report by mutableStateOf<CrashReport?>(null)

    fun change(transform: (UpdatePreferences) -> UpdatePreferences) {
        viewModelScope.launch {
            runSuspendCatching { store.changeUpdates(transform) }.onFailure { error = "Couldn’t save preferences." }
        }
    }

    fun clearReports() {
        viewModelScope.launch {
            report = null
            reports = CrashReports.load(context, clear = true)
        }
    }

    fun deleteReport(item: CrashReport) {
        viewModelScope.launch {
            if (CrashReports.delete(context, item)) {
                reports = reports.filterNot { it.time == item.time }
                report = null
            }
        }
    }
}
