package com.jimmy.annotations

enum class CooldownType {
    USER,
    GUILD,
    CHANNEL
}

@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class Cooldown(
    val durationSeconds: Long,
    val type: CooldownType = CooldownType.USER
)
