package com.example.utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.Budget
import com.example.data.Expense
import com.example.data.SurveyRecord
import com.example.data.SalaryBudget
import com.example.data.SalaryRecord
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportGenerator {

    private val currencyFormatThreadLocal = object : ThreadLocal<NumberFormat>() {
        override fun initialValue(): NumberFormat = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
    }

    private fun formatCurrency(amount: Double): String {
        return try {
            "₹" + currencyFormatThreadLocal.get()!!.format(amount)
        } catch (e: Exception) {
            String.format(Locale("en", "IN"), "₹%.2f", amount)
        }
    }

    private fun formatDate(timestamp: Long): String {
        return try {
            GoogleSheetsSyncManager.formatDate(timestamp)
        } catch (e: Exception) {
            ""
        }
    }

    private fun breakTextIntoLines(text: String, maxWidth: Float, paint: Paint): List<String> {
        if (text.isEmpty()) return listOf("")
        if (paint.measureText(text) <= maxWidth) return listOf(text)

        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = StringBuilder()

        for (word in words) {
            if (currentLine.isEmpty()) {
                if (paint.measureText(word) <= maxWidth) {
                    currentLine.append(word)
                } else {
                    var sub = ""
                    for (ch in word) {
                        if (paint.measureText(sub + ch) <= maxWidth) {
                            sub += ch
                        } else {
                            if (sub.isNotEmpty()) lines.add(sub)
                            sub = ch.toString()
                        }
                    }
                    if (sub.isNotEmpty()) currentLine.append(sub)
                }
            } else {
                val combined = "$currentLine $word"
                if (paint.measureText(combined) <= maxWidth) {
                    currentLine.append(" ").append(word)
                } else {
                    lines.add(currentLine.toString())
                    currentLine = StringBuilder(word)
                }
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine.toString())
        }
        return if (lines.isEmpty()) listOf(text) else lines
    }

    fun generatePdfReport(
        context: Context,
        budgets: List<Budget>,
        expenses: List<Expense>,
        startDate: Long?,
        endDate: Long?
    ): File {
        val pdfDocument = PdfDocument()
        val pageWidth = 595 // A4 Size
        val pageHeight = 842 // A4 Size
        var pageNumber = 1

        val paint = Paint()
        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.BLACK
        }

        // Filter and calculate totals
        val filteredBudgets = budgets.filter {
            (startDate == null || it.date >= startDate) && (endDate == null || it.date <= endDate)
        }.sortedBy { it.date }

        val filteredExpenses = expenses.filter {
            (startDate == null || it.date >= startDate) && (endDate == null || it.date <= endDate)
        }.sortedBy { it.date }

        val totalBudget = filteredBudgets.sumOf { it.amount }
        val totalExpense = filteredExpenses.sumOf { it.amount }
        val netBalance = totalBudget - totalExpense

        // Compile a chronological list of transactions for the table
        class LedgerItem(
            val date: Long,
            val type: String, // "INCOME" or "EXPENSE"
            val name: String,
            val category: String,
            val source: String,
            val amount: Double
        )

        val ledgerItems = mutableListOf<LedgerItem>()
        for (b in filteredBudgets) {
            val notesStr = if (b.notes.isNotEmpty()) " (${b.notes})" else ""
            ledgerItems.add(
                LedgerItem(
                    date = b.date,
                    type = "INCOME",
                    name = "${b.senderName}$notesStr",
                    category = "Budget Allocation",
                    source = b.senderName,
                    amount = b.amount
                )
            )
        }
        val budgetsById = budgets.associateBy { it.id }
        for (e in filteredExpenses) {
            val budgetObj = e.budgetId?.let { budgetsById[it] }
            val budgetSource = budgetObj?.senderName ?: "General Account"
            val qtyWeightStr = buildString {
                if (e.quantity != null) append("${e.quantity}x ")
                if (e.weight != null) append("${e.weight}${e.unitType ?: ""}")
            }.trim()

            val fullName = if (qtyWeightStr.isNotEmpty()) "${e.productName} [$qtyWeightStr]" else e.productName

            ledgerItems.add(
                LedgerItem(
                    date = e.date,
                    type = "EXPENSE",
                    name = fullName,
                    category = e.category,
                    source = budgetSource,
                    amount = e.amount
                )
            )
        }
        // Sort chronological
        ledgerItems.sortByDescending { it.date }

        // Start page setup helper
        fun drawPageDecorations(canvas: Canvas, currentPageNum: Int): Int {
            // Header
            paint.color = Color.parseColor("#1E293B") // Slate Blue/Navy
            paint.style = Paint.Style.FILL
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 15f, paint)

            // Logo and Title
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 18f
            textPaint.color = Color.parseColor("#1E293B")
            canvas.drawText("BUDGET & EXPENSE TRACKER", 40f, 45f, textPaint)

            // Subtitle
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.textSize = 8.5f
            textPaint.color = Color.parseColor("#64748B")
            canvas.drawText("Comprehensive Ledger & Financial Statement | by Tapash Biswas | GIS Platform", 40f, 60f, textPaint)

            // Timestamp
            val timeSdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val timestampStr = "Generated on: " + timeSdf.format(Date())
            textPaint.color = Color.parseColor("#94A3B8")
            textPaint.textSize = 8f
            canvas.drawText(timestampStr, pageWidth - 40f - textPaint.measureText(timestampStr), 45f, textPaint)

            // Page Number
            val pageStr = "Page $currentPageNum"
            canvas.drawText(pageStr, pageWidth - 40f - textPaint.measureText(pageStr), 60f, textPaint)

            // Top divider line
            paint.color = Color.parseColor("#CBD5E1")
            paint.strokeWidth = 1f
            canvas.drawLine(40f, 75f, pageWidth - 40f, 75f, paint)

            return 85 // Next Y coordinate
        }

        fun drawSummaryCards(canvas: Canvas, startY: Float) {
            val cardWidth = (pageWidth - 80 - 20) / 3f // 3 equal cards
            val cardHeight = 45f

            val labels = arrayOf("TOTAL BUDGETS / INCOME", "TOTAL EXPENSES", "NET ACCOUNT BALANCE")
            val values = arrayOf(formatCurrency(totalBudget), formatCurrency(totalExpense), formatCurrency(netBalance))
            val bgColors = arrayOf("#F0FDF4", "#FEF2F2", if (netBalance >= 0) "#F0FDF4" else "#FEF2F2")
            val textColors = arrayOf("#166534", "#991B1B", if (netBalance >= 0) "#166534" else "#991B1B")

            for (i in 0..2) {
                val left = 40f + i * (cardWidth + 10f)
                val top = startY
                val right = left + cardWidth
                val bottom = top + cardHeight

                // Draw background card
                paint.color = Color.parseColor(bgColors[i])
                paint.style = Paint.Style.FILL
                canvas.drawRoundRect(RectF(left, top, right, bottom), 4f, 4f, paint)

                // Draw border
                paint.color = Color.parseColor(textColors[i])
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 0.5f
                canvas.drawRoundRect(RectF(left, top, right, bottom), 4f, 4f, paint)

                // Draw label
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textPaint.textSize = 7f
                textPaint.color = Color.parseColor("#64748B")
                canvas.drawText(labels[i], left + 8f, top + 15f, textPaint)

                // Draw amount value
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textPaint.textSize = 12f
                textPaint.color = Color.parseColor(textColors[i])
                canvas.drawText(values[i], left + 8f, top + 34f, textPaint)
            }
        }

        fun drawCategoryBreakdown(canvas: Canvas, startY: Float): Float {
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 10.5f
            textPaint.color = Color.parseColor("#1E293B")
            canvas.drawText("Category Spending Breakdown", 40f, startY + 12f, textPaint)

            var currY = startY + 22f

            val categoryGroup = filteredExpenses.groupBy { com.example.ui.normalizeCategory(it.category) }
                .mapValues { entry ->
                    val total = entry.value.sumOf { it.amount }
                    val count = entry.value.size
                    val percentage = if (totalExpense > 0) (total / totalExpense) * 100.0 else 0.0
                    Triple(total, count, percentage)
                }
                .entries
                .sortedByDescending { it.value.first }

            if (categoryGroup.isEmpty()) {
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                textPaint.textSize = 8.5f
                textPaint.color = Color.parseColor("#64748B")
                canvas.drawText("No expense records in this period.", 40f, currY + 10f, textPaint)
                return currY + 20f
            }

            val cardWidth = (pageWidth - 80 - 10) / 2f
            val cardHeight = 32f

            for (i in categoryGroup.indices) {
                val item = categoryGroup[i]
                val catName = item.key
                val (catTotal, catCount, catPct) = item.value

                val r = i / 2
                val c = i % 2

                val left = 40f + c * (cardWidth + 10f)
                val top = currY + r * (cardHeight + 6f)
                val right = left + cardWidth
                val bottom = top + cardHeight

                // Card background
                paint.color = Color.parseColor("#F8FAFC")
                paint.style = Paint.Style.FILL
                canvas.drawRoundRect(RectF(left, top, right, bottom), 4f, 4f, paint)

                // Card border
                paint.color = Color.parseColor("#E2E8F0")
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 0.5f
                canvas.drawRoundRect(RectF(left, top, right, bottom), 4f, 4f, paint)

                // Category name
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textPaint.textSize = 8.5f
                textPaint.color = Color.parseColor("#0F172A")
                var truncName = catName
                if (textPaint.measureText(truncName) > (cardWidth - 80f)) {
                    truncName = breakTextIntoLines(truncName, cardWidth - 80f, textPaint).firstOrNull() ?: catName
                }
                canvas.drawText(truncName, left + 8f, top + 13f, textPaint)

                // Category amount
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textPaint.textSize = 8.5f
                textPaint.color = Color.parseColor("#991B1B")
                val amtStr = formatCurrency(catTotal)
                canvas.drawText(amtStr, right - 8f - textPaint.measureText(amtStr), top + 13f, textPaint)

                // Subtext: count & percentage
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                textPaint.textSize = 7.5f
                textPaint.color = Color.parseColor("#64748B")
                val subtext = "$catCount transactions • ${String.format(Locale.US, "%.1f", catPct)}% of total"
                canvas.drawText(subtext, left + 8f, top + 24f, textPaint)

                // Visual progress bar line at bottom of card
                val barMaxW = cardWidth - 16f
                val barFilledW = (barMaxW * (catPct / 100.0)).toFloat().coerceIn(2f, barMaxW)
                paint.color = Color.parseColor("#CBD5E1")
                paint.style = Paint.Style.FILL
                canvas.drawRect(left + 8f, bottom - 3f, left + 8f + barMaxW, bottom - 1f, paint)

                paint.color = Color.parseColor("#DC2626")
                canvas.drawRect(left + 8f, bottom - 3f, left + 8f + barFilledW, bottom - 1f, paint)
            }

            val numRows = (categoryGroup.size + 1) / 2
            return currY + (numRows * (cardHeight + 6f)) + 10f
        }

        fun drawTableHeaders(canvas: Canvas, startY: Float) {
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#1E293B") // Dark Header Background
            canvas.drawRect(40f, startY, pageWidth - 40f, startY + 20f, paint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 8.5f
            textPaint.color = Color.WHITE

            canvas.drawText("Date", 45f, startY + 14f, textPaint)
            canvas.drawText("Type", 102f, startY + 14f, textPaint)
            canvas.drawText("Description", 148f, startY + 14f, textPaint)
            canvas.drawText("Category", 272f, startY + 14f, textPaint)
            canvas.drawText("Source / Account", 368f, startY + 14f, textPaint)
            canvas.drawText("Amount", pageWidth - 45f - textPaint.measureText("Amount"), startY + 14f, textPaint)
        }

        // Create first page
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        var y = drawPageDecorations(canvas, pageNumber).toFloat()

        // Draw date filter description
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        textPaint.textSize = 9f
        textPaint.color = Color.parseColor("#475569")
        val dateRangeStr = if (startDate != null && endDate != null) {
            "Statement Period: ${formatDate(startDate)} - ${formatDate(endDate)}"
        } else {
            "Statement Period: Full History"
        }
        canvas.drawText(dateRangeStr, 40f, y + 12f, textPaint)
        y += 25f

        // Draw summary cards
        drawSummaryCards(canvas, y)
        y += 55f

        // Draw Dashboard Spending Breakdown by Categories
        y = drawCategoryBreakdown(canvas, y)
        y += 10f

        // Table title
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 10.5f
        textPaint.color = Color.parseColor("#1E293B")
        canvas.drawText("Chronological Financial Ledger", 40f, y, textPaint)
        y += 10f

        // Draw Table Headers
        drawTableHeaders(canvas, y)
        y += 20f

        // Draw items with multi-line text wrapping support
        val lineHeight = 10f
        for (i in ledgerItems.indices) {
            val item = ledgerItems[i]

            textPaint.textSize = 8f

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            val dateLines = breakTextIntoLines(formatDate(item.date), 52f, textPaint)

            if (item.type == "INCOME") {
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            } else {
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val typeLines = breakTextIntoLines(item.type, 42f, textPaint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            val descLines = breakTextIntoLines(item.name, 120f, textPaint)
            val catLines = breakTextIntoLines(item.category, 92f, textPaint)
            val sourceLines = breakTextIntoLines(item.source, 100f, textPaint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            val amtStr = (if (item.type == "INCOME") "+" else "-") + formatCurrency(item.amount)
            val amtLines = breakTextIntoLines(amtStr, 75f, textPaint)

            val maxLines = maxOf(
                dateLines.size,
                typeLines.size,
                descLines.size,
                catLines.size,
                sourceLines.size,
                amtLines.size
            )

            val rowHeight = maxOf(20f, (maxLines * lineHeight) + 8f)

            // Check page overflow
            if (y + rowHeight > pageHeight - 50f) {
                pdfDocument.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas

                // Draw decorations for page 2+
                y = drawPageDecorations(canvas, pageNumber).toFloat()
                y += 15f
                drawTableHeaders(canvas, y)
                y += 20f
            }

            // Draw Zebra striping
            paint.style = Paint.Style.FILL
            paint.color = if (i % 2 == 0) Color.parseColor("#F8FAFC") else Color.WHITE
            canvas.drawRect(40f, y, pageWidth - 40f, y + rowHeight, paint)

            // Draw horizontal thin line border
            paint.style = Paint.Style.STROKE
            paint.color = Color.parseColor("#E2E8F0")
            paint.strokeWidth = 0.5f
            canvas.drawLine(40f, y + rowHeight, pageWidth - 40f, y + rowHeight, paint)

            // Draw Date
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.color = Color.parseColor("#334155")
            dateLines.forEachIndexed { idx, line ->
                canvas.drawText(line, 45f, y + 13f + (idx * lineHeight), textPaint)
            }

            // Draw Type
            if (item.type == "INCOME") {
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textPaint.color = Color.parseColor("#16A34A")
            } else {
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                textPaint.color = Color.parseColor("#DC2626")
            }
            typeLines.forEachIndexed { idx, line ->
                canvas.drawText(line, 102f, y + 13f + (idx * lineHeight), textPaint)
            }

            // Draw Description
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.color = Color.parseColor("#0F172A")
            descLines.forEachIndexed { idx, line ->
                canvas.drawText(line, 148f, y + 13f + (idx * lineHeight), textPaint)
            }

            // Draw Category
            textPaint.color = Color.parseColor("#475569")
            catLines.forEachIndexed { idx, line ->
                canvas.drawText(line, 272f, y + 13f + (idx * lineHeight), textPaint)
            }

            // Draw Source
            textPaint.color = Color.parseColor("#475569")
            sourceLines.forEachIndexed { idx, line ->
                canvas.drawText(line, 368f, y + 13f + (idx * lineHeight), textPaint)
            }

            // Draw Amount (Right-aligned)
            textPaint.color = if (item.type == "INCOME") Color.parseColor("#166534") else Color.parseColor("#991B1B")
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            amtLines.forEachIndexed { idx, line ->
                val amtX = pageWidth - 45f - textPaint.measureText(line)
                canvas.drawText(line, amtX, y + 13f + (idx * lineHeight), textPaint)
            }

            y += rowHeight
        }

        // Draw bottom signature / disclaimer block on the last page if space permits, or start a new small block
        if (y + 60f > pageHeight - 50f) {
            pdfDocument.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            page = pdfDocument.startPage(pageInfo)
            canvas = page.canvas
            y = drawPageDecorations(canvas, pageNumber).toFloat() + 20f
        }

        y += 15f
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#F1F5F9")
        canvas.drawRoundRect(RectF(40f, y, pageWidth - 40f, y + 45f), 4f, 4f, paint)

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 8f
        textPaint.color = Color.parseColor("#475569")
        canvas.drawText("ACCOUNTANT ENDORSEMENT & COMPLIANCE", 50f, y + 15f, textPaint)

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.textSize = 7.5f
        textPaint.color = Color.parseColor("#64748B")
        canvas.drawText("This ledger represents a true offline-first compilation of transaction records. Calculations have been processed", 50f, y + 27f, textPaint)
        canvas.drawText("using localized accounting principles. Validated and compiled securely on the host Android environment.", 50f, y + 37f, textPaint)

        pdfDocument.finishPage(page)

        // Save file
        val file = File(context.cacheDir, "Expense_Report_${System.currentTimeMillis()}.pdf")
        val outputStream = FileOutputStream(file)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
        outputStream.flush()
        outputStream.close()

        return file
    }

    fun generateCsvReport(
        context: Context,
        budgets: List<Budget>,
        expenses: List<Expense>,
        startDate: Long?,
        endDate: Long?
    ): File {
        val filteredBudgets = budgets.filter {
            (startDate == null || it.date >= startDate) && (endDate == null || it.date <= endDate)
        }.sortedBy { it.date }

        val filteredExpenses = expenses.filter {
            (startDate == null || it.date >= startDate) && (endDate == null || it.date <= endDate)
        }.sortedBy { it.date }

        val csvBuilder = StringBuilder()
        // CSV Headers - Designed for direct import to Excel
        csvBuilder.append("Date,Type,Description,Category,Amount,Quantity,Weight,Unit,Linked Budget/Sender,Notes\n")

        // Add budgets (as Incomes)
        for (b in filteredBudgets) {
            val dateStr = formatDate(b.date)
            // Format for CSV (quoting names and notes to handle commas)
            val nameEsc = b.senderName.replace("\"", "\"\"")
            val notesEsc = b.notes.replace("\"", "\"\"")
            csvBuilder.append("\"$dateStr\",\"INCOME\",\"$nameEsc\",\"Budget Allocation\",\"${b.amount}\",\"\",\"\",\"\",\"\",\"$notesEsc\"\n")
        }

        // Add expenses
        for (e in filteredExpenses) {
            val dateStr = formatDate(e.date)
            val nameEsc = e.productName.replace("\"", "\"\"")
            val catEsc = e.category.replace("\"", "\"\"")
            val qty = e.quantity?.toString() ?: ""
            val weight = e.weight?.toString() ?: ""
            val unit = e.unitType ?: ""

            // Resolve budget source name
            val budgetObj = budgets.find { it.id == e.budgetId }
            val budgetSource = budgetObj?.senderName ?: "General"
            val budgetSourceEsc = budgetSource.replace("\"", "\"\"")

            csvBuilder.append("\"$dateStr\",\"EXPENSE\",\"$nameEsc\",\"$catEsc\",\"${e.amount}\",\"$qty\",\"$weight\",\"$unit\",\"$budgetSourceEsc\",\"${e.expenseType}\"\n")
        }

        val file = File(context.cacheDir, "Financial_Report_${System.currentTimeMillis()}.csv")
        file.writeText(csvBuilder.toString())
        return file
    }

    fun generateSurveyCsvReport(
        context: Context,
        records: List<SurveyRecord>
    ): File {
        val csvBuilder = StringBuilder()
        csvBuilder.append("Date,Client/Project Name,Poles Completed,Rate Per Pole,Total Earned,Amount Received,Amount Pending,Notes\n")

        val sortedRecords = records.sortedBy { it.date }
        for (r in sortedRecords) {
            val dateStr = formatDate(r.date)
            val clientEsc = r.clientName.replace("\"", "\"\"")
            val notesEsc = r.notes.replace("\"", "\"\"")
            csvBuilder.append("\"$dateStr\",\"$clientEsc\",\"${r.poleCount}\",\"${r.ratePerPole}\",\"${r.totalEarned}\",\"${r.amountReceived}\",\"${r.amountPending}\",\"$notesEsc\"\n")
        }

        val file = File(context.cacheDir, "Survey_Report_${System.currentTimeMillis()}.csv")
        file.writeText(csvBuilder.toString())
        return file
    }

    fun generateSurveyPdfReport(
        context: Context,
        records: List<SurveyRecord>
    ): File {
        val pdfDocument = PdfDocument()
        val pageWidth = 595 // A4 Size
        val pageHeight = 842 // A4 Size
        var pageNumber = 1

        val paint = Paint()
        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.BLACK
        }

        val totalEarned = records.sumOf { it.totalEarned }
        val totalReceived = records.sumOf { it.amountReceived }
        val totalPending = records.sumOf { it.amountPending }

        fun drawPageDecorations(canvas: Canvas, currentPageNum: Int): Int {
            // Header bar
            paint.color = Color.parseColor("#0F766E") // Teal Work Theme
            paint.style = Paint.Style.FILL
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 15f, paint)

            // Title
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 16f
            textPaint.color = Color.parseColor("#0F766E")
            canvas.drawText("SURVEYOR WORK & PAYMENTS REPORT", 40f, 45f, textPaint)

            // Subtitle
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.textSize = 8.5f
            textPaint.color = Color.parseColor("#64748B")
            canvas.drawText("Daily Work Logs, Pole Rates & Compensation Summary | by Tapash Biswas | GIS Platform", 40f, 60f, textPaint)

            // Timestamp
            val timeSdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val timestampStr = "Generated on: " + timeSdf.format(Date())
            textPaint.color = Color.parseColor("#94A3B8")
            textPaint.textSize = 8f
            canvas.drawText(timestampStr, pageWidth - 40f - textPaint.measureText(timestampStr), 45f, textPaint)

            // Page Number
            val pageStr = "Page $currentPageNum"
            canvas.drawText(pageStr, pageWidth - 40f - textPaint.measureText(pageStr), 60f, textPaint)

            // Top divider
            paint.color = Color.parseColor("#CBD5E1")
            paint.strokeWidth = 1f
            canvas.drawLine(40f, 75f, pageWidth - 40f, 75f, paint)

            return 85
        }

        fun drawSummaryCards(canvas: Canvas, startY: Float) {
            val cardWidth = (pageWidth - 80 - 20) / 3f
            val cardHeight = 45f

            val labels = arrayOf("TOTAL EARNED WORK", "TOTAL PAYMENTS RECEIVED", "TOTAL PENDING PAYMENTS")
            val values = arrayOf(formatCurrency(totalEarned), formatCurrency(totalReceived), formatCurrency(totalPending))
            val bgColors = arrayOf("#F0FDFA", "#F0FDF4", "#FEF2F2")
            val textColors = arrayOf("#0F766E", "#166534", "#991B1B")

            for (i in 0..2) {
                val left = 40f + i * (cardWidth + 10f)
                val top = startY
                val right = left + cardWidth
                val bottom = top + cardHeight

                paint.color = Color.parseColor(bgColors[i])
                paint.style = Paint.Style.FILL
                canvas.drawRoundRect(RectF(left, top, right, bottom), 4f, 4f, paint)

                paint.color = Color.parseColor(textColors[i])
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 0.5f
                canvas.drawRoundRect(RectF(left, top, right, bottom), 4f, 4f, paint)

                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textPaint.textSize = 7f
                textPaint.color = Color.parseColor("#64748B")
                canvas.drawText(labels[i], left + 8f, top + 15f, textPaint)

                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textPaint.textSize = 11f
                textPaint.color = Color.parseColor(textColors[i])
                canvas.drawText(values[i], left + 8f, top + 34f, textPaint)
            }
        }

        fun drawTableHeaders(canvas: Canvas, startY: Float) {
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#0F766E")
            canvas.drawRect(40f, startY, pageWidth - 40f, startY + 20f, paint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 8.5f
            textPaint.color = Color.WHITE

            canvas.drawText("Date", 45f, startY + 14f, textPaint)
            canvas.drawText("Client / Project", 110f, startY + 14f, textPaint)
            canvas.drawText("Work Detail", 260f, startY + 14f, textPaint)
            canvas.drawText("Earned", 360f, startY + 14f, textPaint)
            canvas.drawText("Received", 440f, startY + 14f, textPaint)
            canvas.drawText("Pending", pageWidth - 45f - textPaint.measureText("Pending"), startY + 14f, textPaint)
        }

        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        var y = drawPageDecorations(canvas, pageNumber).toFloat()

        drawSummaryCards(canvas, y)
        y += 60f

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 11f
        textPaint.color = Color.parseColor("#0F766E")
        canvas.drawText("Surveyor Daily Work Ledger", 40f, y, textPaint)
        y += 10f

        drawTableHeaders(canvas, y)
        y += 20f

        val sortedRecords = records.sortedByDescending { it.date }
        for (record in sortedRecords) {
            if (y > pageHeight - 60f) {
                pdfDocument.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                y = drawPageDecorations(canvas, pageNumber).toFloat()
                drawTableHeaders(canvas, y)
                y += 20f
            }

            paint.style = Paint.Style.FILL
            paint.color = if (y.toInt() % 2 == 0) Color.parseColor("#F8FAFC") else Color.WHITE
            canvas.drawRect(40f, y, pageWidth - 40f, y + 22f, paint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.textSize = 8.5f
            textPaint.color = Color.parseColor("#1E293B")

            val dateStr = formatDate(record.date)
            var clientStr = record.clientName
            if (textPaint.measureText(clientStr) > 140f) {
                clientStr = clientStr.take(18) + "..."
            }
            val detailStr = "${record.poleCount} poles @ ₹${String.format(Locale.US, "%.1f", record.ratePerPole)}"
            val earnedStr = formatCurrency(record.totalEarned)
            val receivedStr = formatCurrency(record.amountReceived)
            val pendingStr = formatCurrency(record.amountPending)

            canvas.drawText(dateStr, 45f, y + 14f, textPaint)
            canvas.drawText(clientStr, 110f, y + 14f, textPaint)
            canvas.drawText(detailStr, 260f, y + 14f, textPaint)
            
            textPaint.color = Color.parseColor("#0F766E")
            canvas.drawText(earnedStr, 360f, y + 14f, textPaint)
            
            textPaint.color = Color.parseColor("#166534")
            canvas.drawText(receivedStr, 440f, y + 14f, textPaint)
            
            textPaint.color = if (record.amountPending > 0) Color.parseColor("#991B1B") else Color.parseColor("#64748B")
            canvas.drawText(pendingStr, pageWidth - 45f - textPaint.measureText(pendingStr), y + 14f, textPaint)

            paint.color = Color.parseColor("#F1F5F9")
            paint.strokeWidth = 0.5f
            canvas.drawLine(40f, y + 22f, pageWidth - 40f, y + 22f, paint)

            y += 22f
        }

        if (y > pageHeight - 50f) {
            pdfDocument.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            page = pdfDocument.startPage(pageInfo)
            canvas = page.canvas
            y = drawPageDecorations(canvas, pageNumber).toFloat()
        }

        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#F1F5F9")
        canvas.drawRect(40f, y, pageWidth - 40f, y + 25f, paint)

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 9f
        textPaint.color = Color.parseColor("#0F766E")
        canvas.drawText("GRAND TOTALS", 45f, y + 16f, textPaint)

        val totalEarnedStr = formatCurrency(totalEarned)
        val totalReceivedStr = formatCurrency(totalReceived)
        val totalPendingStr = formatCurrency(totalPending)

        canvas.drawText(totalEarnedStr, 360f, y + 16f, textPaint)
        textPaint.color = Color.parseColor("#166534")
        canvas.drawText(totalReceivedStr, 440f, y + 16f, textPaint)
        textPaint.color = Color.parseColor("#991B1B")
        canvas.drawText(totalPendingStr, pageWidth - 45f - textPaint.measureText(totalPendingStr), y + 16f, textPaint)

        pdfDocument.finishPage(page)

        val file = File(context.cacheDir, "Survey_Report_${System.currentTimeMillis()}.pdf")
        val outputStream = FileOutputStream(file)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
        outputStream.flush()
        outputStream.close()

        return file
    }

    fun generateSalaryCsvReport(
        context: Context,
        records: List<SalaryRecord>,
        budgets: List<SalaryBudget>
    ): File {
        val file = File(context.cacheDir, "Farm_Salary_Report_${System.currentTimeMillis()}.csv")
        val writer = file.bufferedWriter()

        // CSV Header
        writer.write("Date,Type,Worker or Source Name,Amount,Paid By,Role or Work,Payment Mode,Notes\n")

        val sdf = SimpleDateFormat("dd-MMMM-yyyy", Locale.getDefault())

        // Write salary budgets
        budgets.sortedByDescending { it.date }.forEach { b ->
            val dateStr = sdf.format(Date(b.date))
            val notesClean = b.notes.replace("\"", "\"\"")
            val sourceClean = b.sourceName.replace("\"", "\"\"")
            writer.write("\"$dateStr\",\"BUDGET\",\"$sourceClean\",${b.amount},\"Owner\",\"Labor Fund Budget\",\"N/A\",\"$notesClean\"\n")
        }

        // Write salary payments
        records.sortedByDescending { it.date }.forEach { r ->
            val dateStr = sdf.format(Date(r.date))
            val workerClean = r.workerName.replace("\"", "\"\"")
            val paidByClean = r.paidBy.replace("\"", "\"\"")
            val roleClean = r.roleOrWork.replace("\"", "\"\"")
            val modeClean = r.paymentMode.replace("\"", "\"\"")
            val notesClean = r.notes.replace("\"", "\"\"")
            writer.write("\"$dateStr\",\"SALARY\",\"$workerClean\",${r.amount},\"$paidByClean\",\"$roleClean\",\"$modeClean\",\"$notesClean\"\n")
        }

        writer.flush()
        writer.close()
        return file
    }

    fun generateSalaryPdfReport(
        context: Context,
        records: List<SalaryRecord>,
        budgets: List<SalaryBudget>
    ): File {
        val pdfDocument = PdfDocument()
        val paint = Paint()
        val textPaint = Paint()

        val pageWidth = 595
        val pageHeight = 842

        val totalBudget = budgets.sumOf { it.amount }
        val totalPaid = records.sumOf { it.amount }
        val balance = totalBudget - totalPaid

        var pageNumber = 1

        fun drawPageDecorations(canvas: Canvas, currentPageNum: Int): Int {
            // Header Bar
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#15803D") // Forest Farm Green
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 6f, paint)

            // Brand / Title
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 18f
            textPaint.color = Color.parseColor("#15803D")
            canvas.drawText("Farm Salary & Labor Ledger", 40f, 40f, textPaint)

            // Subtitle
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.textSize = 9f
            textPaint.color = Color.parseColor("#64748B")
            canvas.drawText("Worker Wages, Allocations & Payer Settlement Ledger", 40f, 55f, textPaint)

            // Date & Timestamp
            val timestampStr = "Generated: ${SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())}"
            textPaint.textSize = 8.5f
            textPaint.color = Color.parseColor("#475569")
            canvas.drawText(timestampStr, pageWidth - 40f - textPaint.measureText(timestampStr), 40f, textPaint)

            // Page Number
            val pageStr = "Page $currentPageNum"
            canvas.drawText(pageStr, pageWidth - 40f - textPaint.measureText(pageStr), 55f, textPaint)

            // Divider
            paint.color = Color.parseColor("#CBD5E1")
            paint.strokeWidth = 1f
            canvas.drawLine(40f, 68f, pageWidth - 40f, 68f, paint)

            return 78
        }

        fun drawSummaryCards(canvas: Canvas, startY: Float) {
            val cardWidth = (pageWidth - 80 - 20) / 3f
            val cardHeight = 45f

            val labels = arrayOf("TOTAL SALARY BUDGET", "TOTAL SALARIES PAID", "REMAINING BALANCE")
            val values = arrayOf(formatCurrency(totalBudget), formatCurrency(totalPaid), formatCurrency(balance))
            val bgColors = arrayOf("#F0FDF4", "#FEF2F2", if (balance >= 0) "#F0FDFA" else "#FFFBEB")
            val textColors = arrayOf("#15803D", "#991B1B", if (balance >= 0) "#0F766E" else "#B45309")

            for (i in 0..2) {
                val left = 40f + i * (cardWidth + 10f)
                val top = startY
                val right = left + cardWidth
                val bottom = top + cardHeight

                paint.color = Color.parseColor(bgColors[i])
                paint.style = Paint.Style.FILL
                canvas.drawRoundRect(RectF(left, top, right, bottom), 4f, 4f, paint)

                paint.color = Color.parseColor(textColors[i])
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 0.5f
                canvas.drawRoundRect(RectF(left, top, right, bottom), 4f, 4f, paint)

                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textPaint.textSize = 7f
                textPaint.color = Color.parseColor("#64748B")
                canvas.drawText(labels[i], left + 8f, top + 15f, textPaint)

                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textPaint.textSize = 11f
                textPaint.color = Color.parseColor(textColors[i])
                canvas.drawText(values[i], left + 8f, top + 34f, textPaint)
            }
        }

        fun drawTableHeaders(canvas: Canvas, startY: Float) {
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#15803D")
            canvas.drawRect(40f, startY, pageWidth - 40f, startY + 20f, paint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 8.5f
            textPaint.color = Color.WHITE

            canvas.drawText("Date", 45f, startY + 14f, textPaint)
            canvas.drawText("Worker Name", 110f, startY + 14f, textPaint)
            canvas.drawText("Role / Work", 225f, startY + 14f, textPaint)
            canvas.drawText("Paid By", 320f, startY + 14f, textPaint)
            canvas.drawText("Mode", 415f, startY + 14f, textPaint)
            val amtStr = "Amount"
            canvas.drawText(amtStr, pageWidth - 45f - textPaint.measureText(amtStr), startY + 14f, textPaint)
        }

        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        var y = drawPageDecorations(canvas, pageNumber).toFloat()

        drawSummaryCards(canvas, y)
        y += 56f

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 11f
        textPaint.color = Color.parseColor("#15803D")
        canvas.drawText("Worker Salary Disbursements (${records.size} Payments)", 40f, y, textPaint)
        y += 10f

        drawTableHeaders(canvas, y)
        y += 20f

        val sortedRecords = records.sortedByDescending { it.date }
        for (record in sortedRecords) {
            if (y > pageHeight - 60f) {
                pdfDocument.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                y = drawPageDecorations(canvas, pageNumber).toFloat()
                drawTableHeaders(canvas, y)
                y += 20f
            }

            paint.style = Paint.Style.FILL
            paint.color = if (y.toInt() % 2 == 0) Color.parseColor("#F8FAFC") else Color.WHITE
            canvas.drawRect(40f, y, pageWidth - 40f, y + 22f, paint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.textSize = 8.5f
            textPaint.color = Color.parseColor("#1E293B")

            val dateStr = formatDate(record.date)
            var workerStr = record.workerName
            if (textPaint.measureText(workerStr) > 105f) {
                workerStr = workerStr.take(16) + "..."
            }
            var roleStr = record.roleOrWork.ifBlank { "Farm Worker" }
            if (textPaint.measureText(roleStr) > 90f) {
                roleStr = roleStr.take(14) + "..."
            }
            var paidByStr = record.paidBy.ifBlank { "Owner" }
            if (textPaint.measureText(paidByStr) > 90f) {
                paidByStr = paidByStr.take(14) + "..."
            }
            val modeStr = record.paymentMode
            val amtFormatted = formatCurrency(record.amount)

            canvas.drawText(dateStr, 45f, y + 14f, textPaint)
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(workerStr, 110f, y + 14f, textPaint)
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText(roleStr, 225f, y + 14f, textPaint)
            canvas.drawText(paidByStr, 320f, y + 14f, textPaint)
            canvas.drawText(modeStr, 415f, y + 14f, textPaint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.color = Color.parseColor("#15803D")
            canvas.drawText(amtFormatted, pageWidth - 45f - textPaint.measureText(amtFormatted), y + 14f, textPaint)

            paint.color = Color.parseColor("#F1F5F9")
            paint.strokeWidth = 0.5f
            canvas.drawLine(40f, y + 22f, pageWidth - 40f, y + 22f, paint)

            y += 22f
        }

        if (y > pageHeight - 50f) {
            pdfDocument.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            page = pdfDocument.startPage(pageInfo)
            canvas = page.canvas
            y = drawPageDecorations(canvas, pageNumber).toFloat()
        }

        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#DCFCE7")
        canvas.drawRect(40f, y, pageWidth - 40f, y + 25f, paint)

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 9f
        textPaint.color = Color.parseColor("#15803D")
        canvas.drawText("TOTAL SALARIES PAID", 45f, y + 16f, textPaint)

        val totalPaidStr = formatCurrency(totalPaid)
        canvas.drawText(totalPaidStr, pageWidth - 45f - textPaint.measureText(totalPaidStr), y + 16f, textPaint)

        pdfDocument.finishPage(page)

        val file = File(context.cacheDir, "Farm_Salary_Report_${System.currentTimeMillis()}.pdf")
        val outputStream = FileOutputStream(file)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
        outputStream.flush()
        outputStream.close()

        return file
    }
}
