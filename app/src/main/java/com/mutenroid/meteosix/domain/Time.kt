package com.mutenroid.meteosix.domain

import java.time.ZoneId
import java.time.ZonedDateTime

val MADRID: ZoneId = ZoneId.of("Europe/Madrid")

fun nowInMadrid(): ZonedDateTime = ZonedDateTime.now(MADRID)
