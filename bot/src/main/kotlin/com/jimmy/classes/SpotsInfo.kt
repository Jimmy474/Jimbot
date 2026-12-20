package com.jimmy.classes

import dev.kord.common.Color
import dev.kord.common.entity.Snowflake

data class SpotsInfo(
    val th: Int,
    val color: Color,
    var msgId: Snowflake? = null,
    val queue: ArrayDeque<Snowflake> = ArrayDeque(),
    var init: Boolean = false,
)