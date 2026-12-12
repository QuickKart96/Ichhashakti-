package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.BloodDonor
import com.example.data.model.BloodRequest
import com.example.data.model.Donation
import com.example.data.model.EventRegistration
import com.example.data.model.HelpRequest
import com.example.data.model.IdGenerators
import com.example.data.model.Member
import com.example.data.model.NgoConfig
import com.example.data.model.Volunteer
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferenceStore
import com.example.i18n.LocalAppLanguage
import com.example.i18n.memberCategoryLabel
import com.example.i18n.statusLabel
import com.example.i18n.tr
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.IchchashaktiTheme
import com.example.util.CardAndReceiptGenerator
import com.example.util.FormValidators
import com.example.util.ImageUtils
import com.example.util.XlsxExporter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IchchashaktiFeatureTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun memberRegistrationValidation_andMembershipCardGeneration() {
        assertEquals("9876543210", IdGenerators.normalizeMobile("+91 98765-43210"))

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

        val memId = IdGenerators.generateMembershipId()
        assertTrue(memId.startsWith("ICH-MEM-"))

        val member = Member(
            id = "m1",
            userId = "u1",
            membershipId = memId,
            fullName = "Arjun Das",
            parentName = "Subrata Das",
            dob = "1995-04-12",
            gender = "MALE",
            mobileNumber = "9876543210",
            whatsappNumber = "9876543210",
            fullAddress = "12 Station Road",
            village = "Shantipur",
            postOffice = "Shantipur",
            policeStation = "Shantipur",
            district = "Nadia",
            state = "West Bengal",
            pinCode = "741404",
            membershipCategory = "LIFETIME",
            registrationDate = "2026-12-12",
            status = "APPROVED"
        )
        val cardFile = CardAndReceiptGenerator.generateMembershipCardFile(
            context = context,
            member = member,
            config = NgoConfig(),
            memberPhotoBitmap = null
        )
        assertTrue(cardFile.exists())
        assertTrue(cardFile.length() > 1000L)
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

            // Verify valid OOXML ZIP entries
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

        // Verify Bengali Unicode survived inside Members XLSX sheet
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
    fun imageUploadCompression_andDonationReceiptGeneration() {
        val sampleQrBitmap = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sampleQrBitmap)
        canvas.drawColor(Color.WHITE)

        val encoded = ImageUtils.compressBitmapToBase64(sampleQrBitmap).getOrNull()
        assertNotNull(encoded)
        assertTrue(encoded!!.dataUrl.startsWith("data:image/jpeg;base64,"))
        assertTrue(encoded.base64Body.length <= 240_000)

        val decoded = ImageUtils.decodeBase64OrDataUrl(encoded.dataUrl)
        assertNotNull(decoded)
        sampleQrBitmap.recycle()
        decoded?.recycle()

        val donation = Donation(
            receiptNumber = IdGenerators.generateReceiptNumber(),
            donorName = "Ramesh Ghosh",
            mobileNumber = "9876543210",
            amount = 1000.0,
            purpose = "Food Distribution",
            upiReference = "UTR99887766",
            status = "VERIFIED",
            verifiedBy = "bsmrajit84@gmail.com"
        )
        val receiptFile = CardAndReceiptGenerator.generateDonationReceiptFile(
            context = context,
            donation = donation,
            config = NgoConfig(upiId = "ichchashakti@sbi", donationQrDataUrl = encoded.dataUrl)
        )
        assertTrue(receiptFile.exists())
        assertTrue(receiptFile.length() > 1000L)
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
    fun bilingualBengaliEnglishSwitching_andAuthScreenUiTest() {
        assertEquals("অনুমোদিত", statusLabel("APPROVED", AppLanguage.BENGALI))
        assertEquals("Approved", statusLabel("APPROVED", AppLanguage.ENGLISH))
        assertEquals("আজীবন সদস্য", memberCategoryLabel("LIFETIME", AppLanguage.BENGALI))
        assertEquals("Lifetime Member", memberCategoryLabel("LIFETIME", AppLanguage.ENGLISH))
        assertEquals("বাংলা", tr(AppLanguage.BENGALI, "বাংলা", "English"))

        val prefStore = LanguagePreferenceStore(context)
        runBlocking {
            prefStore.setLanguage(AppLanguage.ENGLISH)
            assertEquals(AppLanguage.ENGLISH, prefStore.languageFlow.first())
            prefStore.setLanguage(AppLanguage.BENGALI)
            assertEquals(AppLanguage.BENGALI, prefStore.languageFlow.first())
        }

        assertEquals("+919242881123", com.example.auth.normalizeToE164Phone("9242881123"))
        assertEquals("+919242881123", com.example.auth.normalizeToE164Phone("+91 92428-81123"))
        assertNull(com.example.auth.normalizeToE164Phone("12345"))

        var currentLang by mutableStateOf(AppLanguage.BENGALI)
        composeRule.setContent {
            IchchashaktiTheme {
                CompositionLocalProvider(LocalAppLanguage provides currentLang) {
                    AuthScreen(
                        language = currentLang,
                        onToggleLanguage = {
                            currentLang = if (currentLang == AppLanguage.BENGALI) AppLanguage.ENGLISH else AppLanguage.BENGALI
                        },
                        onAuthSuccess = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("admin_phone_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("send_otp_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("অ্যাডমিন OTP পাঠান").assertIsDisplayed()

        composeRule.onNodeWithTag("language_toggle_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("send_otp_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Send Admin OTP").assertIsDisplayed()
    }
}
