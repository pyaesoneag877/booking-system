ALTER TABLE booking DROP CONSTRAINT booking_no_overlap;

ALTER TABLE booking ADD CONSTRAINT booking_no_overlap EXCLUDE USING gist (
    resource_id WITH =,
    tstzrange(start_time, end_time) WITH &&
) WHERE (status IN ('PENDING', 'CONFIRMED', 'COMPLETED'));

CREATE INDEX idx_booking_customer ON booking (customer_id);