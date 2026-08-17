package com.bengosborn.distractoff.lib.blockgroupsstore

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        BlockGroupEntity::class,
        BlockRuleEntity::class,
        BlockRuleDayEntity::class,
        BlockGroupAppEntity::class
    ],
    version = 1
)
abstract class DistractOffDatabase : RoomDatabase() {
    abstract fun blockGroupsRoomDAO(): BlockGroupsRoomDAO
}
