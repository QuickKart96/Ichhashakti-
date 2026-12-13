package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BloodDonor
import com.example.data.model.Donation
import com.example.data.model.IdGenerators
import com.example.data.model.Member
import com.example.data.model.NgoConfig
import com.example.i18n.LocalAppLanguage
import com.example.i18n.memberCategoryLabel
import com.example.i18n.t
import com.example.i18n.tr
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientBannerCard
import com.example.ui.components.MemberEditDialog
import com.example.ui.components.MobileEditUnlockCard
import com.example.ui.components.RemoteMediaImage
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BloodCrimson
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MetricSansFont
import com.example.ui.theme.SaffronSecondary
import com.example.ui.viewmodel.CardReceiptLookupResult
import com.example.ui.viewmodel.NgoViewModel
import com.example.util.CardAndReceiptGenerator
import com.example.util.FormValidators
import com.example.util.ImageUtils
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardReceiptLookupScreen(
    viewModel: NgoViewModel,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    val config by viewModel.ngoConfig.collectAsStateWithLifecycle()

    var mobileInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var hasSearched by remember { mutableStateOf(false) }
    var lookupResult by remember { mutableStateOf<CardReceiptLookupResult?>(null) }
    var directEditMember by remember { mutableStateOf<Member?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = t("কার্ড, রসিদ ও সার্টিফিকেট", "Card, Receipt & Certificate"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${config.ngoNameBn} • ${t("রেজি. নং", "Reg. No")}: ${config.registrationNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD0F0DF)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("lookup_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = t("ফিরুন", "Back")
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EmeraldPrimary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GradientBannerCard(
                    title = t("মোবাইল নম্বর ও নাম দিয়ে ডাউনলোড", "Auto-Fetch by Mobile & Name"),
                    subtitle = t(
                        "নিবন্ধনের পর অ্যাডমিন অনুমোদন (Approve) করলে এখানে মোবাইল নম্বর ও পূর্ণ নাম দিয়ে আপনার আইডি কার্ড, রসিদ ও রক্তদান সার্টিফিকেট ডাউনলোড করতে পারবেন।",
                        "Once Admin approves your registration, enter your mobile number and full name here to download your ID Card, Receipt & Blood Donation Certificate."
                    )
                )
            }

            item {
                MobileNameLookupFormCard(
                    mobile = mobileInput,
                    onMobileChange = { mobileInput = it; validationError = null },
                    fullName = nameInput,
                    onFullNameChange = { nameInput = it; validationError = null },
                    isSearching = isSearching,
                    errorText = validationError,
                    onSearchClick = {
                        if (!FormValidators.validateMobile(mobileInput)) {
                            validationError = tr(lang, "অনুগ্রহ করে ১০ সংখ্যার সঠিক মোবাইল নম্বর লিখুন।", "Please enter a valid 10-digit mobile number.")
                            return@MobileNameLookupFormCard
                        }
                        if (nameInput.trim().length < 2) {
                            validationError = tr(lang, "অনুগ্রহ করে নিবন্ধিত পূর্ণ নাম লিখুন।", "Please enter the registered full name.")
                            return@MobileNameLookupFormCard
                        }
                        scope.launch {
                            isSearching = true
                            validationError = null
                            val res = viewModel.lookupByMobileAndName(mobileInput, nameInput)
                            lookupResult = res
                            hasSearched = true
                            isSearching = false
                        }
                    }
                )
            }

            item {
                MobileEditUnlockCard(
                    viewModel = viewModel,
                    onEditableMemberFound = { editable ->
                        directEditMember = editable
                    }
                )
            }

            val result = lookupResult
            if (hasSearched && result != null) {
                if (result.member == null && result.donations.isEmpty() && result.bloodDonor == null) {
                    item {
                        val isPermError = result.cloudError?.contains("PERMISSION_DENIED", ignoreCase = true) == true
                        EmptyStateCard(
                            icon = Icons.Filled.Search,
                            title = t("কোনো রেকর্ড পাওয়া যায়নি", "No Matching Record Found"),
                            subtitle = if (isPermError) {
                                t(
                                    "ক্লাউড লুকআপ চালু করতে Firebase Console → Firestore Database → Rules-এ নতুন সিকিউরিটি রুলস Publish করুন এবং অ্যাডমিন প্যানেল একবার খুলুন।",
                                    "To enable cross-device lookup, publish the updated Firestore Rules in Firebase Console and open Admin Panel once."
                                )
                            } else {
                                t(
                                    "সদস্যপদ, অনুদান বা রক্তদাতা নিবন্ধনের সময় যে ১০ সংখ্যার মোবাইল নম্বর এবং ঠিক যে বানানে নাম দিয়েছিলেন সেটি মিলিয়ে আবার চেষ্টা করুন।",
                                    "Please check that the 10-digit mobile number and exact spelling of the name match your membership, donation, or blood donor registration."
                                )
                            }
                        )
                    }
                } else {
                    result.member?.let { member ->
                        item {
                            Text(
                                text = t("আপনার সদস্যপদ আইডি কার্ড ও নিবন্ধন রসিদ", "Your Membership ID Card & Registration Receipt"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        item {
                            MemberDownloadPreviewCard(
                                member = member,
                                config = config,
                                viewModel = viewModel,
                                onMemberUpdated = { updated ->
                                    lookupResult = result.copy(member = updated)
                                }
                            )
                        }
                    }

                    result.bloodDonor?.let { donor ->
                        item {
                            Text(
                                text = t("আপনার রক্তদান সার্টিফিকেট", "Your Blood Donation Certificate"),
                                style = MaterialTheme.typography.titleMedium,
                                color = BloodCrimson,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        item {
                            BloodDonorCertificateCard(
                                donor = donor,
                                config = config
                            )
                        }
                    }

                    if (result.donations.isNotEmpty()) {
                        item {
                            Text(
                                text = t("আপনার অনুদান রসিদসমূহ (${result.donations.size})", "Your Donation Receipts (${result.donations.size})"),
                                style = MaterialTheme.typography.titleMedium,
                                color = SaffronSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(result.donations, key = { it.id }) { donation ->
                            DonationDownloadCard(
                                donation = donation,
                                config = config
                            )
                        }
                    }
                }
            }
        }
    }

    val targetEdit = directEditMember
    if (targetEdit != null) {
        MemberEditDialog(
            member = targetEdit,
            viewModel = viewModel,
            asAdmin = false,
            onDismiss = { directEditMember = null },
            onSaved = { updated ->
                directEditMember = null
                lookupResult = (lookupResult ?: CardReceiptLookupResult()).copy(member = updated)
                hasSearched = true
            }
        )
    }
}

@Composable
fun MobileNameLookupFormCard(
    mobile: String,
    onMobileChange: (String) -> Unit,
    fullName: String,
    onFullNameChange: (String) -> Unit,
    isSearching: Boolean,
    errorText: String?,
    onSearchClick: () -> Unit,
    titleBn: String = "মোবাইল নম্বর ও নাম দিয়ে খুঁজুন",
    titleEn: String = "Find by Mobile Number & Name"
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = t(titleBn, titleEn),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = mobile,
                onValueChange = onMobileChange,
                label = { Text(t("মোবাইল নম্বর *", "Mobile Number *")) },
                placeholder = { Text("9876543210") },
                leadingIcon = { Icon(Icons.Filled.PhoneAndroid, null, tint = EmeraldPrimary) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lookup_mobile_input")
            )
            OutlinedTextField(
                value = fullName,
                onValueChange = onFullNameChange,
                label = { Text(t("নিবন্ধিত পূর্ণ নাম *", "Registered Full Name *")) },
                leadingIcon = { Icon(Icons.Filled.Person, null, tint = EmeraldPrimary) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lookup_name_input")
            )
            if (!errorText.isNullOrBlank()) {
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Button(
                onClick = onSearchClick,
                enabled = !isSearching,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("lookup_search_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White
                )
            ) {
                if (isSearching) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.Search, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t("তথ্য খুঁজুন ও ডাউনলোড করুন", "Find & Load Details"))
                }
            }
        }
    }
}

@Composable
fun MemberDownloadPreviewCard(
    member: Member,
    config: NgoConfig,
    viewModel: NgoViewModel,
    onMemberUpdated: (Member) -> Unit = {}
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    var isBusy by remember { mutableStateOf(false) }
    var showEditDialog by remember(member.id) { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = member.membershipId,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${config.ngoNameBn} • ${t("রেজি. নং", "Reg. No")}: ${config.registrationNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SaffronSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                StatusBadge(member.status)
            }

            Spacer(Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RemoteMediaImage(
                    mediaId = member.photoMediaId,
                    coreRepo = viewModel.coreRepo,
                    contentDescription = member.fullName,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = member.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (member.bloodGroup.isNotBlank()) {
                            Surface(
                                color = BloodCrimson.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, BloodCrimson.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Bloodtype,
                                        contentDescription = null,
                                        tint = BloodCrimson,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = member.bloodGroup,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BloodCrimson,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    if (member.parentName.isNotBlank()) {
                        Text(
                            text = "${t("পিতা/মাতা", "Guardian")}: ${member.parentName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${memberCategoryLabel(member.membershipCategory, lang)} • ${t("জন্ম", "DOB")}: ${member.dob}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SaffronSecondary
                    )
                    Text(
                        text = "${member.village}, ${member.district}, ${member.state} - ${member.pinCode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${t("মোবাইল", "Mobile")}: ${member.mobileNumber} • ${t("তারিখ", "Date")}: ${member.registrationDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (member.adminRemarks.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${t("অ্যাডমিন মন্তব্য", "Admin Note")}: ${member.adminRemarks}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (member.editAllowed) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = EmeraldPrimary.copy(alpha = 0.09f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LockOpen,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = t(
                                    "অ্যাডমিন আপনার ফর্ম ও ফটো সংশোধনের অনুমতি দিয়েছেন",
                                    "Admin unlocked Form & Photo Editing"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = t(
                                "ভুল তথ্য বা ছবি ঠিক করে সেভ করুন — নতুন করে অ্যাপ ডাউনলোড বা পুনরায় রেজিস্ট্রেশন করতে হবে না।",
                                "Update your photo or registration details right here — no need to reinstall or re-register."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Button(
                            onClick = { showEditDialog = true },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_member_edit_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t("তথ্য ও ফটো সংশোধন করুন", "Edit Form & Photo"), maxLines = 1)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            Spacer(Modifier.height(12.dp))

            if (member.status == "APPROVED") {
                // 1. Download & Share Membership ID Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                isBusy = true
                                val dataUrl = viewModel.coreRepo.getMediaDataUrl(member.photoMediaId).getOrNull()
                                val photoBmp = ImageUtils.decodeBase64OrDataUrl(dataUrl)
                                val cardFile = CardAndReceiptGenerator.generateMembershipCardFile(
                                    context = context,
                                    member = member,
                                    config = config,
                                    memberPhotoBitmap = photoBmp
                                )
                                val saved = CardAndReceiptGenerator.saveImageToGallery(
                                    context,
                                    cardFile,
                                    "Ichchashakti_ID_${member.membershipId}"
                                )
                                isBusy = false
                                saved.onSuccess {
                                    Toast.makeText(
                                        context,
                                        tr(lang, "আইডি কার্ড গ্যালারিতে ডাউনলোড হয়েছে!", "ID Card saved to Gallery (Pictures/Ichchashakti)!"),
                                        Toast.LENGTH_LONG
                                    ).show()
                                }.onFailure {
                                    CardAndReceiptGenerator.shareImageFile(
                                        context,
                                        cardFile,
                                        tr(lang, "সদস্যপদ আইডি কার্ড", "Membership ID Card")
                                    )
                                }
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("download_member_card_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White)
                    ) {
                        Icon(Icons.Filled.Badge, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t("আইডি কার্ড ডাউনলোড", "Download ID Card"), maxLines = 1)
                    }

                    FilledTonalIconButton(
                        onClick = {
                            scope.launch {
                                isBusy = true
                                val dataUrl = viewModel.coreRepo.getMediaDataUrl(member.photoMediaId).getOrNull()
                                val photoBmp = ImageUtils.decodeBase64OrDataUrl(dataUrl)
                                val cardFile = CardAndReceiptGenerator.generateMembershipCardFile(
                                    context = context,
                                    member = member,
                                    config = config,
                                    memberPhotoBitmap = photoBmp
                                )
                                isBusy = false
                                CardAndReceiptGenerator.shareImageFile(
                                    context,
                                    cardFile,
                                    tr(lang, "সদস্যপদ আইডি কার্ড শেয়ার", "Share Membership ID Card")
                                )
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = t("কার্ড শেয়ার", "Share ID Card"))
                    }
                }

                Spacer(Modifier.height(8.dp))

                // 2. Download & Share Official Registration Receipt
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                isBusy = true
                                val receiptFile = CardAndReceiptGenerator.generateMemberRegistrationReceiptFile(
                                    context = context,
                                    member = member,
                                    config = config
                                )
                                val saved = CardAndReceiptGenerator.saveImageToGallery(
                                    context,
                                    receiptFile,
                                    "Ichchashakti_Reg_Receipt_${member.membershipId}"
                                )
                                isBusy = false
                                saved.onSuccess {
                                    Toast.makeText(
                                        context,
                                        tr(lang, "নিবন্ধন রসিদ গ্যালারিতে ডাউনলোড হয়েছে!", "Registration Receipt saved to Gallery!"),
                                        Toast.LENGTH_LONG
                                    ).show()
                                }.onFailure {
                                    CardAndReceiptGenerator.shareImageFile(
                                        context,
                                        receiptFile,
                                        tr(lang, "সদস্য নিবন্ধন রসিদ", "Membership Registration Receipt")
                                    )
                                }
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("download_member_receipt_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronSecondary, contentColor = Color.White)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t("নিবন্ধন রসিদ ডাউনলোড", "Download Reg. Receipt"), maxLines = 1)
                    }

                    FilledTonalIconButton(
                        onClick = {
                            val receiptFile = CardAndReceiptGenerator.generateMemberRegistrationReceiptFile(
                                context = context,
                                member = member,
                                config = config
                            )
                            CardAndReceiptGenerator.shareImageFile(
                                context,
                                receiptFile,
                                tr(lang, "সদস্য নিবন্ধন রসিদ শেয়ার", "Share Registration Receipt")
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = t("রসিদ শেয়ার", "Share Receipt"))
                    }
                }
            } else {
                ApprovalRequiredDownloadNotice(
                    status = member.status,
                    docTypeBn = "আইডি কার্ড ও নিবন্ধন রসিদ",
                    docTypeEn = "ID Card & Registration Receipt"
                )
            }
        }
    }

    if (showEditDialog) {
        MemberEditDialog(
            member = member,
            viewModel = viewModel,
            asAdmin = false,
            onDismiss = { showEditDialog = false },
            onSaved = { updated ->
                showEditDialog = false
                onMemberUpdated(updated)
            }
        )
    }
}

@Composable
fun DonationDownloadCard(
    donation: Donation,
    config: NgoConfig
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = donation.receiptNumber,
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${config.ngoNameBn} • ${t("রেজি. নং", "Reg. No")}: ${config.registrationNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
            if (donation.status == "VERIFIED") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            val receiptFile = CardAndReceiptGenerator.generateDonationReceiptFile(
                                context = context,
                                donation = donation,
                                config = config
                            )
                            val saved = CardAndReceiptGenerator.saveImageToGallery(
                                context,
                                receiptFile,
                                "Ichchashakti_Donation_${donation.receiptNumber}"
                            )
                            saved.onSuccess {
                                Toast.makeText(
                                    context,
                                    tr(lang, "অনুদান রসিদ গ্যালারিতে ডাউনলোড হয়েছে!", "Donation Receipt saved to Gallery!"),
                                    Toast.LENGTH_LONG
                                ).show()
                            }.onFailure {
                                CardAndReceiptGenerator.shareImageFile(
                                    context,
                                    receiptFile,
                                    tr(lang, "অনুদানের রসিদ", "Donation Receipt")
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("download_receipt_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White)
                    ) {
                        Icon(Icons.Filled.Download, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t("যাচাইকৃত রসিদ ডাউনলোড", "Download Verified Receipt"), maxLines = 1)
                    }
                    FilledTonalIconButton(
                        onClick = {
                            val receiptFile = CardAndReceiptGenerator.generateDonationReceiptFile(
                                context = context,
                                donation = donation,
                                config = config
                            )
                            CardAndReceiptGenerator.shareImageFile(
                                context,
                                receiptFile,
                                tr(lang, "অনুদানের রসিদ শেয়ার", "Share Donation Receipt")
                            )
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = t("রসিদ শেয়ার", "Share Receipt"))
                    }
                }
            } else {
                ApprovalRequiredDownloadNotice(
                    status = donation.status,
                    docTypeBn = "অনুদানের রসিদ",
                    docTypeEn = "Donation Receipt"
                )
            }
        }
    }
}

@Composable
fun BloodDonorCertificateCard(
    donor: BloodDonor,
    config: NgoConfig
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val certCode = remember(donor.id) {
        "ICH-BLD-${donor.id.takeLast(6).uppercase(Locale.US).ifBlank { "DONOR" }}"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, BloodCrimson.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = BloodCrimson,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = t("রক্তদান প্রশংসাপত্র", "Blood Donation Certificate"),
                            style = MaterialTheme.typography.titleSmall,
                            color = BloodCrimson,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${config.ngoNameBn} • ${t("রেজি. নং", "Reg. No")}: ${config.registrationNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SaffronSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Surface(
                    modifier = Modifier.size(46.dp),
                    shape = CircleShape,
                    color = BloodCrimson
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = donor.bloodGroup,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = donor.donorName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                StatusBadge(donor.status)
            }
            Text(
                text = "${donor.village}, ${donor.block}, ${donor.district}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${t("মোবাইল", "Mobile")}: ${donor.mobileNumber} • ${t("তারিখ", "Date")}: ${donor.lastDonationDate.ifBlank { IdGenerators.todayIso() }}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${t("সার্টিফিকেট নং", "Cert No")}: $certCode",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(12.dp))
            if (donor.status == "APPROVED") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            val certFile = CardAndReceiptGenerator.generateBloodDonorCertificateFile(
                                context = context,
                                donor = donor,
                                config = config
                            )
                            val saved = CardAndReceiptGenerator.saveImageToGallery(
                                context = context,
                                sourceFile = certFile,
                                displayName = "Ichchashakti_Blood_Cert_$certCode"
                            )
                            saved.onSuccess {
                                Toast.makeText(
                                    context,
                                    tr(lang, "রক্তদান সার্টিফিকেট গ্যালারিতে ডাউনলোড হয়েছে!", "Blood Donation Certificate saved to Gallery!"),
                                    Toast.LENGTH_LONG
                                ).show()
                            }.onFailure {
                                CardAndReceiptGenerator.shareImageFile(
                                    context,
                                    certFile,
                                    tr(lang, "রক্তদান সার্টিফিকেট", "Blood Donation Certificate")
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("download_blood_cert_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson, contentColor = Color.White)
                    ) {
                        Icon(Icons.Filled.Download, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t("সার্টিফিকেট ডাউনলোড", "Download Certificate"), maxLines = 1)
                    }
                    FilledTonalIconButton(
                        onClick = {
                            val certFile = CardAndReceiptGenerator.generateBloodDonorCertificateFile(
                                context = context,
                                donor = donor,
                                config = config
                            )
                            CardAndReceiptGenerator.shareImageFile(
                                context,
                                certFile,
                                tr(lang, "রক্তদান সার্টিফিকেট শেয়ার", "Share Blood Donation Certificate")
                            )
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("share_blood_cert_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = t("সার্টিফিকেট শেয়ার", "Share Certificate"))
                    }
                }
            } else {
                ApprovalRequiredDownloadNotice(
                    status = donor.status,
                    docTypeBn = "রক্তদান সার্টিফিকেট",
                    docTypeEn = "Blood Donation Certificate"
                )
            }
        }
    }
}

@Composable
fun ApprovalRequiredDownloadNotice(
    status: String,
    docTypeBn: String,
    docTypeEn: String
) {
    val isRejected = status.equals("REJECTED", ignoreCase = true)
    val accentColor = if (isRejected) BloodCrimson else SaffronSecondary
    val bgColor = if (isRejected) BloodCrimson.copy(alpha = 0.10f) else SaffronSecondary.copy(alpha = 0.12f)
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("approval_required_download_notice")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isRejected) Icons.Filled.Block else Icons.Filled.HourglassTop,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isRejected) {
                        t("আবেদন বাতিল করা হয়েছে", "Request Rejected")
                    } else {
                        t("অ্যাডমিন অনুমোদনের অপেক্ষায়", "Pending Admin Approval")
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isRejected) {
                        t(
                            "আপনার আবেদনটি অ্যাডমিন কর্তৃক বাতিল করা হয়েছে, তাই $docTypeBn ডাউনলোড করা যাবে না।",
                            "This record was rejected by Admin, so $docTypeEn download is unavailable."
                        )
                    } else {
                        t(
                            "অ্যাডমিন অ্যাপ্রুভ করার পরেই এখান থেকে আপনার $docTypeBn ডাউনলোড করতে পারবেন।",
                            "Once Admin approves this registration, you can download your $docTypeEn right here."
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
