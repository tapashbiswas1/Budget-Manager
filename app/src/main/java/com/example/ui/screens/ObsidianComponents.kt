package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.BudgetProgress
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldLight
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentPink
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AmberSurfaceDark
import com.example.ui.theme.EmeraldBorderDark
import com.example.ui.theme.EmeraldSurfaceDark
import com.example.ui.theme.IndigoSurfaceDark
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianNavActivePill
import com.example.ui.theme.ObsidianNavBar
import com.example.ui.theme.ObsidianNavBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceInner
import com.example.ui.theme.RoseSurfaceDark
import com.example.ui.theme.SkyBorderDark
import com.example.ui.theme.SkySurfaceDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

// Pre-allocated common shapes and border strokes to avoid per-item allocations during 120Hz scroll
internal val Shape14 = RoundedCornerShape(14.dp)
internal val Shape16 = RoundedCornerShape(16.dp)
internal val Shape18 = RoundedCornerShape(18.dp)
internal val Shape20 = RoundedCornerShape(20.dp)
internal val Shape22 = RoundedCornerShape(22.dp)
internal val Shape24 = RoundedCornerShape(24.dp)
internal val Shape28 = RoundedCornerShape(28.dp)
internal val ShapePill = RoundedCornerShape(50)

private val BorderObsidian1dp = BorderStroke(1.dp, ObsidianBorder)
private val BorderEmerald1dp = BorderStroke(1.dp, EmeraldBorderDark)
private val BorderSky1dp = BorderStroke(1.dp, SkyBorderDark)
private val BorderNavBar1dp = BorderStroke(1.dp, ObsidianNavBorder)

// Visual styling for expense categories (distinct vibrant dark-mode colors + icons)
@Immutable
data class CategoryVisualStyle(
    val icon: ImageVector,
    val color: Color,
    val containerColor: Color
)

private val STYLE_PETROL = CategoryVisualStyle(
    icon = Icons.Filled.LocalGasStation,
    color = Color(0xFF818CF8),
    containerColor = Color(0xFF1A1F3D)
)
private val STYLE_ACCOMMODATION = CategoryVisualStyle(
    icon = Icons.Filled.Hotel,
    color = AccentSky,
    containerColor = Color(0xFF102438)
)
private val STYLE_GROCERY = CategoryVisualStyle(
    icon = Icons.Filled.ShoppingCart,
    color = AccentAmber,
    containerColor = AmberSurfaceDark
)
private val STYLE_HOUSEHOLD = CategoryVisualStyle(
    icon = Icons.Filled.Home,
    color = AccentRose,
    containerColor = RoseSurfaceDark
)
private val STYLE_PAYMENT = CategoryVisualStyle(
    icon = Icons.Filled.Payments,
    color = AccentEmeraldLight,
    containerColor = EmeraldSurfaceDark
)
private val STYLE_TRAVEL = CategoryVisualStyle(
    icon = Icons.Filled.DirectionsCar,
    color = AccentPink,
    containerColor = Color(0xFF2B1328)
)
private val STYLE_FOOD = CategoryVisualStyle(
    icon = Icons.Filled.Restaurant,
    color = AccentViolet,
    containerColor = Color(0xFF211738)
)
private val STYLE_SUPPLY = CategoryVisualStyle(
    icon = Icons.Filled.Inventory2,
    color = AccentBlue,
    containerColor = Color(0xFF15243C)
)
private val STYLE_DEFAULT = CategoryVisualStyle(
    icon = Icons.Filled.Category,
    color = AccentIndigo,
    containerColor = IndigoSurfaceDark
)

