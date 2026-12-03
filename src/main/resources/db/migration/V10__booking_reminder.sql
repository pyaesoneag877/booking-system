ALTER TABLE booking ADD COLUMN reminder_processed_at TIMESTAMPTZ;

CREATE INDEX idx_booking_reminder_due ON booking (start_time)
    WHERE status = 'CONFIRMED' AND reminder_processed_at IS NULL;