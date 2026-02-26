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

    private val _clansList = mutableMapOf<String, ClanDTO>()
    val clansList: Map<String, ClanDTO> = _clansList

    suspend fun refreshClansList(){
        val cs: ClanService by inject(ClanService::class.java)

        _clansList.clear()
        cs.getAllClans().forEach { clan -> _clansList[clan.abbreviation] = clan }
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