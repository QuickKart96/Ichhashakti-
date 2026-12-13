package com.example.data.firebase

import com.example.data.model.BloodDonor
import com.example.data.model.BloodRequest
import com.example.data.model.Donation
import com.example.data.model.Expense
import com.example.data.model.IdGenerators
import com.example.data.model.Member
import com.example.data.model.Volunteer
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DuplicateMobileException(message: String) : Exception(message)

class NgoMemberFinanceRepository(
    private val db: FirebaseFirestore,
    private val coreRepo: NgoCoreRepository,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireAdminUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Admin must sign in with Google to perform this action.")

    // --- MEMBERS (PUBLIC SUBMISSION WITH ATOMIC DUPLICATE MOBILE CHECK) ---

    suspend fun registerMember(member: Member): Result<Member> {
        var path = "members"
        return try {
            val actorId = coreRepo.resolveActorId()
            val cleanMobile = IdGenerators.normalizeMobile(member.mobileNumber)
            val cleanWhatsapp = IdGenerators.normalizeMobile(member.whatsappNumber)
            val registryRef = db.collection("mobile_registry").document(cleanMobile)
            if (registryRef.get().await().exists()) {
                return Result.failure(DuplicateMobileException("DUPLICATE_MOBILE"))
            }

            val membershipId = IdGenerators.generateMembershipId()
            val regDate = IdGenerators.todayIso()
            val memberDocRef = db.collection("members").document()
            path = memberDocRef.path

            val memberPayload = mapOf(
                "userId" to actorId,
                "membershipId" to membershipId,
                "fullName" to member.fullName.trim(),
                "parentName" to member.parentName.trim(),
                "dob" to member.dob.trim(),
                "gender" to member.gender,
                "bloodGroup" to member.bloodGroup.trim().ifEmpty { null },
                "mobileNumber" to cleanMobile,
                "whatsappNumber" to cleanWhatsapp,
                "email" to member.email.trim().ifEmpty { null },
                "fullAddress" to member.fullAddress.trim(),
                "village" to member.village.trim(),
                "postOffice" to member.postOffice.trim(),
                "policeStation" to member.policeStation.trim(),
                "district" to member.district.trim(),
                "state" to member.state.trim(),
                "pinCode" to member.pinCode.trim(),
                "photoMediaId" to member.photoMediaId.trim().ifEmpty { null },
                "membershipCategory" to member.membershipCategory,
                "registrationDate" to regDate,
                "status" to "PENDING",
                "editAllowed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val registryPayload = mapOf(
                "userId" to actorId,
                "membershipId" to membershipId,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(registryRef, registryPayload)
            batch.set(memberDocRef, memberPayload)
            batch.commit().await()

            // Write privacy-preserving mobile + name lookup record (isolated so registration still succeeds if rules are not yet published)
            ensureMemberLookupIndexed(
                memberDocId = memberDocRef.id,
                membershipId = membershipId,
                mobileNumber = cleanMobile,
                fullName = member.fullName
            )

            coreRepo.submissionStore.addMemberId(memberDocRef.id)

            Result.success(
                member.copy(
                    id = memberDocRef.id,
                    userId = actorId,
                    membershipId = membershipId,
                    bloodGroup = member.bloodGroup.trim(),
                    mobileNumber = cleanMobile,
                    whatsappNumber = cleanWhatsapp,
                    registrationDate = regDate,
                    status = "PENDING"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeMembersByIds(ids: Set<String>): Flow<List<Member>> =
        coreRepo.observeDocumentsByIds("members", ids, Member::class.java) { it.createdAt }

    suspend fun ensureMemberLookupIndexed(
        memberDocId: String,
        membershipId: String,
        mobileNumber: String,
        fullName: String
    ) {
        if (memberDocId.isBlank() || membershipId.isBlank() || mobileNumber.isBlank() || fullName.isBlank()) return
        runCatching {
            val cleanMobile = IdGenerators.normalizeMobile(mobileNumber)
            val lookupKey = IdGenerators.computeLookupKey(cleanMobile, fullName)
            val docRef = db.collection("member_lookup").document(lookupKey)
            if (!docRef.get().await().exists()) {
                docRef.set(
                    mapOf(
                        "memberDocId" to memberDocId,
                        "membershipId" to membershipId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun getMembersByIdsOnce(ids: Set<String>): List<Member> {
        if (ids.isEmpty()) return emptyList()
        val results = mutableListOf<Member>()
        for (id in ids) {
            runCatching {
                val snap = db.collection("members").document(id).get().await()
                if (snap.exists()) {
                    snap.toObject(Member::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.let { results += it }
                }
            }
        }
        return results.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

    suspend fun findMemberByMobileAndName(mobileNumber: String, fullName: String): Result<Member?> {
        val lookupKey = IdGenerators.computeLookupKey(mobileNumber, fullName)
        val path = "member_lookup/$lookupKey"
        return try {
            val lookupSnap = db.collection("member_lookup").document(lookupKey).get().await()
            if (!lookupSnap.exists()) return Result.success(null)
            val memberDocId = lookupSnap.getString("memberDocId").orEmpty()
            if (memberDocId.isBlank()) return Result.success(null)
            val memberSnap = db.collection("members").document(memberDocId).get().await()
            val member = if (memberSnap.exists()) {
                memberSnap.toObject(Member::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            if (member != null) {
                coreRepo.submissionStore.addMemberId(member.id)
            }
            Result.success(member)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun findMemberAsAdminByMobileAndName(mobileNumber: String, fullName: String): Result<Member?> {
        val cleanMobile = IdGenerators.normalizeMobile(mobileNumber)
        val cleanName = IdGenerators.normalizeNameForLookup(fullName)
        val path = "members"
        return try {
            requireAdminUserId()
            val snap = db.collection("members")
                .whereEqualTo("mobileNumber", cleanMobile)
                .get()
                .await()
            val candidates = snap.toObjects(Member::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val matched = candidates.firstOrNull {
                IdGenerators.normalizeNameForLookup(it.fullName) == cleanName
            } ?: candidates.firstOrNull {
                val candidateName = IdGenerators.normalizeNameForLookup(it.fullName)
                candidateName.contains(cleanName) || cleanName.contains(candidateName)
            }
            if (matched != null) {
                coreRepo.submissionStore.addMemberId(matched.id)
                ensureMemberLookupIndexed(matched.id, matched.membershipId, matched.mobileNumber, matched.fullName)
            }
            Result.success(matched)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeAllMembers(): Flow<List<Member>> =
        db.collection("members")
            .snapshots()
            .map { snap ->
                snap.toObjects(Member::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun updateMemberStatus(
        member: Member,
        status: String,
        remarks: String
    ): Result<Unit> {
        val path = "members/${member.id}"
        return try {
            requireAdminUserId()
            db.collection("members").document(member.id).update(
                mapOf(
                    "status" to status,
                    "adminRemarks" to remarks.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // Ensure older members also get indexed for mobile + name card/receipt download
            ensureMemberLookupIndexed(member.id, member.membershipId, member.mobileNumber, member.fullName)
            coreRepo.sendUserNotification(
                targetUserId = member.userId,
                title = "Membership $status",
                titleBn = if (status == "APPROVED") "সদস্যপদ অনুমোদিত হয়েছে" else "সদস্যপদ আপডেট ($status)",
                message = "Membership ID ${member.membershipId} has been marked $status. ${remarks.trim()}".trim(),
                messageBn = "সদস্যপদ আইডি ${member.membershipId} — স্ট্যাটাস: $status। ${remarks.trim()}".trim(),
                category = "MEMBERSHIP"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setMemberEditAllowed(
        member: Member,
        allowed: Boolean
    ): Result<Unit> {
        val path = "members/${member.id}"
        return try {
            requireAdminUserId()
            db.collection("members").document(member.id).update(
                mapOf(
                    "editAllowed" to allowed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            ensureMemberLookupIndexed(member.id, member.membershipId, member.mobileNumber, member.fullName)
            val cleanMobile = IdGenerators.normalizeMobile(member.mobileNumber)
            if (cleanMobile.length in 10..15) {
                runCatching {
                    val unlockRef = db.collection("member_edit_unlock").document(cleanMobile)
                    if (allowed) {
                        unlockRef.set(
                            mapOf(
                                "memberDocId" to member.id,
                                "membershipId" to member.membershipId,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } else {
                        unlockRef.delete().await()
                    }
                }
            }
            if (allowed) {
                coreRepo.sendUserNotification(
                    targetUserId = member.userId,
                    title = "Form & Photo Edit Unlocked",
                    titleBn = "ফর্ম ও ফটো এডিট করার অনুমতি খোলা হয়েছে",
                    message = "Admin has unlocked form & photo editing for Membership ${member.membershipId}. Open Card & Receipt to update your details.",
                    messageBn = "সদস্যপদ ${member.membershipId}-এর ফর্ম ও ফটো সংশোধনের জন্য অ্যাডমিন অনুমতি দিয়েছেন। সদস্যপদ বা কার্ড সেকশন থেকে এডিট করুন।",
                    category = "MEMBERSHIP"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun findEditUnlockedMemberByMobile(mobileNumber: String): Result<Member?> {
        val cleanMobile = IdGenerators.normalizeMobile(mobileNumber)
        if (cleanMobile.length !in 10..15) return Result.success(null)
        val path = "member_edit_unlock/$cleanMobile"
        return try {
            val unlockSnap = db.collection("member_edit_unlock").document(cleanMobile).get().await()
            if (!unlockSnap.exists()) return Result.success(null)
            val memberDocId = unlockSnap.getString("memberDocId").orEmpty()
            if (memberDocId.isBlank()) return Result.success(null)
            val memberSnap = db.collection("members").document(memberDocId).get().await()
            val member = if (memberSnap.exists()) {
                memberSnap.toObject(Member::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            if (member != null && member.editAllowed) {
                coreRepo.submissionStore.addMemberId(member.id)
                Result.success(member)
            } else {
                Result.success(null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun updateMemberProfile(
        updated: Member,
        asAdmin: Boolean
    ): Result<Member> {
        val path = "members/${updated.id}"
        return try {
            if (asAdmin) {
                requireAdminUserId()
            }
            val cleanWhatsapp = IdGenerators.normalizeMobile(updated.whatsappNumber)
            val payload = mutableMapOf<String, Any>(
                "fullName" to updated.fullName.trim(),
                "parentName" to updated.parentName.trim(),
                "dob" to updated.dob.trim(),
                "gender" to updated.gender,
                "bloodGroup" to updated.bloodGroup.trim(),
                "whatsappNumber" to cleanWhatsapp,
                "email" to updated.email.trim(),
                "fullAddress" to updated.fullAddress.trim(),
                "village" to updated.village.trim(),
                "postOffice" to updated.postOffice.trim(),
                "policeStation" to updated.policeStation.trim(),
                "district" to updated.district.trim(),
                "state" to updated.state.trim(),
                "pinCode" to updated.pinCode.trim(),
                "photoMediaId" to updated.photoMediaId.trim(),
                "membershipCategory" to updated.membershipCategory,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!asAdmin) {
                payload["editAllowed"] = false
                payload["status"] = "PENDING"
            }
            db.collection("members").document(updated.id).update(payload).await()
            ensureMemberLookupIndexed(
                memberDocId = updated.id,
                membershipId = updated.membershipId,
                mobileNumber = updated.mobileNumber,
                fullName = updated.fullName
            )
            if (!asAdmin) {
                val cleanMobile = IdGenerators.normalizeMobile(updated.mobileNumber)
                if (cleanMobile.length in 10..15) {
                    runCatching {
                        db.collection("member_edit_unlock").document(cleanMobile).delete().await()
                    }
                }
            }
            val savedMember = updated.copy(
                fullName = updated.fullName.trim(),
                parentName = updated.parentName.trim(),
                dob = updated.dob.trim(),
                bloodGroup = updated.bloodGroup.trim(),
                whatsappNumber = cleanWhatsapp,
                email = updated.email.trim(),
                fullAddress = updated.fullAddress.trim(),
                village = updated.village.trim(),
                postOffice = updated.postOffice.trim(),
                policeStation = updated.policeStation.trim(),
                district = updated.district.trim(),
                state = updated.state.trim(),
                pinCode = updated.pinCode.trim(),
                photoMediaId = updated.photoMediaId.trim(),
                editAllowed = if (asAdmin) updated.editAllowed else false,
                status = if (asAdmin) updated.status else "PENDING"
            )
            Result.success(savedMember)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- DONATIONS & EXPENSE LEDGER ---

    suspend fun submitDonation(
        donorName: String,
        mobileNumber: String,
        amount: Double,
        purpose: String,
        paymentScreenshotMediaId: String,
        upiReference: String
    ): Result<Donation> {
        var path = "donations"
        return try {
            val actorId = coreRepo.resolveActorId()
            val cleanMobile = IdGenerators.normalizeMobile(mobileNumber)
            val receiptNo = IdGenerators.generateReceiptNumber()
            val docRef = db.collection("donations").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to actorId,
                "receiptNumber" to receiptNo,
                "donorName" to donorName.trim(),
                "mobileNumber" to cleanMobile,
                "amount" to amount,
                "purpose" to purpose.trim(),
                "paymentScreenshotMediaId" to paymentScreenshotMediaId.trim().ifEmpty { null },
                "upiReference" to upiReference.trim().ifEmpty { null },
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()

            // Record privacy-preserving mobile + name donation lookup entry
            ensureDonationLookupIndexed(docRef.id, cleanMobile, donorName)

            coreRepo.submissionStore.addDonationId(docRef.id)
            Result.success(
                Donation(
                    id = docRef.id,
                    userId = actorId,
                    receiptNumber = receiptNo,
                    donorName = donorName.trim(),
                    mobileNumber = cleanMobile,
                    amount = amount,
                    purpose = purpose.trim(),
                    paymentScreenshotMediaId = paymentScreenshotMediaId,
                    upiReference = upiReference.trim(),
                    status = "PENDING"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeDonationsByIds(ids: Set<String>): Flow<List<Donation>> =
        coreRepo.observeDocumentsByIds("donations", ids, Donation::class.java) { it.createdAt }

    suspend fun ensureDonationLookupIndexed(
        donationDocId: String,
        mobileNumber: String,
        donorName: String
    ) {
        if (donationDocId.isBlank() || mobileNumber.isBlank() || donorName.isBlank()) return
        runCatching {
            val cleanMobile = IdGenerators.normalizeMobile(mobileNumber)
            val lookupKey = IdGenerators.computeLookupKey(cleanMobile, donorName)
            val lookupRef = db.collection("donation_lookup").document(lookupKey)
            val existingSnap = lookupRef.get().await()
            if (existingSnap.exists()) {
                val existingIds = (existingSnap.get("donationIds") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                if (donationDocId !in existingIds) {
                    lookupRef.update(
                        mapOf(
                            "donationIds" to FieldValue.arrayUnion(donationDocId),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                lookupRef.set(
                    mapOf(
                        "donationIds" to listOf(donationDocId),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun getDonationsByIdsOnce(ids: Set<String>): List<Donation> {
        if (ids.isEmpty()) return emptyList()
        val results = mutableListOf<Donation>()
        for (id in ids) {
            runCatching {
                val snap = db.collection("donations").document(id).get().await()
                if (snap.exists()) {
                    snap.toObject(Donation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.let { results += it }
                }
            }
        }
        return results.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

    suspend fun findDonationsByMobileAndName(mobileNumber: String, donorName: String): Result<List<Donation>> {
        val lookupKey = IdGenerators.computeLookupKey(mobileNumber, donorName)
        val path = "donation_lookup/$lookupKey"
        return try {
            val lookupSnap = db.collection("donation_lookup").document(lookupKey).get().await()
            if (!lookupSnap.exists()) return Result.success(emptyList())
            val rawIds = (lookupSnap.get("donationIds") as? List<*>)
                ?.mapNotNull { it as? String }
                ?.filter { it.isNotBlank() }
                .orEmpty()
            if (rawIds.isEmpty()) return Result.success(emptyList())
            val found = mutableListOf<Donation>()
            for (docId in rawIds.takeLast(20)) {
                val snap = db.collection("donations").document(docId).get().await()
                if (snap.exists()) {
                    snap.toObject(Donation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.let { donation ->
                            found += donation
                            coreRepo.submissionStore.addDonationId(donation.id)
                        }
                }
            }
            Result.success(found.sortedByDescending { it.createdAt ?: Timestamp(0, 0) })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun findDonationsAsAdminByMobileAndName(mobileNumber: String, donorName: String): Result<List<Donation>> {
        val cleanMobile = IdGenerators.normalizeMobile(mobileNumber)
        val cleanName = IdGenerators.normalizeNameForLookup(donorName)
        val path = "donations"
        return try {
            requireAdminUserId()
            val snap = db.collection("donations")
                .whereEqualTo("mobileNumber", cleanMobile)
                .get()
                .await()
            val candidates = snap.toObjects(Donation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val matched = candidates.filter {
                val n = IdGenerators.normalizeNameForLookup(it.donorName)
                n == cleanName || n.contains(cleanName) || cleanName.contains(n)
            }.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            matched.forEach { d ->
                coreRepo.submissionStore.addDonationId(d.id)
                ensureDonationLookupIndexed(d.id, d.mobileNumber, d.donorName)
            }
            Result.success(matched)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeAllDonations(): Flow<List<Donation>> =
        db.collection("donations")
            .snapshots()
            .map { snap ->
                snap.toObjects(Donation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun verifyDonation(
        donation: Donation,
        newStatus: String,
        adminEmail: String,
        adminNote: String
    ): Result<Unit> {
        val path = "donations/${donation.id}"
        return try {
            requireAdminUserId()
            db.collection("donations").document(donation.id).update(
                mapOf(
                    "status" to newStatus,
                    "verifiedBy" to adminEmail.trim(),
                    "adminNote" to adminNote.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            ensureDonationLookupIndexed(donation.id, donation.mobileNumber, donation.donorName)
            coreRepo.sendUserNotification(
                targetUserId = donation.userId,
                title = "Donation $newStatus",
                titleBn = if (newStatus == "VERIFIED") "অনুদান যাচাইকৃত হয়েছে" else "অনুদান আপডেট ($newStatus)",
                message = "Receipt ${donation.receiptNumber} (₹${donation.amount.toInt()}) marked $newStatus.",
                messageBn = "রসিদ ${donation.receiptNumber} (₹${donation.amount.toInt()}) — স্ট্যাটাস: $newStatus।",
                category = "DONATION"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeExpenses(): Flow<List<Expense>> =
        db.collection("expenses")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(Expense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun addExpense(
        title: String,
        category: String,
        amount: Double,
        expenseDate: String,
        notes: String
    ): Result<Unit> {
        var path = "expenses"
        return try {
            val uid = requireAdminUserId()
            val docRef = db.collection("expenses").document()
            path = docRef.path
            val payload = mapOf(
                "title" to title.trim(),
                "category" to category.trim(),
                "amount" to amount,
                "expenseDate" to expenseDate.trim(),
                "notes" to notes.trim().ifEmpty { null },
                "visibility" to "PUBLIC",
                "recordedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        val path = "expenses/$expenseId"
        return try {
            requireAdminUserId()
            db.collection("expenses").document(expenseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- BLOOD DONORS & EMERGENCY BLOOD REQUESTS ---

    suspend fun registerBloodDonor(donor: BloodDonor): Result<Unit> {
        var path = "blood_donors"
        return try {
            val actorId = coreRepo.resolveActorId()
            val cleanMobile = IdGenerators.normalizeMobile(donor.mobileNumber)
            val docRef = db.collection("blood_donors").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to actorId,
                "donorName" to donor.donorName.trim(),
                "mobileNumber" to cleanMobile,
                "bloodGroup" to donor.bloodGroup,
                "district" to donor.district.trim(),
                "block" to donor.block.trim(),
                "village" to donor.village.trim(),
                "lastDonationDate" to donor.lastDonationDate.trim().ifEmpty { null },
                "available" to donor.available,
                "consentToShare" to donor.consentToShare,
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            ensureBloodDonorLookupIndexed(
                donorDocId = docRef.id,
                bloodGroup = donor.bloodGroup,
                mobileNumber = cleanMobile,
                donorName = donor.donorName
            )
            coreRepo.submissionStore.addBloodDonorId(docRef.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureBloodDonorLookupIndexed(
        donorDocId: String,
        bloodGroup: String,
        mobileNumber: String,
        donorName: String
    ) {
        if (donorDocId.isBlank() || bloodGroup.isBlank() || mobileNumber.isBlank() || donorName.isBlank()) return
        runCatching {
            val cleanMobile = IdGenerators.normalizeMobile(mobileNumber)
            val lookupKey = IdGenerators.computeLookupKey(cleanMobile, donorName)
            val docRef = db.collection("blood_donor_lookup").document(lookupKey)
            if (!docRef.get().await().exists()) {
                docRef.set(
                    mapOf(
                        "donorDocId" to donorDocId,
                        "bloodGroup" to bloodGroup,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun getBloodDonorsByIdsOnce(ids: Set<String>): List<BloodDonor> {
        if (ids.isEmpty()) return emptyList()
        val results = mutableListOf<BloodDonor>()
        for (id in ids) {
            runCatching {
                val snap = db.collection("blood_donors").document(id).get().await()
                if (snap.exists()) {
                    snap.toObject(BloodDonor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.let { results += it }
                }
            }
        }
        return results.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

    suspend fun findBloodDonorByMobileAndName(mobileNumber: String, donorName: String): Result<BloodDonor?> {
        val lookupKey = IdGenerators.computeLookupKey(mobileNumber, donorName)
        val path = "blood_donor_lookup/$lookupKey"
        return try {
            val lookupSnap = db.collection("blood_donor_lookup").document(lookupKey).get().await()
            if (!lookupSnap.exists()) return Result.success(null)
            val donorDocId = lookupSnap.getString("donorDocId").orEmpty()
            if (donorDocId.isBlank()) return Result.success(null)
            val donorSnap = db.collection("blood_donors").document(donorDocId).get().await()
            if (!donorSnap.exists()) return Result.success(null)
            val donor = donorSnap.toObject(BloodDonor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (donor != null) {
                coreRepo.submissionStore.addBloodDonorId(donor.id)
            }
            Result.success(donor)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun findBloodDonorAsAdminByMobileAndName(mobileNumber: String, donorName: String): Result<BloodDonor?> {
        val cleanMobile = IdGenerators.normalizeMobile(mobileNumber)
        val cleanName = IdGenerators.normalizeNameForLookup(donorName)
        val path = "blood_donors"
        return try {
            requireAdminUserId()
            val snap = db.collection("blood_donors")
                .whereEqualTo("mobileNumber", cleanMobile)
                .get()
                .await()
            val candidates = snap.toObjects(BloodDonor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val matched = candidates.firstOrNull {
                IdGenerators.normalizeNameForLookup(it.donorName) == cleanName
            } ?: candidates.firstOrNull {
                val n = IdGenerators.normalizeNameForLookup(it.donorName)
                n.contains(cleanName) || cleanName.contains(n)
            }
            if (matched != null) {
                coreRepo.submissionStore.addBloodDonorId(matched.id)
                ensureBloodDonorLookupIndexed(matched.id, matched.bloodGroup, matched.mobileNumber, matched.donorName)
            }
            Result.success(matched)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun updateBloodDonorAvailability(
        donorId: String,
        available: Boolean,
        consentToShare: Boolean
    ): Result<Unit> {
        val path = "blood_donors/$donorId"
        return try {
            db.collection("blood_donors").document(donorId).update(
                mapOf(
                    "available" to available,
                    "consentToShare" to consentToShare,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeConsentedBloodDonors(): Flow<List<BloodDonor>> =
        db.collection("blood_donors")
            .whereEqualTo("consentToShare", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(BloodDonor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeBloodDonorsByIds(ids: Set<String>): Flow<List<BloodDonor>> =
        coreRepo.observeDocumentsByIds("blood_donors", ids, BloodDonor::class.java) { it.createdAt }

    fun observeAllBloodDonors(): Flow<List<BloodDonor>> =
        db.collection("blood_donors")
            .snapshots()
            .map { snap ->
                snap.toObjects(BloodDonor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun updateBloodDonorStatus(donor: BloodDonor, newStatus: String): Result<Unit> {
        val path = "blood_donors/${donor.id}"
        return try {
            requireAdminUserId()
            db.collection("blood_donors").document(donor.id).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            ensureBloodDonorLookupIndexed(donor.id, donor.bloodGroup, donor.mobileNumber, donor.donorName)
            coreRepo.sendUserNotification(
                targetUserId = donor.userId,
                title = "Blood Donor $newStatus",
                titleBn = if (newStatus == "APPROVED") "রক্তদাতা অনুমোদিত হয়েছে" else "রক্তদাতা আপডেট ($newStatus)",
                message = "Your blood donor registration (${donor.bloodGroup}) is now $newStatus.",
                messageBn = "আপনার রক্তদাতা নিবন্ধন (${donor.bloodGroup}) — স্ট্যাটাস: $newStatus।",
                category = "BLOOD_ALERT"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBloodDonor(donorId: String): Result<Unit> {
        val path = "blood_donors/$donorId"
        return try {
            requireAdminUserId()
            db.collection("blood_donors").document(donorId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitBloodRequest(request: BloodRequest): Result<Unit> {
        var path = "blood_requests"
        return try {
            val actorId = coreRepo.resolveActorId()
            val cleanContact = IdGenerators.normalizeMobile(request.contactNumber)
            val docRef = db.collection("blood_requests").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to actorId,
                "patientName" to request.patientName.trim(),
                "hospitalName" to request.hospitalName.trim(),
                "bloodGroup" to request.bloodGroup,
                "unitsNeeded" to request.unitsNeeded.coerceIn(1L, 20L),
                "hospitalLocation" to request.hospitalLocation.trim(),
                "contactNumber" to cleanContact,
                "emergencyDate" to request.emergencyDate.trim(),
                "details" to request.details.trim().ifEmpty { null },
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            coreRepo.submissionStore.addBloodRequestId(docRef.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeVerifiedBloodRequests(): Flow<List<BloodRequest>> =
        db.collection("blood_requests")
            .whereEqualTo("status", "VERIFIED")
            .snapshots()
            .map { snap ->
                snap.toObjects(BloodRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeBloodRequestsByIds(ids: Set<String>): Flow<List<BloodRequest>> =
        coreRepo.observeDocumentsByIds("blood_requests", ids, BloodRequest::class.java) { it.createdAt }

    fun observeAllBloodRequests(): Flow<List<BloodRequest>> =
        db.collection("blood_requests")
            .snapshots()
            .map { snap ->
                snap.toObjects(BloodRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun updateBloodRequestStatus(request: BloodRequest, status: String): Result<Unit> {
        val path = "blood_requests/${request.id}"
        return try {
            requireAdminUserId()
            db.collection("blood_requests").document(request.id).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            coreRepo.sendUserNotification(
                targetUserId = request.userId,
                title = "Blood Request $status",
                titleBn = "জরুরি রক্তের আবেদন ($status)",
                message = "Blood request for ${request.patientName} (${request.bloodGroup}) is now $status.",
                messageBn = "${request.patientName} (${request.bloodGroup}) এর রক্তের আবেদন এখন $status।",
                category = "BLOOD_ALERT"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- VOLUNTEERS ---

    suspend fun registerVolunteer(volunteer: Volunteer): Result<Volunteer> {
        var path = "volunteers"
        return try {
            val actorId = coreRepo.resolveActorId()
            val cleanMobile = IdGenerators.normalizeMobile(volunteer.mobileNumber)
            val volId = IdGenerators.generateVolunteerId()
            val docRef = db.collection("volunteers").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to actorId,
                "volunteerIdCode" to volId,
                "fullName" to volunteer.fullName.trim(),
                "photoMediaId" to volunteer.photoMediaId.trim().ifEmpty { null },
                "mobileNumber" to cleanMobile,
                "address" to volunteer.address.trim(),
                "district" to volunteer.district.trim(),
                "skills" to volunteer.skills.trim(),
                "interestedActivities" to volunteer.interestedActivities.trim(),
                "availability" to volunteer.availability.trim(),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            coreRepo.submissionStore.addVolunteerId(docRef.id)
            Result.success(
                volunteer.copy(
                    id = docRef.id,
                    userId = actorId,
                    volunteerIdCode = volId,
                    mobileNumber = cleanMobile,
                    status = "PENDING"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeVolunteersByIds(ids: Set<String>): Flow<List<Volunteer>> =
        coreRepo.observeDocumentsByIds("volunteers", ids, Volunteer::class.java) { it.createdAt }

    fun observeAllVolunteers(): Flow<List<Volunteer>> =
        db.collection("volunteers")
            .snapshots()
            .map { snap ->
                snap.toObjects(Volunteer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun updateVolunteerStatus(
        volunteer: Volunteer,
        status: String,
        remarks: String
    ): Result<Unit> {
        val path = "volunteers/${volunteer.id}"
        return try {
            requireAdminUserId()
            db.collection("volunteers").document(volunteer.id).update(
                mapOf(
                    "status" to status,
                    "adminRemarks" to remarks.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            coreRepo.sendUserNotification(
                targetUserId = volunteer.userId,
                title = "Volunteer Application $status",
                titleBn = "স্বেচ্ছাসেবক আবেদন ($status)",
                message = "Volunteer ID ${volunteer.volunteerIdCode} is now $status. ${remarks.trim()}".trim(),
                messageBn = "স্বেচ্ছাসেবক আইডি ${volunteer.volunteerIdCode} — স্ট্যাটাস: $status। ${remarks.trim()}".trim(),
                category = "VOLUNTEER"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
