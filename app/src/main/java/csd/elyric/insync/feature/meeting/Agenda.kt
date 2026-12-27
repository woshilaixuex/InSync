package csd.elyric.insync.feature.meeting

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import csd.elyric.insync.R
import csd.elyric.insync.data.ListStatus
import csd.elyric.insync.data.Meeting
import csd.elyric.insync.ui.components.ListFeedback
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val monthFormat = DateTimeFormatter.ofPattern("M月", Locale.SIMPLIFIED_CHINESE)
private val yearMonthFormat = DateTimeFormatter.ofPattern("yyyy年M月", Locale.SIMPLIFIED_CHINESE)
private val spokenDate = DateTimeFormatter.ofPattern("yyyy年M月d日 EEEE", Locale.SIMPLIFIED_CHINESE)

internal fun LazyListScope.agenda(
    date: LocalDate,
    today: LocalDate,
    meetings: List<Meeting>,
    onDate: (LocalDate) -> Unit,
    status: ListStatus,
    retry: () -> Unit,
    onEdit: (Meeting) -> Unit,
) {
    item(key = "calendar") {
        val colors = MaterialTheme.colorScheme
        Column(
            Modifier.fillMaxWidth().background(colors.surface, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
        ) {
            FlowRow(
                Modifier.fillMaxWidth().padding(start = 18.dp, top = 8.dp, end = 6.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.agenda), style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (date != today) {
                        TextButton(onClick = { onDate(today) }) { Text(stringResource(R.string.back_today)) }
                    }
                    DateButton(date, onDate) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                date.format(if (date.year == today.year) monthFormat else yearMonthFormat),
                                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                            )
                            Icon(
                                painterResource(R.drawable.ic_calendar), stringResource(R.string.pick_day),
                                Modifier.size(19.dp), tint = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            WeekStrip(date, today, onDate)
            HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = colors.outlineVariant)
        }
    }
    val bottom = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
    if (status != ListStatus.Ready) {
        item(key = "agendaStatus") {
            ListFeedback(
                status, R.string.loading_meetings, retry,
                Modifier.background(MaterialTheme.colorScheme.surface, bottom),
            )
        }
    } else if (meetings.isEmpty()) {
        item(key = "emptyAgenda") {
            Column(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, bottom)
                    .padding(top = 26.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(painterResource(R.drawable.empty_agenda), null, Modifier.width(124.dp).height(80.dp))
                Text(
                    stringResource(if (date == today) R.string.today_empty else R.string.other_day_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    } else {
        itemsIndexed(meetings, key = { _, meeting -> meeting.id }) { index, meeting ->
            val colors = MaterialTheme.colorScheme
            val corner = if (index == meetings.lastIndex) bottom else RoundedCornerShape(0.dp)
            Column(Modifier.fillMaxWidth().clip(corner).background(colors.surface)) {
                Row(
                    Modifier.fillMaxWidth().clickable { onEdit(meeting) }.padding(horizontal = 18.dp, vertical = 22.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(showTime(meeting.minuteOfDay), style = MaterialTheme.typography.titleMedium, color = colors.primary)
                    Box(Modifier.width(3.dp).height(22.dp).background(colors.primary, CircleShape))
                    Text(meeting.title, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Icon(painterResource(R.drawable.ic_right), null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
                }
                if (index < meetings.lastIndex) {
                    HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = colors.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun WeekStrip(date: LocalDate, today: LocalDate, onDate: (LocalDate) -> Unit) {
    val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 14.dp)) {
        repeat(7) { i ->
            val day = monday.plusDays(i.toLong())
            val chosen = day == date
            Column(
                Modifier.weight(1f).semantics { contentDescription = day.format(spokenDate) }
                    .selectable(chosen, role = Role.RadioButton) { onDate(day) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text("一二三四五六日"[i].toString(), color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                Box(
                    Modifier.size(35.dp).background(if (chosen) colors.primary else Color.Transparent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (chosen || day == today) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            chosen -> colors.onPrimary
                            day == today -> colors.primary
                            else -> colors.onSurface
                        },
                    )
                }
            }
        }
    }
}
