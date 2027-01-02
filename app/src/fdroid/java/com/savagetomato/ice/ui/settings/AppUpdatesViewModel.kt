package com.savagetomato.ice.ui.settings

import android.app.Application
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import com.savagetomato.ice.data.local.SettingsDataStore
import com.savagetomato.ice.domain.model.LinkOpenMode
import com.savagetomato.ice.ui.components.IceModalBottomSheet
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
internal class AppUpdatesViewModel @Inject constructor(
    context: Application,
    store: SettingsDataStore
) : DiagnosticsViewModel(context, store) {
    init {
        observePreferences { next, _ -> preferences = next }
    }
}

@Composable
internal fun AppUpdatesSubScreen(onBack: () -> Unit) {
    SettingsPage("App updates", onBack) {
        Caption("F-Droid manages updates for this installation. Open F-Droid to check for a new version.")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StartupSheets(mode: LinkOpenMode) {
    val vm = LocalUpdates.current
    val report = vm.report ?: return
    IceModalBottomSheet(onDismissRequest = { vm.report = null }) {
        CrashReportSheet(report, mode)
    }
}
