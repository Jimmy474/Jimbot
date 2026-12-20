package com.jimmy.database

import com.jimmy.JimbotStorage
import com.jimmy.classes.ClanTrackedIds
import com.jimmy.classes.logger
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.ULongIdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.dao.ULongEntity
import org.jetbrains.exposed.v1.dao.ULongEntityClass
import org.jetbrains.exposed.v1.datetime.CurrentTimestampWithTimeZone
import org.jetbrains.exposed.v1.datetime.timestampWithTimeZone
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import org.jetbrains.exposed.v1.json.jsonb
import java.time.OffsetDateTime

val IdsJson = Json{
    ignoreUnknownKeys = true
    encodeDefaults = true
}

object Clans : ULongIdTable("clans") {
    val name = varchar("name", 25)
    val abbreviation = varchar("abbreviation", 5)
    val tag = varchar("tag", 20)
    val isFWA = bool("isFWA").default(false)
    val thMin = integer("th_min").default(JimbotStorage.thRange.first)
    val thMax = integer("th_max").default(JimbotStorage.thRange.last)
    val leader = reference("leader_id", Users)
    val trackedIds = jsonb<ClanTrackedIds>("tracked_ids", IdsJson)
    val lastWarLogUpdate = timestampWithTimeZone("last_war_log_update").defaultExpression(CurrentTimestampWithTimeZone)
    val lastRaidSeasonUpdate = timestampWithTimeZone("last_raid_season_update").defaultExpression(CurrentTimestampWithTimeZone)
}

class Clan(id: EntityID<ULong>) : ULongEntity(id) {
    companion object : ULongEntityClass<Clan>(Clans)

    var name by Clans.name
    var abbreviation by Clans.abbreviation
    var tag by Clans.tag
    var isFWA by Clans.isFWA
    var thMin by Clans.thMin
    var thMax by Clans.thMax
    var leader by User referencedOn Clans.leader
    var trackedIds by Clans.trackedIds
    var lastWarLogUpdate by Clans.lastWarLogUpdate
    var lastRaidSeasonUpdate by Clans.lastRaidSeasonUpdate


    val players by Player optionalReferrersOn  Players.clan

    fun toDTO() = ClanDTO(
        id.value,
        name,
        abbreviation,
        tag,
        isFWA,
        thMin,
        thMax,
        leader.toDTO(),
        trackedIds,
        players.map { it.toDTO() },
        lastWarLogUpdate,
        lastRaidSeasonUpdate
    )

    fun fromDTO(dto: ClanDTO) {
        name = dto.name
        abbreviation = dto.abbreviation
        tag = dto.tag
        isFWA = dto.isFWA
        thMin = dto.thMin
        thMax = dto.thMax
        leader = User.findById(dto.leader.id)!!
        trackedIds = dto.trackedIds
        lastWarLogUpdate = dto.lastWarLogUpdate
        lastRaidSeasonUpdate = dto.lastRaidSeasonUpdate
    }

    override fun toString(): String {
        return "Clan(name='$name', abbreviation='$abbreviation', tag='$tag')"
    }
}

@Serializable
data class ClanDTO(
    val id: ULong,
    val name: String,
    val abbreviation: String,
    val tag: String,
    val isFWA: Boolean = false,
    val thMin: Int = 13,
    val thMax: Int = 18,
    val leader: UserDTO,
    val trackedIds: ClanTrackedIds,
    val players: List<PlayerDTO> = emptyList(),
    @Serializable(with = OffsetDateTimeSerializer::class)
    val lastWarLogUpdate: OffsetDateTime,
    @Serializable(with = OffsetDateTimeSerializer::class)
    val lastRaidSeasonUpdate: OffsetDateTime,
) {
    val mention = "<@&${trackedIds.mainRole}>"
    val repsMention = "<@&${trackedIds.repRole}>"

    class OffsetDateTimeSerializer: KSerializer<OffsetDateTime>{
        override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("OffsetDateTime", PrimitiveKind.STRING)

        override fun serialize(encoder: Encoder, value: OffsetDateTime) {
            encoder.encodeString(value.toString())
        }

        override fun deserialize(decoder: Decoder): OffsetDateTime {
            return OffsetDateTime.parse(decoder.decodeString())
        }
    }
}

