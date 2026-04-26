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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale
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
    val focusManager = LocalFocusManager.current
    var inputText by remember { mutableStateOf("") }
    var pendingActiveFrom by remember { mutableStateOf<LocalDate?>(null) }
    var pendingDeadline by remember { mutableStateOf<LocalDate?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
            Surface(
                modifier = Modifier.imePadding(),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
                Column {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        thickness = 1.dp,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Custom column container — replaces OutlinedTextField (task 4.1)
                        val borderColor = if (isFocused)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.outlineVariant
                        val borderWidth = if (isFocused) 2.dp else 1.dp

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .semantics(mergeDescendants = true) { }
                                .border(borderWidth, borderColor, RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            val hasDates = pendingActiveFrom != null || pendingDeadline != null
                            // Row 1: text input + inline calendar icon when no dates (task 4.3)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicTextField(
                                    value = inputText,
                                    onValueChange = { inputText = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .onFocusChanged { isFocused = it.isFocused },
                                    decorationBox = { innerTextField ->
                                        Box(contentAlignment = Alignment.CenterStart) {
                                            if (inputText.isEmpty()) {
                                                Text(
                                                    text = "Add a task...",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            innerTextField()
                                        }
                                    },
                                )
                                // Calendar icon inline when no dates are set
                                if (!hasDates) {
                                    IconButton(
                                        onClick = { showDatePicker = true },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarToday,
                                            contentDescription = "Set date",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                            // Row 2: metadata row — only shown when dates are set (task 4.4)
                            if (hasDates) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    DateChip(
                                        activeFrom = pendingActiveFrom,
                                        deadline = pendingDeadline,
                                        onClick = { showDatePicker = true },
                                    )
                                    IconButton(
                                        onClick = { showDatePicker = true },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarToday,
                                            contentDescription = "Set date",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }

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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { focusManager.clearFocus() })
                },
        ) {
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
// Date chip — pill-shaped, shown in the metadata row below the text input
// Redesigned per task 4.5: primaryFixed background, icon + label, pill shape
// ---------------------------------------------------------------------------

@Composable
internal fun DateChip(
    activeFrom: LocalDate?,
    deadline: LocalDate?,
    onClick: () -> Unit,
) {
    // Task 11.1: same-date collapse; Task 2.4: updated label variants; Task 1.2: formatDate
    val label = when {
        activeFrom != null && deadline != null && activeFrom == deadline ->
            "Active & due ${formatDate(activeFrom)}"
        activeFrom != null && deadline != null ->
            "Active from ${formatDate(activeFrom)} · Due ${formatDate(deadline)}"
        activeFrom != null -> "Active from ${formatDate(activeFrom)}"
        deadline != null -> "Due ${formatDate(deadline)}"
        else -> ""
    }
    Row(
        modifier = Modifier
            .border(1.dp, MaterialTheme.colorScheme.primaryFixedDim, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primaryFixed)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Default.DateRange,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryFixedVariant,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryFixedVariant,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------
// Task card — bordered surface with date metadata line
// ---------------------------------------------------------------------------

@Composable
fun TodoItemCard(item: TodoItem, onComplete: () -> Unit) {
    // Task 6.1: Urgency variables
    val today = LocalDate.now()
    val isUrgent = item.deadline != null && !item.deadline.isAfter(today)
    val isDueTomorrow = item.deadline != null && item.deadline == today.plusDays(1)

    val outlineColor = MaterialTheme.colorScheme.outline
    // Task 6.2: Three-way colour for "Due: <date>" text
    val deadlineColor = when {
        isUrgent -> MaterialTheme.colorScheme.error
        isDueTomorrow -> MaterialTheme.colorScheme.tertiary
        else -> outlineColor
    }
    // Task 6.3 test hook: semantic testTag encoding the active urgency tier.
    // Allows tests to assert which colour tier is applied without pixel comparison.
    val urgencyTag: String? = when {
        isUrgent -> "deadline-urgency-error"
        isDueTomorrow -> "deadline-urgency-tertiary"
        item.deadline != null -> "deadline-urgency-normal"
        else -> null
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

                val hasActiveFrom = item.activeFrom != null
                val hasDeadline = item.deadline != null
                if (hasActiveFrom || hasDeadline) {
                    Spacer(modifier = Modifier.height(2.dp))

                    // Task 11.2: same-date collapse
                    if (hasActiveFrom && hasDeadline && item.activeFrom == item.deadline) {
                        Text(
                            text = "Active & due: ${formatDate(item.activeFrom!!)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = deadlineColor,
                            modifier = urgencyTag?.let { Modifier.semantics { testTag = it } }
                                ?: Modifier,
                        )
                    } else {
                        // Task 2.1: "Active from:" label; Task 1.2: formatDate
                        // Task 6.2: deadline text uses urgency colour via AnnotatedString
                        val annotatedMeta = buildAnnotatedString {
                            item.activeFrom?.let {
                                withStyle(SpanStyle(color = outlineColor)) {
                                    append("Active from: ${formatDate(it)}")
                                }
                            }
                            if (hasActiveFrom && hasDeadline) {
                                withStyle(SpanStyle(color = outlineColor)) { append(" · ") }
                            }
                            item.deadline?.let { dl ->
                                withStyle(SpanStyle(color = deadlineColor)) {
                                    append("Due: ${formatDate(dl)}")
                                }
                            }
                        }
                        Text(
                            text = annotatedMeta,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = urgencyTag?.let { Modifier.semantics { testTag = it } }
                                ?: Modifier,
                        )
                    }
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

    // Which card is active: true = ACTIVE FROM, false = DEADLINE
    var editingAppearDate by remember { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {

            // ── Sheet title ───────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Schedule Task",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // ── Header cards ──────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Task 2.2: "APPEAR DATE" → "ACTIVE FROM"
                // Task 1.2: formatDate replaces inline DateTimeFormatter.ofPattern("MMM d")
                DateHeaderCard(
                    label = "ACTIVE FROM",
                    subtitle = "When task becomes visible",
                    value = selectedActiveFrom?.let { formatDate(it) },
                    isActive = editingAppearDate,
                    modifier = Modifier.weight(1f),
                    onClick = { editingAppearDate = true },
                )
                DateHeaderCard(
                    label = "DEADLINE",
                    subtitle = "When task is strictly due",
                    value = selectedDeadline?.let { formatDate(it) },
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
                // Task 4.1: disable back-chevron when already at current month
                IconButton(
                    onClick = { displayMonth = displayMonth.minusMonths(1) },
                    enabled = displayMonth > YearMonth.now(),
                ) {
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

            // ── Calendar grid (day-of-week headers now inside CalendarGrid) ──
            CalendarGrid(
                yearMonth = displayMonth,
                selectedActiveFrom = selectedActiveFrom,
                selectedDeadline = selectedDeadline,
                onDayClick = { day ->
                    if (editingAppearDate) {
                        // Task 9.1: deselect appear date on re-tap
                        if (day == selectedActiveFrom) {
                            selectedActiveFrom = null
                            // Stay in appear mode — do NOT auto-advance
                        } else {
                            // Task 3.3: guard — reject activeFrom after deadline
                            if (selectedDeadline == null || !day.isAfter(selectedDeadline)) {
                                selectedActiveFrom = day
                                // 2.1 — auto-advance to deadline mode only on first selection
                                if (selectedDeadline == null) {
                                    editingAppearDate = false
                                }
                            }
                        }
                    } else {
                        // Task 9.1: deselect deadline on re-tap
                        if (day == selectedDeadline) {
                            selectedDeadline = null
                            // Stay in deadline mode
                        } else {
                            // Task 3.1: guard — reject deadline before activeFrom
                            if (selectedActiveFrom == null || !day.isBefore(selectedActiveFrom)) {
                                selectedDeadline = day
                            }
                        }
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
// Header card for ACTIVE FROM / DEADLINE selection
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
    val topBarColor = if (isActive) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent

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
                text = value ?: "Not set",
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
// Day-of-week headers are now rendered inside this composable (Task 5.1)
// ---------------------------------------------------------------------------

@Composable
internal fun CalendarGrid(
    yearMonth: YearMonth,
    selectedActiveFrom: LocalDate?,
    selectedDeadline: LocalDate?,
    onDayClick: (LocalDate) -> Unit,
) {
    val today = LocalDate.now() // 1.1 — today guard for past-date blocking
    val firstDayOfMonth = yearMonth.atDay(1)
    val daysInMonth = yearMonth.lengthOfMonth()

    // Task 5.1-5.2: Locale-aware first day of week and startOffset
    val firstDayOfWeek: DayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek
    val startOffset = (firstDayOfMonth.dayOfWeek.value - firstDayOfWeek.value + 7) % 7

    // Task 5.1: Build locale-aware day-of-week header labels cycling from firstDayOfWeek
    val dayHeaders = (0 until 7).map { i ->
        val dow = DayOfWeek.of(((firstDayOfWeek.value - 1 + i) % 7) + 1)
        dow.getDisplayName(java.time.format.TextStyle.NARROW, Locale.getDefault())
    }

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
    // 3.1 — Fixed colour token (was primaryContainer) and renamed to rangeColor
    val rangeColor = MaterialTheme.colorScheme.primaryFixedDim.copy(alpha = 0.3f)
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
        // Task 5.1: Locale-aware day-of-week header row
        Row(modifier = Modifier.fillMaxWidth()) {
            dayHeaders.forEach { label ->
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
                        val isPast = date.isBefore(today) // 1.2 — past-day flag
                        val isAppear = date == selectedActiveFrom
                        val isDeadline = date == selectedDeadline
                        // Task 10.1: same-date indicator
                        val isBoth = isAppear && isDeadline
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
                            // Range background fill — no rounding on middle cells (3.4)
                            if (isInRange) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                        .background(rangeColor),
                                )
                            }
                            // Range-start: right half only — the date circle provides the visual cap
                            if (isRangeStart && !isRangeEnd) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .fillMaxWidth(0.5f)
                                        .height(36.dp)
                                        .background(rangeColor),
                                )
                            }
                            // Range-end: left half only — the date circle provides the visual cap
                            if (isRangeEnd && !isRangeStart) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .fillMaxWidth(0.5f)
                                        .height(36.dp)
                                        .background(rangeColor),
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
                                            isAppear -> Modifier.background(primary, CircleShape)
                                            isDeadline && !isBoth -> Modifier.background(
                                                MaterialTheme.colorScheme.surfaceContainerLowest,
                                                CircleShape,
                                            )
                                            else -> Modifier
                                        }
                                    )
                                    .clip(CircleShape)
                                    .clickable { if (!isPast) onDayClick(date) }, // 1.4 — guard
                                contentAlignment = Alignment.Center,
                            ) {
                                // 3b.2 — Canvas dashed circle for deadline (replaces solid border)
                                // Task 10.2: now guarded by !isBoth
                                if (isDeadline && !isBoth) {
                                    Canvas(modifier = Modifier.size(36.dp)) {
                                        val strokePx = 1.5.dp.toPx()
                                        val radius = (size.minDimension / 2) - strokePx / 2
                                        drawCircle(
                                            color = primary,
                                            radius = radius,
                                            style = Stroke(
                                                width = strokePx,
                                                pathEffect = PathEffect.dashPathEffect(
                                                    floatArrayOf(6f, 4f)
                                                ),
                                            ),
                                        )
                                    }
                                }
                                // Task 10.2: inner dashed onPrimary ring when both dates coincide
                                if (isBoth) {
                                    Canvas(modifier = Modifier.size(36.dp)) {
                                        val strokePx = 1.5.dp.toPx()
                                        val radius = (size.minDimension / 2) - 4.dp.toPx()
                                        drawCircle(
                                            color = onPrimary,
                                            radius = radius,
                                            style = Stroke(
                                                width = strokePx,
                                                pathEffect = PathEffect.dashPathEffect(
                                                    floatArrayOf(6f, 4f)
                                                ),
                                            ),
                                        )
                                    }
                                }
                                // 3b.3 — Text centred on top of Canvas
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = when {
                                        isPast -> onSurface.copy(alpha = 0.30f) // 1.3 — dimmed
                                        isAppear -> onPrimary
                                        isDeadline -> primary
                                        else -> onSurface
                                    },
                                    fontWeight = if (isAppear || isDeadline) FontWeight.SemiBold
                                    else FontWeight.Normal,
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
