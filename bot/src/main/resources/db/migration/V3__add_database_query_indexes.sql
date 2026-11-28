CREATE INDEX IF NOT EXISTS idx_players_user_id ON players (user_id);
CREATE INDEX IF NOT EXISTS idx_players_clan_id ON players (clan_id);
CREATE INDEX IF NOT EXISTS idx_points_player_reason ON points (player, reason);
CREATE INDEX IF NOT EXISTS idx_points_created_at ON points (created_at);
CREATE INDEX IF NOT EXISTS idx_clans_tag ON clans (tag);
CREATE INDEX IF NOT EXISTS idx_server_logs_user_timestamp ON server_logs (user_id, "timestamp" DESC);
CREATE INDEX IF NOT EXISTS idx_server_logs_user_type_timestamp ON server_logs (user_id, "type", "timestamp" DESC);
