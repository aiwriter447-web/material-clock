package app.materialclock.ui

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clipScrollableContainer
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.materialclock.alarm.AlarmScheduler
import app.materialclock.alarm.Notifications
import app.materialclock.core.Alarm
import app.materialclock.core.TimerPreset
import app.materialclock.data.ScreensaverRepository
import app.materialclock.data.ScreensaverSettings
import app.materialclock.ui.screens.AlarmsScreen
import app.materialclock.ui.screens.ScreensaverSettingsSheet
import app.materialclock.ui.screens.StopwatchScreen
import app.materialclock.ui.screens.TimersScreen
import app.materialclock.ui.screens.WorldClockScreen
import app.materialclock.ui.sheets.AddCitySheet
import app.materialclock.ui.sheets.AlarmEditSheet
import app.materialclock.ui.sheets.AlarmGroupsSheet
import app.materialclock.ui.sheets.AlarmSettingsSheet
import app.materialclock.ui.sheets.ManagePresetsSheet
import app.materialclock.ui.sheets.MasterSettingsSheet
import app.materialclock.ui.sheets.PresetEditSheet
import app.materialclock.ui.sheets.TimerSettingsSheet
import app.materialclock.ui.sheets.WorldSettingsSheet
import app.materialclock.ui.theme.ClockTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val DOCK_CLEARANCE = 6.dp
private const val OPEN_SETTLE_DELAY_MS = 150L

private val TICKER_END_INSET = 38.dp
private val TICKER_START_GAP = 6.dp
private val TICKER_EDGE_FADE = 18.dp

// The dock is 252 dp wide, the + button 72 dp, with 12 dp between them and 16 dp at each edge.
// A screen narrower than this puts the + button above the dock's right end instead.
private val SIDE_BY_SIDE_MIN_WIDTH = 372.dp
private val FAB_SPACE = 72.dp

// LIVING FLOW: Live reactive, responsive fluid spring physics
private fun <T> fluidSpringSpec() = spring<T>(
    dampingRatio = 0.82f,
    stiffness = 360f
)

enum class Tab(val label: String, val icon: ImageVector, val key: String) {
    ALARMS("Alarms", Icons.Outlined.Alarm, Notifications.TAB_ALARMS),
    WORLD("World Clock", Icons.Outlined.Public, "world"),
    TIMERS("Timers", Icons.Outlined.HourglassEmpty, Notifications.TAB_TIMERS),
    STOPWATCH("Stopwatch", Icons.Outlined.Timer, Notifications.TAB_STOPWATCH),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClockApp(
    startTab: String? = null,
    startWithScreensaver: Boolean = false,
    onOpenWorldSettings: (() -> Unit)? = null,
    onOpenScreensaverSettings: (() -> Unit)? = null,
    vm: ClockViewModel = viewModel()
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val isLoaded by vm.isLoaded.collectAsStateWithLifecycle()

    val ctx = LocalContext.current
    val screensaverRepository = remember { ScreensaverRepository(ctx) }
    val screensaverSettings by screensaverRepository.settingsFlow.collectAsState(
        initial = ScreensaverSettings()
    )

    val timer by vm.timer.collectAsStateWithLifecycle()

    ClockTheme(settings.theme) {
        if (!isLoaded) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.surface
            ) {}
            return@ClockTheme
        }

        val isLightTheme = MaterialTheme.colorScheme.surface.luminance() > 0.5f

        val nm = remember {
            ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        }

