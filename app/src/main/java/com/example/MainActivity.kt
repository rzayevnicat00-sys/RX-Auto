package com.example

import android.animation.ObjectAnimator
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.animation.doOnEnd
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLanguage
import com.example.core.AppPreferences
import com.example.core.ThemeMode
import com.example.core.configureAppCheck
import com.example.core.stringsFor
import com.example.ui.RxAutoApp
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.PremiumSplashScreen
import com.example.ui.theme.RxAutoTheme
import com.example.ui.theme.SplashPremiumWhite
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                val fadeOut = ObjectAnimator.ofFloat(splashScreenView, View.ALPHA, 1f, 0f).apply {
                    duration = 200L
                    interpolator = DecelerateInterpolator()
                    doOnEnd { splashScreenView.remove() }
                }
                fadeOut.start()
            }
        }
        setContent {
            RxAutoRoot()
        }
    }
}

@Composable
private fun RxAutoRoot() {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { AppPreferences(context.applicationContext) }
    val language by prefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.AZ)
    val themeMode by prefs.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.DARK)
    val strings = remember(language) { stringsFor(language) }

    var showSplash by rememberSaveable { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val isAppDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    SideEffect {
        val window = (view.context as? ComponentActivity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        // Splash is always Premium White -> dark system icons. Main app follows its active theme.
        val useLightSystemBars = showSplash || !isAppDark
        controller.isAppearanceLightStatusBars = useLightSystemBars
        controller.isAppearanceLightNavigationBars = useLightSystemBars
    }

    RxAutoTheme(themeMode = themeMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (showSplash) SplashPremiumWhite else MaterialTheme.colorScheme.background)
        ) {
            Crossfade(
                targetState = showSplash,
                animationSpec = tween(durationMillis = 380),
                label = "rx_auto_splash_crossfade"
            ) { splashing ->
                if (splashing) {
                    PremiumSplashScreen(
                        onFinished = { showSplash = false }
                    )
                } else {
                    val user = currentUser
                    if (user == null) {
                        AuthScreen(
                            language = language,
                            strings = strings,
                            onLanguageSelected = { lang -> scope.launch { prefs.setLanguage(lang) } },
                            onSavePendingRegistration = { fullName, phone, terms ->
                                scope.launch { prefs.savePendingRegistration(fullName, phone, terms) }
                            },
                            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                        )
                    } else {
                        key(user.uid) {
                            RxAutoApp(
                                currentUserId = user.uid,
                                language = language,
                                themeMode = themeMode,
                                strings = strings,
                                onLanguageSelected = { lang -> scope.launch { prefs.setLanguage(lang) } },
                                onThemeSelected = { mode -> scope.launch { prefs.setThemeMode(mode) } }
                            )
                        }
                    }
                }
            }
        }
    }
}
