package com.bengosborn.distractoff

import java.util.Calendar

interface Clock {
    fun now(): TimeNow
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
