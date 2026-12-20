package com.jimmy.commands.clan

import com.jimmy.annotations.ModalHandler
import com.jimmy.annotations.SlashCommand
import com.jimmy.classes.JimbotException
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.PlayerService
import dev.kord.core.behavior.interaction.modal
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.behavior.interaction.response.createPublicFollowup
import dev.kord.core.event.interaction.ModalSubmitInteractionCreateEvent
import generated.ModalIds
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import org.koin.java.KoinJavaComponent.inject

@SlashCommand
class WWMassUpdate: BaseClanCommand() {
    override val description: String = "Mass update clan members war weight by uploading a csv file with 2 columns, name and war weight."

    override suspend fun execute(context: SlashCommandContext) {
        context.event.interaction.modal(ModalIds.MassUpdateWw.title,ModalIds.MassUpdateWw.id){
            label("War Weight CSV File"){
                description = "CSV file with 2 columns, name and war weight."
                fileUpload(ModalIds.MassUpdateWw.WW_FILE){
                    required = true
                    minValues = 1
                    maxValues = 1
                }
            }
        }
    }

    @ModalHandler("mass_update_ww", ["ww_file"])
    suspend fun ModalSubmitInteractionCreateEvent.onUpload(){
        val resp = interaction.respondPublic { content = "Processing..." }
        val wwFileId = interaction.fileUploads[ModalIds.MassUpdateWw.WW_FILE]?.valueIds[0] ?: throw JimbotException.MissingArgument("War Weight File Not Found")
        val wwFile = interaction.resolvedObjects?.attachments!![wwFileId].takeIf { it?.isImage == false } ?: throw JimbotException.NotFound("War Weight File Is Either An Image Or Not Found")
        val data = HttpClient().get(wwFile.url).bodyAsText()
        val ps by inject<PlayerService>(PlayerService::class.java)

        readCsvSimple(data).forEach { (val playerName, val warWeight) ->
            if (!ps.updateWarWeightByName(playerName, warWeight)) {
                resp.createPublicFollowup { content = "Failed to update war weight for $playerName" }
            }
        }
        resp.createPublicFollowup { content = "War weights update successful" }
    }

    fun readCsvSimple(file: String): List<WWRow> {
        try {
            val lines = file.lines()
            if(lines.first() != "name,ww") throw JimbotException.InvalidArgument("Invalid CSV file format, expected 'name,ww' as first line but got '${lines.first()}'")
            return lines.drop(1).filter { it.isNotBlank() }.map { line ->
                val tokens = line.split(",")
                WWRow(
                    playerName = tokens[0].trim(),
                    warWeight = (tokens[1].trim().toInt() * 0.005f).toInt()
                )
            }.toList()
        } catch (e: IndexOutOfBoundsException) {
            log.error("Error reading CSV file: ${e.message}", e)
            return emptyList()
        }
    }

    data class WWRow(val playerName: String, val warWeight: Int)
}