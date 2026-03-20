package com.jimmy.classes

import com.jimmy.ButtonIds
import dev.kord.cache.api.ConcurrentHashMap
import dev.kord.common.entity.Snowflake
import dev.kord.core.entity.Message

data class SyncInfo(
    val msg: Message,
    val responses: ConcurrentHashMap<ButtonIds, MutableSet<Snowflake>> = ConcurrentHashMap<ButtonIds, MutableSet<Snowflake>>().apply {
        put(ButtonIds.SyncYes, mutableSetOf())
        put(ButtonIds.SyncNo, mutableSetOf())
        put(ButtonIds.SyncMight, mutableSetOf())
        put(ButtonIds.SyncCan, mutableSetOf())
    }
)