        var hasFullScreenPermission by remember {
            mutableStateOf(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    nm.canUseFullScreenIntent()
                } else true
            )
        }

        var notificationsOn by remember { mutableStateOf(nm.areNotificationsEnabled()) }

        val lifecycleOwner = LocalLifecycleOwner.current

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    notificationsOn = nm.areNotificationsEnabled()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        hasFullScreenPermission = nm.canUseFullScreenIntent()
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        val soundChosen = settings.alarms.soundChosen || settings.alarms.defaultSoundUri != null
        val setupStep = when {
            !hasFullScreenPermission -> SetupStep.FULL_SCREEN
            !notificationsOn -> SetupStep.NOTIFICATIONS
            !soundChosen -> SetupStep.SOUND
            else -> null
        }
        if (setupStep != null) {
            SetupScreen(
                step = setupStep,
                theme = settings.theme,
                onSoundChosen = { uri ->
                    vm.updateSettings {
                        it.copy(alarms = it.alarms.copy(defaultSoundUri = uri, soundChosen = true))
                    }
                },
            )
            return@ClockTheme
        }

        val initialPageIndex = rememberSaveable {
            startTab?.let { k ->
                Tab.entries.indexOfFirst { it.key == k }.takeIf { it >= 0 }
            } ?: 0
        }

        val pagerState = rememberPagerState(
            initialPage = initialPageIndex,
            pageCount = { Tab.entries.size }
        )

        val currentTab = Tab.entries[pagerState.currentPage]
        val targetTab = Tab.entries[pagerState.targetPage]

        var editing by remember { mutableStateOf<Alarm?>(null) }
        var editingPreset by remember { mutableStateOf<TimerPreset?>(null) }
        var showMenu by remember { mutableStateOf(false) }
        var showMasterSettings by remember { mutableStateOf(false) }
        var showAlarmSettings by remember { mutableStateOf(false) }
        var showWorldSettings by remember { mutableStateOf(false) }
        var showTimerSettings by remember { mutableStateOf(false) }
        var showManagePresets by remember { mutableStateOf(false) }

        var showScreensaverSettingsSheet by remember(startWithScreensaver) {
            mutableStateOf(startWithScreensaver)
        }

        var showGroupsManager by remember { mutableStateOf(false) }
        var addingCity by remember { mutableStateOf(false) }
        var selectionActive by remember { mutableStateOf(false) }
        var showTimeShift by remember { mutableStateOf(false) }
        var keepScreenOn by rememberSaveable { mutableStateOf(false) }

        val timeShiftAnim = remember { Animatable(0f) }

        val snackbar = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()

        // Hide time shift and reset offset when leaving the World Clock tab
        LaunchedEffect(targetTab) {
            if (targetTab != Tab.WORLD && showTimeShift) {
                showTimeShift = false
                timeShiftAnim.snapTo(0f)
            }
        }

        // System back resets the time offset to 0, hides the slider, and restores the DockBar
        BackHandler(enabled = showTimeShift && targetTab == Tab.WORLD) {
            scope.launch {
                timeShiftAnim.animateTo(0f, fluidSpringSpec())
            }
            showTimeShift = false
        }

        LaunchedEffect(currentTab) {
            if (currentTab == Tab.ALARMS && !AlarmScheduler.canScheduleExact(ctx)) {
                delay(OPEN_SETTLE_DELAY_MS)
                val result = snackbar.showSnackbar(
                    message = "Alarms need the \"Alarms & reminders\" permission to fire exactly on time",
                    actionLabel = "Enable",
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    runCatching {
                        ctx.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                .setData(Uri.parse("package:${ctx.packageName}")),
                        )
                    }
                }
            }
        }

        val density = LocalDensity.current
        var dockHeight by remember { mutableStateOf(DOCK_HEIGHT) }

        var pillWidthPx by remember { mutableStateOf(0) }
        val pillWidth = with(density) { pillWidthPx.toDp() }

        val alarmsNow by vm.alarms.collectAsStateWithLifecycle()

        // When an alarm is switched on, a small pill says how long it is until that alarm rings.
        var pendingToastAlarmId by remember { mutableStateOf<Long?>(null) }
        var alarmToastText by remember { mutableStateOf<String?>(null) }
        var shownToastText by remember { mutableStateOf("") }

        LaunchedEffect(alarmsNow, pendingToastAlarmId) {
            val id = pendingToastAlarmId ?: return@LaunchedEffect
            val alarm = alarmsNow.firstOrNull { it.id == id } ?: return@LaunchedEffect
            // The list may not have caught up with the switch yet: wait for the next update.
            if (!alarm.enabled) return@LaunchedEffect
            val next = alarm.nextFire(java.time.ZonedDateTime.now())
            pendingToastAlarmId = null
            if (next != null) {
                shownToastText = alarmInText(next)
                alarmToastText = shownToastText
            }
        }

        LaunchedEffect(alarmToastText) {
            if (alarmToastText != null) {
                delay(3500L)
                alarmToastText = null
            }
        }
        val minuteTick by produceState(0) {
            while (true) {
                delay(30_000L)
                value += 1
            }
        }

        val marqueeText = remember(targetTab, alarmsNow, minuteTick) {
            if (targetTab == Tab.ALARMS) {
                val now = java.time.ZonedDateTime.now()
                val next = alarmsNow.filter { it.enabled }.mapNotNull { it.nextFire(now) }.minOrNull()
                if (next == null) {
                    "All alarms are off"
                } else {
                    val d = java.time.Duration.between(now, next)
                    val days = d.toDays()
                    val hours = d.toHours() % 24
                    val minutes = d.toMinutes() % 60

                    val parts = buildList {
                        if (days > 0) add(if (days == 1L) "1 Day" else "$days Days")
                        if (hours > 0) add(if (hours == 1L) "1 Hour" else "$hours Hours")
                        if (minutes > 0) add(if (minutes == 1L) "1 Minute" else "$minutes Minutes")
                    }
                    if (parts.isEmpty()) "Alarm in less than a minute"
                    else "Alarm in ${parts.joinToString(" ")}"
                }
            } else ""
        }

        val topConfig = LocalConfiguration.current
        val topLandscape = topConfig.screenWidthDp > topConfig.screenHeightDp || topConfig.screenWidthDp >= 600

        val hostView = LocalView.current
        DisposableEffect(isLightTheme, keepScreenOn, targetTab) {
            hostView.keepScreenOn = keepScreenOn && targetTab == Tab.STOPWATCH
            var hostActivity: Context? = hostView.context
            while (hostActivity is ContextWrapper && hostActivity !is Activity) {
                hostActivity = hostActivity.baseContext
            }
            val hostWindow = (hostActivity as? Activity)?.window
            val insetsController = hostWindow?.let { WindowCompat.getInsetsController(it, hostView) }
            if (insetsController != null) {
                insetsController.isAppearanceLightStatusBars = isLightTheme
                insetsController.isAppearanceLightNavigationBars = isLightTheme
            }
            onDispose {
                hostView.keepScreenOn = false
            }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.surface,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                TopAppBar(
                    modifier = if (topLandscape) Modifier.padding(end = DOCK_HEIGHT + 16.dp) else Modifier,
                    expandedHeight = if (topLandscape) 48.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
                    title = {
                        Box(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AnimatedVisibility(
                                visible = targetTab == Tab.ALARMS && marqueeText.isNotEmpty(),
                                enter = slideInHorizontally(
                                    initialOffsetX = { fullWidth -> fullWidth / 4 },
                                    animationSpec = fluidSpringSpec()
                                ) + fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)),
                                exit = slideOutHorizontally(
                                    targetOffsetX = { fullWidth -> fullWidth / 4 },
                                    animationSpec = fluidSpringSpec()
                                ) + fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing)),
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .fillMaxWidth()
                                    .padding(
                                        start = pillWidth + TICKER_START_GAP,
                                        end = TICKER_END_INSET
                                    )
                                    .clipToBounds()
                            ) {
                                LiveNewsHeadlineTicker(text = marqueeText)
                            }

                            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                                IconButton(
                                    onClick = { showMenu = true },
                                ) {
                                    Icon(
                                        Icons.Rounded.MoreVert,
                                        contentDescription = "${currentTab.label} options",
                                        modifier = Modifier.size(28.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false },
                                ) {
                                    when (targetTab) {
                                        Tab.ALARMS -> {
                                            DropdownMenuItem(
                                                text = { Text("Alarm setting") },
                                                leadingIcon = {
                                                    Icon(AlarmFilledCustom, contentDescription = null)
                                                },
                                                onClick = {
                                                    showMenu = false
                                                    showAlarmSettings = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Alarm group") },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.Group, contentDescription = null)
                                                },
                                                onClick = {
                                                    showMenu = false
                                                    showGroupsManager = true
                                                }
                                            )
                                        }

                                        Tab.WORLD -> {
                                            DropdownMenuItem(
                                                text = { Text("World clock setting") },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.Public, contentDescription = null)
                                                },
                                                onClick = {
                                                    showMenu = false
                                                    showWorldSettings = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Time shift") },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.Schedule, contentDescription = null)
                                                },
                                                onClick = {
                                                    showMenu = false
                                                    showTimeShift = true
                                                }
                                            )
                                        }

                                        Tab.TIMERS -> {
                                            DropdownMenuItem(
                                                text = { Text("Timer setting") },
                                                leadingIcon = {
                                                    Icon(TimerFilledCustom, contentDescription = null)
                                                },
                                                onClick = {
                                                    showMenu = false
                                                    showTimerSettings = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Manage presets") },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.Tune, contentDescription = null)
                                                },
                                                onClick = {
                                                    showMenu = false
                                                    showManagePresets = true
                                                }
                                            )
                                        }

                                        Tab.STOPWATCH -> {
                                            DropdownMenuItem(
                                                text = { Text("Keep screen on") },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.WbSunny, contentDescription = null)
                                                },
                                                trailingIcon = if (keepScreenOn) {
                                                    { Icon(Icons.Rounded.Check, contentDescription = null) }
                                                } else null,
                                                onClick = {
                                                    showMenu = false
                                                    keepScreenOn = !keepScreenOn
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Reset") },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                                },
                                                onClick = {
                                                    showMenu = false
                                                    vm.resetStopwatch()
                                                }
                                            )
                                        }
                                    }

                                    DropdownMenuItem(
                                        text = { Text("Screensaver") },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Bedtime, contentDescription = null)
                                        },
                                        onClick = {
                                            showMenu = false
                                            showScreensaverSettingsSheet = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Settings") },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Settings, contentDescription = null)
                                        },
                                        onClick = {
                                            showMenu = false
                                            showMasterSettings = true
                                        }
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color.Transparent,
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .onSizeChanged { pillWidthPx = it.width }
                                    .titlePillFrostedGlass()
                                    .animateContentSize(animationSpec = fluidSpringSpec())
                            ) {
                                AnimatedContent(
                                    targetState = targetTab,
                                    transitionSpec = {
                                        (slideInVertically(
                                            animationSpec = fluidSpringSpec()
                                        ) { height -> height / 3 } + fadeIn(
                                            animationSpec = tween(240, easing = FastOutSlowInEasing)
                                        )) togetherWith
                                            (slideOutVertically(
                                                animationSpec = fluidSpringSpec()
                                            ) { height -> -height / 3 } + fadeOut(
                                                animationSpec = tween(180, easing = FastOutSlowInEasing)
                                            ))
                                    },
                                    label = "TopBarTitleAnim"
                                ) { tab ->
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(
                                            horizontal = 16.dp,
                                            vertical = if (topLandscape) 4.dp else 7.dp
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    },
                    actions = {},
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )
            },
        ) { padding ->

            val ld = LocalLayoutDirection.current
            val config = LocalConfiguration.current
            val landscape = config.screenWidthDp > config.screenHeightDp || config.screenWidthDp >= 600
            val railWidth = DOCK_HEIGHT + 16.dp

            // The window's width in the app's own (scaled) dp: the dock and the + button need
            // 372 of them side by side. Below that, the + button goes above the dock.
            val designWidth = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
            val narrow = !landscape && designWidth < SIDE_BY_SIDE_MIN_WIDTH

            val topClipOffset = (padding.calculateTopPadding() - 6.dp).coerceAtLeast(0.dp)
            val innerTopPadding = 6.dp

            val underDock = if (landscape) {
                padding.calculateBottomPadding() + 12.dp
            } else {
                padding.calculateBottomPadding() + dockHeight + DOCK_CLEARANCE + 12.dp
            }
            val underDockAndFab = when {
                landscape -> padding.calculateBottomPadding() + 100.dp
                // The + button sits above the dock, so lists need room for it as well.
                narrow -> underDock + FAB_SPACE + 12.dp
                else -> underDock
            }

            val body = PaddingValues(
                start = padding.calculateStartPadding(ld) + 16.dp,
                end = (if (landscape) 0.dp else padding.calculateEndPadding(ld)) + 16.dp,
                top = innerTopPadding,
                bottom = underDockAndFab,
            )
            val edgeToEdge = PaddingValues(
                top = innerTopPadding,
                bottom = underDock,
            )
            val edgeToEdgeWithFab = PaddingValues(
                top = innerTopPadding,
                bottom = underDockAndFab,
            )

            var initialLaunch by rememberSaveable { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                initialLaunch = true
            }

            val presetsNow by vm.presets.collectAsStateWithLifecycle()
            val timeShiftActive = showTimeShift && targetTab == Tab.WORLD
            val fabVisible = !selectionActive && !timeShiftActive &&
                (targetTab == Tab.ALARMS || targetTab == Tab.WORLD || targetTab == Tab.TIMERS)
            val fabLabel = when (targetTab) {
                Tab.WORLD -> "Add city"
                Tab.TIMERS -> "Add preset"
                else -> "Add alarm"
            }
            val onFabClick: () -> Unit = {
                when (targetTab) {
                    Tab.WORLD -> addingCity = true
                    Tab.TIMERS -> {
                        if (presetsNow.size >= ClockViewModel.MAX_TIMER_PRESETS) {
                            scope.launch {
                                snackbar.showSnackbar(
                                    message = "Maximum ${ClockViewModel.MAX_TIMER_PRESETS} presets reached",
                                    duration = SnackbarDuration.Short,
                                )
                            }
                        } else {
                            editingPreset = TimerPreset(
                                id = 0L,
                                name = "",
                                totalSeconds = 25 * 60
                            )
                        }
                    }
                    else -> editing = vm.blankAlarm()
                }
            }

            AnimatedVisibility(
                visible = initialLaunch,
                enter = slideInVertically(
                    initialOffsetY = { it / 8 },
                    animationSpec = fluidSpringSpec()
                ) + fadeIn(animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(Modifier.fillMaxSize()) {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = false,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = topClipOffset,
                                end = if (landscape) railWidth + padding.calculateEndPadding(ld) else 0.dp
                            )
                            .clipToBounds()
                            .clipScrollableContainer(Orientation.Horizontal),
                        beyondViewportPageCount = 1
                    ) { page ->

                        val isFocused =
                            pagerState.currentPage == page || pagerState.targetPage == page

                        Box(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val pageOffset =
                                        (pagerState.currentPage - page) +
                                            pagerState.currentPageOffsetFraction
                                    val absOffset = kotlin.math.abs(pageOffset)
                                    alpha = 1f - (absOffset * 0.4f).coerceIn(0f, 1f)
                                    val scale = 1f - (absOffset * 0.04f).coerceIn(0f, 1f)
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .background(MaterialTheme.colorScheme.surface)
                        ) {
                            when (Tab.entries[page]) {
                                Tab.ALARMS -> {
                                    val alarms by vm.alarms.collectAsStateWithLifecycle()
                                    val groups by vm.groups.collectAsStateWithLifecycle()
                                    AlarmsScreen(
                                        alarms = alarms,
                                        groups = groups,
                                        weekStart = settings.alarms.weekStart,
                                        onSelectionChange = { selectionActive = it },
                                        onToggle = { id ->
                                            val wasOff = alarms.firstOrNull { it.id == id }?.enabled == false
                                            vm.toggleAlarm(id)
                                            if (wasOff) pendingToastAlarmId = id
                                        },
                                        onToggleGroup = vm::toggleGroup,
                                        onTogglePin = vm::togglePinAlarm,
                                        onEdit = { editing = it },
                                        onDelete = { alarm -> vm.deleteAlarm(alarm.id) },
                                        onDeleteSelected = vm::deleteSelectedAlarms,
                                        onSetEnabledSelected = vm::setAlarmsEnabledState,
                                        onUngroupSelected = vm::ungroupSelectedAlarms,
                                        contentPadding = body,
                                    )
                                }

                                Tab.WORLD -> {
                                    val cities by vm.cities.collectAsStateWithLifecycle()
                                    val homeZone by vm.homeZone.collectAsStateWithLifecycle()
                                    val now by rememberWallTicker()
                                    val shiftedNow = now + (timeShiftAnim.value * 60_000f).toLong()
                                    WorldClockScreen(
                                        cities = cities,
                                        home = homeZone,
                                        nowUtcMillis = shiftedNow,
                                        settings = settings.world,
                                        onSelectionChange = { selectionActive = it },
                                        onRemove = { city ->
                                            vm.removeCity(city.key)
                                            scope.launch {
                                                val r = snackbar.showSnackbar(
                                                    message = "Removed ${city.city}",
                                                    actionLabel = "Undo",
                                                    duration = SnackbarDuration.Short,
                                                )
                                                if (r == SnackbarResult.ActionPerformed) {
                                                    vm.addCity(city)
                                                }
                                            }
                                        },
                                        onTogglePin = { city ->
                                            vm.togglePinCity(city.key)
                                        },
                                        onDeleteSelected = vm::deleteSelectedCities,
                                        contentPadding = edgeToEdgeWithFab,
                                    )
                                }

                                Tab.TIMERS -> {
                                    val presets by vm.presets.collectAsStateWithLifecycle()
                                    val now by rememberElapsedTicker(
                                        active = isFocused && timer != null
                                    )
                                    TimersScreen(
                                        timer = timer,
                                        draft = vm.draftDuration,
                                        nowElapsedMillis = now,
                                        presets = presets,
                                        onDigit = vm::pressDigit,
                                        onBackspace = vm::backspace,
                                        onWind = vm::windToMinutes,
                                        onStart = { vm.startTimer() },
                                        onPauseResume = { vm.pauseOrResumeTimer() },
                                        onAddTen = { vm.addTenSeconds() },
                                        onCancel = { vm.cancelTimer() },
                                        onStartPreset = { vm.startPreset(it) },
                                        onEditPreset = { editingPreset = it },
                                        onAddPreset = {
                                            editingPreset = TimerPreset(
                                                id = 0L,
                                                name = "",
                                                totalSeconds = 25 * 60
                                            )
                                        },
                                        contentPadding = edgeToEdgeWithFab,
                                    )
                                }

                                Tab.STOPWATCH -> {
                                    val sw by vm.stopwatch.collectAsStateWithLifecycle()
                                    val now by rememberElapsedTicker(
                                        active = isFocused && sw.running
                                    )
                                    StopwatchScreen(
                                        stopwatch = sw,
                                        nowElapsedMillis = now,
                                        onToggle = { vm.toggleStopwatch() },
                                        onLap = { vm.lap() },
                                        onReset = { vm.resetStopwatch() },
                                        contentPadding = edgeToEdge,
                                    )
                                }
                            }
                        }
                    }

                    AlarmInToast(
                        visible = alarmToastText != null,
                        text = shownToastText,
                        modifier = if (landscape) {
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(
                                    end = railWidth + padding.calculateEndPadding(ld),
                                    bottom = padding.calculateBottomPadding() + 16.dp,
                                )
                        } else {
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(
                                    bottom = padding.calculateBottomPadding() + dockHeight +
                                        DOCK_CLEARANCE + 12.dp +
                                        (if (narrow) FAB_SPACE + 12.dp else 0.dp),
                                )
                        },
                    )

                    if (landscape) {
                        AnimatedVisibility(
                            visible = !selectionActive && !timeShiftActive,
                            enter = fadeIn(animationSpec = fluidSpringSpec()) +
                                slideInHorizontally(
                                    initialOffsetX = { it / 4 },
                                    animationSpec = fluidSpringSpec()
                                ),
                            exit = fadeOut(animationSpec = fluidSpringSpec()) +
                                slideOutHorizontally(
                                    targetOffsetX = { it / 4 },
                                    animationSpec = fluidSpringSpec()
                                ),
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(
                                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 4.dp,
                                    bottom = padding.calculateBottomPadding() + 8.dp,
                                    end = padding.calculateEndPadding(ld) + 8.dp
                                )
                        ) {
                            ClockDock(
                                destinations = Tab.entries,
                                selected = targetTab,
                                onSelect = { selectedTab ->
                                    scope.launch {
                                        pagerState.animateScrollToPage(
                                            page = Tab.entries.indexOf(selectedTab),
                                            animationSpec = fluidSpringSpec()
                                        )
                                    }
                                },
                                vertical = true,
                            )
                        }

                        FloatingAddButton(
                            visible = fabVisible,
                            label = fabLabel,
                            onClick = onFabClick,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(
                                    end = railWidth + padding.calculateEndPadding(ld) + 16.dp,
                                    bottom = padding.calculateBottomPadding() + 16.dp,
                                ),
                        )
                    } else {
                        AnimatedVisibility(
                            visible = !selectionActive && !timeShiftActive,
                            enter = fadeIn(animationSpec = fluidSpringSpec()) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = fluidSpringSpec()
                                ),
                            exit = fadeOut(animationSpec = fluidSpringSpec()) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = fluidSpringSpec()
                                ),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = DOCK_CLEARANCE)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                ClockDock(
                                    destinations = Tab.entries,
                                    selected = targetTab,
                                    onSelect = { selectedTab ->
                                        scope.launch {
                                            pagerState.animateScrollToPage(
                                                page = Tab.entries.indexOf(selectedTab),
                                                animationSpec = fluidSpringSpec()
                                            )
                                        }
                                    },
                                    vertical = false,
                                    modifier = Modifier.onGloballyPositioned { coords ->
                                        with(density) {
                                            dockHeight = coords.size.height.toDp()
                                        }
                                    },
                                )

                                if (!narrow) {
                                    AnimatedVisibility(
                                        visible = fabVisible,
                                        enter = expandHorizontally(
                                            animationSpec = spring(
                                                dampingRatio = 0.78f,
                                                stiffness = 340f
                                            ),
                                            expandFrom = Alignment.Start,
                                            clip = false
                                        ) + scaleIn(
                                            initialScale = 0.25f,
                                            animationSpec = spring(
                                                dampingRatio = 0.74f,
                                                stiffness = 360f
                                            )
                                        ) + fadeIn(
                                            animationSpec = tween(200, easing = FastOutSlowInEasing)
                                        ),
                                        exit = shrinkHorizontally(
                                            animationSpec = spring(
                                                dampingRatio = 0.86f,
                                                stiffness = 380f
                                            ),
                                            shrinkTowards = Alignment.Start,
                                            clip = false
                                        ) + scaleOut(
                                            targetScale = 0.25f,
                                            animationSpec = spring(
                                                dampingRatio = 0.86f,
                                                stiffness = 380f
                                            )
                                        ) + fadeOut(
                                            animationSpec = tween(180, easing = FastOutSlowInEasing)
                                        )
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Spacer(modifier = Modifier.width(12.dp))
                                            FloatingAddButton(
                                                visible = fabVisible,
                                                label = fabLabel,
                                                onClick = onFabClick
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (narrow) {
                            FloatingAddButton(
                                visible = fabVisible,
                                label = fabLabel,
                                onClick = onFabClick,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(
                                        end = 16.dp,
                                        bottom = padding.calculateBottomPadding() +
                                            dockHeight + DOCK_CLEARANCE + 12.dp,
                                    ),
                            )
                        }
                    }

                    // Time Shift Slider Pill replaces DockBar (exact DOCK_HEIGHT, 100% solid opaque)
                    AnimatedVisibility(
                        visible = timeShiftActive && !selectionActive,
                        enter = fadeIn(animationSpec = fluidSpringSpec()) +
                            slideInVertically(
                                initialOffsetY = { it / 2 },
                                animationSpec = fluidSpringSpec()
                            ) + scaleIn(
                                initialScale = 0.92f,
                                animationSpec = fluidSpringSpec()
                            ),
                        exit = fadeOut(animationSpec = fluidSpringSpec()) +
                            slideOutVertically(
                                targetOffsetY = { it / 2 },
                                animationSpec = fluidSpringSpec()
                            ) + scaleOut(
                                targetScale = 0.92f,
                                animationSpec = fluidSpringSpec()
                            ),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(
                                start = 16.dp,
                                end = if (landscape) railWidth + padding.calculateEndPadding(ld) + 16.dp else 16.dp,
                                top = DOCK_CLEARANCE,
                                bottom = DOCK_CLEARANCE,
                            )
                    ) {
                        TimeShiftSlider(shift = timeShiftAnim)
                    }
                }
            }
        }

        editing?.let { draft ->
            val groups by vm.groups.collectAsStateWithLifecycle()
            AlarmEditSheet(
                initial = draft,
                weekStart = settings.alarms.weekStart,
                groups = groups,
                onCreateGroup = { name -> vm.addGroup(name) },
                onDismiss = { editing = null },
                onSave = { vm.saveAlarm(it) },
                onDelete = if (draft.id == 0L) null else {
                    { id -> vm.deleteAlarm(id) }
                },
                defaultSnoozeMinutes = settings.alarms.snoozeMinutes,
            )
        }

        if (showGroupsManager) {
            val groups by vm.groups.collectAsStateWithLifecycle()
            val alarms by vm.alarms.collectAsStateWithLifecycle()
            AlarmGroupsSheet(
                groups = groups,
                alarms = alarms,
                onAdd = { name -> vm.addGroup(name) },
                onRename = { id, name -> vm.renameGroup(id, name) },
                onDelete = { id -> vm.deleteGroup(id) },
                onDismiss = { showGroupsManager = false },
            )
        }

        editingPreset?.let { draft ->
            PresetEditSheet(
                initial = draft,
                onDismiss = { editingPreset = null },
                onSave = { vm.savePreset(it) },
                onDelete = if (draft.id == 0L) null else {
                    { id -> vm.deletePreset(id) }
                },
            )
        }

        if (showManagePresets) {
            val presets by vm.presets.collectAsStateWithLifecycle()
            ManagePresetsSheet(
                presets = presets,
                onMoveUp = vm::movePresetUp,
                onMoveDown = vm::movePresetDown,
                onEdit = { preset -> editingPreset = preset },
                onDelete = vm::deletePreset,
                onAdd = {
                    if (presets.size < ClockViewModel.MAX_TIMER_PRESETS) {
                        editingPreset = TimerPreset(
                            id = 0L,
                            name = "",
                            totalSeconds = 25 * 60
                        )
                    }
                },
                onDismiss = { showManagePresets = false },
            )
        }

        if (addingCity) {
            val cities by vm.cities.collectAsStateWithLifecycle()
            val now by rememberWallTicker(60_000L)
            AddCitySheet(
                existing = cities,
                nowUtcMillis = now,
                onAdd = vm::addCity,
                onDismiss = { addingCity = false },
            )
        }

        if (showMasterSettings) {
            MasterSettingsSheet(
                settings = settings,
                onChange = vm::updateSettings,
                onManageGroups = { showGroupsManager = true },
                onDismiss = { showMasterSettings = false },
            )
        }

        if (showAlarmSettings) {
            AlarmSettingsSheet(
                settings = settings,
                onChange = vm::updateSettings,
                onManageGroups = { showGroupsManager = true },
                onDismiss = { showAlarmSettings = false },
            )
        }

        if (showWorldSettings) {
            WorldSettingsSheet(
                settings = settings,
                onChange = vm::updateSettings,
                onDismiss = { showWorldSettings = false },
            )
        }

        if (showTimerSettings) {
            TimerSettingsSheet(
                settings = settings,
                onChange = vm::updateSettings,
                onDismiss = { showTimerSettings = false },
            )
        }

        if (showScreensaverSettingsSheet) {
            ScreensaverSettingsSheet(
                settings = screensaverSettings,
                onChange = { transform ->
                    scope.launch {
                        screensaverRepository.updateSettings(transform)
                    }
                },
                onDismiss = {
                    showScreensaverSettingsSheet = false
                }
            )
        }
    }
}

