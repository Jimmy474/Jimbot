package com.jimmy

import com.jimmy.classes.CheckPlayer
import com.jimmy.classes.ExitConfirmation
import com.jimmy.database.ClanDTO
import com.jimmy.database.ClanService
import com.jimmy.database.emojiMap
import com.moandjiezana.toml.Toml
import dev.kord.cache.api.ConcurrentHashMap
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.entity.Message
import org.koin.java.KoinJavaComponent.inject
import java.io.File

object JimbotStorage {
    const val SERVER_NAME = "Hakai Jins"
    const val SERVER_NAME_WITH_EMOJI = "<:thestatue:1383382077386260500> $SERVER_NAME"
    const val SERVER_NAME_WITH_ANIME = "<a:stewsmile:1380113483151966278> $SERVER_NAME"
    val syncMessageResponses = ConcurrentHashMap<Snowflake, Set<SyncInfo>>()
    val trackedApproveConfirmations = ConcurrentHashMap<Snowflake, CheckPlayer>()
    val trackedExitConfirmations = ConcurrentHashMap<Snowflake, ExitConfirmation>()
    private val toml = Toml()

    lateinit var data: TextData
    val spots: Set<SpotsInfo> = setOf(
        SpotsInfo(13, Color(0x7AB1C5)),
        SpotsInfo(14, Color(0xAC9175)),
        SpotsInfo(15, Color(0x766D8E)),
        SpotsInfo(16, Color(0xB88B51)),
        SpotsInfo(17, Color(0x242523)),
        SpotsInfo(18, Color(0xd3c0af)),
    )

    val thRange = 13..18
    val requirementsMap = mapOf(
        "Optionals" to 2,
        "Goblin" to 7,
        "Balloon" to 9,
        "Battle Blimp" to 2,
        "o-Dragon" to 9,
        "o-Electro Dragon" to 5,
        "o-Yeti" to 4,
        "o-Valkyrie" to 9,
    )

    val clansMap: Map<String, ClanDTO> field = mutableMapOf<String, ClanDTO>()
    val clansList get() = clansMap.values.toList()

    val roleGroups: List<RoleGroup> field = mutableListOf()
    val roleGroupMap: Map<String, RoleGroup> get() = roleGroups.associateBy { it.name }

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
                    "Staff",
                    roleAliasMap["stfLns"]!!,
                    clansList.map { RoleInfo(it.staffRole, it.name, null, listOf("${it.abbreviation}s")) },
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
                RoleGroup(
                    "TH",
                    roleAliasMap["thLns"]!!,
                    listOf(
                        roleAliasMap["th18"]!!,
                        roleAliasMap["th17"]!!,
                        roleAliasMap["th16"]!!,
                        roleAliasMap["th15"]!!,
                        roleAliasMap["th14"]!!,
                        roleAliasMap["th13"]!!
                    ),
                ),
                RoleGroup(
                    "Rep",
                    roleAliasMap["repLns"]!!,
                    clansList.map { RoleInfo(it.repRole, it.name, null, listOf("${it.abbreviation}Rep")) },
                    true
                ),
            )
        )
    }

    suspend fun initialize() {
        loadConfig()
        refreshClansList()
    }

    suspend fun refreshClansList(){
        val cs: ClanService by inject(ClanService::class.java)

        clansMap.clear()
        cs.getAllClans().forEach { clan ->
            clansMap[clan.abbreviation] = clan
        }
        buildRoleGroups()
    }

    fun loadConfig() {
        val fileContent = File("./resources/messages.toml")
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
            fwaBases = rawData.fwaBases
        )
    }

    private fun transform(input: String): String {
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
            .replace("<SERVER_NAME_WITH_ANIME>", SERVER_NAME_WITH_ANIME)
            .replace("<SERVER_NAME_WITH_EMOJI>", SERVER_NAME_WITH_EMOJI)
            .replace("<SERVER_NAME>", SERVER_NAME)
    }
}

data class SpotsInfo(
    val th: Int,
    val color: Color,
    var msgId: Snowflake? = null,
    val queue: ArrayDeque<Snowflake> = ArrayDeque(),
    var init :Boolean = false,
)

data class SyncInfo(
    val msg: Message,
    val responses: ConcurrentHashMap<ButtonIds, MutableSet<Snowflake>> = ConcurrentHashMap<ButtonIds, MutableSet<Snowflake>>().apply {
        put(ButtonIds.SyncYes, mutableSetOf())
        put(ButtonIds.SyncNo, mutableSetOf())
        put(ButtonIds.SyncMight, mutableSetOf())
        put(ButtonIds.SyncCan, mutableSetOf())
    }
)