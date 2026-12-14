package com.dumpphone.launcher

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import com.dumpphone.launcher.data.AppEntry
import com.dumpphone.launcher.data.HomeRoleManager
import com.dumpphone.launcher.data.LauncherViewModel
import com.dumpphone.launcher.data.isEssentialIn
import com.dumpphone.launcher.data.relativeLuminance
import com.dumpphone.launcher.ui.about.AboutScreen
import com.dumpphone.launcher.ui.apps.AllAppsScreen
import com.dumpphone.launcher.ui.components.DialogAction
import com.dumpphone.launcher.ui.components.RetroDialog
import com.dumpphone.launcher.ui.components.RetroText
import com.dumpphone.launcher.ui.home.HomeScreen
import com.dumpphone.launcher.ui.pin.PinPadOverlay
import com.dumpphone.launcher.ui.search.SearchOverlay
import com.dumpphone.launcher.ui.settings.SettingsScreen
import com.dumpphone.launcher.ui.theme.LocalRetroColors
import com.dumpphone.launcher.ui.theme.Vt323
import com.dumpphone.launcher.ui.theme.rememberRetroColors
import com.dumpphone.launcher.ui.theme.retroPanel
import com.dumpphone.launcher.ui.theme.scanlines
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LauncherRoot()
        }
    }
}

@Composable
private fun LauncherRoot(vm: LauncherViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val alwaysUnlocked by vm.alwaysUnlocked.collectAsStateWithLifecycle()

    val colors = rememberRetroColors(
        bgHex = state.settings.colors.bg,
        inkHex = state.settings.colors.ink
    )

    val view = LocalView.current
    val window = view.context.findActivity()?.window
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refreshApps()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SideEffect {
        if (window != null) {
            window.setBackgroundDrawable(ColorDrawable(colors.bg.toArgb()))
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = colors.bg.toArgb()
            if (Build.VERSION.SDK_INT >= 29) {
                window.isNavigationBarContrastEnforced = false
            }
            val controller = WindowCompat.getInsetsController(window, view)
            val lightBars = relativeLuminance(colors.bg.toArgb()) > 0.4
            controller.isAppearanceLightStatusBars = lightBars
            controller.isAppearanceLightNavigationBars = lightBars
        }
    }

    CompositionLocalProvider(LocalRetroColors provides colors) {
        LauncherContent(
            vm = vm,
            apps = apps,
            alwaysUnlocked = alwaysUnlocked
        )
    }
}

