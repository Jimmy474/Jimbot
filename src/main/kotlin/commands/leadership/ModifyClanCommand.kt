package com.jimmy.commands.leadership

import com.jimmy.*
import com.jimmy.commands.ModalContext
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.ClanService
import dev.kord.common.entity.TextInputStyle
import dev.kord.core.behavior.interaction.modal
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.respondPublic
import org.koin.java.KoinJavaComponent.inject

class ModifyClanCommand : BaseLeadershipCommand() {
    override val sub: SubCommandType = ModifyClan
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.Clan, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val clanTag = interaction.command.strings[ArgumentType.Clan.n] ?: return
            val cs by inject<ClanService>(ClanService::class.java)

            cs.getClanByTag(clanTag)?.let { dto ->
                if (dto.leader.id != interaction.user.id.value) {
                    interaction.respondEphemeral { content = "You are not the leader of this clan." }
                }

                interaction.modal(ModalId.ClanModify.title, ModalId.ClanModify.id(dto.tag)) {
                    label("is FWA") {
                        checkbox(ModalId.ClanModify.IS_FWA) {
                            default = dto.isFWA
                        }
                    }
                    label("TH Min") {
                        textInput(TextInputStyle.Short, ModalId.ClanModify.TH_MIN) {
                            placeholder = "E.g. 13"
                            required = true
                            value = dto.thMin.toString()
                        }
                    }
                    label("TH Max") {
                        textInput(TextInputStyle.Short, ModalId.ClanModify.TH_MAX) {
                            placeholder = "E.g. 15"
                            required = true
                            value = dto.thMax.toString()
                        }
                    }
                }

                return
            }
            interaction.respondEphemeral { content = "clan not found" }
        }
    }

    override suspend fun onModal(context: ModalContext): Boolean {
        if (!ModalId.ClanModify.idCheck(context.event.interaction.modalId)) return false
        with(context.event) {
            val clanTag = ModalId.extractExtraData(context.event.interaction.modalId) ?: throw JimbotError.InvalidArgument("Clan Tag Not Found")
            val cs by inject<ClanService>(ClanService::class.java)
            val isFWA = interaction.checkboxes[ModalId.ClanModify.IS_FWA]?.value ?: false
            val thMin = interaction.textInputs[ModalId.ClanModify.TH_MIN]?.value?.toIntOrNull() ?: JimbotStorage.thRange.first
            val thMax = interaction.textInputs[ModalId.ClanModify.TH_MAX]?.value?.toIntOrNull() ?: JimbotStorage.thRange.last

            cs.getClanByTag(clanTag)?.let {
                val _ = cs.updateInfo(it.id, isFWA, thMin, thMax)
                interaction.respondPublic { content = "Clan Info Updated Successfully, dont forget to update the embeds in <#${channelsList["clans"]}>" }
            } ?: throw JimbotError.InvalidArgument("Clan Not Found")

            return true
        }
    }
}