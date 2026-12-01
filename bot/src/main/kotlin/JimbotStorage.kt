package com.jimmy

import com.jimmy.classes.*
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
    var guildId: ULong = 1377693725005844500UL
    var serverName: String = "Hakai Jins"
    val SERVER_NAME: String get() = serverName

    var serverNameWithEmoji: String = "<:server_logo:1480909827738964152> Hakai Jins"
    val SERVER_NAME_WITH_EMOJI: String get() = getEmojiReplaced(serverNameWithEmoji)

    var syncDetailsId: ULong = 1383117541932531752UL
    var syncCategoryId: ULong = 1383114783959679147UL

    var roleGroupConfigs: List<RoleGroupConfig> = emptyList()

    val syncMessageResponses = ConcurrentHashMap<Snowflake, Set<SyncInfo>>()
    val trackedApproveConfirmations = ConcurrentHashMap<Snowflake, CheckPlayer>()
    val trackedExitConfirmations = ConcurrentHashMap<Snowflake, ExitConfirmation>()
    private val toml = Toml()

    lateinit var data: TextData
    lateinit var requirements: Requirements
    lateinit var env: Env
    var spots: Set<SpotsInfo> = setOf()

    val thRange: IntRange
        get() = if (::data.isInitialized) data.townHallMin..data.townHallMax else 13..19

    val thRangeFull: IntRange = 9..thRange.last

    val clansMap: Map<String, ClanDTO> field = mutableMapOf<String, ClanDTO>()
    val clansList get() = clansMap.values.toList()

    val roleGroups: List<RoleGroup> field = mutableListOf()
    val roleGroupMap: Map<String, RoleGroup> get() = roleGroups.associateBy { it.name }

    lateinit var emojiMap: Map<String, Emoji>

    fun buildRoleGroups() {
        roleGroups.clear()
        if (roleGroupConfigs.isNotEmpty()) {
            roleGroups.addAll(
                roleGroupConfigs.mapNotNull { config ->
                    val separator = roleAliasMap[config.separator] ?: return@mapNotNull null
                    val roles: List<RoleInfo> = when (config.dynamicType?.lowercase()) {
                        "rep" -> clansList.map { RoleInfo(it.trackedIds.repRole, it.name, null, listOf("${it.abbreviation}Rep")) }
                        "staff" -> clansList.map { RoleInfo(it.trackedIds.staffRole, it.name, null, listOf("${it.abbreviation}s")) }
                        "clan" -> clansList.map { RoleInfo(it.trackedIds.mainRole, it.name, it.abbreviation.uppercase(), listOf(it.abbreviation)) }
                        "th" -> thRangeFull.mapNotNull { roleAliasMap["th$it"] }
                        else -> config.roles.mapNotNull { roleAliasMap[it] }
                    }
                    RoleGroup(config.name, separator, roles, config.sameWeight)
                }
            )
        } else {
            roleGroups.addAll(
                listOf(
                    RoleGroup(
                        "Leadership",
                        roleAliasMap["leadLns"] ?: return,
                        listOfNotNull(roleAliasMap["lead"], roleAliasMap["co"], roleAliasMap["eld"], roleAliasMap["trn"])
                    ),
                    RoleGroup(
                        "Rep",
                        roleAliasMap["repLns"] ?: return,
                        clansList.map { RoleInfo(it.trackedIds.repRole, it.name, null, listOf("${it.abbreviation}Rep")) },
                        true
                    ),
                    RoleGroup(
                        "Staff",
                        roleAliasMap["stfLns"] ?: return,
                        clansList.map { RoleInfo(it.trackedIds.staffRole, it.name, null, listOf("${it.abbreviation}s")) },
                        true
                    ),
                    RoleGroup(
                        "Gatekeeper",
                        roleAliasMap["recLns"] ?: return,
                        listOfNotNull(roleAliasMap["gate"]),
                        true
                    ),
                    RoleGroup(
                        "Clan",
                        roleAliasMap["clanLns"] ?: return,
                        clansList.map {
                            RoleInfo(
                                it.trackedIds.mainRole,
                                it.name,
                                it.abbreviation.uppercase(),
                                listOf(it.abbreviation)
                            )
                        },
                        true
                    ),
                    RoleGroup(
                        "TH",
                        roleAliasMap["thLns"] ?: return,
                        thRangeFull.mapNotNull { roleAliasMap["th$it"] },
                    ),
                    RoleGroup(
                        "New",
                        roleAliasMap["newLns"] ?: return,
                        listOfNotNull(
                            roleAliasMap["app"],
                            roleAliasMap["member"],
                            roleAliasMap["reApp"],
                            roleAliasMap["miss"],
                            roleAliasMap["uqf"]
                        ),
                    ),
                )
            )
        }
    }

    suspend fun initialize(isProd: Boolean) {
        env = Env(isProd)
        loadAll()
    }

    suspend fun refreshClansList() {
        val cs: ClanService by inject(ClanService::class.java)

        clansMap.clear()
        cs.getAllClans().forEach { clan ->
            clansMap[clan.tag] = clan
        }
        buildRoleGroups()
    }

    fun getConfigFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        val f3 = File(path.removePrefix("./"))
        if (f3.exists()) return f3
        val f4 = File("../" + path.removePrefix("./"))
        if (f4.exists()) return f4
        return f1
    }

    fun loadConfig() {
        val fileContent = getConfigFile("./resources/serverConfig.toml")
        val parsedToml = toml.read(fileContent)

        parsedToml.getString("guildId")?.toULongOrNull()?.let { guildId = it }
            ?: parsedToml.getLong("guildId")?.let { guildId = it.toULong() }
        parsedToml.getString("serverName")?.let { serverName = it }
        parsedToml.getString("serverNameWithEmoji")?.let { serverNameWithEmoji = it }
            ?: run { serverNameWithEmoji = serverName }

        val parsedRoles = parsedToml.getTables("roles")
        if (parsedRoles != null && parsedRoles.isNotEmpty()) {
            rolesList = parsedRoles.mapNotNull { table ->
                val id = table.getString("id")?.toULongOrNull()
                    ?: table.getLong("id")?.toULong()
                    ?: return@mapNotNull null
                val name = table.getString("name") ?: ""
                val prefix = table.getString("prefix")
                val aliases = table.getList<String>("aliases") ?: emptyList()
                RoleInfo(id, name, prefix, aliases)
            }
        }

        val parsedChannels = parsedToml.getTable("channels")
        if (parsedChannels != null) {
            channelsList = parsedChannels.toMap().mapNotNull { (key, value) ->
                val ulongVal = (value as? String)?.toULongOrNull()
                    ?: (value as? Number)?.toLong()?.toULong()
                if (ulongVal != null) key to ulongVal else null
            }.toMap()
        }

        val parsedTags = parsedToml.getTable("tags")
        if (parsedTags != null) {
            tagList = parsedTags.toMap().mapNotNull { (key, value) ->
                val ulongVal = (value as? String)?.toULongOrNull()
                    ?: (value as? Number)?.toLong()?.toULong()
                if (ulongVal != null) key to ulongVal else null
            }.toMap()
        }

        val syncTable = parsedToml.getTable("sync")
        if (syncTable != null) {
            syncTable.getString("details")?.toULongOrNull()?.let { syncDetailsId = it }
                ?: syncTable.getLong("details")?.let { syncDetailsId = it.toULong() }
            syncTable.getString("category")?.toULongOrNull()?.let { syncCategoryId = it }
                ?: syncTable.getLong("category")?.let { syncCategoryId = it.toULong() }
        }

        val parsedSpots = parsedToml.getTables("spots")
        if (parsedSpots != null && parsedSpots.isNotEmpty()) {
            spots = parsedSpots.mapNotNull { table ->
                val th = table.getLong("th")?.toInt() ?: return@mapNotNull null
                val colorStr = table.getString("color") ?: "0xFFFFFF"
                val colorInt = colorStr.removePrefix("0x").removePrefix("#").toIntOrNull(16) ?: 0xFFFFFF
                SpotsInfo(th, Color(colorInt))
            }.toSet()
        }

        val parsedRoleGroups = parsedToml.getTables("roleGroups")
        if (parsedRoleGroups != null && parsedRoleGroups.isNotEmpty()) {
            roleGroupConfigs = parsedRoleGroups.mapNotNull { table ->
                val name = table.getString("name") ?: return@mapNotNull null
                val separator = table.getString("separator") ?: return@mapNotNull null
                val roles = table.getList<String>("roles") ?: emptyList()
                val dynamicType = table.getString("dynamicType")
                val sameWeight = table.getBoolean("sameWeight") ?: false
                RoleGroupConfig(name, separator, roles, dynamicType, sameWeight)
            }
        }

        val rawData = parsedToml.to(TextData::class.java)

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
            points = rawData.points,
            leadershipChange = transform(rawData.leadershipChange),
        )

        val fileReqs = getConfigFile("./resources/requirements.toml")
        if (fileReqs.exists()) {
            val rawRequirements = toml.read(fileReqs).to(Requirements::class.java)
            requirements = rawRequirements.copy(
                requiredTroops = rawRequirements.requiredTroops.mapKeys { it.key.removeSurrounding("\"", "\"") },
                optionalTroops = rawRequirements.optionalTroops.mapKeys { it.key.removeSurrounding("\"", "\"") }
            )
        }

        buildRoleGroups()
    }

    suspend fun loadEmojis() {
        val emojiFile = getConfigFile("./resources/emojis.json")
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
        val emojiReplaced = getEmojiReplaced(input)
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

    private fun getEmojiReplaced(input: String): String = Regex("<\\[[A-z0-9]+]>").replace(input) {
        val key = it.groupValues[0].removeSurrounding("<", ">").removeSurrounding("[", "]")
        emojiMap[key]?.toString() ?: it.value
    }

    suspend fun loadAll() {
        loadEmojis()
        loadConfig()
        refreshClansList()
    }
}

data class Env(val isProduction: Boolean)