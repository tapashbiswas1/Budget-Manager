package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Budget
import com.example.data.Expense
import com.example.data.SurveyRecord
import com.example.ui.FinanceUiState
import com.example.ui.FinanceViewModel
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldLight
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealBright
import com.example.ui.theme.EmeraldBorderDark
import com.example.ui.theme.EmeraldSurfaceDark
import com.example.ui.theme.HeroTealEnd
import com.example.ui.theme.HeroTealMid
import com.example.ui.theme.HeroTealStart
import com.example.ui.theme.IndigoBorderDark
import com.example.ui.theme.IndigoSurfaceDark
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceInner
import com.example.ui.theme.RoseBorderDark
import com.example.ui.theme.RoseSurfaceDark
import com.example.ui.theme.TealBorderDark
import com.example.ui.theme.TealSurfaceDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.utils.GoogleSheetsSyncManager
import com.example.utils.ReportGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
fun SurveyorView(
    uiState: FinanceUiState,
    viewModel: FinanceViewModel,
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showEditDialog by remember { mutableStateOf<SurveyRecord?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }

    val surveyCsvPickerLauncher = rememberLauncherForActivityResult(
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
                        viewModel.importSurveyCsv(text, context = context) { success, error ->
                            val syncMsg = if (GoogleSheetsSyncManager.isAutoSyncEnabled(context)) " & synced to Google Sheet" else ""
                            Toast.makeText(
                                context,
                                "Import Complete! Loaded $success survey logs$syncMsg. Errors: $error",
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

    val sortedRecords = remember(uiState.surveyRecords) {
        uiState.surveyRecords.sortedWith { a, b ->
            val dateComp = b.date.compareTo(a.date)
            if (dateComp != 0) dateComp else b.id.compareTo(a.id)
        }
    }
    val heroTealBrush = remember {
        Brush.linearGradient(colors = listOf(HeroTealStart, HeroTealMid, HeroTealEnd))
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with Teal GIS Platform Badge
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Column {
                ObsidianBrandBadge(
                    text = "by Tapash Biswas | GIS Platform",
                    accentColor = AccentTealBright,
                    containerColor = TealSurfaceDark,
                    borderColor = TealBorderDark
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Surveyor Work Dashboard",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 37.sp
                    ),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Work summary and daily rate ledger",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Hero Cyan-Teal Total Earned Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(brush = heroTealBrush)
                ) {
                    HeroWaveDecorations(modifier = Modifier.matchParentSize())

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TOTAL EARNED",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    letterSpacing = 1.sp,
                                    fontSize = 12.5.sp
                                ),
                                color = Color.White.copy(alpha = 0.9f)
                            )

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                            ) {
                                Text(
                                    text = "${uiState.totalPolesSurveyed} poles total",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = formatMoney(uiState.totalEarnedSurvey),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Received & Pending Pay Dual Stat Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ObsidianCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 22.dp,
                    containerColor = EmeraldSurfaceDark,
                    borderColor = EmeraldBorderDark,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text(
                        text = "RECEIVED",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                        color = AccentEmeraldLight
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = formatMoney(uiState.totalReceivedSurvey),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontSize = 22.sp
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Settled",
                        style = MaterialTheme.typography.bodySmall,
                        color = AccentEmeraldLight
                    )
                }

                ObsidianCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 22.dp,
                    containerColor = RoseSurfaceDark,
                    borderColor = RoseBorderDark,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text(
                        text = "PENDING PAY",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                        color = AccentRose
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = formatMoney(uiState.totalPendingSurvey),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontSize = 22.sp
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Outstanding",
                        style = MaterialTheme.typography.bodySmall,
                        color = AccentRose
                    )
                }
            }
        }

        // Data Management & Reports Section
        item {
            Text(
                text = "Data Management & Reports",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                color = TextPrimary
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionRowCard(
                    title = "Import CSV / Excel",
                    subtitle = "Restore or merge daily pole logs & settlements",
                    icon = Icons.Filled.FileUpload,
                    iconTint = AccentTealBright,
                    iconBg = TealSurfaceDark,
                    testTag = "import_survey_csv",
                    onClick = { showImportDialog = true }
                )

                ActionRowCard(
                    title = "Export CSV",
                    subtitle = "Excel Format",
                    icon = Icons.Filled.TableChart,
                    iconTint = AccentEmeraldLight,
                    iconBg = EmeraldSurfaceDark,
                    testTag = "export_survey_csv",
                    onClick = {
                        scope.launch {
                            try {
                                val csvFile = withContext(Dispatchers.IO) {
                                    ReportGenerator.generateSurveyCsvReport(context, uiState.surveyRecords)
                                }
                                shareFile(context, csvFile, "text/csv")
                            } catch (e: Exception) {
                                Toast.makeText(context, "Failed to export CSV: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                )

                ActionRowCard(
                    title = "Export PDF",
                    subtitle = "Print Ledger",
                    icon = Icons.Filled.PictureAsPdf,
                    iconTint = AccentRose,
                    iconBg = RoseSurfaceDark,
                    testTag = "export_survey_pdf",
                    onClick = {
                        scope.launch {
                            try {
                                val pdfFile = withContext(Dispatchers.IO) {
                                    ReportGenerator.generateSurveyPdfReport(context, uiState.surveyRecords)
                                }
                                shareFile(context, pdfFile, "application/pdf")
                            } catch (e: Exception) {
                                Toast.makeText(context, "Failed to export PDF: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                )
            }
        }

        item {
            Text(
                text = "Survey Work Log Ledger",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                color = TextPrimary
            )
        }

        if (uiState.surveyRecords.isEmpty()) {
            item {
                ObsidianCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(28.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = TealSurfaceDark,
                            border = BorderStroke(1.dp, TealBorderDark),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Assignment,
                                    contentDescription = null,
                                    tint = AccentTealBright,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No work logs recorded yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap the + button to add a daily pole-rate log",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(
                items = sortedRecords,
                key = { it.id },
                contentType = { "survey_record" }
            ) { record ->
                ObsidianCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("survey_record_item_${record.id}"),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(16.dp),
                    onClick = { showEditDialog = record }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = record.clientName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = AccentTealBright,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = formatDate(record.date),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.deleteSurveyRecord(record, context = context) },
                            modifier = Modifier.testTag("delete_survey_${record.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete log",
                                tint = AccentRose
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Work Completed", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = "${record.poleCount} poles @ ₹${String.format(Locale.US, "%.1f", record.ratePerPole)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text("Total Earned", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = formatMoney(record.totalEarned),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                color = AccentTealBright
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (record.amountPending <= 0.0) AccentEmeraldLight else AccentAmber)
                            )
                            Text(
                                text = if (record.amountPending <= 0.0) "Fully Paid" else "Pending Payment",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (record.amountPending <= 0.0) AccentEmeraldLight else AccentAmber
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Recd: " + formatMoney(record.amountReceived),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                color = AccentEmeraldLight
                            )
                            if (record.amountPending > 0.0) {
                                Text(
                                    text = "Due: " + formatMoney(record.amountPending),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    color = AccentRose
                                )
                            }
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
            }
        }

        item { Spacer(modifier = Modifier.height(110.dp)) }
    }

    if (showEditDialog != null) {
        val editingRecord = showEditDialog!!
        AddSurveyRecordDialog(
            recordToEdit = editingRecord,
            onDismiss = { showEditDialog = null },
            onSave = { name, poles, rate, recd, date, notes ->
                viewModel.updateSurveyRecord(
                    editingRecord.copy(
                        clientName = name,
                        poleCount = poles,
                        ratePerPole = rate,
                        amountReceived = recd,
                        date = date,
                        notes = notes
                    ),
                    context = context
                )
                showEditDialog = null
            }
        )
    }

    if (showImportDialog) {
        SurveyorImportDialog(
            onDismiss = { showImportDialog = false },
            onOpenFilePicker = { surveyCsvPickerLauncher.launch("*/*") },
            onImportText = { text ->
                viewModel.importSurveyCsv(text, context = context) { success, error ->
                    val syncMsg = if (GoogleSheetsSyncManager.isAutoSyncEnabled(context)) " & synced to Google Sheet" else ""
                    Toast.makeText(
                        context,
                        "Import Complete! Loaded $success survey logs$syncMsg. Errors: $error",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBudgetDialog(
    budget: Budget? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, amount: Double, date: Long, notes: String, budgetType: String) -> Unit
) {
    var name by remember { mutableStateOf(budget?.senderName ?: "") }
    var amount by remember { mutableStateOf(budget?.amount?.toString() ?: "") }
    var notes by remember { mutableStateOf(budget?.notes ?: "") }
    var dateMillis by remember { mutableStateOf(budget?.date ?: System.currentTimeMillis()) }
    var budgetType by remember { mutableStateOf(budget?.budgetType ?: "Professional") }

    var showDatePicker by remember { mutableStateOf(false) }
    val budgetTypes = remember { listOf("Professional", "Personal") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
                .testTag("dialog_add_budget"),
            shape = RoundedCornerShape(24.dp),
            color = ObsidianSurfaceElevated,
            border = BorderStroke(1.dp, ObsidianBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (budget == null) "New Budget Allocation" else "Edit Budget Allocation",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Sender Name / Source *") },
                    placeholder = { Text("e.g. Ratan Chaudhary, Project Alpha") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_budget_sender"),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(AccentEmeraldLight)
                )

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Budget Amount (₹) *") },
                    placeholder = { Text("0.00") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_budget_amount"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(AccentEmeraldLight)
                )

                Column {
                    Text(
                        text = "Budget Nature *",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        budgetTypes.forEach { type ->
                            val isSelected = budgetType.equals(type, ignoreCase = true)
                            Surface(
                                onClick = { budgetType = type },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("budget_type_chip_$type"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) AccentEmerald else ObsidianSurfaceInner,
                                border = if (isSelected) null else BorderStroke(1.dp, ObsidianBorder)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (type == "Personal") Icons.Filled.Person else Icons.Filled.Apartment,
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = type,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) Color.White else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Purpose") },
                    placeholder = { Text("Specify scope or descriptions...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_budget_notes"),
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(AccentEmeraldLight)
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("btn_budget_date"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianSurfaceInner,
                        contentColor = TextPrimary
                    )
                ) {
                    Icon(imageVector = Icons.Filled.EditCalendar, contentDescription = null, tint = AccentEmeraldLight, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Date Received: " + formatDate(dateMillis))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.testTag("btn_budget_cancel")
                    ) {
                        Text("Cancel", color = TextPrimary)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            val amt = amount.toDoubleOrNull() ?: 0.0
                            if (name.isNotBlank() && amt > 0.0) {
                                onSave(name, amt, dateMillis, notes, budgetType)
                            }
                        },
                        enabled = name.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0.0,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald, contentColor = Color.White),
                        modifier = Modifier.testTag("btn_budget_save")
                    ) {
                        Text(if (budget == null) "Add Budget" else "Save Changes")
                    }
                }
            }
        }
    }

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseDialog(
    expense: Expense? = null,
    uiState: FinanceUiState,
    onDismiss: () -> Unit,
    onSave: (
        budgetId: Int?,
        name: String,
        amount: Double,
        date: Long,
        category: String,
        quantity: Int?,
        weight: Double?,
        unitType: String?,
        expenseType: String
    ) -> Unit
) {
    var name by remember { mutableStateOf(expense?.productName ?: "") }
    var amount by remember { mutableStateOf(expense?.amount?.toString() ?: "") }
    var category by remember { mutableStateOf(expense?.category ?: "") }
    var expenseType by remember { mutableStateOf(expense?.expenseType ?: "Professional") }

    val defaultBudgetId = remember(expenseType, uiState.budgets) {
        if (expense != null) expense.budgetId else {
            uiState.budgets.find { it.budgetType.equals(expenseType, ignoreCase = true) }?.id
        }
    }
    var selectedBudgetId by remember { mutableStateOf<Int?>(expense?.budgetId ?: defaultBudgetId) }

    LaunchedEffect(expenseType) {
        if (expense == null) {
            val matchingBudget = uiState.budgets.find { it.budgetType.equals(expenseType, ignoreCase = true) }
            selectedBudgetId = matchingBudget?.id
        }
    }

    var dateMillis by remember { mutableStateOf(expense?.date ?: System.currentTimeMillis()) }

    var expandedCategory by remember { mutableStateOf(false) }
    var expandedBudget by remember { mutableStateOf(false) }

    var showAdvancedDetails by remember { mutableStateOf(expense?.quantity != null || expense?.weight != null) }
    var quantity by remember { mutableStateOf(expense?.quantity?.toString() ?: "") }
    var weight by remember { mutableStateOf(expense?.weight?.toString() ?: "") }
    var unitType by remember { mutableStateOf(expense?.unitType ?: "pcs") }

    var showDatePicker by remember { mutableStateOf(false) }

    val categories = remember { listOf("Petrol", "Grocery", "Travel", "Household", "Food & Dining", "Accomodation", "Supply", "Payment") }
    val expenseTypes = remember { listOf("Professional", "Personal") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 540.dp)
                .heightIn(max = 720.dp)
                .testTag("dialog_add_expense"),
            shape = RoundedCornerShape(24.dp),
            color = ObsidianSurfaceElevated,
            border = BorderStroke(1.dp, ObsidianBorder)
        ) {
            LazyColumn(
                modifier = Modifier
                    .padding(22.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        text = if (expense == null) "New Expense Entry" else "Edit Expense Entry",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }

                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Product / Item Name *") },
                        placeholder = { Text("e.g. Fuel, groceries, supplies") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_expense_name"),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = obsidianTextFieldColors(AccentIndigo)
                    )
                }

                item {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Amount Spent (₹) *") },
                        placeholder = { Text("0.00") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_expense_amount"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = obsidianTextFieldColors(AccentIndigo)
                    )
                }

                item {
                    Column {
                        Text(
                            text = "Expense Nature *",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            expenseTypes.forEach { type ->
                                val isSelected = expenseType == type
                                Surface(
                                    onClick = { expenseType = type },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("expense_type_chip_$type"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) AccentIndigo else ObsidianSurfaceInner,
                                    border = if (isSelected) null else BorderStroke(1.dp, ObsidianBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (type == "Personal") Icons.Filled.Person else Icons.Filled.Apartment,
                                            contentDescription = null,
                                            tint = if (isSelected) Color.White else TextSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = type,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isSelected) Color.White else TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = if (category.isEmpty()) "Select Category *" else category,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category *") },
                            trailingIcon = {
                                IconButton(onClick = { expandedCategory = !expandedCategory }) {
                                    Icon(imageVector = Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = TextSecondary)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = obsidianTextFieldColors(AccentIndigo),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("select_expense_category")
                                .clickable { expandedCategory = !expandedCategory }
                        )
                        DropdownMenu(
                            expanded = expandedCategory,
                            onDismissRequest = { expandedCategory = false },
                            containerColor = ObsidianSurfaceElevated,
                            modifier = Modifier.fillMaxWidth(0.82f)
                        ) {
                            categories.forEach { cat ->
                                val style = categoryVisualStyle(cat)
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = style.icon,
                                            contentDescription = null,
                                            tint = style.color,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = { Text(cat, color = TextPrimary) },
                                    onClick = {
                                        category = cat
                                        expandedCategory = false
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        val activeBudget = remember(uiState.budgets, selectedBudgetId) {
                            uiState.budgets.find { it.id == selectedBudgetId }
                        }
                        val selectedBudgetName = activeBudget?.senderName ?: "General Account"

                        OutlinedTextField(
                            value = selectedBudgetName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Fund Source / Allocated Budget") },
                            trailingIcon = {
                                IconButton(onClick = { expandedBudget = !expandedBudget }) {
                                    Icon(imageVector = Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = TextSecondary)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = obsidianTextFieldColors(AccentIndigo),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("select_expense_budget")
                                .clickable { expandedBudget = !expandedBudget }
                        )
                        DropdownMenu(
                            expanded = expandedBudget,
                            onDismissRequest = { expandedBudget = false },
                            containerColor = ObsidianSurfaceElevated,
                            modifier = Modifier.fillMaxWidth(0.82f)
                        ) {
                            DropdownMenuItem(
                                text = { Text("General Account (Unallocated)", color = TextPrimary) },
                                onClick = {
                                    selectedBudgetId = null
                                    expandedBudget = false
                                }
                            )
                            uiState.budgets.forEach { b ->
                                DropdownMenuItem(
                                    text = { Text("${b.senderName} (${formatMoney(b.amount)})", color = TextPrimary) },
                                    onClick = {
                                        selectedBudgetId = b.id
                                        expandedBudget = false
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showAdvancedDetails = !showAdvancedDetails }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showAdvancedDetails) "Hide Advanced Details" else "Add Advanced Details (Qty/Weight)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AccentSky,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (showAdvancedDetails) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            tint = AccentSky
                        )
                    }
                }

                item {
                    AnimatedVisibility(visible = showAdvancedDetails) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = quantity,
                                onValueChange = { quantity = it },
                                label = { Text("Quantity") },
                                placeholder = { Text("e.g., 5") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                colors = obsidianTextFieldColors(AccentIndigo),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_expense_quantity"),
                                singleLine = true
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = weight,
                                    onValueChange = { weight = it },
                                    label = { Text("Weight / Volume") },
                                    placeholder = { Text("e.g. 1.5, 500") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = obsidianTextFieldColors(AccentIndigo),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("input_expense_weight"),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = unitType,
                                    onValueChange = { unitType = it },
                                    label = { Text("Unit") },
                                    placeholder = { Text("kg, g, pcs") },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = obsidianTextFieldColors(AccentIndigo),
                                    modifier = Modifier
                                        .weight(0.7f)
                                        .testTag("input_expense_unit"),
                                    singleLine = true
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("btn_expense_date"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ObsidianSurfaceInner,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(imageVector = Icons.Filled.EditCalendar, contentDescription = null, tint = AccentIndigoLight, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Purchase Date: " + formatDate(dateMillis))
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier.testTag("btn_expense_cancel")
                        ) {
                            Text("Cancel", color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = {
                                val amt = amount.toDoubleOrNull() ?: 0.0
                                val qtyInt = quantity.toIntOrNull()
                                val weightDouble = weight.toDoubleOrNull()
                                if (name.isNotBlank() && amt > 0.0 && category.isNotBlank()) {
                                    onSave(
                                        selectedBudgetId,
                                        name,
                                        amt,
                                        dateMillis,
                                        category,
                                        qtyInt,
                                        weightDouble,
                                        if (weightDouble != null) unitType else null,
                                        expenseType
                                    )
                                }
                            },
                            enabled = name.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0.0 && category.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentIndigo, contentColor = Color.White),
                            modifier = Modifier.testTag("btn_expense_save")
                        ) {
                            Text(if (expense == null) "Add Purchase" else "Save Changes")
                        }
                    }
                }
            }
        }
    }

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
                    colors = ButtonDefaults.buttonColors(containerColor = AccentIndigo)
                ) {
                    Text("Done")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSurveyRecordDialog(
    recordToEdit: SurveyRecord? = null,
    onDismiss: () -> Unit,
    onSave: (String, Int, Double, Double, Long, String) -> Unit
) {
    var clientName by remember { mutableStateOf(recordToEdit?.clientName ?: "") }
    var poleCountStr by remember { mutableStateOf(recordToEdit?.poleCount?.toString() ?: "") }
    var ratePerPoleStr by remember { mutableStateOf(recordToEdit?.ratePerPole?.toString() ?: "") }
    var amountReceivedStr by remember { mutableStateOf(recordToEdit?.amountReceived?.toString() ?: "") }
    var notes by remember { mutableStateOf(recordToEdit?.notes ?: "") }
    var dateMillis by remember { mutableStateOf(recordToEdit?.date ?: System.currentTimeMillis()) }

    var showDatePicker by remember { mutableStateOf(false) }

    val isEdit = recordToEdit != null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceElevated,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (isEdit) "Edit Surveyor Log" else "Add Survey Work Log",
                style = MaterialTheme.typography.titleLarge,
                color = AccentTealBright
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
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Client / Project Name") },
                    placeholder = { Text("e.g. WBSEDCL Substation Grid") },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = AccentTealBright) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(AccentTealBright),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("survey_input_client")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = poleCountStr,
                        onValueChange = { poleCountStr = it },
                        label = { Text("Poles") },
                        placeholder = { Text("e.g. 10") },
                        leadingIcon = { Icon(Icons.Filled.Construction, contentDescription = null, tint = AccentTealBright) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = obsidianTextFieldColors(AccentTealBright),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("survey_input_poles")
                    )

                    OutlinedTextField(
                        value = ratePerPoleStr,
                        onValueChange = { ratePerPoleStr = it },
                        label = { Text("Rate / Pole") },
                        placeholder = { Text("e.g. 150") },
                        leadingIcon = { Icon(Icons.Filled.Paid, contentDescription = null, tint = AccentTealBright) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = obsidianTextFieldColors(AccentTealBright),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("survey_input_rate")
                    )
                }

                OutlinedTextField(
                    value = amountReceivedStr,
                    onValueChange = { amountReceivedStr = it },
                    label = { Text("Amount Received (₹)") },
                    placeholder = { Text("e.g. 1000") },
                    leadingIcon = { Icon(Icons.Filled.Payment, contentDescription = null, tint = AccentTealBright) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(AccentTealBright),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("survey_input_received")
                )

                val computedEarned = (poleCountStr.toIntOrNull() ?: 0) * (ratePerPoleStr.toDoubleOrNull() ?: 0.0)
                val computedReceived = amountReceivedStr.toDoubleOrNull() ?: 0.0
                val computedPending = computedEarned - computedReceived

                if (computedEarned > 0.0) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianSurfaceInner,
                        border = BorderStroke(1.dp, TealBorderDark)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Computed Work:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Text(
                                    formatMoney(computedEarned),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    color = AccentTealBright
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Pending Payment:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Text(
                                    text = formatMoney(computedPending),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    color = if (computedPending > 0.0) AccentRose else AccentEmeraldLight
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Remarks") },
                    placeholder = { Text("Optional notes...") },
                    leadingIcon = { Icon(Icons.Filled.Notes, contentDescription = null, tint = TextSecondary) },
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(AccentTealBright),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("survey_input_notes")
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, TealBorderDark),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = TealSurfaceDark,
                        contentColor = AccentTealBright
                    )
                ) {
                    Icon(imageVector = Icons.Filled.EditCalendar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Date: " + formatDate(dateMillis))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val poles = poleCountStr.toIntOrNull() ?: 0
                    val rate = ratePerPoleStr.toDoubleOrNull() ?: 0.0
                    val recd = amountReceivedStr.toDoubleOrNull() ?: 0.0
                    if (clientName.isNotBlank() && poles > 0 && rate > 0.0) {
                        onSave(clientName, poles, rate, recd, dateMillis, notes)
                    }
                },
                enabled = clientName.isNotBlank() && (poleCountStr.toIntOrNull() ?: 0) > 0 && (ratePerPoleStr.toDoubleOrNull() ?: 0.0) > 0.0,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentTeal, contentColor = ObsidianBg),
                modifier = Modifier.testTag("btn_survey_save")
            ) {
                Text(if (isEdit) "Save Changes" else "Add Work Log")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.testTag("btn_survey_cancel")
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
                    colors = ButtonDefaults.buttonColors(containerColor = AccentTeal)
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
fun SurveyorImportDialog(
    onDismiss: () -> Unit,
    onOpenFilePicker: () -> Unit,
    onImportText: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var pastedText by remember { mutableStateOf("") }

    val sampleCsv = remember {
        """
Date,Client/Project Name,Poles Completed,Rate Per Pole,Total Earned,Amount Received,Amount Pending,Notes
01-Aug-2026,JIO FIBER PROJECT,45,120,5400,3000,2400,PHASE 1 SURVEY LOG
31-Jul-2026,AIRTEL OPTICAL GRID,30,150,4500,4500,0,POLE INSPECTION
30-Jul-2026,TATA POWER GRID,25,100,2500,1000,1500,SURVEY COMPLETED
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
                Icon(imageVector = Icons.Filled.FileUpload, contentDescription = null, tint = AccentTealBright)
                Text("Import Surveyor Data", style = MaterialTheme.typography.titleMedium, color = AccentTealBright)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Import survey logs directly from CSV, Excel spreadsheets or TSV files.",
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
                        .testTag("survey_import_browse_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentTeal, contentColor = ObsidianBg)
                ) {
                    Icon(imageVector = Icons.Filled.FileUpload, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Browse CSV / Excel File")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f).height(1.dp).background(ObsidianBorder))
                    Text(
                        text = " OR PASTE ROWS ",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Box(modifier = Modifier.weight(1f).height(1.dp).background(ObsidianBorder))
                }

                OutlinedTextField(
                    value = pastedText,
                    onValueChange = { pastedText = it },
                    label = { Text("Paste CSV or Excel Spreadsheet Rows") },
                    placeholder = { Text("Date, Client/Project Name, Poles, Rate, Total, Received, Pending, Notes") },
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(AccentTealBright),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .testTag("survey_import_text_input")
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianSurfaceInner,
                    border = BorderStroke(1.dp, TealBorderDark)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(imageVector = Icons.Filled.TableChart, contentDescription = null, tint = AccentTealBright, modifier = Modifier.size(18.dp))
                            Text("Sample Import Format:", style = MaterialTheme.typography.labelLarge, color = AccentTealBright)
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = TealSurfaceDark,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(8.dp)
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = sampleCsv,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = AccentTealBright
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    pastedText = sampleCsv
                                    Toast.makeText(context, "Sample format loaded!", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(1.dp, TealBorderDark),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("survey_import_use_sample")
                            ) {
                                Text("Use", style = MaterialTheme.typography.labelSmall, color = AccentTealBright)
                            }

                            OutlinedButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(sampleCsv))
                                    Toast.makeText(context, "Sample copied!", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(1.dp, TealBorderDark),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("survey_import_copy_sample")
                            ) {
                                Text("Copy", style = MaterialTheme.typography.labelSmall, color = AccentTealBright)
                            }

                            OutlinedButton(
                                onClick = {
                                    try {
                                        val sampleFile = File(context.cacheDir, "Sample_Survey_Import_Template.csv")
                                        sampleFile.writeText(sampleCsv)
                                        shareFile(context, sampleFile, "text/csv")
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Error sharing sample: ${e.message}", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                border = BorderStroke(1.dp, TealBorderDark),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("survey_import_download_sample")
                            ) {
                                Text("CSV File", style = MaterialTheme.typography.labelSmall, color = AccentTealBright)
                            }
                        }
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
                colors = ButtonDefaults.buttonColors(containerColor = AccentTeal, contentColor = ObsidianBg),
                modifier = Modifier.testTag("survey_import_confirm_button")
            ) {
                Text("Import Rows")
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

sealed class SyncPopupState {
    object Idle : SyncPopupState()
    data class Syncing(val title: String, val message: String) : SyncPopupState()
    data class Success(val title: String, val message: String) : SyncPopupState()
    data class Error(val title: String, val message: String) : SyncPopupState()
}

@Composable
fun SyncStatusPopupDialog(
    state: SyncPopupState,
    onDismiss: () -> Unit
) {
    if (state is SyncPopupState.Idle) return

    AlertDialog(
        onDismissRequest = {
            if (state !is SyncPopupState.Syncing) {
                onDismiss()
            }
        },
        icon = {
            when (state) {
                is SyncPopupState.Syncing -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(38.dp),
                        strokeWidth = 3.dp,
                        color = AccentSky
                    )
                }
                is SyncPopupState.Success -> {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Success",
                        tint = AccentEmeraldLight,
                        modifier = Modifier.size(38.dp)
                    )
                }
                is SyncPopupState.Error -> {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = "Error",
                        tint = AccentRose,
                        modifier = Modifier.size(38.dp)
                    )
                }
                else -> {}
            }
        },
        title = {
            Text(
                text = when (state) {
                    is SyncPopupState.Syncing -> state.title
                    is SyncPopupState.Success -> state.title
                    is SyncPopupState.Error -> state.title
                    else -> ""
                },
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = when (state) {
                        is SyncPopupState.Syncing -> state.message
                        is SyncPopupState.Success -> state.message
                        is SyncPopupState.Error -> state.message
                        else -> ""
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = TextSecondary
                )
            }
        },
        confirmButton = {
            if (state !is SyncPopupState.Syncing) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state is SyncPopupState.Error) AccentRose else AccentEmerald,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("btn_sync_popup_ok")
                ) {
                    Text("OK")
                }
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("btn_sync_popup_hide")
                ) {
                    Text("Hide Popup", color = TextSecondary)
                }
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = ObsidianSurfaceElevated,
        modifier = Modifier
            .widthIn(max = 440.dp)
            .testTag("dialog_sync_status")
    )
}
