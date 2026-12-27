package com.example.core

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

private const val TAG = "PhoneAuthManager"

/**
 * Normalizes Azerbaijan and international phone numbers to E.164 format.
 * Examples:
 *  - "050 123 45 67" -> "+994501234567"
 *  - "501234567" -> "+994501234567"
 *  - "+994 50 123 45 67" -> "+994501234567"
 *  - "994501234567" -> "+994501234567"
 */
fun normalizePhoneToE164(raw: String): String {
    val trimmed = raw.trim()
    val hasPlus = trimmed.startsWith("+")
    val digits = trimmed.filter(Char::isDigit)
    if (digits.isEmpty()) return ""
    return when {
        hasPlus -> "+$digits"
        digits.startsWith("994") && digits.length >= 12 -> "+$digits"
        digits.startsWith("0") && digits.length == 10 -> "+994${digits.drop(1)}"
        digits.length == 9 -> "+994$digits"
        else -> "+$digits"
    }
}

fun isValidE164(phone: String): Boolean = Regex("^\\+[1-9][0-9]{7,14}$").matches(phone)

fun startPhoneVerification(
    context: Context,
    phoneNumberE164: String,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    scope: CoroutineScope,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
    onInstantSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivity()
    if (activity == null) {
        onError("Aktiv ekran konteksti tapılmadı. Tətbiqi yenidən açıb cəhd edin.")
        return
    }
    if (!isValidE164(phoneNumberE164)) {
        onError("Telefon nömrəsi düzgün formatda deyil. Məs: +994 50 123 45 67")
        return
    }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch {
                try {
                    Firebase.auth.signInWithCredential(credential).await()
                    onInstantSuccess()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Auto phone sign-in failed", e)
                    onError(mapPhoneAuthError(e))
                }
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.e(TAG, "Phone verification failed", e)
            onError(mapPhoneAuthError(e))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token)
        }
    }

    val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
        .setPhoneNumber(phoneNumberE164)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)
    if (resendToken != null) {
        builder.setForceResendingToken(resendToken)
    }

    try {
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    } catch (e: Exception) {
        Log.e(TAG, "verifyPhoneNumber threw exception", e)
        onError(mapPhoneAuthError(e))
    }
}

fun verifySmsCodeAndSignIn(
    verificationId: String,
    smsCode: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val cleanCode = smsCode.filter(Char::isDigit)
    if (cleanCode.length != 6) {
        onError("6 rəqəmli SMS təsdiq kodunu daxil edin.")
        return
    }
    scope.launch {
        try {
            val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
            Firebase.auth.signInWithCredential(credential).await()
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "SMS OTP sign-in failed", e)
            onError(mapPhoneAuthError(e))
        }
    }
}

private fun mapPhoneAuthError(e: Exception): String {
    if (e is FirebaseNetworkException) {
        return "İnternet bağlantısı yoxdur. Şəbəkəni yoxlayıb yenidən cəhd edin."
    }
    if (e is FirebaseTooManyRequestsException) {
        return "Çox sayda SMS sorğusu göndərilib. Bir müddət gözləyib yenidən cəhd edin."
    }
    val code = (e as? FirebaseAuthException)?.errorCode.orEmpty()
    val rawMsg = e.message.orEmpty()
    val lower = rawMsg.lowercase()

    return when {
        code == "ERROR_OPERATION_NOT_ALLOWED" || "operation-not-allowed" in lower ->
            "Firebase Console → Authentication → Sign-in method → Phone provayderi hələ aktiv edilməyib."
        code == "ERROR_INVALID_VERIFICATION_CODE" || "invalid-verification-code" in lower ->
            "Daxil edilən 6 rəqəmli SMS kodu yanlışdır."
        code == "ERROR_SESSION_EXPIRED" || "session-expired" in lower ->
            "SMS kodunun müddəti bitib. Yenidən kod göndərin."
        code == "ERROR_APP_NOT_AUTHORIZED" || "app-not-authorized" in lower || "invalid-app-credential" in lower ->
            "Tətbiq təsdiqlənmədi: Firebase Console-da SHA-1 və SHA-256 imzalarını, eləcə də Play Integrity / reCAPTCHA tənzimləmələrini yoxlayın."
        code == "ERROR_QUOTA_EXCEEDED" || "quota" in lower ->
            "SMS göndərmə limiti dolub. Firebase Blaze planını və SMS region icazəsini (+994) yoxlayın."
        "billing" in lower || "region" in lower ->
            "SMS göndərmək üçün Firebase Console-da Blaze planı və Azərbaycan (+994) SMS region siyasəti aktiv olmalıdır."
        e is FirebaseAuthInvalidCredentialsException ->
            "Telefon nömrəsi və ya təsdiq kodu yanlışdır."
        else -> e.localizedMessage ?: "SMS təsdiqi zamanı xəta baş verdi."
    }
}
