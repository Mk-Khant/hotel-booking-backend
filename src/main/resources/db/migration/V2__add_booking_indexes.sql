-- V2: speed up "my bookings" and the overlap check
CREATE INDEX idx_booking_user_id ON booking (user_id);
CREATE INDEX idx_booking_room_dates ON booking (rooms_id, check_in_date, check_out_date);