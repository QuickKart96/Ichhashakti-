package com.example.ui.screens.admin

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TableChart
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
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UiState
import com.example.i18n.LocalAppLanguage
import com.example.i18n.t
import com.example.i18n.tr
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MetricSansFont
import com.example.ui.theme.SaffronSecondary
import com.example.ui.viewmodel.NgoViewModel
import com.example.util.CardAndReceiptGenerator
import com.example.util.XlsxExporter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    viewModel: NgoViewModel,
    onBack: () -> Unit
) {
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("অ্যাডমিন কন্ট্রোল প্যানেল", "Admin Control Panel"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = t("ফিরুন", "Back"))
                    }
                }
            )
        }
    ) { innerPadding ->
        if (!isAdmin) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                EmptyStateCard(
                    icon = Icons.Filled.Lock,
                    title = t("অ্যাডমিন অনুমতি প্রয়োজন", "Admin Access Restricted"),
                    subtitle = t(
                        "এই ড্যাশবোর্ড কেবল অনুমোদিত ইচ্ছাশক্তি অ্যাডমিনদের জন্য সংরক্ষিত।",
                        "This dashboard is strictly protected by Firebase Authentication and Firestore Security Rules."
                    )
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(t("ড্যাশবোর্ড ও এক্সেল", "Overview & Excel")) }, modifier = Modifier.testTag("admin_tab_overview"))
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(t("সদস্যবৃন্দ", "Members")) }, modifier = Modifier.testTag("admin_tab_members"))
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(t("অনুদান ও ব্যয়", "Donations")) }, modifier = Modifier.testTag("admin_tab_donations"))
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text(t("রক্তদান", "Blood")) }, modifier = Modifier.testTag("admin_tab_blood"))
                Tab(selected = selectedTab == 4, onClick = { selectedTab = 4 }, text = { Text(t("স্বেচ্ছাসেবক ও সাহায্য", "Vol & Help")) }, modifier = Modifier.testTag("admin_tab_vol_help"))
                Tab(selected = selectedTab == 5, onClick = { selectedTab = 5 }, text = { Text(t("অনুষ্ঠান ও সংবাদ", "Events & News")) }, modifier = Modifier.testTag("admin_tab_events"))
                Tab(selected = selectedTab == 6, onClick = { selectedTab = 6 }, text = { Text(t("লোগো, QR ও সেটিংস", "Logo, QR & Config")) }, modifier = Modifier.testTag("admin_tab_config"))
            }

            when (selectedTab) {
                0 -> AdminOverviewAndExportTab(viewModel)
                1 -> AdminMembersTab(viewModel)
                2 -> AdminDonationsAndExpensesTab(viewModel)
                3 -> AdminBloodTab(viewModel)
                4 -> AdminVolunteersAndHelpTab(viewModel)
                5 -> AdminEventsAndNewsTab(viewModel)
                else -> AdminBrandingConfigTab(viewModel)
            }
        }
    }
}

