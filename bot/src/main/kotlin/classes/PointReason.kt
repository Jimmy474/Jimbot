package com.jimmy.classes

import com.jimmy.toCapitalCase

enum class PointReason {
    MISSED_WAR_ATTACK,
    MISSED_RAID_ATTACK,
    LOSE_WAR_3_STAR,
    DIDNT_ATTACK_MIRROR,
    STUPID_RAID_ATTACKS,
    OFFENSIVE_BEHAVIOUR,
    WAR_ATTACK,
    RAID_ATTACK,
    DONATIONS,
    DONATIONS_RECEIVED,
    CLAN_GAMES,
    CLAN_RUSH,
    ARMY_LEVEL,
    MULTIPLAYER,
    LEGENDS,
    EXP,
    CUSTOM;

    val n = name.lowercase()
    val title = n.toCapitalCase()
}