package com.example.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import android.util.LruCache
import com.example.data.Budget
import com.example.data.Expense
import com.example.data.SalaryRecord
import com.example.data.SurveyRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class SheetBackupData(
    val expenses: List<Expense> = emptyList(),
    val salaryRecords: List<SalaryRecord> = emptyList(),
    val surveyRecords: List<SurveyRecord> = emptyList(),
    val budgets: List<Budget> = emptyList()
)

object GoogleSheetsSyncManager {
    private const val PREFS_NAME = "google_sheets_sync_prefs"
    private const val KEY_WEBHOOK_URL = "webhook_url"
    private const val KEY_AUTO_SYNC = "auto_sync_enabled"
    private const val KEY_LAST_SYNC_TIME = "last_sync_time"

    const val EMBEDDED_WEBHOOK_URL = "https://script.google.com/macros/s/AKfycbz0KdyPeoTJMjzYQ8p4IhjlGTMM39NXPwAmqLBykH2A8nQCWDJRQcJl3mPXnuH73RyjcA/exec"
    const val DEFAULT_WEBHOOK_URL = EMBEDDED_WEBHOOK_URL

    fun getWebhookUrl(context: Context): String {
        return EMBEDDED_WEBHOOK_URL
    }

    fun setWebhookUrl(context: Context, url: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_WEBHOOK_URL, EMBEDDED_WEBHOOK_URL).apply()
    }

    fun isAutoSyncEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_AUTO_SYNC, true)
    }

    fun setAutoSyncEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_AUTO_SYNC, enabled).apply()
    }

    const val AUTO_SYNC_COOLDOWN_MS = 15L * 60L * 1000L // 15 minutes

    fun getLastSyncTime(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_LAST_SYNC_TIME, 0L)
    }

    fun setLastSyncTime(context: Context, time: Long) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_SYNC_TIME, time).apply()
    }

    fun isNetworkAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    fun shouldRunAutoSync(context: Context): Boolean {
        if (!isAutoSyncEnabled(context)) return false
        if (getWebhookUrl(context).isBlank()) return false
        if (!isNetworkAvailable(context)) return false
        val lastSync = getLastSyncTime(context)
        return (System.currentTimeMillis() - lastSync) >= AUTO_SYNC_COOLDOWN_MS
    }

    // Thread-safe DD-January-YYYY formatter + LRU cache for zero-jank Compose scrolling
    private val sdfThreadLocal = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd-MMMM-yyyy", Locale.getDefault())
    }
    private val formattedDateCache = LruCache<Long, String>(2048)

    private val isoFormatsThreadLocal = object : ThreadLocal<List<SimpleDateFormat>>() {
        override fun initialValue(): List<SimpleDateFormat> = listOf(
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") },
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        )
    }

    // List of date formats supported for reading back from Google Sheets and CSV exports (ThreadLocal for thread safety)
    private val dateFormatsThreadLocal = object : ThreadLocal<List<SimpleDateFormat>>() {
        override fun initialValue(): List<SimpleDateFormat> = listOf(
            SimpleDateFormat("dd-MMMM-yyyy", Locale.getDefault()),
            SimpleDateFormat("dd-MMMM-yyyy", Locale.US),
            SimpleDateFormat("dd-MMMM-yyyy HH:mm", Locale.getDefault()),
            SimpleDateFormat("dd-MMMM-yyyy HH:mm:ss", Locale.getDefault()),
            SimpleDateFormat("dd/MM/yy", Locale.getDefault()),
            SimpleDateFormat("dd/MM/yy HH:mm", Locale.getDefault()),
            SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()),
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()),
            SimpleDateFormat("MMM dd, yyyy", Locale.US),
            SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()),
            SimpleDateFormat("dd-MMM-yyyy", Locale.US),
            SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault()),
            SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()),
            SimpleDateFormat("dd-MM-yy", Locale.getDefault()),
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()),
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()),
            SimpleDateFormat("MM/dd/yyyy", Locale.getDefault()),
            SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())
        )
    }

    // Convert any date millis or parsed timestamp into local midday (12:00:00) timestamp
    fun toLocalMidday(dateMillis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = dateMillis
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    // Convert DatePicker UTC midnight millis into the same calendar day's local midday timestamp
    fun utcMidnightToLocalMidday(utcMidnightMillis: Long): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMidnightMillis
        }
        val year = utcCal.get(Calendar.YEAR)
        val month = utcCal.get(Calendar.MONTH)
        val day = utcCal.get(Calendar.DAY_OF_MONTH)

        val localCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return localCal.timeInMillis
    }

    fun formatDate(timestamp: Long): String {
        val cached = formattedDateCache.get(timestamp)
        if (cached != null) return cached
        val formatted = sdfThreadLocal.get()!!.format(Date(timestamp))
        formattedDateCache.put(timestamp, formatted)
        return formatted
    }

    fun tryParseDate(str: String): Long? {
        var trimmed = str.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.startsWith("'")) {
            trimmed = trimmed.substring(1).trim()
        }
        val longVal = trimmed.toLongOrNull()
        if (longVal != null && longVal > 946684800000L && longVal < 2524608000000L) {
            return toLocalMidday(longVal)
        }

        // Special handling for ISO format strings returned by Google Sheets (e.g. 2026-09-06T18:30:00.000Z)
        if (trimmed.contains("T") && trimmed.endsWith("Z")) {
            val isoFormats = isoFormatsThreadLocal.get()!!
            for (f in isoFormats) {
                try {
                    val parsed = f.parse(trimmed)
                    if (parsed != null) {
                        val istCal = Calendar.getInstance(TimeZone.getTimeZone("GMT+05:30")).apply {
                            time = parsed
                        }
                        val year = istCal.get(Calendar.YEAR)
                        val month = istCal.get(Calendar.MONTH)
                        val day = istCal.get(Calendar.DAY_OF_MONTH)

                        val localCal = Calendar.getInstance().apply {
                            set(Calendar.YEAR, year)
                            set(Calendar.MONTH, month)
                            set(Calendar.DAY_OF_MONTH, day)
                            set(Calendar.HOUR_OF_DAY, 12)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        return localCal.timeInMillis
                    }
                } catch (_: Exception) {}
            }
        }

        val formats = dateFormatsThreadLocal.get()!!
        for (f in formats) {
            try {
                val parsed = f.parse(trimmed)
                if (parsed != null && parsed.year > 90) {
                    return toLocalMidday(parsed.time)
                }
            } catch (_: Exception) {}
        }
        return null
    }

    fun parseDateString(str: String): Long {
        return tryParseDate(str) ?: System.currentTimeMillis()
    }

    // Formatters with stable ID and explicit DD/MM/YY string format
    fun formatExpenseRow(
        id: Int,
        dateLong: Long,
        title: String,
        category: String,
        amount: Double,
        nature: String,
        qty: Int? = null,
        weight: Double? = null,
        unit: String? = null,
        notes: String = ""
    ): List<Any> {
        return listOf(
            "EXP-$id",
            formatDate(dateLong),
            title,
            category,
            amount,
            nature,
            qty ?: "",
            weight ?: "",
            unit ?: "",
            notes
        )
    }

    fun formatSalaryRow(
        id: Int,
        dateLong: Long,
        workerName: String,
        role: String,
        amount: Double,
        paidBy: String,
        paymentMode: String,
        notes: String
    ): List<Any> {
        return listOf(
            "SAL-$id",
            formatDate(dateLong),
            workerName,
            role,
            amount,
            paidBy,
            paymentMode,
            notes
        )
    }

    fun formatSurveyorRow(
        id: Int,
        dateLong: Long,
        clientOrLocation: String,
        poleCount: Int,
        ratePerPole: Double,
        amountReceived: Double,
        status: String,
        remarks: String
    ): List<Any> {
        return listOf(
            "SUR-$id",
            formatDate(dateLong),
            clientOrLocation,
            poleCount,
            ratePerPole,
            amountReceived,
            status,
            remarks
        )
    }

    fun formatBudgetRow(
        id: Int,
        dateLong: Long,
        senderName: String,
        amount: Double,
        budgetType: String,
        notes: String
    ): List<Any> {
        return listOf(
            "BUD-$id",
            formatDate(dateLong),
            senderName,
            amount,
            budgetType,
            notes
        )
    }

    // Execute HTTP GET to Google Apps Script with manual redirect handling
    suspend fun executeScriptGetRequest(
        context: Context,
        queryParams: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        val webhookUrl = getWebhookUrl(context)
        if (webhookUrl.isBlank()) {
            return@withContext Result.failure(Exception("Webhook URL is not configured. Please paste your Google Sheets Web App URL."))
        }

        var connection: HttpURLConnection? = null
        try {
            val fullUrl = if (queryParams.isNotBlank()) {
                if (webhookUrl.contains("?")) "$webhookUrl&${queryParams.removePrefix("?")}" else "$webhookUrl$queryParams"
            } else webhookUrl

            connection = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Mozilla/5.0 Android App")
                connectTimeout = 20000
                readTimeout = 20000
                instanceFollowRedirects = false
            }

            var responseCode = connection.responseCode
            var redirectCount = 0
            while ((responseCode in 300..399) && redirectCount < 5) {
                redirectCount++
                val newUrl = connection?.getHeaderField("Location") ?: break
                connection?.disconnect()

                connection = (URL(newUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "Mozilla/5.0 Android App")
                    connectTimeout = 20000
                    readTimeout = 20000
                    instanceFollowRedirects = true
                }
                responseCode = connection.responseCode
            }

            if (responseCode in 200..299) {
                val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
                return@withContext Result.success(responseBody)
            } else {
                val err = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP $responseCode"
                return@withContext Result.failure(Exception("Google Sheets response error ($responseCode): $err"))
            }
        } catch (e: Exception) {
            Log.e("SheetsSync", "Failed GET to Google Sheets", e)
            return@withContext Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    // Execute HTTP POST to Google Apps Script with manual redirect handling
    suspend fun executeScriptRequest(
        context: Context,
        payloadJson: JSONObject
    ): Result<String> = withContext(Dispatchers.IO) {
        val webhookUrl = getWebhookUrl(context)
        if (webhookUrl.isBlank()) {
            return@withContext Result.failure(Exception("Webhook URL is not configured. Please paste your Google Sheets Web App URL."))
        }

        var connection: HttpURLConnection? = null
        try {
            val payload = payloadJson.toString()
            val url = URL(webhookUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Connection", "close")
                doOutput = true
                doInput = true
                connectTimeout = 15000
                readTimeout = 15000
                instanceFollowRedirects = false
            }

            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(payload)
                writer.flush()
            }

            var responseCode = connection.responseCode

            // Follow redirects if returned (standard Google Apps Script behaviour: 302 -> script.googleusercontent.com)
            var redirectCount = 0
            while ((responseCode in 300..399) && redirectCount < 5) {
                redirectCount++
                val newUrl = connection?.getHeaderField("Location") ?: break
                connection?.disconnect()

                connection = (URL(newUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Connection", "close")
                    connectTimeout = 15000
                    readTimeout = 15000
                    instanceFollowRedirects = true
                }
                responseCode = connection.responseCode
            }

            if (responseCode in 200..299) {
                val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
                // Inspect response body for Google Apps Script logical error
                try {
                    val jsonObj = JSONObject(responseBody)
                    if (jsonObj.optString("status") == "error") {
                        val errMsg = jsonObj.optString("message", "Script execution error")
                        return@withContext Result.failure(Exception(errMsg))
                    }
                } catch (_: Exception) {}
                setLastSyncTime(context, System.currentTimeMillis())
                return@withContext Result.success(responseBody)
            } else {
                val err = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP $responseCode"
                return@withContext Result.failure(Exception("Google Sheets response error ($responseCode): $err"))
            }
        } catch (e: Exception) {
            Log.e("SheetsSync", "Failed to communicate with Google Sheets script", e)
            return@withContext Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    // Insert row
    suspend fun sendRow(
        context: Context,
        sheetType: String,
        rowValues: List<Any>,
        recordId: String = "",
        action: String = "ADD"
    ): Result<String> {
        val jsonObject = JSONObject()
        jsonObject.put("action", action)
        jsonObject.put("type", sheetType)
        if (recordId.isNotBlank()) {
            jsonObject.put("id", recordId)
            jsonObject.put("recordId", recordId)
        }
        val jsonArray = JSONArray()
        rowValues.forEach { jsonArray.put(it) }
        jsonObject.put("row", jsonArray)

        return executeScriptRequest(context, jsonObject)
    }

    // Update existing row
    suspend fun updateRow(
        context: Context,
        sheetType: String,
        recordId: String,
        rowValues: List<Any>
    ): Result<String> {
        val jsonObject = JSONObject()
        jsonObject.put("action", "UPDATE")
        jsonObject.put("type", sheetType)
        jsonObject.put("id", recordId)
        jsonObject.put("recordId", recordId)
        val jsonArray = JSONArray()
        rowValues.forEach { jsonArray.put(it) }
        jsonObject.put("row", jsonArray)

        return executeScriptRequest(context, jsonObject)
    }

    // Delete existing row
    suspend fun deleteRow(
        context: Context,
        sheetType: String,
        recordId: String
    ): Result<String> {
        val jsonObject = JSONObject()
        jsonObject.put("action", "DELETE")
        jsonObject.put("type", sheetType)
        jsonObject.put("id", recordId)
        jsonObject.put("recordId", recordId)

        return executeScriptRequest(context, jsonObject)
    }

    // High-performance batch synchronization of all tables in one atomic request
    suspend fun batchSyncAll(
        context: Context,
        budgets: List<List<Any>>,
        expenses: List<List<Any>>,
        salaries: List<List<Any>>,
        surveys: List<List<Any>>
    ): Result<String> {
        val jsonObject = JSONObject()
        jsonObject.put("action", "BATCH_SYNC")

        val bArray = JSONArray()
        budgets.forEach { row ->
            val r = JSONArray()
            row.forEach { r.put(it) }
            bArray.put(r)
        }
        jsonObject.put("budgets", bArray)

        val eArray = JSONArray()
        expenses.forEach { row ->
            val r = JSONArray()
            row.forEach { r.put(it) }
            eArray.put(r)
        }
        jsonObject.put("expenses", eArray)

        val sArray = JSONArray()
        salaries.forEach { row ->
            val r = JSONArray()
            row.forEach { r.put(it) }
            sArray.put(r)
        }
        jsonObject.put("salaries", sArray)

        val surArray = JSONArray()
        surveys.forEach { row ->
            val r = JSONArray()
            row.forEach { r.put(it) }
            surArray.put(r)
        }
        jsonObject.put("surveys", surArray)

        return executeScriptRequest(context, jsonObject)
    }

    // Format and clean up Google Sheets (removes clutter, deduplicates, formats headers)
    suspend fun cleanAndFormatSheets(context: Context): Result<String> {
        val jsonObject = JSONObject()
        jsonObject.put("action", "CLEANUP")
        return executeScriptRequest(context, jsonObject)
    }

    // Restore / Fetch all past records from Google Sheets
    suspend fun fetchAllData(context: Context): Result<SheetBackupData> = withContext(Dispatchers.IO) {
        val jsonObject = JSONObject()
        jsonObject.put("action", "FETCH_ALL")

        // First attempt POST
        var rawResponse = executeScriptRequest(context, jsonObject).getOrNull()

        // If POST failed or returned an HTML page (like Google error page), fall back to direct GET
        if (rawResponse.isNullOrBlank() || rawResponse.trim().startsWith("<")) {
            Log.w("SheetsSync", "POST FETCH_ALL returned empty or HTML response. Falling back to GET...")
            val getResult = executeScriptGetRequest(context, "?action=FETCH_ALL")
            rawResponse = getResult.getOrNull()
        }

        if (rawResponse.isNullOrBlank() || rawResponse.trim().startsWith("<")) {
            return@withContext Result.failure(
                Exception("Could not retrieve data from Google Sheets. Please ensure your Google Apps Script is deployed as a Web App with access set to 'Anyone'.")
            )
        }

        try {
            val root = JSONObject(rawResponse)
            val dataObj = root.optJSONObject("data") ?: root

            val expensesList = mutableListOf<Expense>()
            val salaryList = mutableListOf<SalaryRecord>()
            val surveyList = mutableListOf<SurveyRecord>()
            val budgetsList = mutableListOf<Budget>()

            // Helper to parse Expense from a native row JSONArray
            fun parseNativeExpenseRow(rowArr: JSONArray): Expense? {
                if (rowArr.length() < 3) return null
                val firstVal = rowArr.optString(0, "")
                val hasIdCol = firstVal.startsWith("EXP-", ignoreCase = true)
                val id = if (hasIdCol) firstVal.replace("EXP-", "", ignoreCase = true).toIntOrNull() ?: 0 else 0
                val dateIndex = if (hasIdCol) 1 else 0
                val titleIndex = if (hasIdCol) 2 else 1
                val catIndex = if (hasIdCol) 3 else 2
                val amtIndex = if (hasIdCol) 4 else 3
                val natureIndex = if (hasIdCol) 5 else 4
                val qtyIndex = if (hasIdCol) 6 else -1
                val wtIndex = if (hasIdCol) 7 else -1
                val unitIndex = if (hasIdCol) 8 else -1

                val dateRaw = rowArr.optString(dateIndex, "")
                val title = rowArr.optString(titleIndex, "").uppercase().trim()
                val cat = rowArr.optString(catIndex, "Others").trim()
                val amt = rowArr.optDouble(amtIndex, rowArr.optString(amtIndex, "0").replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0)
                val nature = rowArr.optString(natureIndex, "Professional").trim()
                val qty = if (qtyIndex >= 0 && qtyIndex < rowArr.length()) rowArr.optString(qtyIndex).toIntOrNull() else null
                val wt = if (wtIndex >= 0 && wtIndex < rowArr.length()) rowArr.optString(wtIndex).toDoubleOrNull() else null
                val unit = if (unitIndex >= 0 && unitIndex < rowArr.length()) rowArr.optString(unitIndex).takeIf { it.isNotBlank() } else null

                var timestamp = parseDateString(dateRaw)
                var notes = ""
                if (hasIdCol) {
                    if (rowArr.length() >= 11) {
                        val col9 = rowArr.optString(9, "")
                        val col9Long = col9.toLongOrNull() ?: 0L
                        if (col9Long > 1000000000000L) {
                            timestamp = col9Long
                            notes = rowArr.optString(10, "").trim()
                        } else {
                            notes = col9.trim()
                        }
                    } else if (rowArr.length() >= 10) {
                        notes = rowArr.optString(9, "").trim()
                    }
                } else {
                    notes = rowArr.optString(6, "").trim()
                }

                if (title.isNotBlank() && !title.equals("TITLE", ignoreCase = true) && !title.equals("PRODUCT/TITLE", ignoreCase = true) && !title.equals("ID", ignoreCase = true)) {
                    return Expense(
                        id = id,
                        budgetId = null,
                        productName = title,
                        amount = amt,
                        date = timestamp,
                        category = if (cat.isBlank()) "Others" else cat,
                        quantity = qty,
                        weight = wt,
                        unitType = unit,
                        expenseType = if (nature.isBlank()) "Professional" else nature
                    )
                }
                return null
            }

            // Helper to parse Salary from a native row JSONArray
            fun parseNativeSalaryRow(rowArr: JSONArray): SalaryRecord? {
                if (rowArr.length() < 3) return null
                val firstVal = rowArr.optString(0, "")
                val hasIdCol = firstVal.startsWith("SAL-", ignoreCase = true)
                val id = if (hasIdCol) firstVal.replace("SAL-", "", ignoreCase = true).toIntOrNull() ?: 0 else 0
                val dateIndex = if (hasIdCol) 1 else 0
                val nameIndex = if (hasIdCol) 2 else 1
                val roleIndex = if (hasIdCol) 3 else 2
                val amtIndex = if (hasIdCol) 4 else 3
                val paidByIndex = if (hasIdCol) 5 else 4
                val modeIndex = if (hasIdCol) 6 else 5

                val dateRaw = rowArr.optString(dateIndex, "")
                val name = rowArr.optString(nameIndex, "").trim()
                val role = rowArr.optString(roleIndex, "Farm Worker").trim()
                val amt = rowArr.optDouble(amtIndex, rowArr.optString(amtIndex, "0").replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0)
                val paidBy = rowArr.optString(paidByIndex, "Tapash (Owner)").trim()
                val mode = rowArr.optString(modeIndex, "Cash").trim()

                var timestamp = parseDateString(dateRaw)
                var notes = ""
                if (hasIdCol) {
                    if (rowArr.length() >= 9) {
                        val col7 = rowArr.optString(7, "")
                        val col7Long = col7.toLongOrNull() ?: 0L
                        if (col7Long > 1000000000000L) {
                            timestamp = col7Long
                            notes = rowArr.optString(8, "").trim()
                        } else {
                            notes = col7.trim()
                        }
                    } else if (rowArr.length() >= 8) {
                        notes = rowArr.optString(7, "").trim()
                    }
                } else {
                    notes = rowArr.optString(6, "").trim()
                }

                if (name.isNotBlank() && !name.equals("WORKER NAME", ignoreCase = true) && !name.equals("ID", ignoreCase = true)) {
                    return SalaryRecord(
                        id = id,
                        workerName = name,
                        amount = amt,
                        date = timestamp,
                        paidBy = if (paidBy.isBlank()) "Tapash (Owner)" else paidBy,
                        roleOrWork = if (role.isBlank()) "Farm Worker" else role,
                        paymentMode = if (mode.isBlank()) "Cash" else mode,
                        notes = notes
                    )
                }
                return null
            }

            // Helper to parse Survey from a native row JSONArray
            fun parseNativeSurveyRow(rowArr: JSONArray): SurveyRecord? {
                if (rowArr.length() < 3) return null
                val firstVal = rowArr.optString(0, "")
                val hasIdCol = firstVal.startsWith("SUR-", ignoreCase = true)
                val id = if (hasIdCol) firstVal.replace("SUR-", "", ignoreCase = true).toIntOrNull() ?: 0 else 0
                val dateIndex = if (hasIdCol) 1 else 0
                val clientIndex = if (hasIdCol) 2 else 1
                val polesIndex = if (hasIdCol) 3 else 2
                val rateIndex = if (hasIdCol) 4 else 3
                val recIndex = if (hasIdCol) 5 else 4

                val dateRaw = rowArr.optString(dateIndex, "")
                val cName = rowArr.optString(clientIndex, "").trim()
                val poles = rowArr.optString(polesIndex).toIntOrNull() ?: 0
                val rate = rowArr.optDouble(rateIndex, rowArr.optString(rateIndex, "0").replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0)
                val rec = rowArr.optDouble(recIndex, rowArr.optString(recIndex, "0").replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0)

                var timestamp = parseDateString(dateRaw)
                var notes = ""
                if (hasIdCol) {
                    if (rowArr.length() >= 9) {
                        val col7 = rowArr.optString(7, "")
                        val col7Long = col7.toLongOrNull() ?: 0L
                        if (col7Long > 1000000000000L) {
                            timestamp = col7Long
                            notes = rowArr.optString(8, "").trim()
                        } else {
                            notes = col7.trim()
                        }
                    } else if (rowArr.length() >= 8) {
                        notes = rowArr.optString(7, "").trim()
                    }
                } else {
                    notes = rowArr.optString(5, "").trim()
                }

                if (cName.isNotBlank() && !cName.equals("CLIENT NAME", ignoreCase = true) && !cName.equals("CLIENT/LOCATION", ignoreCase = true) && !cName.equals("ID", ignoreCase = true)) {
                    return SurveyRecord(
                        id = id,
                        date = timestamp,
                        clientName = cName,
                        poleCount = poles,
                        ratePerPole = rate,
                        amountReceived = rec,
                        notes = notes
                    )
                }
                return null
            }

            // Helper to parse Budget from a native row JSONArray
            fun parseNativeBudgetRow(rowArr: JSONArray): Budget? {
                if (rowArr.length() < 3) return null
                val firstVal = rowArr.optString(0, "")
                val hasIdCol = firstVal.startsWith("BUD-", ignoreCase = true)
                val id = if (hasIdCol) firstVal.replace("BUD-", "", ignoreCase = true).toIntOrNull() ?: 0 else 0
                val dateIndex = if (hasIdCol) 1 else 0
                val sIndex = if (hasIdCol) 2 else 1
                val amtIndex = if (hasIdCol) 3 else 2
                val typeIndex = if (hasIdCol) 4 else 3

                val dateRaw = rowArr.optString(dateIndex, "")
                val sName = rowArr.optString(sIndex, "").uppercase().trim()
                val amt = rowArr.optDouble(amtIndex, rowArr.optString(amtIndex, "0").replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0)
                val bType = rowArr.optString(typeIndex, "Professional").trim()

                var timestamp = parseDateString(dateRaw)
                var notes = ""
                if (hasIdCol) {
                    if (rowArr.length() >= 7) {
                        val col5 = rowArr.optString(5, "")
                        val col5Long = col5.toLongOrNull() ?: 0L
                        if (col5Long > 1000000000000L) {
                            timestamp = col5Long
                            notes = rowArr.optString(6, "").trim()
                        } else {
                            notes = col5.trim()
                        }
                    } else if (rowArr.length() >= 6) {
                        notes = rowArr.optString(5, "").trim()
                    }
                } else {
                    notes = rowArr.optString(4, "").trim()
                }

                if (sName.isNotBlank() && !sName.equals("SENDER NAME", ignoreCase = true) && !sName.equals("ID", ignoreCase = true)) {
                    return Budget(
                        id = id,
                        senderName = sName,
                        amount = amt,
                        date = timestamp,
                        notes = notes,
                        budgetType = if (bType.isBlank()) "Professional" else bType
                    )
                }
                return null
            }

            // Universal Row Classifier: handles native, CSV export, Sheet1 logs, and custom columns
            fun parseUniversalRow(rowArr: JSONArray, fallbackSheetType: String = "") {
                if (rowArr.length() == 0) return
                val cells = (0 until rowArr.length()).map { rowArr.opt(it)?.toString()?.trim() ?: "" }
                if (cells.all { it.isBlank() }) return

                // 1. Look for embedded JSON object in any cell (e.g. legacy Sheet1 log)
                for (cell in cells) {
                    val braceIdx = cell.indexOf('{')
                    val lastBrace = cell.lastIndexOf('}')
                    if (braceIdx >= 0 && lastBrace > braceIdx) {
                        try {
                            val json = JSONObject(cell.substring(braceIdx, lastBrace + 1))
                            if (json.has("row") && json.optJSONArray("row") != null) {
                                val innerRow = json.getJSONArray("row")
                                val innerType = json.optString("type", fallbackSheetType)
                                parseUniversalRow(innerRow, innerType)
                                return
                            }
                        } catch (_: Exception) {}
                    }
                }

                // 2. Skip header rows
                val isHeader = cells.any {
                    it.equals("PRODUCT/TITLE", ignoreCase = true) ||
                    it.equals("CLIENT/LOCATION", ignoreCase = true) ||
                    it.equals("WORKER NAME", ignoreCase = true) ||
                    it.equals("SENDER NAME", ignoreCase = true) ||
                    (it.equals("Date", ignoreCase = true) && cells.any { c -> c.equals("Amount", ignoreCase = true) || c.equals("Type", ignoreCase = true) })
                }
                if (isHeader) return

                val firstVal = cells.getOrElse(0) { "" }

                // 3. Native ID prefixes
                if (firstVal.startsWith("EXP-", ignoreCase = true)) {
                    parseNativeExpenseRow(rowArr)?.let { expensesList.add(it) }
                    return
                }
                if (firstVal.startsWith("SAL-", ignoreCase = true)) {
                    parseNativeSalaryRow(rowArr)?.let { salaryList.add(it) }
                    return
                }
                if (firstVal.startsWith("SUR-", ignoreCase = true)) {
                    parseNativeSurveyRow(rowArr)?.let { surveyList.add(it) }
                    return
                }
                if (firstVal.startsWith("BUD-", ignoreCase = true)) {
                    parseNativeBudgetRow(rowArr)?.let { budgetsList.add(it) }
                    return
                }

                // 4. Check for CSV Export columns: Date, Type, Description, Category, Amount...
                val typeIdx = cells.indexOfFirst { it.equals("INCOME", ignoreCase = true) || it.equals("EXPENSE", ignoreCase = true) }
                if (typeIdx >= 0) {
                    val typeVal = cells[typeIdx].uppercase()
                    val dateIdx = if (typeIdx > 0) typeIdx - 1 else 0
                    val descIdx = typeIdx + 1
                    val catIdx = typeIdx + 2
                    val amtIdx = typeIdx + 3

                    val dateVal = parseDateString(cells.getOrElse(dateIdx) { "" })
                    val desc = cells.getOrElse(descIdx) { "" }.trim()
                    val cat = cells.getOrElse(catIdx) { "Others" }.trim()
                    val amtClean = cells.getOrElse(amtIdx) { "0" }.replace(Regex("[^0-9.]"), "")
                    val amt = amtClean.toDoubleOrNull() ?: 0.0

                    if (desc.isNotBlank()) {
                        if (typeVal == "INCOME") {
                            val notes = cells.getOrElse(typeIdx + 8) { "" }
                            budgetsList.add(
                                Budget(
                                    id = 0,
                                    senderName = desc.uppercase(),
                                    amount = amt,
                                    date = dateVal,
                                    notes = notes,
                                    budgetType = if (notes.uppercase().contains("PERSONAL")) "Personal" else "Professional"
                                )
                            )
                        } else {
                            val qty = cells.getOrElse(typeIdx + 4) { "" }.toIntOrNull()
                            val weight = cells.getOrElse(typeIdx + 5) { "" }.toDoubleOrNull()
                            val unit = cells.getOrElse(typeIdx + 6) { "" }.takeIf { it.isNotBlank() }
                            val nature = cells.getOrElse(typeIdx + 8) { "Professional" }
                            expensesList.add(
                                Expense(
                                    id = 0,
                                    budgetId = null,
                                    productName = desc.uppercase(),
                                    amount = amt,
                                    date = dateVal,
                                    category = if (cat.isBlank()) "Others" else cat,
                                    quantity = qty,
                                    weight = weight,
                                    unitType = unit,
                                    expenseType = if (nature.lowercase().contains("pers")) "Personal" else "Professional"
                                )
                            )
                        }
                        return
                    }
                }

                // 5. Context-based parsing if sheet type is known
                if (fallbackSheetType.equals("Salary", ignoreCase = true) || fallbackSheetType.equals("Salaries", ignoreCase = true)) {
                    parseNativeSalaryRow(rowArr)?.let { salaryList.add(it); return }
                }
                if (fallbackSheetType.equals("Surveyor", ignoreCase = true) || fallbackSheetType.equals("Surveys", ignoreCase = true)) {
                    parseNativeSurveyRow(rowArr)?.let { surveyList.add(it); return }
                }
                if (fallbackSheetType.equals("Budgets", ignoreCase = true)) {
                    parseNativeBudgetRow(rowArr)?.let { budgetsList.add(it); return }
                }

                // 6. Generic Flexible Tabular Discovery:
                // Scan cells to dynamically detect Date, Amount, Title, and Category
                var detectedDate: Long? = null
                var detectedAmt: Double? = null
                val textCells = mutableListOf<String>()

                for (cell in cells) {
                    if (cell.isBlank()) continue
                    if (detectedDate == null) {
                        val d = tryParseDate(cell)
                        if (d != null) {
                            detectedDate = d
                            continue
                        }
                    }
                    if (detectedAmt == null) {
                        val cleaned = cell.replace(Regex("[^0-9.]"), "")
                        val n = cleaned.toDoubleOrNull()
                        if (n != null && n > 0.0 && (cell.contains(".") || n >= 1.0 || cell.contains("₹") || cell.contains("$"))) {
                            detectedAmt = n
                            continue
                        }
                    }
                    textCells.add(cell)
                }

                if (detectedAmt != null && textCells.isNotEmpty()) {
                    val title = textCells[0].uppercase().trim()
                    val category = if (textCells.size > 1) textCells[1].trim() else "Others"
                    val timestamp = detectedDate ?: System.currentTimeMillis()

                    val isBudget = title.contains("BUDGET") || title.contains("INCOME") || title.contains("ALLOCATION") ||
                            category.contains("BUDGET") || category.contains("INCOME")

                    if (isBudget) {
                        budgetsList.add(
                            Budget(
                                id = 0,
                                senderName = title,
                                amount = detectedAmt,
                                date = timestamp,
                                notes = "Restored from Sheet",
                                budgetType = "Professional"
                            )
                        )
                    } else {
                        expensesList.add(
                            Expense(
                                id = 0,
                                budgetId = null,
                                productName = title,
                                amount = detectedAmt,
                                date = timestamp,
                                category = if (category.isBlank()) "Others" else category,
                                quantity = null,
                                weight = null,
                                unitType = null,
                                expenseType = "Professional"
                            )
                        )
                    }
                }
            }

            // Function to process an array of rows or objects
            fun processItemArray(arr: JSONArray?, fallbackSheet: String) {
                if (arr == null) return
                for (i in 0 until arr.length()) {
                    val item = arr.opt(i)
                    when (item) {
                        is JSONArray -> parseUniversalRow(item, fallbackSheet)
                        is JSONObject -> {
                            if (item.has("row") && item.optJSONArray("row") != null) {
                                parseUniversalRow(item.getJSONArray("row"), fallbackSheet)
                            } else {
                                val rowArr = JSONArray()
                                val keys = item.keys()
                                while (keys.hasNext()) {
                                    rowArr.put(item.opt(keys.next()))
                                }
                                parseUniversalRow(rowArr, fallbackSheet)
                            }
                        }
                        is String -> {
                            val trimmed = item.trim()
                            if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
                                try {
                                    val json = JSONObject(trimmed)
                                    if (json.has("row") && json.optJSONArray("row") != null) {
                                        parseUniversalRow(json.getJSONArray("row"), fallbackSheet)
                                    }
                                } catch (_: Exception) {}
                            }
                        }
                    }
                }
            }

            // Process all known tabs
            processItemArray(dataObj.optJSONArray("expenses") ?: root.optJSONArray("expenses"), "Expenses")
            processItemArray(dataObj.optJSONArray("salaryRecords") ?: dataObj.optJSONArray("salaries") ?: root.optJSONArray("salaryRecords"), "Salary")
            processItemArray(dataObj.optJSONArray("surveyRecords") ?: dataObj.optJSONArray("surveys") ?: root.optJSONArray("surveyRecords"), "Surveyor")
            processItemArray(dataObj.optJSONArray("budgets") ?: root.optJSONArray("budgets"), "Budgets")

            // Process extraRows or Sheet1 or any extra sheets
            processItemArray(dataObj.optJSONArray("extraRows") ?: root.optJSONArray("extraRows"), "Sheet1")
            processItemArray(dataObj.optJSONArray("allRows") ?: root.optJSONArray("allRows"), "Sheet1")
            processItemArray(dataObj.optJSONArray("Sheet1") ?: root.optJSONArray("Sheet1"), "Sheet1")
            processItemArray(dataObj.optJSONArray("sheet1") ?: root.optJSONArray("sheet1"), "Sheet1")

            // Check if root or dataObj has a "rawSheets" map
            val rawSheets = dataObj.optJSONObject("rawSheets") ?: root.optJSONObject("rawSheets")
            if (rawSheets != null) {
                val sheetKeys = rawSheets.keys()
                while (sheetKeys.hasNext()) {
                    val sKey = sheetKeys.next()
                    processItemArray(rawSheets.optJSONArray(sKey), sKey)
                }
            }

            setLastSyncTime(context, System.currentTimeMillis())
            Result.success(
                SheetBackupData(
                    expenses = expensesList.sortedWith(compareBy<Expense> { it.date }.thenBy { it.id }),
                    salaryRecords = salaryList.sortedWith(compareBy<SalaryRecord> { it.date }.thenBy { it.id }),
                    surveyRecords = surveyList.sortedWith(compareBy<SurveyRecord> { it.date }.thenBy { it.id }),
                    budgets = budgetsList.sortedWith(compareBy<Budget> { it.date }.thenBy { it.id })
                )
            )
        } catch (e: Exception) {
            Log.e("SheetsSync", "Failed to parse Google Sheets backup JSON", e)
            Result.failure(Exception("Failed to parse Google Sheets data: ${e.message}"))
        }
    }

    // Google Apps Script source code that user can copy & paste into Extensions > Apps Script
    val RECOMMENDED_APPS_SCRIPT_CODE = """
// =========================================================================
// TAPASH GIS FINANCE PLATFORM - GOOGLE APPS SCRIPT WEBHOOK (V2 REAL-TIME CLUTTER-FREE)
// Features: Real-time In-Place Updates, Immediate Deletions, No Duplicates,
// Auto-Formatting (Bold Navy Headers, Auto-Width, Frozen Headers), Auto-Purge Junk Tabs
// =========================================================================

function doPost(e) {
  try {
    if (!e || !e.postData || !e.postData.contents) {
      return jsonResponse({ status: "error", message: "No post data received" });
    }
    var data = JSON.parse(e.postData.contents);
    var action = (data.action || "ADD").toUpperCase();
    var ss = SpreadsheetApp.getActiveSpreadsheet();

    if (action === "FETCH_ALL") {
      cleanupAllSheets(ss);
      return getAllData(ss);
    }

    if (action === "CLEANUP" || action === "CLEAN_SHEET") {
      cleanupAllSheets(ss);
      return jsonResponse({ status: "success", message: "Sheets cleaned, deduplicated, and formatted successfully." });
    }

    // High-performance batch synchronization of all tables
    if (action === "BATCH_SYNC" || action === "BATCH_UPLOAD") {
      var budgets = data.budgets || [];
      var expenses = data.expenses || [];
      var salaries = data.salaries || [];
      var surveys = data.surveys || [];

      syncBatchToSheet(ss, "Budgets", budgets);
      syncBatchToSheet(ss, "Expenses", expenses);
      syncBatchToSheet(ss, "Salary", salaries);
      syncBatchToSheet(ss, "Surveyor", surveys);

      return jsonResponse({
        status: "success",
        action: "BATCH_SYNC",
        total: (budgets.length + expenses.length + salaries.length + surveys.length)
      });
    }

    var sheetName = data.type || "Expenses";
    var sheet = getOrCreateSheet(ss, sheetName);

    if (action === "ADD") {
      var row = data.row || [];
      if (!row || !Array.isArray(row) || row.length === 0) {
        return jsonResponse({ status: "error", message: "Row contents cannot be empty" });
      }
      var recordId = String(data.recordId || data.id || (row.length > 0 ? row[0] : "")).trim();
      // If record already exists in sheet, update in place instead of creating duplicate clutter!
      if (recordId) {
        var existing = findRowIndicesById(sheet, recordId);
        if (existing.length > 0) {
          updateRowInPlace(sheet, recordId, row);
          autoFormatSheet(sheet, sheetName);
          return jsonResponse({ status: "success", action: "ADD_UPDATED", recordId: recordId, id: recordId });
        }
      }
      sheet.appendRow(row);
      formatLastRow(sheet, sheetName);
      return jsonResponse({ status: "success", action: "ADD", recordId: recordId, id: recordId });
    }

    if (action === "UPDATE") {
      var recordId = String(data.recordId || data.id || "").trim();
      var newRow = data.row || [];
      if (!newRow || !Array.isArray(newRow) || newRow.length === 0) {
        return jsonResponse({ status: "error", message: "Row contents cannot be empty" });
      }
      updateRowInPlace(sheet, recordId, newRow);
      autoFormatSheet(sheet, sheetName);
      return jsonResponse({ status: "success", action: "UPDATE", recordId: recordId, id: recordId });
    }

    if (action === "DELETE") {
      var recordId = String(data.recordId || data.id || "").trim();
      var deletedCount = deleteRowsById(sheet, recordId);
      return jsonResponse({ status: "success", action: "DELETE", recordId: recordId, id: recordId, deleted: deletedCount });
    }

    return jsonResponse({ status: "error", message: "Unknown action: " + action });
  } catch (err) {
    return jsonResponse({ status: "error", message: err.toString() });
  }
}

function syncBatchToSheet(ss, sheetName, rows) {
  if (!rows || rows.length === 0) return;
  var sheet = getOrCreateSheet(ss, sheetName);
  for (var i = 0; i < rows.length; i++) {
    var row = rows[i];
    if (!row || !Array.isArray(row) || row.length === 0) continue;
    var recordId = String(row[0] || "").trim();
    if (recordId) {
      updateRowInPlace(sheet, recordId, row);
    } else {
      sheet.appendRow(row);
    }
  }
  autoFormatSheet(sheet, sheetName);
}

function doGet(e) {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  cleanupAllSheets(ss);
  return getAllData(ss);
}

// Find all 1-indexed row numbers that match recordId (case-insensitive & prefix-flexible)
function findRowIndicesById(sheet, recordId) {
  var idToMatch = String(recordId || "").trim().toUpperCase();
  if (!idToMatch) return [];
  var cleanNum = idToMatch.replace(/^[A-Z]+-/, "");
  var data = sheet.getDataRange().getValues();
  var matches = [];
  for (var i = 1; i < data.length; i++) {
    var cellVal = String(data[i][0] || "").trim().toUpperCase();
    var cellNum = cellVal.replace(/^[A-Z]+-/, "");
    if (cellVal === idToMatch || (cleanNum !== "" && cellNum === cleanNum && cellVal.substring(0, 3) === idToMatch.substring(0, 3))) {
      matches.push(i + 1);
    }
  }
  return matches;
}

// Replaces the first matching row and DELETES any duplicate rows with that ID
function updateRowInPlace(sheet, recordId, newRow) {
  if (!newRow || !Array.isArray(newRow) || newRow.length === 0) return;
  if (!recordId) {
    sheet.appendRow(newRow);
    return;
  }
  var matches = findRowIndicesById(sheet, recordId);
  if (matches.length > 0) {
    var targetRow = matches[0];
    sheet.getRange(targetRow, 1, 1, newRow.length).setValues([newRow]);
    // Delete any trailing duplicate rows for this ID from bottom to top
    for (var d = matches.length - 1; d >= 1; d--) {
      sheet.deleteRow(matches[d]);
    }
  } else {
    sheet.appendRow(newRow);
  }
}

// Deletes ALL rows matching the record ID
function deleteRowsById(sheet, recordId) {
  if (!recordId) return 0;
  var matches = findRowIndicesById(sheet, recordId);
  // Delete from bottom to top so indices don't shift
  for (var i = matches.length - 1; i >= 0; i--) {
    sheet.deleteRow(matches[i]);
  }
  return matches.length;
}

// Comprehensive cleanup and formatting of all sheets
function cleanupAllSheets(ss) {
  try {
    // Delete or clear any junk log sheets named "General" or empty "Sheet1"
    var sheets = ss.getSheets();
    for (var s = 0; s < sheets.length; s++) {
      var sh = sheets[s];
      var name = sh.getName();
      if (name === "General" || (name === "Sheet1" && sheets.length > 1)) {
        var values = sh.getDataRange().getValues();
        var hasLegitData = false;
        for (var r = 0; r < values.length; r++) {
          var firstCell = String(values[r][0] || "").trim();
          if (firstCell.startsWith("EXP-") || firstCell.startsWith("SAL-") || firstCell.startsWith("SUR-") || firstCell.startsWith("BUD-")) {
            hasLegitData = true;
            break;
          }
        }
        if (!hasLegitData) {
          try {
            ss.deleteSheet(sh);
          } catch (delErr) {
            sh.clear();
          }
        }
      }
    }

    var standardSheets = ["Expenses", "Salary", "Surveyor", "Budgets"];
    for (var i = 0; i < standardSheets.length; i++) {
      var shName = standardSheets[i];
      var currentSh = ss.getSheetByName(shName);
      if (currentSh) {
        deduplicateSheet(currentSh);
        autoFormatSheet(currentSh, shName);
      }
    }
  } catch (e) {
    // Continue gracefully
  }
}

// Deduplicates any duplicate rows by Column A (ID)
function deduplicateSheet(sheet) {
  var data = sheet.getDataRange().getValues();
  if (data.length <= 2) return;
  var seenIds = {};
  var rowsToDelete = [];
  for (var i = 1; i < data.length; i++) {
    var id = String(data[i][0] || "").trim().toUpperCase();
    if (id) {
      if (seenIds[id]) {
        rowsToDelete.push(i + 1);
      } else {
        seenIds[id] = true;
      }
    }
  }
  for (var k = rowsToDelete.length - 1; k >= 0; k--) {
    sheet.deleteRow(rowsToDelete[k]);
  }
}

// Beautiful Material Header & Column formatting
function autoFormatSheet(sheet, sheetName) {
  try {
    var lastRow = sheet.getLastRow();
    var lastCol = sheet.getLastColumn();
    if (lastRow < 1 || lastCol < 1) return;

    // Freeze header
    sheet.setFrozenRows(1);

    // Format header row: Modern Dark Navy (#1E293B), White text, Bold, Centered
    var headerRange = sheet.getRange(1, 1, 1, lastCol);
    headerRange.setBackground("#1E293B");
    headerRange.setFontColor("#FFFFFF");
    headerRange.setFontWeight("bold");
    headerRange.setFontSize(10);
    headerRange.setHorizontalAlignment("center");
    sheet.setRowHeight(1, 32);

    // Auto-fit column widths
    for (var c = 1; c <= lastCol; c++) {
      sheet.autoResizeColumn(c);
    }
  } catch (e) {}
}

function formatLastRow(sheet, sheetName) {
  try {
    var r = sheet.getLastRow();
    if (r > 1) {
      sheet.setRowHeight(r, 26);
    }
  } catch (e) {}
}

function getAllData(ss) {
  cleanupAllSheets(ss);

  var expRows = getSheetRows(ss, "Expenses");
  var salRows = getSheetRows(ss, "Salary");
  var surRows = getSheetRows(ss, "Surveyor");
  var budRows = getSheetRows(ss, "Budgets");

  // Read any other sheets
  var allSheets = ss.getSheets();
  var extraRows = [];
  var rawSheets = {};

  for (var i = 0; i < allSheets.length; i++) {
    var s = allSheets[i];
    var sName = s.getName();
    var rows = getSheetRows(ss, sName);
    rawSheets[sName] = rows;
    if (sName !== "Expenses" && sName !== "Salary" && sName !== "Surveyor" && sName !== "Budgets") {
      for (var j = 0; j < rows.length; j++) {
        extraRows.push(rows[j]);
      }
    }
  }

  var result = {
    status: "success",
    expenses: expRows,
    salaryRecords: salRows,
    surveyRecords: surRows,
    budgets: budRows,
    extraRows: extraRows,
    rawSheets: rawSheets,
    data: {
      expenses: expRows,
      salaryRecords: salRows,
      salaries: salRows,
      surveyRecords: surRows,
      surveys: surRows,
      budgets: budRows,
      extraRows: extraRows,
      rawSheets: rawSheets
    }
  };
  return jsonResponse(result);
}

function getSheetRows(ss, sheetName) {
  var sheet = ss.getSheetByName(sheetName);
  if (!sheet) return [];
  var range = sheet.getDataRange();
  var displayData = range.getDisplayValues();
  var rawData = range.getValues();
  if (displayData.length <= 1) return [];
  var rows = [];
  for (var i = 1; i < displayData.length; i++) {
    var r = displayData[i];
    var hasContent = r.some(function(cell) { return cell !== "" && cell !== null && cell !== undefined; });
    if (hasContent) {
      // Keep exact display text for the date column (index 1) so DD/MM/YY is preserved without timezone shifts
      // If raw amount is numeric, use numeric value for proper arithmetic
      var processedRow = [];
      for (var c = 0; c < r.length; c++) {
        if (c === 1) {
          // Date column: ensure display string is passed
          processedRow.push(r[c]);
        } else {
          processedRow.push(rawData[i][c] !== undefined && rawData[i][c] !== "" ? rawData[i][c] : r[c]);
        }
      }
      rows.push(processedRow);
    }
  }
  return rows;
}

function getOrCreateSheet(ss, name) {
  var sheet = ss.getSheetByName(name);
  if (!sheet) {
    sheet = ss.insertSheet(name);
    if (name === "Expenses") {
      sheet.appendRow(["ID", "Date & Time", "Product/Title", "Category", "Amount (₹)", "Nature", "Quantity", "Weight", "Unit", "Notes"]);
    } else if (name === "Salary") {
      sheet.appendRow(["ID", "Date & Time", "Worker Name", "Role", "Amount (₹)", "Paid By", "Payment Mode", "Notes"]);
    } else if (name === "Surveyor") {
      sheet.appendRow(["ID", "Date & Time", "Client / Location", "Pole Count", "Rate/Pole (₹)", "Amount Received (₹)", "Status", "Remarks"]);
    } else if (name === "Budgets") {
      sheet.appendRow(["ID", "Date & Time", "Sender Name", "Amount (₹)", "Budget Type", "Notes"]);
    }
    autoFormatSheet(sheet, name);
  }
  return sheet;
}

function jsonResponse(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}
""".trimIndent()
}
