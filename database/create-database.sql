-- Run these commands in MySQL Workbench as an administrator.
-- Replace the password below with your own password before executing.
CREATE DATABASE IF NOT EXISTS interview_prep
    CHARACTER SET utf8mb4 COLLATE utf8mb4_bin;
CREATE USER IF NOT EXISTS 'interview_app'@'localhost'
    IDENTIFIED BY 'REPLACE_WITH_YOUR_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
    ON interview_prep.* TO 'interview_app'@'localhost';
-- Spring Boot creates the users table automatically when it starts.
