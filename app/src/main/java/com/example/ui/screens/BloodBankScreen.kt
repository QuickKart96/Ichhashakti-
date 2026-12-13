package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.BloodDonor
import com.example.data.model.BloodRequest
import com.example.data.model.IdGenerators
import com.example.data.model.NgoConstants
import com.example.data.model.UiState
import com.example.i18n.LocalAppLanguage
import com.example.i18n.t
import com.example.i18n.tr
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.openDialer
import com.example.ui.components.openWhatsApp
import com.example.ui.theme.BloodCrimson
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SaffronSecondary
import com.example.ui.viewmodel.NgoViewModel
import com.example.util.CardAndReceiptGenerator
import com.example.util.FormValidators
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BloodBankScreen(viewModel: NgoViewModel) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    val donorsState by viewModel.consentedBloodDonors.collectAsStateWithLifecycle()
    val myDonorsState by viewModel.myBloodDonors.collectAsStateWithLifecycle()
    val verifiedReqState by viewModel.verifiedBloodRequests.collectAsStateWithLifecycle()
    val myReqState by viewModel.myBloodRequests.collectAsStateWithLifecycle()
    val config by viewModel.ngoConfig.collectAsStateWithLifecycle()

    val consentedDonors = (donorsState as? UiState.Success)?.data ?: emptyList()
    val myDonors = (myDonorsState as? UiState.Success)?.data ?: emptyList()
    val verifiedRequests = (verifiedReqState as? UiState.Success)?.data ?: emptyList()
    val myRequests = (myReqState as? UiState.Success)?.data ?: emptyList()

    var selectedTab by remember { mutableIntStateOf(0) }

    // Search filters
    var selectedGroupFilter by remember { mutableStateOf("ALL") }
    var districtFilter by remember { mutableStateOf("") }

    // Donor registration form
    var donorName by remember { mutableStateOf("") }
    var donorMobile by remember { mutableStateOf("") }
    var donorGroup by remember { mutableStateOf("O+") }
    var donorDistrict by remember { mutableStateOf("") }
    var donorBlock by remember { mutableStateOf("") }
    var donorVillage by remember { mutableStateOf("") }
    var lastDonationDate by remember { mutableStateOf("") }
    var available by remember { mutableStateOf(true) }
    var consentToShare by remember { mutableStateOf(false) }
    var donorBusy by remember { mutableStateOf(false) }
    var donorFeedback by remember { mutableStateOf<String?>(null) }

    // Emergency Blood Request form
    var patientName by remember { mutableStateOf("") }
    var hospitalName by remember { mutableStateOf("") }
    var reqGroup by remember { mutableStateOf("O+") }
    var unitsText by remember { mutableStateOf("1") }
    var hospitalLocation by remember { mutableStateOf("") }
    var reqContact by remember { mutableStateOf("") }
    var emergencyDate by remember { mutableStateOf(IdGenerators.todayIso()) }
    var reqDetails by remember { mutableStateOf("") }
    var reqBusy by remember { mutableStateOf(false) }
    var reqFeedback by remember { mutableStateOf<String?>(null) }

    // Blood Donation Certificate lookup state (Mobile + Name)
    var certMobile by remember { mutableStateOf("") }
    var certName by remember { mutableStateOf("") }
    var certBusy by remember { mutableStateOf(false) }
    var certError by remember { mutableStateOf<String?>(null) }
    var certFoundDonor by remember { mutableStateOf<BloodDonor?>(null) }
    var certNotFound by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 8.dp) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(t("রক্তদাতা খুঁজুন", "Find Donor")) },
                modifier = Modifier.testTag("blood_tab_search")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(t("দাতা নিবন্ধন", "Be Donor")) },
                modifier = Modifier.testTag("blood_tab_register")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(t("জরুরি আবেদন", "Requests")) },
                modifier = Modifier.testTag("blood_tab_requests")
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text(t("সার্টিফিকেট", "Certificate")) },
                modifier = Modifier.testTag("blood_tab_certificate")
            )
        }

        when (selectedTab) {
            0 -> {
                val filteredDonors = remember(consentedDonors, selectedGroupFilter, districtFilter) {
                    consentedDonors.filter { d ->
                        val groupOk = selectedGroupFilter == "ALL" || d.bloodGroup.equals(selectedGroupFilter, ignoreCase = true)
                        val distOk = districtFilter.isBlank() ||
                            d.district.contains(districtFilter.trim(), ignoreCase = true) ||
                            d.block.contains(districtFilter.trim(), ignoreCase = true) ||
                            d.village.contains(districtFilter.trim(), ignoreCase = true)
                        groupOk && distOk && d.consentToShare
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                                .clip(RoundedCornerShape(18.dp))
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_blood_care_banner_1797108510367),
                                contentDescription = "Blood donation care",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(BloodCrimson.copy(alpha = 0.88f), Color.Transparent)
                                        )
                                    )
                                    .padding(16.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Column(modifier = Modifier.fillMaxWidth(0.75f)) {
                                    Text(
                                        text = t("ইচ্ছাশক্তি রক্তদান ব্যাংক", "Ichchashakti Blood Bank"),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = t(
                                            "কেবল সম্মতি প্রদানকারী রক্তদাতাদের নম্বর এখানে প্রদর্শিত হয়।",
                                            "Only donors who consented to share contact info are listed."
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = districtFilter,
                            onValueChange = { districtFilter = it },
                            label = { Text(t("জেলা / ব্লক / গ্রাম দিয়ে খুঁজুন", "Search by District / Block / Village")) },
                            leadingIcon = { Icon(Icons.Filled.Search, null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("blood_district_search_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = selectedGroupFilter == "ALL",
                                onClick = { selectedGroupFilter = "ALL" },
                                label = { Text(t("সব গ্রুপ", "All")) },
                                modifier = Modifier.testTag("blood_filter_ALL")
                            )
                            NgoConstants.BLOOD_GROUPS.forEach { bg ->
                                FilterChip(
                                    selected = selectedGroupFilter == bg,
                                    onClick = { selectedGroupFilter = bg },
                                    label = { Text(bg, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.testTag("blood_filter_$bg")
                                )
                            }
                        }
                    }

                    if (filteredDonors.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Bloodtype,
                                title = t("কোনো রক্তদাতা পাওয়া যায়নি", "No matching blood donors found"),
                                subtitle = t(
                                    "অন্য রক্তের গ্রুপ বা জেলা দিয়ে খুঁজুন অথবা রক্তদাতা হিসেবে নিবন্ধন করুন।",
                                    "Try another blood group or district, or register as a blood donor."
                                )
                            )
                        }
                    } else {
                        items(filteredDonors, key = { it.id }) { donor ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, BloodCrimson.copy(alpha = 0.25f)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(48.dp),
                                            shape = CircleShape,
                                            color = BloodCrimson
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = donor.bloodGroup,
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(donor.donorName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${donor.village}, ${donor.block}, ${donor.district}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (donor.lastDonationDate.isNotBlank()) {
                                                Text(
                                                    "${t("শেষ রক্তদান", "Last donated")}: ${donor.lastDonationDate}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Surface(
                                            color = if (donor.available) Color(0xFFD8F3E5) else Color(0xFFFFF0D4),
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = if (donor.available) t("উপলব্ধ", "Available") else t("ব্যস্ত", "Unavailable"),
                                                color = if (donor.available) Color(0xFF0A5C36) else Color(0xFF9A4C00),
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = { openDialer(context, donor.mobileNumber) },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).testTag("call_donor_button")
                                        ) {
                                            Icon(Icons.Filled.Call, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(t("কল করুন", "Call Donor"))
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                openWhatsApp(
                                                    context,
                                                    donor.mobileNumber,
                                                    "Hello ${donor.donorName}, urgent ${donor.bloodGroup} blood inquiry via Ichchashakti NGO."
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).testTag("whatsapp_donor_button")
                                        ) {
                                            Icon(Icons.Filled.Chat, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(t("হোয়াটসঅ্যাপ", "WhatsApp"))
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
                if (myDonors.isNotEmpty()) {
                    item {
                        Text(
                            text = t("আমার রক্তদাতা প্রোফাইল", "My Donor Profile"),
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(myDonors, key = { it.id }) { my ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${my.donorName} (${my.bloodGroup})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusBadge(my.status)
                                }
                                Text("${my.village}, ${my.block}, ${my.district}", style = MaterialTheme.typography.bodySmall)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(t("রক্তদানের জন্য উপলব্ধ", "Available to donate"), style = MaterialTheme.typography.bodyMedium)
                                    Switch(
                                        checked = my.available,
                                        onCheckedChange = { newVal ->
                                            scope.launch {
                                                viewModel.memberFinanceRepo.updateBloodDonorAvailability(my.id, newVal, my.consentToShare)
                                            }
                                        }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(t("সার্চে ফোন নম্বর দেখানোর সম্মতি", "Consent to show contact in search"), style = MaterialTheme.typography.bodyMedium)
                                    Switch(
                                        checked = my.consentToShare,
                                        onCheckedChange = { newConsent ->
                                            scope.launch {
                                                viewModel.memberFinanceRepo.updateBloodDonorAvailability(my.id, my.available, newConsent)
                                            }
                                        }
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                if (my.status == "APPROVED") {
                                    Button(
                                        onClick = {
                                            val certFile = CardAndReceiptGenerator.generateBloodDonorCertificateFile(context, my, config)
                                            val code = my.id.takeLast(6).uppercase()
                                            CardAndReceiptGenerator.saveImageToGallery(context, certFile, "Ichchashakti_Blood_Cert_$code")
                                                .onSuccess {
                                                    Toast.makeText(
                                                        context,
                                                        tr(lang, "রক্তদান সার্টিফিকেট গ্যালারিতে ডাউনলোড হয়েছে!", "Blood Donation Certificate saved to Gallery!"),
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                                .onFailure {
                                                    CardAndReceiptGenerator.shareImageFile(context, certFile, tr(lang, "রক্তদান সার্টিফিকেট", "Blood Donation Certificate"))
                                                }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson, contentColor = Color.White),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("my_donor_cert_download_${my.id}")
                                    ) {
                                        Icon(Icons.Filled.Download, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(t("রক্তদান সার্টিফিকেট ডাউনলোড করুন", "Download Blood Donation Certificate"))
                                    }
                                } else {
                                    ApprovalRequiredDownloadNotice(
                                        status = my.status,
                                        docTypeBn = "রক্তদান সার্টিফিকেট",
                                        docTypeEn = "Blood Donation Certificate"
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = t("নতুন রক্তদাতা নিবন্ধন", "Register as a Blood Donor"),
                        style = MaterialTheme.typography.titleLarge,
                        color = BloodCrimson,
                        fontWeight = FontWeight.Bold
                    )
                }
                item {
                    OutlinedTextField(
                        value = donorName,
                        onValueChange = { donorName = it },
                        label = { Text(t("রক্তদাতার নাম *", "Donor Name *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("donor_name_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = donorMobile,
                        onValueChange = { donorMobile = it },
                        label = { Text(t("মোবাইল নম্বর *", "Mobile Number *")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("donor_mobile_input")
                    )
                }
                item {
                    Text(t("রক্তের গ্রুপ *", "Blood Group *"), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NgoConstants.BLOOD_GROUPS.forEach { bg ->
                            FilterChip(
                                selected = donorGroup == bg,
                                onClick = { donorGroup = bg },
                                label = { Text(bg, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = donorDistrict,
                            onValueChange = { donorDistrict = it },
                            label = { Text(t("জেলা *", "District *")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("donor_district_input")
                        )
                        OutlinedTextField(
                            value = donorBlock,
                            onValueChange = { donorBlock = it },
                            label = { Text(t("ব্লক *", "Block *")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("donor_block_input")
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = donorVillage,
                            onValueChange = { donorVillage = it },
                            label = { Text(t("গ্রাম *", "Village *")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("donor_village_input")
                        )
                        OutlinedTextField(
                            value = lastDonationDate,
                            onValueChange = { lastDonationDate = it },
                            label = { Text(t("শেষ রক্তদান (ঐচ্ছিক)", "Last Donation")) },
                            placeholder = { Text("YYYY-MM-DD") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(t("বর্তমানে রক্তদানের জন্য উপলব্ধ", "Currently Available to Donate"))
                        Switch(checked = available, onCheckedChange = { available = it })
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = consentToShare,
                                onCheckedChange = { consentToShare = it },
                                modifier = Modifier.testTag("donor_consent_checkbox")
                            )
                            Text(
                                text = t(
                                    "জরুরি রক্তের প্রয়োজনে আমার মোবাইল নম্বর সার্চে দেখানোর সম্মতি দিচ্ছি। (সম্মতি না দিলে নম্বর গোপন থাকবে।)",
                                    "I consent to share my contact number in blood donor search for emergencies. (Unchecked keeps your contact private.)"
                                ),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                if (!donorFeedback.isNullOrBlank()) {
                    item {
                        Text(donorFeedback!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                item {
                    Button(
                        onClick = {
                            val err = FormValidators.validateBloodDonorForm(
                                donorName, donorMobile, donorGroup, donorDistrict, donorBlock, donorVillage, lang
                            )
                            if (err != null) {
                                donorFeedback = err
                                return@Button
                            }
                            scope.launch {
                                donorBusy = true
                                val res = viewModel.memberFinanceRepo.registerBloodDonor(
                                    BloodDonor(
                                        donorName = donorName,
                                        mobileNumber = donorMobile,
                                        bloodGroup = donorGroup,
                                        district = donorDistrict,
                                        block = donorBlock,
                                        village = donorVillage,
                                        lastDonationDate = lastDonationDate,
                                        available = available,
                                        consentToShare = consentToShare
                                    )
                                )
                                donorBusy = false
                                res.onSuccess {
                                    donorFeedback = tr(
                                        lang,
                                        "রক্তদাতা হিসেবে নিবন্ধন সফল হয়েছে! অ্যাডমিন অনুমোদনের পর সার্টিফিকেট ট্যাব থেকে আপনার রক্তদান সার্টিফিকেট ডাউনলোড করতে পারবেন।",
                                        "Registered as a blood donor successfully! Once Admin approves, you can download your certificate from the Certificate tab."
                                    )
                                    donorName = ""; donorMobile = ""; donorDistrict = ""; donorBlock = ""; donorVillage = ""; lastDonationDate = ""
                                }.onFailure { donorFeedback = it.localizedMessage ?: "Failed" }
                            }
                        },
                        enabled = !donorBusy,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("donor_submit_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (donorBusy) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        else Text(t("রক্তদাতা নিবন্ধন সম্পন্ন করুন", "Register Blood Donor"))
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }

            2 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = t("যাচাইকৃত জরুরি রক্তের আবেদন", "Verified Emergency Blood Alerts"),
                        style = MaterialTheme.typography.titleMedium,
                        color = BloodCrimson,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (verifiedRequests.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Emergency,
                            title = t("কোনো সক্রিয় জরুরি আবেদন নেই", "No active verified emergency alerts"),
                            subtitle = t("অ্যাডমিন যাচাইকৃত জরুরি রক্তের আবেদন এখানে প্রদর্শিত হবে।", "Admin-verified emergency blood requests appear here.")
                        )
                    }
                } else {
                    items(verifiedRequests, key = { it.id }) { req ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF5F5)),
                            border = BorderStroke(1.dp, BloodCrimson.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${req.bloodGroup} • ${req.unitsNeeded} ${t("ইউনিট", "Units")}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BloodCrimson,
                                        fontWeight = FontWeight.Bold
                                    )
                                    StatusBadge(req.status)
                                }
                                Text("${t("রোগী", "Patient")}: ${req.patientName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("${req.hospitalName}, ${req.hospitalLocation}", style = MaterialTheme.typography.bodySmall)
                                Text("${t("তারিখ", "Emergency Date")}: ${req.emergencyDate}", style = MaterialTheme.typography.labelSmall)
                                if (req.details.isNotBlank()) {
                                    Text(req.details, style = MaterialTheme.typography.bodySmall)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { openDialer(context, req.contactNumber) },
                                        colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson, contentColor = Color.White),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Call, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(t("কল করুন", "Call"))
                                    }
                                    OutlinedButton(
                                        onClick = { openWhatsApp(context, req.contactNumber, "Regarding ${req.bloodGroup} blood request for ${req.patientName}") },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Chat, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(t("হোয়াটসঅ্যাপ", "WhatsApp"))
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = t("জরুরি রক্তের আবেদন জমা দিন", "Submit Emergency Blood Request"),
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                item {
                    OutlinedTextField(
                        value = patientName,
                        onValueChange = { patientName = it },
                        label = { Text(t("রোগীর নাম *", "Patient Name *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("blood_req_patient_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = hospitalName,
                        onValueChange = { hospitalName = it },
                        label = { Text(t("হাসপাতালের নাম *", "Hospital Name *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("blood_req_hospital_input")
                    )
                }
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NgoConstants.BLOOD_GROUPS.forEach { bg ->
                            FilterChip(
                                selected = reqGroup == bg,
                                onClick = { reqGroup = bg },
                                label = { Text(bg, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = unitsText,
                            onValueChange = { unitsText = it },
                            label = { Text(t("ইউনিট *", "Units *")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.4f)
                        )
                        OutlinedTextField(
                            value = emergencyDate,
                            onValueChange = { emergencyDate = it },
                            label = { Text(t("জরুরি তারিখ *", "Emergency Date *")) },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = hospitalLocation,
                        onValueChange = { hospitalLocation = it },
                        label = { Text(t("হাসপাতালের ঠিকানা / জেলা *", "Hospital Location *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = reqContact,
                        onValueChange = { reqContact = it },
                        label = { Text(t("যোগাযোগ নম্বর *", "Contact Number *")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = reqDetails,
                        onValueChange = { reqDetails = it },
                        label = { Text(t("অতিরিক্ত বিবরণ", "Request Details")) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (!reqFeedback.isNullOrBlank()) {
                    item {
                        Text(reqFeedback!!, color = MaterialTheme.colorScheme.primary)
                    }
                }
                item {
                    Button(
                        onClick = {
                            val err = FormValidators.validateBloodRequestForm(
                                patientName, hospitalName, reqGroup, unitsText, hospitalLocation, reqContact, emergencyDate, lang
                            )
                            if (err != null) {
                                reqFeedback = err
                                return@Button
                            }
                            scope.launch {
                                reqBusy = true
                                val res = viewModel.memberFinanceRepo.submitBloodRequest(
                                    BloodRequest(
                                        patientName = patientName,
                                        hospitalName = hospitalName,
                                        bloodGroup = reqGroup,
                                        unitsNeeded = unitsText.trim().toLong(),
                                        hospitalLocation = hospitalLocation,
                                        contactNumber = reqContact,
                                        emergencyDate = emergencyDate,
                                        details = reqDetails
                                    )
                                )
                                reqBusy = false
                                res.onSuccess {
                                    reqFeedback = tr(
                                        lang,
                                        "রক্তের আবেদন জমা হয়েছে। অ্যাডমিন যাচাইয়ের পর জরুরি সতর্কতা প্রকাশিত হবে।",
                                        "Blood request submitted. It will be broadcasted after Admin verification."
                                    )
                                    patientName = ""; hospitalName = ""; hospitalLocation = ""; reqContact = ""; reqDetails = ""
                                }.onFailure { reqFeedback = it.localizedMessage ?: "Failed" }
                            }
                        },
                        enabled = !reqBusy,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("blood_req_submit_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronSecondary, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (reqBusy) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        else Text(t("রক্তের আবেদন জমা দিন", "Submit Blood Request"))
                    }
                }

                if (myRequests.isNotEmpty()) {
                    item {
                        Text(t("আমার আবেদনসমূহ", "My Blood Requests"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    items(myRequests, key = { "my_${it.id}" }) { mr ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${mr.patientName} (${mr.bloodGroup}, ${mr.unitsNeeded}u)", fontWeight = FontWeight.Bold)
                                    Text("${mr.hospitalName} • ${mr.emergencyDate}", style = MaterialTheme.typography.bodySmall)
                                }
                                StatusBadge(mr.status)
                            }
                        }
                    }
                }
            }

            else -> {
                val displayDonors = remember(myDonors, certFoundDonor) {
                    val list = mutableListOf<BloodDonor>()
                    certFoundDonor?.let { list += it }
                    myDonors.forEach { d -> if (list.none { it.id == d.id }) list += d }
                    list
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        MobileNameLookupFormCard(
                            mobile = certMobile,
                            onMobileChange = { certMobile = it; certError = null; certNotFound = false },
                            fullName = certName,
                            onFullNameChange = { certName = it; certError = null; certNotFound = false },
                            isSearching = certBusy,
                            errorText = certError,
                            titleBn = "মোবাইল নম্বর ও নাম দিয়ে রক্তদান সার্টিফিকেট খুঁজুন",
                            titleEn = "Download Blood Donation Certificate by Mobile & Name",
                            onSearchClick = {
                                if (!FormValidators.validateMobile(certMobile)) {
                                    certError = tr(lang, "অনুগ্রহ করে ১০ সংখ্যার সঠিক মোবাইল নম্বর লিখুন।", "Please enter a valid 10-digit mobile number.")
                                    return@MobileNameLookupFormCard
                                }
                                if (certName.trim().length < 2) {
                                    certError = tr(lang, "অনুগ্রহ করে নিবন্ধিত রক্তদাতার পূর্ণ নাম লিখুন।", "Please enter the registered donor's full name.")
                                    return@MobileNameLookupFormCard
                                }
                                scope.launch {
                                    certBusy = true
                                    certError = null
                                    certNotFound = false
                                    val res = viewModel.lookupByMobileAndName(certMobile, certName)
                                    certFoundDonor = res.bloodDonor
                                    certNotFound = res.bloodDonor == null
                                    certBusy = false
                                    val foundDonor = res.bloodDonor
                                    if (foundDonor != null) {
                                        Toast.makeText(
                                            context,
                                            if (foundDonor.status == "APPROVED") {
                                                tr(lang, "রক্তদাতার তথ্য পাওয়া গেছে! এখন সার্টিফিকেট ডাউনলোড করুন।", "Donor found! You can now download your certificate.")
                                            } else {
                                                tr(lang, "রক্তদাতার তথ্য পাওয়া গেছে! অ্যাডমিন অনুমোদনের পর সার্টিফিকেট ডাউনলোড করা যাবে।", "Donor found! Certificate download unlocks after Admin approval.")
                                            },
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        )
                    }

                    if (certNotFound) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = t(
                                        "এই মোবাইল নম্বর ও নামে কোনো নিবন্ধিত রক্তদাতা পাওয়া যায়নি। রক্তদাতা নিবন্ধনের সময়ের সঠিক মোবাইল নম্বর ও নাম মিলিয়ে চেষ্টা করুন।",
                                        "No registered blood donor found for this mobile number and name. Please verify the exact details used during blood donor registration."
                                    ),
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    if (displayDonors.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.WorkspacePremium,
                                title = t("রক্তদান সার্টিফিকেট ডাউনলোড করুন", "Download Your Blood Donation Certificate"),
                                subtitle = t(
                                    "রক্তদাতা হিসেবে নিবন্ধন করুন অথবা উপরে মোবাইল নম্বর ও নাম দিয়ে আপনার অফিসিয়াল রক্তদান প্রশংসাপত্র ডাউনলোড করুন।",
                                    "Register as a blood donor or enter your registered Mobile Number & Name above to download your official Blood Donation Certificate."
                                )
                            )
                        }
                    } else {
                        items(displayDonors, key = { "cert_${it.id}" }) { donor ->
                            BloodDonorCertificateCard(
                                donor = donor,
                                config = config
                            )
                        }
                    }
                }
            }
        }
    }
}
