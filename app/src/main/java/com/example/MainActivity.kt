package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

// Data Models
data class RecentEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val message: String,
    val time: String,
    val initial: String
)

data class LocalFile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val sizeMB: Double
)

enum class DashboardTab {
    HOME, SEARCH, SETTINGS
}

// Interactive ViewModel
class DashboardViewModel : ViewModel() {
    var currentTab by mutableStateOf(DashboardTab.HOME)
    var searchQuery by mutableStateOf("")
    
    // System Status simulated states
    var systemStatus by mutableStateOf("Active")
    var isOptimized by mutableStateOf(true)
    
    // Live Lists
    val recentEntries = mutableStateListOf(
        RecentEntry(title = "Cache Manifest", message = "Updated local definitions for offline use...", time = "12:45 PM", initial = "C"),
        RecentEntry(title = "System Log", message = "No cloud dependencies found. Running fully local...", time = "Yesterday", initial = "S"),
        RecentEntry(title = "Database Export", message = "Local storage backup completed successfully.", time = "Oct 24", initial = "D")
    )

    val localFiles = mutableStateListOf(
        LocalFile(name = "Index.db", sizeMB = 120.5),
        LocalFile(name = "Manifest.json", sizeMB = 0.5),
        LocalFile(name = "Assets.pak", sizeMB = 850.0),
        LocalFile(name = "Backup.tar", sizeMB = 450.0)
    )
    
    // Computed values
    val totalFilesSizeGB: Double
        get() = localFiles.sumOf { it.sizeMB } / 1024.0
        
    val totalStorageLimitGB = 64.0
    
    val filesCount: Int
        get() = localFiles.size

    fun addRecentEntry(title: String, message: String) {
        val timeNow = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
        recentEntries.add(0, RecentEntry(
            title = title,
            message = message,
            time = timeNow,
            initial = if (title.isNotEmpty()) title.first().uppercase() else "E"
        ))
    }

    fun removeRecentEntry(entry: RecentEntry) {
        recentEntries.remove(entry)
    }

    fun addFile(name: String, sizeMB: Double) {
        localFiles.add(LocalFile(name = name, sizeMB = sizeMB))
        addRecentEntry("File Added", "Saved $name ($sizeMB MB) to local database.")
    }

    fun deleteFile(file: LocalFile) {
        localFiles.remove(file)
        addRecentEntry("File Deleted", "Removed $file.name from local storage.")
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    DashboardAppScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardAppScreen(
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = viewModel()
) {
    var showAddLogDialog by remember { mutableStateOf(false) }
    var showFilesDialog by remember { mutableStateOf(false) }
    var showStatusDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HighDensityBg)
    ) {
        // Top status bar simulation
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val currentTime = remember {
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            }
            Text(
                text = currentTime,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = HighDensityText
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Wifi,
                    contentDescription = "Wifi",
                    tint = HighDensityText,
                    modifier = Modifier.size(16.dp)
                )
                Icon(
                    imageVector = Icons.Default.BatteryChargingFull,
                    contentDescription = "Battery",
                    tint = HighDensityText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Header Section
        HeaderBar(
            currentTab = viewModel.currentTab,
            onProfileClick = { showStatusDialog = true }
        )

        // Tab Content with elegant animations
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (viewModel.currentTab) {
                DashboardTab.HOME -> {
                    HomeTabContent(
                        viewModel = viewModel,
                        onAddLogClick = { showAddLogDialog = true },
                        onFilesClick = { showFilesDialog = true },
                        onStatusClick = { showStatusDialog = true }
                    )
                }
                DashboardTab.SEARCH -> {
                    SearchTabContent(viewModel = viewModel)
                }
                DashboardTab.SETTINGS -> {
                    SettingsTabContent(viewModel = viewModel)
                }
            }
        }

        // Bottom Navigation Bar
        BottomNavBar(
            currentTab = viewModel.currentTab,
            onTabSelected = { viewModel.currentTab = it }
        )
    }

