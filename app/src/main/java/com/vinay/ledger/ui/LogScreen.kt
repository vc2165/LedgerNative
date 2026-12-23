@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.vinay.ledger.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.draggable
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import com.vinay.ledger.data.inMonth
import com.vinay.ledger.data.mShort
import com.vinay.ledger.data.today
import com.vinay.ledger.AppState
import com.vinay.ledger.Route
import com.vinay.ledger.data.Bucket
import com.vinay.ledger.data.Entry
import com.vinay.ledger.data.MonthStats
import com.vinay.ledger.data.YearMonthDays
import com.vinay.ledger.data.addMonth
import com.vinay.ledger.data.bucketOf
import com.vinay.ledger.data.cat
import com.vinay.ledger.data.dayLabel
import com.vinay.ledger.data.inr
import com.vinay.ledger.data.mLong
import com.vinay.ledger.data.monthsWithData
import com.vinay.ledger.data.stats
import com.vinay.ledger.data.thisMonth
import java.time.LocalDate

/** Month title + arrows, shared by Ledger and Report. Swiping sideways also changes month. */
fun Modifier.monthSwipe(s: AppState): Modifier = this.pointerInput(Unit) {
    // Only a deliberate swipe changes month: at least 35% of the screen width, clearly sideways
    // (2.5x more horizontal than vertical) and done within about half a second.
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val t0 = down.uptimeMillis
        var dx = 0f
        var dy = 0f
        var ended = false
        var taken = false // a row swipe or list scroll used this gesture
        while (!ended) {
            val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Final)
            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
            if (ch.isConsumed) taken = true
            dx += ch.position.x - ch.previousPosition.x
            dy += ch.position.y - ch.previousPosition.y
            if (!ch.pressed) {
                ended = true
                val quick = ch.uptimeMillis - t0 < 550
                if (!taken && quick && kotlin.math.abs(dx) > size.width * 0.35f && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 2.5f)
                    shiftMonth(s, if (dx < 0) 1 else -1)
            }
        }
    }
}

