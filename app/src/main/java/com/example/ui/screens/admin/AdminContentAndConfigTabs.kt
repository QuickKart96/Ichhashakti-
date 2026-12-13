package com.example.ui.screens.admin

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.IdGenerators
import com.example.data.model.NgoConfig
import com.example.data.model.NgoConstants
import com.example.data.model.UiState
import com.example.i18n.t
import com.example.ui.components.PhotoPickerCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SaffronSecondary
import com.example.ui.viewmodel.NgoViewModel
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminEventsAndNewsTab(viewModel: NgoViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val eventsState by viewModel.events.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcements.collectAsStateWithLifecycle()
    val events = (eventsState as? UiState.Success)?.data ?: emptyList()
    val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()

    // Create Event state
    var evTitle by remember { mutableStateOf("") }
    var evTitleBn by remember { mutableStateOf("") }
    var evCat by remember { mutableStateOf("BLOOD_CAMP") }
    var evDesc by remember { mutableStateOf("") }
    var evDate by remember { mutableStateOf(IdGenerators.todayIso()) }
    var evLocation by remember { mutableStateOf("") }
    var evStatus by remember { mutableStateOf("UPCOMING") }
    var evVideoUrl by remember { mutableStateOf("") }
    var evPhotoB64 by remember { mutableStateOf<String?>(null) }
    var evPhotoMime by remember { mutableStateOf("image/jpeg") }
    var evPhotoPreview by remember { mutableStateOf<String?>(null) }
    var evCompressing by remember { mutableStateOf(false) }

    val evPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                evCompressing = true
                val res = ImageUtils.compressUriToBase64(context, uri)
                evCompressing = false
                res.onSuccess {
                    evPhotoB64 = it.base64Body
                    evPhotoMime = it.mimeType
                    evPhotoPreview = it.dataUrl
                }
            }
        }
    }

    // Create Announcement state
    var annTitle by remember { mutableStateOf("") }
    var annTitleBn by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }
    var annBodyBn by remember { mutableStateOf("") }
    var annType by remember { mutableStateOf("NEWS") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(t("নতুন অনুষ্ঠান / কার্যক্রম তৈরি করুন", "Create NGO Event / Activity"), style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
        }
        item {
            OutlinedTextField(value = evTitle, onValueChange = { evTitle = it }, label = { Text(t("শিরোনাম (English) *", "Event Title (English) *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = evTitleBn, onValueChange = { evTitleBn = it }, label = { Text(t("শিরোনাম (বাংলা)", "Event Title (Bengali)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NgoConstants.EVENT_CATEGORIES.forEach { c ->
                    FilterChip(selected = evCat == c, onClick = { evCat = c }, label = { Text(c) })
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = evDate, onValueChange = { evDate = it }, label = { Text(t("তারিখ *", "Date *")) }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = evLocation, onValueChange = { evLocation = it }, label = { Text(t("স্থান *", "Location *")) }, singleLine = true, modifier = Modifier.weight(1f))
            }
        }
        item {
            OutlinedTextField(value = evDesc, onValueChange = { evDesc = it }, label = { Text(t("বিবরণ *", "Description *")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = evVideoUrl, onValueChange = { evVideoUrl = it }, label = { Text(t("ভিডিও লিংক (ঐচ্ছিক)", "Video Link (Optional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = evStatus == "UPCOMING", onClick = { evStatus = "UPCOMING" }, label = { Text("UPCOMING") })
                FilterChip(selected = evStatus == "COMPLETED", onClick = { evStatus = "COMPLETED" }, label = { Text("COMPLETED") })
            }
        }
        item {
            PhotoPickerCard(
                label = t("অনুষ্ঠানের ছবি আপলোড", "Upload Event Photo"),
                helper = t("গ্যালারি থেকে অনুষ্ঠানের ছবি যুক্ত করুন", "Attach photo for event or activity gallery"),
                previewDataUrl = evPhotoPreview,
                isProcessing = evCompressing,
                onPickClick = { evPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onClear = { evPhotoB64 = null; evPhotoPreview = null },
                testTag = "admin_event_photo_picker"
            )
        }
        item {
            Button(
                onClick = {
                    if (evTitle.trim().length < 2 || evDesc.trim().length < 2 || evLocation.trim().length < 2) {
                        Toast.makeText(context, "Fill required event fields", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    scope.launch {
                        val photoIds = mutableListOf<String>()
                        val b64 = evPhotoB64
                        if (!b64.isNullOrBlank()) {
                            viewModel.coreRepo.uploadMediaAsset("EVENT_PHOTO", "PUBLIC", evPhotoMime, b64)
                                .onSuccess { photoIds.add(it) }
                        }
                        viewModel.coreRepo.createEvent(
                            title = evTitle, titleBn = evTitleBn, category = evCat,
                            description = evDesc, descriptionBn = evDesc,
                            eventDate = evDate, location = evLocation, status = evStatus,
                            photoMediaIds = photoIds, videoUrl = evVideoUrl
                        ).onSuccess {
                            evTitle = ""; evTitleBn = ""; evDesc = ""; evLocation = ""; evVideoUrl = ""
                            evPhotoB64 = null; evPhotoPreview = null
                            Toast.makeText(context, "Event published!", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().testTag("admin_create_event_button")
            ) {
                Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(t("অনুষ্ঠান প্রকাশ করুন", "Publish Event"))
            }
        }

        items(events, key = { it.id }) { ev ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(ev.title, fontWeight = FontWeight.Bold)
                        Text("${ev.eventDate} • ${ev.location}", style = MaterialTheme.typography.bodySmall)
                        StatusBadge(ev.status)
                    }
                    Row {
                        OutlinedButton(onClick = {
                            val next = if (ev.status == "UPCOMING") "COMPLETED" else "UPCOMING"
                            scope.launch { viewModel.coreRepo.updateEventStatus(ev.id, next) }
                        }) { Text(if (ev.status == "UPCOMING") "Complete" else "Reopen") }
                        IconButton(onClick = { scope.launch { viewModel.coreRepo.deleteEvent(ev.id) } }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete event", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Announcements
        item {
            Spacer(Modifier.height(10.dp))
            Text(t("নতুন সংবাদ ও ঘোষণা প্রকাশ", "Publish News & Announcements"), style = MaterialTheme.typography.titleMedium, color = SaffronSecondary, fontWeight = FontWeight.Bold)
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NgoConstants.ANNOUNCEMENT_TYPES.forEach { tp ->
                    FilterChip(selected = annType == tp, onClick = { annType = tp }, label = { Text(tp) })
                }
            }
        }
        item {
            OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text(t("শিরোনাম (English) *", "Headline (English) *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = annTitleBn, onValueChange = { annTitleBn = it }, label = { Text(t("শিরোনাম (বাংলা)", "Headline (Bengali)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = annBody, onValueChange = { annBody = it }, label = { Text(t("বিস্তারিত (English) *", "Details (English) *")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = annBodyBn, onValueChange = { annBodyBn = it }, label = { Text(t("বিস্তারিত (বাংলা)", "Details (Bengali)")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
        }
        item {
            Button(
                onClick = {
                    if (annTitle.trim().length < 2 || annBody.trim().length < 2) {
                        Toast.makeText(context, "Enter announcement headline and body", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    scope.launch {
                        viewModel.coreRepo.createAnnouncement(annTitle, annTitleBn, annBody, annBodyBn, annType)
                            .onSuccess {
                                annTitle = ""; annTitleBn = ""; annBody = ""; annBodyBn = ""
                                Toast.makeText(context, "Announcement published!", Toast.LENGTH_SHORT).show()
                            }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SaffronSecondary, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().testTag("admin_publish_announcement_button")
            ) {
                Icon(Icons.Filled.Campaign, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(t("ঘোষণা প্রকাশ করুন", "Publish Announcement"))
            }
        }
        items(announcements, key = { "a_${it.id}" }) { ann ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(ann.title, fontWeight = FontWeight.Bold)
                        Text(ann.body, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    }
                    IconButton(onClick = { scope.launch { viewModel.coreRepo.deleteAnnouncement(ann.id) } }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete announcement", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminBrandingConfigTab(viewModel: NgoViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val config by viewModel.ngoConfig.collectAsStateWithLifecycle()
    val admins by viewModel.adminsList.collectAsStateWithLifecycle()

    var registrationNumber by remember { mutableStateOf(config.registrationNumber) }
    var upiId by remember { mutableStateOf(config.upiId) }
    var donationQrDataUrl by remember { mutableStateOf(config.donationQrDataUrl) }
    var logoDataUrl by remember { mutableStateOf(config.logoDataUrl) }
    var emergencyPhone by remember { mutableStateOf(config.emergencyPhone) }
    var whatsappNumber by remember { mutableStateOf(config.whatsappNumber) }
    var supportEmail by remember { mutableStateOf(config.supportEmail) }
    var officeAddress by remember { mutableStateOf(config.officeAddress) }
    var facebookUrl by remember { mutableStateOf(config.facebookUrl) }
    var websiteUrl by remember { mutableStateOf(config.websiteUrl) }
    var aboutBn by remember { mutableStateOf(config.aboutBn) }
    var aboutEn by remember { mutableStateOf(config.aboutEn) }
    var busyQr by remember { mutableStateOf(false) }
    var busyLogo by remember { mutableStateOf(false) }

    // Add Admin fields
    var newAdminUid by remember { mutableStateOf("") }
    var newAdminEmail by remember { mutableStateOf("") }
    var newAdminName by remember { mutableStateOf("") }

    LaunchedEffect(config) {
        registrationNumber = config.registrationNumber
        upiId = config.upiId
        donationQrDataUrl = config.donationQrDataUrl
        logoDataUrl = config.logoDataUrl
        emergencyPhone = config.emergencyPhone
        whatsappNumber = config.whatsappNumber
        supportEmail = config.supportEmail
        officeAddress = config.officeAddress
        facebookUrl = config.facebookUrl
        websiteUrl = config.websiteUrl
        aboutBn = config.aboutBn
        aboutEn = config.aboutEn
    }

    val qrPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                busyQr = true
                val res = ImageUtils.compressUriToBase64(context, uri, maxDimension = 540)
                busyQr = false
                res.onSuccess { donationQrDataUrl = it.dataUrl }
                    .onFailure { Toast.makeText(context, it.localizedMessage ?: "QR error", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                busyLogo = true
                val res = ImageUtils.compressUriToBase64(context, uri, maxDimension = 420)
                busyLogo = false
                res.onSuccess { logoDataUrl = it.dataUrl }
                    .onFailure { Toast.makeText(context, it.localizedMessage ?: "Logo error", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(t("সংস্থার সরকারি নিবন্ধন নম্বর", "Official NGO Registration Number"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        item {
            OutlinedTextField(
                value = registrationNumber,
                onValueChange = { registrationNumber = it },
                label = { Text(t("এনজিও রেজিস্ট্রেশন নম্বর (যেমন: S0057909)", "NGO Registration Number (e.g. S0057909)")) },
                supportingText = { Text(t("এটি হোম পেজ, অনুদান, সেটিংস, সদস্যপদ কার্ড, রসিদ ও রিপোর্টে দেখাবে", "Displayed across Home, Donations, Settings, Membership Cards, Receipts & Reports")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_reg_number_input")
            )
        }
        item {
            Text(t("অফিশিয়াল অনুদান QR ও UPI সেটআপ", "Official Donation QR Code & UPI Setup"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        item {
            PhotoPickerCard(
                label = t("অফিশিয়াল অনুদান QR কোড আপলোড", "Upload Official Donation QR Code"),
                helper = t("গ্যালারি থেকে NGO এর আসল UPI QR কোড নির্বাচন করুন", "Select official NGO UPI QR code image"),
                previewDataUrl = donationQrDataUrl.ifBlank { null },
                isProcessing = busyQr,
                onPickClick = { qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onClear = { donationQrDataUrl = "" },
                testTag = "admin_upload_qr_picker"
            )
        }
        item {
            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it },
                label = { Text(t("অফিশিয়াল UPI আইডি (যেমন: ichchashakti@sbi)", "Official NGO UPI ID")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_upi_input")
            )
        }
        item {
            PhotoPickerCard(
                label = t("অফিশিয়াল এনজিও লোগো আপলোড", "Upload Official NGO Logo"),
                helper = t("কাস্টম লোগো আপলোড করুন (সদস্যপদ কার্ড ও রসিদে ব্যবহৃত হবে)", "Used across Home, Membership Cards, and Donation Receipts"),
                previewDataUrl = logoDataUrl.ifBlank { null },
                isProcessing = busyLogo,
                onPickClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onClear = { logoDataUrl = "" },
                testTag = "admin_upload_logo_picker"
            )
        }
        item {
            Text(t("যোগাযোগ ও সোশ্যাল লিংক", "NGO Contact & Social Links"), style = MaterialTheme.typography.titleMedium, color = SaffronSecondary, fontWeight = FontWeight.Bold)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = emergencyPhone, onValueChange = { emergencyPhone = it }, label = { Text(t("জরুরি ফোন", "Emergency Phone")) }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = whatsappNumber, onValueChange = { whatsappNumber = it }, label = { Text(t("হোয়াটসঅ্যাপ", "WhatsApp")) }, singleLine = true, modifier = Modifier.weight(1f))
            }
        }
        item {
            OutlinedTextField(value = supportEmail, onValueChange = { supportEmail = it }, label = { Text(t("সাপোর্ট ইমেইল", "Support Email")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = officeAddress, onValueChange = { officeAddress = it }, label = { Text(t("অফিসের ঠিকানা", "Office Address")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = facebookUrl, onValueChange = { facebookUrl = it }, label = { Text(t("ফেসবুক পেজ লিংক", "Facebook Page URL")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = websiteUrl, onValueChange = { websiteUrl = it }, label = { Text(t("ওয়েবসাইট লিংক", "Website URL")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = aboutBn, onValueChange = { aboutBn = it }, label = { Text("আমাদের সম্পর্কে (বাংলা)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = aboutEn, onValueChange = { aboutEn = it }, label = { Text("About NGO (English)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        }
        item {
            Button(
                onClick = {
                    scope.launch {
                        val updated = config.copy(
                            registrationNumber = registrationNumber,
                            upiId = upiId,
                            donationQrDataUrl = donationQrDataUrl,
                            logoDataUrl = logoDataUrl,
                            emergencyPhone = emergencyPhone,
                            whatsappNumber = whatsappNumber,
                            supportEmail = supportEmail,
                            officeAddress = officeAddress,
                            facebookUrl = facebookUrl,
                            websiteUrl = websiteUrl,
                            aboutBn = aboutBn,
                            aboutEn = aboutEn
                        )
                        viewModel.coreRepo.saveNgoConfig(updated)
                            .onSuccess { Toast.makeText(context, "NGO configuration saved!", Toast.LENGTH_SHORT).show() }
                            .onFailure { Toast.makeText(context, it.localizedMessage ?: "Save failed", Toast.LENGTH_SHORT).show() }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("admin_save_config_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.Save, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(t("সব সেটিংস সংরক্ষণ করুন", "Save NGO Branding & QR Settings"))
            }
        }

        // Manage Additional Admins
        item {
            Spacer(Modifier.height(10.dp))
            Text(t("অ্যাডমিন ভূমিকা ব্যবস্থাপনা", "Manage Authorized Admins"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(t("কেবল বিদ্যমান অ্যাডমিন নতুন অ্যাডমিন UID যুক্ত করতে পারবেন।", "Only existing Admins can grant Admin roles via Firestore."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            OutlinedTextField(value = newAdminUid, onValueChange = { newAdminUid = it }, label = { Text("Firebase Auth UID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = newAdminName, onValueChange = { newAdminName = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = newAdminEmail, onValueChange = { newAdminEmail = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    if (newAdminUid.isBlank() || newAdminEmail.isBlank() || newAdminName.isBlank()) return@OutlinedButton
                    scope.launch {
                        viewModel.coreRepo.addAdmin(newAdminUid, newAdminEmail, newAdminName)
                            .onSuccess {
                                newAdminUid = ""; newAdminEmail = ""; newAdminName = ""
                                Toast.makeText(context, "Admin added", Toast.LENGTH_SHORT).show()
                            }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(t("অ্যাডমিন যোগ করুন", "Add Admin Record")) }
        }
        items(admins, key = { it.id }) { a ->
            Card(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(0.5f))) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(a.name, fontWeight = FontWeight.Bold)
                        Text("${a.email} • ${a.userId}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { scope.launch { viewModel.coreRepo.removeAdmin(a.id) } }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Remove admin", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