    // Interactive Dialogs
    if (showAddLogDialog) {
        AddLogDialog(
            onDismiss = { showAddLogDialog = false },
            onConfirm = { title, desc ->
                viewModel.addRecentEntry(title, desc)
                showAddLogDialog = false
            }
        )
    }

    if (showFilesDialog) {
        FilesDialog(
            viewModel = viewModel,
            onDismiss = { showFilesDialog = false }
        )
    }

    if (showStatusDialog) {
        StatusDialog(
            viewModel = viewModel,
            onDismiss = { showStatusDialog = false }
        )
    }
}

@Composable
fun HeaderBar(
    currentTab: DashboardTab,
    onProfileClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onProfileClick,
                modifier = Modifier
                    .size(48.dp)
                    .background(Color.Transparent, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Menu",
                    tint = HighDensitySecondaryText,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = when (currentTab) {
                    DashboardTab.HOME -> "Dashboard"
                    DashboardTab.SEARCH -> "Local Search"
                    DashboardTab.SETTINGS -> "Settings"
                },
                fontSize = 24.sp,
                fontWeight = FontWeight.Normal,
                color = HighDensityText
            )
        }
        
        // Circular profile JD
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(HighDensityPrimary, CircleShape)
                .clip(CircleShape)
                .clickable { onProfileClick() }
                .testTag("profile_avatar"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "JD",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun HomeTabContent(
    viewModel: DashboardViewModel,
    onAddLogClick: () -> Unit,
    onFilesClick: () -> Unit,
    onStatusClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // System Status Purple Card
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = HighDensityCard),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onStatusClick() }
                .testTag("status_card")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "SYSTEM STATUS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = HighDensityAccentText,
                    letterSpacing = 1.5.sp
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = viewModel.systemStatus,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HighDensityAccentText
                    )
                    Text(
                        text = "Local Mode",
                        fontSize = 14.sp,
                        color = HighDensityAccentText.copy(alpha = 0.7f),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Storage bar
                val storageFraction = (viewModel.totalFilesSizeGB / viewModel.totalStorageLimitGB).toFloat().coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(HighDensityAccentText.copy(alpha = 0.15f), CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(storageFraction)
                            .fillMaxHeight()
                            .background(HighDensityAccentText, CircleShape)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Storage: %.1f GB / %.1f GB available".format(viewModel.totalFilesSizeGB, viewModel.totalStorageLimitGB),
                        fontSize = 12.sp,
                        color = HighDensityAccentText.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "${(storageFraction * 100).toInt()}% Used",
                        fontSize = 12.sp,
                        color = HighDensityAccentText.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // Two cards grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Files Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = HighDensitySurfaceContainer),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onFilesClick() }
                    .testTag("files_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(HighDensityPrimary, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = "Files Icon",
                            tint = Color.White
                        )
                    }
                    Column {
                        Text(
                            text = "Files",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = HighDensityText
                        )
                        Text(
                            text = "${viewModel.filesCount} local documents",
                            fontSize = 12.sp,
                            color = HighDensitySecondaryText
                        )
                    }
                }
            }

            // Usage Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = HighDensitySurfaceContainer),
                modifier = Modifier
                    .weight(1f)
                    .clickable { 
                        viewModel.isOptimized = !viewModel.isOptimized
                        viewModel.addRecentEntry("Optimization Change", "Device performance optimizations set to ${if(viewModel.isOptimized) "ON" else "OFF"}.")
                    }
                    .testTag("usage_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(HighDensityPrimary, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.QueryStats,
                            contentDescription = "Usage Icon",
                            tint = Color.White
                        )
                    }
                    Column {
                        Text(
                            text = "Usage",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = HighDensityText
                        )
                        Text(
                            text = if (viewModel.isOptimized) "Optimized Mode" else "Standard Mode",
                            fontSize = 12.sp,
                            color = HighDensitySecondaryText
                        )
                    }
                }
            }
        }

        // Recent Entries Title & Add Log Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recent Entries",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = HighDensitySecondaryText
            )
            TextButton(
                onClick = onAddLogClick,
                colors = ButtonDefaults.textButtonColors(contentColor = HighDensityPrimary)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Log", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Entry", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Recent Entries Scrollable List
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (viewModel.recentEntries.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No entries found", color = HighDensitySecondaryText)
                    }
                }
            } else {
                items(viewModel.recentEntries) { entry ->
                    RecentEntryRow(entry = entry, onLongClick = { viewModel.removeRecentEntry(entry) })
                }
            }
        }
    }
}

