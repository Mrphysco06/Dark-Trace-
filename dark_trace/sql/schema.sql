-- DarkTrace database setup. Run once as an admin account:
--   mysql -u root -p < sql/schema.sql
-- Requires MySQL 8.0+ (utf8mb4_0900_bin).

CREATE DATABASE IF NOT EXISTS breach_checker
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin;

USE breach_checker;

-- id = line number in rockyou.txt = popularity rank.
-- The collation is binary and NO PAD, so "Password1" and "password1", or
-- "abc" and "abc ", are different passwords (the old default collation
-- treated them as equal).
CREATE TABLE IF NOT EXISTS passwords (
    id             INT UNSIGNED NOT NULL PRIMARY KEY,
    password       VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
    length         SMALLINT UNSIGNED NOT NULL,
    strength_level VARCHAR(10) NOT NULL
);
-- The lookup index (idx_password) is created by the importer after loading.

-- Least-privilege account for the app: it only ever reads.
-- CHANGE THE PASSWORD before running.
CREATE USER IF NOT EXISTS 'darktrace'@'localhost' IDENTIFIED BY 'CHANGE_ME_TO_A_LONG_RANDOM_PASSWORD';
GRANT SELECT ON breach_checker.passwords TO 'darktrace'@'localhost';
