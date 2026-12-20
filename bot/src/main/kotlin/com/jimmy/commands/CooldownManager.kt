package com.jimmy.commands

import com.jimmy.annotations.CooldownType
import dev.kord.common.entity.Snowflake
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

object CooldownManager {
    private val timeSource = TimeSource.Monotonic
    private val cooldowns = ConcurrentHashMap<String, TimeMark>()

    fun checkCooldown(
        type: CooldownType,
        targetId: Snowflake,
        commandKey: String,
        cooldownSeconds: Long
    ): CooldownResult {
        if (cooldownSeconds <= 0L) return CooldownResult.Allowed
        val key = "$type:$targetId:$commandKey"
        val lastExecuted = cooldowns[key]
        if (lastExecuted != null) {
            val elapsed = lastExecuted.elapsedNow()
            val remaining = cooldownSeconds.seconds - elapsed
            if (remaining.isPositive()) {
                return CooldownResult.OnCooldown(remaining.inWholeSeconds + 1)
            }
        }
        cooldowns[key] = timeSource.markNow()
        return CooldownResult.Allowed
    }

    fun clear() {
        cooldowns.clear()
    }
}

sealed class CooldownResult {
    data object Allowed : CooldownResult()
    data class OnCooldown(val remainingSeconds: Long) : CooldownResult()
}
