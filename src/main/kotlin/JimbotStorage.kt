package com.jimmy

import com.jimmy.classes.CheckPlayer
import com.jimmy.classes.ExitConfirmation
import com.jimmy.database.ClanDTO
import com.jimmy.database.ClanService
import dev.kord.cache.api.ConcurrentHashMap
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.entity.Message
import org.koin.java.KoinJavaComponent.inject

object JimbotStorage {
    val syncMessageResponses = ConcurrentHashMap<Snowflake, Set<SyncInfo>>()
    val trackedApproveConfirmations = ConcurrentHashMap<Snowflake, CheckPlayer>()
    val trackedExitConfirmations = ConcurrentHashMap<Snowflake, ExitConfirmation>()

    val spots: Set<SpotsInfo> = setOf(
        SpotsInfo(13, Color(0x7AB1C5)),
        SpotsInfo(14, Color(0xAC9175)),
        SpotsInfo(15, Color(0x766D8E)),
        SpotsInfo(16, Color(0xB88B51)),
        SpotsInfo(17, Color(0x242523)),
        SpotsInfo(18, Color(0xd3c0af)),
    )

    val clansMap: Map<String, ClanDTO> field = mutableMapOf<String, ClanDTO>()
    val clansList get() = clansMap.values.toList()

    val roleGroups: List<RoleGroup> field = mutableListOf()

    fun buildRoleGroups() {
        roleGroups.clear()
        roleGroups.addAll(
            listOf(
                RoleGroup(
                    "Leadership",
                    roleAliasMap["leadLns"]!!,
                    listOf(roleAliasMap["lead"]!!, roleAliasMap["co"]!!, roleAliasMap["eld"]!!, roleAliasMap["trn"]!!)
                ),
                RoleGroup(
                    "Staff",
                    roleAliasMap["stfLns"]!!,
                    clansList.map { RoleInfo(it.staffRole, it.name, null, listOf("${it.abbreviation}s")) },
                    true
                ),
                RoleGroup(
                    "Clan",
                    roleAliasMap["clanLns"]!!,
                    clansList.map {
                        RoleInfo(
                            it.mainRole,
                            it.name,
                            it.abbreviation.uppercase(),
                            listOf(it.abbreviation)
                        )
                    },
                    true
                ),
                RoleGroup(
                    "New",
                    roleAliasMap["newLns"]!!,
                    listOf(
                        roleAliasMap["app"]!!,
                        roleAliasMap["member"]!!,
                        roleAliasMap["reApp"]!!,
                        roleAliasMap["miss"]!!,
                        roleAliasMap["uqf"]!!
                    ),
                ),
                RoleGroup(
                    "TH",
                    roleAliasMap["thLns"]!!,
                    listOf(
                        roleAliasMap["th18"]!!,
                        roleAliasMap["th17"]!!,
                        roleAliasMap["th16"]!!,
                        roleAliasMap["th15"]!!,
                        roleAliasMap["th14"]!!,
                        roleAliasMap["th13"]!!
                    ),
                ),
                RoleGroup(
                    "Rep",
                    roleAliasMap["repLns"]!!,
                    clansList.map { RoleInfo(it.repRole, it.name, null, listOf("${it.abbreviation}Rep")) },
                    true
                ),
            )
        )
    }

    suspend fun refreshClansList(){
        val cs: ClanService by inject(ClanService::class.java)

        clansMap.clear()
        cs.getAllClans().forEach { clan ->
            clansMap[clan.abbreviation] = clan
        }
        buildRoleGroups()
    }

}

data class SpotsInfo(
    val th: Int,
    val color: Color,
    var msgId: Snowflake? = null,
    val queue: ArrayDeque<Snowflake> = ArrayDeque(),
    var init :Boolean = false,
)

data class SyncInfo(
    val msg: Message,
    val responses: ConcurrentHashMap<ButtonIds, MutableSet<Snowflake>> = ConcurrentHashMap<ButtonIds, MutableSet<Snowflake>>().apply {
        put(ButtonIds.SyncYes, mutableSetOf())
        put(ButtonIds.SyncNo, mutableSetOf())
        put(ButtonIds.SyncMight, mutableSetOf())
        put(ButtonIds.SyncCan, mutableSetOf())
    }
)