fun shiftMonth(s: AppState, n: Int) { s.tick("tick"); s.month = addMonth(s.month, n) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthBar(s: AppState, scroll: androidx.compose.material3.TopAppBarScrollBehavior, search: Boolean) {
    LargeTopAppBar(
        title = {
            Column {
                Text(mLong(s.month) + if (s.month.take(4) != thisMonth().take(4)) " " + s.month.take(4) else "")
            }
        },
        actions = {
            IconButton(onClick = { shiftMonth(s, -1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month") }
            IconButton(onClick = { shiftMonth(s, 1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month") }
            if (search) IconButton(onClick = { s.push(Route.Calendar) }) { Icon(Icons.Outlined.CalendarMonth, "Calendar") }
            if (search) IconButton(onClick = { s.push(Route.Search) }) { Icon(Icons.Filled.Search, "Search") }
        },
        scrollBehavior = scroll,
        colors = TopAppBarDefaults.largeTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(s: AppState, modifier: Modifier, onFab: (Boolean) -> Unit) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = { MonthBar(s, scroll, search = true) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { pad ->
        var prev by remember { mutableStateOf(s.month) }
        val shift = with(androidx.compose.ui.platform.LocalDensity.current) { 16.dp.roundToPx() }
        AnimatedContent(
            targetState = s.month,
            transitionSpec = {
                val fwd = targetState > initialState
                (slideInHorizontally(tween(260, easing = EaseStd)) { if (fwd) shift else -shift } + fadeIn(tween(260, easing = EaseStd))) togetherWith
                    fadeOut(tween(90))
            },
            modifier = Modifier.padding(top = pad.calculateTopPadding()).fillMaxSize().monthSwipe(s),
            label = "month",
        ) { month -> MonthLog(s, month, onFab) }
        LaunchedEffect(s.month) { prev = s.month }
    }
}

@Composable
private fun MonthLog(s: AppState, k: String, onFab: (Boolean) -> Unit) {
    val d = s.data
    val st = remember(d, k) { d.stats(k) }
    val days = remember(st) {
        st.es.groupBy { it.date }.toSortedMap(compareByDescending { it }).map { (date, l) -> date to l.sortedByDescending { it.created } }
    }
    val list = rememberLazyListState()
    // Shrink the Add button while scrolling down, grow it back when scrolling up
    LaunchedEffect(list) {
        var last = 0
        snapshotFlow { list.firstVisibleItemIndex * 10000 + list.firstVisibleItemScrollOffset }.collect { y ->
            if (y > last + 20) onFab(false) else if (y < last - 20 || y < 50) onFab(true)
            last = y
        }
    }
    LazyColumn(flingBehavior = rememberCalmFling(), state = list, contentPadding = PaddingValues(bottom = 96.dp), modifier = Modifier.fillMaxSize()) {
        item(key = "hero") { Hero(s, st) }
        if (k == thisMonth() && LocalDate.now().dayOfMonth <= 7 && s.summaryDismissed != addMonth(k, -1) && d.inMonth(addMonth(k, -1)).isNotEmpty()) {
            item(key = "summary") { MonthSummaryCard(s, addMonth(k, -1)) }
        }
        item(key = "quick") { QuickStats(s, st) }
        if (days.isEmpty()) {
            item(key = "empty") {
                SectionCard {
                    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Nothing logged in ${mLong(k)}", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Muted(if (d.entries.isNotEmpty()) "Add an expense to start this month." else "Add your first expense, or restore a backup from Settings.")
                    }
                }
            }
        }
        days.forEach { (date, es) ->
            item(key = "d$date") { DayCard(s, date, es) }
        }
    }
}

@Composable
private fun Hero(s: AppState, st: MonthStats) {
    val d = s.data
    val k = st.key
    // Same point last month: up to today's date for the current month, whole month otherwise
    val prevKey = addMonth(k, -1)
    val isNow = k == thisMonth()
    val dayNow = LocalDate.now().dayOfMonth
    val prevSoFar = remember(d, k) {
        d.inMonth(prevKey).filter { !isNow || it.date.substring(8).toInt() <= dayNow }.sumOf { it.amount }
    }
    val hasPrev = remember(d, k) { d.inMonth(prevKey).isNotEmpty() }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(26.dp), color = Color.Transparent,
    ) {
        Column(Modifier.background(Brush.linearGradient(listOf(PurpleDeep, Purple, Color(0xFF6A3FD6)))).padding(20.dp)) {
            val salary = st.inc.salary
            val pending = st.pendingList.sumOf { it.amount }
            if (salary > 0) {
                // A · Left to spend first: what's still free after savings, spending and unpaid bills
                Text(if (isNow) "Left to spend this month" else "Left in ${mLong(k)}", color = Color.White.copy(alpha = .78f), style = MaterialTheme.typography.bodyMedium)
                val shown by animateFloatAsState(st.net.toFloat(), tween(380, easing = EaseStd), label = "left")
                Text(
                    if (st.net < 0) "Over by ${inr(-shown.toDouble())}" else inr(shown.toDouble()),
                    color = if (st.net < 0) Color(0xFFFFC2C2) else Color.White, fontSize = 38.sp, fontWeight = FontWeight.SemiBold,
                )
                if (isNow && st.net > 0) {
                    val daysLeft = YearMonthDays(k) - dayNow + 1
                    Text("${inr(st.net / daysLeft)} a day for the next $daysLeft day${if (daysLeft > 1) "s" else ""}",
                        color = Color.White.copy(alpha = .85f), style = MaterialTheme.typography.bodyMedium)
                }
                // Overview bar (unchanged): spent / saved / left of salary. Tap for the full breakdown.
                val spentF = ((st.total + pending) / salary).toFloat().coerceIn(0f, 1f)
                val savedF = (st.saved / salary).toFloat().coerceIn(0f, 1f - spentF)
                Column(Modifier.padding(top = 14.dp).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { s.tick(); s.push(Route.MoneyOut(k)) }) {
                    Row(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = .18f))) {
                        if (spentF > 0f) Box(Modifier.weight(spentF).fillMaxHeight().background(Color(0xFFFFB38A)))
                        if (savedF > 0f) Box(Modifier.weight(savedF).fillMaxHeight().background(Color(0xFFC9B8FF)))
                        val rest = 1f - spentF - savedF
                        if (rest > 0.001f) Spacer(Modifier.weight(rest))
                    }
                    // Three neat columns under the bar: Spent · Saved · Salary
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                        val pc = { x: Double -> "${Math.round(x / salary * 100)}%" }
                        LegendCol(Color(0xFFFFB38A), "Spent", inr(st.total + pending), Modifier.weight(1f), pc(st.total + pending))
                        LegendCol(Color(0xFFC9B8FF), "Saved", inr(st.saved), Modifier.weight(1f), pc(st.saved))
                        LegendCol(null, "Salary", inr(salary), Modifier.weight(1f), "Left ${Math.round(st.net.coerceAtLeast(0.0) / salary * 100)}%", end = true)
                    }
                }
            } else {
                Text("Spent this month", color = Color.White.copy(alpha = .78f), style = MaterialTheme.typography.bodyMedium)
                val shown by animateFloatAsState(st.total.toFloat(), tween(380, easing = EaseStd), label = "total")
                Text(inr(shown.toDouble()), color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.SemiBold)
            }
            if (hasPrev) {
                val diff = st.total - prevSoFar
                val txt = when {
                    kotlin.math.abs(diff) < 1 -> "Spent same as ${mShort(prevKey)}"
                    diff > 0 -> "Spent ${inr(diff)} more than ${mShort(prevKey)}"
                    else -> "Spent ${inr(-diff)} less than ${mShort(prevKey)}"
                } + if (isNow) " by this date" else ""
                Text(
                    txt, color = Color.White, style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 16.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = .16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            if (st.pendingList.isNotEmpty()) {
                Row(Modifier.padding(top = 10.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    st.pendingList.forEach { bill ->
                        Text(
                            "Due: ${bill.name} ${inr(bill.amount)}", color = Color.White, style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.clip(RoundedCornerShape(50)).border(1.dp, Color.White.copy(alpha = .4f), RoundedCornerShape(50))
                                .clickable { s.push(Route.EntryEdit(null, preDesc = bill.name, preAmt = bill.amount, preFixed = true)) }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendCol(dot: Color?, label: String, value: String, modifier: Modifier, sub: String? = null, end: Boolean = false) {
    Column(modifier, horizontalAlignment = if (end) Alignment.End else Alignment.Start) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (dot != null) { Dot(dot); Spacer(Modifier.width(5.dp)) }
            Text(label, color = Color.White.copy(alpha = .7f), style = MaterialTheme.typography.labelSmall)
        }
        Text(value, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
        if (sub != null) Text(sub, color = Color.White.copy(alpha = .7f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun Dot(c: Color) = Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(c))

/** Today (or biggest day) + daily average. */
@Composable
private fun QuickStats(s: AppState, st: MonthStats) {
    if (st.es.isEmpty()) return
    val d = s.data
    val isNow = st.key == thisMonth()
    val days = if (isNow) LocalDate.now().dayOfMonth else YearMonthDays(st.key)
    val heading = if (isNow) monthInsight(s, st) else null
    // One compact card: Today · Daily avg · Heading for (with dividers), same side margins as the hero
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest).height(IntrinsicSize.Min).padding(vertical = 12.dp),
    ) {
        if (isNow) StatTile("Today", inr(st.es.filter { it.date == today() }.sumOf { it.amount }), Modifier.weight(1f))
        else {
            val big = st.es.groupBy { it.date }.maxByOrNull { e -> e.value.sumOf { it.amount } }
            StatTile("Biggest day", big?.let { inr(it.value.sumOf { x -> x.amount }) } ?: "—", Modifier.weight(1f),
                big?.let { "${it.key.takeLast(2).toInt()} ${mShort(st.key)}" })
        }
        StatDivider()
        StatTile("Daily avg", inr(st.total / days.coerceAtLeast(1)), Modifier.weight(1f))
        if (heading != null) {
            StatDivider()
            StatTile("Heading for", heading.first, Modifier.weight(1f), "usual ${heading.second}",
                subColor = if (heading.third) Bad else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StatDivider() = Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = .5f)))

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier, sub: String? = null, subColor: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Column(modifier.padding(horizontal = 14.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
        if (sub != null) Text(sub, style = MaterialTheme.typography.labelSmall, color = subColor, maxLines = 1)
    }
}

/** One short line: where this month's total is heading vs a usual month. */
private fun monthInsight(s: AppState, st: MonthStats): Triple<String, String, Boolean>? {
    val d = s.data
    val day = LocalDate.now().dayOfMonth
    if (day < 7 || st.total <= 0) return null
    val prev = (1..3).map { d.stats(addMonth(st.key, -it)) }.filter { it.es.isNotEmpty() }
    if (prev.isEmpty()) return null
    val usual = prev.sumOf { it.total } / prev.size
    // Fixed bills already paid count once; only the rest is projected forward
    val fixed = st.b[Bucket.FIXED]!!
    val p = fixed + (st.total - fixed) / day * YearMonthDays(st.key) + st.pendingList.sumOf { it.amount }
    fun k(x: Double) = if (x >= 1000) "₹${Math.round(x / 1000)}k" else inr(x)
    return Triple(k(p), k(usual), p > usual * 1.05)
}

@Composable
private fun DayCard(s: AppState, date: String, es: List<Entry>) {
    SectionCard {
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            Text(dayLabel(date), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(inr(es.sumOf { it.amount }), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        es.forEachIndexed { i, e ->
            if (i > 0) HorizontalDivider(Modifier.padding(start = 56.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
            androidx.compose.runtime.key(e.id) { SwipeEntry(s, e) }
        }
    }
}

/**
 * Swipe left to delete, made deliberate: it only deletes if you drag past half the row's width
 * and let go there. A quick flick never deletes. Crossing the halfway point gives a small tick
 * and the label changes to "Release to delete".
 */
@Composable
fun SwipeEntry(s: AppState, e: Entry) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val off = remember { androidx.compose.animation.core.Animatable(0f) }
    var width by remember { mutableStateOf(1f) }
    val past = off.value < -width * 0.6f
    LaunchedEffect(past) { if (past) s.tick("tick") }
    Box(Modifier.fillMaxWidth().onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }) {
        if (off.value < -1f) {
            val bg by animateColorAsState(if (past) Bad else Color(0xFFF3B9BE), label = "bg")
            Row(
                Modifier.matchParentSize().clip(RoundedCornerShape(14.dp)).background(bg).padding(end = 20.dp),
                horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (past) "Release to delete" else "Delete", color = if (past) Color.White else Bad, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Outlined.Delete, null, tint = if (past) Color.White else Bad)
            }
        }
        Box(
            Modifier
                .offset { androidx.compose.ui.unit.IntOffset(off.value.toInt(), 0) }
                .draggable(
                    state = androidx.compose.foundation.gestures.rememberDraggableState { d ->
                        scope.launch { off.snapTo((off.value + d).coerceIn(-width, 0f)) }
                    },
                    orientation = androidx.compose.foundation.gestures.Orientation.Horizontal,
                    onDragStopped = {
                        if (off.value < -width * 0.6f) {
                            off.animateTo(-width, tween(160))
                            deleteEntry(s, e)
                        } else off.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.8f))
                    },
                )
        ) { EntryRow(s, e) { s.push(Route.EntryEdit(e.id)) } }
    }
}

@Composable
fun EntryRow(s: AppState, e: Entry, showDate: Boolean = false, onClick: () -> Unit) {
    val d = s.data
    val c = d.cat(e.cat)
    val b = d.bucketOf(e)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CatAvatar(d.catIcon(e.cat), d.catColor(e.cat))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(e.desc, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row {
                Text(c.name + if (showDate) ", ${com.vinay.ledger.data.shortDate(e.date)}" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (b != Bucket.RECURRING) Text("  ${b.label}", style = MaterialTheme.typography.bodySmall, color = Warn)
            }
        }
        Text(inr(e.amount, true), fontWeight = FontWeight.SemiBold)
    }
}

fun deleteEntry(s: AppState, e: Entry) {
    s.tick("reject")
    s.update { it.copy(entries = it.entries.filter { x -> x.id != e.id }) }
    s.toast("Deleted ${e.desc}", "Undo") { s.update { it.copy(entries = it.entries + e) } }
}

@Composable
fun rememberMonths(s: AppState) = remember(s.data) { s.data.monthsWithData() }
