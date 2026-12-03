package com.jimmy.database

import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IdTable
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.notInList
import org.jetbrains.exposed.v1.dao.Entity
import org.jetbrains.exposed.v1.dao.EntityClass
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction

object Commands: IdTable<String>("commands") {
    override val id: Column<EntityID<String>> = varchar("id", 255).uniqueIndex().entityId()
    val hash = binary("hash")
    val commandId = ulong("command_id").default(0UL)
    override val primaryKey = PrimaryKey(id)
}

class Command(id: EntityID<String>): Entity<String>(id) {
    companion object: EntityClass<String, Command>(Commands)
    var hash by Commands.hash
    var commandId by Commands.commandId

    fun toDTO(): CommandDTO = CommandDTO(id.value, hash, commandId)
    fun fromDTO(dto: CommandDTO) {
        hash = dto.hash
        commandId = dto.commandId
    }

    override fun toString(): String = toDTO().toString()
}

@Serializable
data class CommandDTO(val key: String, val hash: ByteArray, val commandId: ULong) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as CommandDTO

        if (key != other.key) return false
        if (!hash.contentEquals(other.hash)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = 31 * result + hash.contentHashCode()
        return result
    }
}

class CommandService(val database: Database) {
    suspend fun addNewCommand(dto: CommandDTO) = query{
        Command.new { fromDTO(dto) }
    }

    suspend fun updateCommand(dto: CommandDTO): Unit = query {
        Command.findById(dto.key)?.let {
            if(!it.hash.contentEquals(dto.hash)) it.hash = dto.hash
            if(it.commandId != dto.commandId) it.commandId = dto.commandId
            return@query
        }
        Command.new { fromDTO(dto) }
    }

    suspend fun updateCommandId(key: String, id: ULong) = query {
        Command.findByIdAndUpdate(key) {
            it.commandId = id
        }
    }

    suspend fun getCommand(key: String) = query {
        Command.findById(key)?.toDTO()
    }

    suspend fun validateHash(key: String, hash: ByteArray): Boolean = query {
        Command.findById(key)?.let { command ->
            val equal = command.hash.contentEquals(hash)
            if(!equal) Command.findByIdAndUpdate(key) { it.hash = hash }
            return@query equal
        }
        false
    }

    suspend fun removeByKey(key: String) = query {
        Command.findById(key)?.delete()
    }

    suspend fun removeOldCommands(keys: List<String>) = query {
        Commands.deleteWhere { Commands.id notInList keys }
    }

    suspend fun getAll(): List<CommandDTO> = query {
        Command.all().map { it.toDTO() }
    }

    private suspend fun <T> query(block: suspend JdbcTransaction.() -> T): T = suspendTransaction { block() }
}