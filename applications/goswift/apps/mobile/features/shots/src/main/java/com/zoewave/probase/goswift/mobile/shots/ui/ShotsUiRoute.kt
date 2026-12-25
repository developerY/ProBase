package com.zoewave.probase.goswift.mobile.shots.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.zoewave.probase.goswift.data.caffeine.AdvisorySummaryResult
import com.zoewave.probase.goswift.data.caffeine.TelemetryPoint
import kotlinx.coroutines.delay

private const val ESTIMATE_REFRESH_MILLIS = 30_000L

@Composable
fun ShotsUiRoute(
    viewModel: ShotsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Caffeine decays continuously: re-evaluate on resume, then regularly while visible
    LaunchedEffect(lifecycleOwner, viewModel) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                viewModel.refreshEstimate()
                delay(ESTIMATE_REFRESH_MILLIS)
            }
        }
    }

    ShotsUiScreen(
        uiState = uiState,
        onLogDose = { mg, source, isPlanned, offsetMinutes ->
            viewModel.onEvent(
                ShotsUiEvent.LogShot(
                    mg = mg,
                    sourceName = source,
                    isPlanned = isPlanned,
                    offsetMinutes = offsetMinutes
                )
            )
            val prefix = if (isPlanned) "Scheduled" else "Logged"
            Toast.makeText(context, "$prefix ${mg}mg ($source)", Toast.LENGTH_SHORT).show()
        },
        onDeleteDose = { id ->
            viewModel.onEvent(ShotsUiEvent.DeleteShot(id))
            Toast.makeText(context, "Deleted caffeine entry", Toast.LENGTH_SHORT).show()
        }
    )
}

