package com.bengosborn.distractoff.lib

import java.util.Calendar

interface Clock {
    fun now(): TimeNow

    fun nowMillis(): Long
}

data class TimeNow(
    val day: BlockDayOfWeek,
    val time: BlockTime
)

class SystemClock : Clock {
    override fun now(): TimeNow {
        val calendar = Calendar.getInstance()

        return TimeNow(
            day = calendar.toBlockDayOfWeek(),
            time = calendar.toBlockTime()
        )
    }

    override fun nowMillis(): Long {
        return System.currentTimeMillis()
    }
}

private fun Calendar.toBlockTime(): BlockTime {
    return BlockTime(
        hour = get(Calendar.HOUR_OF_DAY),
        minute = get(Calendar.MINUTE),
        second = get(Calendar.SECOND)
    )
}

private fun Calendar.toBlockDayOfWeek(): BlockDayOfWeek {
    return when (get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> BlockDayOfWeek.Monday
        Calendar.TUESDAY -> BlockDayOfWeek.Tuesday
        Calendar.WEDNESDAY -> BlockDayOfWeek.Wednesday
        Calendar.THURSDAY -> BlockDayOfWeek.Thursday
        Calendar.FRIDAY -> BlockDayOfWeek.Friday
        Calendar.SATURDAY -> BlockDayOfWeek.Saturday
        Calendar.SUNDAY -> BlockDayOfWeek.Sunday
        else -> error("Unsupported day of week.")
    }
}

const val SECONDS_PER_MINUTE = 60
const val SECONDS_PER_HOUR = 60 * SECONDS_PER_MINUTE