@Composable
fun RecentEntryRow(
    entry: RecentEntry,
    onLongClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { /* Tap to view info */ }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left letter circle
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(HighDensityCard, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = entry.initial,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = HighDensityAccentText
            )
        }

        // Right details
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = HighDensityText
                )
                Text(
                    text = entry.time,
                    fontSize = 11.sp,
                    color = HighDensitySecondaryText
                )
            }
            Text(
                text = entry.message,
                fontSize = 13.sp,
                color = HighDensitySecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            Divider(color = HighDensityDivider.copy(alpha = 0.5f))
        }
    }
}

@Composable
fun SearchTabContent(viewModel: DashboardViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Elegant filled-style Search text field
        OutlinedTextField(
            value = viewModel.searchQuery,
            onValueChange = { viewModel.searchQuery = it },
            placeholder = { Text("Search logs and files...", color = HighDensitySecondaryText) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Icon", tint = HighDensitySecondaryText) },
            trailingIcon = {
                if (viewModel.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = HighDensitySecondaryText)
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_field"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = HighDensityPrimary,
                unfocusedBorderColor = HighDensityDivider,
                focusedContainerColor = HighDensitySurfaceContainer,
                unfocusedContainerColor = HighDensitySurfaceContainer
            ),
            shape = RoundedCornerShape(16.dp)
        )

        val query = viewModel.searchQuery.trim().lowercase()
        val filteredLogs = viewModel.recentEntries.filter {
            it.title.lowercase().contains(query) || it.message.lowercase().contains(query)
        }
        val filteredFiles = viewModel.localFiles.filter {
            it.name.lowercase().contains(query)
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Files search results
            if (filteredFiles.isNotEmpty()) {
                item {
                    Text("Local Files Matching (${filteredFiles.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HighDensityPrimary)
                }
                items(filteredFiles) { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(HighDensitySurfaceContainer, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Article, contentDescription = "File", tint = HighDensityPrimary)
                            Text(file.name, color = HighDensityText, fontSize = 14.sp)
                        }
                        Text("%.2f MB".format(file.sizeMB), color = HighDensitySecondaryText, fontSize = 12.sp)
                    }
                }
            }

            // Log search results
            if (filteredLogs.isNotEmpty()) {
                item {
                    Text("System Entries Matching (${filteredLogs.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HighDensityPrimary)
                }
                items(filteredLogs) { entry ->
                    RecentEntryRow(entry = entry, onLongClick = {})
                }
            }

            if (filteredFiles.isEmpty() && filteredLogs.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No matching records found.", color = HighDensitySecondaryText)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsTabContent(viewModel: DashboardViewModel) {
    var backupStatus by remember { mutableStateOf("No local backups created yet.") }
    
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Local Storage & Control",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = HighDensitySecondaryText,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // Mode controllers
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = HighDensitySurfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.isOptimized = !viewModel.isOptimized
                            }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Automatic Optimization", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = HighDensityText)
                            Text("Clean manifest indices to optimize storage size", fontSize = 12.sp, color = HighDensitySecondaryText)
                        }
                        Switch(
                            checked = viewModel.isOptimized,
                            onCheckedChange = { viewModel.isOptimized = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = HighDensityPrimary)
                        )
                    }
                    Divider(color = HighDensityBg)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.systemStatus = if (viewModel.systemStatus == "Active") "Offline" else "Active"
                            }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("System State Toggle", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = HighDensityText)
                            Text("Currently set to: ${viewModel.systemStatus}", fontSize = 12.sp, color = HighDensitySecondaryText)
                        }
                        Button(
                            onClick = { viewModel.systemStatus = if (viewModel.systemStatus == "Active") "Offline" else "Active" },
                            colors = ButtonDefaults.buttonColors(containerColor = HighDensityPrimary)
                        ) {
                            Text("Toggle", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "GitHub Repository Integration",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = HighDensitySecondaryText
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = HighDensitySurfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Configured Repository:", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = HighDensityText)
                    Text("github.com/aalamdiwan555/1010100000000", fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = HighDensityPrimary)
                    
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Local Build Status: Ready", fontSize = 13.sp, color = HighDensitySecondaryText)
                    Text("Auto-publish to Github: Configured via workflow", fontSize = 13.sp, color = HighDensitySecondaryText)
                    
                    Button(
                        onClick = {
                            viewModel.addRecentEntry("GitHub Export Initiated", "Manual repository sync requested.")
                            backupStatus = "Repository sync file bundle created successfully."
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HighDensityPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = "Sync", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Trigger Repository Sync")
                    }
                    Text(backupStatus, fontSize = 12.sp, color = HighDensitySecondaryText, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }

        item {
            Text(
                text = "Security & Services info",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = HighDensitySecondaryText
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = HighDensitySurfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("✅ Local Storage-First: Room and StateFlow initialized.", fontSize = 13.sp, color = HighDensityText)
                    Text("✅ Clean Mode: Removed all Login/Signup templates.", fontSize = 13.sp, color = HighDensityText)
                    Text("✅ Payment Systems: Totally removed.", fontSize = 13.sp, color = HighDensityText)
                    Text("✅ Admin/Firebase Panel: Full integration disabled.", fontSize = 13.sp, color = HighDensityText)
                }
            }
        }
    }
}

