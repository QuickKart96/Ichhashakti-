package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firebase.DuplicateMobileException
import com.example.data.model.Member
import com.example.data.model.NgoConstants
import com.example.data.model.UiState
import com.example.i18n.LocalAppLanguage
import com.example.i18n.genderLabel
import com.example.i18n.memberCategoryLabel
import com.example.i18n.t
import com.example.i18n.tr
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientBannerCard
import com.example.ui.components.PhotoPickerCard
import com.example.ui.components.RemoteMediaImage
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SaffronSecondary
import com.example.ui.viewmodel.NgoViewModel
import com.example.util.CardAndReceiptGenerator
import com.example.util.FormValidators
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemberScreen(viewModel: NgoViewModel) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    val myMembersState by viewModel.myMembers.collectAsStateWithLifecycle()
    val config by viewModel.ngoConfig.collectAsStateWithLifecycle()
    val myMembers = (myMembersState as? UiState.Success)?.data ?: emptyList()

    var selectedTab by remember { mutableIntStateOf(0) }

    // Form state (all 17 fields)
    var fullName by remember { mutableStateOf("") }
    var parentName by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("MALE") }
    var mobile by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var fullAddress by remember { mutableStateOf("") }
    var village by remember { mutableStateOf("") }
    var postOffice by remember { mutableStateOf("") }
    var policeStation by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("West Bengal") }
    var pinCode by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("GENERAL") }

    var photoBase64Body by remember { mutableStateOf<String?>(null) }
    var photoMimeType by remember { mutableStateOf("image/jpeg") }
    var photoPreviewDataUrl by remember { mutableStateOf<String?>(null) }
    var isCompressingPhoto by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var formFeedback by remember { mutableStateOf<String?>(null) }
    var isErrorFeedback by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isCompressingPhoto = true
                val res = ImageUtils.compressUriToBase64(context, uri)
                isCompressingPhoto = false
                res.onSuccess { encoded ->
                    photoBase64Body = encoded.base64Body
                    photoMimeType = encoded.mimeType
                    photoPreviewDataUrl = encoded.dataUrl
                }.onFailure { err ->
                    Toast.makeText(context, err.localizedMessage ?: "Image error", Toast.LENGTH_SHORT).show()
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
                text = { Text(t("সদস্য নিবন্ধন", "Register Member")) },
                modifier = Modifier.testTag("member_tab_register")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("${t("আমার কার্ড", "My Card")} (${myMembers.size})") },
                modifier = Modifier.testTag("member_tab_cards")
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GradientBannerCard(
                        title = t("অনলাইন সদস্যপদ নিবন্ধন", "Online Membership Registration"),
                        subtitle = t(
                            "সদস্যপদ আইডি স্বয়ংক্রিয়ভাবে তৈরি হবে এবং ডিজিটাল কার্ড ডাউনলোড করা যাবে।",
                            "Unique Membership ID is generated automatically with downloadable digital ID card."
                        )
                    )
                }

                item {
                    PhotoPickerCard(
                        label = t("সদস্যের ছবি আপলোড করুন", "Upload Member Photograph"),
                        helper = t("গ্যালারি থেকে পাসপোর্ট সাইজের ছবি নির্বাচন করুন", "Tap to select passport-size photo via Photo Picker"),
                        previewDataUrl = photoPreviewDataUrl,
                        isProcessing = isCompressingPhoto,
                        onPickClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClear = {
                            photoBase64Body = null
                            photoPreviewDataUrl = null
                        },
                        testTag = "member_photo_picker"
                    )
                }

                item {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text(t("পূর্ণ নাম *", "Full Name *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("member_full_name_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = parentName,
                        onValueChange = { parentName = it },
                        label = { Text(t("পিতা / মাতার নাম *", "Father's / Mother's Name *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("member_parent_name_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = dob,
                        onValueChange = { dob = it },
                        label = { Text(t("জন্ম তারিখ (YYYY-MM-DD) *", "Date of Birth (YYYY-MM-DD) *")) },
                        placeholder = { Text("1996-05-14") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("member_dob_input")
                    )
                }
                item {
                    Text(t("লিঙ্গ *", "Gender *"), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NgoConstants.GENDERS.forEach { g ->
                            FilterChip(
                                selected = gender == g,
                                onClick = { gender = g },
                                label = { Text(genderLabel(g, lang)) }
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = mobile,
                            onValueChange = {
                                mobile = it
                                if (whatsapp.isBlank()) whatsapp = it
                            },
                            label = { Text(t("মোবাইল নম্বর *", "Mobile Number *")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("member_mobile_input")
                        )
                        OutlinedTextField(
                            value = whatsapp,
                            onValueChange = { whatsapp = it },
                            label = { Text(t("হোয়াটসঅ্যাপ *", "WhatsApp *")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("member_whatsapp_input")
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(t("ইমেইল (ঐচ্ছিক)", "Email Address (Optional)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("member_email_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = fullAddress,
                        onValueChange = { fullAddress = it },
                        label = { Text(t("সম্পূর্ণ ঠিকানা *", "Full Address *")) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("member_address_input")
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = village,
                            onValueChange = { village = it },
                            label = { Text(t("গ্রাম / পাড়া *", "Village *")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("member_village_input")
                        )
                        OutlinedTextField(
                            value = postOffice,
                            onValueChange = { postOffice = it },
                            label = { Text(t("ডাকঘর *", "Post Office *")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("member_po_input")
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = policeStation,
                            onValueChange = { policeStation = it },
                            label = { Text(t("থানা *", "Police Station *")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("member_ps_input")
                        )
                        OutlinedTextField(
                            value = district,
                            onValueChange = { district = it },
                            label = { Text(t("জেলা *", "District *")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("member_district_input")
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = state,
                            onValueChange = { state = it },
                            label = { Text(t("রাজ্য *", "State *")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("member_state_input")
                        )
                        OutlinedTextField(
                            value = pinCode,
                            onValueChange = { pinCode = it },
                            label = { Text(t("পিন কোড *", "PIN Code *")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("member_pin_input")
                        )
                    }
                }
                item {
                    Text(t("সদস্যপদের ধরন *", "Membership Category *"), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NgoConstants.MEMBER_CATEGORIES.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(memberCategoryLabel(cat, lang)) }
                            )
                        }
                    }
                }

                if (!formFeedback.isNullOrBlank()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isErrorFeedback) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Text(
                                text = formFeedback!!,
                                color = if (isErrorFeedback) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            val validationError = FormValidators.validateMemberForm(
                                fullName, parentName, dob, gender, mobile, whatsapp, email,
                                fullAddress, village, postOffice, policeStation, district, state, pinCode, category, lang
                            )
                            if (validationError != null) {
                                formFeedback = validationError
                                isErrorFeedback = true
                                return@Button
                            }
                            scope.launch {
                                isSubmitting = true
                                formFeedback = null
                                var uploadedMediaId = ""
                                val b64 = photoBase64Body
                                if (!b64.isNullOrBlank()) {
                                    val uploadRes = viewModel.coreRepo.uploadMediaAsset(
                                        category = "MEMBER_PHOTO",
                                        visibility = "PRIVATE",
                                        mimeType = photoMimeType,
                                        dataBase64 = b64
                                    )
                                    uploadRes.onSuccess { uploadedMediaId = it }
                                        .onFailure { err ->
                                            isSubmitting = false
                                            formFeedback = err.localizedMessage ?: "Photo upload failed"
                                            isErrorFeedback = true
                                            return@launch
                                        }
                                }
                                val regRes = viewModel.memberFinanceRepo.registerMember(
                                    Member(
                                        fullName = fullName,
                                        parentName = parentName,
                                        dob = dob,
                                        gender = gender,
                                        mobileNumber = mobile,
                                        whatsappNumber = whatsapp,
                                        email = email,
                                        fullAddress = fullAddress,
                                        village = village,
                                        postOffice = postOffice,
                                        policeStation = policeStation,
                                        district = district,
                                        state = state,
                                        pinCode = pinCode,
                                        photoMediaId = uploadedMediaId,
                                        membershipCategory = category
                                    )
                                )
                                isSubmitting = false
                                regRes.onSuccess { saved ->
                                    isErrorFeedback = false
                                    formFeedback = tr(
                                        lang,
                                        "নিবন্ধন সফল হয়েছে! সদস্যপদ আইডি: ${saved.membershipId} (অ্যাডমিন অনুমোদনের অপেক্ষায়)",
                                        "Registration submitted! Membership ID: ${saved.membershipId} (Pending Admin approval)"
                                    )
                                    fullName = ""; parentName = ""; dob = ""; mobile = ""; whatsapp = ""
                                    email = ""; fullAddress = ""; village = ""; postOffice = ""; policeStation = ""
                                    district = ""; pinCode = ""; photoBase64Body = null; photoPreviewDataUrl = null
                                    selectedTab = 1
                                }.onFailure { err ->
                                    isErrorFeedback = true
                                    formFeedback = if (err is DuplicateMobileException) {
                                        tr(
                                            lang,
                                            "এই মোবাইল নম্বর দিয়ে আগেই সদস্য নিবন্ধন করা হয়েছে।",
                                            "A member is already registered with this mobile number."
                                        )
                                    } else {
                                        err.localizedMessage ?: "Registration failed"
                                    }
                                }
                            }
                        },
                        enabled = !isSubmitting && !isCompressingPhoto,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("member_submit_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.PersonAdd, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(t("সদস্য নিবন্ধন জমা দিন", "Submit Membership Registration"))
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (myMembers.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Badge,
                            title = t("কোনো সদস্যপদ আবেদন নেই", "No membership applications yet"),
                            subtitle = t(
                                "নতুন সদস্য হিসেবে নিবন্ধন করলে আপনার ডিজিটাল কার্ড এখানে পাবেন।",
                                "Submit the registration form to generate your unique Membership ID and card."
                            )
                        )
                    }
                } else {
                    items(myMembers, key = { it.id }) { member ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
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
                                        if (config.registrationNumber.isNotBlank()) {
                                            Text(
                                                text = "${config.ngoNameBn} • ${t("রেজি. নং", "Reg. No")}: ${config.registrationNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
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
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = member.fullName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = memberCategoryLabel(member.membershipCategory, lang),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SaffronSecondary
                                        )
                                        Text(
                                            text = "${member.village}, ${member.district} • ${member.mobileNumber}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${t("তারিখ", "Date")}: ${member.registrationDate}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (member.adminRemarks.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "${t("অ্যাডমিন মন্তব্য", "Admin Note")}: ${member.adminRemarks}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val dataUrl = viewModel.coreRepo.getMediaDataUrl(member.photoMediaId).getOrNull()
                                            val photoBmp = ImageUtils.decodeBase64OrDataUrl(dataUrl)
                                            val cardFile = CardAndReceiptGenerator.generateMembershipCardFile(
                                                context = context,
                                                member = member,
                                                config = config,
                                                memberPhotoBitmap = photoBmp
                                            )
                                            CardAndReceiptGenerator.shareImageFile(
                                                context,
                                                cardFile,
                                                tr(lang, "সদস্যপদ কার্ড ডাউনলোড / শেয়ার", "Download / Share Membership Card")
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("download_member_card_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SaffronSecondary, contentColor = Color.White)
                                ) {
                                    Icon(Icons.Filled.Download, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(t("সদস্যপদ কার্ড ডাউনলোড / শেয়ার", "Download / Share Membership Card"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
