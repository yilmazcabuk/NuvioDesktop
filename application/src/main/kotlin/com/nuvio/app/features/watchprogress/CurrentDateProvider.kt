package com.nuvio.app.features.watchprogress

import java.time.LocalDate
import java.time.ZoneId

object CurrentDateProvider {
    fun todayIsoDate(): String = LocalDate.now().toString()

    fun localStartOfDayEpochMs(isoDate: String): Long? =
        runCatching {
            LocalDate.parse(isoDate)
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }.getOrNull()
}
