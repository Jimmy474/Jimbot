package com.jimmy.database

import com.jimmy.classes.logger
import com.jimmy.database.Players.clan
import com.jimmy.iLike
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IdTable
import org.jetbrains.exposed.v1.dao.Entity
import org.jetbrains.exposed.v1.dao.EntityClass
import org.jetbrains.exposed.v1.datetime.CurrentTimestamp
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import kotlin.time.Clock
import kotlin.time.Instant

object Players : IdTable<String>("players") {
    override val id = varchar("id", 12).uniqueIndex().entityId()
    val name = varchar("name", 25)
    val user = reference("user_id", Users)
    val clan = reference("clan_id", Clans).nullable()
    val warWeight = integer("war_weight").default(0)
    val donations = integer("donations").default(0)
    val donationsReceived = integer("donations_received").default(0)
    val clanGamesPoints = long("clan_games_points").default(0)
    val lastUpdatedOn = timestamp("timestamp").defaultExpression(CurrentTimestamp)

    override val primaryKey = PrimaryKey(id)
}

class Player(id: EntityID<String>) : Entity<String>(id) {
    companion object : EntityClass<String, Player>(Players)

    var name by Players.name
    var user by User referencedOn Players.user
    var clan by Clan optionalReferencedOn Players.clan
    var warWeight by Players.warWeight
    var donations by Players.donations
    var donationsReceived by Players.donationsReceived
    var clanGamesPoints by Players.clanGamesPoints
    val points by Point referrersOn Points.player
    var lastUpdatedOn by Players.lastUpdatedOn

    fun toDTO() = PlayerDTO(id.value, name, user.id.value, clan?.id?.value, warWeight, donations, donationsReceived, clanGamesPoints, points.map { it.toDTO() }, lastUpdatedOn)
    fun fromDTO(dto: PlayerDTO) {
        name = dto.name
        user = User.findById(dto.userId)!!
        clan = dto.clanId?.let { Clan.findById(it)!! }
        warWeight = dto.warWeight
        donations = dto.donations
        donationsReceived = dto.donationsReceived
        clanGamesPoints = dto.clanGamesPoints
        lastUpdatedOn = dto.lastUpdatedOn
    }

    override fun toString(): String {
        return toDTO().toString()
    }
}

@Serializable
data class PlayerDTO(
    val id: String,
    val name: String,
    val userId: ULong,
    val clanId: ULong?,
    val warWeight: Int = 0,
    val donations: Int = 0,
    val donationsReceived: Int = 0,
    val clanGamesPoints: Long = 0,
    val points: List<PointDTO> = emptyList(),
    val lastUpdatedOn: Instant = Clock.System.now(),
) {
    val userMention: String get() = "<@$userId>"
    val lastUpdatedOnStamp: String get() = "<t:${lastUpdatedOn.epochSeconds}:R>"
}

class PlayerService(val database: Database) {
    private val log = logger()

    suspend fun addPlayer(tag: String, name: String, userId: ULong, clanId: ULong? = null) = query {
        Player.new(tag.uppercase()) {
            this.name = name
            this.user = User.findById(userId)!!
            clanId?.let {
                this.clan = Clan.findById(it)!!
            }
        }
    }

    suspend fun getPlayer(tag: String): PlayerDTO? = query {
        val player = Player.findById(tag.uppercase()) ?: return@query null
        warmUpPlayerRelations(listOf(player))
        player.toDTO()
    }

    suspend fun getPlayers(): List<PlayerDTO> = query {
        val players = Player.all().toList()
        warmUpPlayerRelations(players)
        players.map { it.toDTO() }
    }

    suspend fun getPlayersWithClan(): List<PlayerDTO> = query {
        val temp = Players.innerJoin(Users).select(Players.columns)
            .where { clan.isNotNull() }
        val players = Player.wrapRows(temp).toList()
        warmUpPlayerRelations(players)
        players.map { it.toDTO() }
    }

    suspend fun getPlayersByClanId(clanId: ULong): List<PlayerDTO> = query {
        val temp = Players.innerJoin(Users).select(Players.columns)
            .where { (clan eq clanId) and (Users.status eq UserStatus.InClan) }
        val players = Player.wrapRows(temp).toList()
        warmUpPlayerRelations(players)
        players.map { it.toDTO() }
    }

    suspend fun getPlayersWithMatching(
        value: String
    ): List<Pair<String, String>> = query {
        Players
            .select(Players.id, Players.name)
            .where {
                if (value.startsWith("#")) {
                    Players.id iLike "$value%"
                } else {
                    Players.name.lowerCase() iLike "%${value.lowercase()}%"
                }
            }.map {
                it[Players.id].value to it[Players.name]
            }
    }

    suspend fun updatePlayer(tag: String, dto: PlayerDTO) = query { Player.findById(tag.uppercase())?.fromDTO(dto) }

    suspend fun updateDnR(tag: String, donations: Int, received: Int) = query {
        Player.findByIdAndUpdate(tag.uppercase()) {
            it.donations = if(it.donations > donations) donations else donations - it.donations
            it.donationsReceived = if(it.donationsReceived > received) received else received - it.donationsReceived
        }
    }

    suspend fun updateClanGamePoints(tag: String, points: Long) = query {
        Player.findByIdAndUpdate(tag.uppercase()) {
            it.clanGamesPoints = points
        }
    }

    suspend fun deletePlayer(tag: String): Unit = query {
        Player.findById(tag.uppercase())?.delete()
    }

    suspend fun updateWarWeight(tag: String, weight: Int): Boolean = query {
        Player.findById(tag.uppercase())?.let {
            it.warWeight = weight
            it.lastUpdatedOn = Clock.System.now()
            return@query true
        }
        false
    }

    suspend fun joinClan(id: String, clanId: ULong): Boolean = query {
        Player.findByIdAndUpdate(id) {
            it.clan = Clan.findById(clanId)
        } != null
    }

    suspend fun exitClan(id: String): ClanDTO? = query {
        var clan: ClanDTO? = null
        Player.findByIdAndUpdate(id) {
            it.clan?.let { currentClan ->
                warmUpClanRelations(listOf(currentClan))
                clan = currentClan.toDTO()
            }
            it.clan = null
        }
        clan
    }


    private suspend fun <T> query(block: suspend JdbcTransaction.() -> T): T = suspendTransaction(db = database) { block() }

}

internal fun warmUpPlayerRelations(
    players: Collection<Player>,
    knownUserIds: Set<EntityID<ULong>> = emptySet(),
    knownClanIds: Set<EntityID<ULong>> = emptySet()
) {
    if (players.isEmpty()) return

    val userIds = players.map { it.readValues[Players.user] }.toSet() - knownUserIds
    if (userIds.isNotEmpty()) User.find { Users.id inList userIds.toList() }.forEach { }

    val clanIds = players.mapNotNull { it.readValues[clan] }.toSet() - knownClanIds
    if (clanIds.isNotEmpty()) Clan.find { Clans.id inList clanIds.toList() }.forEach { }

    Point.warmUpReferences(players.map { it.id }, Points.player)
}