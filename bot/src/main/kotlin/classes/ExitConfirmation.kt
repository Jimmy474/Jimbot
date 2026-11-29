package com.jimmy.classes

import com.jimmy.JimbotStorage
import com.jimmy.commands.clan.confirmExit
import com.jimmy.klash.model.Player
import dev.kord.cache.api.ConcurrentHashMap
import dev.kord.common.entity.Snowflake
import dev.kord.core.entity.Member
import dev.kord.core.entity.User
import dev.kord.core.entity.channel.Channel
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

    override suspend fun onConfirm(channel: Channel) {
        confirmExit(channel, this)
    }

    override fun getStorageMap(): ConcurrentHashMap<Snowflake, out Confirmation> {
        @Suppress("UNCHECKED_CAST")
        return JimbotStorage.trackedExitConfirmations as ConcurrentHashMap<Snowflake, out Confirmation>
    }
}
