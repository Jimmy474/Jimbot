package com.jimmy.database

import com.jimmy.database.Players.clan
import com.jimmy.logger
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.dao.Entity
import org.jetbrains.exposed.v1.dao.EntityClass
import org.jetbrains.exposed.v1.javatime.timestamp
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinInstant

object Players : IdTable<String>("players") {
    override val id = varchar("id", 12).uniqueIndex().entityId()
    val name = varchar("name", 25)
    val user = reference("user_id", Users)
    val clan = reference("clan_id", Clans).nullable()
    val warWeight = integer("war_weight").default(0)
    val lastUpdatedOn = timestamp("timestamp").default(Clock.System.now().toJavaInstant())
}

class Player(id: EntityID<String>) : Entity<String>(id) {
    companion object : EntityClass<String, Player>(Players)

    var name by Players.name
    var user by User referencedOn Players.user
    var clan by Clan optionalReferencedOn Players.clan
    var warWeight by Players.warWeight
    var lastUpdatedOn by Players.lastUpdatedOn

    fun toDTO() = PlayerDTO(id.value, name, user.id.value, clan?.id?.value, warWeight, lastUpdatedOn.toKotlinInstant())
    fun fromDTO(dto: PlayerDTO) {
        name = dto.name
        user = User.findById(dto.userId)!!
        clan = dto.clanId?.let { Clan.findById(it)!! }
        warWeight = dto.warWeight
        lastUpdatedOn = dto.lastUpdatedOn.toJavaInstant()
    }
}

@Serializable
data class PlayerDTO(
    val id: String,
    val name: String,
    val userId: ULong,
    val clanId: ULong?,
    val warWeight: Int = 0,
    val lastUpdatedOn: Instant = Clock.System.now(),
) {
    val userMention: String get() = "<@$userId>"
    val lastUpdatedOnStamp: String get() = "<t:${lastUpdatedOn.epochSeconds}:R>"
}

class PlayerService(val database: Database) {
    private val log = logger()

    fun init() {
        try {
            transaction {
                SchemaUtils.create(Players)
                val tableExists = Players.exists()
                if (tableExists) log.info("Players table created successfully")
                else log.error("Failed to create Players table")
            }
        } catch (e: Exception) {
            log.error("Error during initialization: ${e.message}", e)
            throw e
        }
    }

    suspend fun addPlayer(tag: String, name: String, userId: ULong, clanId: ULong? = null) = query {
        Player.new(tag) {
            this.name = name
            this.user = User.findById(userId)!!
            clanId?.let {
                this.clan = Clan.findById(it)!!
            }
        }
    }

    suspend fun getPlayer(tag: String): PlayerDTO? = query { Player.findById(tag)?.toDTO() }

    suspend fun getPlayers(): List<PlayerDTO> = query { Player.all().map { it.toDTO() } }

    suspend fun getPlayersByClanId(clanId: ULong): List<PlayerDTO> = query {
        val temp = Players.innerJoin(Users).select(Players.columns)
            .where { (clan eq clanId) and (Users.status eq UserStatus.InClan) }
        Player.wrapRows(temp).map { it.toDTO() }
    }

    suspend fun updatePlayer(tag: String, dto: PlayerDTO) = query { Player.findById(tag)?.fromDTO(dto) }
    suspend fun deletePlayer(tag: String): Unit = query {
        Player.findById(tag)?.delete()
    }

    suspend fun updateWarWeight(tag: String, weight: Int): Boolean = query {
        Player.findById(tag)?.let {
            it.warWeight = weight
            it.lastUpdatedOn = Clock.System.now().toJavaInstant()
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
            clan = it.clan?.toDTO()
            it.clan = null
        }
        clan
    }



    private suspend fun <T> query(block: suspend JdbcTransaction.() -> T): T = suspendTransaction { block() }

}