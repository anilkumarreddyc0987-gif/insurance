-- Run once as a MySQL admin (e.g. root)
CREATE DATABASE IF NOT EXISTS insurance_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

-- Least-privilege application user. Replace the password with your own.
CREATE USER IF NOT EXISTS 'insurance_app'@'localhost' IDENTIFIED BY 'REPLACE_WITH_A_STRONG_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, DROP, REFERENCES
    ON insurance_db.* TO 'insurance_app'@'localhost';
FLUSH PRIVILEGES;
