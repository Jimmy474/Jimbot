package com.jimmy.annotations

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
annotation class SlashCommand(
    val root: String = "",
    val sub: String = "",
    val description: String = "",
    val category: String = "",
    val roles: Array<String> = [],
    val channels: Array<String> = [],
    val autoDefer: Boolean = false,
    val autoDeferEphemeral: Boolean = true,
    val cooldownSeconds: Long = 0L
)