/** "Alarm in 1 hour and 6 minutes": the pill shown above the dock when an alarm is switched on. */
@Composable
private fun AlarmInToast(
    visible: Boolean,
    text: String,
    modifier: Modifier = Modifier,
) {
    // The theme's (or the wallpaper's) own accent colour, so the pill follows the app's colours
    // and stands apart from the cards and the dock, which use the lighter container colours.
    val container = MaterialTheme.colorScheme.tertiary
    val content = MaterialTheme.colorScheme.onTertiary

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) +
            slideInVertically(spring(dampingRatio = 0.78f, stiffness = 340f)) { it / 2 } +
            scaleIn(spring(dampingRatio = 0.78f, stiffness = 340f), initialScale = 0.85f),
        exit = fadeOut(tween(180)) +
            slideOutVertically(tween(180)) { it / 2 } +
            scaleOut(tween(180), targetScale = 0.9f),
        modifier = modifier,
    ) {
        Surface(
            shape = CircleShape,
            color = container,
            contentColor = content,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Alarm,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun alarmInText(next: java.time.ZonedDateTime): String {
    val seconds = java.time.Duration.between(java.time.ZonedDateTime.now(), next).seconds
        .coerceAtLeast(0L)
    val totalMinutes = (seconds + 59L) / 60L
    val days = totalMinutes / (24 * 60)
    val hours = (totalMinutes % (24 * 60)) / 60
    val minutes = totalMinutes % 60

    val parts = buildList {
        if (days > 0) add(if (days == 1L) "1 day" else "$days days")
        if (hours > 0) add(if (hours == 1L) "1 hour" else "$hours hours")
        if (minutes > 0) add(if (minutes == 1L) "1 minute" else "$minutes minutes")
    }
    if (parts.isEmpty()) return "Alarm in less than a minute"

    val phrase = if (parts.size == 1) {
        parts[0]
    } else {
        parts.dropLast(1).joinToString(", ") + " and " + parts.last()
    }
    return "Alarm in $phrase"
}

@Composable
private fun LiveNewsHeadlineTicker(
    text: String,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val style = MaterialTheme.typography.titleMedium
    val color = MaterialTheme.colorScheme.onSurfaceVariant

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val fade = (TICKER_EDGE_FADE.toPx() / size.width).coerceIn(0f, 0.5f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.Transparent,
                        fade to Color.Black,
                        1f - fade to Color.Black,
                        1f to Color.Transparent
                    ),
                    blendMode = BlendMode.DstIn
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val viewportWidthPx = constraints.maxWidth.toFloat()
        val safeMarginPx = with(density) { 28.dp.toPx() }
        val velocityPxPerSec = with(density) { 42.dp.toPx() }

        SubcomposeLayout { constraints ->
            val measured = subcompose("ticker_text") {
                Text(
                    text = text,
                    style = style,
                    color = color,
                    maxLines = 1,
                    softWrap = false
                )
            }.first().measure(Constraints())

            val textWidthPx = measured.width.toFloat()
            val needsRunning = textWidthPx > (viewportWidthPx - safeMarginPx)

            layout(constraints.maxWidth, measured.height) {
                if (!needsRunning) {
                    val centerX = ((viewportWidthPx - textWidthPx) / 2f).toInt()
                    measured.placeRelative(centerX, 0)
                }
            }
        }

        var measuredTextWidth by remember(text) { mutableStateOf(0f) }

        SubcomposeLayout(modifier = Modifier.fillMaxWidth()) { constraints ->
            val placeable = subcompose("measure_only") {
                Text(
                    text = text,
                    style = style,
                    color = Color.Transparent,
                    maxLines = 1,
                    softWrap = false
                )
            }.first().measure(Constraints())

            if (measuredTextWidth != placeable.width.toFloat()) {
                measuredTextWidth = placeable.width.toFloat()
            }

            layout(constraints.maxWidth, placeable.height) { }
        }

        val shouldScroll = measuredTextWidth > 0f && measuredTextWidth > (viewportWidthPx - safeMarginPx)
        if (shouldScroll) {
            val offsetX = remember(text, viewportWidthPx, measuredTextWidth) {
                Animatable(viewportWidthPx)
            }

            LaunchedEffect(text, viewportWidthPx, measuredTextWidth) {
                val startX = viewportWidthPx
                val endX = -measuredTextWidth
                val durationMs = (((startX - endX) / velocityPxPerSec) * 1000f)
                    .toInt()
                    .coerceAtLeast(1500)

                while (isActive) {
                    offsetX.snapTo(startX)
                    offsetX.animateTo(
                        targetValue = endX,
                        animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
                    )
                }
            }

            SubcomposeLayout(modifier = Modifier.fillMaxWidth()) { constraints ->
                val placeable = subcompose("scrolling_headline") {
                    Text(
                        text = text,
                        style = style,
                        color = color,
                        maxLines = 1,
                        softWrap = false
                    )
                }.first().measure(Constraints())

                layout(constraints.maxWidth, placeable.height) {
                    placeable.placeRelative(offsetX.value.toInt(), 0)
                }
            }
        }
    }
}