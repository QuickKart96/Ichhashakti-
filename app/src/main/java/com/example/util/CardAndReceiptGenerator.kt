package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.MediaStore
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.BloodDonor
import com.example.data.model.Donation
import com.example.data.model.IdGenerators
import com.example.data.model.Member
import com.example.data.model.NgoConfig
import com.example.data.model.NgoConstants
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object CardAndReceiptGenerator {

    fun generateMembershipCardFile(
        context: Context,
        member: Member,
        config: NgoConfig,
        memberPhotoBitmap: Bitmap?
    ): File {
        val width = 1080
        val height = 740
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Card Base
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FAFBF8") }
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 32f, 32f, bgPaint)

        // Emerald Green Top Header
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0D5839") }
        canvas.drawRect(0f, 0f, width.toFloat(), 170f, headerPaint)

        // Saffron Accent Ribbon
        val saffronPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E65100") }
        canvas.drawRect(0f, 170f, width.toFloat(), 184f, saffronPaint)

        // NGO Logo
        val logoBitmap = ImageUtils.decodeBase64OrDataUrl(config.logoDataUrl)
            ?: BitmapFactory.decodeResource(context.resources, R.drawable.ic_ichchashakti_emblem)
        logoBitmap?.let {
            canvas.drawBitmap(it, null, Rect(44, 28, 156, 140), null)
        }

        // NGO Name & Subtitle
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(config.ngoNameBn, 184f, 84f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D0F0DF")
            textSize = 24f
        }
        val regNo = config.registrationNumber.ifBlank { NgoConstants.DEFAULT_REGISTRATION_NUMBER }
        val cardSubtitle = "OFFICIAL MEMBERSHIP CARD  •  REG. NO: $regNo"
        canvas.drawText(cardSubtitle, 184f, 130f, subPaint)

        // Member Photo Frame
        val photoFrame = RectF(48f, 224f, 298f, 526f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D5839")
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        val placeholderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EAF0EB") }
        canvas.drawRoundRect(photoFrame, 18f, 18f, placeholderBg)
        if (memberPhotoBitmap != null) {
            canvas.drawBitmap(memberPhotoBitmap, null, Rect(54, 230, 292, 520), null)
        } else {
            val initPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0D5839")
                textSize = 86f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            val initial = member.fullName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "I"
            canvas.drawText(initial, photoFrame.centerX(), photoFrame.centerY() + 30f, initPaint)
        }
        canvas.drawRoundRect(photoFrame, 18f, 18f, borderPaint)

        // Status Pill under photo
        val statusBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when (member.status) {
                "APPROVED" -> Color.parseColor("#D8F3E5")
                "REJECTED" -> Color.parseColor("#FDE2E1")
                else -> Color.parseColor("#FFF0D4")
            }
        }
        val statusTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when (member.status) {
                "APPROVED" -> Color.parseColor("#0A5C36")
                "REJECTED" -> Color.parseColor("#A4161A")
                else -> Color.parseColor("#9A4C00")
            }
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawRoundRect(RectF(48f, 544f, 298f, 594f), 14f, 14f, statusBg)
        canvas.drawText(member.status, 173f, 577f, statusTextPaint)

        // Member Details
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A5A52")
            textSize = 21f
            typeface = Typeface.DEFAULT_BOLD
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#17211C")
            textSize = 31f
            typeface = Typeface.DEFAULT_BOLD
        }
        val smallValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#17211C")
            textSize = 24f
        }

        val x = 340f
        canvas.drawText("MEMBERSHIP ID", x, 246f, labelPaint)
        val idPaint = Paint(valuePaint).apply { color = Color.parseColor("#0D5839"); textSize = 34f }
        canvas.drawText(member.membershipId, x, 286f, idPaint)

        // Prominent Blood Group Badge (top-right of ID Card)
        val bloodRect = RectF(836f, 214f, 1032f, 298f)
        val bloodBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FDE8E8") }
        val bloodBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C62828")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(bloodRect, 16f, 16f, bloodBg)
        canvas.drawRoundRect(bloodRect, 16f, 16f, bloodBorder)
        val bloodLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9A1B1B")
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val bloodValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B71C1C")
            textSize = 34f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("BLOOD GROUP", bloodRect.centerX(), 242f, bloodLabelPaint)
        canvas.drawText(member.bloodGroup.ifBlank { "N/A" }, bloodRect.centerX(), 284f, bloodValPaint)

        canvas.drawText("MEMBER NAME", x, 336f, labelPaint)
        canvas.drawText(member.fullName.take(30), x, 372f, valuePaint)

        canvas.drawText("GUARDIAN & DOB", x, 420f, labelPaint)
        canvas.drawText("${member.parentName.take(22)}  •  DOB: ${member.dob}", x, 452f, smallValuePaint)

        canvas.drawText("CATEGORY & MOBILE", x, 500f, labelPaint)
        canvas.drawText("${member.membershipCategory}  |  ${member.mobileNumber}", x, 532f, smallValuePaint)

        canvas.drawText("ADDRESS", x, 580f, labelPaint)
        val addrLine = listOf(member.village, member.district, member.state)
            .filter { it.isNotBlank() }
            .joinToString(", ") + if (member.pinCode.isNotBlank()) " - ${member.pinCode}" else ""
        canvas.drawText(addrLine.take(44), x, 612f, smallValuePaint)

        // Footer Strip
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EAF0EB") }
        canvas.drawRect(0f, 668f, width.toFloat(), height.toFloat(), footerPaint)
        val footText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D5839")
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("Registered: ${member.registrationDate}", 48f, 712f, footText)
        canvas.drawText("Verified Digital ID — ${config.ngoNameBn} ($regNo)", 470f, 712f, footText)

        val dir = File(context.cacheDir, "cards").apply { mkdirs() }
        val outFile = File(dir, "Ichchashakti_ID_Card_${member.membershipId}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()
        return outFile
    }

    fun generateMemberRegistrationReceiptFile(
        context: Context,
        member: Member,
        config: NgoConfig
    ): File {
        val width = 1080
        val height = 1480
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        canvas.drawColor(Color.WHITE)

        // Header
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0D5839") }
        canvas.drawRect(0f, 0f, width.toFloat(), 230f, headerPaint)
        val saffronPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E65100") }
        canvas.drawRect(0f, 230f, width.toFloat(), 246f, saffronPaint)

        val logoBitmap = ImageUtils.decodeBase64OrDataUrl(config.logoDataUrl)
            ?: BitmapFactory.decodeResource(context.resources, R.drawable.ic_ichchashakti_emblem)
        logoBitmap?.let {
            canvas.drawBitmap(it, null, Rect(54, 48, 186, 180), null)
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(config.ngoNameBn, 214f, 108f, titlePaint)
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D0F0DF")
            textSize = 24f
        }
        val regNo = config.registrationNumber.ifBlank { NgoConstants.DEFAULT_REGISTRATION_NUMBER }
        canvas.drawText("MEMBERSHIP REGISTRATION RECEIPT  •  REG. NO: $regNo", 214f, 160f, subPaint)

        // Status Banner
        val isApproved = member.status == "APPROVED"
        val bannerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when (member.status) {
                "APPROVED" -> Color.parseColor("#D8F3E5")
                "REJECTED" -> Color.parseColor("#FDE2E1")
                else -> Color.parseColor("#FFF0D4")
            }
        }
        canvas.drawRoundRect(RectF(60f, 284f, 1020f, 370f), 18f, 18f, bannerBg)
        val bannerText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when (member.status) {
                "APPROVED" -> Color.parseColor("#0A5C36")
                "REJECTED" -> Color.parseColor("#A4161A")
                else -> Color.parseColor("#9A4C00")
            }
            textSize = 29f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val statusHeadline = when (member.status) {
            "APPROVED" -> "OFFICIALLY APPROVED MEMBER"
            "REJECTED" -> "APPLICATION REJECTED"
            else -> "REGISTRATION RECEIVED (PENDING ADMIN APPROVAL)"
        }
        canvas.drawText(statusHeadline, width / 2f, 338f, bannerText)

        // Details Rows
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A5A52")
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#17211C")
            textSize = 29f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DDE5DF")
            strokeWidth = 2f
        }

        val locality = listOf(
            member.village.takeIf { it.isNotBlank() },
            member.postOffice.takeIf { it.isNotBlank() }?.let { "PO: $it" },
            member.policeStation.takeIf { it.isNotBlank() }?.let { "PS: $it" }
        ).filterNotNull().joinToString(", ")

        val districtLine = listOf(member.district, member.state)
            .filter { it.isNotBlank() }
            .joinToString(", ") + if (member.pinCode.isNotBlank()) " - ${member.pinCode}" else ""

        val rows = listOf(
            "Receipt Number" to "REG-${member.membershipId}",
            "Membership ID" to member.membershipId,
            "Member Full Name" to member.fullName,
            "Father / Mother" to member.parentName,
            "DOB, Gender & Blood" to "${member.dob} (${member.gender}) • Blood: ${member.bloodGroup.ifBlank { "N/A" }}",
            "Mobile / WhatsApp" to "${member.mobileNumber} / ${member.whatsappNumber}",
            "Address" to member.fullAddress.ifBlank { locality },
            "Village / PO / PS" to locality.ifBlank { "-" },
            "District & PIN" to districtLine.ifBlank { "-" },
            "Category" to member.membershipCategory,
            "Registration Date" to member.registrationDate,
            "Status" to if (isApproved) "APPROVED" else member.status
        )

        var y = 442f
        rows.forEach { (label, value) ->
            canvas.drawText(label, 68f, y, labelPaint)
            canvas.drawText(value.take(36), 410f, y, valPaint)
            canvas.drawLine(68f, y + 24f, 1012f, y + 24f, linePaint)
            y += 76f
        }

        // Footer Note
        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D5839")
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(
            "${config.ngoNameBn} (Reg. No: $regNo) — Official Membership Registration Receipt",
            68f,
            1410f,
            notePaint
        )

        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val outFile = File(dir, "Ichchashakti_Reg_Receipt_${member.membershipId}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()
        return outFile
    }

    fun generateDonationReceiptFile(
        context: Context,
        donation: Donation,
        config: NgoConfig
    ): File {
        val width = 1080
        val height = 1320
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        canvas.drawColor(Color.WHITE)

        // Header
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0D5839") }
        canvas.drawRect(0f, 0f, width.toFloat(), 230f, headerPaint)
        val saffronPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E65100") }
        canvas.drawRect(0f, 230f, width.toFloat(), 246f, saffronPaint)

        val logoBitmap = ImageUtils.decodeBase64OrDataUrl(config.logoDataUrl)
            ?: BitmapFactory.decodeResource(context.resources, R.drawable.ic_ichchashakti_emblem)
        logoBitmap?.let {
            canvas.drawBitmap(it, null, Rect(54, 48, 186, 180), null)
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(config.ngoNameBn, 214f, 108f, titlePaint)
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D0F0DF")
            textSize = 25f
        }
        val receiptRegNo = config.registrationNumber.ifBlank { NgoConstants.DEFAULT_REGISTRATION_NUMBER }
        val receiptSubtitle = "OFFICIAL DONATION RECEIPT  •  REG. NO: $receiptRegNo"
        canvas.drawText(receiptSubtitle, 214f, 160f, subPaint)

        // Status Banner
        val isVerified = donation.status == "VERIFIED"
        val bannerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isVerified) Color.parseColor("#D8F3E5") else Color.parseColor("#FFF0D4")
        }
        canvas.drawRoundRect(RectF(60f, 290f, 1020f, 380f), 18f, 18f, bannerBg)
        val bannerText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isVerified) Color.parseColor("#0A5C36") else Color.parseColor("#9A4C00")
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val statusHeadline = when (donation.status) {
            "VERIFIED" -> "VERIFIED BY NGO ADMIN"
            "REJECTED" -> "DONATION REJECTED"
            else -> "PENDING ADMIN VERIFICATION (PROVISIONAL)"
        }
        canvas.drawText(statusHeadline, width / 2f, 346f, bannerText)

        // Details Rows
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A5A52")
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#17211C")
            textSize = 32f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DDE5DF")
            strokeWidth = 2f
        }

        val rows = listOf(
            "Receipt Number" to donation.receiptNumber,
            "Donor Name" to donation.donorName,
            "Mobile Number" to donation.mobileNumber,
            "Donation Amount" to "₹ ${String.format(Locale.US, "%.2f", donation.amount)}",
            "Purpose" to donation.purpose,
            "UPI Reference" to donation.upiReference.ifBlank { "-" },
            "Submission Date" to IdGenerators.formatTimestamp(donation.createdAt),
            "Verification Status" to donation.status,
            "Verified By" to donation.verifiedBy.ifBlank { "Awaiting Admin Review" }
        )

        var y = 460f
        rows.forEach { (label, value) ->
            canvas.drawText(label, 72f, y, labelPaint)
            canvas.drawText(value.take(36), 440f, y, valPaint)
            canvas.drawLine(72f, y + 26f, 1008f, y + 26f, linePaint)
            y += 82f
        }

        // Footer Note
        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A5A52")
            textSize = 24f
        }
        canvas.drawText(
            "Thank you for supporting ${config.ngoNameBn} (Reg. No: $receiptRegNo).",
            72f,
            1240f,
            notePaint
        )

        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val outFile = File(dir, "Ichchashakti_Receipt_${donation.receiptNumber}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()
        return outFile
    }

    /**
     * Generates a high-resolution, frame-worthy landscape Blood Donation Certificate of Appreciation
     * featuring NGO branding, Reg. No (S0057909), donor details, crimson blood group medallion, and issue date.
     */
    fun generateBloodDonorCertificateFile(
        context: Context,
        donor: BloodDonor,
        config: NgoConfig
    ): File {
        val width = 1600
        val height = 1120
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Warm parchment certificate canvas
        canvas.drawColor(Color.parseColor("#FCF9F2"))

        // Outer deep emerald ornamental border
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D5839")
            style = Paint.Style.STROKE
            strokeWidth = 22f
        }
        canvas.drawRect(28f, 28f, width - 28f, height - 28f, outerBorder)

        // Inner warm saffron/gold frame
        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D97706")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRect(56f, 56f, width - 56f, height - 56f, innerBorder)

        // Subtle crimson corner accents
        val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B71C1C") }
        canvas.drawRect(56f, 56f, 118f, 70f, cornerPaint)
        canvas.drawRect(56f, 56f, 70f, 118f, cornerPaint)
        canvas.drawRect(width - 118f, 56f, width - 56f, 70f, cornerPaint)
        canvas.drawRect(width - 70f, 56f, width - 56f, 118f, cornerPaint)
        canvas.drawRect(56f, height - 70f, 118f, height - 56f, cornerPaint)
        canvas.drawRect(56f, height - 118f, 70f, height - 56f, cornerPaint)
        canvas.drawRect(width - 118f, height - 70f, width - 56f, height - 56f, cornerPaint)
        canvas.drawRect(width - 70f, height - 118f, width - 56f, height - 56f, cornerPaint)

        val regNo = config.registrationNumber.ifBlank { NgoConstants.DEFAULT_REGISTRATION_NUMBER }
        val certCode = "ICH-BLD-${donor.id.takeLast(6).uppercase(Locale.US).ifBlank { "DONOR" }}"

        // Top Header Band with NGO Logo & Title
        val logoBitmap = ImageUtils.decodeBase64OrDataUrl(config.logoDataUrl)
            ?: BitmapFactory.decodeResource(context.resources, R.drawable.ic_ichchashakti_emblem)
        logoBitmap?.let {
            canvas.drawBitmap(it, null, Rect(112, 92, 236, 216), null)
        }

        val ngoTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D5839")
            textSize = 54f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(config.ngoNameBn, width / 2f, 152f, ngoTitlePaint)

        val ngoSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A5A52")
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("REGISTERED SOCIAL WELFARE NGO  •  REG. NO: $regNo", width / 2f, 194f, ngoSubPaint)

        // Certificate ID (top right)
        val certIdPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A5A52")
            textSize = 21f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("CERT NO: $certCode", width - 104f, 128f, certIdPaint)
        canvas.drawText("DATE: ${donor.lastDonationDate.ifBlank { IdGenerators.todayIso() }}", width - 104f, 160f, certIdPaint)

        // Crimson Award Ribbon Banner
        val ribbonBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B71C1C") }
        canvas.drawRoundRect(RectF(260f, 240f, width - 260f, 326f), 43f, 43f, ribbonBg)
        val ribbonText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("BLOOD DONATION CERTIFICATE OF APPRECIATION", width / 2f, 296f, ribbonText)

        // Presentation Intro
        val introPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A5A52")
            textSize = 30f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("This certificate is proudly presented to", width / 2f, 404f, introPaint)

        // Donor Name
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D5839")
            textSize = 68f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(donor.donorName.take(32), width / 2f, 496f, namePaint)

        // Gold underline under Donor Name
        val underlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D97706")
            strokeWidth = 4f
        }
        canvas.drawLine(380f, 522f, width - 380f, 522f, underlinePaint)

        // Crimson Blood Group Medallion Seal on right side
        val sealCx = width - 210f
        val sealCy = 478f
        val sealOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FDE8E8") }
        val sealRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B71C1C")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        val sealInner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B71C1C") }
        canvas.drawCircle(sealCx, sealCy, 86f, sealOuter)
        canvas.drawCircle(sealCx, sealCy, 86f, sealRing)
        canvas.drawCircle(sealCx, sealCy, 66f, sealInner)

        val sealLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFCDD2")
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val sealValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("BLOOD", sealCx, sealCy - 18f, sealLblPaint)
        canvas.drawText(donor.bloodGroup, sealCx, sealCy + 30f, sealValPaint)

        // Citation Text
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E2B24")
            textSize = 29f
            textAlign = Paint.Align.CENTER
        }
        val locationLine = listOf(donor.village, donor.block, donor.district)
            .filter { it.isNotBlank() }
            .joinToString(", ")
        canvas.drawText(
            "In heartfelt gratitude for their selfless humanitarian act of Blood Donation",
            width / 2f,
            596f,
            bodyPaint
        )
        canvas.drawText(
            "and dedicated service as a Voluntary Blood Donor (Blood Group: ${donor.bloodGroup}).",
            width / 2f,
            642f,
            bodyPaint
        )

        // Structured Donor Details Box
        val detailBox = RectF(160f, 692f, width - 160f, 818f)
        val detailBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F7F3") }
        val detailStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D5839")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(detailBox, 18f, 18f, detailBg)
        canvas.drawRoundRect(detailBox, 18f, 18f, detailStroke)

        val detailLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A5A52")
            textSize = 21f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val detailValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#17211C")
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }

        val col1X = 365f
        val col2X = 800f
        val col3X = 1235f
        canvas.drawText("BLOOD GROUP & MOBILE", col1X, 736f, detailLabelPaint)
        canvas.drawText("${donor.bloodGroup}  •  ${donor.mobileNumber}", col1X, 778f, detailValPaint)

        canvas.drawText("ADDRESS / LOCATION", col2X, 736f, detailLabelPaint)
        canvas.drawText(locationLine.take(30).ifBlank { "-" }, col2X, 778f, detailValPaint)

        canvas.drawText("DONATION / ISSUE DATE", col3X, 736f, detailLabelPaint)
        canvas.drawText(donor.lastDonationDate.ifBlank { IdGenerators.todayIso() }, col3X, 778f, detailValPaint)

        // Quote
        val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B71C1C")
            textSize = 25f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "\"A single drop of blood can give someone a new lease on life.\"",
            width / 2f,
            882f,
            quotePaint
        )

        // Signature / Official Footer
        val sigLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D5839")
            strokeWidth = 2.5f
        }
        canvas.drawLine(170f, 976f, 520f, 976f, sigLinePaint)
        canvas.drawLine(width - 520f, 976f, width - 170f, 976f, sigLinePaint)

        val sigText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D5839")
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Issued by ${config.ngoNameBn}", 345f, 1012f, sigText)
        canvas.drawText("Authorized Signatory (Reg. No: $regNo)", width - 345f, 1012f, sigText)

        val dir = File(context.cacheDir, "certificates").apply { mkdirs() }
        val outFile = File(dir, "Ichchashakti_Blood_Certificate_${certCode}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()
        return outFile
    }

    /**
     * Saves the generated PNG directly into the device Gallery (Pictures/Ichchashakti) on Android 10+
     * with ZERO runtime permissions, or falls back to the share chooser on Android 9 and below.
     */
    fun saveImageToGallery(
        context: Context,
        sourceFile: File,
        displayName: String
    ): Result<String> {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val safeName = displayName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "$safeName.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Ichchashakti")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return Result.failure(IllegalStateException("Could not create MediaStore image entry"))
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input -> input.copyTo(out) }
                } ?: return Result.failure(IllegalStateException("Could not open MediaStore output stream"))
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                Result.success("Pictures/Ichchashakti/$safeName.png")
            } else {
                shareImageFile(context, sourceFile, displayName)
                Result.success(sourceFile.name)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun shareImageFile(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun printHtmlReport(
        context: Context,
        reportTitle: String,
        headers: List<String>,
        rows: List<List<String>>,
        registrationNumber: String = NgoConstants.DEFAULT_REGISTRATION_NUMBER
    ) {
        fun esc(s: String) = s
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

        val effectiveRegNo = registrationNumber.ifBlank { NgoConstants.DEFAULT_REGISTRATION_NUMBER }
        val html = buildString {
            append("<html><head><meta charset='utf-8'/><style>")
            append("body{font-family:sans-serif;padding:16px;color:#17211C;}")
            append("h2{color:#0D5839;margin-bottom:4px;} p{color:#555;font-size:12px;}")
            append("table{width:100%;border-collapse:collapse;font-size:11px;margin-top:12px;}")
            append("th{background:#0D5839;color:#fff;padding:6px;text-align:left;}")
            append("td{border-bottom:1px solid #ddd;padding:6px;}")
            append("</style></head><body>")
            append("<h2>ইচ্ছাশক্তি (Reg. No: ${esc(effectiveRegNo)}) — ${esc(reportTitle)}</h2>")
            append("<p>Generated: ${IdGenerators.todayIso()} | Total Records: ${rows.size}</p>")
            append("<table><thead><tr>")
            headers.forEach { append("<th>${esc(it)}</th>") }
            append("</tr></thead><tbody>")
            rows.forEach { r ->
                append("<tr>")
                headers.indices.forEach { i -> append("<td>${esc(r.getOrNull(i).orEmpty())}</td>") }
                append("</tr>")
            }
            append("</tbody></table></body></html>")
        }

        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val adapter = webView.createPrintDocumentAdapter("Ichchashakti_$reportTitle")
                printManager.print("Ichchashakti - $reportTitle", adapter, PrintAttributes.Builder().build())
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }
}
