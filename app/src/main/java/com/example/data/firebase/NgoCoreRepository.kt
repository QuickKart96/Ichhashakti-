package com.example.data.firebase

import android.util.LruCache
import com.example.data.local.LocalSubmissionStore
import com.example.data.model.AdminRecord
import com.example.data.model.Announcement
import com.example.data.model.EventRegistration
import com.example.data.model.HelpRequest
import com.example.data.model.MediaAsset
import com.example.data.model.NgoConfig
import com.example.data.model.NgoConstants
import com.example.data.model.NgoEvent
import com.example.data.model.NgoStats
import com.example.data.model.UserNotification
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NgoCoreRepository(
    val db: FirebaseFirestore,
    val submissionStore: LocalSubmissionStore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val mediaCache = LruCache<String, String>(40)

    private fun requireAdminUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Admin must sign in with an authorized mobile number to perform this action.")

    suspend fun resolveActorId(): String =
        auth.currentUser?.uid ?: submissionStore.getOrCreateClientId()

    inline fun <reified T : Any> observeDocumentsByIds(
        collection: String,
        ids: Set<String>,
        clazz: Class<T>,
        crossinline timestampOf: (T) -> Timestamp?
    ): Flow<List<T>> {
        if (ids.isEmpty()) return flowOf(emptyList())
        val flows: List<Flow<T?>> = ids.map { id ->
            db.collection(collection).document(id)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
        }
        return combine(flows) { array ->
            array.filterNotNull().sortedByDescending { timestampOf(it) ?: Timestamp(0, 0) }
        }
    }

    // --- ADMIN ROLE CHECK (STRICTLY AUTHENTICATED) ---

    fun observeIsAdmin(uid: String?, phoneNumber: String?): Flow<Boolean> {
        if (uid.isNullOrBlank()) return flowOf(false)
        val isBootstrapAdmin = phoneNumber?.trim() == NgoConstants.BOOTSTRAP_ADMIN_PHONE
        return db.collection("admins").document(uid)
            .snapshots()
            .map { snapshot -> isBootstrapAdmin || snapshot.exists() }
    }

    fun observeAdmins(): Flow<List<AdminRecord>> =
        db.collection("admins").snapshots()
            .map { snap ->
                snap.toObjects(AdminRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun addAdmin(targetUid: String, email: String, name: String): Result<Unit> {
        val path = "admins/$targetUid"
        return try {
            requireAdminUserId()
            val payload = mapOf(
                "userId" to targetUid.trim(),
                "email" to email.trim(),
                "name" to name.trim(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("admins").document(targetUid.trim()).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeAdmin(targetUid: String): Result<Unit> {
        val path = "admins/$targetUid"
        return try {
            requireAdminUserId()
            db.collection("admins").document(targetUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- NGO CONFIG & STATS ---

    fun observeNgoConfig(): Flow<NgoConfig> =
        db.collection("ngo_config").document("main")
            .snapshots()
            .map { snap ->
                val raw = if (snap.exists()) {
                    snap.toObject(NgoConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: NgoConfig()
                } else {
                    NgoConfig()
                }
                if (raw.registrationNumber.isBlank()) {
                    raw.copy(registrationNumber = NgoConstants.DEFAULT_REGISTRATION_NUMBER)
                } else {
                    raw
                }
            }

    suspend fun saveNgoConfig(config: NgoConfig): Result<Unit> {
        val path = "ngo_config/main"
        return try {
            requireAdminUserId()
            val payload = mapOf(
                "ngoNameBn" to config.ngoNameBn.trim().ifEmpty { "ইচ্ছাশক্তি" },
                "ngoNameEn" to config.ngoNameEn.trim().ifEmpty { "ইচ্ছাশক্তি" },
                "registrationNumber" to config.registrationNumber.trim().ifEmpty { NgoConstants.DEFAULT_REGISTRATION_NUMBER },
                "welcomeMessageBn" to config.welcomeMessageBn.trim(),
                "welcomeMessageEn" to config.welcomeMessageEn.trim(),
                "aboutBn" to config.aboutBn.trim(),
                "aboutEn" to config.aboutEn.trim(),
                "missionBn" to config.missionBn.trim(),
                "missionEn" to config.missionEn.trim(),
                "visionBn" to config.visionBn.trim(),
                "visionEn" to config.visionEn.trim(),
                "emergencyPhone" to config.emergencyPhone.trim(),
                "whatsappNumber" to config.whatsappNumber.trim(),
                "supportEmail" to config.supportEmail.trim(),
                "officeAddress" to config.officeAddress.trim(),
                "facebookUrl" to config.facebookUrl.trim(),
                "websiteUrl" to config.websiteUrl.trim(),
                "upiId" to config.upiId.trim(),
                "donationQrDataUrl" to config.donationQrDataUrl,
                "logoDataUrl" to config.logoDataUrl,
                "privacyPolicyEn" to config.privacyPolicyEn.trim(),
                "privacyPolicyBn" to config.privacyPolicyBn.trim(),
                "termsEn" to config.termsEn.trim(),
                "termsBn" to config.termsBn.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("ngo_config").document("main").set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeNgoStats(): Flow<NgoStats> =
        db.collection("ngo_stats").document("summary")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(NgoStats::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: NgoStats()
                } else {
                    NgoStats()
                }
            }

    suspend fun syncNgoStats(
        totalMembers: Long,
        totalBloodDonors: Long,
        totalVolunteers: Long,
        totalDonationsAmount: Double,
        totalDonationsCount: Long,
        totalExpensesAmount: Double
    ): Result<Unit> {
        val path = "ngo_stats/summary"
        return try {
            requireAdminUserId()
            val payload = mapOf(
                "totalMembers" to totalMembers.coerceAtLeast(0L),
                "totalBloodDonors" to totalBloodDonors.coerceAtLeast(0L),
                "totalVolunteers" to totalVolunteers.coerceAtLeast(0L),
                "totalDonationsAmount" to totalDonationsAmount.coerceAtLeast(0.0),
                "totalDonationsCount" to totalDonationsCount.coerceAtLeast(0L),
                "totalExpensesAmount" to totalExpensesAmount.coerceAtLeast(0.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("ngo_stats").document("summary").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- MEDIA ASSETS (COMPRESSED IMAGE UPLOADS) ---

    suspend fun uploadMediaAsset(
        category: String,
        visibility: String,
        mimeType: String,
        dataBase64: String
    ): Result<String> {
        var path = "media_assets"
        return try {
            val actorId = if (visibility == "PUBLIC") requireAdminUserId() else resolveActorId()
            val docRef = db.collection("media_assets").document()
            path = docRef.path
            val payload = mapOf(
                "ownerId" to actorId,
                "category" to category,
                "visibility" to visibility,
                "mimeType" to mimeType,
                "dataBase64" to dataBase64,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val dataUrl = "data:$mimeType;base64,$dataBase64"
            mediaCache.put(docRef.id, dataUrl)
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun getMediaDataUrl(mediaId: String): Result<String?> {
        if (mediaId.isBlank()) return Result.success(null)
        mediaCache.get(mediaId)?.let { return Result.success(it) }
        val path = "media_assets/$mediaId"
        return try {
            val snap = db.collection("media_assets").document(mediaId).get().await()
            val asset = snap.toObject(MediaAsset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (asset != null && asset.dataBase64.isNotBlank()) {
                val url = "data:${asset.mimeType};base64,${asset.dataBase64}"
                mediaCache.put(mediaId, url)
                Result.success(url)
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

    // --- ANNOUNCEMENTS ---

    fun observeAnnouncements(): Flow<List<Announcement>> =
        db.collection("announcements")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun createAnnouncement(
        title: String,
        titleBn: String,
        body: String,
        bodyBn: String,
        type: String
    ): Result<Unit> {
        var path = "announcements"
        return try {
            val uid = requireAdminUserId()
            val docRef = db.collection("announcements").document()
            path = docRef.path
            val payload = mapOf(
                "title" to title.trim(),
                "titleBn" to titleBn.trim().ifEmpty { null },
                "body" to body.trim(),
                "bodyBn" to bodyBn.trim().ifEmpty { null },
                "type" to type,
                "visibility" to "PUBLIC",
                "createdByUid" to uid,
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

    suspend fun deleteAnnouncement(id: String): Result<Unit> {
        val path = "announcements/$id"
        return try {
            requireAdminUserId()
            db.collection("announcements").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- EVENTS & EVENT REGISTRATIONS ---

    fun observePublicEvents(): Flow<List<NgoEvent>> =
        db.collection("events")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(NgoEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun createEvent(
        title: String,
        titleBn: String,
        category: String,
        description: String,
        descriptionBn: String,
        eventDate: String,
        location: String,
        status: String,
        photoMediaIds: List<String>,
        videoUrl: String
    ): Result<Unit> {
        var path = "events"
        return try {
            val uid = requireAdminUserId()
            val docRef = db.collection("events").document()
            path = docRef.path
            val payload = mapOf(
                "title" to title.trim(),
                "titleBn" to titleBn.trim().ifEmpty { null },
                "category" to category,
                "description" to description.trim(),
                "descriptionBn" to descriptionBn.trim().ifEmpty { null },
                "eventDate" to eventDate.trim(),
                "location" to location.trim(),
                "status" to status,
                "visibility" to "PUBLIC",
                "photoMediaIds" to photoMediaIds.take(6),
                "videoUrl" to videoUrl.trim().ifEmpty { null },
                "createdByUid" to uid,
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

    suspend fun updateEventStatus(eventId: String, newStatus: String): Result<Unit> {
        val path = "events/$eventId"
        return try {
            requireAdminUserId()
            db.collection("events").document(eventId).update(
                mapOf(
                    "status" to newStatus,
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

    suspend fun deleteEvent(eventId: String): Result<Unit> {
        val path = "events/$eventId"
        return try {
            requireAdminUserId()
            db.collection("events").document(eventId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun registerForEvent(
        eventId: String,
        eventTitle: String,
        attendeeName: String,
        mobileNumber: String,
        notes: String
    ): Result<Unit> {
        var path = "event_registrations"
        return try {
            val actorId = resolveActorId()
            val docRef = db.collection("event_registrations").document()
            path = docRef.path
            val payload = mapOf(
                "eventId" to eventId,
                "eventTitle" to eventTitle.trim(),
                "userId" to actorId,
                "attendeeName" to attendeeName.trim(),
                "mobileNumber" to mobileNumber.trim(),
                "notes" to notes.trim().ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            submissionStore.addEventRegId(docRef.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeEventRegistrationsByIds(ids: Set<String>): Flow<List<EventRegistration>> =
        observeDocumentsByIds("event_registrations", ids, EventRegistration::class.java) { it.createdAt }

    fun observeAllEventRegistrations(): Flow<List<EventRegistration>> =
        db.collection("event_registrations")
            .snapshots()
            .map { snap ->
                snap.toObjects(EventRegistration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    // --- HELP REQUESTS ---

    suspend fun submitHelpRequest(
        requesterName: String,
        mobileNumber: String,
        category: String,
        subject: String,
        description: String,
        district: String
    ): Result<Unit> {
        var path = "help_requests"
        return try {
            val actorId = resolveActorId()
            val docRef = db.collection("help_requests").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to actorId,
                "requesterName" to requesterName.trim(),
                "mobileNumber" to mobileNumber.trim(),
                "category" to category,
                "subject" to subject.trim(),
                "description" to description.trim(),
                "district" to district.trim(),
                "status" to "SUBMITTED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            submissionStore.addHelpRequestId(docRef.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeHelpRequestsByIds(ids: Set<String>): Flow<List<HelpRequest>> =
        observeDocumentsByIds("help_requests", ids, HelpRequest::class.java) { it.createdAt }

    fun observeAllHelpRequests(): Flow<List<HelpRequest>> =
        db.collection("help_requests")
            .snapshots()
            .map { snap ->
                snap.toObjects(HelpRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun respondHelpRequest(
        request: HelpRequest,
        newStatus: String,
        adminResponse: String
    ): Result<Unit> {
        val path = "help_requests/${request.id}"
        return try {
            requireAdminUserId()
            val updates = mapOf(
                "status" to newStatus,
                "adminResponse" to adminResponse.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("help_requests").document(request.id).update(updates).await()
            sendUserNotification(
                targetUserId = request.userId,
                title = "Help Request Updated ($newStatus)",
                titleBn = "সহায়তা আবেদন আপডেট ($newStatus)",
                message = "${request.subject}: ${adminResponse.trim().ifEmpty { "Status changed to $newStatus" }}",
                messageBn = "${request.subject}: ${adminResponse.trim().ifEmpty { "স্ট্যাটাস: $newStatus" }}",
                category = "HELP"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PER-USER NOTIFICATIONS (OPTIONAL FOR SIGNED-IN ACCOUNTS) ---

    fun observeUserNotifications(uid: String?): Flow<List<UserNotification>> {
        if (uid.isNullOrBlank()) return flowOf(emptyList())
        return db.collection("users").document(uid).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
    }

    suspend fun sendUserNotification(
        targetUserId: String,
        title: String,
        titleBn: String,
        message: String,
        messageBn: String,
        category: String
    ): Result<Unit> {
        if (targetUserId.isBlank() || targetUserId.startsWith("pub_")) return Result.success(Unit)
        var path = "users/$targetUserId/notifications"
        return try {
            requireAdminUserId()
            val docRef = db.collection("users").document(targetUserId).collection("notifications").document()
            path = docRef.path
            val payload = mapOf(
                "title" to title.trim(),
                "titleBn" to titleBn.trim().ifEmpty { null },
                "message" to message.trim(),
                "messageBn" to messageBn.trim().ifEmpty { null },
                "category" to category,
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun markNotificationRead(uid: String?, notifId: String): Result<Unit> {
        if (notifId.startsWith("local_")) {
            submissionStore.markLocalNotifRead(notifId)
            return Result.success(Unit)
        }
        if (uid.isNullOrBlank()) return Result.success(Unit)
        val path = "users/$uid/notifications/$notifId"
        return try {
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
