package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object NgoConstants {
    val BLOOD_GROUPS = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
    val MEMBER_CATEGORIES = listOf("GENERAL", "LIFETIME", "YOUTH", "SENIOR", "PATRON")
    val GENDERS = listOf("MALE", "FEMALE", "OTHER")
    val EVENT_CATEGORIES = listOf("AWARENESS", "BLOOD_CAMP", "EDUCATION", "FOOD_DRIVE", "MEDICAL_CAMP", "ENVIRONMENT", "OTHER")
    val HELP_CATEGORIES = listOf("EMERGENCY", "EDUCATION", "MEDICAL", "FOOD", "COMPLAINT")
    val ANNOUNCEMENT_TYPES = listOf("NEWS", "NOTICE", "EVENT", "BLOOD_ALERT", "GENERAL")
    val QUICK_DONATION_AMOUNTS = listOf(50, 100, 200, 500, 1000)
    const val BOOTSTRAP_ADMIN_PHONE = "+919242881123"
    const val DEFAULT_REGISTRATION_NUMBER = "S0057909"
}

object IdGenerators {
    private fun yearSuffix(): String = SimpleDateFormat("yyyy", Locale.US).format(Date())

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun generateMembershipId(): String =
        "ICH-MEM-${yearSuffix()}-${Random.nextInt(10000, 99999)}"

    fun generateReceiptNumber(): String =
        "ICH-RCP-${yearSuffix()}-${Random.nextInt(10000, 99999)}"

    fun generateVolunteerId(): String =
        "ICH-VOL-${yearSuffix()}-${Random.nextInt(10000, 99999)}"

    fun normalizeMobile(input: String): String {
        val digits = input.filter { it.isDigit() }
        return when {
            digits.length == 12 && digits.startsWith("91") -> digits.takeLast(10)
            digits.length == 11 && digits.startsWith("0") -> digits.takeLast(10)
            else -> digits
        }
    }

    fun normalizeNameForLookup(name: String): String =
        name.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

