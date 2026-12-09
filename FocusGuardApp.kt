package com.focusguard.app.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusguard.app.data.AppUsageItem
import com.focusguard.app.data.BlockRepository
import com.focusguard.app.data.BlockSchedule
import com.focusguard.app.util.PermissionHelper
import com.focusguard.app.util.UsageTracker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusGuardApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val repository = remember { BlockRepository(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var hasUsagePerm by remember { mutableStateOf(PermissionHelper.hasUsageStatsPermission(context)) }
    var hasAccessibilityPerm by remember { mutableStateOf(PermissionHelper.isAccessibilityEnabled(context)) }
    var usageList by remember { mutableStateOf<List<AppUsageItem>>(emptyList()) }
    var schedules by remember { mutableStateOf(repository.getSchedules()) }
    var showAddDialog by remember { mutableStateOf(false) }

    fun refreshData() {
        hasUsagePerm = PermissionHelper.hasUsageStatsPermission(context)
        hasAccessibilityPerm = PermissionHelper.isAccessibilityEnabled(context)
        if (hasUsagePerm) {
            usageList = UsageTracker.getTodayUsage(context)
        }
        schedules = repository.getSchedules()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshData()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("FocusGuard", fontWeight = FontWeight.Bold) }
            )
        },
        floatingActionButton = {
            if (selectedTab == 1) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Schedule")
                }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.BarChart, contentDescription = null) },
                    label = { Text("Screen Time") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.Schedule, contentDescription = null) },
                    label = { Text("Block Schedules") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            if (!hasUsagePerm) {
                PermissionBanner(
                    title = "Enable Usage Access",
                    subtitle = "Required to monitor daily screen time.",
                    onClick = { PermissionHelper.openUsageAccessSettings(context) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (!hasAccessibilityPerm) {
                PermissionBanner(
                    title = "Enable App Blocker Service",
                    subtitle = "In Settings → Apps → FocusGuard → ⋮ → Allow restricted settings, then turn on Accessibility.",
                    onClick = { PermissionHelper.openAccessibilitySettings(context) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (selectedTab == 0) {
                ScreenTimeTab(usageList = usageList)
            } else {
                SchedulesTab(
                    schedules = schedules,
                    onToggle = { schedule, enabled ->
                        repository.addOrUpdateSchedule(schedule.copy(isEnabled = enabled))
                        schedules = repository.getSchedules()
                    },
                    onDelete = { id ->
                        repository.deleteSchedule(id)
                        schedules = repository.getSchedules()
                    }
                )
            }
        }
    }

    if (showAddDialog) {
        AddScheduleDialog(
            onDismiss = { showAddDialog = false },
            onSave = { newSchedule ->
                repository.addOrUpdateSchedule(newSchedule)
                schedules = repository.getSchedules()
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun PermissionBanner(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF7C2D12)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = Color(0xFFFED7AA), fontSize = 12.sp)
        }
    }
}

@Composable
private fun ScreenTimeTab(usageList: List<AppUsageItem>) {
    val totalMillis = usageList.sumOf { it.totalTimeMillis }
    val maxMillis = usageList.firstOrNull()?.totalTimeMillis?.coerceAtLeast(1L) ?: 1L

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Today's Total Screen Time", fontSize = 13.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = UsageTracker.formatDuration(totalMillis),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        items(usageList) { item ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(item.appName, fontWeight = FontWeight.Medium)
                    Text(UsageTracker.formatDuration(item.totalTimeMillis), color = Color.Gray)
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (item.totalTimeMillis.toFloat() / maxMillis.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
            }
        }
    }
}

@Composable
private fun SchedulesTab(
    schedules: List<BlockSchedule>,
    onToggle: (BlockSchedule, Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    if (schedules.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No block schedules yet. Tap + to create one.", color = Color.Gray)
        }
        return
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)
    ) {
        items(schedules, key = { it.id }) { schedule ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(schedule.label, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(schedule.formattedTimeRange(), color = Color(0xFF38BDF8), fontSize = 14.sp)
                        Text(
                            "${schedule.targetPackages.size} app(s) blocked",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = schedule.isEnabled,
                        onCheckedChange = { onToggle(schedule, it) }
                    )
                    IconButton(onClick = { onDelete(schedule.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444))
                    }
                }
            }
        }
    }
}

@Composable
private fun AddScheduleDialog(
    onDismiss: () -> Unit,
    onSave: (BlockSchedule) -> Unit
) {
    val context = LocalContext.current
    val installedApps = remember { UsageTracker.getLaunchableApps(context) }

    var label by remember { mutableStateOf("Study / Focus Block") }
    var startHour by remember { mutableIntStateOf(21) }
    var startMinute by remember { mutableIntStateOf(0) }
    var endHour by remember { mutableIntStateOf(7) }
    var endMinute by remember { mutableIntStateOf(0) }
    var selectedPackages by remember { mutableStateOf(setOf<String>()) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredApps = installedApps.filter {
        it.appName.contains(searchQuery, ignoreCase = true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Block Schedule") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Rule Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(context, { _, h, m ->
                                startHour = h; startMinute = m
                            }, startHour, startMinute, true).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(String.format("Start %02d:%02d", startHour, startMinute))
                    }
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(context, { _, h, m ->
                                endHour = h; endMinute = m
                            }, endHour, endMinute, true).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(String.format("End %02d:%02d", endHour, endMinute))
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search apps to block (${selectedPackages.size} selected)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyColumn(modifier = Modifier.height(200.dp)) {
                    items(filteredApps) { app ->
                        val checked = app.packageName in selectedPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedPackages = if (checked) {
                                        selectedPackages - app.packageName
                                    } else {
                                        selectedPackages + app.packageName
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(app.appName, fontSize = 14.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = label.isNotBlank() && selectedPackages.isNotEmpty(),
                onClick = {
                    onSave(
                        BlockSchedule(
                            label = label.trim(),
                            startHour = startHour,
                            startMinute = startMinute,
                            endHour = endHour,
                            endMinute = endMinute,
                            targetPackages = selectedPackages
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
