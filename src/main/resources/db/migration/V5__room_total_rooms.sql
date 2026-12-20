-- V5: each room type has a number of physical rooms (default 10)
ALTER TABLE room ADD COLUMN total_rooms integer NOT NULL DEFAULT 10;
ALTER TABLE room ADD CONSTRAINT ck_room_total_rooms CHECK (total_rooms > 0);
