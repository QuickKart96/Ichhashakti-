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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.NgoConstants
import com.example.data.model.NgoEvent
import com.example.data.model.UiState
import com.example.data.model.Volunteer
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.eventCategoryLabel
import com.example.i18n.helpCategoryLabel
import com.example.i18n.t
import com.example.i18n.tr
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PhotoPickerCard
import com.example.ui.components.RemoteMediaImage
import com.example.ui.components.StatusBadge
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SaffronSecondary
import com.example.ui.viewmodel.NgoViewModel
import com.example.util.FormValidators
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommunityScreen(
    viewModel: NgoViewModel,
    initialTab: Int = 0
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    LaunchedEffect(initialTab) { selectedTab = initialTab.coerceIn(0, 2) }

    val ngoConfig by viewModel.ngoConfig.collectAsStateWithLifecycle()
    val eventsState by viewModel.events.collectAsStateWithLifecycle()
    val myEventRegsState by viewModel.myEventRegistrations.collectAsStateWithLifecycle()
    val myVolunteersState by viewModel.myVolunteers.collectAsStateWithLifecycle()
    val myHelpState by viewModel.myHelpRequests.collectAsStateWithLifecycle()

    val events = (eventsState as? UiState.Success)?.data ?: emptyList()
    val myEventRegs = (myEventRegsState as? UiState.Success)?.data ?: emptyList()
    val myVolunteers = (myVolunteersState as? UiState.Success)?.data ?: emptyList()
    val myHelp = (myHelpState as? UiState.Success)?.data ?: emptyList()

    // Event filter & registration dialog
    var eventFilter by remember { mutableStateOf("ALL") }
    var regTargetEvent by remember { mutableStateOf<NgoEvent?>(null) }
    var attendeeName by remember { mutableStateOf("") }
    var attendeeMobile by remember { mutableStateOf("") }
    var attendeeNotes by remember { mutableStateOf("") }

    // Volunteer Form
    var volName by remember { mutableStateOf("") }
    var volMobile by remember { mutableStateOf("") }
    var volAddress by remember { mutableStateOf("") }
    var volDistrict by remember { mutableStateOf("") }
    var volSkills by remember { mutableStateOf("") }
    var volActivities by remember { mutableStateOf("") }
    var volAvailability by remember { mutableStateOf("") }
    var volPhotoB64 by remember { mutableStateOf<String?>(null) }
    var volPhotoMime by remember { mutableStateOf("image/jpeg") }
    var volPhotoPreview by remember { mutableStateOf<String?>(null) }
    var volCompressing by remember { mutableStateOf(false) }
    var volSubmitting by remember { mutableStateOf(false) }
    var volFeedback by remember { mutableStateOf<String?>(null) }

    val volPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                volCompressing = true
                val res = ImageUtils.compressUriToBase64(context, uri)
                volCompressing = false
                res.onSuccess {
                    volPhotoB64 = it.base64Body
                    volPhotoMime = it.mimeType
                    volPhotoPreview = it.dataUrl
                }
            }
        }
    }

    // Help Desk Form
    var helpName by remember { mutableStateOf("") }
    var helpMobile by remember { mutableStateOf("") }
    var helpCategory by remember { mutableStateOf("EMERGENCY") }
    var helpSubject by remember { mutableStateOf("") }
    var helpDistrict by remember { mutableStateOf("") }
    var helpDesc by remember { mutableStateOf("") }
    var helpBusy by remember { mutableStateOf(false) }
    var helpFeedback by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(t("অনুষ্ঠান", "Events")) },
                modifier = Modifier.testTag("community_tab_events")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(t("স্বেচ্ছাসেবক", "Volunteer")) },
                modifier = Modifier.testTag("community_tab_volunteer")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(t("সাহায্য", "Help Desk")) },
                modifier = Modifier.testTag("community_tab_help")
            )
        }

        when (selectedTab) {
            0 -> {
                val filteredEvents = remember(events, eventFilter) {
                    when (eventFilter) {
                        "UPCOMING" -> events.filter { it.status == "UPCOMING" }
                        "COMPLETED" -> events.filter { it.status == "COMPLETED" }
                        else -> events
                    }
                }
                val registeredEventIds = remember(myEventRegs) { myEventRegs.map { it.eventId }.toSet() }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = eventFilter == "ALL",
                                onClick = { eventFilter = "ALL" },
                                label = { Text(t("সব", "All")) }
                            )
                            FilterChip(
                                selected = eventFilter == "UPCOMING",
                                onClick = { eventFilter = "UPCOMING" },
                                label = { Text(t("আসন্ন অনুষ্ঠান", "Upcoming")) }
                            )
                            FilterChip(
                                selected = eventFilter == "COMPLETED",
                                onClick = { eventFilter = "COMPLETED" },
                                label = { Text(t("পূর্ববর্তী গ্যালারি", "Activity Gallery")) }
                            )
                        }
                    }
                    if (filteredEvents.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Event,
                                title = t("কোনো অনুষ্ঠান পাওয়া যায়নি", "No NGO events yet"),
                                subtitle = t("নতুন শিবির, শিক্ষা কর্মসূচি বা গ্যালারি এখানে যুক্ত হবে।", "Events and past activity photos published by Admin appear here.")
                            )
                        }
                    } else {
                        items(filteredEvents, key = { it.id }) { ev ->
                            val alreadyRegistered = ev.id in registeredEventIds
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = eventCategoryLabel(ev.category, lang),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SaffronSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        StatusBadge(ev.status)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = if (lang == AppLanguage.BENGALI && ev.titleBn.isNotBlank()) ev.titleBn else ev.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (lang == AppLanguage.BENGALI && ev.descriptionBn.isNotBlank()) ev.descriptionBn else ev.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.CalendarMonth, null, Modifier.size(16.dp), tint = EmeraldPrimary)
                                            Spacer(Modifier.width(4.dp))
                                            Text(ev.eventDate, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.LocationOn, null, Modifier.size(16.dp), tint = SaffronSecondary)
                                            Spacer(Modifier.width(4.dp))
                                            Text(ev.location, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    if (ev.photoMediaIds.isNotEmpty()) {
                                        Spacer(Modifier.height(10.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(ev.photoMediaIds) { mediaId ->
                                                RemoteMediaImage(
                                                    mediaId = mediaId,
                                                    coreRepo = viewModel.coreRepo,
                                                    contentDescription = ev.title,
                                                    modifier = Modifier
                                                        .size(width = 160.dp, height = 110.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (ev.status == "UPCOMING") {
                                            Button(
                                                onClick = { regTargetEvent = ev },
                                                enabled = !alreadyRegistered,
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                                                modifier = Modifier.weight(1f).testTag("register_event_button")
                                            ) {
                                                Text(
                                                    if (alreadyRegistered) t("নিবন্ধিত", "Registered")
                                                    else t("অংশগ্রহণ নিবন্ধন", "Register for Event")
                                                )
                                            }
                                        }
                                        if (ev.videoUrl.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = { openExternalUrl(context, ev.videoUrl) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.PlayCircle, null, Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(t("ভিডিও দেখুন", "Watch Video"))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (myVolunteers.isNotEmpty()) {
                    item {
                        Text(t("আমার স্বেচ্ছাসেবক আবেদন", "My Volunteer Applications"), style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                    }
                    items(myVolunteers, key = { it.id }) { v ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RemoteMediaImage(
                                    mediaId = v.photoMediaId,
                                    coreRepo = viewModel.coreRepo,
                                    contentDescription = v.fullName,
                                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = t(
                                            "ইচ্ছাশক্তি • রেজি. নং: ${ngoConfig.registrationNumber}",
                                            "ইচ্ছাশক্তি • Reg. No: ${ngoConfig.registrationNumber}"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(v.volunteerIdCode, style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                                    Text(v.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${v.district} • ${v.skills}", style = MaterialTheme.typography.bodySmall)
                                }
                                StatusBadge(v.status)
                            }
                        }
                    }
                }

                item {
                    Text(t("স্বেচ্ছাসেবক নিবন্ধন ফর্ম", "Volunteer Registration"), style = MaterialTheme.typography.titleLarge, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                }
                item {
                    PhotoPickerCard(
                        label = t("স্বেচ্ছাসেবকের ছবি আপলোড", "Upload Volunteer Photo"),
                        helper = t("গ্যালারি থেকে ছবি নির্বাচন করুন", "Tap to choose photo"),
                        previewDataUrl = volPhotoPreview,
                        isProcessing = volCompressing,
                        onPickClick = { volPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onClear = { volPhotoB64 = null; volPhotoPreview = null },
                        testTag = "volunteer_photo_picker"
                    )
                }
                item {
                    OutlinedTextField(value = volName, onValueChange = { volName = it }, label = { Text(t("পূর্ণ নাম *", "Volunteer Name *")) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("volunteer_name_input"))
                }
                item {
                    OutlinedTextField(value = volMobile, onValueChange = { volMobile = it }, label = { Text(t("মোবাইল নম্বর *", "Mobile Number *")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = volAddress, onValueChange = { volAddress = it }, label = { Text(t("ঠিকানা *", "Address *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = volDistrict, onValueChange = { volDistrict = it }, label = { Text(t("জেলা *", "District *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = volSkills, onValueChange = { volSkills = it }, label = { Text(t("দক্ষতা (যেমন: প্রাথমিক চিকিৎসা, শিক্ষা) *", "Skills *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = volActivities, onValueChange = { volActivities = it }, label = { Text(t("আগ্রহী কার্যক্রম *", "Interested Activities *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = volAvailability, onValueChange = { volAvailability = it }, label = { Text(t("উপলব্ধ সময় (যেমন: সাপ্তাহান্তিক / প্রতিদিন) *", "Availability *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                if (!volFeedback.isNullOrBlank()) {
                    item { Text(volFeedback!!, color = MaterialTheme.colorScheme.primary) }
                }
                item {
                    Button(
                        onClick = {
                            val err = FormValidators.validateVolunteerForm(
                                volName, volMobile, volAddress, volDistrict, volSkills, volActivities, volAvailability, lang
                            )
                            if (err != null) {
                                volFeedback = err
                                return@Button
                            }
                            scope.launch {
                                volSubmitting = true
                                var mediaId = ""
                                val b64 = volPhotoB64
                                if (!b64.isNullOrBlank()) {
                                    viewModel.coreRepo.uploadMediaAsset("VOLUNTEER_PHOTO", "PRIVATE", volPhotoMime, b64)
                                        .onSuccess { mediaId = it }
                                }
                                val res = viewModel.memberFinanceRepo.registerVolunteer(
                                    Volunteer(
                                        fullName = volName,
                                        photoMediaId = mediaId,
                                        mobileNumber = volMobile,
                                        address = volAddress,
                                        district = volDistrict,
                                        skills = volSkills,
                                        interestedActivities = volActivities,
                                        availability = volAvailability
                                    )
                                )
                                volSubmitting = false
                                res.onSuccess { saved ->
                                    volFeedback = tr(lang, "স্বেচ্ছাসেবক আবেদন সফল হয়েছে! আইডি: ${saved.volunteerIdCode}", "Volunteer application submitted! ID: ${saved.volunteerIdCode}")
                                    volName = ""; volMobile = ""; volAddress = ""; volDistrict = ""
                                    volSkills = ""; volActivities = ""; volAvailability = ""
                                    volPhotoB64 = null; volPhotoPreview = null
                                }.onFailure { volFeedback = it.localizedMessage ?: "Failed" }
                            }
                        },
                        enabled = !volSubmitting && !volCompressing,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("volunteer_submit_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (volSubmitting) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        else {
                            Icon(Icons.Filled.Handshake, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(t("স্বেচ্ছাসেবক নিবন্ধন জমা দিন", "Submit Volunteer Application"))
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(t("সাহায্য ও অভিযোগ কেন্দ্র", "Help & Support Desk"), style = MaterialTheme.typography.titleLarge, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                }
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NgoConstants.HELP_CATEGORIES.forEach { cat ->
                            FilterChip(
                                selected = helpCategory == cat,
                                onClick = { helpCategory = cat },
                                label = { Text(helpCategoryLabel(cat, lang)) }
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(value = helpName, onValueChange = { helpName = it }, label = { Text(t("আপনার নাম *", "Your Name *")) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("help_name_input"))
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = helpMobile, onValueChange = { helpMobile = it }, label = { Text(t("মোবাইল *", "Mobile *")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = helpDistrict, onValueChange = { helpDistrict = it }, label = { Text(t("জেলা *", "District *")) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    OutlinedTextField(value = helpSubject, onValueChange = { helpSubject = it }, label = { Text(t("বিষয় *", "Subject *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = helpDesc, onValueChange = { helpDesc = it }, label = { Text(t("বিস্তারিত বিবরণ *", "Details *")) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
                if (!helpFeedback.isNullOrBlank()) {
                    item { Text(helpFeedback!!, color = MaterialTheme.colorScheme.primary) }
                }
                item {
                    Button(
                        onClick = {
                            val err = FormValidators.validateHelpRequestForm(
                                helpName, helpMobile, helpCategory, helpSubject, helpDesc, helpDistrict, lang
                            )
                            if (err != null) {
                                helpFeedback = err
                                return@Button
                            }
                            scope.launch {
                                helpBusy = true
                                val res = viewModel.coreRepo.submitHelpRequest(
                                    helpName, helpMobile, helpCategory, helpSubject, helpDesc, helpDistrict
                                )
                                helpBusy = false
                                res.onSuccess {
                                    helpFeedback = tr(lang, "আপনার সহায়তার আবেদন জমা হয়েছে।", "Your support request has been submitted.")
                                    helpName = ""; helpMobile = ""; helpSubject = ""; helpDistrict = ""; helpDesc = ""
                                }.onFailure { helpFeedback = it.localizedMessage ?: "Failed" }
                            }
                        },
                        enabled = !helpBusy,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("help_submit_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronSecondary, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (helpBusy) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        else {
                            Icon(Icons.Filled.SupportAgent, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(t("আবেদন জমা দিন", "Submit Support Request"))
                        }
                    }
                }

                if (myHelp.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(t("আমার আবেদনের অবস্থা", "My Request Status"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(myHelp, key = { it.id }) { h ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(helpCategoryLabel(h.category, lang), style = MaterialTheme.typography.labelMedium, color = SaffronSecondary, fontWeight = FontWeight.Bold)
                                    StatusBadge(h.status)
                                }
                                Text(h.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(h.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (h.adminResponse.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "${t("অ্যাডমিন উত্তর", "Admin Response")}: ${h.adminResponse}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Event Registration Modal
    val target = regTargetEvent
    if (target != null) {
        AlertDialog(
            onDismissRequest = { regTargetEvent = null },
            title = { Text(t("অনুষ্ঠানে নিবন্ধন", "Event Registration")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (lang == AppLanguage.BENGALI && target.titleBn.isNotBlank()) target.titleBn else target.title, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = attendeeName, onValueChange = { attendeeName = it }, label = { Text(t("আপনার নাম *", "Your Name *")) }, singleLine = true)
                    OutlinedTextField(value = attendeeMobile, onValueChange = { attendeeMobile = it }, label = { Text(t("মোবাইল নম্বর *", "Mobile *")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                    OutlinedTextField(value = attendeeNotes, onValueChange = { attendeeNotes = it }, label = { Text(t("মন্তব্য (ঐচ্ছিক)", "Notes (Optional)")) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (attendeeName.trim().length < 2 || !FormValidators.validateMobile(attendeeMobile)) {
                            Toast.makeText(context, tr(lang, "নাম ও সঠিক মোবাইল নম্বর দিন", "Enter valid name & mobile"), Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        scope.launch {
                            val res = viewModel.coreRepo.registerForEvent(
                                target.id, target.title, attendeeName, attendeeMobile, attendeeNotes
                            )
                            res.onSuccess {
                                Toast.makeText(context, tr(lang, "অনুষ্ঠানে নিবন্ধন সফল!", "Registered for event!"), Toast.LENGTH_SHORT).show()
                                attendeeName = ""; attendeeMobile = ""; attendeeNotes = ""
                                regTargetEvent = null
                            }.onFailure {
                                Toast.makeText(context, it.localizedMessage ?: "Failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) { Text(t("নিবন্ধন করুন", "Confirm")) }
            },
            dismissButton = {
                TextButton(onClick = { regTargetEvent = null }) { Text(t("বাতিল", "Cancel")) }
            }
        )
    }
}
