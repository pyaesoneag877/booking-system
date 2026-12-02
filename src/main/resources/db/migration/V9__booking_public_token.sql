ALTER TABLE booking ADD COLUMN public_token VARCHAR(36);

UPDATE booking SET public_token = gen_random_uuid()::text;

ALTER TABLE booking ALTER COLUMN public_token SET NOT NULL;

ALTER TABLE booking ADD CONSTRAINT uq_booking_public_token UNIQUE (public_token);