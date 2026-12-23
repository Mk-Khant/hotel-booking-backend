-- V8: how many guests one room of this type can hold (default 2)
ALTER TABLE room ADD COLUMN max_guests integer NOT NULL DEFAULT 2;
ALTER TABLE room ADD CONSTRAINT ck_room_max_guests CHECK (max_guests > 0);
