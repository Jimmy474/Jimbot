CREATE TABLE IF NOT EXISTS users
(
    id     BIGINT        NOT NULL,
    "name" VARCHAR(25)   NOT NULL,
    status INT DEFAULT 0 NOT NULL
);

ALTER TABLE users
    ADD CONSTRAINT users_id_unique UNIQUE (id);

CREATE TABLE IF NOT EXISTS clans
(
    id                           BIGSERIAL PRIMARY KEY,
    "name"                       VARCHAR(25) NOT NULL,
    abbreviation                 VARCHAR(5)  NOT NULL,
    tag                          VARCHAR(20) NOT NULL,
    leader_id                    BIGINT      NOT NULL,
    main_role                    BIGINT      NOT NULL,
    staff_role                   BIGINT      NOT NULL,
    rep_role                     BIGINT      NOT NULL,
    category                     BIGINT      NOT NULL,
    announcement_channel         BIGINT      NOT NULL,
    staff_channel                BIGINT      NOT NULL,
    chat_channel                 BIGINT      NOT NULL,
    clan_capital_chat_channel    BIGINT      NOT NULL,
    bot_spam_channel             BIGINT      NOT NULL,
    donations_log_channel        BIGINT      NOT NULL,
    donation_summary_channel     BIGINT      NOT NULL,
    war_log_channel              BIGINT      NOT NULL,
    clan_log_channel             BIGINT      NOT NULL,
    feed_channel                 BIGINT      NOT NULL,
    capital_gold_tracker_channel BIGINT      NOT NULL,
    clan_games_channel           BIGINT      NOT NULL,
    voice_channel                BIGINT      NOT NULL,
    rep_talk_channel             BIGINT      NOT NULL,
    CONSTRAINT fk_clans_leader_id__id FOREIGN KEY (leader_id) REFERENCES users (id) ON DELETE RESTRICT ON UPDATE RESTRICT
);

CREATE TABLE IF NOT EXISTS events
(
    id           BIGINT                NOT NULL,
    "name"       VARCHAR(25)           NOT NULL,
    start_ts     TIMESTAMP             NULL,
    end_ts       TIMESTAMP             NULL,
    has_duration BOOLEAN DEFAULT FALSE NOT NULL
);

ALTER TABLE events
    ADD CONSTRAINT events_id_unique UNIQUE (id);

CREATE TABLE IF NOT EXISTS players
(
    id          VARCHAR(12)                         NOT NULL,
    "name"      VARCHAR(25)                         NOT NULL,
    user_id     BIGINT                              NOT NULL,
    clan_id     BIGINT                              NULL,
    war_weight  INT       DEFAULT 0                 NOT NULL,
    "timestamp" TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_players_user_id__id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_players_clan_id__id FOREIGN KEY (clan_id) REFERENCES clans (id) ON DELETE RESTRICT ON UPDATE RESTRICT
);

ALTER TABLE players
    ADD CONSTRAINT players_id_unique UNIQUE (id);

CREATE TABLE IF NOT EXISTS server_logs
(
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT                               NOT NULL,
    authorizer_id BIGINT                               NULL,
    "type"        INT                                  NOT NULL,
    "timestamp"   TIMESTAMP DEFAULT CURRENT_TIMESTAMP  NOT NULL,
    notes         TEXT                                 NULL,
    roles         BIGINT[]  DEFAULT ARRAY []::bigint[] NOT NULL,
    nickname      TEXT                                 NULL
);
