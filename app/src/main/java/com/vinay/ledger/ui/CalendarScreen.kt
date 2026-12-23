@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vinay.ledger.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vinay.ledger.AppState
import com.vinay.ledger.Route
import com.vinay.ledger.data.Bucket
import com.vinay.ledger.data.Entry
import com.vinay.ledger.data.YearMonthDays
import com.vinay.ledger.data.addMonth
import com.vinay.ledger.data.bucketOf
import com.vinay.ledger.data.cat
import com.vinay.ledger.data.dayLabel
import com.vinay.ledger.data.inMonth
import com.vinay.ledger.data.inr
import com.vinay.ledger.data.mFull
import com.vinay.ledger.data.mLong
import com.vinay.ledger.data.mShort
import com.vinay.ledger.data.stats
import com.vinay.ledger.data.resolve
import com.vinay.ledger.data.today
import java.time.LocalDate
import java.time.YearMonth

private val HeatColors = listOf(Color(0xFFEEEDFE), Color(0xFFCECBF6), Color(0xFFAFA9EC), Color(0xFF7F77DD), Color(0xFF534AB7))

/** Month calendar shaded by how much was spent each day; tap a day to see its expenses. */
@Composable
fun CalendarScreen(s: AppState) {
    val d = s.data
    val k = s.month
    val ym = YearMonth.parse(k)
    val byDay = remember(d, k) { d.inMonth(k).groupBy { it.date } }
    val totals = remember(byDay) { byDay.mapValues { (_, l) -> l.sumOf { it.amount } } }
    var picked by remember(k) { mutableStateOf(if (k == today().take(7)) today() else totals.maxByOrNull { it.value }?.key) }
    // shade levels from the month's own spread, so one huge bill doesn't wash out every other day
    val sorted = totals.values.sorted()
    fun level(v: Double): Int {
        if (v <= 0 || sorted.isEmpty()) return -1
        val rank = sorted.indexOfFirst { it >= v }.coerceAtLeast(0).toFloat() / sorted.size
        return (rank * HeatColors.size).toInt().coerceIn(0, HeatColors.size - 1)
    }
    Scaffold(topBar = {
        SubBar(mFull(k), { s.pop() }) {
            IconButton(onClick = { s.month = addMonth(k, -1); s.tick("tick") }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month") }
            IconButton(onClick = { s.month = addMonth(k, 1); s.tick("tick") }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month") }
        }
    }) { pad ->
        val pickedList = picked?.let { p -> byDay[p].orEmpty().sortedByDescending { it.created } }.orEmpty()
        LazyColumn(flingBehavior = rememberCalmFling(), modifier = Modifier.padding(pad), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                SectionCard {
                    Row(Modifier.fillMaxWidth()) {
                        Text("Spent", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(inr(totals.values.sum()), fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                            Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    val offset = ym.atDay(1).dayOfWeek.value - 1 // Monday first
                    val cells = offset + ym.lengthOfMonth()
                    val todayStr = today()
                    for (row in 0 until (cells + 6) / 7) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (col in 0 until 7) {
                                val dayNum = row * 7 + col - offset + 1
                                Box(Modifier.weight(1f).aspectRatio(1f).padding(vertical = 2.dp)) {
                                    if (dayNum in 1..ym.lengthOfMonth()) {
                                        val date = ym.atDay(dayNum).toString()
                                        val v = totals[date] ?: 0.0
                                        val lv = level(v)
                                        val bg = if (lv >= 0) HeatColors[lv] else Color.Transparent
                                        val dark = lv >= 3
                                        val future = date > todayStr
                                        Box(
                                            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(bg)
                                                .then(if (date == picked) Modifier.border(2.dp, PurpleDeep, RoundedCornerShape(10.dp)) else Modifier)
                                                .clickable { picked = date; s.tick("tick") },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                "$dayNum", fontSize = 13.sp,
                                                fontWeight = if (date == todayStr) FontWeight.Bold else FontWeight.Normal,
                                                color = when { dark -> Color.White; future -> MaterialTheme.colorScheme.outline; else -> MaterialTheme.colorScheme.onSurface },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Less", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HeatColors.forEach { c -> Spacer(Modifier.width(4.dp)); Box(Modifier.size(width = 16.dp, height = 10.dp).clip(RoundedCornerShape(3.dp)).background(c)) }
                        Spacer(Modifier.width(4.dp))
                        Text("More", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            picked?.let { p ->
                item {
                    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 2.dp)) {
                        Text(dayLabel(p), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        Text(inr(totals[p] ?: 0.0), style = MaterialTheme.typography.titleSmall)
                    }
                }
                if (pickedList.isEmpty()) item { Muted("Nothing spent this day.", Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) }
                items(pickedList, key = { it.id }) { e ->
                    Box(Modifier.padding(horizontal = 16.dp)) { EntryRow(s, e) { s.push(Route.EntryEdit(e.id)) } }
                }
            }
        }
    }
}

/** Short recap of last month, shown on the Ledger tab in the first week of a new month. */
@Composable
fun MonthSummaryCard(s: AppState, k: String) {
    val d = s.data
    val st = remember(d, k) { d.stats(k) }
    val prev = remember(d, k) { d.stats(addMonth(k, -1)) }
    val biggest = remember(st) { st.es.groupBy { it.date }.maxByOrNull { e -> e.value.sumOf { it.amount } } }
    // top everyday category: leave out fixed bills like rent, which always win
    val topCat = remember(st) {
        st.es.filter { d.bucketOf(it) != Bucket.FIXED }.groupBy { d.resolve(it.cat) }
            .mapValues { (_, l) -> l.sumOf { it.amount } }.maxByOrNull { it.value }
    }
    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), shape = RoundedCornerShape(22.dp), color = Color.Transparent) {
        Column(Modifier.background(Brush.linearGradient(listOf(Color(0xFF26215C), PurpleDeep))).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Your ${mLong(k)}", Modifier.weight(1f), color = Color(0xFFAFA9EC), style = MaterialTheme.typography.labelLarge)
                Icon(Icons.Filled.Close, "Dismiss", tint = Color.White.copy(alpha = .7f),
                    modifier = Modifier.size(20.dp).clip(RoundedCornerShape(10.dp)).clickable { s.dismissSummary(k) })
            }
            Text(
                (if (st.saved > 0) "Saved ${inr(st.saved)} · " else "") + "Spent ${inr(st.total)}",
                color = Color.White, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 2.dp),
            )
            Spacer(Modifier.height(12.dp))
            Row {
                SumCell("Biggest day", biggest?.let { "${dayLabel(it.key)} · ${inr(it.value.sumOf { x -> x.amount })}" } ?: "—", Modifier.weight(1f))
                SumCell("Top category", topCat?.let { "${d.cat(it.key).name} · ${inr(it.value)}" } ?: "—", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row {
                SumCell("Delivery orders", if (st.delivN > 0) "${st.delivN} · ${inr(st.delivSum)}" else "None", Modifier.weight(1f))
                SumCell(
                    "vs ${mShort(addMonth(k, -1))}",
                    if (prev.total <= 0) "—" else (st.total - prev.total).let { if (it > 0) "${inr(it)} more" else "${inr(-it)} less" },
                    Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SumCell(label: String, value: String, modifier: Modifier) {
    Column(modifier.padding(end = 8.dp)) {
        Text(label, color = Color(0xFFAFA9EC), fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 13.5.sp, maxLines = 2)
    }
}
