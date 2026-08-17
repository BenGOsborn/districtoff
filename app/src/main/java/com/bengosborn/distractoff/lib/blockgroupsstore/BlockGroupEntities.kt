package com.bengosborn.distractoff.lib.blockgroupsstore

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "block_groups")
data class BlockGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val disabled: Boolean
)

@Entity(
    tableName = "block_rules",
    foreignKeys = [
        ForeignKey(
            entity = BlockGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["blockGroupID"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("blockGroupID")]
)
data class BlockRuleEntity(
    @PrimaryKey val id: String,
    val blockGroupID: String,
    val startHour: Int,
    val startMinute: Int,
    val startSecond: Int,
    val endHour: Int,
    val endMinute: Int,
    val endSecond: Int
)

@Entity(
    tableName = "block_rule_days",
    primaryKeys = ["blockRuleID", "day"],
    foreignKeys = [
        ForeignKey(
            entity = BlockRuleEntity::class,
            parentColumns = ["id"],
            childColumns = ["blockRuleID"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("blockRuleID"), Index("day")]
)
data class BlockRuleDayEntity(
    val blockRuleID: String,
    val day: String
)

@Entity(
    tableName = "block_group_apps",
    primaryKeys = ["blockGroupID", "packageName"],
    foreignKeys = [
        ForeignKey(
            entity = BlockGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["blockGroupID"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("blockGroupID"), Index("packageName")]
)
data class BlockGroupAppEntity(
    val blockGroupID: String,
    val packageName: String
)
