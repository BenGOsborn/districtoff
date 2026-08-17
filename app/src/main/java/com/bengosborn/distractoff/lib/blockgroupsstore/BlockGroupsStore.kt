package com.bengosborn.distractoff.lib.blockgroupsstore

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.withTransaction
import com.bengosborn.distractoff.lib.BlockDayOfWeek
import com.bengosborn.distractoff.lib.BlockGroup
import com.bengosborn.distractoff.lib.BlockGroupID
import com.bengosborn.distractoff.lib.BlockRule
import com.bengosborn.distractoff.lib.BlockRuleID
import com.bengosborn.distractoff.lib.BlockTime
import com.bengosborn.distractoff.lib.PackageName
import java.util.UUID

interface BlockGroupsStore {
    suspend fun saveBlockGroup(blockGroup: BlockGroup)

    suspend fun getBlockGroups(): List<BlockGroup>

    suspend fun getBlockGroupsForPackageName(packageName: PackageName): List<BlockGroup>

    suspend fun deleteBlockGroup(blockGroupID: BlockGroupID)
}

class RoomBlockGroupsStore(
    private val database: DistractOffDatabase
) : BlockGroupsStore {
    private val dao = database.blockGroupsRoomDAO()

    override suspend fun saveBlockGroup(blockGroup: BlockGroup) {
        database.withTransaction {
            dao.deleteBlockGroup(blockGroup.id.value.toString())
            dao.insertBlockGroup(blockGroup.toEntity())
            dao.insertBlockGroupApps(blockGroup.toAppEntities())
            dao.insertBlockRules(blockGroup.toRuleEntities())
            dao.insertBlockRuleDays(blockGroup.toRuleDayEntities())
        }
    }

    override suspend fun getBlockGroupsForPackageName(
        packageName: PackageName
    ): List<BlockGroup> {
        return database.withTransaction {
            dao.getBlockGroupIDsForPackageName(packageName.value)
                .mapNotNull { blockGroupID ->
                    getBlockGroupWithinTransaction(BlockGroupID(UUID.fromString(blockGroupID)))
                }
        }
    }

    override suspend fun getBlockGroups(): List<BlockGroup> {
        return database.withTransaction {
            dao.getBlockGroupEntities().mapNotNull { blockGroup ->
                getBlockGroupWithinTransaction(BlockGroupID(UUID.fromString(blockGroup.id)))
            }
        }
    }

    override suspend fun deleteBlockGroup(blockGroupID: BlockGroupID) {
        database.withTransaction {
            dao.deleteBlockGroup(blockGroupID.value.toString())
        }
    }

    private suspend fun getBlockGroupWithinTransaction(blockGroupID: BlockGroupID): BlockGroup? {
        val databaseBlockGroupID = blockGroupID.value.toString()
        val group = dao.getBlockGroupEntity(databaseBlockGroupID) ?: return null
        val apps = dao.getPackageNamesForBlockGroup(databaseBlockGroupID).map(::PackageName)
        val rules = dao.getRuleEntitiesForBlockGroup(databaseBlockGroupID).map { rule ->
            rule.toBlockRule(days = dao.getDayNamesForBlockRule(rule.id).map(BlockDayOfWeek::valueOf).toSet())
        }

        return group.toBlockGroup(apps = apps, rules = rules)
    }
}

@Dao
interface BlockGroupsRoomDAO {
    @Query("DELETE FROM block_groups WHERE id = :blockGroupID")
    suspend fun deleteBlockGroup(blockGroupID: String)

    @Query(
        """
        SELECT *
        FROM block_groups
        ORDER BY name
        """
    )
    suspend fun getBlockGroupEntities(): List<BlockGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlockGroup(blockGroup: BlockGroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlockGroupApps(apps: List<BlockGroupAppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlockRules(rules: List<BlockRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlockRuleDays(days: List<BlockRuleDayEntity>)

    @Query("SELECT * FROM block_groups WHERE id = :blockGroupID")
    suspend fun getBlockGroupEntity(blockGroupID: String): BlockGroupEntity?

    @Query(
        """
        SELECT blockGroupID
        FROM block_group_apps
        INNER JOIN block_groups
            ON block_group_apps.blockGroupID = block_groups.id
        WHERE packageName = :packageName
            AND disabled = 0
        """
    )
    suspend fun getBlockGroupIDsForPackageName(packageName: String): List<String>

    @Query(
        """
        SELECT packageName
        FROM block_group_apps
        WHERE blockGroupID = :blockGroupID
        """
    )
    suspend fun getPackageNamesForBlockGroup(blockGroupID: String): List<String>

    @Query(
        """
        SELECT *
        FROM block_rules
        WHERE blockGroupID = :blockGroupID
        """
    )
    suspend fun getRuleEntitiesForBlockGroup(blockGroupID: String): List<BlockRuleEntity>

    @Query(
        """
        SELECT day
        FROM block_rule_days
        WHERE blockRuleID = :blockRuleID
        """
    )
    suspend fun getDayNamesForBlockRule(blockRuleID: String): List<String>
}

private fun BlockGroup.toEntity(): BlockGroupEntity {
    return BlockGroupEntity(
        id = id.value.toString(),
        name = name,
        disabled = disabled
    )
}

private fun BlockGroup.toAppEntities(): List<BlockGroupAppEntity> {
    return apps.map { packageName ->
        BlockGroupAppEntity(
            blockGroupID = id.value.toString(),
            packageName = packageName.value
        )
    }
}

private fun BlockGroup.toRuleEntities(): List<BlockRuleEntity> {
    return rules.map { rule ->
        BlockRuleEntity(
            id = rule.id.value.toString(),
            blockGroupID = id.value.toString(),
            startHour = rule.startTime.hour,
            startMinute = rule.startTime.minute,
            startSecond = rule.startTime.second,
            endHour = rule.endTime.hour,
            endMinute = rule.endTime.minute,
            endSecond = rule.endTime.second
        )
    }
}

private fun BlockGroup.toRuleDayEntities(): List<BlockRuleDayEntity> {
    return rules.flatMap { rule ->
        rule.days.map { day ->
            BlockRuleDayEntity(
                blockRuleID = rule.id.value.toString(),
                day = day.name
            )
        }
    }
}

private fun BlockGroupEntity.toBlockGroup(
    apps: List<PackageName>,
    rules: List<BlockRule>
): BlockGroup {
    return BlockGroup(
        id = BlockGroupID(UUID.fromString(id)),
        name = name,
        disabled = disabled,
        apps = apps,
        rules = rules
    )
}

private fun BlockRuleEntity.toBlockRule(days: Set<BlockDayOfWeek>): BlockRule {
    return BlockRule(
        id = BlockRuleID(UUID.fromString(id)),
        days = days,
        startTime = BlockTime(
            hour = startHour,
            minute = startMinute,
            second = startSecond
        ),
        endTime = BlockTime(
            hour = endHour,
            minute = endMinute,
            second = endSecond
        )
    )
}
