-- V6: booking status becomes a fixed set of values (PENDING / APPROVED / REJECTED)
UPDATE booking
SET status = CASE
                 WHEN lower(status) = 'approved' THEN 'APPROVED'
                 WHEN lower(status) = 'rejected' THEN 'REJECTED'
                 ELSE 'PENDING'
    END;

ALTER TABLE booking ALTER COLUMN status SET DEFAULT 'PENDING';
ALTER TABLE booking ALTER COLUMN status SET NOT NULL;
ALTER TABLE booking ADD CONSTRAINT ck_booking_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'));