@Composable
private fun LauncherContent(
    vm: LauncherViewModel,
    apps: List<AppEntry>,
    alwaysUnlocked: Set<String>
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val colors = LocalRetroColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var settingsOpen by remember { mutableStateOf(false) }
    var aboutOpen by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var pinTarget by remember { mutableStateOf<AppEntry?>(null) }
    var homePromptOpen by remember { mutableStateOf(false) }
    var unlockUntil by remember { mutableLongStateOf(0L) }
    var message by remember { mutableStateOf<String?>(null) }
    var gridDragging by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(initialPage = 1) { 3 }

    LaunchedEffect(Unit) {
        if (HomeRoleManager.shouldPrompt(context)) {
            homePromptOpen = true
            HomeRoleManager.markPrompted(context)
        }
    }

    LaunchedEffect(Unit) {
        vm.events.collect { text ->
            message = text
            delay(2_000L)
            if (message == text) message = null
        }
    }

    fun launchEntry(entry: AppEntry) {
        if (entry.isSettings) {
            settingsOpen = true
        } else {
            vm.launchApp(entry)
        }
    }

    fun handleAppClick(entry: AppEntry) {
        val onGrid = entry.isEssentialIn(state.essentials.slots)
        val unlocked = entry.isSettings ||
            onGrid ||
            entry.packageName in alwaysUnlocked ||
            (unlockUntil > 0L && SystemClock.elapsedRealtime() < unlockUntil)
        if (unlocked) {
            launchEntry(entry)
        } else {
            pinTarget = entry
        }
    }

    BackHandler(
        enabled = !settingsOpen && !aboutOpen && pinTarget == null &&
            !searchOpen && !homePromptOpen
    ) {
        if (pagerState.currentPage != 1) {
            scope.launch { pagerState.animateScrollToPage(1) }
        }
    }

    val searchProvider = state.settings.searchProviders
        .firstOrNull { it.id == state.settings.searchProviderId }
        ?: state.settings.searchProviders.firstOrNull()
    val aiProvider = state.settings.aiProviders
        .firstOrNull { it.id == state.settings.aiProviderId }
        ?: state.settings.aiProviders.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            when {
                settingsOpen -> {
                    SettingsScreen(
                        state = state,
                        apps = apps,
                        vm = vm,
                        onBack = { settingsOpen = false },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                aboutOpen -> {
                    AboutScreen(
                        onBack = { aboutOpen = false },
                        onOpenUrl = { vm.openUrl(it) },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                else -> {
                    val overlayVisible = searchOpen || pinTarget != null
                    val blurModifier = if (Build.VERSION.SDK_INT >= 31 && overlayVisible) {
                        Modifier.blur(8.dp)
                    } else {
                        Modifier
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(blurModifier)
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = !gridDragging,
                            modifier = Modifier.fillMaxSize(),
                            key = { it }
                        ) { page ->
                            if (page == 1) {
                                HomeScreen(
                                    state = state,
                                    apps = apps,
                                    onSearchClick = { searchOpen = true },
                                    onAppClick = { launchEntry(it) },
                                    onRemoveEssential = { vm.removeEssential(it) },
                                    onMoveEssential = { from, to -> vm.moveEssential(from, to) },
                                    onDragActiveChange = { gridDragging = it },
                                    onRequestUsageAccess = { vm.requestUsageAccess() }
                                )
                            } else {
                                AllAppsScreen(
                                    state = state,
                                    apps = apps,
                                    alwaysUnlocked = alwaysUnlocked,
                                    onAppClick = { handleAppClick(it) },
                                    onAddEssential = { vm.addEssential(it) },
                                    onRemoveEssential = { vm.removeEssential(it) },
                                    onOpenAppInfo = { vm.openAppInfo(it) },
                                    onOpenSettings = { settingsOpen = true },
                                    onOpenAbout = { aboutOpen = true }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (searchOpen) {
            SearchOverlay(
                searchProvider = searchProvider,
                aiProvider = aiProvider,
                onOpenSettings = {
                    searchOpen = false
                    settingsOpen = true
                },
                onOpenUrl = { vm.openUrl(it) },
                onClosed = { searchOpen = false },
                modifier = Modifier.safeDrawingPadding()
            )
        }

        val target = pinTarget
        if (target != null) {
            PinPadOverlay(
                target = target,
                settings = state.settings,
                onSuccess = {
                    pinTarget = null
                    val minutes = state.settings.unlockWindowMinutes
                    if (minutes > 0) {
                        unlockUntil = SystemClock.elapsedRealtime() + minutes * 60_000L
                    }
                    launchEntry(target)
                },
                onCancel = { pinTarget = null },
                modifier = Modifier.safeDrawingPadding()
            )
        }

        if (homePromptOpen) {
            RetroDialog(
                title = "SET AS HOME APP?",
                message = "CHOOSE DUMB PHONE AS THE HOME APP IN THE NEXT SCREEN " +
                    "SO IT OPENS WHEN YOU PRESS HOME.",
                onDismiss = { homePromptOpen = false },
                actions = listOf(
                    DialogAction("OPEN HOME SETTINGS") {
                        HomeRoleManager.requestDefaultHome(context)
                    },
                    DialogAction("NOT NOW") {}
                )
            )
        }

        val shownMessage = message
        if (shownMessage != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(24.dp)
                    .retroPanel(colors.ink, colors.bg)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                RetroText(
                    text = shownMessage,
                    style = TextStyle(fontFamily = Vt323, fontSize = 22.sp),
                    color = colors.ink,
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .scanlines(colors.scanline)
        )
    }
}

private fun Context.findActivity(): Activity? {
    var context: Context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}
