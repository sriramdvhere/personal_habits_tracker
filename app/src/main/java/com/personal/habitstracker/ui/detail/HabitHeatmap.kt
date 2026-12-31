package com.personal.habitstracker.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.personal.habitstracker.domain.ArchiveInterval
import com.personal.habitstracker.domain.Completion
import com.personal.habitstracker.domain.Habit
import com.personal.habitstracker.domain.PeriodResult
import com.personal.habitstracker.domain.PeriodStatus
import com.personal.habitstracker.ui.components.habitColorByKey
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val CellSize = 32.dp
private val CellGap = 2.dp

@Composable
fun HabitHeatmap(
    habit: Habit,
    completions: List<Completion>,
    archiveIntervals: List<ArchiveInterval>,
    periodResults: List<PeriodResult>,
    today: LocalDate,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val habitColor = habitColorByKey(habit.colorKey)

    val completionDates: Set<LocalDate> = remember(completions) {
        completions.mapTo(HashSet()) { it.date }
    }

    val dayStatusMap: Map<LocalDate, PeriodStatus> = remember(periodResults) {
        buildMap {
            for (pr in periodResults) {
                var d = pr.period.start
                while (!d.isAfter(pr.period.endInclusive)) {
                    put(d, pr.status)
                    d = d.plusDays(1)
                }
            }
        }
    }

    val months: List<YearMonth> = remember(habit.startDate, today) {
        val start = YearMonth.from(habit.startDate)
        val end = YearMonth.from(today)
        buildList {
            var current = start
            while (!current.isAfter(end)) {
                add(current)
                current = current.plusMonths(1)
            }
        }
    }

    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH) }

    Column(modifier = modifier) {
        months.forEach { yearMonth ->
            MonthSection(
                yearMonth = yearMonth,
                monthFormatter = monthFormatter,
                dayStatusMap = dayStatusMap,
                completionDates = completionDates,
                habitColor = habitColor,
                today = today,
                startDate = habit.startDate,
                onDayClick = onDayClick
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MonthSection(
    yearMonth: YearMonth,
    monthFormatter: DateTimeFormatter,
    dayStatusMap: Map<LocalDate, PeriodStatus>,
    completionDates: Set<LocalDate>,
    habitColor: Color,
    today: LocalDate,
    startDate: LocalDate,
    onDayClick: (LocalDate) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = yearMonth.format(monthFormatter),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        WeekdayHeader()
        Spacer(modifier = Modifier.height(CellGap))

        val firstDayOfMonth = yearMonth.atDay(1)
        val offset = firstDayOfMonth.dayOfWeek.value - 1
        val daysInMonth = yearMonth.lengthOfMonth()

        val cells = mutableListOf<LocalDate?>()
        repeat(offset) { cells.add(null) }
        for (day in 1..daysInMonth) cells.add(yearMonth.atDay(day))

        val rows = cells.chunked(7)

        rows.forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(CellGap)) {
                row.forEach { date ->
                    if (date == null) {
                        Box(modifier = Modifier.size(CellSize))
                    } else {
                        DayCell(
                            date = date,
                            dayStatusMap = dayStatusMap,
                            completionDates = completionDates,
                            habitColor = habitColor,
                            today = today,
                            startDate = startDate,
                            onDayClick = onDayClick
                        )
                    }
                }
                val paddingNeeded = 7 - row.size
                repeat(paddingNeeded) { Box(modifier = Modifier.size(CellSize)) }
            }
            if (rowIndex < rows.lastIndex) {
                Spacer(modifier = Modifier.height(CellGap))
            }
        }
    }
}

@Composable
private fun WeekdayHeader() {
    val labels = listOf("M", "T", "W", "T", "F", "S", "S")
    Row(horizontalArrangement = Arrangement.spacedBy(CellGap)) {
        labels.forEach { label ->
            Box(
                modifier = Modifier.size(CellSize),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    dayStatusMap: Map<LocalDate, PeriodStatus>,
    completionDates: Set<LocalDate>,
    habitColor: Color,
    today: LocalDate,
    startDate: LocalDate,
    onDayClick: (LocalDate) -> Unit
) {
    val isBeforeStart = date.isBefore(startDate)
    val isAfterToday = date.isAfter(today)
    val isOutOfRange = isBeforeStart || isAfterToday
    val isToday = date == today
    val hasCompletion = date in completionDates
    val periodStatus = dayStatusMap[date]

    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val fillColor: Color
    val textColor: Color

    when {
        isOutOfRange -> {
            fillColor = Color.Transparent
            textColor = onSurface.copy(alpha = 0.3f)
        }
        (periodStatus == PeriodStatus.COMPLETED || periodStatus == PeriodStatus.OPEN) && hasCompletion -> {
            fillColor = habitColor
            textColor = Color.White
        }
        periodStatus == PeriodStatus.GRACE_COVERED -> {
            fillColor = habitColor.copy(alpha = 0.35f)
            textColor = onSurfaceVariant
        }
        periodStatus == PeriodStatus.MISSED -> {
            fillColor = onSurface.copy(alpha = 0.08f)
            textColor = onSurfaceVariant
        }
        periodStatus == PeriodStatus.SKIPPED -> {
            fillColor = onSurface.copy(alpha = 0.15f)
            textColor = onSurfaceVariant.copy(alpha = 0.5f)
        }
        else -> {
            fillColor = Color.Transparent
            textColor = onSurfaceVariant
        }
    }

    val cellContentDesc: String? = if (!isOutOfRange) {
        val statusStr = periodStatus?.name?.lowercase()?.replace('_', ' ') ?: "open"
        "$date, $statusStr, tap to toggle"
    } else null

    Box(
        modifier = Modifier
            .size(CellSize)
            .clip(CircleShape)
            .background(fillColor)
            .then(
                if (isToday && !isOutOfRange)
                    Modifier.border(1.5.dp, primaryColor, CircleShape)
                else
                    Modifier
            )
            .then(
                if (!isOutOfRange)
                    Modifier.clickable { onDayClick(date) }
                else
                    Modifier
            )
            .then(
                if (cellContentDesc != null) {
                    val desc = cellContentDesc
                    Modifier.semantics { contentDescription = desc }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = textColor
        )
    }
}
