package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.normalizeToE164Phone
import com.example.auth.sendAdminOtp
import com.example.auth.verifyAdminOtp
import com.example.data.model.NgoConstants
import com.example.i18n.AppLanguage
import com.example.i18n.t
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.TricolorAccentBar
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SaffronSecondary
import com.google.firebase.auth.PhoneAuthProvider

/**
 * Admin-only Mobile Number (OTP) Sign-In screen. Regular users never need to sign in.
 */
@Composable
fun AuthScreen(
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit,
    onBack: () -> Unit = {},
    isSignedInNonAdmin: Boolean = false,
    signedInPhone: String = "",
    onSignOutNonAdmin: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var phoneInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var verifiedTargetPhone by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val sendOtpAction: (Boolean) -> Unit = { isResend ->
        val normalized = normalizeToE164Phone(if (isResend && verifiedTargetPhone.isNotBlank()) verifiedTargetPhone else phoneInput)
        if (normalized == null) {
            errorMessage = if (language == AppLanguage.BENGALI) {
                "অনুগ্রহ করে ১০ সংখ্যার সঠিক মোবাইল নম্বর লিখুন (যেমন: 9242881123)।"
            } else {
                "Please enter a valid 10-digit mobile number (e.g. 9242881123)."
            }
        } else {
            isLoading = true
            errorMessage = null
            infoMessage = null
            verifiedTargetPhone = normalized
            sendAdminOtp(
                context = context,
                phoneNumberE164 = normalized,
                resendToken = if (isResend) resendToken else null,
                scope = scope,
                onCodeSent = { vId, token ->
                    isLoading = false
                    verificationId = vId
                    resendToken = token
                    infoMessage = if (language == AppLanguage.BENGALI) {
                        "$normalized নম্বরে ৬ সংখ্যার OTP পাঠানো হয়েছে।"
                    } else {
                        "A 6-digit OTP has been sent to $normalized."
                    }
                },
                onAutoVerified = {
                    isLoading = false
                    onAuthSuccess()
                },
                onError = { msg ->
                    isLoading = false
                    errorMessage = msg
                }
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(245.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.img_ngo_hero_banner_1797108512248),
                    contentDescription = "Ichchashakti Admin Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    EmeraldPrimary.copy(alpha = 0.72f),
                                    EmeraldPrimary.copy(alpha = 0.94f)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_login_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = t("ফিরুন", "Back"),
                            tint = Color.White
                        )
                    }
                    LanguageTogglePill(language = language, onToggle = onToggleLanguage)
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        modifier = Modifier.size(78.dp),
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(3.dp, SaffronSecondary),
                        shadowElevation = 6.dp
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_ichchashakti_emblem),
                            contentDescription = "Ichchashakti Emblem",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = t("অ্যাডমিন লগইন", "Admin Login"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = t(
                            "ইচ্ছাশক্তি • রেজি. নং: ${NgoConstants.DEFAULT_REGISTRATION_NUMBER}",
                            "ইচ্ছাশক্তি • Reg. No: ${NgoConstants.DEFAULT_REGISTRATION_NUMBER}"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFFE0B2),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            TricolorAccentBar(modifier = Modifier.fillMaxWidth())

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            modifier = Modifier.size(52.dp),
                            shape = CircleShape,
                            color = SaffronSecondary.copy(alpha = 0.14f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = SaffronSecondary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = t(
                                "শুধুমাত্র সংস্থার অ্যাডমিন প্রবেশ করুন",
                                "Restricted to NGO Administrators"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = t(
                                "সাধারণ সদস্য, দাতা ও দর্শনার্থীদের লগইন করার কোনো প্রয়োজন নেই। শুধুমাত্র অনুমোদিত অ্যাডমিন মোবাইল নম্বর ও OTP দিয়ে লগইন করুন।",
                                "Members, donors, and visitors do not need to sign in. Only authorized NGO administrators sign in using their registered mobile number and OTP."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(18.dp))

                        if (isSignedInNonAdmin) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = t(
                                            "এই মোবাইল নম্বরটি অ্যাডমিন হিসেবে অনুমোদিত নয়",
                                            "This mobile number is not authorized as an Admin"
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    if (signedInPhone.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = signedInPhone,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = onSignOutNonAdmin,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                        modifier = Modifier.testTag("non_admin_signout_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Logout, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                        Spacer(Modifier.width(6.dp))
                                        Text(t("অন্য অ্যাডমিন নম্বর ব্যবহার করুন", "Switch Admin Number"), color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        } else if (verificationId == null) {
                            OutlinedTextField(
                                value = phoneInput,
                                onValueChange = { raw ->
                                    phoneInput = raw.filter { it.isDigit() || it == '+' }.take(15)
                                    errorMessage = null
                                },
                                label = { Text(t("অ্যাডমিন মোবাইল নম্বর", "Admin Mobile Number")) },
                                placeholder = { Text("9242881123") },
                                prefix = {
                                    if (!phoneInput.startsWith("+")) {
                                        Text("+91 ", fontWeight = FontWeight.SemiBold)
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.PhoneAndroid,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                singleLine = true,
                                enabled = !isLoading,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_phone_input")
                            )

                            Spacer(Modifier.height(14.dp))

                            Button(
                                onClick = { sendOtpAction(false) },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("send_otp_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = Color.White,
                                    disabledContainerColor = EmeraldPrimary.copy(alpha = 0.6f),
                                    disabledContentColor = Color.White
                                )
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Sms,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = t("অ্যাডমিন OTP পাঠান", "Send Admin OTP"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        } else {
                            if (!infoMessage.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = infoMessage!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                            }

                            OutlinedTextField(
                                value = otpInput,
                                onValueChange = { raw ->
                                    otpInput = raw.filter { it.isDigit() }.take(6)
                                    errorMessage = null
                                },
                                label = { Text(t("৬ সংখ্যার OTP লিখুন", "Enter 6-Digit OTP")) },
                                placeholder = { Text("123456") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Pin,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                singleLine = true,
                                enabled = !isLoading,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_otp_input")
                            )

                            Spacer(Modifier.height(14.dp))

                            Button(
                                onClick = {
                                    val vId = verificationId ?: return@Button
                                    isLoading = true
                                    errorMessage = null
                                    verifyAdminOtp(
                                        verificationId = vId,
                                        otpCode = otpInput,
                                        scope = scope,
                                        onSuccess = {
                                            isLoading = false
                                            onAuthSuccess()
                                        },
                                        onError = { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        }
                                    )
                                },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("verify_otp_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = Color.White,
                                    disabledContainerColor = EmeraldPrimary.copy(alpha = 0.6f),
                                    disabledContentColor = Color.White
                                )
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.VerifiedUser,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = t("যাচাই করে লগইন করুন", "Verify OTP & Login"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = {
                                        verificationId = null
                                        otpInput = ""
                                        infoMessage = null
                                        errorMessage = null
                                    },
                                    enabled = !isLoading,
                                    modifier = Modifier.testTag("change_phone_button")
                                ) {
                                    Text(t("নম্বর পরিবর্তন", "Change Number"))
                                }
                                TextButton(
                                    onClick = { sendOtpAction(true) },
                                    enabled = !isLoading,
                                    modifier = Modifier.testTag("resend_otp_button")
                                ) {
                                    Text(t("পুনরায় OTP পাঠান", "Resend OTP"))
                                }
                            }
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(14.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_login_error_banner")
                            ) {
                                Text(
                                    text = errorMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.VerifiedUser, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = t("ফায়ারবেস Phone OTP ও সিকিউরিটি রুলস দ্বারা সুরক্ষিত", "Protected by Firebase Phone Auth & Security Rules"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Lock, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(t("হোম পেজে ফিরে যান", "Return to NGO App"))
                }
            }
        }
    }
}
