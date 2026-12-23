@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.vinay.ledger.ui

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.vinay.ledger.AppState
import com.vinay.ledger.Route
import com.vinay.ledger.Tab

private data class TabDef(val tab: Tab, val label: String, val on: ImageVector, val off: ImageVector)

private val TABS = listOf(
    TabDef(Tab.LOG, "Ledger", Icons.Filled.Receipt, Icons.Outlined.Receipt),
    TabDef(Tab.REPORT, "Report", Icons.Filled.PieChart, Icons.Outlined.PieChart),
    TabDef(Tab.CARDS, "Cards", Icons.Filled.CreditCard, Icons.Outlined.CreditCard),
    TabDef(Tab.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings),
)

@Composable
fun LedgerApp(s: AppState, locked: Boolean, onUnlock: () -> Unit) {
    if (locked) { LockScreen(onUnlock); return }

    BackHandler(enabled = s.stack.isNotEmpty()) { s.pop() }
    BackHandler(enabled = s.stack.isEmpty() && s.tab != Tab.LOG) { s.tab = Tab.LOG }

    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.LocalOverscrollConfiguration provides null) {
    Box(Modifier.fillMaxSize()) {
        MainTabs(s)
        // Sub-screens slide in over the tabs, like a native navigation stack
        AnimatedContent(
            targetState = s.stack.size to s.stack.lastOrNull(),
            transitionSpec = {
                // like the original app's bottom sheets: slide up to open, slide down to close
                if (targetState.first > initialState.first)
                    ((slideInVertically(tween(300, easing = EaseSheet)) { it / 6 } + fadeIn(tween(220))) togetherWith ExitTransition.KeepUntilTransitionsFinished)
                        .apply { targetContentZIndex = 1f }
                else
                    (EnterTransition.None togetherWith (slideOutVertically(tween(200, easing = EaseSheetOut)) { it / 6 } + fadeOut(tween(180))))
                        .apply { targetContentZIndex = -1f }
            },
            contentKey = { it.first },
            label = "routes",
        ) { (_, route) ->
            if (route != null) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { RouteScreen(s, route) }
            } else Box(Modifier)
        }
    }
    }
}

@Composable
private fun RouteScreen(s: AppState, r: Route) {
    when (r) {
        is Route.EntryEdit -> EntryScreen(s, r)
        Route.Search -> SearchScreen(s)
        Route.Calendar -> CalendarScreen(s)
        Route.Trend -> TrendScreen(s, Modifier, back = true)
        Route.CardSettings -> CardSettings(s)
        is Route.SearchCat -> SearchScreen(s, r.cat, r.month)
        is Route.MoneyOut -> MoneyOutScreen(s, r.month)
        is Route.TypeList -> TypeListScreen(s, r.month, r.bucket)
        is Route.PlanEdit -> PlanScreen(s, r.month)
        Route.Budgets -> BudgetsScreen(s)
        Route.Categories -> CategoriesScreen(s)
        is Route.CatEdit -> CatEditScreen(s, r.id)
        Route.ReminderSettings -> ReminderScreen(s)
        Route.Import -> ImportScreen(s)
        Route.Export -> ExportScreen(s)
    }
}

@Composable
private fun MainTabs(s: AppState) {
    var fabExpanded by remember { mutableStateOf(true) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val shift = with(androidx.compose.ui.platform.LocalDensity.current) { 16.dp.roundToPx() }
    Scaffold(
        snackbarHost = { SnackbarHost(s.snackbar) },
        floatingActionButton = {
            AnimatedVisibility(s.tab == Tab.LOG, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                ExtendedFloatingActionButton(
                    text = { Text("Add expense") },
                    icon = { Icon(Icons.Filled.Add, null) },
                    expanded = fabExpanded,
                    onClick = { s.tick(); s.push(Route.EntryEdit(null)) },
                    containerColor = Purple,
                    contentColor = androidx.compose.ui.graphics.Color.White,
                )
            }
        },
        bottomBar = { CompactTabBar(s) },
    ) { pad ->
        val mod = Modifier.padding(bottom = pad.calculateBottomPadding())
        AnimatedContent(
            targetState = s.tab,
            transitionSpec = {
                val fwd = targetState.ordinal > initialState.ordinal
                (slideInHorizontally(tween(260, easing = EaseStd)) { if (fwd) shift else -shift } + fadeIn(tween(260, easing = EaseStd))) togetherWith fadeOut(tween(90))
            },
            label = "tabs",
        ) { tab ->
            when (tab) {
                Tab.LOG -> LogScreen(s, mod) { fabExpanded = it }
                Tab.REPORT -> ReportScreen(s, mod)
                Tab.CARDS -> CardsTab(ctx as com.vinay.ledger.MainActivity, mod.consumeWindowInsets(androidx.compose.foundation.layout.PaddingValues(bottom = pad.calculateBottomPadding())))
                Tab.SETTINGS -> SettingsScreen(s, mod)
            }
        }
    }
}

@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Fingerprint, null, tint = Purple, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(16.dp))
            Text("Ledger is locked", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(24.dp))
            Button(onClick = onUnlock) { Text("Unlock") }
        }
    }
}


