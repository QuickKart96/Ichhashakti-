package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.IdGenerators
import com.example.data.model.Member
import com.example.data.model.UiState
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.announcementTypeLabel
import com.example.i18n.eventCategoryLabel
import com.example.i18n.t
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.MemberEditDialog
import com.example.ui.components.NgoLogoAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.TricolorAccentBar
import com.example.ui.components.openDialer
import com.example.ui.components.openWhatsApp
import com.example.ui.theme.BloodCrimson
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MetricSansFont
import com.example.ui.theme.SaffronSecondary
import com.example.ui.viewmodel.NgoViewModel
import java.text.NumberFormat
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: NgoViewModel,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onNavigateMember: () -> Unit,
    onNavigateDonate: () -> Unit,
    onNavigateBlood: () -> Unit,
    onNavigateCommunity: (Int) -> Unit,
    onNavigateNotifications: () -> Unit,
    onNavigateAdmin: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateLookup: () -> Unit = {}
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val config by viewModel.ngoConfig.collectAsStateWithLifecycle()
    val stats by viewModel.ngoStats.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcements.collectAsStateWithLifecycle()
    val eventsState by viewModel.events.collectAsStateWithLifecycle()
    val userNotifsState by viewModel.userNotifications.collectAsStateWithLifecycle()
    val myMembersState by viewModel.myMembers.collectAsStateWithLifecycle()

    val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()
    val upcomingEvents = ((eventsState as? UiState.Success)?.data ?: emptyList()).filter { it.status == "UPCOMING" }
    val unreadNotifs = ((userNotifsState as? UiState.Success)?.data ?: emptyList()).count { !it.read }
    val editableMember = ((myMembersState as? UiState.Success)?.data ?: emptyList()).firstOrNull { it.editAllowed }
    var homeEditTarget by remember { mutableStateOf<Member?>(null) }
    val inrFormat = NumberFormat.getNumberInstance(Locale("en", "IN"))

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top Branded Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    NgoLogoAvatar(logoDataUrl = config.logoDataUrl, size = 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = config.ngoNameBn,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (config.registrationNumber.isNotBlank()) {
                            Text(
                                text = "${t("রেজি. নং", "Reg. No")}: ${config.registrationNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SaffronSecondary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LanguageTogglePill(language = language, onToggle = onToggleLanguage)
                    IconButton(
                        onClick = onNavigateNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifs > 0) {
                                    Badge(containerColor = BloodCrimson) {
                                        Text(unreadNotifs.toString(), color = Color.White)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = t("বিজ্ঞপ্তি", "Notifications"),
                                tint = EmeraldPrimary
                            )
                        }
                    }
                    if (isAdmin) {
                        IconButton(
                            onClick = onNavigateAdmin,
                            modifier = Modifier.testTag("home_admin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = t("অ্যাডমিন প্যানেল", "Admin Panel"),
                                tint = SaffronSecondary
                            )
                        }
                    }
                    IconButton(
                        onClick = onNavigateSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = t("সেটিংস", "Settings"),
                            tint = EmeraldPrimary
                        )
                    }
                }
            }
        }

        if (editableMember != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = EmeraldPrimary.copy(alpha = 0.10f)),
                    border = BorderStroke(1.5.dp, EmeraldPrimary),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.LockOpen, contentDescription = null, tint = EmeraldPrimary)
                            Text(
                                text = t("অ্যাডমিন আপনার ফর্ম ও ফটো এডিট খুলে দিয়েছেন", "Admin Unlocked Your Form & Photo Edit"),
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = t(
                                "${editableMember.fullName} (${editableMember.membershipId}) — এখনই আপনার ভুল তথ্য বা ছবি সংশোধন করে সংরক্ষণ করুন।",
                                "${editableMember.fullName} (${editableMember.membershipId}) — update your photo or registration details right now."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Button(
                            onClick = { homeEditTarget = editableMember },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("home_edit_member_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t("এখনই ফর্ম ও ফটো সংশোধন করুন", "Edit Form & Photo Now"))
                        }
                    }
                }
            }
        }

        // 2. Hero Welcome Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_ngo_hero_banner_1797108512248),
                        contentDescription = "Ichchashakti Hero Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        EmeraldPrimary.copy(alpha = 0.92f),
                                        EmeraldPrimary.copy(alpha = 0.62f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.fillMaxWidth(0.78f)) {
                            Surface(
                                color = SaffronSecondary,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = t("সমাজকল্যাণ সংস্থা", "SOCIAL WELFARE NGO"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (lang == AppLanguage.BENGALI) config.welcomeMessageBn else config.welcomeMessageEn,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onNavigateMember,
                                colors = ButtonDefaults.buttonColors(containerColor = SaffronSecondary, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("hero_join_member_button")
                            ) {
                                Text(t("সদস্য হোন", "Join Member"), style = MaterialTheme.typography.labelMedium)
                            }
                            FilledTonalButton(
                                onClick = onNavigateDonate,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("hero_donate_button")
                            ) {
                                Text(t("অনুদান দিন", "Donate Now"), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // 3. Live Impact Statistics (4 Cards)
        item {
            SectionHeader(
                title = t("আমাদের প্রভাব", "Our Community Impact"),
                subtitle = t("লাইভ ফায়ারবেস পরিসংখ্যান", "Live NGO statistics")
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    icon = Icons.Filled.Groups,
                    value = stats.totalMembers.toString(),
                    label = t("মোট সদস্য", "Registered Members"),
                    accent = EmeraldPrimary,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    icon = Icons.Filled.Bloodtype,
                    value = stats.totalBloodDonors.toString(),
                    label = t("রক্তদাতা", "Blood Donors"),
                    accent = BloodCrimson,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    icon = Icons.Filled.Handshake,
                    value = stats.totalVolunteers.toString(),
                    label = t("স্বেচ্ছাসেবক", "Volunteers"),
                    accent = SaffronSecondary,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    icon = Icons.Filled.VolunteerActivism,
                    value = "₹${inrFormat.format(stats.totalDonationsAmount.toLong())}",
                    label = t("মোট অনুদান", "Total Donations"),
                    accent = EmeraldPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Quick Services Grid
        item {
            SectionHeader(
                title = t("দ্রুত পরিষেবা", "Quick Services"),
                subtitle = t("এক ক্লিকে সকল সেবা গ্রহণ করুন", "Access NGO services easily")
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickServiceTile(
                    icon = Icons.Filled.Badge,
                    label = t("সদস্য নিবন্ধন", "Membership"),
                    tint = EmeraldPrimary,
                    onClick = onNavigateMember,
                    testTag = "quick_member_card",
                    modifier = Modifier.weight(1f)
                )
                QuickServiceTile(
                    icon = Icons.Filled.VolunteerActivism,
                    label = t("অনুদান ও রসিদ", "Donations"),
                    tint = SaffronSecondary,
                    onClick = onNavigateDonate,
                    testTag = "quick_donate_card",
                    modifier = Modifier.weight(1f)
                )
                QuickServiceTile(
                    icon = Icons.Filled.Bloodtype,
                    label = t("রক্তদান ব্যাংক", "Blood Bank"),
                    tint = BloodCrimson,
                    onClick = onNavigateBlood,
                    testTag = "quick_blood_card",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickServiceTile(
                    icon = Icons.Filled.Event,
                    label = t("অনুষ্ঠান ও গ্যালারি", "Events"),
                    tint = EmeraldPrimary,
                    onClick = { onNavigateCommunity(0) },
                    testTag = "quick_events_card",
                    modifier = Modifier.weight(1f)
                )
                QuickServiceTile(
                    icon = Icons.Filled.Handshake,
                    label = t("স্বেচ্ছাসেবক", "Volunteer"),
                    tint = SaffronSecondary,
                    onClick = { onNavigateCommunity(1) },
                    testTag = "quick_volunteer_card",
                    modifier = Modifier.weight(1f)
                )
                QuickServiceTile(
                    icon = Icons.Filled.SupportAgent,
                    label = t("সাহায্য ও অভিযোগ", "Help Desk"),
                    tint = EmeraldPrimary,
                    onClick = { onNavigateCommunity(2) },
                    testTag = "quick_help_card",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateLookup)
                    .testTag("home_lookup_card_receipt_button"),
                colors = CardDefaults.cardColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = CircleShape,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = t("কার্ড, রসিদ ও রক্তদান সার্টিফিকেট", "ID Card, Receipt & Blood Certificate"),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = t(
                                    "শুধুমাত্র মোবাইল নম্বর ও নাম দিয়ে অটোমেটিক ডাউনলোড করুন",
                                    "Auto-fetch & download using Mobile Number & Name"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD0F0DF)
                            )
                        }
                    }
                    Surface(
                        color = SaffronSecondary,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = t("খুঁজুন", "Find"),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 5. About Our NGO, Mission & Vision
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = t("আমাদের সম্পর্কে", "About Our NGO"),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    TricolorAccentBar(modifier = Modifier.width(72.dp))
                    if (config.registrationNumber.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${t("সরকারি নিবন্ধিত সংস্থা • রেজি. নং", "Registered NGO • Reg. No")}: ${config.registrationNumber}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (lang == AppLanguage.BENGALI) config.aboutBn else config.aboutEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = t("আমাদের লক্ষ্য", "Our Mission"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (lang == AppLanguage.BENGALI) config.missionBn else config.missionEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = t("আমাদের দৃষ্টিভঙ্গি", "Our Vision"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SaffronSecondary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (lang == AppLanguage.BENGALI) config.visionBn else config.visionEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Latest News & Announcements
        item {
            SectionHeader(
                title = t("সর্বশেষ সংবাদ ও ঘোষণা", "Latest News & Announcements"),
                actionLabel = t("সব দেখুন", "View All"),
                onAction = onNavigateNotifications
            )
            Spacer(Modifier.height(8.dp))
            if (announcements.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.Campaign,
                    title = t("এখনো কোনো ঘোষণা নেই", "No announcements yet"),
                    subtitle = t("নতুন সংবাদ ও বিজ্ঞপ্তি এখানে প্রকাশিত হবে।", "New NGO news and notices posted by Admin will appear here.")
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    announcements.take(3).forEach { ann ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = if (ann.type == "BLOOD_ALERT") BloodCrimson.copy(alpha = 0.14f) else MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = announcementTypeLabel(ann.type, lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (ann.type == "BLOOD_ALERT") BloodCrimson else SaffronSecondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = IdGenerators.formatTimestamp(ann.createdAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (lang == AppLanguage.BENGALI && ann.titleBn.isNotBlank()) ann.titleBn else ann.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (lang == AppLanguage.BENGALI && ann.bodyBn.isNotBlank()) ann.bodyBn else ann.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Upcoming Events
        item {
            SectionHeader(
                title = t("আসন্ন কর্মসূচি ও অনুষ্ঠান", "Upcoming Events"),
                actionLabel = t("সব অনুষ্ঠান", "All Events"),
                onAction = { onNavigateCommunity(0) }
            )
            Spacer(Modifier.height(8.dp))
            if (upcomingEvents.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.Event,
                    title = t("কোনো আসন্ন অনুষ্ঠান নেই", "No upcoming events yet"),
                    subtitle = t("নতুন শিবির ও কর্মসূচি যোগ হলে এখানে দেখতে পাবেন।", "Upcoming camps and social programs will appear here.")
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    upcomingEvents.take(3).forEach { ev ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateCommunity(0) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = eventCategoryLabel(ev.category, lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SaffronSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (lang == AppLanguage.BENGALI && ev.titleBn.isNotBlank()) ev.titleBn else ev.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.CalendarMonth, null, Modifier.size(15.dp), tint = EmeraldPrimary)
                                        Spacer(Modifier.width(4.dp))
                                        Text(ev.eventDate, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.LocationOn, null, Modifier.size(15.dp), tint = SaffronSecondary)
                                        Spacer(Modifier.width(4.dp))
                                        Text(ev.location, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8. Emergency Contact Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = t("জরুরি যোগাযোগ হেল্পলাইন", "Emergency NGO Contact"),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (config.emergencyPhone.isNotBlank()) {
                            "${t("হেল্পলাইন", "Helpline")}: ${config.emergencyPhone}"
                        } else {
                            t("অ্যাডমিন প্যানেল থেকে জরুরি ফোন ও হোয়াটসঅ্যাপ নম্বর সেট করুন।", "Configure official emergency phone & WhatsApp from Admin Panel.")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    if (config.officeAddress.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = config.officeAddress,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { openDialer(context, config.emergencyPhone) },
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronSecondary, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("emergency_call_button")
                        ) {
                            Icon(Icons.Filled.Call, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t("কল করুন", "Call Now"))
                        }
                        OutlinedButton(
                            onClick = { openWhatsApp(context, config.whatsappNumber.ifBlank { config.emergencyPhone }, "Hello Ichchashakti NGO") },
                            border = BorderStroke(1.dp, Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("emergency_whatsapp_button")
                        ) {
                            Icon(Icons.Filled.Chat, null, Modifier.size(18.dp), tint = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Text(t("হোয়াটসঅ্যাপ", "WhatsApp"), color = Color.White)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    val targetEdit = homeEditTarget
    if (targetEdit != null) {
        MemberEditDialog(
            member = targetEdit,
            viewModel = viewModel,
            asAdmin = false,
            onDismiss = { homeEditTarget = null },
            onSaved = { homeEditTarget = null }
        )
    }
}

@Composable
private fun StatTile(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = CircleShape,
                color = accent.copy(alpha = 0.14f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MetricSansFont),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickServiceTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(12.dp),
                color = tint.copy(alpha = 0.13f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
