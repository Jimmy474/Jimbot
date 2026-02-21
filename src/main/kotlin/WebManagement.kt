package com.jimmy

import com.lycoon.clashapi.models.clan.Clan
import com.lycoon.clashapi.models.player.Player
import com.lycoon.clashapi.models.player.PlayerClan

fun getCocPlayerLink(tag: String) = "https://link.clashofclans.com/en/?action=OpenPlayerProfile&tag=$tag"
fun getCocClanLink(tag: String) = "https://link.clashofclans.com/en/?action=OpenClanProfile&tag=$tag"
fun getChocolateLink(tag: String) = "https://cc.fwafarm.com/cc_n/member.php?tag=${tag.removePrefix("#")}"

fun getPlayerTagWithLink(player: Player) = "[${player.tag}](<${getCocPlayerLink(player.tag)}>)"
fun getPlayerNameWithLink(player: Player) = "[${player.name}](<${getCocPlayerLink(player.tag)}>)"
fun getClanTagWithLink(clan: PlayerClan?): String = if(clan == null) "Not In Clan" else "[${clan.tag}](<${getCocClanLink(clan.tag)}>)"
fun getClanNameTagWithLink(clan: PlayerClan?): String = if(clan == null) "Not In Clan" else "[${clan.name}\n~ ${clan.tag}](<${getCocClanLink(clan.tag)}>)"
fun getChocolateTagWithLink(tag: String,title: String? = null) = "[${title ?: "CC Link"}](${getChocolateLink(tag)})"