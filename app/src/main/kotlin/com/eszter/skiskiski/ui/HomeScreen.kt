package com.eszter.skiskiski.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eszter.skiskiski.R
import com.eszter.skiskiski.data.AppSettings
import com.eszter.skiskiski.data.SetEntry
import com.eszter.skiskiski.logic.gymDays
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

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Ski Ski Ski") {
            IconAction(R.drawable.ic_settings, "Settings", onSettings)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Countdown(days, settings, today)
            Week(visitsInWeek(days, today), settings.weeklyGoal)
            MonthCalendar(days, settings.tripDay, today, onDay)
        }
        OutlinedButton(
            onClick = onLog,
            modifier = Modifier.fillMaxWidth()
                .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 8.dp + MenuSlope),
        ) {
            Text("Log")
        }
    }
}

@Composable
private fun Countdown(days: Set<Long>, settings: AppSettings, today: Long) {
    val toGo = settings.tripDay - today
    val extras = LocalExtraColors.current
    Card(
        Modifier.fillMaxWidth().cardOutline(extras.cardEdge),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.fillMaxWidth().background(extras.hero).padding(20.dp)) {
            val date = LocalDate.ofEpochDay(settings.tripDay).format(tripDate)
            if (toGo > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        toGo.toString(),
                        Modifier.alignByBaseline(),
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "${if (toGo == 1L) "day" else "days"} to ${settings.tripName}",
                        Modifier.alignByBaseline(),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                val left = visitsLeft(days, today, settings.tripDay, settings.weeklyGoal)
                Text("$date · up to $left more visits at ${settings.weeklyGoal} a week")
            } else {
                Text(
                    if (toGo == 0L) "${settings.tripName} is today!" else "${settings.tripName} has been and gone",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(if (toGo == 0L) date else "Set the next date in Settings.")
            }
        }
        if (toGo >= 0) {
            Skier(visitsInLast7Days(days, today), settings.weeklyGoal, Modifier.fillMaxWidth().aspectRatio(3f / 2f).fadeInFrom(extras.heroEnd))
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

private val weekPeakHeight = 24.dp

/** One peak per visit wanted this week: grey until it happens, then solid with snow on top. */
@Composable
private fun Week(visits: Int, goal: Int) {
    val extras = LocalExtraColors.current
    val snow = MaterialTheme.colorScheme.onPrimary
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("This week", style = MaterialTheme.typography.titleMedium)
        // One drawing, so that seven peaks shrink to fit a narrow screen.
        val wanted = weekPeakHeight * PEAK_SLOPE * 2 + 2.dp
        Canvas(Modifier.weight(1f, fill = false).width(wanted * goal).height(weekPeakHeight)) {
            val slot = size.width / goal
            val half = slot / 2 - 1.dp.toPx()
            // Height follows width, so a narrow screen shrinks the peaks without changing their angle.
            val height = half / PEAK_SLOPE
            val base = (size.height + height) / 2
            repeat(goal) { index ->
                val summit = Offset(slot * (index + 0.5f), base - height)
                if (index < visits) snowPeak(summit, base, half, extras.ink, snow, rim = 1.dp.toPx())
                else drawPath(mountainPath(summit, base, half), extras.waiting)
            }
        }
        Text(
            "$visits of $goal",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
