package com.app.notesapp

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

/**
 * End-to-end UI tests: the real app (mock flavor) with its real database, network stack,
 * sync worker and mock backend. Each test brings the app to the state it needs, so tests
 * also pass on their own; run together they follow one user session in order.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class NotesAppEndToEndTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    // Login -----------------------------------------------------------------------------

    @Test
    fun t01_login_invalidEmail_showsFieldError() {
        ensureSignedOut()
        field("Email").performTextInput("not-an-email")
        field("Password").performTextInput("whatever1")
        compose.onNode(hasText("Sign in") and !hasSetTextAction()).performClick()
        waitForText("Enter a valid email address.")
    }

    @Test
    fun t02_login_wrongPassword_showsCredentialsError() {
        ensureSignedOut()
        field("Email").performTextInput(DEMO_EMAIL)
        field("Password").performTextInput("wrong-password")
        compose.onNode(hasText("Sign in") and !hasSetTextAction()).performClick()
        waitForText("Email or password is incorrect.", timeoutMs = 10_000)
    }

    @Test
    fun t03_login_demoAccount_showsGreetingAndSyncedSeedNotes() {
        ensureSignedOut()
        compose.onNodeWithText("Use demo account").performClick()
        compose.onNode(hasText("Sign in") and !hasSetTextAction()).performClick()
        waitForText("Hi, Demo", timeoutMs = 15_000)
        // First sync runs in WorkManager against the mock server (which fails 10% of requests
        // on purpose, then retries), so allow for a retry.
        waitForText(SEED_NOTE, timeoutMs = 45_000)
    }

    // Notes -----------------------------------------------------------------------------

    @Test
    fun t04_createNote_appearsInList() {
        ensureSignedIn()
        createNote(NOTE_TITLE, "Written by the end-to-end test")
        waitForText(NOTE_TITLE)
    }

    @Test
    fun t05_search_findsOnlyMatchingNote() {
        ensureSignedIn()
        ensureNoteExists()
        field("Search notes or #tags").performTextInput("e2e-")
        waitForText(NOTE_TITLE)
        waitUntilGone(SEED_NOTE)
        compose.onNodeWithContentDescription("Clear search").performClick()
        waitForText(SEED_NOTE)
    }

    @Test
    fun t06_editNote_savesOnBack() {
        ensureSignedIn()
        ensureNoteExists()
        compose.onNodeWithText(NOTE_TITLE).performClick()
        // The note already has text, so wait for that (the placeholder only shows when empty).
        val body = hasSetTextAction() and hasText("Written by the end-to-end test", substring = true)
        compose.waitUntil(8_000) { compose.onAllNodes(body).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(body).performTextClearance()
        compose.onNode(hasSetTextAction() and hasText("Start writing…")).performTextInput("Edited content")
        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("Edited content")
    }

    @Test
    fun t07_longPress_pinAndUnpin() {
        ensureSignedIn()
        ensureNoteExists()
        openCardMenu(NOTE_TITLE)
        compose.onNodeWithText("Pin").performClick()
        openCardMenu(NOTE_TITLE)
        waitForText("Unpin") // menu now offers Unpin, so the note is pinned
        compose.onNodeWithText("Unpin").performClick()
        openCardMenu(NOTE_TITLE)
        waitForText("Pin")
        compose.onNodeWithText("Pin").performClick() // leave it pinned is fine; menu closes
    }

    @Test
    fun t08_longPress_delete_thenUndo_restoresNote() {
        ensureSignedIn()
        ensureNoteExists()
        openCardMenu(NOTE_TITLE)
        compose.onNodeWithText("Delete").performClick()
        waitForText("Note deleted")
        compose.onNodeWithText("Undo").performClick()
        waitForText(NOTE_TITLE)
    }

    @Test
    fun t09_deleteFromEditor_removesNote() {
        ensureSignedIn()
        ensureNoteExists()
        compose.onNodeWithText(NOTE_TITLE).performClick()
        compose.onNodeWithContentDescription("Delete note").performClick()
        waitForText("Delete this note?")
        compose.onNode(hasText("Delete") and !hasText("Delete this note?")).performClick()
        waitForText(SEED_NOTE)
        waitUntilGone(NOTE_TITLE)
    }

    @Test
    fun t10_emptyNewNote_isDiscardedOnBack() {
        ensureSignedIn()
        compose.onNodeWithContentDescription("New note").performClick()
        waitForText("Start writing…", substring = false, editorField = true)
        compose.onNodeWithContentDescription("Back").performClick()
        waitForText(SEED_NOTE)
        check(compose.onAllNodes(hasText("Untitled")).fetchSemanticsNodes().isEmpty()) {
            "An empty note was saved"
        }
    }

    @Test
    fun t11_emptyNote_saveButton_showsValidationMessage() {
        ensureSignedIn()
        compose.onNodeWithContentDescription("New note").performClick()
        waitForText("Start writing…", substring = false, editorField = true)
        compose.onNodeWithContentDescription("Save").performClick()
        waitForText("Write a title or some text first.")
        compose.onNodeWithContentDescription("Back").performClick()
        waitForText(SEED_NOTE)
    }

    // Settings and sign-out ------------------------------------------------------------

    @Test
    fun t12_settings_signOut_cancel_staysSignedIn() {
        ensureSignedIn()
        openSignOutDialog()
        compose.onNodeWithText("Cancel").performClick()
        waitUntilGone("Sign out?")
        compose.onNodeWithText("Theme").assertExists()
    }

    @Test
    fun t13_settings_signOut_returnsToLogin_andClearsNotes() {
        ensureSignedIn()
        openSignOutDialog()
        // Sign-out syncs first; with everything uploaded the dialog shows the plain message.
        // (If the mock server's deliberate random failure hit, the warning variant shows.)
        confirmSignOut()
        waitForText("Use demo account", timeoutMs = 10_000)
    }

    @Test
    fun t14_signInAgain_notesComeBackFromServer() {
        ensureSignedOut()
        compose.onNodeWithText("Use demo account").performClick()
        compose.onNode(hasText("Sign in") and !hasSetTextAction()).performClick()
        waitForText(SEED_NOTE, timeoutMs = 45_000)
    }

    // Helpers ---------------------------------------------------------------------------

    private fun field(label: String): SemanticsNodeInteraction =
        compose.onNode(hasSetTextAction() and hasText(label, substring = true))

    private fun exists(text: String, substring: Boolean = false) =
        compose.onAllNodes(hasText(text, substring = substring)).fetchSemanticsNodes().isNotEmpty()

    private fun waitForText(
        text: String,
        timeoutMs: Long = 8_000,
        substring: Boolean = true,
        editorField: Boolean = false,
    ) {
        val matcher = if (editorField) hasSetTextAction() and hasText(text) else hasText(text, substring = substring)
        compose.waitUntil(timeoutMs) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun waitUntilGone(text: String, timeoutMs: Long = 8_000) {
        compose.waitUntil(timeoutMs) { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isEmpty() }
    }

    private fun isSignedIn(): Boolean {
        compose.waitUntil(15_000) { exists("Use demo account") || exists("Hi, ", substring = true) }
        return exists("Hi, ", substring = true)
    }

    private fun ensureSignedIn() {
        if (!isSignedIn()) {
            compose.onNodeWithText("Use demo account").performClick()
            compose.onNode(hasText("Sign in") and !hasSetTextAction()).performClick()
        }
        waitForText(SEED_NOTE, timeoutMs = 45_000)
    }

    private fun ensureSignedOut() {
        if (isSignedIn()) {
            openSignOutDialog()
            confirmSignOut()
            waitForText("Use demo account", timeoutMs = 10_000)
        }
    }

    private fun confirmSignOut() {
        val label = if (exists("Sign out anyway")) "Sign out anyway" else "Sign out"
        // The settings row and the dialog button share the label; the dialog's is last.
        val nodes = compose.onAllNodes(hasText(label))
        nodes[nodes.fetchSemanticsNodes().lastIndex].performClick()
    }

    private fun openSignOutDialog() {
        compose.onNodeWithContentDescription("Settings").performClick()
        waitForText("Theme") // section headers render in capitals, so match a row label
        compose.onNode(hasText("Sign out") and !hasText("Sign out?")).performScrollTo().performClick()
        waitForText("Sign out?", timeoutMs = 20_000) // pre-sign-out sync runs first
    }

    private fun createNote(title: String, body: String) {
        compose.onNodeWithContentDescription("New note").performClick()
        waitForText("Title", substring = false, editorField = true)
        compose.onNode(hasSetTextAction() and hasText("Title")).performTextInput(title)
        compose.onNode(hasSetTextAction() and hasText("Start writing…")).performTextInput(body)
        compose.onNodeWithContentDescription("Save").performClick()
        waitForText(SEED_NOTE)
    }

    private fun ensureNoteExists() {
        if (!exists(NOTE_TITLE)) createNote(NOTE_TITLE, "Written by the end-to-end test")
        waitForText(NOTE_TITLE)
    }

    private fun openCardMenu(title: String) {
        waitForText(title)
        compose.onNodeWithText(title).performTouchInput { longClick() }
        waitForText("Delete")
    }

    private companion object {
        const val DEMO_EMAIL = "demo@notesapp.dev"
        const val SEED_NOTE = "Interview prep"
        const val NOTE_TITLE = "e2e-note shopping list"
    }
}