@Composable
private fun AdminOverviewAndExportTab(viewModel: NgoViewModel) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val members by viewModel.allMembers.collectAsStateWithLifecycle()
    val donations by viewModel.allDonations.collectAsStateWithLifecycle()
    val donors by viewModel.allBloodDonors.collectAsStateWithLifecycle()
    val bloodReqs by viewModel.allBloodRequests.collectAsStateWithLifecycle()
    val volunteers by viewModel.allVolunteers.collectAsStateWithLifecycle()
    val eventRegs by viewModel.allEventRegistrations.collectAsStateWithLifecycle()
    val helpReqs by viewModel.allHelpRequests.collectAsStateWithLifecycle()
    val expensesState by viewModel.expenses.collectAsStateWithLifecycle()
    val config by viewModel.ngoConfig.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()

    val verifiedDonationsSum = donations.filter { it.status == "VERIFIED" }.sumOf { it.amount }
    val pendingMembers = members.count { it.status == "PENDING" }
    val pendingDonations = donations.count { it.status == "PENDING" }
    val expensesSum = ((expensesState as? UiState.Success)?.data ?: emptyList()).sumOf { it.amount }

    fun exportTable(
        baseName: String,
        title: String,
        table: Pair<List<String>, List<List<String>>>,
        asCsv: Boolean = false
    ) {
        val (headers, rows) = table
        val bytes = if (asCsv) {
            XlsxExporter.buildCsvBytes(headers, rows)
        } else {
            XlsxExporter.buildXlsxBytes(title, headers, rows)
        }
        val ext = if (asCsv) "csv" else "xlsx"
        val mime = if (asCsv) XlsxExporter.MIME_CSV else XlsxExporter.MIME_XLSX
        val file = XlsxExporter.writeExportFile(context, baseName, ext, bytes)
        XlsxExporter.shareExportedFile(context, file, mime, "Export $title (.$ext)")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(t("লাইভ এনজিও পরিসংখ্যান", "Live Admin Statistics"), style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        AdminMiniMetric(t("মোট সদস্য", "Members"), "${members.size} ($pendingMembers ${t("পেন্ডিং", "pending")})")
                        AdminMiniMetric(t("রক্তদাতা", "Donors"), donors.size.toString())
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        AdminMiniMetric(t("স্বেচ্ছাসেবক", "Volunteers"), volunteers.size.toString())
                        AdminMiniMetric(t("যাচাইকৃত অনুদান", "Verified ₹"), "₹${verifiedDonationsSum.toLong()} ($pendingDonations ${t("পেন্ডিং", "pend")})")
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        AdminMiniMetric(t("মোট ব্যয়", "Expenses"), "₹${expensesSum.toLong()}")
                        AdminMiniMetric(t("সাহায্য আবেদন", "Help / Blood Req"), "${helpReqs.size} / ${bloodReqs.size}")
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            viewModel.syncLiveStatsToCloud { res ->
                                val msg = if (res.isSuccess) {
                                    tr(lang, "হোম পেজের পরিসংখ্যান সিঙ্ক হয়েছে!", "Home statistics synced to Firestore!")
                                } else {
                                    res.exceptionOrNull()?.localizedMessage ?: "Sync failed"
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronSecondary, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().testTag("admin_sync_stats_button")
                    ) {
                        Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(t("হোম পেজ পরিসংখ্যান সিঙ্ক করুন", "Sync Public Home Statistics"))
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.TableChart, null, tint = EmeraldPrimary)
                Text(t("এক-ক্লিক এক্সেল (.xlsx) ও CSV এক্সপোর্ট", "One-Click Excel (.xlsx) & CSV Database Export"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }

        item {
            ExportDatasetCard(
                title = t("সদস্য তালিকা (Member Registration)", "Member Registration List"),
                count = members.size,
                onExportXlsx = { exportTable("Ichchashakti_Members", "Members", XlsxExporter.membersTable(members), false) },
                onExportCsv = { exportTable("Ichchashakti_Members", "Members", XlsxExporter.membersTable(members), true) },
                onPrint = {
                    val (h, r) = XlsxExporter.membersTable(members)
                    CardAndReceiptGenerator.printHtmlReport(context, "Members Report", h, r, config.registrationNumber)
                },
                testTagPrefix = "export_members"
            )
        }
        item {
            ExportDatasetCard(
                title = t("রক্তদাতা তালিকা (Blood Donors)", "Blood Donor Registration List"),
                count = donors.size,
                onExportXlsx = { exportTable("Ichchashakti_BloodDonors", "Blood Donors", XlsxExporter.bloodDonorsTable(donors), false) },
                onExportCsv = { exportTable("Ichchashakti_BloodDonors", "Blood Donors", XlsxExporter.bloodDonorsTable(donors), true) },
                onPrint = {
                    val (h, r) = XlsxExporter.bloodDonorsTable(donors)
                    CardAndReceiptGenerator.printHtmlReport(context, "Blood Donors Report", h, r, config.registrationNumber)
                },
                testTagPrefix = "export_donors"
            )
        }
        item {
            ExportDatasetCard(
                title = t("স্বেচ্ছাসেবক তালিকা (Volunteers)", "Volunteer Registration List"),
                count = volunteers.size,
                onExportXlsx = { exportTable("Ichchashakti_Volunteers", "Volunteers", XlsxExporter.volunteersTable(volunteers), false) },
                onExportCsv = { exportTable("Ichchashakti_Volunteers", "Volunteers", XlsxExporter.volunteersTable(volunteers), true) },
                onPrint = {
                    val (h, r) = XlsxExporter.volunteersTable(volunteers)
                    CardAndReceiptGenerator.printHtmlReport(context, "Volunteers Report", h, r, config.registrationNumber)
                },
                testTagPrefix = "export_volunteers"
            )
        }
        item {
            ExportDatasetCard(
                title = t("অনুদান রিপোর্ট (Donation Records)", "Donation Records Report"),
                count = donations.size,
                onExportXlsx = { exportTable("Ichchashakti_Donations", "Donations", XlsxExporter.donationsTable(donations), false) },
                onExportCsv = { exportTable("Ichchashakti_Donations", "Donations", XlsxExporter.donationsTable(donations), true) },
                onPrint = {
                    val (h, r) = XlsxExporter.donationsTable(donations)
                    CardAndReceiptGenerator.printHtmlReport(context, "Donations Report", h, r, config.registrationNumber)
                },
                testTagPrefix = "export_donations"
            )
        }
        item {
            ExportDatasetCard(
                title = t("জরুরি রক্তের আবেদন (Blood Requests)", "Emergency Blood Requests"),
                count = bloodReqs.size,
                onExportXlsx = { exportTable("Ichchashakti_BloodRequests", "Blood Requests", XlsxExporter.bloodRequestsTable(bloodReqs), false) },
                onExportCsv = { exportTable("Ichchashakti_BloodRequests", "Blood Requests", XlsxExporter.bloodRequestsTable(bloodReqs), true) },
                onPrint = {
                    val (h, r) = XlsxExporter.bloodRequestsTable(bloodReqs)
                    CardAndReceiptGenerator.printHtmlReport(context, "Blood Requests Report", h, r, config.registrationNumber)
                },
                testTagPrefix = "export_blood_requests"
            )
        }
        item {
            ExportDatasetCard(
                title = t("অনুষ্ঠান নিবন্ধন (Event Registrations)", "Event Registrations"),
                count = eventRegs.size,
                onExportXlsx = { exportTable("Ichchashakti_EventRegistrations", "Event Registrations", XlsxExporter.eventRegistrationsTable(eventRegs), false) },
                onExportCsv = { exportTable("Ichchashakti_EventRegistrations", "Event Registrations", XlsxExporter.eventRegistrationsTable(eventRegs), true) },
                onPrint = {
                    val (h, r) = XlsxExporter.eventRegistrationsTable(eventRegs)
                    CardAndReceiptGenerator.printHtmlReport(context, "Event Registrations", h, r, config.registrationNumber)
                },
                testTagPrefix = "export_event_regs"
            )
        }
        item {
            ExportDatasetCard(
                title = t("সাহায্য ও অভিযোগ (Help Requests)", "Help & Support Requests"),
                count = helpReqs.size,
                onExportXlsx = { exportTable("Ichchashakti_HelpRequests", "Help Requests", XlsxExporter.helpRequestsTable(helpReqs), false) },
                onExportCsv = { exportTable("Ichchashakti_HelpRequests", "Help Requests", XlsxExporter.helpRequestsTable(helpReqs), true) },
                onPrint = {
                    val (h, r) = XlsxExporter.helpRequestsTable(helpReqs)
                    CardAndReceiptGenerator.printHtmlReport(context, "Help Requests Report", h, r, config.registrationNumber)
                },
                testTagPrefix = "export_help_requests"
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AdminMiniMetric(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = MetricSansFont), color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ExportDatasetCard(
    title: String,
    count: Int,
    onExportXlsx: () -> Unit,
    onExportCsv: () -> Unit,
    onPrint: () -> Unit,
    testTagPrefix: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("$count ${t("রেকর্ড", "rows")}", style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onExportXlsx,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).testTag("${testTagPrefix}_xlsx")
                ) {
                    Icon(Icons.Filled.Download, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(".xlsx", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onExportCsv,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).testTag("${testTagPrefix}_csv")
                ) {
                    Text(".csv", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onPrint,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("${testTagPrefix}_print")
                ) {
                    Icon(Icons.Filled.Print, contentDescription = "Print", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
