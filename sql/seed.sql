-- Access control demo - starting data: two roles and two permissions.
--
-- Run it after schema.sql:
--   psql -U postgres -d access_control -f sql/seed.sql
--
-- The two demo users are NOT here. The app creates them on its first run,
-- because a password has to be hashed with a fresh random salt, and that
-- hashing code lives in Java (PasswordHasher).

INSERT INTO roles (name) VALUES ('admin'), ('analyst')
ON CONFLICT (name) DO NOTHING;

INSERT INTO permissions (name) VALUES ('payroll_db'), ('reports_db')
ON CONFLICT (name) DO NOTHING;

-- The admin role can open both databases.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.name = 'admin'
ON CONFLICT DO NOTHING;

-- The analyst role can only open the reports database.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.name = 'analyst' AND p.name = 'reports_db'
ON CONFLICT DO NOTHING;
