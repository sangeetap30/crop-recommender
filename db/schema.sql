-- Optional: MySQL version of data/crops.csv
CREATE DATABASE IF NOT EXISTS cropdb;
USE cropdb;
CREATE TABLE crops (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(32) NOT NULL,
  soils VARCHAR(64) NOT NULL,      -- e.g. 'loamy|clay'
  seasons VARCHAR(64) NOT NULL,    -- 'kharif', 'rabi', 'annual'
  rain_min INT, rain_max INT,
  temp_min INT, temp_max INT,
  water ENUM('low','medium','high')
);
INSERT INTO crops (name,soils,seasons,rain_min,rain_max,temp_min,temp_max,water) VALUES
('Rice','clay|loamy','kharif',1000,2500,22,32,'high'),
('Wheat','loamy|clay','rabi',400,1000,12,25,'medium'),
('Cotton','black','kharif',500,1000,21,35,'medium');
-- add the remaining rows from data/crops.csv
-- In Java: DriverManager.getConnection("jdbc:mysql://localhost/cropdb","user","pass"),
-- then SELECT * FROM crops instead of reading the CSV (needs mysql-connector-j on the classpath).
