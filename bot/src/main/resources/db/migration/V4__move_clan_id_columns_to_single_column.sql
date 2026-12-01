ALTER TABLE clans
ADD COLUMN tracked_ids JSONB;

UPDATE clans
SET tracked_ids = jsonb_build_object(
    'mainRole', CASE WHEN main_role < 0 THEN main_role::numeric + 18446744073709551616 ELSE main_role::numeric END,
    'staffRole', CASE WHEN staff_role < 0 THEN staff_role::numeric + 18446744073709551616 ELSE staff_role::numeric END,
    'repRole', CASE WHEN rep_role < 0 THEN rep_role::numeric + 18446744073709551616 ELSE rep_role::numeric END,
    'category', CASE WHEN category < 0 THEN category::numeric + 18446744073709551616 ELSE category::numeric END,
    'announcementChannel', CASE WHEN announcement_channel < 0 THEN announcement_channel::numeric + 18446744073709551616 ELSE announcement_channel::numeric END,
    'staffChannel', CASE WHEN staff_channel < 0 THEN staff_channel::numeric + 18446744073709551616 ELSE staff_channel::numeric END,
    'chatChannel', CASE WHEN chat_channel < 0 THEN chat_channel::numeric + 18446744073709551616 ELSE chat_channel::numeric END,
    'clanCapitalChatChannel', CASE WHEN clan_capital_chat_channel < 0 THEN clan_capital_chat_channel::numeric + 18446744073709551616 ELSE clan_capital_chat_channel::numeric END,
    'botSpamChannel', CASE WHEN bot_spam_channel < 0 THEN bot_spam_channel::numeric + 18446744073709551616 ELSE bot_spam_channel::numeric END,
    'donationsLogChannel', CASE WHEN donations_log_channel < 0 THEN donations_log_channel::numeric + 18446744073709551616 ELSE donations_log_channel::numeric END,
    'donationSummaryChannel', CASE WHEN donation_summary_channel < 0 THEN donation_summary_channel::numeric + 18446744073709551616 ELSE donation_summary_channel::numeric END,
    'warLogChannel', CASE WHEN war_log_channel < 0 THEN war_log_channel::numeric + 18446744073709551616 ELSE war_log_channel::numeric END,
    'clanLogChannel', CASE WHEN clan_log_channel < 0 THEN clan_log_channel::numeric + 18446744073709551616 ELSE clan_log_channel::numeric END,
    'feedChannel', CASE WHEN feed_channel < 0 THEN feed_channel::numeric + 18446744073709551616 ELSE feed_channel::numeric END,
    'capitalGoldTrackerChannel', CASE WHEN capital_gold_tracker_channel < 0 THEN capital_gold_tracker_channel::numeric + 18446744073709551616 ELSE capital_gold_tracker_channel::numeric END,
    'clanGamesChannel', CASE WHEN clan_games_channel < 0 THEN clan_games_channel::numeric + 18446744073709551616 ELSE clan_games_channel::numeric END,
    'voiceChannel', CASE WHEN voice_channel < 0 THEN voice_channel::numeric + 18446744073709551616 ELSE voice_channel::numeric END,
    'repTalkChannel', CASE WHEN rep_talk_channel < 0 THEN rep_talk_channel::numeric + 18446744073709551616 ELSE rep_talk_channel::numeric END
);

ALTER TABLE clans
ALTER COLUMN tracked_ids SET NOT NULL;

ALTER TABLE clans
DROP COLUMN main_role,
DROP COLUMN staff_role,
DROP COLUMN rep_role,
DROP COLUMN category,
DROP COLUMN announcement_channel,
DROP COLUMN staff_channel,
DROP COLUMN chat_channel,
DROP COLUMN clan_capital_chat_channel,
DROP COLUMN bot_spam_channel,
DROP COLUMN donations_log_channel,
DROP COLUMN donation_summary_channel,
DROP COLUMN war_log_channel,
DROP COLUMN clan_log_channel,
DROP COLUMN feed_channel,
DROP COLUMN capital_gold_tracker_channel,
DROP COLUMN clan_games_channel,
DROP COLUMN voice_channel,
DROP COLUMN rep_talk_channel;

ALTER TABLE players
ADD COLUMN tracked_data JSONB;

UPDATE players
SET tracked_data = jsonb_build_object(
    'donations', donations,
    'donations_received', donations_received,
    'clan_games_points', clan_games_points
);

ALTER TABLE players
ALTER COLUMN tracked_data SET NOT NULL;

ALTER TABLE players
DROP COLUMN donations,
DROP COLUMN donations_received,
DROP COLUMN clan_games_points;
