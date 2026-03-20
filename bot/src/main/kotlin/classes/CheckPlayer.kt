package com.jimmy.classes

import com.jimmy.JimbotStorage
import com.jimmy.commands.recruitment.approveCommandConfirmed
import com.lycoon.clashapi.models.player.Player
import dev.kord.cache.api.ConcurrentHashMap
import dev.kord.common.entity.Snowflake
import dev.kord.core.entity.Member
import dev.kord.core.entity.Message
import dev.kord.core.entity.channel.thread.TextChannelThread
import kotlinx.coroutines.Job

data class CheckPlayer(
    override val authorizer: Member,
    override val autoCancelJob: Job,
    override val player: Player,
    val targetMember: Member,
    val entryPost: TextChannelThread,
) : Confirmation {

    override suspend fun onConfirm(message: Message) {
        approveCommandConfirmed(message, this)
    }

    override fun getStorageMap(): ConcurrentHashMap<Snowflake, out Confirmation> {
        @Suppress("UNCHECKED_CAST")
        return JimbotStorage.trackedApproveConfirmations as ConcurrentHashMap<Snowflake, out Confirmation>
    }
}
