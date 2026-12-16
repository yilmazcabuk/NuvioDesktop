package com.nuvio.app.features.trakt

import com.nuvio.app.core.time.parseZonedIsoDateTimeToEpochMs

fun parseTraktIsoDateTimeToEpochMs(value: String): Long? =
    parseZonedIsoDateTimeToEpochMs(value)
