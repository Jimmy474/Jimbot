package com.jimmy.classes

import dev.kord.cache.api.ConcurrentHashMap
import dev.kord.common.entity.Snowflake
import dev.kord.core.entity.Message
import generated.ButtonIds

data class SyncInfo(
    val msg: Message,
    val responses: ConcurrentHashMap<ButtonIds.ButtonId, MutableSet<Snowflake>> = ConcurrentHashMap<ButtonIds.ButtonId, MutableSet<Snowflake>>().apply {
        put(ButtonIds.Sync.YES, mutableSetOf())
        put(ButtonIds.Sync.NO, mutableSetOf())
        put(ButtonIds.Sync.MIGHT, mutableSetOf())
        put(ButtonIds.Sync.CAN, mutableSetOf())
    }
)