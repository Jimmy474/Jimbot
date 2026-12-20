package com.jimmy.classes

import dev.turingcomplete.textcaseconverter.StandardTextCases
import dev.turingcomplete.textcaseconverter.StandardWordsSplitters
import dev.turingcomplete.textcaseconverter.toTextCase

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
    TROPHIES,
    EXP,
    CUSTOM;

    val n = name.lowercase()
    val title = name.toTextCase(StandardTextCases.PASCAL_SNAKE_CASE, StandardWordsSplitters.UNDERSCORE).replace("_", " ")
}

