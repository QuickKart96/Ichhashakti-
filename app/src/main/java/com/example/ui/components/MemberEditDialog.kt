package com.example.ui.components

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Member
import com.example.data.model.NgoConstants
import com.example.i18n.LocalAppLanguage
import com.example.i18n.genderLabel
import com.example.i18n.memberCategoryLabel
import com.example.i18n.t
import com.example.i18n.tr
import com.example.ui.theme.BloodCrimson
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SaffronSecondary
import com.example.ui.viewmodel.NgoViewModel
import com.example.util.FormValidators
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemberEditDialog(
    member: Member,
    viewModel: NgoViewModel,
    asAdmin: Boolean,
    onDismiss: () -> Unit,
    onSaved: (Member) -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    var fullName by remember(member.id) { mutableStateOf(member.fullName) }
    var parentName by remember(member.id) { mutableStateOf(member.parentName) }
    var dob by remember(member.id) { mutableStateOf(member.dob) }
    var gender by remember(member.id) { mutableStateOf(member.gender.ifBlank { "MALE" }) }
    var bloodGroup by remember(member.id) { mutableStateOf(member.bloodGroup) }
    var whatsapp by remember(member.id) { mutableStateOf(member.whatsappNumber) }
    var email by remember(member.id) { mutableStateOf(member.email) }
    var fullAddress by remember(member.id) { mutableStateOf(member.fullAddress) }
    var village by remember(member.id) { mutableStateOf(member.village) }
    var postOffice by remember(member.id) { mutableStateOf(member.postOffice) }
    var policeStation by remember(member.id) { mutableStateOf(member.policeStation) }
    var district by remember(member.id) { mutableStateOf(member.district) }
    var state by remember(member.id) { mutableStateOf(member.state) }
    var pinCode by remember(member.id) { mutableStateOf(member.pinCode) }
    var category by remember(member.id) { mutableStateOf(member.membershipCategory.ifBlank { "GENERAL" }) }

    var existingMediaId by remember(member.id) { mutableStateOf(member.photoMediaId) }
    var newPhotoBase64Body by remember(member.id) { mutableStateOf<String?>(null) }
    var newPhotoMimeType by remember(member.id) { mutableStateOf("image/jpeg") }
    var photoPreviewDataUrl by remember(member.id) { mutableStateOf<String?>(null) }
    var isCompressingPhoto by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(member.id, member.photoMediaId) {
        if (member.photoMediaId.isNotBlank() && newPhotoBase64Body == null) {
            photoPreviewDataUrl = viewModel.coreRepo.getMediaDataUrl(member.photoMediaId).getOrNull()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isCompressingPhoto = true
                val res = ImageUtils.compressUriToBase64(context, uri)
                isCompressingPhoto = false
                res.onSuccess { encoded ->
                    newPhotoBase64Body = encoded.base64Body
                    newPhotoMimeType = encoded.mimeType
                    photoPreviewDataUrl = encoded.dataUrl
                    errorText = null
                }.onFailure { err ->
                    Toast.makeText(context, err.localizedMessage ?: "Image error", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.imePadding()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EmeraldPrimary)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, tint = Color.White)
                        Column {
                            Text(
                                text = t("সদস্যের তথ্য ও ফটো সংশোধন", "Edit Member Info & Photo"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${member.membershipId} • ${member.mobileNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD0F0DF)
                            )
                        }
                    }
                    IconButton(onClick = { if (!isSaving) onDismiss() }) {
                        Icon(Icons.Filled.Close, contentDescription = t("বন্ধ করুন", "Close"), tint = Color.White)
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = EmeraldPrimary.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.LockOpen, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (asAdmin) {
                                    t(
                                        "অ্যাডমিন হিসেবে আপনি সরাসরি সদস্যের ফটো ও ফর্ম সংশোধন করতে পারেন।",
                                        "As Admin, you can update this member's photo and registration details directly."
                                    )
                                } else {
                                    t(
                                        "অ্যাডমিন আপনার জন্য এডিট অনুমতি খুলে দিয়েছেন। ফটো বা তথ্য সংশোধন করে সংরক্ষণ করুন — পুনরায় অ্যাডমিন অনুমোদনের পর আপডেটেড কার্ড ও রসিদ পাবেন।",
                                        "Admin unlocked editing for you. Fix your photo or form details and save — updated card & receipt unlock after Admin re-approval."
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    PhotoPickerCard(
                        label = t("সদস্যের ছবি আপডেট করুন", "Update Member Photo"),
                        helper = t("নতুন পাসপোর্ট সাইজের ছবি নির্বাচন করতে ট্যাপ করুন", "Tap to choose a new passport photo"),
                        previewDataUrl = photoPreviewDataUrl,
                        isProcessing = isCompressingPhoto,
                        onPickClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClear = {
                            newPhotoBase64Body = null
                            photoPreviewDataUrl = null
                            existingMediaId = ""
                        },
                        testTag = "edit_member_photo_picker"
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${t("নিবন্ধিত মোবাইল (অপরিবর্তনীয়)", "Registered Mobile (Locked)")}: ${member.mobileNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text(t("পূর্ণ নাম *", "Full Name *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_member_full_name_input")
                    )
                    OutlinedTextField(
                        value = parentName,
                        onValueChange = { parentName = it },
                        label = { Text(t("পিতা / মাতার নাম *", "Father's / Mother's Name *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_member_parent_name_input")
                    )
                    OutlinedTextField(
                        value = dob,
                        onValueChange = { dob = it },
                        label = { Text(t("জন্ম তারিখ (YYYY-MM-DD) *", "Date of Birth *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_member_dob_input")
                    )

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

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Bloodtype, contentDescription = null, tint = BloodCrimson, modifier = Modifier.size(18.dp))
                        Text(t("রক্তের গ্রুপ", "Blood Group"), style = MaterialTheme.typography.labelLarge)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NgoConstants.BLOOD_GROUPS.forEach { bg ->
                            FilterChip(
                                selected = bloodGroup == bg,
                                onClick = { bloodGroup = if (bloodGroup == bg) "" else bg },
                                label = { Text(bg, fontWeight = FontWeight.SemiBold) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = whatsapp,
                            onValueChange = { whatsapp = it },
                            label = { Text(t("হোয়াটসঅ্যাপ *", "WhatsApp *")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text(t("ইমেইল", "Email")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = fullAddress,
                        onValueChange = { fullAddress = it },
                        label = { Text(t("সম্পূর্ণ ঠিকানা *", "Full Address *")) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = village,
                            onValueChange = { village = it },
                            label = { Text(t("গ্রাম / পাড়া *", "Village *")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = postOffice,
                            onValueChange = { postOffice = it },
                            label = { Text(t("ডাকঘর *", "Post Office *")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = policeStation,
                            onValueChange = { policeStation = it },
                            label = { Text(t("থানা *", "Police Station *")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = district,
                            onValueChange = { district = it },
                            label = { Text(t("জেলা *", "District *")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = state,
                            onValueChange = { state = it },
                            label = { Text(t("রাজ্য *", "State *")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pinCode,
                            onValueChange = { pinCode = it },
                            label = { Text(t("পিন কোড *", "PIN Code *")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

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

                    Spacer(Modifier.height(4.dp))
                }

                if (!errorText.isNullOrBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorText!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { if (!isSaving) onDismiss() },
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(t("বাতিল", "Cancel"))
                    }
                    Button(
                        onClick = {
                            val validationError = FormValidators.validateMemberForm(
                                fullName = fullName,
                                parentName = parentName,
                                dob = dob,
                                gender = gender,
                                mobile = member.mobileNumber,
                                whatsapp = whatsapp,
                                email = email,
                                fullAddress = fullAddress,
                                village = village,
                                postOffice = postOffice,
                                policeStation = policeStation,
                                district = district,
                                state = state,
                                pinCode = pinCode,
                                category = category,
                                lang = lang,
                                bloodGroup = bloodGroup
                            )
                            if (validationError != null) {
                                errorText = validationError
                                Toast.makeText(context, validationError, Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            scope.launch {
                                isSaving = true
                                errorText = null
                                var finalMediaId = existingMediaId
                                val newB64 = newPhotoBase64Body
                                if (!newB64.isNullOrBlank()) {
                                    val uploadRes = viewModel.coreRepo.uploadMediaAsset(
                                        category = "MEMBER_PHOTO",
                                        visibility = "PRIVATE",
                                        mimeType = newPhotoMimeType,
                                        dataBase64 = newB64
                                    )
                                    uploadRes.onSuccess { finalMediaId = it }
                                        .onFailure { err ->
                                            isSaving = false
                                            val msg = if (err.localizedMessage?.contains("PERMISSION_DENIED", true) == true) {
                                                tr(
                                                    lang,
                                                    "ফটো আপলোড অনুমতি নেই। Firebase Console-এ নতুন Firestore Rules Publish করুন।",
                                                    "Photo upload permission denied. Please publish updated Firestore Rules in Firebase Console."
                                                )
                                            } else {
                                                err.localizedMessage ?: "Photo upload failed"
                                            }
                                            errorText = msg
                                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                            return@launch
                                        }
                                }
                                val updatedMember = member.copy(
                                    fullName = fullName,
                                    parentName = parentName,
                                    dob = dob,
                                    gender = gender,
                                    bloodGroup = bloodGroup,
                                    whatsappNumber = whatsapp,
                                    email = email,
                                    fullAddress = fullAddress,
                                    village = village,
                                    postOffice = postOffice,
                                    policeStation = policeStation,
                                    district = district,
                                    state = state,
                                    pinCode = pinCode,
                                    photoMediaId = finalMediaId,
                                    membershipCategory = category
                                )
                                val saveRes = viewModel.memberFinanceRepo.updateMemberProfile(
                                    updated = updatedMember,
                                    asAdmin = asAdmin
                                )
                                isSaving = false
                                saveRes.onSuccess { saved ->
                                    Toast.makeText(
                                        context,
                                        if (asAdmin) {
                                            tr(lang, "সদস্যের তথ্য আপডেট হয়েছে!", "Member details updated!")
                                        } else {
                                            tr(lang, "সংশোধিত তথ্য সংরক্ষিত হয়েছে! অ্যাডমিন অনুমোদনের অপেক্ষায়।", "Changes saved! Pending Admin re-approval.")
                                        },
                                        Toast.LENGTH_LONG
                                    ).show()
                                    onSaved(saved)
                                }.onFailure { err ->
                                    val msg = if (err.localizedMessage?.contains("PERMISSION_DENIED", true) == true) {
                                        tr(
                                            lang,
                                            "আপডেট অনুমতি পাওয়া যায়নি। Firebase Console → Firestore Rules-এ নতুন রুলস Publish করুন এবং নিশ্চিত করুন অ্যাডমিন এডিট অপশন খুলে দিয়েছেন।",
                                            "Update permission denied. Please publish the updated Firestore Rules in Firebase Console and verify Admin unlocked editing."
                                        )
                                    } else {
                                        err.localizedMessage ?: "Update failed"
                                    }
                                    errorText = msg
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        enabled = !isSaving && !isCompressingPhoto,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                        modifier = Modifier.weight(1.4f).height(48.dp).testTag("save_member_edit_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t("আপডেট সংরক্ষণ করুন", "Save Changes"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MobileEditUnlockCard(
    viewModel: NgoViewModel,
    onEditableMemberFound: (Member) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    var mobileInput by remember { mutableStateOf("") }
    var isChecking by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SaffronSecondary.copy(alpha = 0.08f)),
        border = BorderStroke(1.dp, SaffronSecondary.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.LockOpen, contentDescription = null, tint = SaffronSecondary, modifier = Modifier.size(20.dp))
                Text(
                    text = t("ভুল ফর্ম বা ফটো সংশোধন করুন", "Edit Wrong Form or Photo"),
                    style = MaterialTheme.typography.titleSmall,
                    color = SaffronSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = t(
                    "অ্যাডমিন আপনার জন্য এডিট অপশন খুলে দিলে এখানে শুধু নিবন্ধিত ১০ সংখ্যার মোবাইল নম্বর দিয়ে আপনার ফর্ম ও ফটো ঠিক করতে পারবেন।",
                    "If Admin unlocked editing for you, enter your registered 10-digit mobile number here to fix your form & photo."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = mobileInput,
                onValueChange = { mobileInput = it; feedback = null },
                label = { Text(t("নিবন্ধিত মোবাইল নম্বর *", "Registered Mobile Number *")) },
                placeholder = { Text("9876543210") },
                leadingIcon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = SaffronSecondary) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mobile_edit_unlock_input")
            )
            if (!feedback.isNullOrBlank()) {
                Text(
                    text = feedback!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Button(
                onClick = {
                    if (!FormValidators.validateMobile(mobileInput)) {
                        feedback = tr(lang, "অনুগ্রহ করে ১০ সংখ্যার সঠিক মোবাইল নম্বর লিখুন।", "Please enter a valid 10-digit mobile number.")
                        return@Button
                    }
                    scope.launch {
                        isChecking = true
                        feedback = null
                        val res = viewModel.findEditableMemberByMobile(mobileInput)
                        isChecking = false
                        res.onSuccess { editableMember ->
                            if (editableMember != null) {
                                mobileInput = ""
                                onEditableMemberFound(editableMember)
                            } else {
                                feedback = tr(
                                    lang,
                                    "এই মোবাইল নম্বরের জন্য এখনো এডিট অপশন খোলা হয়নি। অ্যাডমিনকে বলুন অ্যাডমিন প্যানেল থেকে আপনার নামে 'এডিট খুলুন' চালু করতে।",
                                    "Editing is not currently unlocked for this mobile number. Ask Admin to tap 'Allow Edit' on your profile."
                                )
                            }
                        }.onFailure { err ->
                            feedback = if (err.localizedMessage?.contains("PERMISSION_DENIED", true) == true) {
                                tr(
                                    lang,
                                    "Firebase Console → Firestore Rules-এ নতুন সিকিউরিটি রুলস Publish করুন।",
                                    "Please publish the updated Firestore Rules in Firebase Console."
                                )
                            } else {
                                err.localizedMessage ?: "Lookup failed"
                            }
                        }
                    }
                },
                enabled = !isChecking,
                colors = ButtonDefaults.buttonColors(containerColor = SaffronSecondary, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("mobile_edit_unlock_button")
            ) {
                if (isChecking) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(t("এডিট ফর্ম খুলুন", "Open Edit Form"), maxLines = 1)
                }
            }
        }
    }
}
