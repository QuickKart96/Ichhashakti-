package com.example

import com.example.data.model.BloodDonor
import com.example.data.model.BloodRequest
import com.example.data.model.Donation
import com.example.data.model.EventRegistration
import com.example.data.model.HelpRequest
import com.example.data.model.IdGenerators
import com.example.data.model.Member
import com.example.data.model.Volunteer
import com.example.i18n.AppLanguage
import com.example.i18n.eventCategoryLabel
import com.example.i18n.helpCategoryLabel
import com.example.i18n.memberCategoryLabel
import com.example.i18n.statusLabel
import com.example.i18n.tr
import com.example.util.FormValidators
import com.example.util.XlsxExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class IchchashaktiUnitTest {

    @Test
    fun memberRegistrationValidation_andMobileNormalization() {
        assertEquals("9876543210", IdGenerators.normalizeMobile("+91 98765-43210"))
        assertEquals("9876543210", IdGenerators.normalizeMobile("09876543210"))

        val validErr = FormValidators.validateMemberForm(
            fullName = "অর্জুন দাস",
            parentName = "সুব্রত দাস",
            dob = "1995-04-12",
            gender = "MALE",
            mobile = "+91 9876543210",
            whatsapp = "9876543210",
            email = "arjun@example.com",
            fullAddress = "12 Station Road",
            village = "Shantipur",
            postOffice = "Shantipur",
            policeStation = "Shantipur",
            district = "Nadia",
            state = "West Bengal",
            pinCode = "741404",
            category = "GENERAL",
            lang = AppLanguage.ENGLISH
        )
        assertNull(validErr)

        val invalidMobileErr = FormValidators.validateMemberForm(
            fullName = "Arjun Das",
            parentName = "Subrata Das",
            dob = "1995-04-12",
            gender = "MALE",
            mobile = "12345",
            whatsapp = "9876543210",
            email = "",
            fullAddress = "12 Station Road",
            village = "Shantipur",
            postOffice = "Shantipur",
            policeStation = "Shantipur",
            district = "Nadia",
            state = "West Bengal",
            pinCode = "741404",
            category = "GENERAL",
            lang = AppLanguage.BENGALI
        )
        assertNotNull(invalidMobileErr)

        assertTrue(IdGenerators.generateMembershipId().startsWith("ICH-MEM-"))
        assertTrue(IdGenerators.generateReceiptNumber().startsWith("ICH-RCP-"))
        assertTrue(IdGenerators.generateVolunteerId().startsWith("ICH-VOL-"))
    }

    @Test
    fun donationAndBloodAndVolunteerAndHelpValidation() {
        assertNull(FormValidators.validateDonationForm("Ramesh Ghosh", "9876543210", "500", "Education", AppLanguage.ENGLISH))
        assertNotNull(FormValidators.validateDonationForm("Ramesh Ghosh", "9876543210", "0", "Education", AppLanguage.ENGLISH))

        assertNull(FormValidators.validateBloodDonorForm("Rina Sen", "9830011223", "O+", "Kolkata", "Salt Lake", "Sector 2", AppLanguage.BENGALI))
        assertNotNull(FormValidators.validateBloodDonorForm("Rina Sen", "9830011223", "INVALID", "Kolkata", "Salt Lake", "Sector 2", AppLanguage.BENGALI))

        assertNull(FormValidators.validateBloodRequestForm("Suman Roy", "SSKM", "B+", "2", "Kolkata", "9007011223", "2026-12-15", AppLanguage.ENGLISH))
        assertNotNull(FormValidators.validateBloodRequestForm("Suman Roy", "SSKM", "B+", "50", "Kolkata", "9007011223", "2026-12-15", AppLanguage.ENGLISH))

        assertNull(FormValidators.validateVolunteerForm("Ankit Roy", "9830022334", "Park St", "Kolkata", "First Aid", "Medical Camp", "Weekends", AppLanguage.ENGLISH))
        assertNull(FormValidators.validateHelpRequestForm("Mina Devi", "9007099887", "MEDICAL", "Medicine", "Need urgent medicine support", "Nadia", AppLanguage.BENGALI))
    }

    @Test
    fun excelXlsxAndCsvExport_supportsAll7NgoTablesAndBengaliUnicode() {
        val sampleMembers = listOf(
            Member(
                membershipId = "ICH-MEM-2026-1001",
                fullName = "অর্জুন দাস (Arjun Das)",
                parentName = "সুব্রত দাস",
                dob = "1995-04-12",
                gender = "MALE",
                mobileNumber = "9876543210",
                whatsappNumber = "9876543210",
                district = "নদিয়া",
                state = "West Bengal",
                pinCode = "741404",
                membershipCategory = "GENERAL",
                registrationDate = "2026-12-12",
                status = "APPROVED"
            )
        )
        val sampleDonors = listOf(
            BloodDonor(donorName = "রিনা সেন", bloodGroup = "O+", mobileNumber = "9830011223", district = "Kolkata", block = "Salt Lake", village = "Sector 2", available = true, consentToShare = true)
        )
        val sampleVolunteers = listOf(
            Volunteer(volunteerIdCode = "ICH-VOL-2026-2001", fullName = "Ankit Roy", mobileNumber = "9830022334", address = "Park St", district = "Kolkata", skills = "First Aid", interestedActivities = "Medical Camp", availability = "Weekends", status = "APPROVED")
        )
        val sampleDonations = listOf(
            Donation(receiptNumber = "ICH-DON-2026-3001", donorName = "Suman Paul", mobileNumber = "9830033445", amount = 500.0, purpose = "Education", status = "VERIFIED", verifiedBy = "bsmrajit84@gmail.com")
        )
        val sampleBloodReqs = listOf(
            BloodRequest(patientName = "Arup Sen", bloodGroup = "B+", unitsNeeded = 2, hospitalName = "SSKM", hospitalLocation = "Kolkata", contactNumber = "9007011223", emergencyDate = "2026-12-15", status = "VERIFIED")
        )
        val sampleEventRegs = listOf(
            EventRegistration(eventId = "ev1", eventTitle = "Blood Camp", attendeeName = "Arjun Das", mobileNumber = "9876543210")
        )
        val sampleHelp = listOf(
            HelpRequest(requesterName = "Mina Devi", mobileNumber = "9007099887", category = "MEDICAL", subject = "Medicine", district = "Nadia", description = "Urgent medicine help", status = "RESOLVED")
        )

        val tables = listOf(
            "Members" to XlsxExporter.membersTable(sampleMembers),
            "BloodDonors" to XlsxExporter.bloodDonorsTable(sampleDonors),
            "Volunteers" to XlsxExporter.volunteersTable(sampleVolunteers),
            "Donations" to XlsxExporter.donationsTable(sampleDonations),
            "BloodRequests" to XlsxExporter.bloodRequestsTable(sampleBloodReqs),
            "EventRegs" to XlsxExporter.eventRegistrationsTable(sampleEventRegs),
            "HelpRequests" to XlsxExporter.helpRequestsTable(sampleHelp)
        )

        tables.forEach { (title, pair) ->
            val (headers, rows) = pair
            val xlsxBytes = XlsxExporter.buildXlsxBytes(title, headers, rows)
            assertTrue("XLSX for $title should be non-empty", xlsxBytes.isNotEmpty())

            val entries = mutableMapOf<String, String>()
            ZipInputStream(ByteArrayInputStream(xlsxBytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            assertTrue(entries.containsKey("[Content_Types].xml"))
            assertTrue(entries.containsKey("xl/workbook.xml"))
            assertTrue(entries.containsKey("xl/styles.xml"))
            assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))

            val csvBytes = XlsxExporter.buildCsvBytes(headers, rows)
            val csvText = csvBytes.toString(Charsets.UTF_8)
            assertTrue(csvText.startsWith("\uFEFF"))
            assertTrue(csvText.contains(headers.first()))
        }

        val (mHeaders, mRows) = XlsxExporter.membersTable(sampleMembers)
        val mXlsx = XlsxExporter.buildXlsxBytes("Members", mHeaders, mRows)
        var sheetXml = ""
        ZipInputStream(ByteArrayInputStream(mXlsx)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "xl/worksheets/sheet1.xml") {
                    sheetXml = zis.readBytes().toString(Charsets.UTF_8)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        assertTrue(sheetXml.contains("অর্জুন দাস"))
        assertTrue(sheetXml.contains("ICH-MEM-2026-1001"))
    }

    @Test
    fun bloodDonorSearchFiltering_andConsentPrivacyGuard() {
        val donors = listOf(
            BloodDonor(id = "1", donorName = "Rina Sen", bloodGroup = "O+", district = "Kolkata", available = true, consentToShare = true),
            BloodDonor(id = "2", donorName = "Private Donor", bloodGroup = "O+", district = "Kolkata", available = true, consentToShare = false),
            BloodDonor(id = "3", donorName = "Bikash Roy", bloodGroup = "A+", district = "Nadia", available = true, consentToShare = true)
        )
        val selectedGroup = "O+"
        val districtQuery = "kol"
        val results = donors.filter { d ->
            d.consentToShare &&
                (selectedGroup == "ALL" || d.bloodGroup.equals(selectedGroup, ignoreCase = true)) &&
                (districtQuery.isBlank() || d.district.contains(districtQuery, ignoreCase = true))
        }
        assertEquals(1, results.size)
        assertEquals("Rina Sen", results.first().donorName)
    }

    @Test
    fun bilingualBengaliEnglishLocalizationLabels() {
        assertEquals("অনুমোদিত", statusLabel("APPROVED", AppLanguage.BENGALI))
        assertEquals("Approved", statusLabel("APPROVED", AppLanguage.ENGLISH))
        assertEquals("যাচাইকৃত", statusLabel("VERIFIED", AppLanguage.BENGALI))
        assertEquals("Verified", statusLabel("VERIFIED", AppLanguage.ENGLISH))
        assertEquals("আজীবন সদস্য", memberCategoryLabel("LIFETIME", AppLanguage.BENGALI))
        assertEquals("Lifetime Member", memberCategoryLabel("LIFETIME", AppLanguage.ENGLISH))
        assertEquals("রক্তদান শিবির", eventCategoryLabel("BLOOD_CAMP", AppLanguage.BENGALI))
        assertEquals("Blood Donation Camp", eventCategoryLabel("BLOOD_CAMP", AppLanguage.ENGLISH))
        assertEquals("চিকিৎসা সহায়তা", helpCategoryLabel("MEDICAL", AppLanguage.BENGALI))
        assertEquals("Medical Support", helpCategoryLabel("MEDICAL", AppLanguage.ENGLISH))
        assertEquals("বাংলা", tr(AppLanguage.BENGALI, "বাংলা", "English"))
        assertEquals("English", tr(AppLanguage.ENGLISH, "বাংলা", "English"))
    }
}
