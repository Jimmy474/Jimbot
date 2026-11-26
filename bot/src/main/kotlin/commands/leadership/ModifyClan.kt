package com.jimmy.commands.leadership

import com.jimmy.JimbotStorage
import com.jimmy.annotations.ModalHandler
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.channelsList
import com.jimmy.commands.ModalContext
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.ClanService
import dev.kord.common.entity.TextInputStyle
import dev.kord.core.behavior.interaction.modal
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.respondPublic
import generated.ModalIds
import org.koin.java.KoinJavaComponent.inject

@SlashCommand
class ModifyClan : BaseLeadershipCommand() {
    override val description: String = "Modify Clan TH Range And FWA Status"
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.Clan, false))

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            val clanTag = interaction.command.strings[ArgumentType.Clan.n] ?: return
            val cs by inject<ClanService>(ClanService::class.java)

            cs.getClanByTag(clanTag)?.let { (val tag, val isFWA, val thMin, val thMax, val leader) ->
                if (leader.id != interaction.user.id.value) {
                    interaction.respondEphemeral { content = "You are not the leader of this clan." }
                    return
                }

                interaction.modal(ModalIds.ClanModify.title, ModalIds.ClanModify.id(tag)) {
                    label("is FWA") {
                        checkbox(ModalIds.ClanModify.IS_FWA) {
                            default = isFWA
                        }
                    }
                    label("TH Min") {
                        textInput(TextInputStyle.Short, ModalIds.ClanModify.TH_MIN) {
                            placeholder = "E.g. 13"
                            required = true
                            value = thMin.toString()
                        }
                    }
                    label("TH Max") {
                        textInput(TextInputStyle.Short, ModalIds.ClanModify.TH_MAX) {
                            placeholder = "E.g. 15"
                            required = true
                            value = thMax.toString()
                        }
                    }
                }

                return
            }
            interaction.respondEphemeral { content = "clan not found" }
        }
    }

    @ModalHandler("clan_modify", ["is_fwa", "th_min", "th_max"])
    suspend fun ModalContext.onModifyClan(): Boolean {
        with(event) {
            val clanTag = extraData ?: throw IllegalArgumentException("Clan Tag Not Found")
            val cs by inject<ClanService>(ClanService::class.java)
            val isFWA = interaction.checkboxes[ModalIds.ClanModify.IS_FWA]?.value ?: false
            val thMin = interaction.textInputs[ModalIds.ClanModify.TH_MIN]?.value?.toIntOrNull() ?: JimbotStorage.thRange.first
            val thMax = interaction.textInputs[ModalIds.ClanModify.TH_MAX]?.value?.toIntOrNull() ?: JimbotStorage.thRange.last

            cs.getClanByTag(clanTag)?.let {
                val _ = cs.updateInfo(it.id, isFWA, thMin, thMax)
                interaction.respondPublic { content = "Clan Info Updated Successfully, dont forget to update the embeds in <#${channelsList["clans"]}>" }
            } ?: throw IllegalArgumentException("Clan Not Found")

            return true
        }
    }
}
