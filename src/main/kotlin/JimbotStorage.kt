package com.jimmy

import com.jimmy.classes.CheckPlayer
import com.jimmy.classes.ExitConfirmation
import com.jimmy.classes.TextData
import com.jimmy.database.ClanDTO
import com.jimmy.database.ClanService
import com.jimmy.database.Emoji
import com.moandjiezana.toml.Toml
import dev.kord.cache.api.ConcurrentHashMap
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.common.entity.optional.value
import dev.kord.core.Kord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.koin.java.KoinJavaComponent.inject
import java.io.File

object JimbotStorage {
    const val SERVER_NAME = "Hakai Jins"
    const val SERVER_NAME_WITH_EMOJI = "<:server_logo:1480909827738964152> $SERVER_NAME"
    val syncMessageResponses = ConcurrentHashMap<Snowflake, Set<SyncInfo>>()
    val trackedApproveConfirmations = ConcurrentHashMap<Snowflake, CheckPlayer>()
    val trackedExitConfirmations = ConcurrentHashMap<Snowflake, ExitConfirmation>()
    private val toml = Toml()

    lateinit var data: TextData
    lateinit var requirements: Requirements
    lateinit var env: Env
    val spots: Set<SpotsInfo> = setOf(
        SpotsInfo(9, Color(0x555555)),
        SpotsInfo(10, Color(0xB85E52)),
        SpotsInfo(11, Color(0xE7DDCD)),
        SpotsInfo(12, Color(0x7D83D3)),
        SpotsInfo(13, Color(0x7AB1C5)),
        SpotsInfo(14, Color(0xAC9175)),
        SpotsInfo(15, Color(0x766D8E)),
        SpotsInfo(16, Color(0xB88B51)),
        SpotsInfo(17, Color(0x242523)),
        SpotsInfo(18, Color(0xD3C0AF)),
    )

    val thRange: IntRange
        get() = if (::data.isInitialized) data.townHallMin..data.townHallMax else 13..18

    val thRangeFull: IntRange = 9..thRange.last

    val clansMap: Map<String, ClanDTO> field = mutableMapOf<String, ClanDTO>()
    val clansList get() = clansMap.values.toList()

    val roleGroups: List<RoleGroup> field = mutableListOf()
    val roleGroupMap: Map<String, RoleGroup> get() = roleGroups.associateBy { it.name }

    lateinit var emojiMap: Map<String, Emoji>

    fun buildRoleGroups() {
        roleGroups.clear()
        roleGroups.addAll(
            listOf(
                RoleGroup(
                    "Leadership",
                    roleAliasMap["leadLns"]!!,
                    listOf(roleAliasMap["lead"]!!, roleAliasMap["co"]!!, roleAliasMap["eld"]!!, roleAliasMap["trn"]!!)
                ),
                RoleGroup(
                    "Rep",
                    roleAliasMap["repLns"]!!,
                    clansList.map { RoleInfo(it.repRole, it.name, null, listOf("${it.abbreviation}Rep")) },
                    true
                ),
                RoleGroup(
                    "Staff",
                    roleAliasMap["stfLns"]!!,
                    clansList.map { RoleInfo(it.staffRole, it.name, null, listOf("${it.abbreviation}s")) },
                    true
                ),
                RoleGroup(
                    "Gatekeeper",
                    roleAliasMap["recLns"]!!,
                    listOf(roleAliasMap["gate"]!!),
                    true
                ),
                RoleGroup(
                    "Clan",
                    roleAliasMap["clanLns"]!!,
                    clansList.map {
                        RoleInfo(
                            it.mainRole,
                            it.name,
                            it.abbreviation.uppercase(),
                            listOf(it.abbreviation)
                        )
                    },
                    true
                ),
                RoleGroup(
                    "TH",
                    roleAliasMap["thLns"]!!,
                    thRangeFull.mapNotNull { roleAliasMap["th$it"] },
                ),
                RoleGroup(
                    "New",
                    roleAliasMap["newLns"]!!,
                    listOf(
                        roleAliasMap["app"]!!,
                        roleAliasMap["member"]!!,
                        roleAliasMap["reApp"]!!,
                        roleAliasMap["miss"]!!,
                        roleAliasMap["uqf"]!!
                    ),
                ),
            )
        )
    }