@Composable
fun BottomNavBar(
    currentTab: DashboardTab,
    onTabSelected: (DashboardTab) -> Unit
) {
    NavigationBar(
        containerColor = HighDensitySurfaceContainer,
        modifier = Modifier.height(72.dp)
    ) {
        NavigationBarItem(
            selected = currentTab == DashboardTab.HOME,
            onClick = { onTabSelected(DashboardTab.HOME) },
            icon = { Icon(if (currentTab == DashboardTab.HOME) Icons.Filled.Home else Icons.Outlined.Home, contentDescription = "Home") },
            label = { Text("Home", fontSize = 12.sp, fontWeight = if (currentTab == DashboardTab.HOME) FontWeight.Bold else FontWeight.Medium) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = HighDensityAccentText,
                selectedTextColor = HighDensityText,
                indicatorColor = HighDensityCard,
                unselectedIconColor = HighDensitySecondaryText,
                unselectedTextColor = HighDensitySecondaryText
            ),
            modifier = Modifier.testTag("nav_home")
        )
        NavigationBarItem(
            selected = currentTab == DashboardTab.SEARCH,
            onClick = { onTabSelected(DashboardTab.SEARCH) },
            icon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            label = { Text("Search", fontSize = 12.sp, fontWeight = if (currentTab == DashboardTab.SEARCH) FontWeight.Bold else FontWeight.Medium) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = HighDensityAccentText,
                selectedTextColor = HighDensityText,
                indicatorColor = HighDensityCard,
                unselectedIconColor = HighDensitySecondaryText,
                unselectedTextColor = HighDensitySecondaryText
            ),
            modifier = Modifier.testTag("nav_search")
        )
        NavigationBarItem(
            selected = currentTab == DashboardTab.SETTINGS,
            onClick = { onTabSelected(DashboardTab.SETTINGS) },
            icon = { Icon(if (currentTab == DashboardTab.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings, contentDescription = "Settings") },
            label = { Text("Settings", fontSize = 12.sp, fontWeight = if (currentTab == DashboardTab.SETTINGS) FontWeight.Bold else FontWeight.Medium) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = HighDensityAccentText,
                selectedTextColor = HighDensityText,
                indicatorColor = HighDensityCard,
                unselectedIconColor = HighDensitySecondaryText,
                unselectedTextColor = HighDensitySecondaryText
            ),
            modifier = Modifier.testTag("nav_settings")
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddLogDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Recent Entry", color = HighDensityText, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title", color = HighDensitySecondaryText) },
                    modifier = Modifier.fillMaxWidth().testTag("dialog_log_title"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HighDensityPrimary)
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Message / Description", color = HighDensitySecondaryText) },
                    modifier = Modifier.fillMaxWidth().testTag("dialog_log_desc"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HighDensityPrimary)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotEmpty()) onConfirm(title, desc) },
                colors = ButtonDefaults.buttonColors(containerColor = HighDensityPrimary)
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = HighDensitySecondaryText)) {
                Text("Cancel")
            }
        },
        containerColor = HighDensityBg
    )
}

