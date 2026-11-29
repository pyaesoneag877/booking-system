CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE booking (
                         id              BIGSERIAL    PRIMARY KEY,
                         organization_id BIGINT       NOT NULL REFERENCES organization (id),
                         resource_id     BIGINT       NOT NULL REFERENCES resource (id),
                         customer_id     BIGINT       NOT NULL REFERENCES customer (id),
                         start_time      TIMESTAMPTZ  NOT NULL,
                         end_time        TIMESTAMPTZ  NOT NULL,
                         status          VARCHAR(20)  NOT NULL,
                         notes           VARCHAR(500),
                         created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
                         updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
                         CONSTRAINT booking_time_valid CHECK (end_time > start_time),
                         CONSTRAINT booking_no_overlap EXCLUDE USING gist (
        resource_id WITH =,
        tstzrange(start_time, end_time) WITH &&
    ) WHERE (status IN ('PENDING', 'CONFIRMED'))
);

CREATE INDEX idx_booking_org_start ON booking (organization_id, start_time);