    suspend fun initialize(isProd: Boolean) {
        env = Env(isProd)
        loadAll()
    }

    suspend fun refreshClansList(){
        val cs: ClanService by inject(ClanService::class.java)

        clansMap.clear()
        cs.getAllClans().forEach { clan ->
            clansMap[clan.tag] = clan
        }
        buildRoleGroups()
    }

    fun loadConfig() {
        val fileContent = File("./resources/serverConfig.toml")
        val rawData = toml.read(fileContent).to(TextData::class.java)

        data = rawData.copy(
            applyInfo = transform(rawData.applyInfo),
            requirements = transform(rawData.requirements),
            approved = transform(rawData.approved),
            failedReq = transform(rawData.failedReq),
            clanEmbed = transform(rawData.clanEmbed),
            lazyCwl = transform(rawData.lazyCwl),
            whatIsFwa = transform(rawData.whatIsFwa),
            thUpgradeFaqs = rawData.thUpgradeFaqs.map { transform(it).trimIndent() },
            rules = transform(rawData.rules),
            fwaBases = rawData.fwaBases,
            leadershipChange = transform(rawData.leadershipChange),
        )

        val fileReqs = File("./resources/requirements.toml")
        val rawRequirements = toml.read(fileReqs).to(Requirements::class.java)
        requirements = rawRequirements.copy(
            requiredTroops = rawRequirements.requiredTroops.mapKeys { it.key.removeSurrounding("\"", "\"") },
            optionalTroops = rawRequirements.optionalTroops.mapKeys { it.key.removeSurrounding("\"", "\"") }
        )
    }

    suspend fun loadEmojis() {
        val emojiFile = File("./resources/emojis.json")
        if (!emojiFile.exists()) {
            val kord by inject<Kord>(Kord::class.java)
            val emojis = kord.rest.application.getApplicationEmojis(kord.selfId).items
            withContext(Dispatchers.IO) {
                emojiFile.createNewFile()
                emojiFile.writeText(emojis.joinToString(", ", "[", "]") {
                    """{"id" : ${it.id?.value}, "name" : "${it.name}", "animated" : ${it.animated.value}}"""
                })
            }
            logger().info("Emojis Loaded from bot as the emojis.json file was not found")
        }

        emojiMap = Json.decodeFromString<List<Emoji>>(emojiFile.readText()).associateBy { it.name }
    }

    fun transform(input: String): String {
        val emojiReplaced = Regex("<\\[[A-z0-9]+]>").replace(input) {
            val key = it.groupValues[0].removeSurrounding("<", ">").removeSurrounding("[", "]")
            emojiMap[key]?.toString() ?: it.value
        }
        val channelReplaced = Regex("<#[A-z0-9]+>").replace(emojiReplaced) {
            val key = it.groupValues[0].removeSurrounding("<", ">").removePrefix("#")
            "<#${channelsList[key] ?: it.value}>"
        }
        val roleReplaced = Regex("<&[A-z0-9]+>").replace(channelReplaced) {
            val key = it.groupValues[0].removeSurrounding("<", ">").removePrefix("&")
            roleAliasMap[key]?.mention ?: it.value
        }
        return roleReplaced
            .replace("<SERVER_NAME_WITH_EMOJI>", SERVER_NAME_WITH_EMOJI)
            .replace("<SERVER_NAME>", SERVER_NAME)
    }

    suspend fun loadAll() {
        loadEmojis()
        loadConfig()
        refreshClansList()
    }
}

data class Env(val isProduction: Boolean)