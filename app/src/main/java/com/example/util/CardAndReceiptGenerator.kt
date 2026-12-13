package com.example.util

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
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import com.example.R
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
        val height = 660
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
        val photoFrame = RectF(48f, 224f, 298f, 510f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D5839")
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        val placeholderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EAF0EB") }
        canvas.drawRoundRect(photoFrame, 18f, 18f, placeholderBg)
        if (memberPhotoBitmap != null) {
            canvas.drawBitmap(memberPhotoBitmap, null, Rect(54, 230, 292, 504), null)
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

        // Member Details
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A5A52")
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#17211C")
            textSize = 31f
            typeface = Typeface.DEFAULT_BOLD
        }
        val smallValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#17211C")
            textSize = 25f
        }

        val x = 340f
        canvas.drawText("MEMBERSHIP ID", x, 250f, labelPaint)
        val idPaint = Paint(valuePaint).apply { color = Color.parseColor("#0D5839"); textSize = 34f }
        canvas.drawText(member.membershipId, x, 290f, idPaint)

        canvas.drawText("NAME", x, 342f, labelPaint)
        canvas.drawText(member.fullName, x, 378f, valuePaint)

        canvas.drawText("CATEGORY & STATUS", x, 428f, labelPaint)
        canvas.drawText("${member.membershipCategory}  •  ${member.status}", x, 462f, smallValuePaint)

        canvas.drawText("DISTRICT & MOBILE", x, 512f, labelPaint)
        canvas.drawText("${member.district}, ${member.state}  |  ${member.mobileNumber}", x, 546f, smallValuePaint)

        // Footer Strip
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EAF0EB") }
        canvas.drawRect(0f, 592f, width.toFloat(), height.toFloat(), footerPaint)
        val footText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D5839")
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("Registered: ${member.registrationDate}", 48f, 634f, footText)
        canvas.drawText("Verified Digital ID — ${config.ngoNameBn}", 580f, 634f, footText)

        val dir = File(context.cacheDir, "cards").apply { mkdirs() }
        val outFile = File(dir, "Ichchashakti_Card_${member.membershipId}.png")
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
            "Thank you for supporting ${config.ngoNameBn} Social Welfare initiatives.",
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
