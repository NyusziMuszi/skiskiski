package com.eszter.skiskiski.ui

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eszter.skiskiski.logic.disc
import com.eszter.skiskiski.logic.dotPattern
import com.eszter.skiskiski.logic.ring
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.coroutines.launch

private val monthTitle = DateTimeFormatter.ofPattern("LLLL yyyy", Locale.UK)
private val spokenDay = DateTimeFormatter.ofPattern("d MMMM", Locale.UK)

/** Stands on top of a circle 11 dots across. */
private val flag = dotPattern(
    """
    .....####..
    .....#####.
    .....####..
    .....#.....
    .....#.....
    """,
)
private val gymDay = disc(15)
private val tripDate = flag + ring(11)
private val tripGymDay = flag + disc(11)

private fun monthOf(day: Long): YearMonth = YearMonth.from(LocalDate.ofEpochDay(day))

/**
 * A swipeable month, Monday first. Gym days are discs of dots, today is in bold, the trip is a ring
 * with a flag. A gym day on the trip date is solid like any other, and keeps the flag.
 */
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
            IconAction(DotIcons.previous, "Previous month") {
                scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(month.format(monthTitle), Modifier.onMatrix(text = true), style = MaterialTheme.typography.titleLarge)
                Text(
                    if (visits == 1) "1 visit" else "$visits visits",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconAction(DotIcons.next, "Next month") {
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
            .clip(AppCorner)
            .clickable(enabled = day <= today) { onDay(day) }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        val circle = when {
            gym && trip -> tripGymDay
            gym -> gymDay
            trip -> tripDate
            else -> null
        }
        if (circle != null) DotPicture(circle, if (gym) ink else SolidColor(colors.onSurface))
        val number = date.dayOfMonth.toString()
        val style = MaterialTheme.typography.bodyMedium.copy(
            fontWeight = if (gym || trip || day == today) FontWeight.Bold else FontWeight.Normal,
        )
        // In the middle of the circle, which is lower down when there is a flag on it.
        Box(Modifier.padding(top = if (trip) dotSpan(flag.height) else 0.dp)) {
            // A rim round the figures, to keep them clear of the dots behind.
            val rim = when {
                gym -> colors.primary
                trip -> colors.background
                else -> null
            }
            if (rim != null) {
                val width = with(LocalDensity.current) { 3.dp.toPx() }
                Text(
                    number,
                    Modifier.clearAndSetSemantics {},
                    color = rim,
                    style = style.copy(drawStyle = Stroke(width, join = StrokeJoin.Round)),
                )
            }
            Text(number, color = text, style = style)
        }
    }
}
