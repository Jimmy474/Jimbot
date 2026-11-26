package com.jimmy.annotations

data class CommandDescriptor(
    val key: String,
    val root: String,
    val sub: String,
    val category: String,
    val description: String,
    val requiredRoles: List<String> = emptyList(),
    val requiredChannels: List<String> = emptyList(),
    val autoDefer: Boolean = false,
    val autoDeferEphemeral: Boolean = true,
    val cooldownSeconds: Long = 0L,
    val cooldownType: CooldownType = CooldownType.USER
)
