-- Optional manual database setup for StaffSphere.
-- Spring Boot creates the database automatically when createDatabaseIfNotExist=true
-- and creates/updates the table via spring.jpa.hibernate.ddl-auto=update.
-- Run this script only if you prefer to create the schema yourself.

CREATE DATABASE IF NOT EXISTS staff_sphere
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE staff_sphere;

CREATE TABLE IF NOT EXISTS employees (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    first_name    VARCHAR(50)  NOT NULL,
    last_name     VARCHAR(50)  NOT NULL,
    email         VARCHAR(100) NOT NULL,
    phone         VARCHAR(25)  NOT NULL,
    department    VARCHAR(60)  NOT NULL,
    designation   VARCHAR(80)  NOT NULL,
    salary        DECIMAL(12,2) NOT NULL,
    joining_date  DATE         NOT NULL,
    CONSTRAINT uk_employees_email UNIQUE (email)
);
