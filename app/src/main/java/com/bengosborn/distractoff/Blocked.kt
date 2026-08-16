package com.bengosborn.distractoff

import com.bengosborn.distractoff.blockgroupsstore.BlockGroupsStore

object Blocked {
    fun isBlocked(
        packageName: PackageName,
        rules: List<BlockRule>,
        clock: Clock = SystemClock()
    ): Boolean {
        val now = clock.now()

        return rules.any { rule ->
            rule.contains(
                day = now.day,
                time = now.time
            )
        }
    }

    suspend fun isPackageBlocked(
        packageName: PackageName,
        blockGroupsStore: BlockGroupsStore,
        clock: Clock = SystemClock()
    ): Boolean {
        val blockGroups = blockGroupsStore.getBlockGroupsForPackageName(packageName)
        val rules = mergeRules(blockGroups)

        return isBlocked(
            packageName = packageName,
            rules = rules,
            clock = clock
        )
    }

    private fun mergeRules(blockGroups: List<BlockGroup>): List<BlockRule> {
        return blockGroups.flatMap { blockGroup -> blockGroup.rules }
    }

}
