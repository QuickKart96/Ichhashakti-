package com.example.ui.screens.admin

import android.widget.Toast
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.HelpRequest
import com.example.data.model.IdGenerators
import com.example.data.model.Member
import com.example.data.model.UiState
import com.example.i18n.LocalAppLanguage
import com.example.i18n.t
import com.example.i18n.tr
import com.example.ui.components.MemberEditDialog
import com.example.ui.components.RemoteMediaImage
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BloodCrimson
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SaffronSecondary
import com.example.ui.viewmodel.NgoViewModel
import com.example.util.CardAndReceiptGenerator
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminMembersTab(viewModel: NgoViewModel) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    val members by viewModel.allMembers.collectAsStateWithLifecycle()
    val config by viewModel.ngoConfig.collectAsStateWithLifecycle()

    LaunchedEffect(members.size) {
        if (members.isNotEmpty()) {
            viewModel.backfillLookupIndexesForMembers(members)
        }
    }

    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var editingMember by remember { mutableStateOf<Member?>(null) }

    val filtered = remember(members, search, statusFilter) {
        members.filter { m ->
            val stOk = statusFilter == "ALL" || m.status == statusFilter
            val q = search.trim()
            val qOk = q.isEmpty() || m.fullName.contains(q, true) || m.mobileNumber.contains(q) || m.membershipId.contains(q, true) || m.district.contains(q, true) || m.bloodGroup.equals(q, true)
            stOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text(t("নাম / মোবাইল / আইডি দিয়ে খুঁজুন", "Search name, mobile, ID, district")) },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_member_search_input")
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL", "PENDING", "APPROVED", "REJECTED").forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st) }
                    )
                }
            }
        }
        items(filtered, key = { it.id }) { m ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(m.membershipId, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (m.editAllowed) {
                                Surface(
                                    color = SaffronSecondary.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, SaffronSecondary.copy(alpha = 0.55f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Filled.LockOpen, contentDescription = null, tint = SaffronSecondary, modifier = Modifier.size(12.dp))
                                        Text(
                                            text = t("এডিট খোলা", "Edit Open"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SaffronSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            StatusBadge(m.status)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        RemoteMediaImage(
                            mediaId = m.photoMediaId,
                            coreRepo = viewModel.coreRepo,
                            contentDescription = m.fullName,
                            modifier = Modifier.size(60.dp).clip(RoundedCornerShape(10.dp))
                        )
                        Column(Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(m.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f, fill = false))
                                if (m.bloodGroup.isNotBlank()) {
                                    Surface(
                                        color = BloodCrimson.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, BloodCrimson.copy(alpha = 0.45f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(Icons.Filled.Bloodtype, contentDescription = null, tint = BloodCrimson, modifier = Modifier.size(12.dp))
                                            Text(m.bloodGroup, style = MaterialTheme.typography.labelSmall, color = BloodCrimson, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            Text("${t("পিতা/মাতা", "Parent")}: ${m.parentName}", style = MaterialTheme.typography.bodySmall)
                            Text("${m.mobileNumber} • ${m.district}, ${m.pinCode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${m.membershipCategory} • ${m.registrationDate}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (m.status == "APPROVED") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        val dataUrl = viewModel.coreRepo.getMediaDataUrl(m.photoMediaId).getOrNull()
                                        val photoBmp = ImageUtils.decodeBase64OrDataUrl(dataUrl)
                                        val cardFile = CardAndReceiptGenerator.generateMembershipCardFile(context, m, config, photoBmp)
                                        CardAndReceiptGenerator.saveImageToGallery(context, cardFile, "Ichchashakti_ID_${m.membershipId}")
                                            .onSuccess {
                                                Toast.makeText(context, tr(lang, "আইডি কার্ড গ্যালারিতে সেভ হয়েছে!", "ID Card saved to Gallery!"), Toast.LENGTH_SHORT).show()
                                            }
                                            .onFailure {
                                                CardAndReceiptGenerator.shareImageFile(context, cardFile, tr(lang, "সদস্যপদ আইডি কার্ড", "Membership ID Card"))
                                            }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                                modifier = Modifier.weight(1f).testTag("admin_download_card_${m.id}")
                            ) {
                                Icon(Icons.Filled.Download, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(t("আইডি কার্ড", "ID Card"))
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val receiptFile = CardAndReceiptGenerator.generateMemberRegistrationReceiptFile(context, m, config)
                                        CardAndReceiptGenerator.saveImageToGallery(context, receiptFile, "Ichchashakti_RegReceipt_${m.membershipId}")
                                            .onSuccess {
                                                Toast.makeText(context, tr(lang, "রসিদ গ্যালারিতে সেভ হয়েছে!", "Receipt saved to Gallery!"), Toast.LENGTH_SHORT).show()
                                            }
                                            .onFailure {
                                                CardAndReceiptGenerator.shareImageFile(context, receiptFile, tr(lang, "রেজিস্ট্রেশন রসিদ", "Registration Receipt"))
                                            }
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("admin_download_receipt_${m.id}")
                            ) {
                                Icon(Icons.Filled.Download, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(t("রসিদ", "Receipt"))
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        viewModel.memberFinanceRepo.updateMemberStatus(m, "APPROVED", "Approved by Admin")
                                            .onSuccess {
                                                viewModel.syncLiveStatsToCloud()
                                                Toast.makeText(context, tr(lang, "সদস্য অনুমোদিত হয়েছে!", "Member Approved"), Toast.LENGTH_SHORT).show()
                                            }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                                modifier = Modifier.weight(1f).testTag("approve_member_${m.id}")
                            ) {
                                Icon(Icons.Filled.Check, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(t("অনুমোদন", "Approve"))
                            }
                            if (m.status != "REJECTED") {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            viewModel.memberFinanceRepo.updateMemberStatus(m, "REJECTED", "Application rejected by Admin")
                                                .onSuccess { Toast.makeText(context, tr(lang, "আবেদন বাতিল করা হয়েছে", "Member Rejected"), Toast.LENGTH_SHORT).show() }
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("reject_member_${m.id}")
                                ) {
                                    Icon(Icons.Filled.Close, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                    Spacer(Modifier.width(4.dp))
                                    Text(t("বাতিল", "Reject"), color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val nextAllowed = !m.editAllowed
                                scope.launch {
                                    viewModel.memberFinanceRepo.setMemberEditAllowed(m, nextAllowed)
                                        .onSuccess {
                                            val msg = if (nextAllowed) {
                                                tr(lang, "সদস্যের জন্য এডিট অপশন খোলা হয়েছে! এখন সদস্য মোবাইল নম্বর দিয়ে ফর্ম ও ফটো ঠিক করতে পারবেন।", "Edit unlocked! Member can now edit their form & photo.")
                                            } else {
                                                tr(lang, "এডিট অপশন বন্ধ করা হয়েছে।", "Edit option locked.")
                                            }
                                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                        }
                                        .onFailure { err ->
                                            val msg = if (err.localizedMessage?.contains("PERMISSION_DENIED", true) == true) {
                                                tr(lang, "Firebase Console → Firestore Rules-এ নতুন রুলস Publish করুন!", "Please publish updated Firestore Rules in Firebase Console!")
                                            } else {
                                                err.localizedMessage ?: "Failed"
                                            }
                                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                        }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1.1f).testTag("toggle_edit_member_${m.id}")
                        ) {
                            Icon(
                                imageVector = if (m.editAllowed) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (m.editAllowed) SaffronSecondary else EmeraldPrimary
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (m.editAllowed) t("এডিট বন্ধ করুন", "Lock Edit") else t("এডিট খুলুন", "Allow Edit"),
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = { editingMember = m },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(0.9f).testTag("admin_edit_member_${m.id}")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = EmeraldPrimary)
                            Spacer(Modifier.width(4.dp))
                            Text(t("সংশোধন", "Edit"), maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    val targetEdit = editingMember
    if (targetEdit != null) {
        MemberEditDialog(
            member = targetEdit,
            viewModel = viewModel,
            asAdmin = true,
            onDismiss = { editingMember = null },
            onSaved = { editingMember = null }
        )
    }
}

@Composable
fun AdminDonationsAndExpensesTab(viewModel: NgoViewModel) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    val donations by viewModel.allDonations.collectAsStateWithLifecycle()
    val expensesState by viewModel.expenses.collectAsStateWithLifecycle()
    val config by viewModel.ngoConfig.collectAsStateWithLifecycle()
    val expenses = (expensesState as? UiState.Success)?.data ?: emptyList()

    LaunchedEffect(donations.size) {
        if (donations.isNotEmpty()) {
            viewModel.backfillLookupIndexesForDonations(donations)
        }
    }

    var inspectMediaId by remember { mutableStateOf<String?>(null) }

    // Add Expense fields
    var expTitle by remember { mutableStateOf("") }
    var expCategory by remember { mutableStateOf("") }
    var expAmount by remember { mutableStateOf("") }
    var expDate by remember { mutableStateOf(IdGenerators.todayIso()) }
    var expNotes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(t("অনুদান যাচাইকরণ", "Verify Donations"), style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
        }
        items(donations, key = { it.id }) { d ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(d.receiptNumber, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                        StatusBadge(d.status)
                    }
                    Text("₹${d.amount.toLong()} — ${d.donorName} (${d.mobileNumber})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${t("উদ্দেশ্য", "Purpose")}: ${d.purpose} • UTR: ${d.upiReference.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                    if (d.paymentScreenshotMediaId.isNotBlank() || d.status == "VERIFIED") {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (d.paymentScreenshotMediaId.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { inspectMediaId = d.paymentScreenshotMediaId },
                                    modifier = Modifier.weight(1f).testTag("view_screenshot_${d.id}")
                                ) {
                                    Icon(Icons.Filled.Image, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(t("স্ক্রিনশট", "Proof"))
                                }
                            }
                            if (d.status == "VERIFIED") {
                                Button(
                                    onClick = {
                                        val f = CardAndReceiptGenerator.generateDonationReceiptFile(context, d, config)
                                        CardAndReceiptGenerator.saveImageToGallery(context, f, "Ichchashakti_Donation_${d.receiptNumber}")
                                            .onSuccess {
                                                Toast.makeText(context, tr(lang, "অনুদান রসিদ গ্যালারিতে সেভ হয়েছে!", "Donation Receipt saved to Gallery!"), Toast.LENGTH_SHORT).show()
                                            }
                                            .onFailure {
                                                CardAndReceiptGenerator.shareImageFile(context, f, "Receipt ${d.receiptNumber}")
                                            }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                                    modifier = Modifier.weight(1f).testTag("admin_download_donation_receipt_${d.id}")
                                ) {
                                    Icon(Icons.Filled.Download, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(t("রসিদ", "Receipt"))
                                }
                            }
                        }
                    }
                    if (d.status != "VERIFIED") {
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        viewModel.memberFinanceRepo.verifyDonation(d, "VERIFIED", viewModel.currentAdminLabel, "Payment verified")
                                            .onSuccess {
                                                viewModel.syncLiveStatsToCloud()
                                                Toast.makeText(context, tr(lang, "অনুদান যাচাইকৃত!", "Donation Verified!"), Toast.LENGTH_SHORT).show()
                                            }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                                modifier = Modifier.weight(1f).testTag("verify_donation_${d.id}")
                            ) { Text(t("যাচাই করুন", "Verify")) }
                            if (d.status != "REJECTED") {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            viewModel.memberFinanceRepo.verifyDonation(d, "REJECTED", viewModel.currentAdminLabel, "Payment could not be verified")
                                                .onSuccess { Toast.makeText(context, tr(lang, "অনুদান বাতিল করা হয়েছে", "Donation Rejected"), Toast.LENGTH_SHORT).show() }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text(t("বাতিল", "Reject"), color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }

        // Expense Ledger Management
        item {
            Spacer(Modifier.height(8.dp))
            Text(t("ব্যয়ের হিসাব যোগ করুন", "Add NGO Expense Entry"), style = MaterialTheme.typography.titleMedium, color = SaffronSecondary, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = expTitle, onValueChange = { expTitle = it }, label = { Text(t("ব্যয়ের শিরোনাম *", "Expense Title *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = expCategory, onValueChange = { expCategory = it }, label = { Text(t("বিভাগ *", "Category *")) }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = expAmount, onValueChange = { expAmount = it }, label = { Text(t("পরিমাণ ₹ *", "Amount ₹ *")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = expDate, onValueChange = { expDate = it }, label = { Text(t("তারিখ *", "Date *")) }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = expNotes, onValueChange = { expNotes = it }, label = { Text(t("বিবরণ", "Notes")) }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        val amt = expAmount.toDoubleOrNull()
                        if (expTitle.trim().length < 2 || expCategory.trim().length < 2 || amt == null || amt <= 0) {
                            Toast.makeText(context, "Enter valid expense details", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        scope.launch {
                            viewModel.memberFinanceRepo.addExpense(expTitle, expCategory, amt, expDate, expNotes)
                                .onSuccess {
                                    expTitle = ""; expCategory = ""; expAmount = ""; expNotes = ""
                                    viewModel.syncLiveStatsToCloud()
                                    Toast.makeText(context, "Expense added", Toast.LENGTH_SHORT).show()
                                }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronSecondary, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(t("ব্যয় সংরক্ষণ করুন", "Record Expense"))
                }
            }
        }
        items(expenses, key = { "e_${it.id}" }) { e ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${e.title} — ₹${e.amount.toLong()}", fontWeight = FontWeight.Bold)
                        Text("${e.category} • ${e.expenseDate}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = {
                        scope.launch {
                            viewModel.memberFinanceRepo.deleteExpense(e.id)
                            viewModel.syncLiveStatsToCloud()
                        }
                    }) { Icon(Icons.Filled.Delete, contentDescription = "Delete expense", tint = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }

    if (inspectMediaId != null) {
        AlertDialog(
            onDismissRequest = { inspectMediaId = null },
            title = { Text(t("পেমেন্ট স্ক্রিনশট", "Payment Proof Screenshot")) },
            text = {
                RemoteMediaImage(
                    mediaId = inspectMediaId!!,
                    coreRepo = viewModel.coreRepo,
                    contentDescription = "Payment screenshot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(360.dp).clip(RoundedCornerShape(12.dp))
                )
            },
            confirmButton = { TextButton(onClick = { inspectMediaId = null }) { Text(t("বন্ধ করুন", "Close")) } }
        )
    }
}

@Composable
fun AdminBloodTab(viewModel: NgoViewModel) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    val requests by viewModel.allBloodRequests.collectAsStateWithLifecycle()
    val donors by viewModel.allBloodDonors.collectAsStateWithLifecycle()
    val config by viewModel.ngoConfig.collectAsStateWithLifecycle()

    LaunchedEffect(donors.size) {
        if (donors.isNotEmpty()) {
            viewModel.backfillLookupIndexesForBloodDonors(donors)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(t("জরুরি রক্তের আবেদন যাচাই (${requests.size})", "Verify Emergency Blood Requests (${requests.size})"), style = MaterialTheme.typography.titleMedium, color = BloodCrimson, fontWeight = FontWeight.Bold)
        }
        items(requests, key = { it.id }) { req ->
            Card(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, BloodCrimson.copy(0.3f))) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${req.bloodGroup} (${req.unitsNeeded}u) • ${req.patientName}", fontWeight = FontWeight.Bold)
                        StatusBadge(req.status)
                    }
                    Text("${req.hospitalName}, ${req.hospitalLocation} • ${req.contactNumber}", style = MaterialTheme.typography.bodySmall)
                    if (req.status != "FULFILLED") {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (req.status != "VERIFIED") {
                                Button(
                                    onClick = { scope.launch { viewModel.memberFinanceRepo.updateBloodRequestStatus(req, "VERIFIED") } },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                                    modifier = Modifier.weight(1f)
                                ) { Text(t("যাচাই", "Verify")) }
                            } else {
                                Button(
                                    onClick = { scope.launch { viewModel.memberFinanceRepo.updateBloodRequestStatus(req, "FULFILLED") } },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                                    modifier = Modifier.weight(1f)
                                ) { Text(t("সম্পন্ন", "Fulfill")) }
                            }
                            if (req.status == "PENDING") {
                                OutlinedButton(
                                    onClick = { scope.launch { viewModel.memberFinanceRepo.updateBloodRequestStatus(req, "REJECTED") } },
                                    modifier = Modifier.weight(1f)
                                ) { Text(t("বাতিল", "Reject"), color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(6.dp))
            Text(t("নিবন্ধিত রক্তদাতা (${donors.size})", "Registered Blood Donors (${donors.size})"), style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
        }
        items(donors, key = { "d_${it.id}" }) { d ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(d.donorName, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f, fill = false))
                            Surface(
                                color = BloodCrimson.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, BloodCrimson.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = d.bloodGroup,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BloodCrimson,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        StatusBadge(d.status)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${d.mobileNumber} • ${d.village}, ${d.block}, ${d.district}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${if (d.consentToShare) t("সার্চে দৃশ্যমান", "Consented") else t("ব্যক্তিগত", "Private")}${if (d.lastDonationDate.isNotBlank()) " • ${t("শেষ রক্তদান", "Last")}: ${d.lastDonationDate}" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (d.status == "APPROVED") {
                            Button(
                                onClick = {
                                    val certFile = CardAndReceiptGenerator.generateBloodDonorCertificateFile(context, d, config)
                                    val code = d.id.takeLast(6).uppercase()
                                    CardAndReceiptGenerator.saveImageToGallery(context, certFile, "Ichchashakti_Blood_Cert_$code")
                                        .onSuccess {
                                            Toast.makeText(context, tr(lang, "রক্তদান সার্টিফিকেট সেভ হয়েছে!", "Blood Certificate saved!"), Toast.LENGTH_SHORT).show()
                                        }
                                        .onFailure {
                                            CardAndReceiptGenerator.shareImageFile(context, certFile, tr(lang, "রক্তদান সার্টিফিকেট", "Blood Donation Certificate"))
                                        }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson, contentColor = Color.White),
                                modifier = Modifier.weight(1f).testTag("admin_download_blood_cert_${d.id}")
                            ) {
                                Icon(Icons.Filled.Download, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(t("সার্টিফিকেট ডাউনলোড", "Download Certificate"))
                            }
                        } else {
                            Button(
                                onClick = {
                                    scope.launch {
                                        viewModel.memberFinanceRepo.updateBloodDonorStatus(d, "APPROVED")
                                            .onSuccess {
                                                viewModel.syncLiveStatsToCloud()
                                                Toast.makeText(context, tr(lang, "রক্তদাতা অনুমোদিত হয়েছে!", "Blood Donor Approved!"), Toast.LENGTH_SHORT).show()
                                            }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                                modifier = Modifier.weight(1f).testTag("approve_donor_${d.id}")
                            ) {
                                Icon(Icons.Filled.Check, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(t("অনুমোদন", "Approve"))
                            }
                            if (d.status != "REJECTED") {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            viewModel.memberFinanceRepo.updateBloodDonorStatus(d, "REJECTED")
                                                .onSuccess {
                                                    Toast.makeText(context, tr(lang, "রক্তদাতা আবেদন বাতিল করা হয়েছে", "Blood Donor Rejected"), Toast.LENGTH_SHORT).show()
                                                }
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("reject_donor_${d.id}")
                                ) {
                                    Icon(Icons.Filled.Close, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                    Spacer(Modifier.width(4.dp))
                                    Text(t("বাতিল", "Reject"), color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        IconButton(onClick = {
                            scope.launch {
                                viewModel.memberFinanceRepo.deleteBloodDonor(d.id)
                                viewModel.syncLiveStatsToCloud()
                            }
                        }) {
                            Icon(Icons.Filled.Delete, contentDescription = t("রক্তদাতা মুছুন", "Delete donor"), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminVolunteersAndHelpTab(viewModel: NgoViewModel) {
    val scope = rememberCoroutineScope()
    val volunteers by viewModel.allVolunteers.collectAsStateWithLifecycle()
    val helpReqs by viewModel.allHelpRequests.collectAsStateWithLifecycle()

    var respondTarget by remember { mutableStateOf<HelpRequest?>(null) }
    var responseText by remember { mutableStateOf("") }
    var responseStatus by remember { mutableStateOf("RESOLVED") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(t("স্বেচ্ছাসেবক আবেদন (${volunteers.size})", "Volunteer Applications (${volunteers.size})"), style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
        }
        items(volunteers, key = { it.id }) { v ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${v.fullName} (${v.volunteerIdCode})", fontWeight = FontWeight.Bold)
                        StatusBadge(v.status)
                    }
                    Text("${v.mobileNumber} • ${v.district} • ${v.skills}", style = MaterialTheme.typography.bodySmall)
                    if (v.status != "APPROVED") {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        viewModel.memberFinanceRepo.updateVolunteerStatus(v, "APPROVED", "Welcome to Ichchashakti team!")
                                        viewModel.syncLiveStatsToCloud()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                                modifier = Modifier.weight(1f)
                            ) { Text(t("অনুমোদন", "Approve")) }
                            if (v.status != "REJECTED") {
                                OutlinedButton(
                                    onClick = { scope.launch { viewModel.memberFinanceRepo.updateVolunteerStatus(v, "REJECTED", "Application declined") } },
                                    modifier = Modifier.weight(1f)
                                ) { Text(t("বাতিল", "Reject"), color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text(t("সাহায্য ও অভিযোগসমূহ (${helpReqs.size})", "Help & Support Tickets (${helpReqs.size})"), style = MaterialTheme.typography.titleMedium, color = SaffronSecondary, fontWeight = FontWeight.Bold)
        }
        items(helpReqs, key = { "h_${it.id}" }) { h ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${h.category}: ${h.subject}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        StatusBadge(h.status)
                    }
                    Text("${h.requesterName} (${h.mobileNumber}) • ${h.district}", style = MaterialTheme.typography.bodySmall)
                    Text(h.description, style = MaterialTheme.typography.bodySmall)
                    if (h.adminResponse.isNotBlank()) {
                        Text("Response: ${h.adminResponse}", style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            respondTarget = h
                            responseText = h.adminResponse
                            responseStatus = "RESOLVED"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronSecondary, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(t("উত্তর দিন / আপডেট করুন", "Respond & Update Status")) }
                }
            }
        }
    }

    val target = respondTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { respondTarget = null },
            title = { Text(t("আবেদনের উত্তর দিন", "Respond to Help Request")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("IN_REVIEW", "RESOLVED", "CLOSED").forEach { st ->
                            FilterChip(selected = responseStatus == st, onClick = { responseStatus = st }, label = { Text(st) })
                        }
                    }
                    OutlinedTextField(
                        value = responseText,
                        onValueChange = { responseText = it },
                        label = { Text(t("অ্যাডমিন উত্তর", "Admin Response")) },
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        viewModel.coreRepo.respondHelpRequest(target, responseStatus, responseText)
                        respondTarget = null
                    }
                }) { Text(t("সংরক্ষণ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { respondTarget = null }) { Text(t("বাতিল", "Cancel")) } }
        )
    }
}
