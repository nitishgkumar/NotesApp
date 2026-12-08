package com.app.notesapp

import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.app.notesapp.core.designsystem.theme.NotesTheme
import com.app.notesapp.core.model.ThemeMode
import com.app.notesapp.core.security.BiometricAuthenticator
import com.app.notesapp.feature.settings.AppInfo
import com.app.notesapp.lock.LockScreen
import com.app.notesapp.navigation.NotesNavHost
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Single-activity app: every screen is a Compose destination in [NotesNavHost].
 * FragmentActivity (not ComponentActivity) because BiometricPrompt needs it.
 */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject lateinit var biometricAuthenticator: BiometricAuthenticator

    private val viewModel: MainViewModel by viewModels()

    // Re-lock whenever the whole app goes to the background (not on rotation).
    private val backgroundObserver = object : DefaultLifecycleObserver {
        override fun onStop(owner: LifecycleOwner) = viewModel.lock()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Keep the splash until we know whether the user is signed in, so there is no
        // flash of the login screen for a signed-in user.
        installSplashScreen().setKeepOnScreenCondition { viewModel.uiState.value is MainUiState.Loading }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        ProcessLifecycleOwner.get().lifecycle.addObserver(backgroundObserver)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
            val ready = state as? MainUiState.Ready ?: return@setContent

            val darkTheme = when (ready.preferences.themeMode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }

            // System bar icons must follow the *app* theme (the user may force Dark/Light).
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { darkTheme },
                )
                onDispose {}
            }

            NotesTheme(darkTheme = darkTheme) {
                val appInfo = AppInfo(
                    versionName = BuildConfig.VERSION_NAME,
                    environment = stringResource(
                        if (BuildConfig.USE_MOCK_BACKEND) R.string.environment_mock else R.string.environment_prod,
                    ),
                )
                Box {
                    NotesNavHost(isLoggedIn = ready.user != null, appInfo = appInfo)
                    if (isLocked && ready.preferences.appLockEnabled && ready.user != null) {
                        LockScreen(onUnlockRequest = ::authenticate)
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        ProcessLifecycleOwner.get().lifecycle.removeObserver(backgroundObserver)
        super.onDestroy()
    }

    private fun authenticate() {
        lifecycleScope.launch {
            val result = biometricAuthenticator.authenticate(
                activity = this@MainActivity,
                title = getString(R.string.lock_prompt_title),
                subtitle = getString(R.string.lock_prompt_subtitle),
            )
            when (result) {
                BiometricAuthenticator.Result.Success -> viewModel.unlock()
                BiometricAuthenticator.Result.Unavailable -> {
                    // No screen lock on the device: locking would trap the user out.
                    Toast.makeText(this@MainActivity, R.string.lock_unavailable, Toast.LENGTH_LONG).show()
                    viewModel.unlock()
                }
                BiometricAuthenticator.Result.Cancelled, BiometricAuthenticator.Result.Failed -> Unit
            }
        }
    }

    private companion object {
        // Same scrims androidx uses by default for 3-button navigation.
        val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
