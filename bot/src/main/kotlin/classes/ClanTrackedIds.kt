package com.jimmy.classes

import kotlinx.serialization.Serializable

@Serializable
data class ClanTrackedIds(
    val mainRole: ULong,
    val staffRole: ULong,
    val repRole: ULong,
    val category: ULong,
    val announcementChannel: ULong,
    val staffChannel: ULong,
    val chatChannel: ULong,
    val leaderboardChannel: ULong,
    val clanCapitalChatChannel: ULong,
    val botSpamChannel: ULong,
    val donationsLogChannel: ULong,
    val donationSummaryChannel: ULong,
    val warLogChannel: ULong,
    val clanLogChannel: ULong,
    val feedChannel: ULong,
    val capitalGoldTrackerChannel: ULong,
    val clanGamesChannel: ULong,
    val voiceChannel: ULong,
    val repTalkChannel: ULong,
)