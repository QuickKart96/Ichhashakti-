package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.submissionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ichchashakti_local_submissions"
)

/**
 * Tracks only this device's own submitted Firestore document IDs so ordinary users
 * can view their own Membership Card, Donation Receipts, Volunteer ID, Event Registrations,
 * and Help Request responses live without needing any sign-in account.
 */
class LocalSubmissionStore(private val context: Context) {

    private val keyClientId = stringPreferencesKey("public_client_id")
    private val keyMembers = stringSetPreferencesKey("submitted_member_ids")
    private val keyDonations = stringSetPreferencesKey("submitted_donation_ids")
    private val keyBloodDonors = stringSetPreferencesKey("submitted_blood_donor_ids")
    private val keyBloodRequests = stringSetPreferencesKey("submitted_blood_request_ids")
    private val keyVolunteers = stringSetPreferencesKey("submitted_volunteer_ids")
    private val keyEventRegs = stringSetPreferencesKey("submitted_event_reg_ids")
    private val keyHelpRequests = stringSetPreferencesKey("submitted_help_request_ids")
    private val keyReadLocalNotifs = stringSetPreferencesKey("read_local_notif_ids")

    suspend fun getOrCreateClientId(): String {
        val existing = context.submissionDataStore.data.first()[keyClientId]
        if (!existing.isNullOrBlank()) return existing
        val generated = "pub_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        context.submissionDataStore.edit { prefs ->
            prefs[keyClientId] = generated
        }
        return generated
    }

    val memberIds: Flow<Set<String>> = context.submissionDataStore.data.map { it[keyMembers] ?: emptySet() }
    val donationIds: Flow<Set<String>> = context.submissionDataStore.data.map { it[keyDonations] ?: emptySet() }
    val bloodDonorIds: Flow<Set<String>> = context.submissionDataStore.data.map { it[keyBloodDonors] ?: emptySet() }
    val bloodRequestIds: Flow<Set<String>> = context.submissionDataStore.data.map { it[keyBloodRequests] ?: emptySet() }
    val volunteerIds: Flow<Set<String>> = context.submissionDataStore.data.map { it[keyVolunteers] ?: emptySet() }
    val eventRegIds: Flow<Set<String>> = context.submissionDataStore.data.map { it[keyEventRegs] ?: emptySet() }
    val helpRequestIds: Flow<Set<String>> = context.submissionDataStore.data.map { it[keyHelpRequests] ?: emptySet() }
    val readLocalNotifIds: Flow<Set<String>> = context.submissionDataStore.data.map { it[keyReadLocalNotifs] ?: emptySet() }

    suspend fun addMemberId(id: String) = addToSet(keyMembers, id)
    suspend fun addDonationId(id: String) = addToSet(keyDonations, id)
    suspend fun addBloodDonorId(id: String) = addToSet(keyBloodDonors, id)
    suspend fun addBloodRequestId(id: String) = addToSet(keyBloodRequests, id)
    suspend fun addVolunteerId(id: String) = addToSet(keyVolunteers, id)
    suspend fun addEventRegId(id: String) = addToSet(keyEventRegs, id)
    suspend fun addHelpRequestId(id: String) = addToSet(keyHelpRequests, id)
    suspend fun markLocalNotifRead(id: String) = addToSet(keyReadLocalNotifs, id)

    private suspend fun addToSet(key: Preferences.Key<Set<String>>, value: String) {
        if (value.isBlank()) return
        context.submissionDataStore.edit { prefs ->
            val current = prefs[key] ?: emptySet()
            prefs[key] = current + value
        }
    }
}
