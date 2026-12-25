package csd.elyric.insync.feature.meeting

import java.time.LocalDate
import java.time.LocalDateTime

/** Round forward on today's agenda and preserve the day when the user picked a different date. */
internal fun nextSlot(date: LocalDate, now: LocalDateTime): LocalDateTime {
    if (date != now.toLocalDate()) return date.atTime(9, 0)
    return now.plusMinutes(15L - now.minute % 15).withSecond(0).withNano(0)
}
