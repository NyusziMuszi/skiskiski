package com.eszter.skiskiski.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eszter.skiskiski.R
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.coroutines.launch

private val monthTitle = DateTimeFormatter.ofPattern("LLLL yyyy", Locale.UK)
private val spokenDay = DateTimeFormatter.ofPattern("d MMMM", Locale.UK)

private fun monthOf(day: Long): YearMonth = YearMonth.from(LocalDate.ofEpochDay(day))

/** A swipeable month, Monday first. Gym days are solid peaks, today is in bold, the trip is a striped peak with a flag. */
@Composable
fun MonthCalendar(gymDays: Set<Long>, tripDay: Long, today: Long, onDay: (Long) -> Unit) {
    val current = monthOf(today)
    val first = minOf(gymDays.minOrNull()?.let(::monthOf) ?: current, current.minusMonths(12))
    val last = maxOf(monthOf(tripDay), current).plusMonths(2)
    val count = ChronoUnit.MONTHS.between(first, last).toInt() + 1
    val pager = rememberPagerState(initialPage = ChronoUnit.MONTHS.between(first, current).toInt()) { count }
    val scope = rememberCoroutineScope()

    Column {
        val month = first.plusMonths(pager.currentPage.toLong())
        val visits = gymDays.count { monthOf(it) == month }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconAction(R.drawable.ic_prev, "Previous month") {
                scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(month.format(monthTitle), style = MaterialTheme.typography.titleMedium)
                Text(
                    if (visits == 1) "1 visit" else "$visits visits",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconAction(R.drawable.ic_next, "Next month") {
                scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                Text(
                    it,
                    Modifier.weight(1f),
                    MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
        HorizontalPager(state = pager, verticalAlignment = Alignment.Top) { page ->
            MonthGrid(first.plusMonths(page.toLong()), gymDays, tripDay, today, onDay)
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    gymDays: Set<Long>,
    tripDay: Long,
    today: Long,
    onDay: (Long) -> Unit,
) {
    val offset = month.atDay(1).dayOfWeek.value - 1
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        // Always six rows, so the page doesn't change height while swiping.
        repeat(6) { week ->
            Row(Modifier.fillMaxWidth().height(46.dp)) {
                repeat(7) { weekday ->
                    val number = week * 7 + weekday - offset + 1
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (number in 1..month.lengthOfMonth()) {
                            val date = month.atDay(number)
                            DayCell(date, gymDays, tripDay, today, onDay)
                        } else {
                            Spacer(Modifier.size(44.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, gymDays: Set<Long>, tripDay: Long, today: Long, onDay: (Long) -> Unit) {
    val day = date.toEpochDay()
    val gym = day in gymDays
    val trip = day == tripDay
    val colors = MaterialTheme.colorScheme
    // A gym day on the trip date is solid like any other, and keeps the flag.
    val striped = trip && !gym

    val ink = LocalExtraColors.current.ink
    val text = when {
        gym -> colors.onPrimary
        trip -> colors.onSurface
        day > today -> colors.onSurfaceVariant.copy(alpha = 0.6f)
        else -> colors.onSurface
    }
    val description = listOfNotNull(
        date.format(spokenDay),
        "today".takeIf { day == today },
        "gym day".takeIf { gym },
        "ski trip".takeIf { trip },
    ).joinToString(", ")

    Box(
        Modifier.size(width = 50.dp, height = 44.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(enabled = day <= today) { onDay(day) }
            .semantics { contentDescription = description },
    ) {
        Canvas(Modifier.matchParentSize()) {
            val centre = size.width / 2
            val base = 37.dp.toPx()
            // The trip's peak is lower, to leave room for the flag on top.
            val summit = Offset(centre, if (trip) 11.dp.toPx() else base - centre / PEAK_SLOPE)
            if (gym) snowPeak(summit, base, centre, ink, colors.onPrimary)
            if (striped) {
                val peak = mountainPath(summit, base, centre)
                clipPath(peak) { boldStripes(colors.onSurface) }
                // A clear patch, so the date isn't lost in the stripes.
                drawRoundRect(
                    colors.background,
                    topLeft = Offset(centre - 11.dp.toPx(), 21.dp.toPx()),
                    size = Size(22.dp.toPx(), 14.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
                drawPath(peak, colors.onSurface, style = Stroke(1.5.dp.toPx()))
            }
            if (trip) summitFlag(summit, colors.onSurface)
        }
        Text(
            date.dayOfMonth.toString(),
            Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
            color = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (gym || trip || day == today) FontWeight.Bold else FontWeight.Normal,
        )
    }
}
