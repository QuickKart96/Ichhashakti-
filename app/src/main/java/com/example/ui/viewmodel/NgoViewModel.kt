package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.NgoCoreRepository
import com.example.data.firebase.NgoMemberFinanceRepository
import com.example.data.firebase.OperationType
import com.example.data.firebase.asUiState
import com.example.data.model.AdminRecord
import com.example.data.model.Announcement
import com.example.data.model.BloodDonor
import com.example.data.model.BloodRequest
import com.example.data.model.Donation
import com.example.data.model.EventRegistration
import com.example.data.model.Expense
import com.example.data.model.HelpRequest
import com.example.data.model.IdGenerators
import com.example.data.model.Member
import com.example.data.model.NgoConfig
import com.example.data.model.NgoConstants
import com.example.data.model.NgoEvent
import com.example.data.model.NgoStats
import com.example.data.model.UiState
import com.example.data.model.UserNotification
import com.example.data.model.Volunteer
import com.google.firebase.Timestamp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CardReceiptLookupResult(
    val member: Member? = null,
    val donations: List<Donation> = emptyList(),
    val bloodDonor: BloodDonor? = null,
    val cloudError: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class NgoViewModel(
    val coreRepo: NgoCoreRepository,
    val memberFinanceRepo: NgoMemberFinanceRepository,
    val currentUserId: String?,
    val currentUserPhone: String
) : ViewModel() {

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    val isSignedIn: Boolean = !currentUserId.isNullOrBlank()

    val currentAdminLabel: String = currentUserPhone.ifBlank { "Admin" }

    private val initialIsAdmin =
        isSignedIn && currentUserPhone.trim() == NgoConstants.BOOTSTRAP_ADMIN_PHONE

    val isAdmin: StateFlow<Boolean> = coreRepo.observeIsAdmin(currentUserId, currentUserPhone)
        .asUiState(OperationType.GET, "admins/${currentUserId.orEmpty()}", currentUserId)
        .map { state ->
            when (state) {
                is UiState.Success -> state.data
                else -> initialIsAdmin
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initialIsAdmin)

    // --- PUBLIC STREAMS (NO SIGN-IN REQUIRED) ---

    val ngoConfig: StateFlow<NgoConfig> = coreRepo.observeNgoConfig()
        .asUiState(OperationType.GET, "ngo_config/main", currentUserId)
        .map { (it as? UiState.Success)?.data ?: NgoConfig() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), NgoConfig())

    val ngoStats: StateFlow<NgoStats> = coreRepo.observeNgoStats()
        .asUiState(OperationType.GET, "ngo_stats/summary", currentUserId)
        .map { (it as? UiState.Success)?.data ?: NgoStats() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), NgoStats())

    val announcements: StateFlow<UiState<List<Announcement>>> = coreRepo.observeAnnouncements()
        .asUiState(OperationType.LIST, "announcements", currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val events: StateFlow<UiState<List<NgoEvent>>> = coreRepo.observePublicEvents()
        .asUiState(OperationType.LIST, "events", currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val expenses: StateFlow<UiState<List<Expense>>> = memberFinanceRepo.observeExpenses()
        .asUiState(OperationType.LIST, "expenses", currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val consentedBloodDonors: StateFlow<UiState<List<BloodDonor>>> = memberFinanceRepo.observeConsentedBloodDonors()
        .asUiState(OperationType.LIST, "blood_donors", currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val verifiedBloodRequests: StateFlow<UiState<List<BloodRequest>>> = memberFinanceRepo.observeVerifiedBloodRequests()
        .asUiState(OperationType.LIST, "blood_requests", currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    // --- DEVICE-TRACKED SUBMISSIONS (LIVE STATUS WITHOUT REQUIRING LOGIN) ---

    val myMembers: StateFlow<UiState<List<Member>>> = coreRepo.submissionStore.memberIds
        .flatMapLatest { ids -> memberFinanceRepo.observeMembersByIds(ids) }
        .asUiState(OperationType.GET, "members", currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    val myDonations: StateFlow<UiState<List<Donation>>> = coreRepo.submissionStore.donationIds
        .flatMapLatest { ids -> memberFinanceRepo.observeDonationsByIds(ids) }
        .asUiState(OperationType.GET, "donations", currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    val myBloodDonors: StateFlow<UiState<List<BloodDonor>>> = coreRepo.submissionStore.bloodDonorIds
        .flatMapLatest { ids -> memberFinanceRepo.observeBloodDonorsByIds(ids) }
        .asUiState(OperationType.GET, "blood_donors", currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    val myBloodRequests: StateFlow<UiState<List<BloodRequest>>> = coreRepo.submissionStore.bloodRequestIds
        .flatMapLatest { ids -> memberFinanceRepo.observeBloodRequestsByIds(ids) }
        .asUiState(OperationType.GET, "blood_requests", currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    val myVolunteers: StateFlow<UiState<List<Volunteer>>> = coreRepo.submissionStore.volunteerIds
        .flatMapLatest { ids -> memberFinanceRepo.observeVolunteersByIds(ids) }
        .asUiState(OperationType.GET, "volunteers", currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    val myHelpRequests: StateFlow<UiState<List<HelpRequest>>> = coreRepo.submissionStore.helpRequestIds
        .flatMapLatest { ids -> coreRepo.observeHelpRequestsByIds(ids) }
        .asUiState(OperationType.GET, "help_requests", currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    val myEventRegistrations: StateFlow<UiState<List<EventRegistration>>> = coreRepo.submissionStore.eventRegIds
        .flatMapLatest { ids -> coreRepo.observeEventRegistrationsByIds(ids) }
        .asUiState(OperationType.GET, "event_registrations", currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    // Synthesize live status notifications from the device's own submitted records + signed-in cloud notifications
    val userNotifications: StateFlow<UiState<List<UserNotification>>> = combine(
        myMembers,
        myDonations,
        myVolunteers,
        myHelpRequests,
        coreRepo.submissionStore.readLocalNotifIds
    ) { memState, donState, volState, helpState, readIds ->
        val derived = mutableListOf<UserNotification>()
        ((memState as? UiState.Success)?.data ?: emptyList())
            .forEach { m ->
                if (m.status != "PENDING") {
                    val nid = "local_mem_${m.id}_${m.status}"
                    derived += UserNotification(
                        id = nid,
                        title = "Membership ${m.status}",
                        titleBn = if (m.status == "APPROVED") "সদস্যপদ অনুমোদিত হয়েছে" else "সদস্যপদ আপডেট (${m.status})",
                        message = "Membership ID ${m.membershipId}: ${m.status}. ${m.adminRemarks}".trim(),
                        messageBn = "সদস্যপদ আইডি ${m.membershipId}: ${m.status}। ${m.adminRemarks}".trim(),
                        category = "MEMBERSHIP",
                        read = nid in readIds,
                        createdAt = m.updatedAt ?: m.createdAt
                    )
                }
                if (m.editAllowed) {
                    val editNid = "local_mem_edit_${m.id}"
                    derived += UserNotification(
                        id = editNid,
                        title = "Form & Photo Edit Unlocked",
                        titleBn = "ফর্ম ও ফটো এডিট করার অনুমতি খোলা হয়েছে",
                        message = "Admin unlocked form & photo editing for Membership ${m.membershipId}.",
                        messageBn = "সদস্যপদ ${m.membershipId}-এর ফর্ম ও ফটো সংশোধনের অনুমতি অ্যাডমিন খুলে দিয়েছেন।",
                        category = "MEMBERSHIP",
                        read = editNid in readIds,
                        createdAt = m.updatedAt ?: m.createdAt
                    )
                }
            }
        ((donState as? UiState.Success)?.data ?: emptyList())
            .filter { it.status != "PENDING" }
            .forEach { d ->
                val nid = "local_don_${d.id}_${d.status}"
                derived += UserNotification(
                    id = nid,
                    title = "Donation ${d.status}",
                    titleBn = if (d.status == "VERIFIED") "অনুদান যাচাইকৃত হয়েছে" else "অনুদান আপডেট (${d.status})",
                    message = "Receipt ${d.receiptNumber} (₹${d.amount.toInt()}): ${d.status}. ${d.adminNote}".trim(),
                    messageBn = "রসিদ ${d.receiptNumber} (₹${d.amount.toInt()}): ${d.status}। ${d.adminNote}".trim(),
                    category = "DONATION",
                    read = nid in readIds,
                    createdAt = d.updatedAt ?: d.createdAt
                )
            }
        ((volState as? UiState.Success)?.data ?: emptyList())
            .filter { it.status != "PENDING" }
            .forEach { v ->
                val nid = "local_vol_${v.id}_${v.status}"
                derived += UserNotification(
                    id = nid,
                    title = "Volunteer Application ${v.status}",
                    titleBn = "স্বেচ্ছাসেবক আবেদন (${v.status})",
                    message = "Volunteer ID ${v.volunteerIdCode}: ${v.status}. ${v.adminRemarks}".trim(),
                    messageBn = "স্বেচ্ছাসেবক আইডি ${v.volunteerIdCode}: ${v.status}। ${v.adminRemarks}".trim(),
                    category = "VOLUNTEER",
                    read = nid in readIds,
                    createdAt = v.updatedAt ?: v.createdAt
                )
            }
        ((helpState as? UiState.Success)?.data ?: emptyList())
            .filter { it.status != "SUBMITTED" || it.adminResponse.isNotBlank() }
            .forEach { h ->
                val nid = "local_help_${h.id}_${h.status}"
                derived += UserNotification(
                    id = nid,
                    title = "Help Request (${h.status})",
                    titleBn = "সহায়তা আবেদন আপডেট (${h.status})",
                    message = "${h.subject}: ${h.adminResponse.ifBlank { h.status }}",
                    messageBn = "${h.subject}: ${h.adminResponse.ifBlank { h.status }}",
                    category = "HELP",
                    read = nid in readIds,
                    createdAt = h.updatedAt ?: h.createdAt
                )
            }
        UiState.Success(derived.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }) as UiState<List<UserNotification>>
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    // --- ADMIN-ONLY STREAMS (GATED BY isAdmin SO NON-ADMINS NEVER FIRE ADMIN QUERIES) ---

    val allMembers: StateFlow<List<Member>> = isAdmin.flatMapLatest { admin ->
        if (!admin) flowOf(emptyList())
        else memberFinanceRepo.observeAllMembers()
            .asUiState(OperationType.LIST, "members", currentUserId)
            .map { (it as? UiState.Success)?.data ?: emptyList() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allDonations: StateFlow<List<Donation>> = isAdmin.flatMapLatest { admin ->
        if (!admin) flowOf(emptyList())
        else memberFinanceRepo.observeAllDonations()
            .asUiState(OperationType.LIST, "donations", currentUserId)
            .map { (it as? UiState.Success)?.data ?: emptyList() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allBloodDonors: StateFlow<List<BloodDonor>> = isAdmin.flatMapLatest { admin ->
        if (!admin) flowOf(emptyList())
        else memberFinanceRepo.observeAllBloodDonors()
            .asUiState(OperationType.LIST, "blood_donors", currentUserId)
            .map { (it as? UiState.Success)?.data ?: emptyList() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allBloodRequests: StateFlow<List<BloodRequest>> = isAdmin.flatMapLatest { admin ->
        if (!admin) flowOf(emptyList())
        else memberFinanceRepo.observeAllBloodRequests()
            .asUiState(OperationType.LIST, "blood_requests", currentUserId)
            .map { (it as? UiState.Success)?.data ?: emptyList() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allVolunteers: StateFlow<List<Volunteer>> = isAdmin.flatMapLatest { admin ->
        if (!admin) flowOf(emptyList())
        else memberFinanceRepo.observeAllVolunteers()
            .asUiState(OperationType.LIST, "volunteers", currentUserId)
            .map { (it as? UiState.Success)?.data ?: emptyList() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allHelpRequests: StateFlow<List<HelpRequest>> = isAdmin.flatMapLatest { admin ->
        if (!admin) flowOf(emptyList())
        else coreRepo.observeAllHelpRequests()
            .asUiState(OperationType.LIST, "help_requests", currentUserId)
            .map { (it as? UiState.Success)?.data ?: emptyList() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allEventRegistrations: StateFlow<List<EventRegistration>> = isAdmin.flatMapLatest { admin ->
        if (!admin) flowOf(emptyList())
        else coreRepo.observeAllEventRegistrations()
            .asUiState(OperationType.LIST, "event_registrations", currentUserId)
            .map { (it as? UiState.Success)?.data ?: emptyList() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminsList: StateFlow<List<AdminRecord>> = isAdmin.flatMapLatest { admin ->
        if (!admin) flowOf(emptyList())
        else coreRepo.observeAdmins()
            .asUiState(OperationType.LIST, "admins", currentUserId)
            .map { (it as? UiState.Success)?.data ?: emptyList() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun syncLiveStatsToCloud(onDone: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val approvedMembers = allMembers.value.count { it.status == "APPROVED" }.toLong()
            val totalMembers = allMembers.value.size.toLong().coerceAtLeast(approvedMembers)
            val totalDonors = allBloodDonors.value.size.toLong()
            val totalVols = allVolunteers.value.count { it.status == "APPROVED" }.toLong()
                .let { if (it == 0L) allVolunteers.value.size.toLong() else it }
            val verifiedDonations = allDonations.value.filter { it.status == "VERIFIED" }
            val donationsAmt = verifiedDonations.sumOf { it.amount }
            val donationsCount = verifiedDonations.size.toLong()
            val expensesList = (expenses.value as? UiState.Success)?.data ?: emptyList()
            val expensesAmt = expensesList.sumOf { it.amount }
            val result = coreRepo.syncNgoStats(
                totalMembers = totalMembers,
                totalBloodDonors = totalDonors,
                totalVolunteers = totalVols,
                totalDonationsAmount = donationsAmt,
                totalDonationsCount = donationsCount,
                totalExpensesAmount = expensesAmt
            )
            _busy.value = false
            onDone(result)
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            coreRepo.markNotificationRead(currentUserId, notifId)
        }
    }

    /**
     * Silently ensures all existing members/donations have privacy-preserving mobile+name lookup indexes
     * when viewed by an Admin so older registrations also work for cross-device public lookup.
     */
    fun backfillLookupIndexesForMembers(members: List<Member>) {
        if (!isAdmin.value && !initialIsAdmin) return
        viewModelScope.launch {
            members.forEach { m ->
                memberFinanceRepo.ensureMemberLookupIndexed(m.id, m.membershipId, m.mobileNumber, m.fullName)
            }
        }
    }

    fun backfillLookupIndexesForDonations(donations: List<Donation>) {
        if (!isAdmin.value && !initialIsAdmin) return
        viewModelScope.launch {
            donations.forEach { d ->
                memberFinanceRepo.ensureDonationLookupIndexed(d.id, d.mobileNumber, d.donorName)
            }
        }
    }

    fun backfillLookupIndexesForBloodDonors(donors: List<BloodDonor>) {
        if (!isAdmin.value && !initialIsAdmin) return
        viewModelScope.launch {
            donors.forEach { d ->
                memberFinanceRepo.ensureBloodDonorLookupIndexed(d.id, d.bloodGroup, d.mobileNumber, d.donorName)
            }
        }
    }

    /**
     * Looks up a user's Membership record, Donation receipts, and Blood Donor certificate using ONLY their
     * Mobile Number + Registered Name:
     * 1. Reads LocalSubmissionStore IDs directly (avoids cold WhileSubscribed empty cache!)
     * 2. Checks privacy-preserving Firestore lookup collections (`member_lookup`, `donation_lookup`, `blood_donor_lookup`)
     * 3. If signed in as Admin, also queries collections directly and auto-backfills lookup indexes!
     */
    suspend fun lookupByMobileAndName(
        mobileNumber: String,
        fullName: String
    ): CardReceiptLookupResult {
        val cleanMobile = IdGenerators.normalizeMobile(mobileNumber)
        val cleanName = IdGenerators.normalizeNameForLookup(fullName)

        fun nameMatches(candidate: String): Boolean {
            val c = IdGenerators.normalizeNameForLookup(candidate)
            return c == cleanName || c.contains(cleanName) || cleanName.contains(c)
        }

        // 1. Fetch actual documents for this device's saved submission IDs directly (never stale/cold)
        val savedMemberIds = runCatching { coreRepo.submissionStore.memberIds.first() }.getOrDefault(emptySet())
        val savedDonationIds = runCatching { coreRepo.submissionStore.donationIds.first() }.getOrDefault(emptySet())
        val savedBloodDonorIds = runCatching { coreRepo.submissionStore.bloodDonorIds.first() }.getOrDefault(emptySet())
        val directLocalMembers = memberFinanceRepo.getMembersByIdsOnce(savedMemberIds)
        val directLocalDonations = memberFinanceRepo.getDonationsByIdsOnce(savedDonationIds)
        val directLocalBloodDonors = memberFinanceRepo.getBloodDonorsByIdsOnce(savedBloodDonorIds)

        val localMembersPool = (
            directLocalMembers +
                (myMembers.value as? UiState.Success)?.data.orEmpty() +
                allMembers.value
            ).distinctBy { it.id }

        val localMember = localMembersPool.firstOrNull {
            IdGenerators.normalizeMobile(it.mobileNumber) == cleanMobile &&
                IdGenerators.normalizeNameForLookup(it.fullName) == cleanName
        } ?: localMembersPool.firstOrNull {
            IdGenerators.normalizeMobile(it.mobileNumber) == cleanMobile && nameMatches(it.fullName)
        }

        val localDonationsPool = (
            directLocalDonations +
                (myDonations.value as? UiState.Success)?.data.orEmpty() +
                allDonations.value
            ).distinctBy { it.id }

        val localDonations = localDonationsPool.filter {
            IdGenerators.normalizeMobile(it.mobileNumber) == cleanMobile && nameMatches(it.donorName)
        }

        val localBloodDonorsPool = (
            directLocalBloodDonors +
                (myBloodDonors.value as? UiState.Success)?.data.orEmpty() +
                (consentedBloodDonors.value as? UiState.Success)?.data.orEmpty() +
                allBloodDonors.value
            ).distinctBy { it.id }

        val localBloodDonor = localBloodDonorsPool.firstOrNull {
            IdGenerators.normalizeMobile(it.mobileNumber) == cleanMobile &&
                IdGenerators.normalizeNameForLookup(it.donorName) == cleanName
        } ?: localBloodDonorsPool.firstOrNull {
            IdGenerators.normalizeMobile(it.mobileNumber) == cleanMobile && nameMatches(it.donorName)
        }

        // 2. Query Firestore privacy-preserving lookup collections for cross-device retrieval
        var cloudError: String? = null
        val cloudMemberRes = memberFinanceRepo.findMemberByMobileAndName(cleanMobile, fullName)
        val cloudMember = cloudMemberRes.getOrElse { ex ->
            cloudError = ex.localizedMessage
            null
        }
        val cloudDonationsRes = memberFinanceRepo.findDonationsByMobileAndName(cleanMobile, fullName)
        val cloudDonations = cloudDonationsRes.getOrElse { ex ->
            if (cloudError == null) cloudError = ex.localizedMessage
            emptyList()
        }
        val cloudBloodDonorRes = memberFinanceRepo.findBloodDonorByMobileAndName(cleanMobile, fullName)
        val cloudBloodDonor = cloudBloodDonorRes.getOrElse { ex ->
            if (cloudError == null) cloudError = ex.localizedMessage
            null
        }

        // 3. If signed in as Admin and lookup index didn't exist yet (older record), query Firestore directly & backfill!
        val adminActive = isAdmin.value || initialIsAdmin
        val adminMember = if (adminActive && cloudMember == null && localMember == null) {
            memberFinanceRepo.findMemberAsAdminByMobileAndName(cleanMobile, fullName).getOrNull()
        } else {
            null
        }
        val adminDonations = if (adminActive && cloudDonations.isEmpty() && localDonations.isEmpty()) {
            memberFinanceRepo.findDonationsAsAdminByMobileAndName(cleanMobile, fullName).getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val adminBloodDonor = if (adminActive && cloudBloodDonor == null && localBloodDonor == null) {
            memberFinanceRepo.findBloodDonorAsAdminByMobileAndName(cleanMobile, fullName).getOrNull()
        } else {
            null
        }

        val unlockedFallbackMember = if (cloudMember == null && localMember == null) {
            memberFinanceRepo.findEditUnlockedMemberByMobile(cleanMobile).getOrNull()
        } else {
            null
        }

        val resolvedMember = cloudMember ?: localMember ?: unlockedFallbackMember ?: adminMember
        val resolvedDonations = (cloudDonations + localDonations + adminDonations)
            .distinctBy { it.id }
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        val resolvedBloodDonor = cloudBloodDonor ?: localBloodDonor ?: adminBloodDonor

        return CardReceiptLookupResult(
            member = resolvedMember,
            donations = resolvedDonations,
            bloodDonor = resolvedBloodDonor,
            cloudError = if (resolvedMember == null && resolvedDonations.isEmpty() && resolvedBloodDonor == null) cloudError else null
        )
    }

    /**
     * Finds a member whose form & photo editing has been unlocked by Admin (`editAllowed == true`)
     * using ONLY their 10-digit registered mobile number (works even if their name was misspelled
     * or they are using a different device).
     */
    suspend fun findEditableMemberByMobile(mobileNumber: String): Result<Member?> {
        val cleanMobile = IdGenerators.normalizeMobile(mobileNumber)
        if (cleanMobile.length !in 10..15) return Result.success(null)

        // 1. Check live device-tracked members first (fresh read from Firestore)
        val savedIds = runCatching { coreRepo.submissionStore.memberIds.first() }.getOrDefault(emptySet())
        val freshLocal = memberFinanceRepo.getMembersByIdsOnce(savedIds)
        val localEditable = (freshLocal + (myMembers.value as? UiState.Success)?.data.orEmpty() + allMembers.value)
            .distinctBy { it.id }
            .firstOrNull { IdGenerators.normalizeMobile(it.mobileNumber) == cleanMobile && it.editAllowed }
        if (localEditable != null) {
            return Result.success(localEditable)
        }

        // 2. Check Admin-created member_edit_unlock/{mobile} pointer (cross-device & typo-proof)
        val cloudRes = memberFinanceRepo.findEditUnlockedMemberByMobile(cleanMobile)
        cloudRes.getOrNull()?.let { return Result.success(it) }
        if (cloudRes.isFailure) return cloudRes

        return Result.success(null)
    }
}
