package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLanguage
import com.example.core.AppPreferences
import com.example.core.ThemeMode
import com.example.core.stringsFor
import com.example.ui.RxAutoApp
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.RxAutoTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RxAutoRoot()
        }
    }
}

@Composable
private fun RxAutoRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { AppPreferences(context.applicationContext) }
    val language by prefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.AZ)
    val themeMode by prefs.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.DARK)
    val strings = remember(language) { stringsFor(language) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    RxAutoTheme(themeMode = themeMode) {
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
