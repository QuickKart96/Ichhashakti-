package com.example.util

import com.example.data.model.IdGenerators
import com.example.data.model.NgoConstants
import com.example.i18n.AppLanguage
import com.example.i18n.tr

object FormValidators {

    fun validateMobile(mobile: String): Boolean {
        val clean = IdGenerators.normalizeMobile(mobile)
        return clean.length in 10..15 && clean.all { it.isDigit() }
    }

    fun validateEmailOptional(email: String): Boolean {
        val trimmed = email.trim()
        if (trimmed.isEmpty()) return true
        return trimmed.length <= 160 && trimmed.contains("@") && trimmed.contains(".")
    }

    fun validatePinCode(pin: String): Boolean {
        val clean = pin.trim()
        return clean.length in 4..12 && clean.all { it.isDigit() }
    }

    fun validateMemberForm(
        fullName: String,
        parentName: String,
        dob: String,
        gender: String,
        mobile: String,
        whatsapp: String,
        email: String,
        fullAddress: String,
        village: String,
        postOffice: String,
        policeStation: String,
        district: String,
        state: String,
        pinCode: String,
        category: String,
        lang: AppLanguage,
        bloodGroup: String = ""
    ): String? {
        if (fullName.trim().length < 2) return tr(lang, "সঠিক পূর্ণ নাম লিখুন", "Please enter a valid full name")
        if (parentName.trim().length < 2) return tr(lang, "পিতা/মাতার নাম লিখুন", "Please enter father's / mother's name")
        if (dob.trim().length < 4) return tr(lang, "জন্ম তারিখ লিখুন (যেমন 1995-08-15)", "Please enter date of birth (e.g. 1995-08-15)")
        if (gender !in NgoConstants.GENDERS) return tr(lang, "লিঙ্গ নির্বাচন করুন", "Please select gender")
        if (bloodGroup.isNotBlank() && bloodGroup !in NgoConstants.BLOOD_GROUPS) {
            return tr(lang, "সঠিক রক্তের গ্রুপ নির্বাচন করুন", "Please select a valid blood group")
        }
        if (!validateMobile(mobile)) return tr(lang, "সঠিক ১০ সংখ্যার মোবাইল নম্বর লিখুন", "Please enter a valid 10-digit mobile number")
        if (!validateMobile(whatsapp)) return tr(lang, "সঠিক হোয়াটসঅ্যাপ নম্বর লিখুন", "Please enter a valid WhatsApp number")
        if (!validateEmailOptional(email)) return tr(lang, "সঠিক ইমেইল লিখুন অথবা খালি রাখুন", "Please enter a valid email or leave blank")
        if (fullAddress.trim().length < 3) return tr(lang, "সম্পূর্ণ ঠিকানা লিখুন", "Please enter full address")
        if (village.trim().isEmpty()) return tr(lang, "গ্রাম/পাড়ার নাম লিখুন", "Please enter village / locality")
        if (postOffice.trim().isEmpty()) return tr(lang, "ডাকঘরের নাম লিখুন", "Please enter post office")
        if (policeStation.trim().isEmpty()) return tr(lang, "থানার নাম লিখুন", "Please enter police station")
        if (district.trim().isEmpty()) return tr(lang, "জেলার নাম লিখুন", "Please enter district")
        if (state.trim().isEmpty()) return tr(lang, "রাজ্যের নাম লিখুন", "Please enter state")
        if (!validatePinCode(pinCode)) return tr(lang, "সঠিক পিন কোড লিখুন", "Please enter a valid PIN code")
        if (category !in NgoConstants.MEMBER_CATEGORIES) return tr(lang, "সদস্যপদ ধরন নির্বাচন করুন", "Please select membership category")
        return null
    }

    fun validateDonationForm(
        donorName: String,
        mobile: String,
        amountText: String,
        purpose: String,
        lang: AppLanguage
    ): String? {
        if (donorName.trim().length < 2) return tr(lang, "দাতার নাম লিখুন", "Please enter donor name")
        if (!validateMobile(mobile)) return tr(lang, "সঠিক মোবাইল নম্বর লিখুন", "Please enter a valid mobile number")
        val amount = amountText.trim().toDoubleOrNull()
        if (amount == null || amount <= 0.0 || amount > 10_000_000.0) {
            return tr(lang, "সঠিক অনুদানের পরিমাণ লিখুন (₹১ এর বেশি)", "Please enter a valid donation amount (> ₹0)")
        }
        if (purpose.trim().length < 2) return tr(lang, "অনুদানের উদ্দেশ্য লিখুন", "Please enter donation purpose")
        return null
    }

