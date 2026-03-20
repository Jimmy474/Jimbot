package com.jimmy.classes

import com.jimmy.JimbotStorage
import com.jimmy.commands.clan.confirmExit
import com.lycoon.clashapi.models.player.Player
import dev.kord.cache.api.ConcurrentHashMap
import dev.kord.common.entity.Snowflake
import dev.kord.core.entity.Member
import dev.kord.core.entity.Message
import dev.kord.core.entity.User
import kotlinx.coroutines.Job

data class ExitConfirmation(
    override val authorizer: Member,
    override val autoCancelJob: Job,
    val user: User,
    val member: Member? = null,
    val dbUser: com.jimmy.database.UserDTO,
    val playersToRemove: List<String>,
    val reason: String,
    override val player: Player? = null,
) : Confirmation {

    override suspend fun onConfirm(message: Message) {
        confirmExit(message, this)
    }

    override fun getStorageMap(): ConcurrentHashMap<Snowflake, out Confirmation> {
        @Suppress("UNCHECKED_CAST")
        return JimbotStorage.trackedExitConfirmations as ConcurrentHashMap<Snowflake, out Confirmation>
    }
}
