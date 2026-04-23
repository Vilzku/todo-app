package com.vilzku.todoapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.vilzku.todoapp.data.TodoItem
import com.vilzku.todoapp.ui.HistoryScreen
import com.vilzku.todoapp.ui.TodoViewModel
import com.vilzku.todoapp.ui.theme.TODOAppTheme
import com.vilzku.todoapp.worker.SelfHealingWorker
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    private val viewModel: TodoViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* permission result handled silently for MVP */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        requestNotificationPermissionIfNeeded()
        scheduleSelfHealingWorker()

        setContent {
            TODOAppTheme {
                var showHistory by remember { mutableStateOf(false) }

                if (showHistory) {
                    val doneTasks by viewModel.doneTasksFlow.collectAsState()
                    HistoryScreen(
                        doneTasks = doneTasks,
                        onBack = { showHistory = false },
                    )
                } else {
                    TodoApp(
                        viewModel = viewModel,
                        onOpenHistory = { showHistory = true },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.syncNotifications()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun scheduleSelfHealingWorker() {
        val request = PeriodicWorkRequestBuilder<SelfHealingWorker>(2, TimeUnit.HOURS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            SelfHealingWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}

// ---------------------------------------------------------------------------
// Production entry point — wires ViewModel state into the pure composable
// ---------------------------------------------------------------------------

@Composable
fun TodoApp(viewModel: TodoViewModel, onOpenHistory: () -> Unit = {}) {
    val activeTodos by viewModel.activeTodos.collectAsState()
    val scheduledTodos by viewModel.scheduledTodos.collectAsState()
    TodoAppContent(
        activeTodos = activeTodos,
        scheduledTodos = scheduledTodos,
        onAddTask = { text, activeFrom, deadline -> viewModel.addTask(text, activeFrom, deadline) },
        onCompleteTask = { viewModel.completeTask(it) },
        onOpenHistory = onOpenHistory,
    )
}

// ---------------------------------------------------------------------------
// Pure composable — no ViewModel dependency, fully testable
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TodoAppContent(
    activeTodos: List<TodoItem>,
    scheduledTodos: List<TodoItem> = emptyList(),
    onAddTask: (String, LocalDate?, LocalDate?) -> Unit,
    onCompleteTask: (TodoItem) -> Unit,
    onOpenHistory: () -> Unit = {},
) {
    var inputText by remember { mutableStateOf("") }
    var pendingActiveFrom by remember { mutableStateOf<LocalDate?>(null) }
    var pendingDeadline by remember { mutableStateOf<LocalDate?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Todo",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Open history",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
                Column {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        thickness = 1.dp,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Pill-shaped text field with date chip (leading) and calendar icon (trailing)
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("Add a task...") },
                            singleLine = true,
                            shape = RoundedCornerShape(50),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            ),
                            modifier = Modifier.weight(1f),
                            leadingIcon = if (pendingActiveFrom != null || pendingDeadline != null) {
                                {
                                    DateChip(
                                        activeFrom = pendingActiveFrom,
                                        deadline = pendingDeadline,
                                        onClick = { showDatePicker = true },
                                    )
                                }
                            } else null,
                            trailingIcon = {
                                IconButton(
                                    onClick = { showDatePicker = true },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarToday,
                                        contentDescription = "Set date",
                                        tint = if (pendingActiveFrom != null || pendingDeadline != null)
                                            MaterialTheme.colorScheme.primary
                                        else
                                            MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            },
                        )
                        // Circular filled add button
                        FilledIconButton(
                            onClick = {
                                if (inputText.isNotBlank()) {
                                    onAddTask(inputText.trim(), pendingActiveFrom, pendingDeadline)
                                    inputText = ""
                                    pendingActiveFrom = null
                                    pendingDeadline = null
                                }
                            },
                            modifier = Modifier.size(48.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add task")
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        val hasContent = activeTodos.isNotEmpty() || scheduledTodos.isNotEmpty()
        if (!hasContent) {
            Text(
                text = "No active tasks. Add one below!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 16.dp),
            ) {
                // Active section header — shown only when list is non-empty
                if (activeTodos.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Active")
                    }
                    items(activeTodos, key = { it.id }) { item ->
                        TodoItemCard(
                            item = item,
                            onComplete = { onCompleteTask(item) },
                        )
                    }
                }

                // Upcoming section header — shown only when list is non-empty
                if (scheduledTodos.isNotEmpty()) {
                    item {
                        if (activeTodos.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        SectionHeader(title = "Upcoming")
                    }
                    items(scheduledTodos, key = { "scheduled_${it.id}" }) { item ->
                        TodoItemCard(
                            item = item,
                            onComplete = { onCompleteTask(item) },
                        )
                    }
                }
            }
        }
    }

    // DatePickerSheet bottom sheet
    if (showDatePicker) {
        DatePickerSheet(
            initialActiveFrom = pendingActiveFrom,
            initialDeadline = pendingDeadline,
            onDismiss = { showDatePicker = false },
            onConfirm = { activeFrom, deadline ->
                pendingActiveFrom = activeFrom
                pendingDeadline = deadline
                showDatePicker = false
            },
        )
    }
}

// ---------------------------------------------------------------------------
// Section header label
// ---------------------------------------------------------------------------

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(vertical = 4.dp),
    )
}

// ---------------------------------------------------------------------------
// Date chip shown as leading element in the input bar
// ---------------------------------------------------------------------------

@Composable
private fun DateChip(
    activeFrom: LocalDate?,
    deadline: LocalDate?,
    onClick: () -> Unit,
) {
    val formatter = DateTimeFormatter.ofPattern("MMM d")
    val label = when {
        activeFrom != null && deadline != null ->
            "${activeFrom.format(formatter)}–${deadline.format(formatter)}"
        activeFrom != null -> activeFrom.format(formatter)
        deadline != null -> "Due ${deadline.format(formatter)}"
        else -> ""
    }
    Box(
        modifier = Modifier
            .padding(start = 8.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------
// Task card — bordered surface with date metadata line
// ---------------------------------------------------------------------------

@Composable
fun TodoItemCard(item: TodoItem, onComplete: () -> Unit) {
    val formatter = DateTimeFormatter.ofPattern("MMM d")
    val dateMeta = buildString {
        item.activeFrom?.let { append("Appear: ${it.format(formatter)}") }
        item.deadline?.let { deadline ->
            if (isNotEmpty()) append(" · ")
            append("Due: ${deadline.format(formatter)}")
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (dateMeta.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = dateMeta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            }
            IconButton(onClick = onComplete) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "Complete task",
                    tint = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// DatePickerSheet — ModalBottomSheet with custom month-grid calendar
// Matches the Stitch design: two header cards, 7-column grid,
// filled-circle for appear date, dashed-border circle for deadline,
// tinted row fill between them.
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerSheet(
    initialActiveFrom: LocalDate? = null,
    initialDeadline: LocalDate? = null,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate?, LocalDate?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var displayMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedActiveFrom by remember { mutableStateOf(initialActiveFrom) }
    var selectedDeadline by remember { mutableStateOf(initialDeadline) }

    // Which card is active: true = APPEAR DATE, false = DEADLINE
    var editingAppearDate by remember { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {

            // ── Header cards ──────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DateHeaderCard(
                    label = "APPEAR DATE",
                    subtitle = "When task becomes visible",
                    value = selectedActiveFrom?.format(DateTimeFormatter.ofPattern("MMM d")),
                    isActive = editingAppearDate,
                    modifier = Modifier.weight(1f),
                    onClick = { editingAppearDate = true },
                )
                DateHeaderCard(
                    label = "DEADLINE",
                    subtitle = "When task is strictly due",
                    value = selectedDeadline?.format(DateTimeFormatter.ofPattern("MMM d")),
                    isActive = !editingAppearDate,
                    modifier = Modifier.weight(1f),
                    onClick = { editingAppearDate = false },
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // ── Month navigation ──────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { displayMonth = displayMonth.minusMonths(1) }) {
                    Icon(
                        Icons.Default.ChevronLeft,
                        contentDescription = "Previous month",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = displayMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(onClick = { displayMonth = displayMonth.plusMonths(1) }) {
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = "Next month",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // ── Day-of-week headers ───────────────────────────────────────
            val dayLabels = listOf("S", "M", "T", "W", "T", "F", "S")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                dayLabels.forEach { label ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // ── Calendar grid ─────────────────────────────────────────────
            CalendarGrid(
                yearMonth = displayMonth,
                selectedActiveFrom = selectedActiveFrom,
                selectedDeadline = selectedDeadline,
                onDayClick = { day ->
                    if (editingAppearDate) {
                        selectedActiveFrom = day
                    } else {
                        selectedDeadline = day
                    }
                },
            )

            // ── Footer buttons ────────────────────────────────────────────
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = {
                        selectedActiveFrom = null
                        selectedDeadline = null
                    }
                ) {
                    Text(
                        "Clear Dates",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                androidx.compose.material3.Button(
                    onClick = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            onConfirm(selectedActiveFrom, selectedDeadline)
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text("Confirm Schedule")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Header card for APPEAR DATE / DEADLINE selection
// ---------------------------------------------------------------------------

@Composable
private fun DateHeaderCard(
    label: String,
    subtitle: String,
    value: String?,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val borderColor = if (isActive)
        MaterialTheme.colorScheme.primary
    else
        MaterialTheme.colorScheme.outlineVariant
    val borderWidth = if (isActive) 2.dp else 1.dp
    val labelColor = if (isActive)
        MaterialTheme.colorScheme.primary
    else
        MaterialTheme.colorScheme.onSurfaceVariant
    val topBarColor = if (isActive) MaterialTheme.colorScheme.primary else Color.Transparent

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .border(
                BorderStroke(borderWidth, borderColor),
                RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onClick)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        // Active indicator bar at the top
        if (isActive) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(topBarColor, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)),
            )
        }
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                letterSpacing = 0.5.sp,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value ?: "Select...",
                style = MaterialTheme.typography.titleMedium,
                color = if (value != null) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Calendar grid — 7-column layout with range highlighting
// ---------------------------------------------------------------------------

@Composable
private fun CalendarGrid(
    yearMonth: YearMonth,
    selectedActiveFrom: LocalDate?,
    selectedDeadline: LocalDate?,
    onDayClick: (LocalDate) -> Unit,
) {
    val firstDayOfMonth = yearMonth.atDay(1)
    val daysInMonth = yearMonth.lengthOfMonth()
    // DayOfWeek Sunday = 7 in ISO, but we want Sunday = 0
    val startOffset = (firstDayOfMonth.dayOfWeek.value % 7)

    // Determine the range for highlighting
    val rangeStart = when {
        selectedActiveFrom != null && selectedDeadline != null ->
            if (selectedActiveFrom <= selectedDeadline) selectedActiveFrom else selectedDeadline
        else -> null
    }
    val rangeEnd = when {
        selectedActiveFrom != null && selectedDeadline != null ->
            if (selectedActiveFrom <= selectedDeadline) selectedDeadline else selectedActiveFrom
        else -> null
    }

    val primary = MaterialTheme.colorScheme.primary
    val primaryFixedDim = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
    val surface = MaterialTheme.colorScheme.surfaceContainerLowest
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    val totalCells = startOffset + daysInMonth
    val rows = (totalCells + 6) / 7

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                for (col in 0 until 7) {
                    val cellIndex = row * 7 + col
                    val dayNum = cellIndex - startOffset + 1

                    if (dayNum < 1 || dayNum > daysInMonth) {
                        Box(modifier = Modifier.weight(1f).height(44.dp))
                    } else {
                        val date = yearMonth.atDay(dayNum)
                        val isAppear = date == selectedActiveFrom
                        val isDeadline = date == selectedDeadline
                        val isInRange = rangeStart != null && rangeEnd != null &&
                            date > rangeStart && date < rangeEnd
                        val isRangeStart = date == rangeStart && rangeEnd != null
                        val isRangeEnd = date == rangeEnd && rangeStart != null

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            // Range background fill — rectangular strip for middle cells
                            if (isInRange) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                        .background(primaryFixedDim),
                                )
                            }
                            // Range-start: fill right half only, with a rounded-right cap
                            if (isRangeStart && !isRangeEnd) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .fillMaxWidth(0.5f)
                                        .height(36.dp)
                                        .background(primaryFixedDim),
                                )
                            }
                            // Range-end: fill left half only, with a rounded-left cap
                            if (isRangeEnd && !isRangeStart) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .fillMaxWidth(0.5f)
                                        .height(36.dp)
                                        .background(primaryFixedDim),
                                )
                            }
                            // Single-day range (start == end): no strip needed
                            if (isRangeStart && isRangeEnd) {
                                // nothing — the circle itself is sufficient
                            }

                            // Day cell circle
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .then(
                                        when {
                                            isAppear -> Modifier
                                                .background(primary, CircleShape)
                                            isDeadline -> Modifier
                                                .border(
                                                    BorderStroke(
                                                        width = 1.5.dp,
                                                        color = primary,
                                                    ),
                                                    CircleShape,
                                                )
                                            else -> Modifier
                                        }
                                    )
                                    .clip(CircleShape)
                                    .clickable { onDayClick(date) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = when {
                                        isAppear -> onPrimary
                                        isDeadline -> primary
                                        else -> onSurface
                                    },
                                    fontWeight = if (isAppear || isDeadline) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))
}
