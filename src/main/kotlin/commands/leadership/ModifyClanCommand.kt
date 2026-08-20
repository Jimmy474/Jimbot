package com.jimmy.commands.leadership

import com.jimmy.*
import com.jimmy.commands.ModalContext
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.ClanService
import dev.kord.common.entity.TextInputStyle
import dev.kord.core.behavior.interaction.modal
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.behavior.interaction.response.respond
import org.koin.java.KoinJavaComponent.inject

class ModifyClanCommand : BaseLeadershipCommand() {
    override val sub: SubCommandType = ModifyClan
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.Clan, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val response = interaction.deferEphemeralResponse()
            val clanTag = interaction.command.strings[ArgumentType.Clan.n] ?: return
            val cs by inject<ClanService>(ClanService::class.java)

            cs.getClanByTag(clanTag)?.let { dto ->
                if (dto.leader.id != interaction.user.id.value) {
                    response.respond { content = "You are not the leader of this clan." }
                }

                interaction.modal(ModalIds.CLAN_MODIFY.name, "${ModalIds.CLAN_MODIFY.n}${dto.tag}") {
                    label("is FWA") {
                        checkbox(ModalIds.CLAN_MODIFY.tInputIds[0]) {
                            default = dto.isFWA
                        }
                    }
                    label("TH Min") {
                        textInput(TextInputStyle.Short, ModalIds.CLAN_MODIFY.tInputIds[1]) {
                            placeholder = "E.g. 13"
                            required = true
                            value = dto.thMin.toString()
                        }
                    }
                    label("TH Max") {
                        textInput(TextInputStyle.Short, ModalIds.CLAN_MODIFY.tInputIds[2]) {
                            placeholder = "E.g. 15"
                            required = true
                            value = dto.thMax.toString()
                        }
                    }
                }

                return
            }
            response.respond { content = "clan not found" }
        }
    }

    override suspend fun onModal(context: ModalContext): Boolean {
        if (!context.event.interaction.modalId.startsWith(ModalIds.CLAN_MODIFY.n)) return false
        with(context.event) {
            val clanTag = interaction.modalId.removePrefix(ModalIds.CLAN_MODIFY.n)
            val cs by inject<ClanService>(ClanService::class.java)
            val isFWA = interaction.checkboxes[ModalIds.CLAN_MODIFY.tInputIds[0]]?.value ?: false
            val thMin = interaction.textInputs[ModalIds.CLAN_MODIFY.tInputIds[1]]?.value?.toIntOrNull() ?: JimbotStorage.thRange.first
            val thMax = interaction.textInputs[ModalIds.CLAN_MODIFY.tInputIds[2]]?.value?.toIntOrNull() ?: JimbotStorage.thRange.last

            cs.getClanByTag(clanTag)?.let {
                val _ = cs.updateInfo(it.id, isFWA, thMin, thMax)
                interaction.respondPublic { content = "Clan Info Updated Successfully, dont forget to update the embeds in <#${channelsList["clans"]}>" }
            } ?: interaction.respondPublic { content = "Clan Not Found" }

            return true
        }
    }
}