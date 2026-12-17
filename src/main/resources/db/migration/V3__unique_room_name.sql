-- V3: a room name must be unique (bookings look rooms up by name)
ALTER TABLE room ADD CONSTRAINT uk_room_room_name UNIQUE (room_name);