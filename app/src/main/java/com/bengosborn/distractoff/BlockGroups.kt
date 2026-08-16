package com.bengosborn.distractoff

import java.util.UUID

@JvmInline
value class BlockGroupID(val value: UUID)

@JvmInline
value class BlockRuleID(val value: UUID)

data class BlockGroup(
    val id: BlockGroupID,
    val name: String,
    val apps: List<PackageName>,
    val rules: List<BlockRule>
)

data class BlockRule(
    val id: BlockRuleID,
    val days: Set<BlockDayOfWeek>,
    val startTime: BlockTime,
    val endTime: BlockTime
)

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
) {
    init {
        require(hour in 0..23) { "Hour must be between 0 and 23." }
        require(minute in 0..59) { "Minute must be between 0 and 59." }
        require(second in 0..59) { "Second must be between 0 and 59." }
    }
}
