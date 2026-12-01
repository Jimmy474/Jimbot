ALTER TABLE players ALTER COLUMN tracked_data SET DEFAULT '{}'::jsonb;
DROP INDEX IF EXISTS idx_players_user_id;
DROP INDEX IF EXISTS idx_players_clan_id;
DROP INDEX IF EXISTS idx_clans_tag;
DROP INDEX IF EXISTS idx_server_logs_user_timestamp;
DROP INDEX IF EXISTS idx_server_logs_user_type_timestamp;
DROP INDEX IF EXISTS idx_points_player_reason;
DROP INDEX IF EXISTS idx_points_created_at;
