-- Initialize sample data for bai3 project
-- Run this script after the application has created the tables

-- Insert sample users (passwords are encrypted by the application)
-- Note: In real application, use the /api/auth/register endpoint instead

-- Create test database if not exists
-- CREATE DATABASE IF NOT EXISTS bai3_db;
-- USE bai3_db;

-- Sample inserts after tables are created by Spring Boot JPA
-- The passwords below are hashed using BCrypt in the application

-- SELECT * FROM users;
-- SELECT * FROM refresh_tokens;

-- Clean up (Optional - uncomment if needed)
-- DELETE FROM refresh_tokens;
-- DELETE FROM users;

-- Useful queries
-- Find all users
SELECT * FROM users;

-- Find all refresh tokens
SELECT rt.id, rt.token, rt.device_id, rt.expiry_date, u.username
FROM refresh_tokens rt
JOIN users u ON rt.user_id = u.id;

-- Find expired tokens
SELECT * FROM refresh_tokens
WHERE expiry_date < NOW();

-- Delete expired tokens
DELETE FROM refresh_tokens
WHERE expiry_date < NOW();

-- Find user sessions by device
SELECT u.username, u.email, rt.device_id, rt.expiry_date, rt.token
FROM refresh_tokens rt
JOIN users u ON rt.user_id = u.id
WHERE u.id = 1;

-- Count active tokens per user
SELECT u.username, COUNT(rt.id) as active_devices
FROM users u
LEFT JOIN refresh_tokens rt ON u.id = rt.user_id
WHERE rt.expiry_date > NOW()
GROUP BY u.id;