/** Card Vault, living inside Ledger's Cards tab. Asks for the fingerprint when opened while locked. */
@Composable
private fun CardsTab(act: com.vinay.ledger.MainActivity, modifier: Modifier) {
    val host = act.cards
    val st = host.state
    // No screenshots while card details are on screen
    androidx.compose.runtime.DisposableEffect(Unit) {
        act.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        // Lock the cards the moment you switch to another tab
        onDispose { act.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE); st.lock() }
    }
    androidx.compose.runtime.LaunchedEffect(host.startCount) {
        kotlinx.coroutines.delay(300)
        if (st.session == null && st.file.exists() && st.bio && !st.showPasswordForm) st.bioUnlock()
    }
    Box(modifier.fillMaxSize()) {
        com.vinay.cardvault.ui.CardVaultTheme { com.vinay.cardvault.ui.CardVaultApp(st) }
    }
}


/** Card settings, opened from Ledger's Settings. Unlock first if the cards are locked. */
@Composable
private fun CardSettings(s: AppState) {
    val act = androidx.compose.ui.platform.LocalContext.current as com.vinay.ledger.MainActivity
    val st = act.cards.state
    androidx.compose.runtime.DisposableEffect(Unit) {
        act.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { st.lock(); act.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE) }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(300)
        if (st.session == null && st.file.exists() && st.bio && !st.showPasswordForm) st.bioUnlock()
    }
    BackHandler(enabled = st.stack.isNotEmpty()) { st.popNow() }
    com.vinay.cardvault.ui.CardVaultTheme {
        Box(Modifier.fillMaxSize().background(com.vinay.cardvault.ui.Bg)) {
            when {
                st.session == null -> com.vinay.cardvault.ui.LockScreen(st)
                st.stack.lastOrNull() == com.vinay.cardvault.Route.ChangePassword -> com.vinay.cardvault.ui.ChangePasswordScreen(st)
                else -> com.vinay.cardvault.ui.SettingsScreen(st, onBack = { s.pop() }, title = "Card settings")
            }
            androidx.compose.material3.SnackbarHost(st.snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp))
        }
    }
}


/** Slimmer bottom bar than Android's default (about 64dp instead of 80dp), same look. */
@Composable
private fun CompactTabBar(s: AppState) {
    androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        androidx.compose.foundation.layout.Row(
            Modifier.fillMaxWidth().navigationBarsPadding().height(64.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TABS.forEach { t ->
                val sel = s.tab == t.tab
                val pill by androidx.compose.animation.animateColorAsState(
                    if (sel) MaterialTheme.colorScheme.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent, label = "pill")
                androidx.compose.foundation.layout.Column(
                    Modifier.weight(1f).fillMaxHeight().clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null,
                    ) { if (!sel) { s.tick("tick"); s.tab = t.tab } },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                ) {
                    Box(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(pill).padding(horizontal = 18.dp, vertical = 3.dp)) {
                        Icon(if (sel) t.on else t.off, null, Modifier.size(22.dp),
                            tint = if (sel) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(t.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 3.dp),
                        color = if (sel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (sel) androidx.compose.ui.text.font.FontWeight.SemiBold else null)
                }
            }
        }
    }
}
