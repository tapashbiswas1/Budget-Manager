package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.SalaryBudget
import com.example.data.SalaryRecord
import com.example.ui.FinanceUiState
import com.example.ui.FinanceViewModel
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldLight
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AmberBorderDark
import com.example.ui.theme.AmberSurfaceDark
import com.example.ui.theme.EmeraldBorderDark
import com.example.ui.theme.EmeraldSurfaceDark
import com.example.ui.theme.HeroEmeraldEnd
import com.example.ui.theme.HeroEmeraldMid
import com.example.ui.theme.HeroEmeraldStart
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceInner
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.utils.GoogleSheetsSyncManager
import com.example.utils.ReportGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// Money & Date Formatting Helpers (delegates to shared ThreadLocal / LruCache helpers)
private fun formatMoneySalary(amount: Double): String = formatMoney(amount)

private fun formatDateSalary(timestamp: Long): String = formatDate(timestamp)

private fun shareSalaryReportFile(context: Context, file: File, mimeType: String, subject: String) {
    try {
        val uri = FileProvider.getUriForFile(
            context,
            "com.aistudio.budgettracker.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, "Here is the farm salary and worker wages statement.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Farm Salary Report"))
    } catch (e: Exception) {
        Toast.makeText(context, "Sharing failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SalaryView(
    uiState: FinanceUiState,
    viewModel: FinanceViewModel,
    listState: LazyListState = rememberLazyListState(),
    onAddPayment: () -> Unit,
    onAddBudget: () -> Unit,
    onEditPayment: (SalaryRecord) -> Unit,
    onEditBudget: (SalaryBudget) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showImportDialog by remember { mutableStateOf(false) }

    // 0: Worker Salaries, 1: Salary Budgets
    var selectedModeTab by remember { mutableIntStateOf(0) }

    // Payer Filter Tab ("All", "Paid by Me", or specific payer)
    var selectedPayerTab by remember { mutableStateOf("All") }
    var workerSearchQuery by remember { mutableStateOf("") }
    var debouncedWorkerSearchQuery by remember { mutableStateOf("") }

    LaunchedEffect(workerSearchQuery) {
        if (workerSearchQuery.isNotBlank()) delay(120L)
        debouncedWorkerSearchQuery = workerSearchQuery
    }

    // Activity launcher for CSV picking
    val salaryCsvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val text = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { inputStream ->
                            inputStream.bufferedReader().use { it.readText() }
                        }
                    }
                    if (text != null) {
                        viewModel.importSalaryCsv(text, context = context) { success, error ->
                            val syncMsg = if (GoogleSheetsSyncManager.isAutoSyncEnabled(context)) " & synced to Google Sheet" else ""
                            Toast.makeText(
                                context,
                                "Import Complete! Loaded $success salary entries$syncMsg. Errors: $error",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "Failed to read file: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Compute distinct payers and their counts in a single O(N) pass
    val payerTabsAndCounts = remember(uiState.salaryRecords) {
        var meCount = 0
        val otherCounts = HashMap<String, Int>()
        val canonicalOtherName = HashMap<String, String>()
        for (record in uiState.salaryRecords) {
            val payer = record.paidBy.trim()
            if (payer.isBlank()) continue
            val isMe = payer.contains("Me", ignoreCase = true) ||
                payer.contains("Tapash", ignoreCase = true) ||
                payer.contains("Owner", ignoreCase = true)
            if (isMe) {
                meCount++
            } else {
                val key = payer.lowercase()
                val canonical = canonicalOtherName.getOrPut(key) { payer }
                otherCounts[canonical] = (otherCounts[canonical] ?: 0) + 1
            }
        }
        val tabs = ArrayList<String>(2 + otherCounts.size)
        tabs.add("All")
        tabs.add("Paid by Me")
        tabs.addAll(otherCounts.keys.sorted())
        val counts = HashMap<String, Int>(2 + otherCounts.size)
        counts["All"] = uiState.salaryRecords.size
        counts["Paid by Me"] = meCount
        counts.putAll(otherCounts)
        tabs to counts
    }
    val payerTabs = payerTabsAndCounts.first
    val payerCounts = payerTabsAndCounts.second
    val heroEmeraldBrush = remember {
        Brush.linearGradient(colors = listOf(HeroEmeraldStart, HeroEmeraldMid, HeroEmeraldEnd))
    }

    // Filter salary records & compute subtotal off the main thread
    val filteredSalaryResult by produceState(
        initialValue = uiState.salaryRecords to uiState.totalSalaryPaid,
        uiState.salaryRecords,
        selectedPayerTab,
        debouncedWorkerSearchQuery
    ) {
        value = withContext(Dispatchers.Default) {
            val query = debouncedWorkerSearchQuery
            val filtered = uiState.salaryRecords.filter { record ->
                val matchesPayer = when (selectedPayerTab) {
                    "All" -> true
                    "Paid by Me" -> {
                        val p = record.paidBy.trim()
                        p.contains("Me", ignoreCase = true) ||
                            p.contains("Tapash", ignoreCase = true) ||
                            p.contains("Owner", ignoreCase = true)
                    }
                    else -> record.paidBy.equals(selectedPayerTab, ignoreCase = true)
                }
                val matchesQuery = query.isBlank() ||
                    record.workerName.contains(query, ignoreCase = true) ||
                    record.roleOrWork.contains(query, ignoreCase = true) ||
                    record.paymentMode.contains(query, ignoreCase = true) ||
                    record.notes.contains(query, ignoreCase = true) ||
                    record.paidBy.contains(query, ignoreCase = true)
                matchesPayer && matchesQuery
            }.sortedByDescending { it.date }
            val subtotal = filtered.sumOf { it.amount }
            filtered to subtotal
        }
    }
    val filteredSalaryRecords = filteredSalaryResult.first
    val payerTotalPaid = filteredSalaryResult.second

    val distinctWorkersCount = remember(uiState.salaryRecords) {
        uiState.salaryRecords.map { it.workerName.trim().lowercase() }.filter { it.isNotBlank() }.distinct().size
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header with Brand Badge & Tractor Icon
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ObsidianBrandBadge(
                    text = "by Tapash Biswas | Farm Labor Management",
                    accentColor = AccentEmeraldLight,
                    containerColor = EmeraldSurfaceDark,
                    borderColor = EmeraldBorderDark
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Farm Salary Ledger",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 31.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Worker wages, salary budgets & payer settlements",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EmeraldSurfaceDark,
                        border = BorderStroke(1.dp, EmeraldBorderDark),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Agriculture,
                                contentDescription = "Farm Salary",
                                tint = AccentEmeraldLight,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }

        // Hero Salary Budget Gradient Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("salary_overview_card"),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(brush = heroEmeraldBrush)
                ) {
                    HeroWaveDecorations(modifier = Modifier.matchParentSize())

                    Column(modifier = Modifier.padding(22.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TOTAL SALARY BUDGET",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    letterSpacing = 1.sp,
                                    fontSize = 12.sp
                                ),
                                color = Color.White.copy(alpha = 0.88f)
                            )

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Groups,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "$distinctWorkersCount Workers",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = formatMoneySalary(uiState.totalSalaryBudget),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        val progress = if (uiState.totalSalaryBudget > 0.0) {
                            (uiState.totalSalaryPaid / uiState.totalSalaryBudget).toFloat().coerceIn(0f, 1f)
                        } else 0f

                        ObsidianProgressBar(
                            progress = progress,
                            color = if (uiState.salaryBudgetRemaining >= 0.0) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                            trackColor = Color.White.copy(alpha = 0.28f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Frosted Dark Glass Inner Stats Box
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.Black.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Total Salaries Paid",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = formatMoneySalary(uiState.totalSalaryPaid),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = MonoFontFamily,
                                            fontSize = 20.sp
                                        ),
                                        color = Color.White
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Remaining Balance",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = formatMoneySalary(uiState.salaryBudgetRemaining),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = MonoFontFamily,
                                            fontSize = 20.sp
                                        ),
                                        color = if (uiState.salaryBudgetRemaining >= 0.0) Color.White else Color(0xFFFCA5A5)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Action Buttons Row: Pay Worker & Allocate Budget
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onAddPayment,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentEmerald,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(vertical = 15.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("btn_pay_worker")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Pay Worker",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                        color = Color.White
                    )
                }

                Surface(
                    onClick = onAddBudget,
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, EmeraldBorderDark),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("btn_allocate_salary_budget")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                            tint = AccentEmeraldLight
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Allocate Budget",
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                            color = AccentEmeraldLight
                        )
                    }
                }
            }
        }

        // Salary Data & Ledger Reports Card
        item {
            ObsidianCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TableChart,
                            contentDescription = null,
                            tint = AccentEmeraldLight,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Salary Data & Ledger Reports",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.5.sp),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurfaceElevated,
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        Text(
                            text = "${uiState.salaryRecords.size} records",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { showImportDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianSurfaceInner,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("btn_import_salary_csv")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FileUpload,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                                tint = AccentEmeraldLight
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Import",
                                style = MaterialTheme.typography.labelLarge,
                                color = AccentEmeraldLight
                            )
                        }
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                try {
                                    val file = withContext(Dispatchers.IO) {
                                        ReportGenerator.generateSalaryCsvReport(
                                            context,
                                            uiState.salaryRecords,
                                            uiState.salaryBudgets
                                        )
                                    }
                                    shareSalaryReportFile(context, file, "text/csv", "Farm Salary CSV Export")
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Failed to export CSV: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentEmerald,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("btn_export_salary_csv"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CSV", style = MaterialTheme.typography.labelLarge)
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                try {
                                    val file = withContext(Dispatchers.IO) {
                                        ReportGenerator.generateSalaryPdfReport(
                                            context,
                                            uiState.salaryRecords,
                                            uiState.salaryBudgets
                                        )
                                    }
                                    shareSalaryReportFile(context, file, "application/pdf", "Farm Salary PDF Report")
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Failed to export PDF: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentEmerald,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("btn_export_salary_pdf"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Section Tabs: "Worker Salaries" vs "Salary Budgets"
        item {
            ObsidianSegmentedToggle(
                options = listOf(
                    "Worker Salaries (${uiState.salaryRecords.size})" to null,
                    "Salary Budgets (${uiState.salaryBudgets.size})" to null
                ),
                selectedIndex = selectedModeTab,
                onSelect = { selectedModeTab = it },
                activeColor = AccentEmerald,
                tagPrefix = "salary_mode_tab"
            )
        }

        // MODE 0: Worker Salaries List with Payer Tabs
        if (selectedModeTab == 0) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = AccentEmeraldLight,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Payer Filter",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                        }

                        Text(
                            text = "${filteredSalaryRecords.size} found",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }

                    // Sleek Horizontal Payer Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        payerTabs.forEach { tabName ->
                            val isSelected = selectedPayerTab == tabName
                            val count = payerCounts[tabName] ?: 0

                            Surface(
                                onClick = { selectedPayerTab = tabName },
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) AccentEmerald else ObsidianSurfaceInner,
                                border = if (isSelected) null else BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier
                                    .height(38.dp)
                                    .testTag("payer_tab_${tabName.replace(" ", "_")}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$tabName ($count)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) Color.White else TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Search by worker name or role
                    OutlinedTextField(
                        value = workerSearchQuery,
                        onValueChange = { workerSearchQuery = it },
                        placeholder = { Text("Search worker, role, mode, or notes...", color = TextMuted) },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = "Search", tint = AccentEmeraldLight, modifier = Modifier.size(20.dp))
                        },
                        trailingIcon = {
                            if (workerSearchQuery.isNotBlank()) {
                                IconButton(onClick = { workerSearchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_search_worker"),
                        colors = obsidianTextFieldColors(AccentEmeraldLight)
                    )

                    // Active Payer Subtotal Strip (computed off main thread with filteredSalaryRecords)

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EmeraldSurfaceDark,
                        border = BorderStroke(1.dp, EmeraldBorderDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Filtered Total ($selectedPayerTab)",
                                style = MaterialTheme.typography.labelLarge,
                                color = AccentEmeraldLight
                            )
                            Text(
                                text = formatMoneySalary(payerTotalPaid),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            if (filteredSalaryRecords.isEmpty()) {
                item {
                    ObsidianCard(
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(28.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = EmeraldSurfaceDark,
                                border = BorderStroke(1.dp, EmeraldBorderDark),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Payments,
                                        contentDescription = null,
                                        tint = AccentEmeraldLight,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Text(
                                text = "No Salary Payments Found",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (workerSearchQuery.isNotBlank() || selectedPayerTab != "All") {
                                    "No salary disbursements match '$selectedPayerTab' filter."
                                } else {
                                    "Record salary payments made to farm workers."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onAddPayment,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pay Worker")
                            }
                        }
                    }
                }
            } else {
                items(
                    items = filteredSalaryRecords,
                    key = { it.id },
                    contentType = { "salary_record" }
                ) { record ->
                    SalaryRecordCard(
                        record = record,
                        onEdit = { onEditPayment(record) },
                        onDelete = { viewModel.deleteSalaryRecord(record, context = context) }
                    )
                }
            }
        } else {
            // MODE 1: Salary Budgets List
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Salary Budgets & Funds",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "${uiState.salaryBudgets.size} pools",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }

            if (uiState.salaryBudgets.isEmpty()) {
                item {
                    ObsidianCard(
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(28.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = EmeraldSurfaceDark,
                                border = BorderStroke(1.dp, EmeraldBorderDark),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = AccentEmeraldLight,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Text(
                                text = "No Salary Budgets Set",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Allocate funds specifically for farm worker wages and labor costs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onAddBudget,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Allocate Salary Budget")
                            }
                        }
                    }
                }
            } else {
                items(
                    items = uiState.salaryBudgets,
                    key = { it.id },
                    contentType = { "salary_budget" }
                ) { budget ->
                    SalaryBudgetCard(
                        budget = budget,
                        onEdit = { onEditBudget(budget) },
                        onDelete = { viewModel.deleteSalaryBudget(budget) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(110.dp)) }
    }

    if (showImportDialog) {
        SalaryImportDialog(
            onDismiss = { showImportDialog = false },
            onOpenFilePicker = { salaryCsvPickerLauncher.launch("*/*") },
            onImportText = { text ->
                viewModel.importSalaryCsv(text, context = context) { success, error ->
                    val syncMsg = if (com.example.utils.GoogleSheetsSyncManager.isAutoSyncEnabled(context)) " & synced to Google Sheet" else ""
                    Toast.makeText(
                        context,
                        "Import Complete! Loaded $success salary entries$syncMsg. Errors: $error",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }
}

@Composable
fun SalaryRecordCard(
    record: SalaryRecord,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val isPaidByMe = remember(record.paidBy) {
        val p = record.paidBy.trim()
        p.contains("Me", ignoreCase = true) ||
        p.contains("Tapash", ignoreCase = true) ||
        p.contains("Owner", ignoreCase = true)
    }

    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("salary_record_${record.id}"),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldSurfaceDark,
                    border = BorderStroke(1.dp, EmeraldBorderDark),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = AccentEmeraldLight,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = record.workerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatDateSalary(record.date),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("btn_edit_salary_${record.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("btn_delete_salary_${record.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete",
                        tint = AccentRose,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Work / Task",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = record.roleOrWork.ifBlank { "Farm Labor" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Salary Paid",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = formatMoneySalary(record.amount),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = MonoFontFamily,
                        fontSize = 19.sp
                    ),
                    color = AccentEmeraldLight
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isPaidByMe) EmeraldSurfaceDark else AmberSurfaceDark,
                border = BorderStroke(1.dp, if (isPaidByMe) EmeraldBorderDark else AmberBorderDark)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Badge,
                        contentDescription = null,
                        tint = if (isPaidByMe) AccentEmeraldLight else AccentAmber,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (isPaidByMe) "Paid by Me (Tapash)" else "Paid by: ${record.paidBy}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPaidByMe) AccentEmeraldLight else AccentAmber
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = ObsidianSurfaceInner,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Text(
                    text = record.paymentMode,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (record.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = ObsidianSurfaceInner,
                border = BorderStroke(1.dp, ObsidianBorder),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notes,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = record.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = ObsidianSurfaceElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Delete Salary Payment?") },
            text = { Text("Are you sure you want to delete the payment of ${formatMoneySalary(record.amount)} to ${record.workerName}?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete()
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRose)
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteConfirm = false },
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Text("Cancel", color = TextPrimary)
                }
            }
        )
    }
}

@Composable
fun SalaryBudgetCard(
    budget: SalaryBudget,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("salary_budget_${budget.id}"),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldSurfaceDark,
                    border = BorderStroke(1.dp, EmeraldBorderDark),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = AccentEmeraldLight,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = budget.sourceName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Allocated on " + formatDateSalary(budget.date),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("btn_edit_salary_budget_${budget.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("btn_delete_salary_budget_${budget.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete",
                        tint = AccentRose,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Budget Allocation",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Text(
                text = formatMoneySalary(budget.amount),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = 19.sp
                ),
                color = AccentEmeraldLight
            )
        }

        if (budget.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = ObsidianSurfaceInner,
                border = BorderStroke(1.dp, ObsidianBorder),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notes,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = budget.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = ObsidianSurfaceElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Delete Salary Budget?") },
            text = { Text("Are you sure you want to delete this budget pool of ${formatMoneySalary(budget.amount)}?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete()
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRose)
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteConfirm = false },
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Text("Cancel", color = TextPrimary)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddSalaryRecordDialog(
    recordToEdit: SalaryRecord? = null,
    budgets: List<SalaryBudget> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (workerName: String, amount: Double, paidBy: String, role: String, mode: String, date: Long, budgetId: Int?, notes: String) -> Unit
) {
    val isEdit = recordToEdit != null

    var workerName by remember { mutableStateOf(recordToEdit?.workerName ?: "") }
    var amountStr by remember { mutableStateOf(recordToEdit?.amount?.toString() ?: "") }

    var isPaidByMe by remember {
        mutableStateOf(
            if (recordToEdit == null) true
            else {
                val p = recordToEdit.paidBy.trim()
                p.contains("Me", ignoreCase = true) || p.contains("Tapash", ignoreCase = true) || p.contains("Owner", ignoreCase = true)
            }
        )
    }
    var customPayerName by remember {
        mutableStateOf(
            if (recordToEdit != null && !isPaidByMe) recordToEdit.paidBy else ""
        )
    }

    var roleOrWork by remember { mutableStateOf(recordToEdit?.roleOrWork ?: "Field Labor") }
    var paymentMode by remember { mutableStateOf(recordToEdit?.paymentMode ?: "Cash") }
    var notes by remember { mutableStateOf(recordToEdit?.notes ?: "") }
    var selectedBudgetId by remember { mutableStateOf(recordToEdit?.salaryBudgetId) }

    var dateMillis by remember { mutableLongStateOf(recordToEdit?.date ?: System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val rolesList = remember { listOf("Field Labor", "Harvesting", "Tractor Driver", "Seeding", "Irrigation", "Weeding", "Farm Hand") }
    val paymentModes = remember { listOf("Cash", "UPI / GPay", "Bank Transfer", "Cheque") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceElevated,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (isEdit) "Edit Salary Payment" else "Record Salary Payment",
                style = MaterialTheme.typography.titleLarge,
                color = AccentEmeraldLight
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = workerName,
                    onValueChange = { workerName = it },
                    label = { Text("Worker Name *") },
                    placeholder = { Text("e.g. Raju Mandal") },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = AccentEmeraldLight) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(AccentEmeraldLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_worker_name")
                )

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Amount (₹) *") },
                    placeholder = { Text("e.g. 3500") },
                    leadingIcon = { Icon(Icons.Filled.Paid, contentDescription = null, tint = AccentEmeraldLight) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(AccentEmeraldLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_salary_amount")
                )

                Text(
                    text = "Who Paid this Salary? *",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = isPaidByMe,
                        onClick = { isPaidByMe = true },
                        label = { Text("Me (Tapash)", fontSize = 12.sp) },
                        leadingIcon = if (isPaidByMe) {
                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ObsidianSurfaceInner,
                            labelColor = TextSecondary,
                            selectedContainerColor = EmeraldSurfaceDark,
                            selectedLabelColor = AccentEmeraldLight,
                            selectedLeadingIconColor = AccentEmeraldLight
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isPaidByMe,
                            borderColor = ObsidianBorder,
                            selectedBorderColor = EmeraldBorderDark
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chip_paid_by_me")
                    )

                    FilterChip(
                        selected = !isPaidByMe,
                        onClick = { isPaidByMe = false },
                        label = { Text("Someone Else", fontSize = 12.sp) },
                        leadingIcon = if (!isPaidByMe) {
                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ObsidianSurfaceInner,
                            labelColor = TextSecondary,
                            selectedContainerColor = AmberSurfaceDark,
                            selectedLabelColor = AccentAmber,
                            selectedLeadingIconColor = AccentAmber
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = !isPaidByMe,
                            borderColor = ObsidianBorder,
                            selectedBorderColor = AmberBorderDark
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chip_paid_by_other")
                    )
                }

                if (!isPaidByMe) {
                    OutlinedTextField(
                        value = customPayerName,
                        onValueChange = { customPayerName = it },
                        label = { Text("Payer Name *") },
                        placeholder = { Text("e.g. Manager Sujit, Supervisor...") },
                        leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null, tint = AccentAmber) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = obsidianTextFieldColors(AccentAmber),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_custom_payer_name")
                    )
                }

                Text(
                    text = "Role / Farm Task",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )

                OutlinedTextField(
                    value = roleOrWork,
                    onValueChange = { roleOrWork = it },
                    label = { Text("Task Description") },
                    leadingIcon = { Icon(Icons.Filled.Agriculture, contentDescription = null, tint = AccentEmeraldLight) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(AccentEmeraldLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_role_work")
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rolesList.forEach { role ->
                        val selected = roleOrWork == role
                        FilterChip(
                            selected = selected,
                            onClick = { roleOrWork = role },
                            label = { Text(role, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ObsidianSurfaceInner,
                                labelColor = TextSecondary,
                                selectedContainerColor = EmeraldSurfaceDark,
                                selectedLabelColor = AccentEmeraldLight
                            )
                        )
                    }
                }

                Text(
                    text = "Payment Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    paymentModes.forEach { mode ->
                        val selected = paymentMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { paymentMode = mode },
                            label = { Text(mode, fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ObsidianSurfaceInner,
                                labelColor = TextSecondary,
                                selectedContainerColor = EmeraldSurfaceDark,
                                selectedLabelColor = AccentEmeraldLight
                            )
                        )
                    }
                }

                if (budgets.isNotEmpty()) {
                    Text(
                        text = "Deduct From Salary Budget (Optional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )

                    var budgetDropdownExpanded by remember { mutableStateOf(false) }
                    val currentBudget = budgets.find { it.id == selectedBudgetId }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { budgetDropdownExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ObsidianBorder)
                        ) {
                            Text(
                                text = currentBudget?.let { "${it.sourceName} (${formatMoneySalary(it.amount)})" } ?: "Select Budget Pool (Optional)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = TextPrimary
                            )
                        }

                        DropdownMenu(
                            expanded = budgetDropdownExpanded,
                            onDismissRequest = { budgetDropdownExpanded = false },
                            containerColor = ObsidianSurfaceElevated
                        ) {
                            DropdownMenuItem(
                                text = { Text("None (General Fund)", color = TextPrimary) },
                                onClick = {
                                    selectedBudgetId = null
                                    budgetDropdownExpanded = false
                                }
                            )
                            budgets.forEach { b ->
                                DropdownMenuItem(
                                    text = { Text("${b.sourceName} - ${formatMoneySalary(b.amount)}", color = TextPrimary) },
                                    onClick = {
                                        selectedBudgetId = b.id
                                        budgetDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldBorderDark),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = EmeraldSurfaceDark,
                        contentColor = AccentEmeraldLight
                    )
                ) {
                    Icon(imageVector = Icons.Filled.EditCalendar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Date: " + formatDateSalary(dateMillis))
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Remarks") },
                    placeholder = { Text("e.g. Field #3 paddy harvesting, daily wages") },
                    leadingIcon = { Icon(Icons.Filled.Notes, contentDescription = null, tint = TextSecondary) },
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(AccentEmeraldLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_salary_notes")
                )
            }
        },
        confirmButton = {
            val amount = amountStr.toDoubleOrNull() ?: 0.0
            val resolvedPayer = if (isPaidByMe) "Tapash (Owner)" else customPayerName.trim()
            val isValid = workerName.isNotBlank() && amount > 0.0 && resolvedPayer.isNotBlank()

            Button(
                onClick = {
                    if (isValid) {
                        onSave(
                            workerName.trim(),
                            amount,
                            resolvedPayer,
                            roleOrWork.trim().ifBlank { "Farm Labor" },
                            paymentMode,
                            dateMillis,
                            selectedBudgetId,
                            notes.trim()
                        )
                    }
                },
                enabled = isValid,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald, contentColor = Color.White),
                modifier = Modifier.testTag("btn_save_salary_record")
            ) {
                Text(if (isEdit) "Save Changes" else "Record Payment")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Text("Cancel", color = TextPrimary)
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(
                    onClick = {
                        val selectedUtc = datePickerState.selectedDateMillis
                        dateMillis = if (selectedUtc != null) {
                            GoogleSheetsSyncManager.utcMidnightToLocalMidday(selectedUtc)
                        } else {
                            GoogleSheetsSyncManager.toLocalMidday(System.currentTimeMillis())
                        }
                        showDatePicker = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald)
                ) {
                    Text("Done")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddSalaryBudgetDialog(
    budgetToEdit: SalaryBudget? = null,
    onDismiss: () -> Unit,
    onSave: (sourceName: String, amount: Double, date: Long, notes: String) -> Unit
) {
    val isEdit = budgetToEdit != null

    var sourceName by remember { mutableStateOf(budgetToEdit?.sourceName ?: "") }
    var amountStr by remember { mutableStateOf(budgetToEdit?.amount?.toString() ?: "") }
    var notes by remember { mutableStateOf(budgetToEdit?.notes ?: "") }

    var dateMillis by remember { mutableLongStateOf(budgetToEdit?.date ?: System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val quickSources = remember { listOf("Farm Owner Fund", "Labor Fund", "Harvesting Season Budget", "Monsoon Sowing Fund") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceElevated,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (isEdit) "Edit Salary Budget" else "Allocate Salary Budget",
                style = MaterialTheme.typography.titleLarge,
                color = AccentEmeraldLight
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = sourceName,
                    onValueChange = { sourceName = it },
                    label = { Text("Budget / Fund Name *") },
                    placeholder = { Text("e.g. August Farm Labor Fund") },
                    leadingIcon = { Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = AccentEmeraldLight) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(AccentEmeraldLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_salary_budget_name")
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickSources.forEach { src ->
                        FilterChip(
                            selected = sourceName == src,
                            onClick = { sourceName = src },
                            label = { Text(src, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ObsidianSurfaceInner,
                                labelColor = TextSecondary,
                                selectedContainerColor = EmeraldSurfaceDark,
                                selectedLabelColor = AccentEmeraldLight
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Allocated Amount (₹) *") },
                    placeholder = { Text("e.g. 50000") },
                    leadingIcon = { Icon(Icons.Filled.Paid, contentDescription = null, tint = AccentEmeraldLight) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(AccentEmeraldLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_salary_budget_amount")
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldBorderDark),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = EmeraldSurfaceDark,
                        contentColor = AccentEmeraldLight
                    )
                ) {
                    Icon(imageVector = Icons.Filled.EditCalendar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Allocation Date: " + formatDateSalary(dateMillis))
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Purpose") },
                    placeholder = { Text("e.g. Allocated for seasonal workers during paddy harvest") },
                    leadingIcon = { Icon(Icons.Filled.Notes, contentDescription = null, tint = TextSecondary) },
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(AccentEmeraldLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_salary_budget_notes")
                )
            }
        },
        confirmButton = {
            val amount = amountStr.toDoubleOrNull() ?: 0.0
            val isValid = sourceName.isNotBlank() && amount > 0.0

            Button(
                onClick = {
                    if (isValid) {
                        onSave(sourceName.trim(), amount, dateMillis, notes.trim())
                    }
                },
                enabled = isValid,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald, contentColor = Color.White),
                modifier = Modifier.testTag("btn_save_salary_budget")
            ) {
                Text(if (isEdit) "Save Changes" else "Allocate Budget")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Text("Cancel", color = TextPrimary)
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(
                    onClick = {
                        val selectedUtc = datePickerState.selectedDateMillis
                        dateMillis = if (selectedUtc != null) {
                            GoogleSheetsSyncManager.utcMidnightToLocalMidday(selectedUtc)
                        } else {
                            GoogleSheetsSyncManager.toLocalMidday(System.currentTimeMillis())
                        }
                        showDatePicker = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald)
                ) {
                    Text("Done")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun SalaryImportDialog(
    onDismiss: () -> Unit,
    onOpenFilePicker: () -> Unit,
    onImportText: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var pastedText by remember { mutableStateOf("") }

    val sampleCsv = remember {
        """
Date,Type,Worker or Source Name,Amount,Paid By,Role or Work,Payment Mode,Notes
2026-08-01,BUDGET,Farm Owner Fund,50000,Tapash,Labor Budget,Cash,August Farm Budget
2026-08-05,SALARY,Raju Mandal,3500,Tapash (Owner),Tractor Operator,Cash,Field ploughing
2026-08-06,SALARY,Sukumar Roy,2800,Tapash (Owner),Harvesting,Cash,Paddy harvest
2026-08-07,SALARY,Bikas Ghosh,2200,Sujit (Manager),Seeding,Cash,Vegetable seeding
        """.trimIndent()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceElevated,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.FileUpload,
                    contentDescription = null,
                    tint = AccentEmeraldLight
                )
                Text(
                    text = "Import Farm Salary Data",
                    style = MaterialTheme.typography.titleMedium,
                    color = AccentEmeraldLight
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Import salary budgets and worker disbursements directly from CSV or Excel spreadsheets.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Button(
                    onClick = {
                        onDismiss()
                        onOpenFilePicker()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("salary_import_browse_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald, contentColor = Color.White)
                ) {
                    Icon(
                        imageVector = Icons.Filled.TableChart,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Browse CSV / Excel File")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f).height(1.dp).background(ObsidianBorder))
                    Text(
                        text = " OR PASTE CSV TEXT ",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Box(modifier = Modifier.weight(1f).height(1.dp).background(ObsidianBorder))
                }

                OutlinedTextField(
                    value = pastedText,
                    onValueChange = { pastedText = it },
                    label = { Text("Paste CSV Content") },
                    placeholder = { Text("Date,Type,Worker Name,Amount,Paid By,Role,Payment Mode,Notes...") },
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(AccentEmeraldLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .testTag("salary_import_text_input"),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sample Format Template",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentEmeraldLight
                    )

                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(sampleCsv))
                            pastedText = sampleCsv
                        },
                        border = BorderStroke(1.dp, EmeraldBorderDark),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = AccentEmeraldLight
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Fill Sample", fontSize = 11.sp, color = AccentEmeraldLight)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurfaceInner,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .padding(10.dp)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = sampleCsv,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = AccentEmeraldLight
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pastedText.isNotBlank()) {
                        onImportText(pastedText)
                        onDismiss()
                    }
                },
                enabled = pastedText.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald, contentColor = Color.White),
                modifier = Modifier.testTag("salary_import_confirm_button")
            ) {
                Text("Import Pasted CSV")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Text("Cancel", color = TextPrimary)
            }
        }
    )
}
