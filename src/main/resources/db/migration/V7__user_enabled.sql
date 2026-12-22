-- V7: an admin can disable a staff account (a disabled user cannot log in)
ALTER TABLE users ADD COLUMN enabled boolean NOT NULL DEFAULT true;
