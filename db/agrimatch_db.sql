-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Generation Time: Dec 15, 2026 at 11:37 AM
-- Server version: 10.4.32-MariaDB
-- PHP Version: 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Database: `agrimatch_db`
--

-- --------------------------------------------------------

--
-- Table structure for table `barangays`
--

CREATE TABLE `barangays` (
  `barangay_id` int(11) NOT NULL,
  `name` varchar(100) NOT NULL,
  `latitude` decimal(10,7) NOT NULL,
  `longitude` decimal(10,7) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `barangays`
--

INSERT INTO `barangays` (`barangay_id`, `name`, `latitude`, `longitude`) VALUES
(1, 'Calinan', 7.1900000, 125.4550000),
(2, 'Tugbok', 7.1100000, 125.5000000),
(3, 'Toril', 7.0150000, 125.4950000),
(4, 'Matina', 7.0600000, 125.5700000),
(5, 'Buhangin', 7.1000000, 125.5700000),
(6, 'Bangkal', 7.0500000, 125.5500000);

-- --------------------------------------------------------

--
-- Table structure for table `buyers`
--

CREATE TABLE `buyers` (
  `buyer_id` int(11) NOT NULL,
  `full_name` varchar(100) NOT NULL,
  `contact_number` varchar(20) NOT NULL,
  `address` varchar(255) NOT NULL,
  `latitude` decimal(10,7) DEFAULT NULL,
  `longitude` decimal(10,7) DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `buyers`
--

INSERT INTO `buyers` (`buyer_id`, `full_name`, `contact_number`, `address`, `latitude`, `longitude`, `created_at`) VALUES
(1, 'Sample Buyer One', '09170000001', 'Matina, Davao City', 7.0600000, 125.5700000, '2026-11-16 06:11:15'),
(2, 'Sample Buyer Two', '09170000002', 'Buhangin, Davao City', 7.1000000, 125.5700000, '2026-11-16 06:11:32'),
(3, 'Sample Buyer Three', '09170000003', 'Bangkal, Davao City', 7.0500000, 125.5500000, '2026-11-16 06:11:52'),
(7, 'Buyer2', '0000000008', 'Toril, Davao City', 7.0150000, 125.4950000, '2026-11-30 08:47:03');

-- --------------------------------------------------------

--
-- Table structure for table `buyer_requests`
--

CREATE TABLE `buyer_requests` (
  `request_id` int(11) NOT NULL,
  `buyer_id` int(11) NOT NULL,
  `crop_id` int(11) NOT NULL,
  `requested_quantity` decimal(10,2) NOT NULL,
  `max_price_per_kg` decimal(10,2) DEFAULT NULL,
  `status` enum('OPEN','PARTIALLY_FULFILLED','FULFILLED','CANCELLED') NOT NULL DEFAULT 'OPEN',
  `source` enum('APP','SMS','CALL','COORDINATOR') NOT NULL DEFAULT 'APP',
  `request_date` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `buyer_requests`
--

INSERT INTO `buyer_requests` (`request_id`, `buyer_id`, `crop_id`, `requested_quantity`, `max_price_per_kg`, `status`, `source`, `request_date`) VALUES
(1, 1, 1, 50.00, 50.00, 'FULFILLED', 'APP', '2026-11-16 06:17:09'),
(2, 2, 4, 40.00, 40.00, 'FULFILLED', 'APP', '2026-11-16 06:17:37'),
(3, 3, 6, 60.00, 45.00, 'FULFILLED', 'APP', '2026-11-16 06:18:14'),
(4, 1, 1, 30.00, 50.00, 'CANCELLED', 'APP', '2026-11-30 06:53:27'),
(5, 7, 9, 40.00, 40.00, 'FULFILLED', 'APP', '2026-11-30 08:47:34'),
(6, 1, 4, 30.00, 40.00, 'FULFILLED', 'APP', '2026-12-06 04:47:30'),
(7, 2, 1, 80.00, 48.00, 'FULFILLED', 'COORDINATOR', '2026-12-06 11:44:53'),
(8, 3, 6, 30.00, 45.00, 'FULFILLED', 'COORDINATOR', '2026-12-06 11:44:53'),
(9, 3, 6, 100.00, 45.00, 'FULFILLED', 'COORDINATOR', '2026-12-14 08:08:54'),
(10, 2, 8, 20.00, 100.00, 'FULFILLED', 'COORDINATOR', '2026-12-14 08:08:54');

-- --------------------------------------------------------

--
-- Table structure for table `clearance_rules`
--

CREATE TABLE `clearance_rules` (
  `rule_id` int(11) NOT NULL,
  `max_days_left` int(11) NOT NULL,
  `discount_pct` decimal(5,2) NOT NULL
) ;

--
-- Dumping data for table `clearance_rules`
--

INSERT INTO `clearance_rules` (`rule_id`, `max_days_left`, `discount_pct`) VALUES
(1, 3, 15.00),
(2, 1, 30.00),
(3, 2, 20.00);

-- --------------------------------------------------------

--
-- Table structure for table `crops`
--

CREATE TABLE `crops` (
  `crop_id` int(11) NOT NULL,
  `crop_name` varchar(100) NOT NULL,
  `shelf_life_days` int(11) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `crops`
--

INSERT INTO `crops` (`crop_id`, `crop_name`, `shelf_life_days`) VALUES
(1, 'Tomato', 7),
(4, 'Cabbage', 14),
(6, 'Carrot', 21),
(7, 'Eggplant', 7),
(8, 'Bell Pepper', 10),
(9, 'Squash', 7);

-- --------------------------------------------------------

--
-- Table structure for table `crop_batches`
--

CREATE TABLE `crop_batches` (
  `batch_id` int(11) NOT NULL,
  `farmer_id` int(11) NOT NULL,
  `crop_id` int(11) NOT NULL,
  `quantity` decimal(10,2) NOT NULL,
  `price_per_kg` decimal(10,2) NOT NULL,
  `harvest_date` date NOT NULL,
  `status` enum('HARVESTED','LISTED','RESERVED','IN_TRANSIT','SOLD','SPOILED') NOT NULL DEFAULT 'HARVESTED',
  `source` enum('APP','SMS','CALL','COORDINATOR') NOT NULL DEFAULT 'APP',
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `crop_batches`
--

INSERT INTO `crop_batches` (`batch_id`, `farmer_id`, `crop_id`, `quantity`, `price_per_kg`, `harvest_date`, `status`, `source`, `updated_at`, `created_at`) VALUES
(1, 1, 1, 100.00, 45.00, '2026-11-14', 'SPOILED', 'APP', '2026-11-29 14:33:14', '2026-11-16 06:13:37'),
(2, 2, 4, 80.00, 35.00, '2026-11-13', 'SPOILED', 'APP', '2026-11-29 14:33:14', '2026-11-16 06:14:08'),
(3, 3, 6, 120.00, 40.00, '2026-11-12', 'SPOILED', 'APP', '2026-12-06 06:40:17', '2026-11-16 06:15:00'),
(5, 3, 1, 60.00, 42.00, '2026-11-13', 'SPOILED', 'APP', '2026-11-29 14:33:14', '2026-11-18 07:25:36'),
(6, 2, 1, 90.00, 48.00, '2026-11-17', 'SPOILED', 'APP', '2026-11-29 14:33:14', '2026-11-18 07:25:36'),
(7, 1, 1, 100.00, 45.00, '2026-11-24', 'SPOILED', 'COORDINATOR', '2026-12-06 06:40:17', '2026-11-29 14:36:13'),
(8, 2, 1, 90.00, 48.00, '2026-11-28', 'SPOILED', 'COORDINATOR', '2026-12-06 06:40:17', '2026-11-29 14:36:13'),
(9, 3, 1, 60.00, 42.00, '2026-11-26', 'SPOILED', 'COORDINATOR', '2026-12-06 06:40:17', '2026-11-29 14:36:13'),
(10, 2, 4, 80.00, 35.00, '2026-11-27', 'SPOILED', 'COORDINATOR', '2026-12-13 12:04:01', '2026-11-29 14:36:13'),
(11, 1, 4, 50.00, 38.00, '2026-11-19', 'SPOILED', 'COORDINATOR', '2026-12-06 06:40:17', '2026-11-29 14:36:13'),
(12, 1, 4, 50.00, 30.00, '2026-11-30', 'SPOILED', 'APP', '2026-12-15 10:12:52', '2026-11-30 06:48:34'),
(13, 1, 1, 80.00, 45.00, '2026-11-28', 'SPOILED', 'APP', '2026-12-06 06:40:17', '2026-11-30 06:53:27'),
(14, 8, 9, 50.00, 40.00, '2026-11-30', 'SPOILED', 'APP', '2026-12-13 12:04:01', '2026-11-30 08:45:52'),
(15, 8, 6, 40.00, 40.00, '2026-12-02', 'RESERVED', 'APP', '2026-12-15 10:30:12', '2026-12-02 06:06:00'),
(16, 1, 1, 100.00, 45.00, '2026-12-03', 'SPOILED', 'COORDINATOR', '2026-12-13 12:04:01', '2026-12-06 11:44:53'),
(17, 2, 1, 90.00, 48.00, '2026-12-05', 'SPOILED', 'COORDINATOR', '2026-12-13 12:04:01', '2026-12-06 11:44:53'),
(18, 3, 1, 60.00, 42.00, '2026-12-01', 'SPOILED', 'COORDINATOR', '2026-12-13 12:04:01', '2026-12-06 11:44:53'),
(19, 1, 1, 100.00, 45.00, '2026-12-09', 'RESERVED', 'COORDINATOR', '2026-12-15 10:30:12', '2026-12-14 08:08:54'),
(20, 2, 1, 90.00, 48.00, '2026-12-12', 'LISTED', 'COORDINATOR', '2026-12-14 08:08:54', '2026-12-14 08:08:54'),
(21, 3, 1, 60.00, 42.00, '2026-12-11', 'LISTED', 'COORDINATOR', '2026-12-14 08:08:54', '2026-12-14 08:08:54'),
(22, 2, 4, 80.00, 35.00, '2026-12-04', 'LISTED', 'COORDINATOR', '2026-12-14 08:08:54', '2026-12-14 08:08:54'),
(23, 1, 4, 50.00, 30.00, '2026-12-11', 'LISTED', 'COORDINATOR', '2026-12-14 08:08:54', '2026-12-14 08:08:54'),
(24, 3, 6, 120.00, 40.00, '2026-12-09', 'LISTED', 'COORDINATOR', '2026-12-14 08:08:54', '2026-12-14 08:08:54'),
(25, 8, 6, 60.00, 38.00, '2026-12-13', 'LISTED', 'APP', '2026-12-14 08:08:54', '2026-12-14 08:08:54'),
(26, 8, 9, 50.00, 40.00, '2026-12-10', 'LISTED', 'APP', '2026-12-14 08:08:54', '2026-12-14 08:08:54'),
(27, 2, 7, 40.00, 55.00, '2026-12-12', 'LISTED', 'COORDINATOR', '2026-12-14 08:08:54', '2026-12-14 08:08:54'),
(28, 3, 8, 30.00, 90.00, '2026-12-11', 'LISTED', 'COORDINATOR', '2026-12-14 08:08:54', '2026-12-14 08:08:54');

-- --------------------------------------------------------

--
-- Table structure for table `farmers`
--

CREATE TABLE `farmers` (
  `farmer_id` int(11) NOT NULL,
  `full_name` varchar(100) NOT NULL,
  `contact_number` varchar(20) NOT NULL,
  `address` varchar(255) NOT NULL,
  `latitude` decimal(10,7) DEFAULT NULL,
  `longitude` decimal(10,7) DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `farmers`
--

INSERT INTO `farmers` (`farmer_id`, `full_name`, `contact_number`, `address`, `latitude`, `longitude`, `created_at`) VALUES
(1, 'Sample Farmer One', '0000000000', 'Calinan, Davao City', 7.1900000, 125.4550000, '2026-11-16 06:04:57'),
(2, 'Sample Farmer Two', '0000000001', 'Tugbok, Davao City', 7.1100000, 125.5000000, '2026-11-16 06:09:27'),
(3, 'Sample Farmer Three', '0000000002', 'Toril, Davao City', 7.0150000, 125.4950000, '2026-11-16 06:09:47'),
(8, 'Emman Manangyad', '09916202603', 'Matina, Davao City', 7.0600000, 125.5700000, '2026-11-30 08:43:25');

-- --------------------------------------------------------

--
-- Table structure for table `reservations`
--

CREATE TABLE `reservations` (
  `reservation_id` int(11) NOT NULL,
  `request_id` int(11) NOT NULL,
  `batch_id` int(11) NOT NULL,
  `reserved_quantity` decimal(10,2) NOT NULL,
  `agreed_price_per_kg` decimal(10,2) NOT NULL,
  `distance_km` decimal(8,2) DEFAULT NULL,
  `match_score` decimal(5,4) DEFAULT NULL,
  `status` enum('PENDING','CONFIRMED','COMPLETED','CANCELLED') NOT NULL DEFAULT 'PENDING',
  `reserved_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `reservations`
--

INSERT INTO `reservations` (`reservation_id`, `request_id`, `batch_id`, `reserved_quantity`, `agreed_price_per_kg`, `distance_km`, `match_score`, `status`, `reserved_at`) VALUES
(1, 3, 3, 60.00, 40.00, 7.21, 0.6837, 'COMPLETED', '2026-11-29 14:32:57'),
(2, 1, 7, 5.00, 45.00, NULL, 0.5000, 'CANCELLED', '2026-11-30 06:57:11'),
(3, 1, 7, 50.00, 45.00, 19.23, 0.6332, 'CANCELLED', '2026-11-30 07:38:17'),
(4, 2, 11, 40.00, 38.00, 16.16, 0.6059, 'CANCELLED', '2026-11-30 07:38:17'),
(5, 5, 14, 40.00, 40.00, 9.67, 0.2420, 'CANCELLED', '2026-11-30 08:47:45'),
(6, 6, 10, 30.00, 35.00, 9.52, 0.5893, 'CANCELLED', '2026-12-06 04:48:54'),
(7, 1, 18, 50.00, 42.00, 9.67, 0.6311, 'CANCELLED', '2026-12-06 11:52:01'),
(8, 7, 18, 10.00, 42.00, 12.56, 0.6068, 'CANCELLED', '2026-12-06 11:52:01'),
(9, 2, 10, 40.00, 35.00, 7.80, 0.5996, 'COMPLETED', '2026-12-06 11:52:01'),
(10, 7, 16, 70.00, 45.00, 16.16, 0.4298, 'CANCELLED', '2026-12-06 11:52:01'),
(11, 8, 15, 30.00, 40.00, 2.47, 0.4026, 'PENDING', '2026-12-06 11:52:01'),
(12, 7, 19, 80.00, 31.50, 16.16, 0.7004, 'PENDING', '2026-12-15 10:30:12'),
(13, 1, 19, 20.00, 31.50, 19.23, 0.6872, 'PENDING', '2026-12-15 10:30:12'),
(14, 6, 22, 30.00, 29.75, 9.52, 0.6870, 'PENDING', '2026-12-15 10:30:12'),
(15, 5, 26, 40.00, 32.00, 9.67, 0.6391, 'PENDING', '2026-12-15 10:30:12'),
(16, 9, 15, 10.00, 40.00, 2.47, 0.6169, 'PENDING', '2026-12-15 10:30:12'),
(17, 1, 21, 30.00, 35.70, 9.67, 0.5849, 'PENDING', '2026-12-15 10:30:12'),
(18, 10, 28, 20.00, 90.00, 12.56, 0.4446, 'PENDING', '2026-12-15 10:30:12'),
(19, 9, 24, 90.00, 40.00, 7.21, 0.4218, 'PENDING', '2026-12-15 10:30:12');

-- --------------------------------------------------------

--
-- Table structure for table `transactions`
--

CREATE TABLE `transactions` (
  `transaction_id` int(11) NOT NULL,
  `reservation_id` int(11) NOT NULL,
  `quantity_sold` decimal(10,2) NOT NULL,
  `final_price_per_kg` decimal(10,2) NOT NULL,
  `total_amount` decimal(10,2) NOT NULL,
  `transaction_date` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `transactions`
--

INSERT INTO `transactions` (`transaction_id`, `reservation_id`, `quantity_sold`, `final_price_per_kg`, `total_amount`, `transaction_date`) VALUES
(1, 1, 60.00, 40.00, 2400.00, '2026-11-29 14:33:12'),
(2, 9, 40.00, 35.00, 1400.00, '2026-12-06 12:05:00');

-- --------------------------------------------------------

--
-- Table structure for table `users`
--

CREATE TABLE `users` (
  `user_id` int(11) NOT NULL,
  `username` varchar(50) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `role` enum('ADMIN','COORDINATOR','FARMER','BUYER') NOT NULL DEFAULT 'COORDINATOR',
  `farmer_id` int(11) DEFAULT NULL,
  `buyer_id` int(11) DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `users`
--

INSERT INTO `users` (`user_id`, `username`, `password_hash`, `role`, `farmer_id`, `buyer_id`, `created_at`) VALUES
(1, 'admin', 'pbkdf2$600000$iCeAYz+z+af3rq0t2CZ6pw==$zafsKcU3AxKreXQImlnPy0cPooT7T9kXDqjY4UUIJI0=', 'ADMIN', NULL, NULL, '2026-11-17 06:08:27'),
(2, 'farmer1', 'pbkdf2$600000$MmuL7W4qOOfqaHA0/I5YGQ==$PlCPrl5sUcYEydAIwKwi93FC+Kr9DqHrseCpT/MIPDw=', 'FARMER', 1, NULL, '2026-11-29 14:07:15'),
(3, 'buyer1', 'pbkdf2$600000$142nLB5Y6VYA2dE9Vaud9Q==$d7SipiQpoLhsOsOPHZGUbeBzJavZFJwJ7SvrpIAxoIQ=', 'BUYER', NULL, 1, '2026-11-29 14:07:15'),
(4, 'Emman', 'pbkdf2$600000$IxDpIfGuOkCvH2F4NnAiyA==$J0a0DbHf+7yMY97aXjDO/hpJQR+Kljy+q9zUhAAjOuM=', 'FARMER', 8, NULL, '2026-11-30 08:43:25'),
(5, 'buyer2', 'pbkdf2$600000$nWROFXwz8O79gSwUxafOjA==$kwdtcdCdpKHjTAgMctCD6nxmgpfSJUHizjcLxhHzzpQ=', 'BUYER', NULL, 7, '2026-11-30 08:47:03');

-- --------------------------------------------------------

--
-- Stand-in structure for view `v_available_batches`
-- (See below for the actual view)
--
CREATE TABLE `v_available_batches` (
`batch_id` int(11)
,`farmer_id` int(11)
,`crop_id` int(11)
,`crop_name` varchar(100)
,`price_per_kg` decimal(10,2)
,`harvest_date` date
,`expiry_date` date
,`days_left` int(7)
,`remaining_quantity` decimal(33,2)
);

-- --------------------------------------------------------

--
-- Structure for view `v_available_batches`
--
DROP TABLE IF EXISTS `v_available_batches`;

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `v_available_batches`  AS SELECT `b`.`batch_id` AS `batch_id`, `b`.`farmer_id` AS `farmer_id`, `b`.`crop_id` AS `crop_id`, `c`.`crop_name` AS `crop_name`, `b`.`price_per_kg` AS `price_per_kg`, `b`.`harvest_date` AS `harvest_date`, `b`.`harvest_date`+ interval `c`.`shelf_life_days` day AS `expiry_date`, to_days(`b`.`harvest_date` + interval `c`.`shelf_life_days` day) - to_days(curdate()) AS `days_left`, `b`.`quantity`- coalesce((select sum(`r`.`reserved_quantity`) from `reservations` `r` where `r`.`batch_id` = `b`.`batch_id` and `r`.`status` in ('PENDING','CONFIRMED','COMPLETED')),0) AS `remaining_quantity` FROM (`crop_batches` `b` join `crops` `c` on(`c`.`crop_id` = `b`.`crop_id`)) WHERE `b`.`status` in ('LISTED','RESERVED') ;

--
-- Indexes for dumped tables
--

--
-- Indexes for table `barangays`
--
ALTER TABLE `barangays`
  ADD PRIMARY KEY (`barangay_id`);

--
-- Indexes for table `buyers`
--
ALTER TABLE `buyers`
  ADD PRIMARY KEY (`buyer_id`),
  ADD UNIQUE KEY `uq_buyer_contact` (`contact_number`);

--
-- Indexes for table `buyer_requests`
--
ALTER TABLE `buyer_requests`
  ADD PRIMARY KEY (`request_id`),
  ADD KEY `buyer_id` (`buyer_id`),
  ADD KEY `crop_id` (`crop_id`),
  ADD KEY `idx_req_status` (`status`);

--
-- Indexes for table `clearance_rules`
--
ALTER TABLE `clearance_rules`
  ADD PRIMARY KEY (`rule_id`);

--
-- Indexes for table `crops`
--
ALTER TABLE `crops`
  ADD PRIMARY KEY (`crop_id`),
  ADD UNIQUE KEY `crop_name` (`crop_name`);

--
-- Indexes for table `crop_batches`
--
ALTER TABLE `crop_batches`
  ADD PRIMARY KEY (`batch_id`),
  ADD KEY `farmer_id` (`farmer_id`),
  ADD KEY `crop_id` (`crop_id`),
  ADD KEY `idx_batch_status` (`status`);

--
-- Indexes for table `farmers`
--
ALTER TABLE `farmers`
  ADD PRIMARY KEY (`farmer_id`),
  ADD UNIQUE KEY `uq_farmer_contact` (`contact_number`);

--
-- Indexes for table `reservations`
--
ALTER TABLE `reservations`
  ADD PRIMARY KEY (`reservation_id`),
  ADD KEY `request_id` (`request_id`),
  ADD KEY `batch_id` (`batch_id`),
  ADD KEY `idx_res_status` (`status`);

--
-- Indexes for table `transactions`
--
ALTER TABLE `transactions`
  ADD PRIMARY KEY (`transaction_id`),
  ADD UNIQUE KEY `reservation_id` (`reservation_id`);

--
-- Indexes for table `users`
--
ALTER TABLE `users`
  ADD PRIMARY KEY (`user_id`),
  ADD UNIQUE KEY `username` (`username`),
  ADD KEY `fk_users_farmer` (`farmer_id`),
  ADD KEY `fk_users_buyer` (`buyer_id`);

--
-- AUTO_INCREMENT for dumped tables
--

--
-- AUTO_INCREMENT for table `barangays`
--
ALTER TABLE `barangays`
  MODIFY `barangay_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=7;

--
-- AUTO_INCREMENT for table `buyers`
--
ALTER TABLE `buyers`
  MODIFY `buyer_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=8;

--
-- AUTO_INCREMENT for table `buyer_requests`
--
ALTER TABLE `buyer_requests`
  MODIFY `request_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=11;

--
-- AUTO_INCREMENT for table `clearance_rules`
--
ALTER TABLE `clearance_rules`
  MODIFY `rule_id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `crops`
--
ALTER TABLE `crops`
  MODIFY `crop_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=10;

--
-- AUTO_INCREMENT for table `crop_batches`
--
ALTER TABLE `crop_batches`
  MODIFY `batch_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=29;

--
-- AUTO_INCREMENT for table `farmers`
--
ALTER TABLE `farmers`
  MODIFY `farmer_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=10;

--
-- AUTO_INCREMENT for table `reservations`
--
ALTER TABLE `reservations`
  MODIFY `reservation_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=20;

--
-- AUTO_INCREMENT for table `transactions`
--
ALTER TABLE `transactions`
  MODIFY `transaction_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=3;

--
-- AUTO_INCREMENT for table `users`
--
ALTER TABLE `users`
  MODIFY `user_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=7;

--
-- Constraints for dumped tables
--

--
-- Constraints for table `buyer_requests`
--
ALTER TABLE `buyer_requests`
  ADD CONSTRAINT `buyer_requests_ibfk_1` FOREIGN KEY (`buyer_id`) REFERENCES `buyers` (`buyer_id`) ON UPDATE CASCADE,
  ADD CONSTRAINT `buyer_requests_ibfk_2` FOREIGN KEY (`crop_id`) REFERENCES `crops` (`crop_id`) ON UPDATE CASCADE;

--
-- Constraints for table `crop_batches`
--
ALTER TABLE `crop_batches`
  ADD CONSTRAINT `crop_batches_ibfk_1` FOREIGN KEY (`farmer_id`) REFERENCES `farmers` (`farmer_id`) ON UPDATE CASCADE,
  ADD CONSTRAINT `crop_batches_ibfk_2` FOREIGN KEY (`crop_id`) REFERENCES `crops` (`crop_id`) ON UPDATE CASCADE;

--
-- Constraints for table `reservations`
--
ALTER TABLE `reservations`
  ADD CONSTRAINT `reservations_ibfk_1` FOREIGN KEY (`request_id`) REFERENCES `buyer_requests` (`request_id`) ON UPDATE CASCADE,
  ADD CONSTRAINT `reservations_ibfk_2` FOREIGN KEY (`batch_id`) REFERENCES `crop_batches` (`batch_id`) ON UPDATE CASCADE;

--
-- Constraints for table `transactions`
--
ALTER TABLE `transactions`
  ADD CONSTRAINT `transactions_ibfk_1` FOREIGN KEY (`reservation_id`) REFERENCES `reservations` (`reservation_id`) ON UPDATE CASCADE;

--
-- Constraints for table `users`
--
ALTER TABLE `users`
  ADD CONSTRAINT `fk_users_buyer` FOREIGN KEY (`buyer_id`) REFERENCES `buyers` (`buyer_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_users_farmer` FOREIGN KEY (`farmer_id`) REFERENCES `farmers` (`farmer_id`) ON DELETE SET NULL ON UPDATE CASCADE;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
