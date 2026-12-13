package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.model.IdGenerators
import com.example.data.model.UiState
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.t
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NgoLogoAvatar
import com.example.ui.components.openDialer
import com.example.ui.components.openExternalUrl
import com.example.ui.components.openWhatsApp
import com.example.ui.theme.BloodCrimson
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SaffronSecondary
import com.example.ui.viewmodel.NgoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    viewModel: NgoViewModel,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val personalState by viewModel.userNotifications.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcements.collectAsStateWithLifecycle()
    val bloodReqState by viewModel.verifiedBloodRequests.collectAsStateWithLifecycle()

    val personal = (personalState as? UiState.Success)?.data ?: emptyList()
    val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()
    val bloodAlerts = (bloodReqState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("বিজ্ঞপ্তি ও জরুরি বার্তা", "Notifications & Alerts")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = t("ফিরুন", "Back"))
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (personal.isEmpty() && announcements.isEmpty() && bloodAlerts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Notifications,
                        title = t("কোনো নতুন বিজ্ঞপ্তি নেই", "You're all caught up"),
                        subtitle = t(
                            "সদস্যপদ অনুমোদন, অনুদান যাচাই, রক্তের জরুরি সতর্কতা এবং সংস্থার ঘোষণা এখানে দেখা যাবে।",
                            "Membership approvals, donation verifications, blood alerts, and NGO notices will appear here."
                        )
                    )
                }
            }

            if (personal.isNotEmpty()) {
                item {
                    Text(t("আপনার আপডেটসমূহ", "Your Updates"), style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                }
                items(personal, key = { "u_${it.id}" }) { n ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (!n.read) viewModel.markNotificationRead(n.id) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (n.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = if (n.read) 0.2f else 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (lang == AppLanguage.BENGALI && n.titleBn.isNotBlank()) n.titleBn else n.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!n.read) {
                                    Text(t("নতুন", "NEW"), style = MaterialTheme.typography.labelSmall, color = SaffronSecondary, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (lang == AppLanguage.BENGALI && n.messageBn.isNotBlank()) n.messageBn else n.message,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = IdGenerators.formatTimestamp(n.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (bloodAlerts.isNotEmpty()) {
                item {
                    Text(t("জরুরি রক্তের সতর্কতা", "Blood Emergency Alerts"), style = MaterialTheme.typography.titleMedium, color = BloodCrimson, fontWeight = FontWeight.Bold)
                }
                items(bloodAlerts, key = { "b_${it.id}" }) { br ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF5F5)),
                        border = BorderStroke(1.dp, BloodCrimson.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Emergency, null, tint = BloodCrimson)
                            Column {
                                Text("${br.bloodGroup} (${br.unitsNeeded}u) — ${br.patientName}", fontWeight = FontWeight.Bold, color = BloodCrimson)
                                Text("${br.hospitalName}, ${br.hospitalLocation} • ${br.contactNumber}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            if (announcements.isNotEmpty()) {
                item {
                    Text(t("সংস্থার বিজ্ঞপ্তি", "NGO Announcements"), style = MaterialTheme.typography.titleMedium, color = SaffronSecondary, fontWeight = FontWeight.Bold)
                }
                items(announcements, key = { "a_${it.id}" }) { ann ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Campaign, null, tint = SaffronSecondary)
                            Column {
                                Text(
                                    text = if (lang == AppLanguage.BENGALI && ann.titleBn.isNotBlank()) ann.titleBn else ann.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (lang == AppLanguage.BENGALI && ann.bodyBn.isNotBlank()) ann.bodyBn else ann.body,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(IdGenerators.formatTimestamp(ann.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: NgoViewModel,
    language: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onOpenAdminLogin: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val config by viewModel.ngoConfig.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

    var dialogTitle by remember { mutableStateOf<String?>(null) }
    var dialogBody by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("সেটিংস ও সংস্থা তথ্য", "Settings & NGO Info")) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = t("ফিরুন", "Back"))
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        // NGO Branding Header
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    NgoLogoAvatar(logoDataUrl = config.logoDataUrl, size = 56.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = config.ngoNameBn,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        if (config.registrationNumber.isNotBlank()) {
                            Text(
                                text = "${t("রেজি. নং", "Reg. No")}: ${config.registrationNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFE0B2),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (isAdmin && viewModel.currentUserPhone.isNotBlank()) {
                            Text(
                                text = viewModel.currentUserPhone,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Surface(
                                color = SaffronSecondary,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                Text(
                                    text = t("অ্যাডমিন অ্যাকাউন্ট", "Verified Admin"),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        } else {
                            Text(
                                text = t("সমাজকল্যাণ ও মানবসেবা সংস্থা", "Social Welfare & Community Service NGO"),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // Secure Admin Panel Entry (when already authenticated as Admin)
        if (isAdmin) {
            item {
                Button(
                    onClick = onOpenAdminPanel,
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronSecondary, contentColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("settings_open_admin_panel_button")
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, null, Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = t("অ্যাডমিন ড্যাশবোর্ড খুলুন (এক্সেল এক্সপোর্ট ও নিয়ন্ত্রণ)", "Open Secure Admin Panel & Excel Exports"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // Language Switch Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Language, null, tint = EmeraldPrimary)
                        Text(t("ভাষা নির্বাচন করুন", "App Language"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (language == AppLanguage.BENGALI) {
                            Button(
                                onClick = { onSelectLanguage(AppLanguage.BENGALI) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                                modifier = Modifier.weight(1f).testTag("lang_select_bn")
                            ) { Text("বাংলা") }
                            OutlinedButton(
                                onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                                modifier = Modifier.weight(1f).testTag("lang_select_en")
                            ) { Text("English") }
                        } else {
                            OutlinedButton(
                                onClick = { onSelectLanguage(AppLanguage.BENGALI) },
                                modifier = Modifier.weight(1f).testTag("lang_select_bn")
                            ) { Text("বাংলা") }
                            Button(
                                onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                                modifier = Modifier.weight(1f).testTag("lang_select_en")
                            ) { Text("English") }
                        }
                    }
                }
            }
        }

        // NGO Info & Legal Rows
        item {
            SettingsActionRow(
                icon = Icons.Filled.Info,
                title = t("আমাদের সম্পর্কে", "About Us"),
                subtitle = t("ইচ্ছাশক্তি সংস্থার লক্ষ্য ও পরিচিতি", "Mission, vision & organization details"),
                onClick = {
                    dialogTitle = if (lang == AppLanguage.BENGALI) "আমাদের সম্পর্কে" else "About Us"
                    dialogBody = if (lang == AppLanguage.BENGALI) {
                        val regLine = if (config.registrationNumber.isNotBlank()) "সরকারি রেজিস্ট্রেশন নম্বর: ${config.registrationNumber}\n\n" else ""
                        "$regLine${config.aboutBn}\n\nলক্ষ্য:\n${config.missionBn}\n\nদৃষ্টিভঙ্গি:\n${config.visionBn}"
                    } else {
                        val regLine = if (config.registrationNumber.isNotBlank()) "Registration No: ${config.registrationNumber}\n\n" else ""
                        "$regLine${config.aboutEn}\n\nMission:\n${config.missionEn}\n\nVision:\n${config.visionEn}"
                    }
                }
            )
        }
        item {
            SettingsActionRow(
                icon = Icons.Filled.Policy,
                title = t("গোপনীয়তা নীতি", "Privacy Policy"),
                subtitle = t("ব্যক্তিগত তথ্য সুরক্ষা নীতি", "How we protect member and donor records"),
                onClick = {
                    dialogTitle = if (lang == AppLanguage.BENGALI) "গোপনীয়তা নীতি" else "Privacy Policy"
                    dialogBody = if (lang == AppLanguage.BENGALI) config.privacyPolicyBn else config.privacyPolicyEn
                }
            )
        }
        item {
            SettingsActionRow(
                icon = Icons.Filled.Description,
                title = t("শর্তাবলী", "Terms & Conditions"),
                subtitle = t("সদস্যপদ ও অনুদানের নিয়মাবলী", "Membership & donation rules"),
                onClick = {
                    dialogTitle = if (lang == AppLanguage.BENGALI) "শর্তাবলী" else "Terms & Conditions"
                    dialogBody = if (lang == AppLanguage.BENGALI) config.termsBn else config.termsEn
                }
            )
        }

        // Contact & Social Links
        item {
            SettingsActionRow(
                icon = Icons.Filled.Call,
                title = t("এনজিও যোগাযোগ", "NGO Contact Details"),
                subtitle = config.emergencyPhone.ifBlank { t("হেল্পলাইন কল করুন", "Call NGO helpline") },
                onClick = { openDialer(context, config.emergencyPhone) }
            )
        }
        item {
            SettingsActionRow(
                icon = Icons.Filled.Chat,
                title = t("হোয়াটসঅ্যাপ সাপোর্ট", "WhatsApp Support"),
                subtitle = config.whatsappNumber.ifBlank { t("হোয়াটসঅ্যাপে যোগাযোগ করুন", "Message Ichchashakti on WhatsApp") },
                onClick = { openWhatsApp(context, config.whatsappNumber.ifBlank { config.emergencyPhone }, "Hello Ichchashakti Support") }
            )
        }
        item {
            SettingsActionRow(
                icon = Icons.Filled.Share,
                title = t("ফেসবুক পেজ", "Facebook Page"),
                subtitle = config.facebookUrl.ifBlank { t("অ্যাডমিন প্যানেল থেকে যুক্ত করুন", "Not configured yet") },
                onClick = { openExternalUrl(context, config.facebookUrl) }
            )
        }
        item {
            SettingsActionRow(
                icon = Icons.Filled.Public,
                title = t("অফিশিয়াল ওয়েবসাইট", "Website Link"),
                subtitle = config.websiteUrl.ifBlank { t("অ্যাডমিন প্যানেল থেকে যুক্ত করুন", "Not configured yet") },
                onClick = { openExternalUrl(context, config.websiteUrl) }
            )
        }

        // App Version & Admin Login / Logout
        item {
            Text(
                text = "${t("অ্যাপ সংস্করণ", "App Version")}: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(10.dp))
            if (isAdmin) {
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("settings_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(8.dp))
                    Text(t("অ্যাডমিন লগআউট করুন", "Admin Logout"), color = MaterialTheme.colorScheme.error)
                }
            } else {
                OutlinedButton(
                    onClick = onOpenAdminLogin,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("settings_admin_login_button")
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(t("অ্যাডমিন লগইন (মোবাইল OTP)", "Admin Login (Mobile OTP)"), color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    }

    if (dialogTitle != null && dialogBody != null) {
        AlertDialog(
            onDismissRequest = { dialogTitle = null; dialogBody = null },
            title = { Text(dialogTitle!!) },
            text = { Text(dialogBody!!) },
            confirmButton = {
                TextButton(onClick = { dialogTitle = null; dialogBody = null }) {
                    Text(t("বন্ধ করুন", "Close"))
                }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
