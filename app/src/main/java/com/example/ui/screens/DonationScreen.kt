package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.IdGenerators
import com.example.data.model.NgoConstants
import com.example.data.model.UiState
import com.example.i18n.LocalAppLanguage
import com.example.i18n.t
import com.example.i18n.tr
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientBannerCard
import com.example.ui.components.PhotoPickerCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MetricSansFont
import com.example.ui.theme.SaffronSecondary
import com.example.ui.viewmodel.NgoViewModel
import com.example.util.CardAndReceiptGenerator
import com.example.util.FormValidators
import com.example.util.ImageUtils
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DonationScreen(viewModel: NgoViewModel) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    val config by viewModel.ngoConfig.collectAsStateWithLifecycle()
    val stats by viewModel.ngoStats.collectAsStateWithLifecycle()
    val myDonationsState by viewModel.myDonations.collectAsStateWithLifecycle()
    val expensesState by viewModel.expenses.collectAsStateWithLifecycle()

    val myDonations = (myDonationsState as? UiState.Success)?.data ?: emptyList()
    val expenses = (expensesState as? UiState.Success)?.data ?: emptyList()

    var selectedTab by remember { mutableIntStateOf(0) }

    // Donation Form State
    var amountText by remember { mutableStateOf("100") }
    var donorName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }
    var upiRef by remember { mutableStateOf("") }

    var screenshotBase64 by remember { mutableStateOf<String?>(null) }
    var screenshotMime by remember { mutableStateOf("image/jpeg") }
    var screenshotPreview by remember { mutableStateOf<String?>(null) }
    var isCompressing by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isCompressing = true
                val res = ImageUtils.compressUriToBase64(context, uri, maxDimension = 768)
                isCompressing = false
                res.onSuccess { encoded ->
                    screenshotBase64 = encoded.base64Body
                    screenshotMime = encoded.mimeType
                    screenshotPreview = encoded.dataUrl
                }.onFailure {
                    Toast.makeText(context, it.localizedMessage ?: "Failed to load screenshot", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(t("অনুদান দিন", "Donate")) },
                modifier = Modifier.testTag("donation_tab_donate")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("${t("ইতিহাস", "History")} (${myDonations.size})") },
                modifier = Modifier.testTag("donation_tab_history")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(t("আয়-ব্যয়", "Ledger")) },
                modifier = Modifier.testTag("donation_tab_ledger")
            )
        }

        when (selectedTab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GradientBannerCard(
                        title = t("মানবতার সেবায় অনুদান দিন", "Support Ichchashakti NGO"),
                        subtitle = t(
                            "অফিশিয়াল QR বা UPI এর মাধ্যমে অনুদান পাঠিয়ে পেমেন্ট স্ক্রিনশট আপলোড করুন। অ্যাডমিন যাচাইকরণের পর অনুদান নিশ্চিত হবে।",
                            "Donate via official NGO QR or UPI and upload your payment screenshot. Donations are confirmed only after Admin verification."
                        )
                    )
                }

                // Official Donation QR & UPI Card (NEVER shows a fake QR!)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = t("অফিশিয়াল অনুদান QR ও UPI", "Official NGO Donation QR & UPI"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            if (config.registrationNumber.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${config.ngoNameBn} • ${t("রেজি. নং", "Reg. No")}: ${config.registrationNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SaffronSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            if (config.donationQrDataUrl.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.size(210.dp)
                                ) {
                                    Base64ImagePreview(
                                        dataUrl = config.donationQrDataUrl,
                                        contentDescription = "Official NGO Donation QR Code",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(8.dp)
                                            .testTag("official_donation_qr_image")
                                    )
                                }
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .testTag("donation_qr_not_configured")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.QrCode2,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = t(
                                                "অফিশিয়াল QR কোড এখনো অ্যাডমিন দ্বারা আপলোড করা হয়নি।",
                                                "Official donation QR code has not been uploaded by Admin yet."
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = t("অফিশিয়াল UPI আইডি", "Official UPI ID"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldPrimary
                                        )
                                        Text(
                                            text = config.upiId.ifBlank {
                                                t("অ্যাডমিন প্যানেল থেকে সেট করা হবে", "Not configured by Admin yet")
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.testTag("official_upi_id_text")
                                        )
                                    }
                                    if (config.upiId.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                copyToClipboard(
                                                    context,
                                                    "Ichchashakti UPI ID",
                                                    config.upiId,
                                                    tr(lang, "UPI আইডি কপি করা হয়েছে", "UPI ID copied")
                                                )
                                            },
                                            modifier = Modifier.testTag("copy_upi_button")
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(t("কপি", "Copy"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Donation Amount Selector
                item {
                    Text(
                        text = t("অনুদানের পরিমাণ নির্বাচন করুন (₹)", "Select Donation Amount (₹)"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NgoConstants.QUICK_DONATION_AMOUNTS.forEach { amt ->
                            FilterChip(
                                selected = amountText == amt.toString(),
                                onClick = { amountText = amt.toString() },
                                label = { Text("₹$amt", fontFamily = MetricSansFont, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.testTag("donation_amount_$amt")
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text(t("কাস্টম পরিমাণ (₹) *", "Custom Amount (₹) *")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("donation_custom_amount_input")
                    )
                }

                item {
                    OutlinedTextField(
                        value = donorName,
                        onValueChange = { donorName = it },
                        label = { Text(t("দাতার পূর্ণ নাম *", "Donor Full Name *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("donation_name_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it },
                        label = { Text(t("মোবাইল নম্বর *", "Mobile Number *")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("donation_mobile_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = purpose,
                        onValueChange = { purpose = it },
                        label = { Text(t("অনুদানের উদ্দেশ্য *", "Donation Purpose *")) },
                        placeholder = { Text(t("যেমন: খাদ্য বিতরণ, শিক্ষা সহায়তা, স্বাস্থ্য শিবির", "e.g. Food Drive, Education, Medical Camp")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("donation_purpose_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = upiRef,
                        onValueChange = { upiRef = it },
                        label = { Text(t("UPI / UTR ট্রানজ্যাকশন নম্বর (ঐচ্ছিক)", "UPI / UTR Reference (Optional)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("donation_utr_input")
                    )
                }
                item {
                    PhotoPickerCard(
                        label = t("পেমেন্ট স্ক্রিনশট আপলোড করুন *", "Upload Payment Screenshot *"),
                        helper = t("যাচাইয়ের জন্য UPI পেমেন্টের স্ক্রিনশট যুক্ত করুন", "Attach payment proof screenshot for Admin verification"),
                        previewDataUrl = screenshotPreview,
                        isProcessing = isCompressing,
                        onPickClick = {
                            screenshotPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClear = {
                            screenshotBase64 = null
                            screenshotPreview = null
                        },
                        testTag = "donation_screenshot_picker"
                    )
                }

                if (!feedback.isNullOrBlank()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Text(
                                text = feedback!!,
                                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            val err = FormValidators.validateDonationForm(donorName, mobile, amountText, purpose, lang)
                            if (err != null) {
                                feedback = err
                                isError = true
                                return@Button
                            }
                            val b64 = screenshotBase64
                            if (b64.isNullOrBlank()) {
                                feedback = tr(
                                    lang,
                                    "যাচাইকরণের জন্য অনুগ্রহ করে পেমেন্ট স্ক্রিনশট আপলোড করুন।",
                                    "Please upload your payment screenshot for verification."
                                )
                                isError = true
                                return@Button
                            }
                            scope.launch {
                                isSubmitting = true
                                feedback = null
                                val uploadRes = viewModel.coreRepo.uploadMediaAsset(
                                    category = "PAYMENT_SCREENSHOT",
                                    visibility = "PRIVATE",
                                    mimeType = screenshotMime,
                                    dataBase64 = b64
                                )
                                val mediaId = uploadRes.getOrElse { ex ->
                                    isSubmitting = false
                                    feedback = ex.localizedMessage ?: "Screenshot upload failed"
                                    isError = true
                                    return@launch
                                }
                                val res = viewModel.memberFinanceRepo.submitDonation(
                                    donorName = donorName,
                                    mobileNumber = mobile,
                                    amount = amountText.trim().toDouble(),
                                    purpose = purpose,
                                    paymentScreenshotMediaId = mediaId,
                                    upiReference = upiRef
                                )
                                isSubmitting = false
                                res.onSuccess { saved ->
                                    isError = false
                                    feedback = tr(
                                        lang,
                                        "অনুদান জমা হয়েছে (রসিদ: ${saved.receiptNumber})। অ্যাডমিন যাচাইকরণের পরেই অনুদান নিশ্চিত হিসেবে গণ্য হবে।",
                                        "Donation submitted for review (Receipt: ${saved.receiptNumber}). Status remains Pending until Admin verifies payment."
                                    )
                                    donorName = ""; mobile = ""; purpose = ""; upiRef = ""
                                    screenshotBase64 = null; screenshotPreview = null
                                    selectedTab = 1
                                }.onFailure { ex ->
                                    isError = true
                                    feedback = ex.localizedMessage ?: "Submission failed"
                                }
                            }
                        },
                        enabled = !isSubmitting && !isCompressing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("donation_submit_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.VolunteerActivism, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(t("যাচাইয়ের জন্য অনুদান জমা দিন", "Submit Donation for Verification"))
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (myDonations.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.ReceiptLong,
                            title = t("কোনো অনুদানের ইতিহাস নেই", "No donations recorded yet"),
                            subtitle = t(
                                "আপনার জমা দেওয়া প্রতিটি অনুদান ও তার রসিদ এখানে দেখতে পাবেন।",
                                "Every donation you submit and its verification receipt will appear here."
                            )
                        )
                    }
                } else {
                    items(myDonations, key = { it.id }) { donation ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = donation.receiptNumber,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = EmeraldPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    StatusBadge(donation.status)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "₹ ${String.format(Locale.US, "%.2f", donation.amount)}",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MetricSansFont),
                                    color = SaffronSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${donation.donorName} • ${donation.purpose}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = IdGenerators.formatTimestamp(donation.createdAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (donation.adminNote.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${t("মন্তব্য", "Note")}: ${donation.adminNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        val receiptFile = CardAndReceiptGenerator.generateDonationReceiptFile(
                                            context = context,
                                            donation = donation,
                                            config = config
                                        )
                                        CardAndReceiptGenerator.shareImageFile(
                                            context,
                                            receiptFile,
                                            tr(lang, "অনুদানের রসিদ ডাউনলোড / শেয়ার", "Download / Share Donation Receipt")
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("download_receipt_button"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Filled.Download, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (donation.status == "VERIFIED")
                                            t("যাচাইকৃত রসিদ ডাউনলোড", "Download Verified Receipt")
                                        else
                                            t("প্রাথমিক রসিদ ডাউনলোড (অপেক্ষমাণ)", "Download Provisional Receipt")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    val totalExpenses = expenses.sumOf { it.amount }
                    val verifiedIncome = stats.totalDonationsAmount
                    val balance = (verifiedIncome - totalExpenses).coerceAtLeast(0.0)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = t("স্বচ্ছ অনুদান ও ব্যয়ের হিসাব", "Transparent NGO Financial Ledger"),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(t("যাচাইকৃত অনুদান", "Verified Donations"), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.8f))
                                    Text("₹${verifiedIncome.toLong()}", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                Column {
                                    Text(t("মোট ব্যয়", "Total Expenses"), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.8f))
                                    Text("₹${totalExpenses.toLong()}", style = MaterialTheme.typography.titleLarge, color = Color(0xFFFFD180), fontWeight = FontWeight.Bold)
                                }
                                Column {
                                    Text(t("উদ্বৃত্ত তহবিল", "Balance"), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.8f))
                                    Text("₹${balance.toLong()}", style = MaterialTheme.typography.titleLarge, color = Color(0xFFA7F3D0), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                if (expenses.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.AccountBalanceWallet,
                            title = t("কোনো ব্যয়ের নথি নেই", "No expense entries yet"),
                            subtitle = t("অ্যাডমিন প্যানেল থেকে ব্যয়ের হিসাব যোগ করলে এখানে প্রকাশিত হবে।", "NGO welfare expenses recorded by Admin will appear transparently here.")
                        )
                    }
                } else {
                    items(expenses, key = { it.id }) { exp ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(exp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${exp.category} • ${exp.expenseDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (exp.notes.isNotBlank()) {
                                        Text(exp.notes, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Text(
                                    text = "-₹${exp.amount.toLong()}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MetricSansFont),
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
