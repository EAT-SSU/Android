package com.eatssu.android.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal object SurveyCampaign {
    private val seoul = ZoneId.of("Asia/Seoul")
    val endsAt: Instant = LocalDate.of(2027, 1, 8).atStartOfDay(seoul).toInstant()

    fun displayDay(now: Instant): Long? =
        if (now.isBefore(endsAt)) now.atZone(seoul).toLocalDate().toEpochDay() else null

    fun isNewDisplayDay(day: Long, lastShownDay: Long?): Boolean =
        lastShownDay == null || day > lastShownDay
}
