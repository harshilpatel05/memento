package com.memento.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.material3.Slider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.Color
import com.memento.MementoApplication
import com.memento.core.time.DurationFormatter
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.memento.core.model.AppThemeMode
import com.memento.core.model.OverlayTestMode
import com.memento.platform.accessibility.MementoAccessibilityService
import com.memento.ui.onboarding.AccessibilityDisclosureDialog
import com.memento.core.model.PillAlignment
import com.memento.core.model.DeletionMode
import com.memento.core.model.PillPosition
import com.memento.core.model.UserSettings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as MementoApplication
    val settingsRepo = app.container.settingsRepository
    val settings by settingsRepo.settings.collectAsState(initial = UserSettings())
    val scope = rememberCoroutineScope()
    var showCalibration by remember { mutableStateOf(false) }
    var showDurationPicker by remember { mutableStateOf(false) }
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }

    if (showCalibration) {
        CalibrationScreen(
            settings = settings,
            onBack = { showCalibration = false },
            app = app,
            scope = scope,
            settingsRepo = settingsRepo
        )
        return
    }

    Scaffold(
        modifier = modifier.testTag("settings_root"),
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // Auto Delete Duration
            item {
                SettingsSection(title = "Default Auto-Delete Timer") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { showDurationPicker = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Duration", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Time before automatic deletion", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = DurationFormatter.formatShort(settings.autoDeleteDurationMs),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = null,
                                modifier = Modifier.height(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Deletion Mode
            item {
                SettingsSection(title = "Deletion Mode") {
                    val modes = listOf(
                        DeletionMode.TRASH to Pair("Trash (Recoverable)", "Moves to app trash folder silently. Recoverable for 30 days."),
                        DeletionMode.PERMANENT to Pair("Permanent Delete", "Erases file immediately and silently via All Files Access.")
                    )
                    modes.forEach { (mode, details) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { scope.launch { settingsRepo.setDeletionMode(mode) } },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = settings.deletionMode == mode,
                                onClick = { scope.launch { settingsRepo.setDeletionMode(mode) } },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(details.first, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                                Text(details.second, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
                            }
                        }
                    }
                }
            }

            // Haptics Toggle
            item {
                SettingsSection(title = "Feedback & Interactions") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Haptic Feedback", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Slider ticks and completion thud vibration", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.hapticsEnabled,
                            onCheckedChange = { checked ->
                                scope.launch { settingsRepo.setHapticsEnabled(checked) }
                            },
                        )
                    }
                }
            }

            // Slider Position
            item {
                SettingsSection(title = "Slider Position") {
                    val positions = listOf(
                        PillPosition.BOTTOM to "Bottom of Screen",
                        PillPosition.CENTER_EDGE to "Center of Screen",
                        PillPosition.TOP to "Top of Screen",
                    )
                    positions.forEach { (pos, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { scope.launch { settingsRepo.setPillPosition(pos) } },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = settings.pillPosition == pos,
                                onClick = { scope.launch { settingsRepo.setPillPosition(pos) } },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
            
            // Display Calibration Link
            item {
                SettingsSection(title = "Display Calibration") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { showCalibration = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Adjust Layout", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Margin, width, and alignment", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = "Open Calibration",
                            modifier = Modifier.height(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Background Reliability (Battery Optimization Exemption)
            item {
                SettingsSection(title = "Background Reliability") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable {
                                try {
                                    val intent = Intent(
                                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                    context.startActivity(intent)
                                }
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Unrestricted Battery Usage", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Exempt Memento from battery optimization to prevent background service kills", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = "Battery Settings",
                            modifier = Modifier.height(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Overlay & Compatibility Mode
            item {
                SettingsSection(title = "Overlay & Compatibility") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val modes = listOf(
                            OverlayTestMode.STANDARD_APPLICATION_OVERLAY to Pair(
                                "Standard Overlay",
                                "Default lightweight overlay mode for stock Android, Pixel, Xiaomi & OnePlus devices."
                            ),
                            OverlayTestMode.EXPERIMENTAL_ACCESSIBILITY_OVERLAY to Pair(
                                "Samsung Compatibility Mode",
                                "Bypasses Samsung One UI screenshot toolbar touch restrictions for instant response."
                            ),
                        )
                        modes.forEach { (mode, details) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (mode == OverlayTestMode.EXPERIMENTAL_ACCESSIBILITY_OVERLAY && !MementoAccessibilityService.isConnected) {
                                            showAccessibilityDisclosure = true
                                        }
                                        scope.launch { settingsRepo.setOverlayTestMode(mode) }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                RadioButton(
                                    selected = settings.overlayTestMode == mode,
                                    onClick = {
                                        if (mode == OverlayTestMode.EXPERIMENTAL_ACCESSIBILITY_OVERLAY && !MementoAccessibilityService.isConnected) {
                                            showAccessibilityDisclosure = true
                                        }
                                        scope.launch { settingsRepo.setOverlayTestMode(mode) }
                                    },
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(details.first, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(details.second, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        if (settings.overlayTestMode == OverlayTestMode.EXPERIMENTAL_ACCESSIBILITY_OVERLAY) {
                            val isConnected = MementoAccessibilityService.isConnected
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showAccessibilityDisclosure = true },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (isConnected) Icons.Outlined.CheckCircle else Icons.Outlined.Warning,
                                            contentDescription = null,
                                            tint = if (isConnected) Color(0xFF22C55E) else Color(0xFFEF4444),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text("Accessibility Service Status", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            Text(
                                                if (isConnected) "Active & Connected" else "Inactive (Tap to setup permission)",
                                                fontSize = 12.sp,
                                                color = if (isConnected) Color(0xFF22C55E) else Color(0xFFEF4444)
                                            )
                                        }
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowForwardIos,
                                        contentDescription = "Accessibility Setup",
                                        modifier = Modifier.height(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Samsung Smart Capture Settings Shortcut
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    try {
                                        val intent = Intent("com.samsung.settings.CAPTURE_SCREEN_SETTINGS")
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        val intent = Intent(Settings.ACTION_SETTINGS)
                                        context.startActivity(intent)
                                    }
                                }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Samsung Toolbar Settings", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text("Optionally disable Samsung's native toolbar for instant slider response without permissions", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = "Samsung Settings",
                                modifier = Modifier.height(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Theme Mode
            item {
                SettingsSection(title = "App Theme") {
        val themes: List<Pair<AppThemeMode, String>> = listOf(
                        AppThemeMode.SYSTEM to "System Default",
                        AppThemeMode.DARK to "Dark Minimal",
                        AppThemeMode.LIGHT to "Light",
                    )
                    themes.forEach { (theme, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch { settingsRepo.setThemeMode(theme) }
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = settings.themeMode == theme,
                                onClick = {
                                    scope.launch { settingsRepo.setThemeMode(theme) }
                                },
                            )
                            Text(label, fontSize = 14.sp)
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(140.dp))
            }
        }
    }

    if (showAccessibilityDisclosure) {
        AccessibilityDisclosureDialog(
            onConfirmEnable = {
                showAccessibilityDisclosure = false
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                context.startActivity(intent)
            },
            onDismiss = { showAccessibilityDisclosure = false }
        )
    }

    if (showDurationPicker) {
        val sheetState = rememberModalBottomSheetState()
        ModalBottomSheet(
            onDismissRequest = { showDurationPicker = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, bottom = 48.dp)
            ) {
                DurationPickerSlider(
                    currentDurationMs = settings.autoDeleteDurationMs,
                    onDurationSelected = { ms ->
                        scope.launch { settingsRepo.setAutoDeleteDurationMs(ms) }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalibrationScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    app: MementoApplication,
    scope: kotlinx.coroutines.CoroutineScope,
    settingsRepo: com.memento.data.settings.SettingsRepository
) {
    var isPreviewOn by remember { mutableStateOf(false) }
    val maxScreenWidthDp = LocalConfiguration.current.screenWidthDp

    // Use a SideEffect to trigger layout updates seamlessly without tearing down the window
    androidx.compose.runtime.SideEffect {
        if (isPreviewOn) {
            app.container.overlayController.showOrUpdate(
                screenshotCount = 1,
                durationLabel = "Preview",
                autoHideDelayMs = null,
                hapticsEnabled = settings.hapticsEnabled,
                pillPosition = settings.pillPosition,
                pillAlignment = settings.pillAlignment,
                bottomMarginDp = settings.bottomMarginDp,
                pillWidthDp = settings.pillWidthDp,
                callbacks = com.memento.ui.overlay.OverlayCallbacks(
                    onMarkTemporary = { isPreviewOn = false; app.container.overlayController.hide() },
                    onExclude = { isPreviewOn = false; app.container.overlayController.hide() },
                    onDismissKeep = { isPreviewOn = false; app.container.overlayController.hide() },
                )
            )
        }
    }

    // Handle toggle turning off
    LaunchedEffect(isPreviewOn) {
        if (!isPreviewOn) {
            app.container.overlayController.hide()
        }
    }

    // Cleanup when leaving screen
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            app.container.overlayController.hide()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Display Calibration", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item {
                SettingsSection(title = "Preview Overlay") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Preview", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Show slider while configuring layout", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = isPreviewOn,
                            onCheckedChange = { isPreviewOn = it },
                        )
                    }
                }
            }

            item {
                SettingsSection(title = "Horizontal Alignment") {
                    val alignments = listOf(
                        PillAlignment.LEFT to "Left",
                        PillAlignment.CENTER to "Center",
                        PillAlignment.RIGHT to "Right"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        alignments.forEach { (alignment, label) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { scope.launch { settingsRepo.setPillAlignment(alignment) } }
                            ) {
                                RadioButton(
                                    selected = settings.pillAlignment == alignment,
                                    onClick = { scope.launch { settingsRepo.setPillAlignment(alignment) } },
                                )
                                Text(label, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }

            if (settings.pillPosition == PillPosition.BOTTOM || settings.pillPosition == PillPosition.TOP) {
                item {
                    SettingsSection(title = "Vertical Margin") {
                        Text("${settings.bottomMarginDp} dp", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Slider(
                            value = settings.bottomMarginDp.toFloat(),
                            onValueChange = { value -> scope.launch { settingsRepo.setBottomMargin(value.toInt()) } },
                            valueRange = 0f..250f
                        )
                    }
                }
            }

            item {
                SettingsSection(title = "Width") {
                    Text("${settings.pillWidthDp} dp", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Slider(
                        value = settings.pillWidthDp.coerceAtMost(maxScreenWidthDp).toFloat(),
                        onValueChange = { value -> scope.launch { settingsRepo.setPillWidth(value.toInt()) } },
                        valueRange = 200f..(maxScreenWidthDp.toFloat().coerceAtLeast(300f))
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp),
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                content()
            }
        }
    }
}