class ClanService(val database: Database) {
    private val log = logger()

    suspend fun addNewClan(clan: ClanDTO): ULong = query { Clan.new { fromDTO(clan) }.id.value }

    suspend fun updateLeader(userId: ULong, clanTag: String): Pair<ClanDTO, UserDTO>? = query {
        val user = User.findById(userId) ?: return@query null
        val formattedTag = clanTag.let { ut -> if (ut.startsWith('#')) ut else "#$ut" }
        val clan = Clan.find { Clans.tag eq formattedTag }.firstOrNull() ?: return@query null
        val oldLeader = clan.leader
        clan.leader = user
        warmUpUserRelations(listOf(oldLeader))
        warmUpClanRelations(listOf(clan))
        clan.toDTO() to oldLeader.toDTO()
    }

    suspend fun getClanById(clanId: ULong): ClanDTO? = query {
        val clan = Clan.findById(clanId) ?: return@query null
        warmUpClanRelations(listOf(clan))
        clan.toDTO()
    }

    suspend fun getClanByTag(tag: String): ClanDTO? = query {
        val clan = Clan.find { Clans.tag eq tag }.firstOrNull() ?: return@query null
        warmUpClanRelations(listOf(clan))
        clan.toDTO()
    }

    suspend fun doesClanExist(clanTag: String): Boolean = query {
        Clans.select(Clans.tag).where { Clans.tag eq clanTag }.singleOrNull() != null
    }

    suspend fun getAllClans(): List<ClanDTO> = query {
        val clans = Clan.all().toList()
        warmUpClanRelations(clans)
        clans.map { it.toDTO() }
    }

    suspend fun getAllTags(): List<String> = query {
        Clans.select(Clans.tag).map { it[Clans.tag] }
    }

    suspend fun updateInfo(clanId: ULong, isFWA: Boolean, thMin: Int, thMax: Int): ClanDTO? = query {
        Clan.findById(clanId)?.let { clan ->
            clan.isFWA = isFWA
            clan.thMin = thMin
            clan.thMax = thMax
            warmUpClanRelations(listOf(clan))
            clan.toDTO()
        }
    }

    suspend fun updateLastWarLogUpdate(clanId: ULong, lastWarLogUpdate: OffsetDateTime): ClanDTO? = query {
        Clan.findById(clanId)?.let { clan ->
            clan.lastWarLogUpdate = lastWarLogUpdate
            warmUpClanRelations(listOf(clan))
            clan.toDTO()
        }
    }

    suspend fun updateLastRaidSeasonUpdate(clanId: ULong, lastRaidSeasonUpdate: OffsetDateTime): ClanDTO? = query {
        Clan.findById(clanId)?.let { clan ->
            clan.lastRaidSeasonUpdate = lastRaidSeasonUpdate
            warmUpClanRelations(listOf(clan))
            clan.toDTO()
        }
    }

    suspend fun removeClanById(clanId: ULong) = query { Clan.findById(clanId)?.delete() }

    private suspend fun <T> query(block: suspend JdbcTransaction.() -> T): T = suspendTransaction(db = database) { block() }
}

internal fun warmUpClanRelations(clans: Collection<Clan>) {
    if (clans.isEmpty()) return

    val clanIds = clans.map { it.id }.distinct()
    val leaderIds = clans.map { it.readValues[Clans.leader] }.distinct()
    val clanPlayers = Player.warmUpOptReferences(clanIds, Players.clan)
    val leaderPlayers = Player.warmUpReferences(leaderIds, Players.user)

    User.find { Users.id inList leaderIds }.forEach { _ -> }
    warmUpPlayerRelations(
        (clanPlayers + leaderPlayers).distinctBy { it.id },
        knownUserIds = leaderIds.toSet(),
        knownClanIds = clanIds.toSet()
    )
}