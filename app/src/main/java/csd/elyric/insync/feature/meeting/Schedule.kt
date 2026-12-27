package csd.elyric.insync.feature.meeting

import java.time.LocalDate
import java.time.LocalDateTime

/** 预约今天的会议时，将时间向后取整。选择其他日期时，保留所选日期。 */
internal fun nextSlot(date: LocalDate, now: LocalDateTime): LocalDateTime {
    if (date != now.toLocalDate()) return date.atTime(9, 0)
    return now.plusMinutes(15L - now.minute % 15).withSecond(0).withNano(0)
}
