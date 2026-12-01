package com.jimmy.classes

import com.jimmy.JimbotStorage
import dev.kord.common.entity.Snowflake
import dev.kord.core.entity.Role

var GUILD_ID: Snowflake
    get() = Snowflake(JimbotStorage.guildId)
    set(value) { JimbotStorage.guildId = value.value }

data class RoleInfo(
    val id: ULong,
    val name: String,
    val prefix: String? = null,
    val aliases: List<String> = listOf()
){
    val mention: String get() { return "<@&$id>" }
    val sf: Snowflake get() { return Snowflake(id) }
}

data class RoleGroup(
    val name: String,
    val separator: RoleInfo,
    val roles: List<RoleInfo>,
    val sameWeight: Boolean = false,
) {
    fun isRoleInGroup(role: Role): Boolean = roles.any { it.sf == role.id }
    fun isRoleInGroup(role: ULong): Boolean = roles.any { it.id == role }
    fun isRoleInGroup(role: RoleInfo): Boolean = roles.any { it == role }
}

data class RoleGroupConfig(
    val name: String,
    val separator: String,
    val roles: List<String> = emptyList(),
    val dynamicType: String? = null,
    val sameWeight: Boolean = false,
)

var rolesList: List<RoleInfo> = listOf()

var channelsList: Map<String, ULong> = mapOf()

var tagList: Map<String, ULong> = mapOf()

val roleAliasMap: Map<String, RoleInfo> get() = rolesList.associateBy { it.aliases.firstOrNull() ?: it.name }
fun roleSet(vararg roleAliases: String): Set<Snowflake> =
    roleAliases.mapNotNull { alias -> roleAliasMap[alias]?.let { Snowflake(it.id) } }.toSet()

object SyncHelper {
    val details: Snowflake get() = Snowflake(channelsList["syncDet"] ?: JimbotStorage.syncDetailsId)
    val category: Snowflake get() = Snowflake(JimbotStorage.syncCategoryId)

    val rolesToChannel get() = JimbotStorage.clansList.associate { Snowflake(it.trackedIds.repRole) to Snowflake(it.trackedIds.repTalkChannel) }
}