package com.example.i18n

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppLanguage(val code: String, val label: String) {
    BENGALI("bn", "বাংলা"),
    ENGLISH("en", "English")
}

private val Context.languageDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ichchashakti_settings"
)

class LanguagePreferenceStore(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("app_language")

    val languageFlow: Flow<AppLanguage> = context.languageDataStore.data.map { prefs ->
        when (prefs[keyLanguage]) {
            AppLanguage.ENGLISH.code -> AppLanguage.ENGLISH
            else -> AppLanguage.BENGALI
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.languageDataStore.edit { prefs ->
            prefs[keyLanguage] = language.code
        }
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.BENGALI }

@Composable
fun t(bn: String, en: String): String {
    return if (LocalAppLanguage.current == AppLanguage.BENGALI) bn else en
}

fun tr(lang: AppLanguage, bn: String, en: String): String {
    return if (lang == AppLanguage.BENGALI) bn else en
}

fun statusLabel(status: String, lang: AppLanguage): String = when (status.uppercase()) {
    "PENDING" -> tr(lang, "অপেক্ষমাণ", "Pending")
    "APPROVED" -> tr(lang, "অনুমোদিত", "Approved")
    "VERIFIED" -> tr(lang, "যাচাইকৃত", "Verified")
    "REJECTED" -> tr(lang, "প্রত্যাখ্যাত", "Rejected")
    "FULFILLED" -> tr(lang, "সম্পন্ন", "Fulfilled")
    "SUBMITTED" -> tr(lang, "জমা হয়েছে", "Submitted")
    "IN_REVIEW" -> tr(lang, "পর্যালোচনাধীন", "In Review")
    "RESOLVED" -> tr(lang, "সমাধান হয়েছে", "Resolved")
    "CLOSED" -> tr(lang, "বন্ধ", "Closed")
    "UPCOMING" -> tr(lang, "আসন্ন", "Upcoming")
    "COMPLETED" -> tr(lang, "সম্পন্ন", "Completed")
    else -> status
}

fun memberCategoryLabel(category: String, lang: AppLanguage): String = when (category.uppercase()) {
    "GENERAL" -> tr(lang, "সাধারণ সদস্য", "General Member")
    "LIFETIME" -> tr(lang, "আজীবন সদস্য", "Lifetime Member")
    "YOUTH" -> tr(lang, "যুব সদস্য", "Youth Member")
    "SENIOR" -> tr(lang, "প্রবীণ সদস্য", "Senior Member")
    "PATRON" -> tr(lang, "পৃষ্ঠপোষক", "Patron")
    else -> category
}

fun genderLabel(gender: String, lang: AppLanguage): String = when (gender.uppercase()) {
    "MALE" -> tr(lang, "পুরুষ", "Male")
    "FEMALE" -> tr(lang, "মহিলা", "Female")
    "OTHER" -> tr(lang, "অন্যান্য", "Other")
    else -> gender
}

fun eventCategoryLabel(category: String, lang: AppLanguage): String = when (category.uppercase()) {
    "AWARENESS" -> tr(lang, "সামাজিক সচেতনতা", "Social Awareness")
    "BLOOD_CAMP" -> tr(lang, "রক্তদান শিবির", "Blood Donation Camp")
    "EDUCATION" -> tr(lang, "শিক্ষামূলক কর্মসূচি", "Educational Program")
    "FOOD_DRIVE" -> tr(lang, "খাদ্য বিতরণ", "Food Distribution")
    "MEDICAL_CAMP" -> tr(lang, "স্বাস্থ্য শিবির", "Medical Camp")
    "ENVIRONMENT" -> tr(lang, "পরিবেশ সুরক্ষা", "Environmental Activity")
    else -> tr(lang, "অন্যান্য", "Other")
}

fun helpCategoryLabel(category: String, lang: AppLanguage): String = when (category.uppercase()) {
    "EMERGENCY" -> tr(lang, "জরুরি সহায়তা", "Emergency Help")
    "EDUCATION" -> tr(lang, "শিক্ষা সহায়তা", "Education Support")
    "MEDICAL" -> tr(lang, "চিকিৎসা সহায়তা", "Medical Support")
    "FOOD" -> tr(lang, "খাদ্য সহায়তা", "Food Support")
    "COMPLAINT" -> tr(lang, "অভিযোগ ও পরামর্শ", "Complaint & Suggestion")
    else -> category
}

fun announcementTypeLabel(type: String, lang: AppLanguage): String = when (type.uppercase()) {
    "NEWS" -> tr(lang, "সংবাদ", "News")
    "NOTICE" -> tr(lang, "বিজ্ঞপ্তি", "Notice")
    "EVENT" -> tr(lang, "অনুষ্ঠান", "Event")
    "BLOOD_ALERT" -> tr(lang, "জরুরি রক্তের আবেদন", "Blood Alert")
    else -> tr(lang, "সাধারণ", "General")
}