    fun validateBloodDonorForm(
        donorName: String,
        mobile: String,
        bloodGroup: String,
        district: String,
        block: String,
        village: String,
        lang: AppLanguage
    ): String? {
        if (donorName.trim().length < 2) return tr(lang, "রক্তদাতার নাম লিখুন", "Please enter donor name")
        if (!validateMobile(mobile)) return tr(lang, "সঠিক মোবাইল নম্বর লিখুন", "Please enter a valid mobile number")
        if (bloodGroup !in NgoConstants.BLOOD_GROUPS) return tr(lang, "রক্তের গ্রুপ নির্বাচন করুন", "Please select blood group")
        if (district.trim().isEmpty()) return tr(lang, "জেলা লিখুন", "Please enter district")
        if (block.trim().isEmpty()) return tr(lang, "ব্লক লিখুন", "Please enter block")
        if (village.trim().isEmpty()) return tr(lang, "গ্রাম লিখুন", "Please enter village")
        return null
    }

    fun validateBloodRequestForm(
        patientName: String,
        hospitalName: String,
        bloodGroup: String,
        unitsText: String,
        location: String,
        contact: String,
        emergencyDate: String,
        lang: AppLanguage
    ): String? {
        if (patientName.trim().length < 2) return tr(lang, "রোগীর নাম লিখুন", "Please enter patient name")
        if (hospitalName.trim().length < 2) return tr(lang, "হাসপাতালের নাম লিখুন", "Please enter hospital name")
        if (bloodGroup !in NgoConstants.BLOOD_GROUPS) return tr(lang, "রক্তের গ্রুপ নির্বাচন করুন", "Please select required blood group")
        val units = unitsText.trim().toIntOrNull()
        if (units == null || units !in 1..20) return tr(lang, "সঠিক ইউনিট সংখ্যা লিখুন (১-২০)", "Please enter units needed (1–20)")
        if (location.trim().length < 2) return tr(lang, "হাসপাতালের অবস্থান লিখুন", "Please enter hospital location")
        if (!validateMobile(contact)) return tr(lang, "সঠিক যোগাযোগ নম্বর লিখুন", "Please enter a valid contact number")
        if (emergencyDate.trim().length < 4) return tr(lang, "জরুরি তারিখ লিখুন", "Please enter emergency date")
        return null
    }

    fun validateVolunteerForm(
        fullName: String,
        mobile: String,
        address: String,
        district: String,
        skills: String,
        activities: String,
        availability: String,
        lang: AppLanguage
    ): String? {
        if (fullName.trim().length < 2) return tr(lang, "স্বেচ্ছাসেবকের নাম লিখুন", "Please enter volunteer name")
        if (!validateMobile(mobile)) return tr(lang, "সঠিক মোবাইল নম্বর লিখুন", "Please enter a valid mobile number")
        if (address.trim().length < 3) return tr(lang, "ঠিকানা লিখুন", "Please enter address")
        if (district.trim().isEmpty()) return tr(lang, "জেলা লিখুন", "Please enter district")
        if (skills.trim().isEmpty()) return tr(lang, "দক্ষতা লিখুন", "Please enter skills")
        if (activities.trim().isEmpty()) return tr(lang, "আগ্রহী কার্যক্রম লিখুন", "Please enter interested activities")
        if (availability.trim().isEmpty()) return tr(lang, "উপলব্ধ সময় লিখুন", "Please enter availability")
        return null
    }

    fun validateHelpRequestForm(
        name: String,
        mobile: String,
        category: String,
        subject: String,
        description: String,
        district: String,
        lang: AppLanguage
    ): String? {
        if (name.trim().length < 2) return tr(lang, "আপনার নাম লিখুন", "Please enter your name")
        if (!validateMobile(mobile)) return tr(lang, "সঠিক মোবাইল নম্বর লিখুন", "Please enter a valid mobile number")
        if (category !in NgoConstants.HELP_CATEGORIES) return tr(lang, "সহায়তার ধরন নির্বাচন করুন", "Please select support category")
        if (subject.trim().length < 2) return tr(lang, "বিষয় লিখুন", "Please enter a subject")
        if (description.trim().length < 5) return tr(lang, "বিস্তারিত বিবরণ লিখুন (কমপক্ষে ৫ অক্ষর)", "Please enter detailed description (min 5 chars)")
        if (district.trim().isEmpty()) return tr(lang, "জেলা লিখুন", "Please enter district")
        return null
    }
}
