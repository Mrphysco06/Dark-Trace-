-- ONLY if you already imported rockyou with the old version of the importer.
-- Re-importing with the new Import (--force) is the cleaner option.
-- Makes matching case-sensitive and adds the missing lookup index.

USE breach_checker;

ALTER TABLE passwords
    MODIFY password VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL;

CREATE INDEX idx_password ON passwords(password);
