package com.app.notesapp.feature.settings

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.notesapp.core.designsystem.component.NotesSectionHeader
import com.app.notesapp.core.designsystem.theme.NotesTheme
import com.app.notesapp.core.model.ThemeMode
import com.app.notesapp.core.model.User

@Composable
internal fun SettingsScreenRoute(
    appInfo: AppInfo,
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(context.getString(it)) }
    }

    SettingsScreen(
        state = state,
        appInfo = appInfo,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onThemeChange = viewModel::onThemeChange,
        onAppLockChange = viewModel::onAppLockChange,
        onSyncNow = viewModel::onSyncNow,
        onLogoutClick = viewModel::onLogoutClick,
        onLogoutConfirm = viewModel::onLogoutConfirm,
        onLogoutDismiss = viewModel::onLogoutDismiss,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(
    state: SettingsUiState,
    appInfo: AppInfo,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onAppLockChange: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onLogoutClick: () -> Unit,
    onLogoutConfirm: () -> Unit,
    onLogoutDismiss: () -> Unit,
) {
    val transparentItem = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.settings_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            state.user?.let { user ->
                NotesSectionHeader(stringResource(R.string.settings_section_account))
                ListItem(
                    headlineContent = { Text(user.name) },
                    supportingContent = { Text(user.email) },
                    leadingContent = { Avatar(user) },
                    colors = transparentItem,
                )
            }

            NotesSectionHeader(stringResource(R.string.settings_section_appearance))
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_theme)) },
                leadingContent = { Icon(Icons.Outlined.Palette, null) },
                colors = transparentItem,
            )
            ThemeSelector(selected = state.preferences.themeMode, onSelect = onThemeChange)

            NotesSectionHeader(stringResource(R.string.settings_section_security))
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_app_lock)) },
                supportingContent = { Text(stringResource(R.string.settings_app_lock_summary)) },
                leadingContent = { Icon(Icons.Outlined.Fingerprint, null) },
                trailingContent = {
                    Switch(checked = state.preferences.appLockEnabled, onCheckedChange = onAppLockChange)
                },
                colors = transparentItem,
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_encryption)) },
                supportingContent = { Text(stringResource(R.string.settings_encryption_summary)) },
                leadingContent = { Icon(Icons.Outlined.Lock, null) },
                colors = transparentItem,
            )

            NotesSectionHeader(stringResource(R.string.settings_section_sync))
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_sync_now)) },
                supportingContent = {
                    val last = state.preferences.lastSyncedAt
                    Text(
                        if (last == null) {
                            stringResource(R.string.settings_never_synced)
                        } else {
                            stringResource(
                                R.string.settings_last_synced,
                                DateUtils.getRelativeTimeSpanString(last.toEpochMilliseconds()).toString(),
                            )
                        },
                    )
                },
                leadingContent = { Icon(Icons.Outlined.Sync, null) },
                trailingContent = {
                    if (state.isSyncing) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                },
                colors = transparentItem,
                modifier = Modifier.clickableIf(!state.isSyncing, onSyncNow),
            )

            NotesSectionHeader(stringResource(R.string.settings_section_about))
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_version)) },
                supportingContent = { Text(appInfo.versionName) },
                leadingContent = { Icon(Icons.Outlined.Info, null) },
                colors = transparentItem,
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_environment)) },
                supportingContent = { Text(appInfo.environment) },
                leadingContent = { Icon(Icons.Outlined.Dns, null) },
                colors = transparentItem,
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            ListItem(
                headlineContent = {
                    Text(stringResource(R.string.settings_logout), color = MaterialTheme.colorScheme.error)
                },
                leadingContent = {
                    Icon(Icons.AutoMirrored.Outlined.Logout, null, tint = MaterialTheme.colorScheme.error)
                },
                colors = transparentItem,
                modifier = Modifier.clickableIf(!state.isSyncing) { onLogoutClick() },
            )
        }
    }

    if (state.showLogoutConfirm) {
        val unsynced = state.pendingSyncCount
        AlertDialog(
            onDismissRequest = onLogoutDismiss,
            title = { Text(stringResource(R.string.settings_logout_title)) },
            text = {
                Text(
                    if (unsynced > 0) {
                        pluralStringResource(R.plurals.settings_logout_unsynced_message, unsynced, unsynced)
                    } else {
                        stringResource(R.string.settings_logout_message)
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = onLogoutConfirm) {
                    Text(
                        stringResource(
                            if (unsynced > 0) R.string.settings_logout_anyway else R.string.settings_logout,
                        ),
                        color = if (unsynced > 0) MaterialTheme.colorScheme.error else Color.Unspecified,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onLogoutDismiss) { Text(stringResource(R.string.settings_cancel)) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeSelector(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val labels = mapOf(
        ThemeMode.System to R.string.settings_theme_system,
        ThemeMode.Light to R.string.settings_theme_light,
        ThemeMode.Dark to R.string.settings_theme_dark,
    )
    SingleChoiceSegmentedButtonRow(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        ThemeMode.entries.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
            ) { Text(stringResource(labels.getValue(mode))) }
        }
    }
}

@Composable
private fun Avatar(user: User) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(40.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(
                text = user.name.split(' ').mapNotNull { it.firstOrNull() }.take(2).joinToString(""),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

private fun Modifier.clickableIf(enabled: Boolean, onClick: () -> Unit): Modifier =
    clickable(enabled = enabled, onClick = onClick)

@Preview
@Composable
private fun SettingsScreenPreview() {
    NotesTheme {
        SettingsScreen(
            state = SettingsUiState(user = User("1", "Demo User", "demo@notesapp.dev")),
            appInfo = AppInfo("2.0.0-mock", "Mock backend"),
            snackbarHostState = SnackbarHostState(),
            onBack = {}, onThemeChange = {}, onAppLockChange = {}, onSyncNow = {}, onLogoutClick = {}, onLogoutConfirm = {}, onLogoutDismiss = {},
        )
    }
}