fun categoryVisualStyle(category: String): CategoryVisualStyle {
    return when (category.trim().lowercase()) {
        "petrol", "fuel", "diesel" -> STYLE_PETROL
        "accomodation", "accommodation", "hotel", "stay", "rent", "lodge" -> STYLE_ACCOMMODATION
        "grocery", "groceries", "vegetables", "market" -> STYLE_GROCERY
        "household", "home", "utilities" -> STYLE_HOUSEHOLD
        "payment", "payments", "transfer", "salary" -> STYLE_PAYMENT
        "travel", "transport", "cab", "bus", "train" -> STYLE_TRAVEL
        "food & dining", "food", "dining", "snacks", "tea", "meals" -> STYLE_FOOD
        "supply", "supplies", "materials", "hardware", "equipment" -> STYLE_SUPPLY
        else -> STYLE_DEFAULT
    }
}

val ObsidianChartColors = listOf(
    Color(0xFF7C7BFF), // Periwinkle Indigo
    Color(0xFF38BDF8), // Sky Blue
    Color(0xFFFACC15), // Warm Gold
    Color(0xFFFB7185), // Coral Rose
    Color(0xFF34D399), // Mint Emerald
    Color(0xFFF472B6), // Vibrant Pink
    Color(0xFFA78BFA), // Soft Violet
    Color(0xFF60A5FA)  // Bright Blue
)

fun categoryAccentColor(category: String, fallbackIndex: Int = 0): Color {
    return when (category.trim().lowercase()) {
        "petrol", "fuel", "diesel" -> Color(0xFF7C7BFF)
        "accomodation", "accommodation", "hotel", "stay", "rent" -> Color(0xFF38BDF8)
        "grocery", "groceries", "vegetables", "market" -> Color(0xFFFACC15)
        "household", "home", "utilities" -> Color(0xFFFB7185)
        "payment", "payments", "transfer" -> Color(0xFF34D399)
        "travel", "transport" -> Color(0xFFF472B6)
        "food & dining", "food", "dining" -> Color(0xFFA78BFA)
        "supply", "supplies", "materials" -> Color(0xFF60A5FA)
        else -> ObsidianChartColors[fallbackIndex % ObsidianChartColors.size]
    }
}

@Composable
fun ObsidianAmbientBackground(
    accentGlow: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val glowHeight = minOf(size.height, 360.dp.toPx())
                val glowSize = Size(size.width, glowHeight)
                val radialBrush = Brush.radialGradient(
                    colors = listOf(
                        accentGlow.copy(alpha = 0.22f),
                        accentGlow.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.72f, glowHeight * 0.14f),
                    radius = size.width * 0.95f
                )
                onDrawBehind {
                    drawRect(color = ObsidianBg)
                    // Bound alpha-blended ambient glow to the top region where it is visible,
                    // avoiding full-screen pixel overdraw on the scrolling list area.
                    drawRect(brush = radialBrush, size = glowSize)
                }
            }
    )
}

@Composable
fun HeroWaveDecorations(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val c1Color = tint.copy(alpha = 0.08f)
                val c2Color = tint.copy(alpha = 0.06f)
                val c3Color = tint.copy(alpha = 0.09f)
                val r1 = size.height * 0.85f
                val r2 = size.height * 1.18f
                val r3 = size.height * 0.55f
                val center1 = Offset(size.width * 0.92f, size.height * 0.15f)
                val center2 = Offset(size.width * 0.96f, size.height * 0.18f)
                val center3 = Offset(size.width * 0.12f, size.height * 0.95f)
                onDrawBehind {
                    drawCircle(color = c1Color, radius = r1, center = center1)
                    drawCircle(color = c2Color, radius = r2, center = center2)
                    drawCircle(color = c3Color, radius = r3, center = center3)
                }
            }
    )
}

@Composable
fun ObsidianProgressBar(
    progress: Float,
    color: Color,
    trackColor: Color = ObsidianBorder,
    modifier: Modifier = Modifier
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .clip(CircleShape)
            .drawBehind {
                val corner = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                    color = trackColor,
                    cornerRadius = corner
                )
                if (clampedProgress > 0f) {
                    val fillWidth = (size.width * clampedProgress).coerceAtLeast(size.height.coerceAtMost(size.width))
                    drawRoundRect(
                        color = color,
                        size = Size(fillWidth, size.height),
                        cornerRadius = corner
                    )
                }
            }
    )
}

