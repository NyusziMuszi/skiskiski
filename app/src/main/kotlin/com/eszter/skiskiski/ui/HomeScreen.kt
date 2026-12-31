package com.eszter.skiskiski.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.eszter.skiskiski.data.AppSettings
import com.eszter.skiskiski.data.SetEntry
import com.eszter.skiskiski.logic.disc
import com.eszter.skiskiski.logic.gymDays
import com.eszter.skiskiski.logic.ring
import com.eszter.skiskiski.logic.visitsInLast7Days
import com.eszter.skiskiski.logic.visitsInWeek
import com.eszter.skiskiski.logic.visitsLeft
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val tripDate = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)

@Composable
fun HomeScreen(
    sets: List<SetEntry>,
    settings: AppSettings,
    today: Long,
    onDay: (Long) -> Unit,
    onLog: () -> Unit,
    onSettings: () -> Unit,
) {
    val days = remember(sets) { gymDays(sets) }
    val snow = rememberSnowBank("countdown", seed = 1)

    // In a box, so that snow can fall in front of the whole screen.
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Ski Ski Ski") {
                IconAction(DotIcons.settings, "Settings", onSettings)
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Countdown(days, settings, today, snow)
                Week(visitsInWeek(days, today), settings.weeklyGoal)
                MonthCalendar(days, settings.tripDay, today, onDay)
            }
            PlainButton(
                onClick = onLog,
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text("Log")
            }
        }
        Snowfall(snow, Modifier.matchParentSize())
    }
}

@Composable
private fun Countdown(days: Set<Long>, settings: AppSettings, today: Long, snow: SnowBank) {
    val toGo = settings.tripDay - today
    val extras = LocalExtraColors.current
    Card(
        // The space above is for the snow, which the scrolling list would otherwise cut off.
        Modifier.fillMaxWidth().padding(top = 12.dp).wholeDots().snowLayer(snow)
            .dotOutline(extras.cardEdge, pill = false, rounding = 4f),
        colors = CardDefaults.cardColors(
            containerColor = extras.panel,
            contentColor = extras.onPanel,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            if (toGo > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SegmentNumber(toGo.toString(), extras.onPanel, extras.panelUnlit, Modifier.align(Alignment.Bottom))
                    Text(
                        "${if (toGo == 1L) "day" else "days"} to ${settings.tripName}",
                        Modifier.align(Alignment.Bottom).onMatrix(text = true),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                val left = visitsLeft(days, today, settings.tripDay, settings.weeklyGoal)
                Text(
                    "$left more ${if (left == 1) "visit" else "visits"} remaining",
                    Modifier.padding(top = 12.dp),
                )
            } else {
                Text(
                    if (toGo == 0L) "${settings.tripName} is today!" else "${settings.tripName} has been and gone",
                    Modifier.onMatrix(text = true),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    if (toGo == 0L) LocalDate.ofEpochDay(settings.tripDay).format(tripDate)
                    else "Set the next date in Settings.",
                )
            }
        }
        if (toGo >= 0) {
            Skier(visitsInLast7Days(days, today), settings.weeklyGoal, Modifier.fillMaxWidth().aspectRatio(3f / 2f).fadeInFrom(extras.panel))
        }
    }
}

/** Blends the top of a picture into the [colour] above it, so there is no hard edge. */
private fun Modifier.fadeInFrom(colour: Color) = drawWithContent {
    drawContent()
    val depth = size.height * 0.2f
    drawRect(
        Brush.verticalGradient(listOf(colour, colour.copy(alpha = 0f)), endY = depth),
        size = Size(size.width, depth),
    )
}

private val done = listOf(disc(7), disc(5))
private val toDo = listOf(ring(7), ring(5))

/** One circle per visit wanted this week: a ring until it happens, then solid. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Week(visits: Int, goal: Int) {
    val extras = LocalExtraColors.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("This week", Modifier.onMatrix(text = true), style = MaterialTheme.typography.titleLarge)
        BoxWithConstraints(Modifier.weight(1f, fill = false)) {
            // Smaller circles if the big ones, and a dot between them, don't fit on a line.
            val size = if (dotSpan(goal * 8 - 1) <= maxWidth) 0 else 1
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(dotSpan(1)),
                verticalArrangement = Arrangement.spacedBy(dotSpan(1)),
            ) {
                repeat(goal) { index ->
                    if (index < visits) DotPicture(done[size], extras.ink)
                    else DotPicture(toDo[size], extras.waiting)
                }
            }
        }
        Text(
            "$visits of $goal",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
