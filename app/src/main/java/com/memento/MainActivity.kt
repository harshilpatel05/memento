package com.memento

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.memento.core.model.UserSettings
import com.memento.platform.storage.ScreenCaptureCallbackBridge
import com.memento.service.ScreenshotMonitorService
import com.memento.ui.dashboard.DashboardScreen
import com.memento.ui.dashboard.TrashScreen
import com.memento.ui.onboarding.OnboardingScreen
import com.memento.ui.settings.SettingsScreen
import com.memento.ui.splash.SplashScreen
import com.memento.ui.theme.MementoTheme

class MainActivity : ComponentActivity() {

    private val screenCaptureBridge by lazy {
        ScreenCaptureCallbackBridge(
            onScreenCaptured = {
                val app = application as MementoApplication
                lifecycleScope.launch {
                    app.container.screenshotDetectionCoordinator.onCheckMediaStore()
                }
            }
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as MementoApplication
        // Ensure channels
        app.container.notificationDispatcher.ensureChannels()

        // Check if monitor service can be started
        if (app.container.permissionChecker.hasMediaImagesAccess()) {
            ScreenshotMonitorService.start(this)
        }

        setContent {
            val settings by app.container.settingsRepository.settings.collectAsState(initial = UserSettings())

            MementoTheme(themeMode = settings.themeMode) {
                MementoNavHost()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        screenCaptureBridge.register(this)
    }

    override fun onStop() {
        screenCaptureBridge.unregister(this)
        super.onStop()
    }
}

enum class Screen {
    DASHBOARD,
    TRASH,
    SETTINGS,
}

@Composable
fun MementoNavHost() {
    val context = LocalContext.current
    val app = context.applicationContext as MementoApplication
    val permChecker = app.container.permissionChecker

    var showSplash by remember { mutableStateOf(true) }
    var permStatus by remember { mutableStateOf(permChecker.getStatus()) }
    var currentScreen by remember { mutableStateOf(Screen.DASHBOARD) }

    if (showSplash) {
        SplashScreen(
            onSplashFinished = { showSplash = false }
        )
        return
    }

    val allPermissionsGranted = permStatus.canDrawOverlays &&
        permStatus.hasAllFilesAccess &&
        permStatus.hasMediaImagesAccess &&
        (permStatus.hasPostNotifications || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU)

    if (!allPermissionsGranted) {
        OnboardingScreen(
            onContinue = {
                permStatus = permChecker.getStatus()
                if (permStatus.hasMediaImagesAccess) {
                    ScreenshotMonitorService.start(context)
                }
            }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (currentScreen) {
                Screen.DASHBOARD -> {
                    DashboardScreen()
                }
                Screen.TRASH -> {
                    TrashScreen()
                }
                Screen.SETTINGS -> {
                    SettingsScreen()
                }
            }
        }

        // Custom Floating Navigation Bar
        val tabs = listOf(
            Triple(Screen.DASHBOARD, R.drawable.ic_nav_home, "Home"),
            Triple(Screen.TRASH, R.drawable.ic_nav_trash, "Trash"),
            Triple(Screen.SETTINGS, R.drawable.ic_nav_settings, "Settings")
        )
        val selectedIndex = tabs.indexOfFirst { it.first == currentScreen }.coerceAtLeast(0)

        BoxWithConstraints(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
                .fillMaxWidth()
                .height(72.dp)
                .clip(CircleShape)
                .background(Color(0xFF111315))
                .padding(8.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            
            // Animated highlight offset
            val highlightOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.75f, stiffness = 300f),
                label = "highlightOffset"
            )

            // The highlighted pill background
            Box(
                modifier = Modifier
                    .offset(x = highlightOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Color(0xFF1B12E7)) // Matches original logo's Blue
            )

            // The Icons and Labels
            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { index, (screen, icon, label) ->
                    val isSelected = index == selectedIndex
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) Color.White else Color(0xFF94A3B8),
                        label = "iconTint"
                    )
                    
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { currentScreen = screen },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            painter = painterResource(id = icon),
                            contentDescription = label,
                            tint = tint,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            color = tint,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