@Composable
fun ShotsUiScreen(
    uiState: ShotsUiState = ShotsUiState.Loading,
    onLogMicrodose: (() -> Unit)? = null,
    onLogDose: (mg: Int, sourceName: String, isPlanned: Boolean, offsetMinutes: Long) -> Unit = { _, _, _, _ ->
        onLogMicrodose?.invoke()
    },
    onDeleteDose: (String) -> Unit = {}
) {
    if (uiState is ShotsUiState.Loading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Color(0xFFFF6F61))
        }
        return
    }

    val success = uiState as ShotsUiState.Success
    var searchQuery by remember { mutableStateOf("") }
    var isTodayExpanded by remember { mutableStateOf(true) }
    var isYesterdayExpanded by remember { mutableStateOf(false) }
    var isEarlierExpanded by remember { mutableStateOf(false) }
    var showAddDoseDialog by remember { mutableStateOf(false) }

    if (showAddDoseDialog) {
        LogCaffeineDialog(
            defaultMicrodoseMg = success.microdoseQuantumMg,
            onDismiss = { showAddDoseDialog = false },
            onConfirm = { mg, source, isPlanned, offsetMinutes ->
                onLogDose(mg, source, isPlanned, offsetMinutes)
                showAddDoseDialog = false
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "GoSwift Schedule",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = Color(0xFFFF6F61).copy(alpha = 0.2f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "TIMELINE & DECAY PROJECTION",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFF6F61),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${success.dailyConsumedMg.toInt()} / ${success.dailyLimitMg.toInt()} mg",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            // 2. 24-Hour Decay Curve Card
            if (success.timelineSeries.isNotEmpty()) {
                DecaySparklineCard(
                    points = success.timelineSeries,
                    dailyLimitMg = success.dailyLimitMg,
                    currentRemainingMg = success.estimatedRemainingMg
                )
            }

            // 3. Trend Advisory Card
            if (success.advisoryResult != null && success.advisoryResult !is AdvisorySummaryResult.DisabledByUser) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            when (val res = success.advisoryResult) {
                                is AdvisorySummaryResult.Available -> {
                                    Text(
                                        text = "Trend Advisory",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = res.summaryText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                is AdvisorySummaryResult.FallbackDeterministic -> {
                                    Text(
                                        text = "On-Device Trend Summary",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = res.summaryText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                AdvisorySummaryResult.DisabledByUser -> Unit
                            }
                        }
                    }
                }
            }

            // 4. Search Bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.weight(1f),
                        decorationBox = { innerTextField ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search logs by drink, mg, or status...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            innerTextField()
                        }
                    )
                }
            }

            if (success.shots.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            Icons.Default.LocalCafe,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "No doses recorded yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Log an espresso, coffee, tea, or microdose to track your clearance timeline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = { showAddDoseDialog = true }) {
                            Text("Log Caffeine")
                        }
                    }
                }
            } else {
                fun filterItems(items: List<DoseCardItem>): List<DoseCardItem> = items.filter { dose ->
                    searchQuery.isEmpty() ||
                        dose.title.contains(searchQuery, ignoreCase = true) ||
                        dose.description.contains(searchQuery, ignoreCase = true) ||
                        dose.doseType.contains(searchQuery, ignoreCase = true) ||
                        dose.doseCategory.contains(searchQuery, ignoreCase = true)
                }

                val filteredTodayItems = remember(success.todayGroup?.items, searchQuery) {
                    filterItems(success.todayGroup?.items.orEmpty())
                }
                val filteredYesterdayItems = remember(success.yesterdayItems, searchQuery) {
                    filterItems(success.yesterdayItems)
                }
                val filteredEarlierItems = remember(success.earlierItems, searchQuery) {
                    filterItems(success.earlierItems)
                }

                if (success.todayGroup != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { isTodayExpanded = !isTodayExpanded }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(8.dp).background(Color(0xFFFF6F61), CircleShape))
                                Text(
                                    success.todayGroup.dateLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "${success.todayGroup.totalMg} mg",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontFamily = FontFamily.Monospace
                                )
                                Icon(
                                    imageVector = if (isTodayExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = if (isTodayExpanded) "Collapse Today" else "Expand Today",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (isTodayExpanded) {
                            if (filteredTodayItems.isEmpty()) {
                                Text(
                                    text = "No entries matching filter",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                filteredTodayItems.forEach { dose ->
                                    DoseCard(
                                        dose = dose,
                                        onDelete = { onDeleteDose(dose.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredYesterdayItems.isNotEmpty()) {
                    ExpandableHistorySection(
                        title = "Yesterday",
                        subtitle = success.yesterdaySummaryText,
                        icon = Icons.Default.CalendarMonth,
                        expanded = isYesterdayExpanded,
                        onToggle = { isYesterdayExpanded = !isYesterdayExpanded },
                        items = filteredYesterdayItems,
                        onDeleteDose = onDeleteDose
                    )
                }

                if (filteredEarlierItems.isNotEmpty()) {
                    ExpandableHistorySection(
                        title = "Earlier History",
                        subtitle = "${filteredEarlierItems.size} logs",
                        icon = Icons.Default.History,
                        expanded = isEarlierExpanded || (success.todayGroup == null && filteredYesterdayItems.isEmpty()),
                        onToggle = { isEarlierExpanded = !isEarlierExpanded },
                        items = filteredEarlierItems,
                        onDeleteDose = onDeleteDose
                    )
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }

        FloatingActionButton(
            onClick = {
                if (onLogMicrodose != null) {
                    onLogMicrodose()
                } else {
                    showAddDoseDialog = true
                }
            },
            containerColor = Color(0xFFFF6F61),
            contentColor = Color(0xFF101418),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .size(60.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Log Dose", modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun DecaySparklineCard(
    points: List<TelemetryPoint>,
    dailyLimitMg: Double,
    currentRemainingMg: Double
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "24H CLEARANCE CURVE (-12H TO +12H)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Now: ${String.format(java.util.Locale.US, "%.1f", currentRemainingMg)} mg",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            val maxY = maxOf(
                dailyLimitMg * 0.6,
                points.maxOfOrNull { it.estimatedRemainingMg } ?: 100.0,
                60.0
            )
            val pastColor = Color(0xFFFF6F61)
            val futureColor = MaterialTheme.colorScheme.secondary
            val axisColor = MaterialTheme.colorScheme.outlineVariant

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
            ) {
                if (points.size < 2) return@Canvas
                val stepX = size.width / (points.size - 1).toFloat()
                val midX = size.width / 2f

                // Baseline & "Now" vertical marker
                drawLine(
                    color = axisColor,
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = axisColor,
                    start = Offset(midX, 0f),
                    end = Offset(midX, size.height),
                    strokeWidth = 1.dp.toPx()
                )

                val pastPath = Path()
                val futurePath = Path()
                var startedFuture = false

                points.forEachIndexed { idx, pt ->
                    val x = idx * stepX
                    val ratio = (pt.estimatedRemainingMg / maxY).coerceIn(0.0, 1.0).toFloat()
                    val y = size.height - (ratio * (size.height - 8.dp.toPx()))
                    if (!pt.includesPlanned) {
                        if (idx == 0) pastPath.moveTo(x, y) else pastPath.lineTo(x, y)
                    } else {
                        if (!startedFuture) {
                            if (idx > 0) {
                                val prev = points[idx - 1]
                                val prevRatio = (prev.estimatedRemainingMg / maxY).coerceIn(0.0, 1.0).toFloat()
                                val prevY = size.height - (prevRatio * (size.height - 8.dp.toPx()))
                                futurePath.moveTo((idx - 1) * stepX, prevY)
                                futurePath.lineTo(x, y)
                            } else {
                                futurePath.moveTo(x, y)
                            }
                            startedFuture = true
                        } else {
                            futurePath.lineTo(x, y)
                        }
                    }
                }

                drawPath(
                    path = pastPath,
                    color = pastColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
                if (startedFuture) {
                    drawPath(
                        path = futurePath,
                        color = futureColor,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("-12h Logged", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Now", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                Text("+12h Projected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
private fun ExpandableHistorySection(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    items: List<DoseCardItem>,
    onDeleteDose: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Column {
                        Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items.forEach { dose ->
                        DoseCard(
                            dose = dose,
                            onDelete = { onDeleteDose(dose.id) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LogCaffeineDialog(
    defaultMicrodoseMg: Int,
    onDismiss: () -> Unit,
    onConfirm: (mg: Int, sourceName: String, isPlanned: Boolean, offsetMinutes: Long) -> Unit
) {
    var mgText by remember { mutableStateOf("63") }
    var sourceName by remember { mutableStateOf("Espresso") }
    var isPlanned by remember { mutableStateOf(false) }

    val presets = listOf(
        "Microdose" to defaultMicrodoseMg,
        "Green Tea" to 35,
        "Espresso" to 63,
        "Coffee" to 95,
        "Energy Drink" to 160
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Caffeine Intake") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (label, presetMg) ->
                        AssistChip(
                            onClick = {
                                sourceName = label
                                mgText = presetMg.toString()
                            },
                            label = { Text("$label (${presetMg}mg)") }
                        )
                    }
                }

                OutlinedTextField(
                    value = sourceName,
                    onValueChange = { sourceName = it.take(40) },
                    label = { Text("Beverage / Source") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = mgText,
                    onValueChange = { raw -> mgText = raw.filter { it.isDigit() }.take(3) },
                    label = { Text("Caffeine Amount (mg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !isPlanned,
                        onClick = { isPlanned = false },
                        label = { Text("Log Now") }
                    )
                    FilterChip(
                        selected = isPlanned,
                        onClick = { isPlanned = true },
                        label = { Text("Plan (+2h)") }
                    )
                }
            }
        },
        confirmButton = {
            val parsedMg = mgText.toIntOrNull() ?: 0
            Button(
                onClick = {
                    if (parsedMg in 1..600) {
                        onConfirm(
                            parsedMg,
                            sourceName.ifBlank { "Custom Dose" },
                            isPlanned,
                            if (isPlanned) 120L else 0L
                        )
                    }
                },
                enabled = parsedMg in 1..600
            ) {
                Text(if (isPlanned) "Schedule" else "Log")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun DoseCard(
    dose: DoseCardItem,
    onDelete: (() -> Unit)? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = Color(dose.accentColorHex).copy(alpha = 0.2f),
                        shape = CircleShape,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            val icon = when (dose.iconType) {
                                "bolt" -> Icons.Default.Bolt
                                "sun" -> Icons.Default.WbSunny
                                else -> Icons.Default.LocalCafe
                            }
                            Icon(icon, contentDescription = null, tint = Color(dose.accentColorHex), modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        dose.doseType,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(dose.accentColorHex),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "• ${dose.doseCategory}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        dose.time,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace
                    )
                    if (onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete ${dose.title}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        dose.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        dose.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    "${dose.amountMg}mg",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