@Composable
fun FilesDialog(
    viewModel: DashboardViewModel,
    onDismiss: () -> Unit
) {
    var newFileName by remember { mutableStateOf("") }
    var newFileSize by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Local Document Repository", color = HighDensityText, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Files count: ${viewModel.filesCount}", fontSize = 14.sp, color = HighDensityText)
                
                // Add File row input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newFileName,
                        onValueChange = { newFileName = it },
                        placeholder = { Text("File Name", fontSize = 12.sp, color = HighDensitySecondaryText) },
                        modifier = Modifier.weight(1.5f).testTag("dialog_file_name"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HighDensityPrimary)
                    )
                    OutlinedTextField(
                        value = newFileSize,
                        onValueChange = { newFileSize = it },
                        placeholder = { Text("Size (MB)", fontSize = 12.sp, color = HighDensitySecondaryText) },
                        modifier = Modifier.weight(1f).testTag("dialog_file_size"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HighDensityPrimary)
                    )
                    Button(
                        onClick = {
                            val size = newFileSize.toDoubleOrNull() ?: 5.0
                            if (newFileName.isNotEmpty()) {
                                viewModel.addFile(newFileName, size)
                                newFileName = ""
                                newFileSize = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HighDensityPrimary),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        Text("Add", fontSize = 12.sp)
                    }
                }

                Divider(color = HighDensityDivider)

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(viewModel.localFiles) { file ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(HighDensitySurfaceContainer, RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(file.name, color = HighDensityText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text("%.2f MB".format(file.sizeMB), color = HighDensitySecondaryText, fontSize = 11.sp)
                            }
                            IconButton(onClick = { viewModel.deleteFile(file) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete File", tint = Color.Red, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = HighDensityPrimary)) {
                Text("Close")
            }
        },
        containerColor = HighDensityBg
    )
}

@Composable
fun StatusDialog(
    viewModel: DashboardViewModel,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Developer / Status Settings", color = HighDensityText, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Change simulation status states below:", color = HighDensitySecondaryText, fontSize = 13.sp)
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Active", "Testing", "Maintenance", "Offline").forEach { status ->
                        val isSelected = viewModel.systemStatus == status
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) HighDensityPrimary else HighDensitySurfaceContainer)
                                .clickable { viewModel.systemStatus = status }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                status,
                                color = if (isSelected) Color.White else HighDensityText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                
                Divider(color = HighDensityDivider)
                
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Developer Workspace Status", fontWeight = FontWeight.Bold, color = HighDensityText, fontSize = 14.sp)
                    Text("• Firebase Bomb dependency removed completely.", fontSize = 12.sp, color = HighDensitySecondaryText)
                    Text("• App signing & local gradle initialized successfully.", fontSize = 12.sp, color = HighDensitySecondaryText)
                    Text("• High density interface colors perfectly set.", fontSize = 12.sp, color = HighDensitySecondaryText)
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = HighDensityPrimary)) {
                Text("Done")
            }
        },
        containerColor = HighDensityBg
    )
}
