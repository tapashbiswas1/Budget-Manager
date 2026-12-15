package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Budget
import com.example.ui.ActivityItem
import com.example.ui.BudgetProgress
import com.example.ui.CategorySpendSlice
import com.example.ui.FinanceUiState
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldLight
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentSky
import com.example.ui.theme.EmeraldBorderDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldSurfaceDark
import com.example.ui.theme.HeroBlueMid
import com.example.ui.theme.HeroCyanEnd
import com.example.ui.theme.HeroIndigoStart
import com.example.ui.theme.IndigoBorderDark
import com.example.ui.theme.IndigoSurfaceDark
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianBorderSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceInner
import com.example.ui.theme.RoseRed
import com.example.ui.theme.RoseSurfaceDark
import com.example.ui.theme.SkyBorderDark
import com.example.ui.theme.SkySurfaceDark
import com.example.ui.theme.TealBorderDark
import com.example.ui.theme.TealSurfaceDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val STYLE_INCOME = CategoryVisualStyle(
    icon = Icons.Filled.AccountBalanceWallet,
    color = AccentEmeraldLight,
    containerColor = EmeraldSurfaceDark
)

@Composable
fun DashboardView(
    uiState: FinanceUiState,
    listState: LazyListState = rememberLazyListState(),
    onNavigateToBudgets: () -> Unit,
    onNavigateToExpenses: () -> Unit,
    onNavigateToReports: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onQuickAddBudget: () -> Unit,
    onNavigateToReportsWithCategory: (String) -> Unit,
    onRestoreFromSheets: () -> Unit
) {
    val totalPersonal = uiState.totalPersonalExpense
    val totalProfessional = uiState.totalProfessionalExpense
    val personGroups = uiState.personBudgetGroups
    val heroBalanceBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                HeroIndigoStart,
                HeroBlueMid,
                HeroCyanEnd
            )
        )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with Brand Badge
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                ObsidianBrandBadge(
                    text = "by Tapash Biswas | GIS Platform",
                    accentColor = AccentSky,
                    containerColor = TealSurfaceDark,
                    borderColor = TealBorderDark
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Financial Overview",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Track allocations, spends, and accounting",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Reinstall / Restore Prompt Card if app has no data yet
        if (uiState.expenses.isEmpty() && uiState.budgets.isEmpty() && uiState.salaryRecords.isEmpty()) {
            item {
                ObsidianCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_empty_restore_prompt"),
                    cornerRadius = 20.dp,
                    containerColor = SkySurfaceDark,
                    borderColor = SkyBorderDark,
                    contentPadding = PaddingValues(16.dp),
                    onClick = onRestoreFromSheets
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AccentSky.copy(alpha = 0.16f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDownload,
                                    contentDescription = null,
                                    tint = AccentSky,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reinstalled the app?",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Tap here or the download button at top right to restore all past records from Google Sheets!",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Hero Balance Card (Indigo -> Azure -> Cyan Gradient + Curved Waves + Frosted Glass Stats)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("balance_card"),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(brush = heroBalanceBrush)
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
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                            ) {
                                Text(
                                    text = "TOTAL BALANCE",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        letterSpacing = 1.sp,
                                        fontSize = 11.5.sp
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }

                            Icon(
                                imageVector = if (uiState.netBalance >= 0.0) {
                                    Icons.AutoMirrored.Filled.TrendingUp
                                } else {
                                    Icons.AutoMirrored.Filled.TrendingDown
                                },
                                contentDescription = "Balance Trend",
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = formatMoney(uiState.netBalance),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // Inner Frosted Glass Stats Container
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF0A142B).copy(alpha = 0.30f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Incomes / Budgets Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onNavigateToReportsWithCategory("Incomes/Budgets") }
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                        .testTag("home_tile_incomes_budgets"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(AccentEmeraldLight)
                                        )
                                        Text(
                                            text = "Incomes/Budgets",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }
                                    Text(
                                        text = formatMoney(uiState.totalBudget),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = MonoFontFamily,
                                            fontSize = 16.5.sp
                                        ),
                                        color = Color.White
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp)
                                        .height(1.dp)
                                        .background(Color.White.copy(alpha = 0.14f))
                                )

                                // Personal vs Professional Spends Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onNavigateToReportsWithCategory("Personal Spends") }
                                            .testTag("home_tile_personal_spends")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.85f))
                                            )
                                            Text(
                                                text = "Personal Spends",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White.copy(alpha = 0.78f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Text(
                                            text = formatMoney(totalPersonal),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = MonoFontFamily,
                                                fontSize = 16.sp
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onNavigateToReportsWithCategory("Professional Spends") }
                                            .testTag("home_tile_professional_spends")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.85f))
                                            )
                                            Text(
                                                text = "Professional Spends",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White.copy(alpha = 0.78f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Text(
                                            text = formatMoney(totalProfessional),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = MonoFontFamily,
                                                fontSize = 16.sp
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3 Quick Action Cards Row (Log Expense, Add Budget, Statements)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    label = "Log Expense",
                    icon = Icons.Filled.ReceiptLong,
                    iconTint = AccentRose,
                    iconBg = RoseSurfaceDark,
                    onClick = onQuickAddExpense,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_log_expense")
                )
                QuickActionTile(
                    label = "Add Budget",
                    icon = Icons.Filled.AddCard,
                    iconTint = AccentEmeraldLight,
                    iconBg = EmeraldSurfaceDark,
                    onClick = onQuickAddBudget,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_add_budget")
                )
                QuickActionTile(
                    label = "Statements",
                    icon = Icons.Filled.BarChart,
                    iconTint = AccentSky,
                    iconBg = SkySurfaceDark,
                    onClick = onNavigateToReports,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_statements")
                )
            }
        }

        // Spending Breakdown Card (Donut Chart + 2-Column Category Cards + Type Breakdown)
        item {
            ObsidianCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("charts_card"),
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = "Spending Breakdown",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(20.dp))

                if (uiState.categorySpendSlices.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No spending logs recorded yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        DonutChart(
                            slices = uiState.categorySpendSlices,
                            totalSpend = uiState.totalExpense,
                            modifier = Modifier.size(196.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    DonutLegend(
                        slices = uiState.categorySpendSlices,
                        onCategoryClick = onNavigateToReportsWithCategory,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(20.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(ObsidianBorder)
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Expense Type Breakdown",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    TypeBreakdownSection(
                        uiState = uiState,
                        onTypeClick = onNavigateToReportsWithCategory
                    )
                }
            }
        }

        // Budget Allocation Progress Section (Grouped by Person)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Budget Allocation Progress",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                    color = TextPrimary
                )
                Text(
                    text = "View All",
                    style = MaterialTheme.typography.labelLarge,
                    color = AccentSky,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onNavigateToBudgets() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

        if (personGroups.isEmpty()) {
            item {
                ObsidianCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No custom budgets configured. Add one in Budgets tab.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            val totalAllBudgets = uiState.totalBudget.coerceAtLeast(1.0)
            val topPersonGroups = if (personGroups.size > 4) personGroups.subList(0, 4) else personGroups
            items(
                items = topPersonGroups,
                key = { it.displayName },
                contentType = { "dashboard_person_budget" }
            ) { group ->
                DashboardPersonBudgetCard(
                    group = group,
                    shareOfTotal = (group.totalAllocated / totalAllBudgets).toFloat().coerceIn(0f, 1f),
                    onClick = onNavigateToBudgets
                )
            }
        }

        // Recent Activity Section
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Activity",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                    color = TextPrimary
                )
                Text(
                    text = "See All Expenses",
                    style = MaterialTheme.typography.labelLarge,
                    color = AccentSky,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onNavigateToExpenses() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

        if (uiState.recentActivity.isEmpty()) {
            item {
                ObsidianCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No activities logged yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(
                items = uiState.recentActivity,
                key = { it.id },
                contentType = { "activity_row" }
            ) { activity ->
                ActivityItemRow(item = activity)
            }
        }

        item { Spacer(modifier = Modifier.height(104.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ObsidianCard(
        modifier = modifier,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 8.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(13.dp),
                color = iconBg,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class CachedDonutArc(
    val color: Color,
    val startAngle: Float,
    val sweepAngle: Float
)

@Composable
fun DonutChart(
    slices: List<CategorySpendSlice>,
    totalSpend: Double,
    modifier: Modifier = Modifier
) {
    val arcs = remember(slices) {
        var currentAngle = -90f
        slices.map { slice ->
            val sweep = (slice.ratio * 360f).coerceAtLeast(2f)
            val arc = CachedDonutArc(
                color = categoryAccentColor(slice.category, slice.index),
                startAngle = currentAngle,
                sweepAngle = sweep
            )
            currentAngle += slice.ratio * 360f
            arc
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val strokeWidth = 22.dp.toPx()
                    val trackStroke = Stroke(width = strokeWidth)
                    val arcStroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    onDrawBehind {
                        drawCircle(
                            color = ObsidianBorder,
                            style = trackStroke
                        )
                        if (totalSpend > 0.0) {
                            arcs.forEach { arc ->
                                drawArc(
                                    color = arc.color,
                                    startAngle = arc.startAngle,
                                    sweepAngle = arc.sweepAngle,
                                    useCenter = false,
                                    style = arcStroke
                                )
                            }
                        }
                    }
                }
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "TOTAL SPENT",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.8.sp,
                    fontSize = 11.sp
                ),
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = formatMoney(totalSpend),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DonutLegend(
    slices: List<CategorySpendSlice>,
    onCategoryClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = remember(slices) { slices.chunked(2) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { slice ->
                    val color = categoryAccentColor(slice.category, slice.index)

                    Surface(
                        onClick = { onCategoryClick(slice.category) },
                        shape = Shape16,
                        color = ObsidianSurfaceInner,
                        border = BorderStroke(1.dp, color.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("legend_chip_${slice.category.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Text(
                                        text = slice.category,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${slice.percent}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = color
                                )
                            }

                            Text(
                                text = formatMoney(slice.amount),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 13.5.sp
                                ),
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            ObsidianProgressBar(
                                progress = slice.ratio.coerceAtLeast(0.04f),
                                color = color,
                                trackColor = ObsidianBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                            )
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun TypeBreakdownSection(
    uiState: FinanceUiState,
    onTypeClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalPersonal = uiState.totalPersonalExpense
    val totalProfessional = uiState.totalProfessionalExpense
    val totalSpent = totalPersonal + totalProfessional

    val personalRatio = if (totalSpent > 0) (totalPersonal / totalSpent).toFloat().coerceIn(0f, 1f) else 0f
    val professionalRatio = if (totalSpent > 0) (totalProfessional / totalSpent).toFloat().coerceIn(0f, 1f) else 0f
    val personalPct = (personalRatio * 100).toInt()
    val professionalPct = (professionalRatio * 100).toInt()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Segmented horizontal ratio bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(ObsidianBorder),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (personalRatio > 0f) {
                Box(
                    modifier = Modifier
                        .weight(personalRatio.coerceAtLeast(0.03f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(AccentSky)
                )
            }
            if (professionalRatio > 0f) {
                Box(
                    modifier = Modifier
                        .weight(professionalRatio.coerceAtLeast(0.03f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(AccentIndigo)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Personal Card
            Surface(
                onClick = { onTypeClick("Personal Spends") },
                shape = RoundedCornerShape(18.dp),
                color = ObsidianSurfaceInner,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier
                    .weight(1f)
                    .testTag("type_breakdown_personal")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Personal",
                            style = MaterialTheme.typography.titleSmall,
                            color = AccentSky,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SkySurfaceDark,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = "Personal",
                                    tint = AccentSky,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = formatMoney(totalPersonal),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontSize = 18.sp
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$personalPct% of total",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Professional Card
            Surface(
                onClick = { onTypeClick("Professional Spends") },
                shape = RoundedCornerShape(18.dp),
                color = ObsidianSurfaceInner,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier
                    .weight(1f)
                    .testTag("type_breakdown_professional")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Professional",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = IndigoSurfaceDark,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Apartment,
                                    contentDescription = "Professional",
                                    tint = AccentIndigoLight,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = formatMoney(totalProfessional),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontSize = 18.sp
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$professionalPct% of total",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardPersonBudgetCard(
    group: PersonBudgetGroup,
    shareOfTotal: Float,
    onClick: () -> Unit
) {
    val sharePct = (shareOfTotal * 100).toInt()
    val spentPct = (group.spentRatio * 100).toInt()

    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_person_budget_${group.displayName.lowercase()}"),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(EmeraldSurfaceDark)
                        .border(1.dp, EmeraldBorderDark, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = group.initials,
                        style = MaterialTheme.typography.titleSmall,
                        color = AccentEmeraldLight
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${group.entries.size} payment${if (group.entries.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatMoney(group.totalAllocated),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontSize = 16.5.sp
                    ),
                    color = AccentEmeraldLight
                )
                Text(
                    text = "$sharePct% of total",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        ObsidianProgressBar(
            progress = shareOfTotal.coerceAtLeast(0.05f),
            color = AccentEmerald,
            trackColor = ObsidianBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (group.totalLinkedSpent > 0.0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Linked Spent: ${formatMoney(group.totalLinkedSpent)} ($spentPct%)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = "Left: ${formatMoney(group.remaining)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = if (group.remaining >= 0.0) AccentEmeraldLight else AccentRose
                )
            }
        } else {
            Text(
                text = "Latest: ${formatDate(group.latestDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun ActivityItemRow(item: ActivityItem) {
    val isIncome = item.type == "INCOME"
    val catStyle = if (isIncome) STYLE_INCOME else categoryVisualStyle(item.category)
    val amountColor = if (isIncome) AccentEmeraldLight else AccentRose

    ObsidianCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(Shape14)
                    .background(catStyle.containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = catStyle.icon,
                    contentDescription = item.type,
                    tint = catStyle.color,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.category} • ${formatDate(item.date)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = (if (isIncome) "+ " else "- ") + formatMoney(item.amount),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = 15.sp
                ),
                color = amountColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun BudgetsView(
    uiState: FinanceUiState,
    listState: LazyListState = rememberLazyListState(),
    onEditBudget: (Budget) -> Unit,
    onDeleteBudget: (Budget) -> Unit
) {
    var viewMode by remember { mutableIntStateOf(0) } // 0 = By Person, 1 = All Entries
    var searchQuery by remember { mutableStateOf("") }
    var debouncedSearchQuery by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf("Amount (Highest)") }
    var expandedSortDropdown by remember { mutableStateOf(false) }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotBlank()) delay(120L)
        debouncedSearchQuery = searchQuery
    }

    val sortOptions = remember {
        listOf("Amount (Highest)", "Amount (Lowest)", "Date (Newest)", "Date (Oldest)", "Name (A-Z)")
    }

    val allPersonGroups = uiState.personBudgetGroups

    val filteredPersonGroups by produceState(
        initialValue = allPersonGroups,
        allPersonGroups,
        debouncedSearchQuery,
        sortBy
    ) {
        value = withContext(Dispatchers.Default) {
            val query = debouncedSearchQuery
            val filtered = if (query.isBlank()) {
                allPersonGroups
            } else {
                allPersonGroups.filter { group ->
                    group.displayName.contains(query, ignoreCase = true) ||
                        group.rawVariants.any { it.contains(query, ignoreCase = true) } ||
                        group.entries.any { bp ->
                            bp.budget.notes.contains(query, ignoreCase = true) ||
                                bp.budget.amount.toString().contains(query, ignoreCase = true)
                        }
                }
            }
            if (sortBy == "Amount (Highest)") {
                filtered
            } else {
                filtered.sortedWith { a, b ->
                    when (sortBy) {
                        "Date (Newest)" -> b.latestDate.compareTo(a.latestDate)
                        "Date (Oldest)" -> a.latestDate.compareTo(b.latestDate)
                        "Amount (Lowest)" -> a.totalAllocated.compareTo(b.totalAllocated)
                        "Name (A-Z)" -> a.displayName.compareTo(b.displayName, ignoreCase = true)
                        else -> b.totalAllocated.compareTo(a.totalAllocated)
                    }
                }
            }
        }
    }

    val filteredAndSortedBudgetProgress by produceState(
        initialValue = if (viewMode == 0) emptyList() else uiState.budgetProgressList,
        uiState.budgetProgressList,
        debouncedSearchQuery,
        sortBy,
        viewMode
    ) {
        value = if (viewMode == 0) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                val query = debouncedSearchQuery
                uiState.budgetProgressList.filter { progress ->
                    val b = progress.budget
                    query.isBlank() ||
                        b.senderName.contains(query, ignoreCase = true) ||
                        b.notes.contains(query, ignoreCase = true) ||
                        b.budgetType.contains(query, ignoreCase = true) ||
                        b.amount.toString().contains(query, ignoreCase = true)
                }.sortedWith { a, b ->
                    val primaryComp = when (sortBy) {
                        "Date (Newest)" -> b.budget.date.compareTo(a.budget.date)
                        "Date (Oldest)" -> a.budget.date.compareTo(b.budget.date)
                        "Amount (Highest)" -> b.budget.amount.compareTo(a.budget.amount)
                        "Amount (Lowest)" -> a.budget.amount.compareTo(b.budget.amount)
                        "Name (A-Z)" -> a.budget.senderName.compareTo(b.budget.senderName, ignoreCase = true)
                        else -> b.budget.date.compareTo(a.budget.date)
                    }
                    if (primaryComp != 0) primaryComp else b.budget.id.compareTo(a.budget.id)
                }
            }
        }
    }

    val expenseCountByBudgetId = uiState.expenseCountByBudgetId
    val totalAllocatedBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF0A241C),
                Color(0xFF0D1D1E)
            )
        )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Allocated Budgets",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 31.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Smart person-wise totals & individual payment entries",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // Total Allocated Emerald Summary Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, EmeraldBorderDark),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(totalAllocatedBrush)
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total Allocated",
                                style = MaterialTheme.typography.titleMedium,
                                color = AccentEmeraldLight
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "${allPersonGroups.size} people • ${uiState.budgets.size} entries",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = formatMoney(uiState.totalBudget),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Segmented Toggle: By Person vs All Entries
        item {
            ObsidianSegmentedToggle(
                options = listOf(
                    "By Person (${allPersonGroups.size})" to null,
                    "All Entries (${uiState.budgets.size})" to null
                ),
                selectedIndex = viewMode,
                onSelect = { viewMode = it },
                activeColor = AccentEmerald,
                tagPrefix = "budgets_mode"
            )
        }

        // Search & Sort Bar
        item {
            ObsidianSearchAndSortBar(
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                placeholder = "Search sender, ...",
                sortBy = sortBy,
                sortOptions = sortOptions,
                expandedSort = expandedSortDropdown,
                onExpandedSortChange = { expandedSortDropdown = it },
                onSortSelected = { sortBy = it },
                searchTag = "budgets_search_input",
                sortButtonTag = "budgets_sort_button",
                sortDropdownTag = "budgets_sort_dropdown",
                sortItemTagPrefix = "budgets_sort_item"
            )
        }

        if (viewMode == 0) {
            if (filteredPersonGroups.isEmpty()) {
                item { EmptyBudgetsCard(searchQuery.isBlank()) }
            } else {
                val totalAllocatedAll = uiState.totalBudget.coerceAtLeast(1.0)
                items(
                    items = filteredPersonGroups,
                    key = { it.displayName },
                    contentType = { "person_budget_group" }
                ) { group ->
                    PersonBudgetGroupCard(
                        group = group,
                        shareRatio = (group.totalAllocated / totalAllocatedAll).toFloat().coerceIn(0f, 1f),
                        expenseCountByBudgetId = expenseCountByBudgetId,
                        onEditBudget = onEditBudget,
                        onDeleteBudget = onDeleteBudget
                    )
                }
            }
        } else {
            if (filteredAndSortedBudgetProgress.isEmpty()) {
                item { EmptyBudgetsCard(searchQuery.isBlank()) }
            } else {
                items(
                    items = filteredAndSortedBudgetProgress,
                    key = { it.budget.id },
                    contentType = { "budget_detail" }
                ) { progress ->
                    BudgetDetailCard(
                        progress = progress,
                        onEdit = { onEditBudget(progress.budget) },
                        onDelete = { onDeleteBudget(progress.budget) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(110.dp)) }
    }
}

@Composable
private fun EmptyBudgetsCard(noSearchQuery: Boolean) {
    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(32.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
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
                        contentDescription = "Empty Budgets",
                        modifier = Modifier.size(28.dp),
                        tint = AccentEmeraldLight
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (noSearchQuery) "No Budgets Logged Yet" else "No Matching Budgets",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (noSearchQuery) "Tap the '+' button to log your first budget block." else "Try adjusting your search query or sort order.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PersonBudgetGroupCard(
    group: PersonBudgetGroup,
    shareRatio: Float,
    expenseCountByBudgetId: Map<Int, Int>,
    onEditBudget: (Budget) -> Unit,
    onDeleteBudget: (Budget) -> Unit
) {
    var expanded by remember(group.displayName) { mutableStateOf(false) }
    val spentPct = (group.spentRatio * 100).toInt()

    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("person_budget_card_${group.displayName.lowercase()}"),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(18.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(EmeraldSurfaceDark)
                        .border(1.dp, EmeraldBorderDark, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = group.initials,
                        style = MaterialTheme.typography.titleSmall,
                        color = AccentEmeraldLight
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.5.sp),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${group.entries.size} payment${if (group.entries.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatMoney(group.totalAllocated),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontSize = 20.sp
                        ),
                        color = AccentEmeraldLight
                    )
                    if (group.totalLinkedSpent > 0.0) {
                        Text(
                            text = "Spent: ${formatMoney(group.totalLinkedSpent)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Toggle payments",
                    tint = TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        ObsidianProgressBar(
            progress = shareRatio.coerceAtLeast(0.06f),
            color = AccentEmerald,
            trackColor = ObsidianBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (expanded) "Hide individual payments" else "Show individual payments",
                style = MaterialTheme.typography.bodySmall,
                color = AccentSky,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 2.dp)
            )
            Text(
                text = "Latest: ${formatDate(group.latestDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ObsidianBorder)
                )

                // Linked Spent & Remaining Summary
                if (group.totalLinkedSpent > 0.0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Linked Spent (${group.linkedExpenseCount})",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${formatMoney(group.totalLinkedSpent)} ($spentPct%)",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                color = TextPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Remaining",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formatMoney(group.remaining),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                color = if (group.remaining >= 0.0) AccentEmeraldLight else AccentRose
                            )
                        }
                    }
                }

                // Smart-grouped entries info box when multiple spelling variants were merged
                if (group.rawVariants.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianSurfaceInner,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Smart-grouped entries: ${group.rawVariants.joinToString(" • ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                // Individual Payment Cards
                group.entries.forEach { bp ->
                    val b = bp.budget
                    val isProf = b.budgetType.equals("Professional", ignoreCase = true)
                    val linkedCount = expenseCountByBudgetId[b.id] ?: 0

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianSurfaceInner,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("budget_entry_row_${b.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = formatDate(b.date),
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isProf) IndigoSurfaceDark else SkySurfaceDark,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isProf) IndigoBorderDark else SkyBorderDark
                                        )
                                    ) {
                                        Text(
                                            text = if (isProf) "Pro" else "Per",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                            color = if (isProf) AccentIndigoLight else AccentSky,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                if (b.notes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = b.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (bp.totalSpent > 0.0) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "Linked spent: ${formatMoney(bp.totalSpent)}" + if (linkedCount > 0) " ($linkedCount)" else "",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = AccentAmber
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatMoney(b.amount),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontSize = 15.5.sp
                                    ),
                                    color = AccentEmeraldLight
                                )
                                IconButton(
                                    onClick = { onEditBudget(b) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("edit_budget_button_${b.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit Allocation",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteBudget(b) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("delete_budget_button_${b.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete Allocation",
                                        tint = AccentRose,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BudgetDetailCard(progress: BudgetProgress, onEdit: () -> Unit, onDelete: () -> Unit) {
    val budget = progress.budget
    var expanded by remember { mutableStateOf(false) }
    val isProf = budget.budgetType.equals("Professional", ignoreCase = true)

    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("budget_detail_card_${budget.id}"),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = { expanded = !expanded }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = budget.senderName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isProf) IndigoSurfaceDark else SkySurfaceDark,
                        border = BorderStroke(1.dp, if (isProf) IndigoBorderDark else SkyBorderDark)
                    ) {
                        Text(
                            text = if (isProf) "Pro" else "Per",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isProf) AccentIndigoLight else AccentSky,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatDate(budget.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatMoney(budget.amount),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                    color = AccentEmeraldLight
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Show details",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        ObsidianProgressBar(
            progress = progress.progress,
            color = if (progress.progress > 0.9f) RoseRed else EmeraldGreen,
            trackColor = ObsidianBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
        )

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 14.dp)) {
                if (budget.notes.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Filled.Notes,
                            contentDescription = "Notes",
                            tint = AccentSky,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = budget.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianSurfaceInner)
                        .border(1.dp, ObsidianBorderSubtle, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Total spent", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            text = formatMoney(progress.totalSpent),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                            color = TextPrimary
                        )
                    }
                    Column {
                        Text("Remaining", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            text = formatMoney(progress.remainingAmount),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                            color = if (progress.remainingAmount >= 0) AccentEmeraldLight else AccentRose
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Spent %", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            text = "${(progress.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                            color = if (progress.progress > 0.9f) AccentRose else AccentEmeraldLight
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.testTag("edit_budget_button_${budget.id}")
                    ) {
                        Icon(imageVector = Icons.Filled.Edit, contentDescription = "Edit", tint = TextPrimary, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit", color = TextPrimary)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    OutlinedButton(
                        onClick = onDelete,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentRose),
                        modifier = Modifier.testTag("delete_budget_button_${budget.id}")
                    ) {
                        Icon(imageVector = Icons.Filled.Delete, contentDescription = "Delete", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete")
                    }
                }
            }
        }
    }
}
