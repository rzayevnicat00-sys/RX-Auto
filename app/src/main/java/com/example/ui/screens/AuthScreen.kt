package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.BuildConfig
import com.example.R
import com.example.core.AppLanguage
import com.example.core.RxStrings
import com.example.core.attemptAutoSignIn
import com.example.core.normalizePhoneToE164
import com.example.core.onGoogleSignInClicked
import com.example.core.startPhoneVerification
import com.example.core.verifySmsCodeAndSignIn
import com.example.ui.components.RxBrandLogo
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay

@Composable
fun AuthScreen(
    language: AppLanguage,
    strings: RxStrings,
    onLanguageSelected: (AppLanguage) -> Unit,
    onSavePendingRegistration: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var authMode by remember { mutableIntStateOf(0) } // 0 = Sign In, 1 = Register
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Failed attempt cooldown guard (real client-side throttling for repeated auth errors)
    var failedAttempts by remember { mutableIntStateOf(0) }
    var cooldownSeconds by remember { mutableIntStateOf(0) }

    // Registration fields (saved to Firestore users/{uid} after Google authentication)
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+994 ") }
    var termsAccepted by remember { mutableStateOf(false) }

    var expandedProviderInfo by remember { mutableStateOf<String?>(null) }

    // Real Firebase Phone Auth SMS OTP state
    var showPhoneAuthPanel by remember { mutableStateOf(false) }
    var smsPhoneInput by remember { mutableStateOf("+994 ") }
    var smsCodeInput by remember { mutableStateOf("") }
    var smsVerificationId by remember { mutableStateOf<String?>(null) }
    var smsResendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var smsBusy by remember { mutableStateOf(false) }
    var smsError by remember { mutableStateOf<String?>(null) }
    var smsInfo by remember { mutableStateOf<String?>(null) }
    var smsResendCountdown by remember { mutableIntStateOf(0) }

    LaunchedEffect(cooldownSeconds) {
        if (cooldownSeconds > 0) {
            delay(1000L)
            cooldownSeconds -= 1
        }
    }

    LaunchedEffect(smsResendCountdown) {
        if (smsResendCountdown > 0) {
            delay(1000L)
            smsResendCountdown -= 1
        }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    val isRegisterMode = authMode == 1
    val fullName = "$firstName $lastName".trim()
    val phoneValid = phone.replace(Regex("[^0-9]"), "").length >= 9
    val registerReady = !isRegisterMode || (firstName.trim().length >= 2 && termsAccepted)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.img_hero_banner),
                contentDescription = strings.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Black.copy(alpha = 0.7f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                RxBrandLogo()
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = language == lang,
                            onClick = { onLanguageSelected(lang) },
                            label = { Text(lang.code, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("auth_lang_${lang.code}")
                        )
                    }
                }
            }

            Spacer(Modifier.height(60.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.heroTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.authSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Sign In / Register Mode Switcher
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    TabRow(selectedTabIndex = authMode) {
                        Tab(
                            selected = authMode == 0,
                            onClick = { authMode = 0; errorMessage = null },
                            text = { Text("Giriş") },
                            modifier = Modifier.testTag("auth_tab_signin")
                        )
                        Tab(
                            selected = authMode == 1,
                            onClick = { authMode = 1; errorMessage = null },
                            text = { Text("Qeydiyyat") },
                            modifier = Modifier.testTag("auth_tab_register")
                        )
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isRegisterMode) {
                            Text(
                                "Yeni müştəri profili yaradın. Məlumatlar Google hesabınızla təsdiqlənib təhlükəsiz saxlanılır.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = firstName,
                                    onValueChange = { firstName = it },
                                    label = { Text("Ad *") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("reg_first_name")
                                )
                                OutlinedTextField(
                                    value = lastName,
                                    onValueChange = { lastName = it },
                                    label = { Text("Soyad") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("reg_last_name")
                                )
                            }
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Telefon nömrəsi") },
                                supportingText = if (phone.isNotBlank() && !phoneValid) {
                                    { Text("Məs: +994 50 123 45 67") }
                                } else null,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("reg_phone")
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = termsAccepted,
                                    onCheckedChange = { termsAccepted = it },
                                    modifier = Modifier.testTag("reg_terms_checkbox")
                                )
                                Text(
                                    text = "İstifadə şərtləri və məxfilik siyasəti ilə razıyam *",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusPill("AKTİV", StatusEmerald.copy(alpha = 0.16f), StatusEmerald)
                                Text(
                                    "Google Sign-In (Credential Manager)",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        if (errorMessage != null) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = errorMessage ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (cooldownSeconds > 0) {
                            Text(
                                "Təhlükəsizlik məhdudiyyəti: $cooldownSeconds san sonra yenidən cəhd edin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusAmber
                            )
                        }

                        Button(
                            onClick = {
                                if (isRegisterMode) {
                                    onSavePendingRegistration(fullName, if (phoneValid) phone.trim() else "", termsAccepted)
                                }
                                isLoading = true
                                errorMessage = null
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        failedAttempts = 0
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        failedAttempts += 1
                                        if (failedAttempts >= 5) {
                                            cooldownSeconds = 30
                                            failedAttempts = 0
                                        }
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isLoading = false }
                                )
                            },
                            enabled = !isLoading && cooldownSeconds == 0 && registerReady,
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = if (isRegisterMode) "Google ilə qeydiyyatdan keç" else strings.authSignInGoogle,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // Honest status disclosure for additional requested auth providers (no fake OTP / no unprovisioned calls)
            Text(
                "Digər giriş üsulları (provayder statusu)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ProviderStatusCard(
                icon = Icons.Filled.Email,
                title = "E-poçt və şifrə",
                badge = "Konfiqurasiya tələb olunur",
                expanded = expandedProviderInfo == "email",
                details = "Bu backend mühitində yalnız Google Sign-In avtomatik aktivdir. E-poçt/şifrə qeydiyyatı, e-poçt təsdiqi və 'Şifrəni unutdum' bərpası üçün Firebase Console → Authentication → Sign-in method bölməsində Email/Password provayderini aktivləşdirin.",
                onToggle = { expandedProviderInfo = if (expandedProviderInfo == "email") null else "email" }
            )

            // Real Firebase Phone Authentication (SMS OTP)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = { showPhoneAuthPanel = !showPhoneAuthPanel },
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth().testTag("auth_phone_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Filled.PhoneAndroid,
                                contentDescription = "Telefon nömrəsi ilə giriş",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(Modifier.weight(1f)) {
                                Text("Telefon nömrəsi və SMS OTP", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                StatusPill(
                                    text = if (smsVerificationId != null) "Kod göndərildi" else "Firebase Phone Auth",
                                    containerColor = StatusEmerald.copy(alpha = 0.14f),
                                    contentColor = StatusEmerald
                                )
                            }
                            Icon(
                                imageVector = if (showPhoneAuthPanel) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (showPhoneAuthPanel) "Bağla" else "Aç",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (showPhoneAuthPanel) {
                        Text(
                            text = "Real SMS kodu Firebase Authentication vasitəsilə göndərilir. Çatdırılma üçün layihənin aktiv olması, Firebase Console-da Phone provayderinin aktivləşdirilməsi, SHA-256 imzası və +994 region icazəsi tələb olunur.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = smsPhoneInput,
                            onValueChange = { smsPhoneInput = it; smsError = null },
                            label = { Text("Mobil nömrə") },
                            placeholder = { Text("+994 50 123 45 67") },
                            enabled = !smsBusy && smsVerificationId == null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("phone_auth_number_input")
                        )

                        if (smsVerificationId != null) {
                            OutlinedTextField(
                                value = smsCodeInput,
                                onValueChange = { smsCodeInput = it.filter(Char::isDigit).take(6); smsError = null },
                                label = { Text("6 rəqəmli SMS kodu") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("phone_auth_otp_input")
                            )
                        }

                        if (smsInfo != null) {
                            Text(smsInfo.orEmpty(), style = MaterialTheme.typography.bodySmall, color = StatusEmerald)
                        }
                        if (smsError != null) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = smsError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (smsVerificationId == null) {
                            Button(
                                onClick = {
                                    val normalized = normalizePhoneToE164(smsPhoneInput)
                                    if (isRegisterMode) {
                                        onSavePendingRegistration(fullName, normalized, termsAccepted)
                                    }
                                    smsBusy = true
                                    smsError = null
                                    smsInfo = null
                                    startPhoneVerification(
                                        context = context,
                                        phoneNumberE164 = normalized,
                                        scope = scope,
                                        onCodeSent = { verId, token ->
                                            smsBusy = false
                                            smsVerificationId = verId
                                            smsResendToken = token
                                            smsResendCountdown = 60
                                            smsInfo = "Təsdiq kodu $normalized nömrəsinə göndərildi."
                                        },
                                        onInstantSuccess = {
                                            smsBusy = false
                                            onAuthSuccess()
                                        },
                                        onError = { msg ->
                                            smsBusy = false
                                            smsError = msg
                                        }
                                    )
                                },
                                enabled = !smsBusy && smsPhoneInput.filter(Char::isDigit).length >= 9 && registerReady,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("phone_auth_send_button")
                            ) {
                                if (smsBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Text("SMS təsdiq kodu göndər")
                                }
                            }
                        } else {
                            Button(
                                onClick = {
                                    val verId = smsVerificationId ?: return@Button
                                    smsBusy = true
                                    smsError = null
                                    verifySmsCodeAndSignIn(
                                        verificationId = verId,
                                        smsCode = smsCodeInput,
                                        scope = scope,
                                        onSuccess = {
                                            smsBusy = false
                                            onAuthSuccess()
                                        },
                                        onError = { msg ->
                                            smsBusy = false
                                            smsError = msg
                                        }
                                    )
                                },
                                enabled = !smsBusy && smsCodeInput.length == 6,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("phone_auth_verify_button")
                            ) {
                                if (smsBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Text("Kodu təsdiqlə və daxil ol")
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        smsVerificationId = null
                                        smsCodeInput = ""
                                        smsInfo = null
                                        smsError = null
                                    },
                                    enabled = !smsBusy
                                ) {
                                    Text("Nömrəni dəyiş")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val normalized = normalizePhoneToE164(smsPhoneInput)
                                        smsBusy = true
                                        smsError = null
                                        startPhoneVerification(
                                            context = context,
                                            phoneNumberE164 = normalized,
                                            resendToken = smsResendToken,
                                            scope = scope,
                                            onCodeSent = { verId, token ->
                                                smsBusy = false
                                                smsVerificationId = verId
                                                smsResendToken = token
                                                smsResendCountdown = 60
                                                smsInfo = "Yeni təsdiq kodu göndərildi."
                                            },
                                            onInstantSuccess = {
                                                smsBusy = false
                                                onAuthSuccess()
                                            },
                                            onError = { msg ->
                                                smsBusy = false
                                                smsError = msg
                                            }
                                        )
                                    },
                                    enabled = !smsBusy && smsResendCountdown == 0,
                                    modifier = Modifier.testTag("phone_auth_resend_button")
                                ) {
                                    Text(if (smsResendCountdown > 0) "Yenidən ($smsResendCountdown s)" else "Yenidən göndər")
                                }
                            }
                        }
                    }
                }
            }

            ProviderStatusCard(
                icon = Icons.Filled.Security,
                title = "Apple hesabı ilə giriş",
                badge = "OAuth tələb olunur",
                expanded = expandedProviderInfo == "apple",
                details = "Apple Sign-In üçün Apple Developer hesabında Services ID yaradılmalı və Firebase Console-da Apple OAuth provayderi konfiqurasiya edilməlidir.",
                onToggle = { expandedProviderInfo = if (expandedProviderInfo == "apple") null else "apple" }
            )

            // Feature highlights
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AuthFeatureRow(Icons.Filled.VerifiedUser, strings.authFeatureOil)
                    AuthFeatureRow(Icons.Filled.Storefront, strings.authFeaturePickup)
                    AuthFeatureRow(Icons.Filled.Build, strings.authFeatureService)
                    AuthFeatureRow(Icons.Filled.Lock, "Admin qeydiyyatı ictimai deyil — yalnız Super Admin icazəsi ilə.")
                }
            }

            Text(
                text = "RX Auto • Versiya ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 6.dp, bottom = 10.dp)
                    .testTag("auth_app_version_label")
            )
        }
    }
}

@Composable
private fun ProviderStatusCard(
    icon: ImageVector,
    title: String,
    badge: String,
    expanded: Boolean,
    details: String,
    onToggle: () -> Unit
) {
    Surface(
        onClick = onToggle,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                    StatusPill(badge, StatusAmber.copy(alpha = 0.14f), StatusAmber)
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Bağla" else "Ətraflı",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expanded) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AuthFeatureRow(icon: ImageVector, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        }
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