@Composable
fun ObsidianTopBar(
    title: String,
    dotColor: Color,
    onUploadClick: () -> Unit,
    onDownloadClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Upload button (dark emerald tinted rounded square)
            Surface(
                onClick = onUploadClick,
                shape = Shape14,
                color = EmeraldSurfaceDark,
                border = BorderEmerald1dp,
                modifier = Modifier
                    .size(46.dp)
                    .testTag("btn_top_upload")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.CloudUpload,
                        contentDescription = "Upload to Google Sheet",
                        tint = AccentEmeraldLight,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Download button (dark sky-blue tinted rounded square)
            Surface(
                onClick = onDownloadClick,
                shape = Shape14,
                color = SkySurfaceDark,
                border = BorderSky1dp,
                modifier = Modifier
                    .size(46.dp)
                    .testTag("btn_top_download")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.CloudDownload,
                        contentDescription = "Download from Google Sheet",
                        tint = AccentSky,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

private data class ObsidianNavItem(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val OBSIDIAN_NAV_ITEMS = listOf(
    ObsidianNavItem(AppTab.Dashboard, "Home", Icons.Filled.GridView, Icons.Outlined.GridView, "nav_dashboard"),
    ObsidianNavItem(AppTab.Budgets, "Budgets", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_budgets"),
    ObsidianNavItem(AppTab.Expenses, "Expenses", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_expenses"),
    ObsidianNavItem(AppTab.Salary, "Salary", Icons.Filled.Payments, Icons.Outlined.Payments, "nav_salary"),
    ObsidianNavItem(AppTab.Surveyor, "Surveyor", Icons.Filled.Engineering, Icons.Outlined.Engineering, "nav_surveyor"),
    ObsidianNavItem(AppTab.Reports, "Reports", Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_reports")
)

private val ACTIVE_PILL_BRUSH = Brush.verticalGradient(
    colors = listOf(
        ObsidianNavActivePill,
        Color(0xFF13223D)
    )
)
private val ACTIVE_PILL_BORDER_COLOR = AccentSky.copy(alpha = 0.22f)
private val NAV_BAR_BG_COLOR = ObsidianNavBar.copy(alpha = 0.96f)

@Composable
fun ObsidianFloatingBottomBar(
    currentTab: AppTab,
    onTabSelected: (AppTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = Shape28,
            color = NAV_BAR_BG_COLOR,
            border = BorderNavBar1dp,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OBSIDIAN_NAV_ITEMS.forEach { item ->
                    val selected = currentTab == item.tab
                    val pillModifier = if (selected) {
                        Modifier
                            .clip(Shape20)
                            .background(ACTIVE_PILL_BRUSH)
                            .border(1.dp, ACTIVE_PILL_BORDER_COLOR, Shape20)
                    } else {
                        Modifier.clip(Shape20)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .then(pillModifier)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onTabSelected(item.tab) }
                            )
                            .testTag(item.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = if (selected) AccentSky else TextSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                                ),
                                color = if (selected) TextPrimary else TextSecondary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ObsidianBrandBadge(
    text: String,
    accentColor: Color,
    containerColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(ShapePill)
            .background(containerColor)
            .border(1.dp, borderColor, ShapePill)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            color = accentColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun ObsidianCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    containerColor: Color = ObsidianSurface,
    borderColor: Color = ObsidianBorder,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = when (cornerRadius) {
        18.dp -> Shape18
        20.dp -> Shape20
        22.dp -> Shape22
        24.dp -> Shape24
        else -> remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    }

    val baseModifier = modifier
        .clip(shape)
        .background(containerColor)
        .border(1.dp, borderColor, shape)
    val interactiveModifier = if (onClick != null) {
        baseModifier.clickable(onClick = onClick)
    } else {
        baseModifier
    }

    Column(
        modifier = interactiveModifier.padding(contentPadding),
        content = content
    )
}

@Composable
fun ObsidianSegmentedToggle(
    options: List<Pair<String, ImageVector?>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    activeColor: Color,
    modifier: Modifier = Modifier,
    tagPrefix: String = "segment"
) {
    Surface(
        shape = Shape20,
        color = ObsidianSurfaceInner,
        border = BorderObsidian1dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEachIndexed { index, (label, icon) ->
                val selected = selectedIndex == index
                Surface(
                    onClick = { onSelect(index) },
                    shape = Shape16,
                    color = if (selected) activeColor else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("${tagPrefix}_$index")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) Color.White else TextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.5.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                            ),
                            color = if (selected) Color.White else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun obsidianTextFieldColors(accentColor: Color = AccentSky): TextFieldColors {
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ObsidianSurfaceInner,
        unfocusedContainerColor = ObsidianSurfaceInner,
        disabledContainerColor = ObsidianSurfaceInner,
        focusedBorderColor = accentColor,
        unfocusedBorderColor = ObsidianBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = accentColor,
        unfocusedLabelColor = TextSecondary,
        focusedPlaceholderColor = TextMuted,
        unfocusedPlaceholderColor = TextMuted,
        focusedLeadingIconColor = accentColor,
        unfocusedLeadingIconColor = accentColor,
        focusedTrailingIconColor = TextSecondary,
        unfocusedTrailingIconColor = TextSecondary,
        cursorColor = accentColor
    )
}

@Composable
fun ObsidianSearchAndSortBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    placeholder: String,
    sortBy: String,
    sortOptions: List<String>,
    expandedSort: Boolean,
    onExpandedSortChange: (Boolean) -> Unit,
    onSortSelected: (String) -> Unit,
    searchTag: String,
    sortButtonTag: String,
    sortDropdownTag: String,
    sortItemTagPrefix: String
) {
    val sortShortLabel = when (sortBy) {
        "Amount (Highest)" -> "Amount ↓"
        "Amount (Lowest)" -> "Amount ↑"
        "Date (Newest)" -> "Date"
        "Date (Oldest)" -> "Date ↑"
        "Name (A-Z)" -> "Name"
        else -> sortBy.substringBefore(" ")
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text(
                    text = placeholder,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = TextMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search",
                    tint = AccentSky,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear search",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            modifier = Modifier
                .weight(1.45f)
                .testTag(searchTag),
            singleLine = true,
            shape = Shape18,
            colors = obsidianTextFieldColors(AccentSky)
        )

        Box(modifier = Modifier.weight(0.75f)) {
            Surface(
                onClick = { onExpandedSortChange(true) },
                shape = Shape18,
                color = ObsidianSurfaceInner,
                border = BorderObsidian1dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag(sortButtonTag)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Sort,
                        contentDescription = null,
                        tint = AccentSky,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = sortShortLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            DropdownMenu(
                expanded = expandedSort,
                onDismissRequest = { onExpandedSortChange(false) },
                containerColor = ObsidianSurfaceElevated,
                modifier = Modifier.testTag(sortDropdownTag)
            ) {
                sortOptions.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                color = if (option == sortBy) AccentSky else TextPrimary
                            )
                        },
                        onClick = {
                            onSortSelected(option)
                            onExpandedSortChange(false)
                        },
                        modifier = Modifier.testTag("${sortItemTagPrefix}_$option")
                    )
                }
            }
        }
    }
}

// Smart person-wise grouping for Budgets (matches screenshots' "By Person" & Dashboard Budget Allocation Progress)
@Immutable
data class PersonBudgetGroup(
    val displayName: String,
    val initials: String,
    val rawVariants: List<String>,
    val entries: List<BudgetProgress>,
    val totalAllocated: Double,
    val totalLinkedSpent: Double,
    val linkedExpenseCount: Int,
    val latestDate: Long
) {
    val remaining: Double get() = totalAllocated - totalLinkedSpent
    val spentRatio: Float get() = if (totalAllocated > 0.0) (totalLinkedSpent / totalAllocated).toFloat().coerceIn(0f, 1f) else 0f
}

private val NON_ALPHANUM_REGEX = Regex("[^a-z0-9]")
private val WHITESPACE_REGEX = Regex("\\s+")

private fun normalizePersonKey(name: String): String {
    return name.lowercase().replace(NON_ALPHANUM_REGEX, "")
}

private fun levenshteinDistance(a: String, b: String): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length
    if (kotlin.math.abs(a.length - b.length) > 2) return 3
    val prev = IntArray(b.length + 1) { it }
    val curr = IntArray(b.length + 1)
    for (i in 1..a.length) {
        curr[0] = i
        for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            curr[j] = minOf(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
        }
        System.arraycopy(curr, 0, prev, 0, b.length + 1)
    }
    return prev[b.length]
}

private fun toTitleCaseName(raw: String): String {
    return raw.trim()
        .split(WHITESPACE_REGEX)
        .filter { it.isNotBlank() }
        .joinToString(" ") { word ->
            word.lowercase().replaceFirstChar { it.uppercase() }
        }
}

private fun computeInitials(name: String): String {
    val parts = name.trim().split(WHITESPACE_REGEX).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

fun buildPersonBudgetGroups(
    budgetProgressList: List<BudgetProgress>,
    expenses: List<com.example.data.Expense>
): List<PersonBudgetGroup> {
    if (budgetProgressList.isEmpty()) return emptyList()

    val clusters = mutableListOf<MutableList<BudgetProgress>>()
    val clusterKeys = mutableListOf<String>()

    for (bp in budgetProgressList) {
        val key = normalizePersonKey(bp.budget.senderName)
        var matchedIndex = -1
        for (idx in clusterKeys.indices) {
            val existingKey = clusterKeys[idx]
            if (key == existingKey ||
                (key.length >= 6 && existingKey.length >= 6 && levenshteinDistance(key, existingKey) <= 2)
            ) {
                matchedIndex = idx
                break
            }
        }
        if (matchedIndex >= 0) {
            clusters[matchedIndex].add(bp)
        } else {
            clusters.add(mutableListOf(bp))
            clusterKeys.add(key)
        }
    }

    val expenseCountByBudgetId = expenses.filter { it.budgetId != null }.groupingBy { it.budgetId!! }.eachCount()

    return clusters.map { groupEntries ->
        val sortedEntries = groupEntries.sortedWith(compareByDescending<BudgetProgress> { it.budget.date }.thenByDescending { it.budget.id })
        val rawNames = groupEntries.map { it.budget.senderName.trim() }.filter { it.isNotBlank() }
        // Pick the most frequent spelling as display name
        val canonicalRaw = rawNames.groupingBy { it.uppercase() }.eachCount().maxByOrNull { it.value }?.key
            ?: sortedEntries.first().budget.senderName
        val displayName = toTitleCaseName(canonicalRaw)
        val distinctVariants = rawNames.map { it.uppercase() }.distinct()
        val totalAllocated = groupEntries.sumOf { it.budget.amount }
        val totalLinkedSpent = groupEntries.sumOf { it.totalSpent }
        val linkedCount = groupEntries.sumOf { expenseCountByBudgetId[it.budget.id] ?: 0 }
        val latestDate = groupEntries.maxOfOrNull { it.budget.date } ?: 0L

        PersonBudgetGroup(
            displayName = displayName,
            initials = computeInitials(displayName),
            rawVariants = distinctVariants,
            entries = sortedEntries,
            totalAllocated = totalAllocated,
            totalLinkedSpent = totalLinkedSpent,
            linkedExpenseCount = linkedCount,
            latestDate = latestDate
        )
    }.sortedByDescending { it.totalAllocated }
}
