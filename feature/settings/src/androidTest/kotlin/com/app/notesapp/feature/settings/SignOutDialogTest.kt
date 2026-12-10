package com.app.notesapp.feature.settings

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.app.notesapp.core.model.User
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The sign-out dialog must warn, with a count, when unsynced changes would be deleted. */
class SignOutDialogTest {

    @get:Rule
    val compose = createComposeRule()

    private var confirmed = false

    private fun show(pending: Int) = compose.setContent {
        SettingsScreen(
            state = SettingsUiState(
                user = User("u1", "Demo User", "demo@notesapp.dev"),
                pendingSyncCount = pending,
                showLogoutConfirm = true,
            ),
            appInfo = AppInfo("2.0.0", "Test"),
            snackbarHostState = SnackbarHostState(),
            onBack = {}, onThemeChange = {}, onAppLockChange = {}, onSyncNow = {},
            onLogoutClick = {}, onLogoutConfirm = { confirmed = true }, onLogoutDismiss = {},
        )
    }

    @Test
    fun unsyncedChanges_showCountedWarning_andSignOutAnywayButton() {
        show(pending = 3)
        compose.onNodeWithText("3 changes haven't synced yet", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Sign out anyway").performClick()
        assertTrue(confirmed)
    }

    @Test
    fun singleUnsyncedChange_usesSingularText() {
        show(pending = 1)
        compose.onNodeWithText("1 change hasn't synced yet", substring = true).assertIsDisplayed()
    }

    @Test
    fun everythingSynced_showsReassuringMessage() {
        show(pending = 0)
        compose.onNodeWithText("Synced notes stay safe on the server", substring = true).assertIsDisplayed()
    }
}
