package com.jimmy.commands.leadership

import com.jimmy.JimbotStorage
import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.ButtonHandler
import com.jimmy.annotations.ModalHandler
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.Argument
import com.jimmy.classes.ArgumentType
import com.jimmy.classes.channelsList
import com.jimmy.commands.ButtonContext
import com.jimmy.commands.ModalContext
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.ClanService
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.Snowflake
import dev.kord.common.entity.TextInputStyle
import dev.kord.core.behavior.interaction.modal
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.rest.builder.component.actionRow
import generated.ButtonIds
import generated.ModalIds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.java.KoinJavaComponent.inject
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@SlashCommand
@AutoDefer(true)
class ModifyClan : BaseLeadershipCommand() {
    private val pendingModals = ConcurrentHashMap<Snowflake, PendingClanModify>()
    override val description: String = "Modify Clan TH Range And FWA Status"
    override val arguments: List<Argument> = listOf(Argument(ArgumentType.Clan, false))

    override suspend fun execute(context: SlashCommandContext) {
        val response = context.deferredEphemeral ?: return
        with(context.event) {
            val clanTag = interaction.command.strings[ArgumentType.Clan.n] ?: run {
                response.respond { content = "Clan is required." }
                return
            }
            val cs by inject<ClanService>(ClanService::class.java)

            val clan = cs.getClanByTag(clanTag) ?: run {
                response.respond { content = "Clan not found." }
                return
            }
            if (clan.leader.id != interaction.user.id.value) {
                response.respond { content = "You are not the leader of this clan." }
                return
            }

            val pending = PendingClanModify(clan.tag, clan.isFWA, clan.thMin, clan.thMax, Clock.System.now().plus(5.minutes))
            pendingModals[interaction.user.id] = pending
            CoroutineScope(Dispatchers.Default).launch {
                delay(5.minutes)
                pendingModals.remove(interaction.user.id, pending)
            }
            response.respond {
                content = "Continue to edit the clan details."
                actionRow {
                    interactionButton(ButtonStyle.Primary, ButtonIds.ClanModify.OPEN_MODAL.id) {
                        label = "Continue"
                    }
                }
            }
        }
    }

    @ButtonHandler("clan_modify", "open_modal:📝")
    suspend fun ButtonContext.onOpenClanModifyModal() {
        with(event) {
            val pending = pendingModals.remove(interaction.user.id)
            if (pending == null || pending.expiresAt <= Clock.System.now()) {
                interaction.respondEphemeral { content = "This clan edit request expired. Please run the command again." }
                return
            }

            interaction.modal(ModalIds.ClanModify.title, ModalIds.ClanModify.id(pending.tag)) {
                label("is FWA") {
                    checkbox(ModalIds.ClanModify.IS_FWA) { default = pending.isFWA }
                }
                label("TH Min") {
                    textInput(TextInputStyle.Short, ModalIds.ClanModify.TH_MIN) {
                        placeholder = "E.g. 13"
                        required = true
                        value = pending.thMin.toString()
                    }
                }
                label("TH Max") {
                    textInput(TextInputStyle.Short, ModalIds.ClanModify.TH_MAX) {
                        placeholder = "E.g. 15"
                        required = true
                        value = pending.thMax.toString()
                    }
                }
            }
        }
    }

    @ModalHandler("clan_modify", ["is_fwa", "th_min", "th_max"])
    suspend fun ModalContext.onModifyClan() {
        with(event) {
            val response = interaction.deferPublicResponse()
            val clanTag = extraData ?: run {
                response.respond { content = "Clan tag was not provided." }
                return
            }
            val cs by inject<ClanService>(ClanService::class.java)
            val isFWA = interaction.checkboxes[ModalIds.ClanModify.IS_FWA]?.value ?: false
            val thMin = interaction.textInputs[ModalIds.ClanModify.TH_MIN]?.value?.toIntOrNull() ?: JimbotStorage.thRange.first
            val thMax = interaction.textInputs[ModalIds.ClanModify.TH_MAX]?.value?.toIntOrNull() ?: JimbotStorage.thRange.last

            val clan = cs.getClanByTag(clanTag) ?: run {
                response.respond { content = "Clan not found." }
                return
            }
            val _ = cs.updateInfo(clan.id, isFWA, thMin, thMax)
            response.respond { content = "Clan Info Updated Successfully, dont forget to update the embeds in <#${channelsList["clans"]}>" }
        }
    }
}

private data class PendingClanModify(
    val tag: String,
    val isFWA: Boolean,
    val thMin: Int,
    val thMax: Int,
    val expiresAt: Instant,
)
