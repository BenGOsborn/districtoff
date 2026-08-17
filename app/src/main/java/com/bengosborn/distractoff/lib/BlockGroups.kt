package com.bengosborn.distractoff.lib

import java.util.UUID

@JvmInline
value class BlockGroupID(val value: UUID)

@JvmInline
value class BlockRuleID(val value: UUID)

data class BlockGroup(
    val id: BlockGroupID,
    val name: String,
    val disabled: Boolean,
    val apps: List<PackageName>,
    val rules: List<BlockRule>
)

data class BlockRule(
    val id: BlockRuleID,
    val days: Set<BlockDayOfWeek>,
    val startTime: BlockTime,
    val endTime: BlockTime
) {
    init {
        require(startTime <= endTime) { "Start time must be before or equal to end time." }
    }

    fun contains(day: BlockDayOfWeek, time: BlockTime): Boolean {
        return days.contains(day) && time in startTime..endTime
    }
}

enum class BlockDayOfWeek {
    Monday,
    Tuesday,
    Wednesday,
    Thursday,
    Friday,
    Saturday,
    Sunday
}

data class BlockTime(
    val hour: Int,
    val minute: Int,
    val second: Int
) : Comparable<BlockTime> {
    init {
        require(hour in 0..23) { "Hour must be between 0 and 23." }
        require(minute in 0..59) { "Minute must be between 0 and 59." }
        require(second in 0..59) { "Second must be between 0 and 59." }
    }

    override fun compareTo(other: BlockTime): Int {
        return secondsSinceStartOfDay().compareTo(other.secondsSinceStartOfDay())
    }

    fun secondsSinceStartOfDay(): Int {
        return hour * SECONDS_PER_HOUR + minute * SECONDS_PER_MINUTE + second
    }
}
