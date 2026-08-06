-- ============================================================================
-- Student Attendance System - MySQL setup script
-- Creates the `student_attendance` schema and tables (idempotent).
--
-- NOTE: The application also creates these automatically on first run.
-- Use this script only if you prefer to provision MySQL yourself.
-- The default admin user (admin / admin123) is seeded by the app itself.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `student_attendance`
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE `student_attendance`;

CREATE TABLE IF NOT EXISTS users (
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  full_name VARCHAR(100) NOT NULL,
  password_hash VARCHAR(64) NOT NULL,
  salt VARCHAR(32) NOT NULL,
  role VARCHAR(20) NOT NULL DEFAULT 'ADMIN',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS students (
  id INT AUTO_INCREMENT PRIMARY KEY,
  student_id VARCHAR(20) NOT NULL UNIQUE,
  full_name VARCHAR(100) NOT NULL,
  email VARCHAR(100),
  phone VARCHAR(20),
  faculty VARCHAR(80),
  department VARCHAR(80),
  program VARCHAR(80),
  course VARCHAR(50),
  year_level VARCHAR(20),
  gender VARCHAR(10),
  dob DATE,
  address VARCHAR(255),
  photo_path VARCHAR(255),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS attendance (
  id INT AUTO_INCREMENT PRIMARY KEY,
  student_id VARCHAR(20) NOT NULL,
  course VARCHAR(50) NOT NULL,
  faculty VARCHAR(80),
  department VARCHAR(80),
  program VARCHAR(80),
  attendance_date DATE NOT NULL,
  status VARCHAR(10) NOT NULL,
  time_in TIME,
  method VARCHAR(20) DEFAULT 'MANUAL',
  location VARCHAR(120),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uniq_student_date (student_id, attendance_date),
  INDEX idx_att_student (student_id),
  INDEX idx_att_date (attendance_date)
);
