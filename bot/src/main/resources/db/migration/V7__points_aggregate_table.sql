CREATE TABLE IF NOT EXISTS point_aggregates (id BIGSERIAL PRIMARY KEY, player VARCHAR(12) NOT NULL, points REAL NOT NULL, reason INT NOT NULL, "period" INT NOT NULL, period_start TIMESTAMP NOT NULL, CONSTRAINT fk_point_aggregates_player__id FOREIGN KEY (player) REFERENCES players(id) ON DELETE RESTRICT ON UPDATE RESTRICT);
ALTER TABLE point_aggregates ADD CONSTRAINT point_aggregates_player_reason_period_period_start_unique UNIQUE (player, reason, "period", period_start);
CREATE SEQUENCE IF NOT EXISTS point_aggregates_id_seq START WITH 1 MINVALUE 1 MAXVALUE 9223372036854775807;
CREATE INDEX points_created_at ON points (created_at);
