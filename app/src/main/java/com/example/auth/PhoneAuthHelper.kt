package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthMissingActivityForRecaptchaException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

/**
 * Formats an Indian 10-digit mobile number or international E.164 input into strict E.164 format.
 * Examples:
 *  - "9242881123" -> "+919242881123"
 *  - "09242881123" -> "+919242881123"
 *  - "+91 92428-81123" -> "+919242881123"
 */
fun normalizeToE164Phone(input: String): String? {
    val trimmed = input.trim()
    val digits = trimmed.filter { it.isDigit() }
    return when {
        trimmed.startsWith("+") && digits.length in 10..15 -> "+$digits"
        digits.length == 10 -> "+91$digits"
        digits.length == 11 && digits.startsWith("0") -> "+91${digits.takeLast(10)}"
        digits.length == 12 && digits.startsWith("91") -> "+$digits"
        else -> null
    }
}

private fun formatPhoneAuthError(exception: Throwable): String {
    val raw = exception.localizedMessage.orEmpty()
    return when {
        exception is FirebaseAuthInvalidCredentialsException -> {
            if (raw.contains("code", ignoreCase = true) || raw.contains("verification", ignoreCase = true)) {
                "OTP কোডটি সঠিক নয় বা মেয়াদ শেষ হয়ে গেছে। সঠিক ৬ সংখ্যার OTP দিন।\nInvalid or expired OTP code."
            } else {
                "মোবাইল নম্বরটি সঠিক নয়। ১০ সংখ্যার সঠিক নম্বর দিন।\nInvalid phone number format."
            }
        }
        exception is FirebaseTooManyRequestsException ->
            "অনেকবার চেষ্টা করা হয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।\nToo many attempts. Please wait a few minutes and try again."
        exception is FirebaseAuthMissingActivityForRecaptchaException ->
            "ভেরিফিকেশন শুরু করা যায়নি। অনুগ্রহ করে অ্যাপটি আবার খুলে চেষ্টা করুন।\nUnable to launch verification screen."
        raw.contains("BILLING_NOT_ENABLED", ignoreCase = true) ->
            "Firebase-এ রিয়েল SMS পাঠাতে Blaze প্ল্যান অথবা Firebase Console-এ Test Phone Number যুক্ত থাকতে হবে।\nEnable Blaze plan or configure a Test Phone Number in Firebase Console."
        raw.contains("not authorized", ignoreCase = true) ||
            raw.contains("app identifier", ignoreCase = true) ||
            raw.contains("SHA", ignoreCase = true) ||
            raw.contains("Play Integrity", ignoreCase = true) ->
            "এই APK-এর SHA-1/SHA-256 ফিঙ্গারপ্রিন্ট Firebase Console-এ যুক্ত নেই। AI Studio থেকে Generate APK ব্যবহার করুন অথবা Firebase Console-এ SHA-1/SHA-256 যোগ করুন।\nApp SHA-1/SHA-256 fingerprint is not registered in Firebase Console. ($raw)"
        raw.isNotBlank() ->
            "লগইন ব্যর্থ হয়েছে: $raw"
        else ->
            "OTP যাচাই করা যায়নি। অনুগ্রহ করে ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
    }
}

fun sendAdminOtp(
    context: Context,
    phoneNumberE164: String,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    scope: CoroutineScope,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
    onAutoVerified: () -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivity() ?: run {
        onError("অ্যাডমিন লগইন শুরু করা যায়নি (Activity context unavailable)।")
        return
    }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch {
                try {
                    Firebase.auth.signInWithCredential(credential).await()
                    onAutoVerified()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("PhoneAuth", "Auto sign-in with credential failed", e)
                    onError(formatPhoneAuthError(e))
                }
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.e("PhoneAuth", "Phone verification failed", e)
            onError(formatPhoneAuthError(e))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token)
        }
    }

    try {
        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(phoneNumberE164)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resendToken != null) {
            builder.setForceResendingToken(resendToken)
        }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    } catch (e: Exception) {
        Log.e("PhoneAuth", "Failed to start phone verification", e)
        onError(formatPhoneAuthError(e))
    }
}

fun verifyAdminOtp(
    verificationId: String,
    otpCode: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val cleanedOtp = otpCode.filter { it.isDigit() }
    if (cleanedOtp.length != 6) {
        onError("অনুগ্রহ করে ৬ সংখ্যার সঠিক OTP কোড লিখুন।\nPlease enter the 6-digit OTP code.")
        return
    }
    scope.launch {
        try {
            val credential = PhoneAuthProvider.getCredential(verificationId, cleanedOtp)
            Firebase.auth.signInWithCredential(credential).await()
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("PhoneAuth", "OTP verification failed", e)
            onError(formatPhoneAuthError(e))
        }
    }
}

fun signOutAdmin(onSignOutComplete: () -> Unit = {}) {
    Firebase.auth.signOut()
    onSignOutComplete()
}
