package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.BloodDonor
import com.example.data.model.BloodRequest
import com.example.data.model.Donation
import com.example.data.model.EventRegistration
import com.example.data.model.HelpRequest
import com.example.data.model.IdGenerators
import com.example.data.model.Member
import com.example.data.model.Volunteer
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure-Kotlin standards-compliant OOXML (.xlsx) and UTF-8 BOM (.csv) exporter.
 * Full Unicode (Bengali + English) support with styled green header row and zero bloated dependencies.
 */
object XlsxExporter {

    private fun xmlEscape(raw: String): String = buildString(raw.length + 16) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> {
                    if (ch.code >= 0x20 || ch == '\n' || ch == '\r' || ch == '\t') {
                        append(ch)
                    }
                }
            }
        }
    }

    private fun columnRef(colIndexZeroBased: Int): String {
        var n = colIndexZeroBased
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A'.code + (n % 26)).toChar())
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }

    fun buildXlsxBytes(
        sheetTitle: String,
        headers: List<String>,
        rows: List<List<String>>
    ): ByteArray {
        val safeSheetName = sheetTitle
            .replace(Regex("[\\\\/*?:\\[\\]]"), " ")
            .trim()
            .take(31)
            .ifEmpty { "Report" }

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            fun addEntry(path: String, content: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            addEntry(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""
            )

            addEntry(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )

            addEntry(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="${xmlEscape(safeSheetName)}" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""
            )

            addEntry(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
            )

            addEntry(
                "xl/styles.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0D5839"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="1">
    <border><left/><right/><top/><bottom/><diagonal/></border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""
            )

            val sheetXml = buildString {
                append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
                append("<cols>")
                headers.forEachIndexed { idx, header ->
                    val maxLen = maxOf(
                        header.length,
                        rows.maxOfOrNull { r -> r.getOrNull(idx)?.length ?: 0 } ?: 12
                    ).coerceIn(12, 42)
                    append("""<col min="${idx + 1}" max="${idx + 1}" width="${maxLen + 4}" customWidth="1"/>""")
                }
                append("</cols><sheetData>")

                // Header Row (row 1, style s="1")
                append("""<row r="1">""")
                headers.forEachIndexed { cIdx, h ->
                    val ref = "${columnRef(cIdx)}1"
                    append("""<c r="$ref" t="inlineStr" s="1"><is><t xml:space="preserve">${xmlEscape(h)}</t></is></c>""")
                }
                append("</row>")

                // Data Rows
                rows.forEachIndexed { rIdx, row ->
                    val rowNum = rIdx + 2
                    append("""<row r="$rowNum">""")
                    headers.indices.forEach { cIdx ->
                        val cellText = row.getOrNull(cIdx).orEmpty()
                        val ref = "${columnRef(cIdx)}$rowNum"
                        append("""<c r="$ref" t="inlineStr"><is><t xml:space="preserve">${xmlEscape(cellText)}</t></is></c>""")
                    }
                    append("</row>")
                }

                append("</sheetData></worksheet>")
            }
            addEntry("xl/worksheets/sheet1.xml", sheetXml)
        }
        return out.toByteArray()
    }

    fun buildCsvBytes(headers: List<String>, rows: List<List<String>>): ByteArray {
        fun csvCell(value: String): String {
            val escaped = value.replace("\"", "\"\"")
            return if (escaped.contains(',') || escaped.contains('"') || escaped.contains('\n')) {
                "\"$escaped\""
            } else escaped
        }
        val content = buildString {
            append('\uFEFF') // UTF-8 BOM so Microsoft Excel displays Bengali properly
            append(headers.joinToString(",") { csvCell(it) })
            append("\r\n")
            rows.forEach { row ->
                append(headers.indices.joinToString(",") { idx -> csvCell(row.getOrNull(idx).orEmpty()) })
                append("\r\n")
            }
        }
        return content.toByteArray(Charsets.UTF_8)
    }

    fun writeExportFile(
        context: Context,
        baseName: String,
        extension: String,
        bytes: ByteArray
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val file = File(dir, "${baseName}_${stamp}.$extension")
        file.writeBytes(bytes)
        return file
    }

    fun shareExportedFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    // --- 7 NGO TABLE BUILDERS ---

    fun membersTable(members: List<Member>): Pair<List<String>, List<List<String>>> {
        val headers = listOf(
            "Membership ID", "Full Name", "Father/Mother Name", "DOB", "Gender", "Blood Group",
            "Mobile", "WhatsApp", "Email", "Address", "Village", "Post Office",
            "Police Station", "District", "State", "PIN", "Category",
            "Registration Date", "Status", "Admin Remarks"
        )
        val rows = members.map { m ->
            listOf(
                m.membershipId, m.fullName, m.parentName, m.dob, m.gender, m.bloodGroup.ifBlank { "-" },
                m.mobileNumber, m.whatsappNumber, m.email, m.fullAddress, m.village, m.postOffice,
                m.policeStation, m.district, m.state, m.pinCode, m.membershipCategory,
                m.registrationDate, m.status, m.adminRemarks
            )
        }
        return headers to rows
    }

    fun bloodDonorsTable(donors: List<BloodDonor>): Pair<List<String>, List<List<String>>> {
        val headers = listOf(
            "Donor Name", "Blood Group", "Mobile", "District", "Block",
            "Village", "Last Donation Date", "Available", "Contact Consent", "Status", "Registered At"
        )
        val rows = donors.map { d ->
            listOf(
                d.donorName, d.bloodGroup, d.mobileNumber, d.district, d.block,
                d.village, d.lastDonationDate.ifBlank { "-" },
                if (d.available) "Yes" else "No",
                if (d.consentToShare) "Consented" else "Private",
                d.status,
                IdGenerators.formatTimestamp(d.createdAt)
            )
        }
        return headers to rows
    }

    fun volunteersTable(volunteers: List<Volunteer>): Pair<List<String>, List<List<String>>> {
        val headers = listOf(
            "Volunteer ID", "Full Name", "Mobile", "Address", "District",
            "Skills", "Interested Activities", "Availability", "Status", "Remarks", "Registered At"
        )
        val rows = volunteers.map { v ->
            listOf(
                v.volunteerIdCode, v.fullName, v.mobileNumber, v.address, v.district,
                v.skills, v.interestedActivities, v.availability, v.status, v.adminRemarks,
                IdGenerators.formatTimestamp(v.createdAt)
            )
        }
        return headers to rows
    }

    fun donationsTable(donations: List<Donation>): Pair<List<String>, List<List<String>>> {
        val headers = listOf(
            "Receipt Number", "Donor Name", "Mobile", "Amount (INR)", "Purpose",
            "UPI Reference", "Status", "Verified By", "Admin Note", "Date"
        )
        val rows = donations.map { d ->
            listOf(
                d.receiptNumber, d.donorName, d.mobileNumber, String.format(Locale.US, "%.2f", d.amount),
                d.purpose, d.upiReference, d.status, d.verifiedBy, d.adminNote,
                IdGenerators.formatTimestamp(d.createdAt)
            )
        }
        return headers to rows
    }

    fun bloodRequestsTable(requests: List<BloodRequest>): Pair<List<String>, List<List<String>>> {
        val headers = listOf(
            "Patient Name", "Blood Group", "Units", "Hospital", "Location",
            "Contact", "Emergency Date", "Details", "Status", "Created At"
        )
        val rows = requests.map { r ->
            listOf(
                r.patientName, r.bloodGroup, r.unitsNeeded.toString(), r.hospitalName, r.hospitalLocation,
                r.contactNumber, r.emergencyDate, r.details, r.status,
                IdGenerators.formatTimestamp(r.createdAt)
            )
        }
        return headers to rows
    }

    fun eventRegistrationsTable(regs: List<EventRegistration>): Pair<List<String>, List<List<String>>> {
        val headers = listOf(
            "Event Title", "Attendee Name", "Mobile", "Notes", "Registered At"
        )
        val rows = regs.map { r ->
            listOf(
                r.eventTitle, r.attendeeName, r.mobileNumber, r.notes,
                IdGenerators.formatTimestamp(r.createdAt)
            )
        }
        return headers to rows
    }

    fun helpRequestsTable(requests: List<HelpRequest>): Pair<List<String>, List<List<String>>> {
        val headers = listOf(
            "Requester Name", "Mobile", "Category", "Subject", "District",
            "Description", "Status", "Admin Response", "Date"
        )
        val rows = requests.map { h ->
            listOf(
                h.requesterName, h.mobileNumber, h.category, h.subject, h.district,
                h.description, h.status, h.adminResponse,
                IdGenerators.formatTimestamp(h.createdAt)
            )
        }
        return headers to rows
    }

    const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    const val MIME_CSV = "text/csv"
}
