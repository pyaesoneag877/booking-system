ALTER TABLE organization ADD COLUMN time_zone VARCHAR(50) NOT NULL DEFAULT 'UTC';

CREATE TABLE resource_working_hours (
                                        id          BIGSERIAL PRIMARY KEY,
                                        resource_id BIGINT NOT NULL REFERENCES resource (id) ON DELETE CASCADE,
                                        day_of_week INT    NOT NULL,
                                        open_time   TIME   NOT NULL,
                                        close_time  TIME   NOT NULL,
                                        CONSTRAINT uq_working_hours_day UNIQUE (resource_id, day_of_week),
                                        CONSTRAINT working_hours_day_valid CHECK (day_of_week BETWEEN 1 AND 7),
                                        CONSTRAINT working_hours_time_valid CHECK (close_time > open_time)
);

CREATE TABLE resource_blocked_period (
                                         id          BIGSERIAL    PRIMARY KEY,
                                         resource_id BIGINT       NOT NULL REFERENCES resource (id) ON DELETE CASCADE,
                                         start_date  DATE         NOT NULL,
                                         end_date    DATE         NOT NULL,
                                         reason      VARCHAR(200),
                                         created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
                                         CONSTRAINT blocked_period_valid CHECK (end_date >= start_date)
);

CREATE INDEX idx_blocked_period_lookup ON resource_blocked_period (resource_id, start_date, end_date);