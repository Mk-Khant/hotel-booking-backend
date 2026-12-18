-- V4: rename CUSTOMER -> GUEST and add RECEPTIONIST.
-- users_roles points to roles.id, so existing users keep their role automatically.
UPDATE roles SET role_name = 'ROLE_GUEST' WHERE role_name = 'ROLE_CUSTOMER';

-- Make sure all three roles exist (also on a brand new database)
INSERT INTO roles (role_name)
SELECT v.r
FROM (VALUES ('ROLE_ADMIN'), ('ROLE_RECEPTIONIST'), ('ROLE_GUEST')) AS v(r)
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE roles.role_name = v.r);

-- A role name must be unique
ALTER TABLE roles ADD CONSTRAINT uk_roles_role_name UNIQUE (role_name);