    fun computeLookupKey(mobileNumber: String, fullName: String): String {
        val cleanMobile = normalizeMobile(mobileNumber)
        val cleanName = normalizeNameForLookup(fullName)
        val input = "$cleanMobile|$cleanName"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun formatTimestamp(ts: Timestamp?): String {
        val date = ts?.toDate() ?: return "-"
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(date)
    }
}

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val name: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NgoConfig(
    @DocumentId val id: String = "",
    val ngoNameBn: String = "ইচ্ছাশক্তি",
    val ngoNameEn: String = "ইচ্ছাশক্তি",
    val registrationNumber: String = NgoConstants.DEFAULT_REGISTRATION_NUMBER,
    val welcomeMessageBn: String = "মানবতার সেবায়, একসাথে আগামীর পথে — ইচ্ছাশক্তি সমাজকল্যাণ সংস্থায় আপনাকে স্বাগতম।",
    val welcomeMessageEn: String = "Serving humanity together for a brighter tomorrow — Welcome to Ichchashakti Social Welfare NGO.",
    val aboutBn: String = "ইচ্ছাশক্তি একটি নিবন্ধিত অলাভজনক সমাজকল্যাণ সংস্থা, যা রক্তদান, শিক্ষা সহায়তা, খাদ্য বিতরণ, স্বাস্থ্য শিবির এবং পরিবেশ সুরক্ষায় কাজ করে চলেছে।",
    val aboutEn: String = "Ichchashakti is a dedicated non-profit social welfare organization working in blood donation, educational support, food distribution, medical camps, and environmental care.",
    val missionBn: String = "অসহায় ও প্রান্তিক মানুষের পাশে দাঁড়িয়ে জরুরি রক্ত, শিক্ষা, খাদ্য ও চিকিৎসা সহায়তা পৌঁছে দেওয়া।",
    val missionEn: String = "To stand beside underprivileged communities with timely blood support, education, nutrition, and healthcare access.",
    val visionBn: String = "একটি সুস্থ, শিক্ষিত, সহমর্মী এবং স্বনির্ভর সমাজ গড়ে তোলা।",
    val visionEn: String = "To build a healthy, educated, compassionate, and self-reliant society.",
    val emergencyPhone: String = "",
    val whatsappNumber: String = "",
    val supportEmail: String = "",
    val officeAddress: String = "",
    val facebookUrl: String = "",
    val websiteUrl: String = "",
    val upiId: String = "",
    val donationQrDataUrl: String = "",
    val logoDataUrl: String = "",
    val privacyPolicyEn: String = "Ichchashakti respects your privacy. Member addresses, phone numbers, and payment proofs are stored securely in Firebase Firestore and accessible only to you and verified NGO administrators. Blood donor phone numbers are shared only when you explicitly grant consent.",
    val privacyPolicyBn: String = "ইচ্ছাশক্তি আপনার ব্যক্তিগত তথ্যের গোপনীয়তা রক্ষা করে। সদস্যদের ঠিকানা, ফোন নম্বর ও পেমেন্ট প্রমাণ কেবল আপনি এবং অনুমোদিত অ্যাডমিন দেখতে পারেন। রক্তদাতার নম্বর কেবল আপনার সম্মতি থাকলেই প্রদর্শিত হয়।",
    val termsEn: String = "By registering as a member, volunteer, or blood donor with Ichchashakti, you agree to provide accurate details. Donations are marked verified only after official NGO admin review.",
    val termsBn: String = "ইচ্ছাশক্তিতে সদস্য, স্বেচ্ছাসেবক বা রক্তদাতা হিসেবে নিবন্ধন করার সময় সঠিক তথ্য প্রদান করা আবশ্যক। অনুদান কেবল অ্যাডমিন যাচাইকরণের পরেই নিশ্চিত হিসেবে গণ্য হবে।",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NgoStats(
    @DocumentId val id: String = "",
    val totalMembers: Long = 0L,
    val totalBloodDonors: Long = 0L,
    val totalVolunteers: Long = 0L,
    val totalDonationsAmount: Double = 0.0,
    val totalDonationsCount: Long = 0L,
    val totalExpensesAmount: Double = 0.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Member(
    @DocumentId val id: String = "",
    val userId: String = "",
    val membershipId: String = "",
    val fullName: String = "",
    val parentName: String = "",
    val dob: String = "",
    val gender: String = "MALE",
    val bloodGroup: String = "",
    val mobileNumber: String = "",
    val whatsappNumber: String = "",
    val email: String = "",
    val fullAddress: String = "",
    val village: String = "",
    val postOffice: String = "",
    val policeStation: String = "",
    val district: String = "",
    val state: String = "",
    val pinCode: String = "",
    val photoMediaId: String = "",
    val membershipCategory: String = "GENERAL",
    val registrationDate: String = "",
    val status: String = "PENDING",
    val adminRemarks: String = "",
    val editAllowed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Donation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val receiptNumber: String = "",
    val donorName: String = "",
    val mobileNumber: String = "",
    val amount: Double = 0.0,
    val purpose: String = "",
    val paymentScreenshotMediaId: String = "",
    val upiReference: String = "",
    val status: String = "PENDING",
    val verifiedBy: String = "",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "",
    val amount: Double = 0.0,
    val expenseDate: String = "",
    val notes: String = "",
    val visibility: String = "PUBLIC",
    val recordedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BloodDonor(
    @DocumentId val id: String = "",
    val userId: String = "",
    val donorName: String = "",
    val mobileNumber: String = "",
    val bloodGroup: String = "O+",
    val district: String = "",
    val block: String = "",
    val village: String = "",
    val lastDonationDate: String = "",
    val available: Boolean = true,
    val consentToShare: Boolean = false,
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BloodRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientName: String = "",
    val hospitalName: String = "",
    val bloodGroup: String = "O+",
    val unitsNeeded: Long = 1L,
    val hospitalLocation: String = "",
    val contactNumber: String = "",
    val emergencyDate: String = "",
    val details: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Volunteer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val volunteerIdCode: String = "",
    val fullName: String = "",
    val photoMediaId: String = "",
    val mobileNumber: String = "",
    val address: String = "",
    val district: String = "",
    val skills: String = "",
    val interestedActivities: String = "",
    val availability: String = "",
    val status: String = "PENDING",
    val adminRemarks: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NgoEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val titleBn: String = "",
    val category: String = "AWARENESS",
    val description: String = "",
    val descriptionBn: String = "",
    val eventDate: String = "",
    val location: String = "",
    val status: String = "UPCOMING",
    val visibility: String = "PUBLIC",
    val photoMediaIds: List<String> = emptyList(),
    val videoUrl: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EventRegistration(
    @DocumentId val id: String = "",
    val eventId: String = "",
    val eventTitle: String = "",
    val userId: String = "",
    val attendeeName: String = "",
    val mobileNumber: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val titleBn: String = "",
    val body: String = "",
    val bodyBn: String = "",
    val type: String = "NEWS",
    val visibility: String = "PUBLIC",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HelpRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val requesterName: String = "",
    val mobileNumber: String = "",
    val category: String = "EMERGENCY",
    val subject: String = "",
    val description: String = "",
    val district: String = "",
    val status: String = "SUBMITTED",
    val adminResponse: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val titleBn: String = "",
    val message: String = "",
    val messageBn: String = "",
    val category: String = "NOTICE",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MediaAsset(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val category: String = "MEMBER_PHOTO",
    val visibility: String = "PRIVATE",
    val mimeType: String = "image/jpeg",
    val dataBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
