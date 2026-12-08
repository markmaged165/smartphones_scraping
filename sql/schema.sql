-- Access control demo - the tables.
--
-- Run it once against an empty database:
--   psql -U postgres -d access_control -f sql/schema.sql
--
-- It drops and recreates the tables, so you can run it again while you
-- experiment. That deletes the data, including the audit log.

DROP TABLE IF EXISTS audit_log;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS role_permissions;
DROP TABLE IF EXISTS permissions;
DROP TABLE IF EXISTS roles;

-- Roles: what kind of user someone is (admin, analyst, ...).
CREATE TABLE roles (
    id   SERIAL PRIMARY KEY,
    name TEXT NOT NULL UNIQUE
);

-- Permissions: the things a role may do. Here each permission is named after
-- a database the app protects.
CREATE TABLE permissions (
    id   SERIAL PRIMARY KEY,
    name TEXT NOT NULL UNIQUE
);

-- Which permission belongs to which role. This is the join table.
CREATE TABLE role_permissions (
    role_id       INTEGER NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id INTEGER NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

-- Users. The password itself is never stored, only its salted PBKDF2 hash.
CREATE TABLE users (
    id            SERIAL PRIMARY KEY,
    username      TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    role_id       INTEGER NOT NULL REFERENCES roles(id)
);

-- Audit log: one row for every login attempt and every access decision.
CREATE TABLE audit_log (
    id          SERIAL PRIMARY KEY,
    happened_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    username    TEXT NOT NULL,
    action      TEXT NOT NULL,      -- 'LOGIN' or 'ACCESS'
    detail      TEXT NOT NULL,      -- why, or which database was asked for
    success     BOOLEAN NOT NULL
);
