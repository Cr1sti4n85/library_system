CREATE TABLE `email_outbox` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `email_type` enum('FINE_SUCCEEDED','PASSWORD_RESET','PAYMENT_FAILED','RESERVATION_AVAILABLE','SUBSCRIPTION_SUCCEEDED','ACCOUNT_ACTIVATION','PASSWORD_RESET_CONFIRMATION','SUBSCRIPTION_CANCELED') CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `error_message` varchar(255) DEFAULT NULL,
  `max_retries` int DEFAULT NULL,
  `next_attempt_at` datetime(6) DEFAULT NULL,
  `payload` json NOT NULL,
  `recipient` varchar(255) NOT NULL,
  `retry_count` int NOT NULL,
  `sent_at` datetime(6) DEFAULT NULL,
  `status` enum('FAILED','PENDING','SENT') DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;