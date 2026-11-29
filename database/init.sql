-- Standalone MySQL 8 Database Initialization Script for ATHLETIQ AI v2.0
CREATE DATABASE IF NOT EXISTS athletiq_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE athletiq_db;
-- Note: Flyway automatically applies V1__v1_core_schema.sql, V2__v2_innovation_schema.sql, and V3__seed_data.sql on Spring Boot startup.
-- This script ensures the schema exists cleanly for manual inspection or MySQL CLI provisioning.
