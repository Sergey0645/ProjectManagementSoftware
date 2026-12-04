CREATE DATABASE  IF NOT EXISTS `project_management_course` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;
USE `project_management_course`;
-- MySQL dump 10.13  Distrib 8.0.43, for Win64 (x86_64)
--
-- Host: localhost    Database: project_management_course
-- ------------------------------------------------------
-- Server version	8.0.43

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `attachments`
--

DROP TABLE IF EXISTS `attachments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `attachments` (
  `id` int NOT NULL AUTO_INCREMENT,
  `task_id` int NOT NULL,
  `file_name` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `file_path` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `file_size` bigint unsigned NOT NULL,
  `uploaded_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `file_path` (`file_path`),
  KEY `task_id` (`task_id`),
  CONSTRAINT `attachments_ibfk_1` FOREIGN KEY (`task_id`) REFERENCES `tasks` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `attachments`
--

LOCK TABLES `attachments` WRITE;
/*!40000 ALTER TABLE `attachments` DISABLE KEYS */;
INSERT INTO `attachments` VALUES (3,1,'test.txt','6c47205d-c893-4650-8f19-79282642bb3e.bin',27,'2026-12-02 01:17:48'),(4,1,'ІОТ лаба 9.pdf','3a44c259-00ee-4390-8971-9b89ce6c37df.bin',2099788,'2026-12-02 01:34:04'),(5,1,'ІА-43 Ярошенко Сергій ТРПЗ ЛР№1.pdf','f821ff7a-e327-46f1-a134-b4ea4a47f1ac.bin',331770,'2026-12-02 15:38:27'),(8,4,'Аналіз вимог до системи.txt','e3705e01-c5c7-469e-9601-7c8ca9d92d13.bin',419,'2026-12-03 11:15:24'),(9,9,'Аналіз вимог до системи.txt','ce8b0091-72c6-4992-a580-0618a3bfdb7f.bin',419,'2026-12-04 12:17:23');
/*!40000 ALTER TABLE `attachments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `iterations`
--

DROP TABLE IF EXISTS `iterations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `iterations` (
  `id` int NOT NULL AUTO_INCREMENT,
  `project_id` int NOT NULL,
  `name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `phase` enum('INCEPTION','ELABORATION','CONSTRUCTION','TRANSITION') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `start_date` date DEFAULT NULL,
  `end_date` date DEFAULT NULL,
  `status` enum('PLANNED','ACTIVE','COMPLETED') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PLANNED',
  PRIMARY KEY (`id`),
  KEY `project_id` (`project_id`),
  CONSTRAINT `iterations_ibfk_1` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `iterations`
--

LOCK TABLES `iterations` WRITE;
/*!40000 ALTER TABLE `iterations` DISABLE KEYS */;
INSERT INTO `iterations` VALUES (1,1,'Спринт №1','Розроблення основного функціоналу',NULL,'2026-12-02','2026-12-15','ACTIVE'),(2,1,'Інформаційна система','Розроблення інформаційної системи',NULL,'2026-03-08','2027-04-12','ACTIVE'),(3,1,'Спринт №2','пу',NULL,'2011-11-11','2012-12-12','PLANNED'),(4,4,'Аналіз предметної області','Визначення вимог та цілей проєкту','INCEPTION','2026-12-02','2026-12-05','COMPLETED'),(5,4,'Проєктування системи','Розроблення архітектури та структури бази даних','ELABORATION','2026-12-06','2026-12-12','ACTIVE'),(6,4,'Реалізація функціоналу','Розроблення серверної частини та вебінтерфейсу','CONSTRUCTION','2026-12-13','2026-12-23','PLANNED'),(7,4,'Підготовка до випуску','Тестування системи та підготовка фінальної версії','TRANSITION','2026-12-24','2026-12-30','PLANNED');
/*!40000 ALTER TABLE `iterations` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `projects`
--

DROP TABLE IF EXISTS `projects`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `projects` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `methodology` enum('AGILE','KANBAN','RUP') COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` enum('PLANNED','ACTIVE','COMPLETED') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PLANNED',
  `team_id` int DEFAULT NULL,
  `start_date` date DEFAULT NULL,
  `end_date` date DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `manager_id` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `team_id` (`team_id`),
  KEY `fk_projects_manager` (`manager_id`),
  CONSTRAINT `fk_projects_manager` FOREIGN KEY (`manager_id`) REFERENCES `users` (`id`) ON DELETE SET NULL,
  CONSTRAINT `projects_ibfk_1` FOREIGN KEY (`team_id`) REFERENCES `teams` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `projects`
--

LOCK TABLES `projects` WRITE;
/*!40000 ALTER TABLE `projects` DISABLE KEYS */;
INSERT INTO `projects` VALUES (1,'Розроблення вебсайту','Розроблення сучасного вебсайту','AGILE','COMPLETED',NULL,NULL,NULL,'2026-12-01 15:15:22',NULL),(2,'Мобільний застосунок','Розроблення мобільного застосунку','KANBAN','ACTIVE',1,NULL,NULL,'2026-12-01 15:20:56',NULL),(4,'Система управління інтернет-магазином','	Розроблення вебсистеми для управління товарами та замовленнями','RUP','ACTIVE',3,'2026-12-02','2026-12-30','2026-12-03 10:19:35',9);
/*!40000 ALTER TABLE `projects` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `requirements`
--

DROP TABLE IF EXISTS `requirements`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `requirements` (
  `id` int NOT NULL AUTO_INCREMENT,
  `project_id` int NOT NULL,
  `title` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `priority` enum('LOW','MEDIUM','HIGH') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MEDIUM',
  `status` enum('TODO','IN_PROGRESS','DONE') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'TODO',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `project_id` (`project_id`),
  CONSTRAINT `requirements_ibfk_1` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `requirements`
--

LOCK TABLES `requirements` WRITE;
/*!40000 ALTER TABLE `requirements` DISABLE KEYS */;
INSERT INTO `requirements` VALUES (1,2,'Інтерфейс мобільного застосунку','Реалізація зручного інтерфейсу користувача.','HIGH','IN_PROGRESS','2026-12-01 22:44:31'),(3,4,'Управління каталогом товарів','Система повинна забезпечувати додавання, редагування, перегляд та видалення товарів.','HIGH','IN_PROGRESS','2026-12-03 10:30:58'),(4,4,'Управління замовленнями','Система повинна забезпечувати створення замовлень, перегляд їхнього вмісту та зміну статусу.','HIGH','TODO','2026-12-03 10:31:21'),(5,4,'Зручний користувацький інтерфейс','Вебінтерфейс повинен бути зрозумілим, зручним та забезпечувати швидкий доступ до основних функцій.','MEDIUM','TODO','2026-12-03 10:31:56'),(6,4,'Перевірка вимог керівником','Тестування управління вимогами проєкту','MEDIUM','TODO','2026-12-04 02:37:34');
/*!40000 ALTER TABLE `requirements` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `software_versions`
--

DROP TABLE IF EXISTS `software_versions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `software_versions` (
  `id` int NOT NULL AUTO_INCREMENT,
  `project_id` int NOT NULL,
  `version_number` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `release_date` date DEFAULT NULL,
  `status` enum('PLANNED','RELEASED') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PLANNED',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `project_id` (`project_id`,`version_number`),
  CONSTRAINT `software_versions_ibfk_1` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `software_versions`
--

LOCK TABLES `software_versions` WRITE;
/*!40000 ALTER TABLE `software_versions` DISABLE KEYS */;
INSERT INTO `software_versions` VALUES (1,2,'1.0.0','Перший випуск мобільного застосунку.','2026-12-15','RELEASED','2026-12-02 00:54:28'),(3,4,'1.0.0','Перший випуск системи управління інтернет-магазином, що включає управління товарами, замовленнями та користувацький інтерфейс.','2026-12-30','PLANNED','2026-12-03 10:58:29');
/*!40000 ALTER TABLE `software_versions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tasks`
--

DROP TABLE IF EXISTS `tasks`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tasks` (
  `id` int NOT NULL AUTO_INCREMENT,
  `project_id` int NOT NULL,
  `requirement_id` int DEFAULT NULL,
  `iteration_id` int DEFAULT NULL,
  `version_id` int DEFAULT NULL,
  `assignee_id` int DEFAULT NULL,
  `title` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `priority` enum('LOW','MEDIUM','HIGH') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MEDIUM',
  `status` enum('TODO','IN_PROGRESS','DONE') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'TODO',
  `due_date` date DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `project_id` (`project_id`),
  KEY `requirement_id` (`requirement_id`),
  KEY `iteration_id` (`iteration_id`),
  KEY `version_id` (`version_id`),
  KEY `assignee_id` (`assignee_id`),
  CONSTRAINT `tasks_ibfk_1` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`),
  CONSTRAINT `tasks_ibfk_2` FOREIGN KEY (`requirement_id`) REFERENCES `requirements` (`id`),
  CONSTRAINT `tasks_ibfk_3` FOREIGN KEY (`iteration_id`) REFERENCES `iterations` (`id`),
  CONSTRAINT `tasks_ibfk_4` FOREIGN KEY (`version_id`) REFERENCES `software_versions` (`id`),
  CONSTRAINT `tasks_ibfk_5` FOREIGN KEY (`assignee_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tasks`
--

LOCK TABLES `tasks` WRITE;
/*!40000 ALTER TABLE `tasks` DISABLE KEYS */;
INSERT INTO `tasks` VALUES (1,2,1,NULL,1,1,'Розроблення інтерфейсу','Створення головної сторінки застосунку','HIGH','IN_PROGRESS','2026-12-15','2026-12-01 22:18:36'),(3,2,NULL,NULL,NULL,1,'іс','іс','MEDIUM','TODO',NULL,'2026-12-02 16:09:23'),(4,4,3,4,3,5,'Аналіз вимог до системи','Визначення функціональних вимог інтернет-магазину','HIGH','DONE','2026-12-05','2026-12-03 10:32:43'),(5,4,4,5,3,6,'Проєктування бази даних','Створення структури таблиць товарів та замовлень','HIGH','IN_PROGRESS','2026-12-12','2026-12-03 10:33:28'),(6,4,3,6,3,6,'Розроблення каталогу товарів','Реалізація функцій управління товарами та вебінтерфейсу','HIGH','TODO','2026-12-23','2026-12-03 10:34:02'),(7,4,5,7,3,7,'Тестування та підготовка до випуску','Перевірка працездатності системи перед випуском','MEDIUM','TODO','2026-12-30','2026-12-03 10:34:28'),(8,4,NULL,NULL,NULL,6,'Перевірка роботи керівника','Тестування призначення завдань розробникам','MEDIUM','TODO',NULL,'2026-12-04 01:58:56'),(9,4,NULL,NULL,NULL,10,'Перевірка роботи розробника','Тестування функціоналу розробника','MEDIUM','IN_PROGRESS','2026-12-30','2026-12-04 11:42:08');
/*!40000 ALTER TABLE `tasks` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `team_members`
--

DROP TABLE IF EXISTS `team_members`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `team_members` (
  `team_id` int NOT NULL,
  `user_id` int NOT NULL,
  `member_role` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'Developer',
  PRIMARY KEY (`team_id`,`user_id`),
  KEY `user_id` (`user_id`),
  CONSTRAINT `team_members_ibfk_1` FOREIGN KEY (`team_id`) REFERENCES `teams` (`id`),
  CONSTRAINT `team_members_ibfk_2` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `team_members`
--

LOCK TABLES `team_members` WRITE;
/*!40000 ALTER TABLE `team_members` DISABLE KEYS */;
INSERT INTO `team_members` VALUES (1,1,'Project Manager'),(3,5,'Project Manager'),(3,6,'Developer'),(3,7,'Tester'),(3,10,'Developer');
/*!40000 ALTER TABLE `team_members` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `teams`
--

DROP TABLE IF EXISTS `teams`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `teams` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `teams`
--

LOCK TABLES `teams` WRITE;
/*!40000 ALTER TABLE `teams` DISABLE KEYS */;
INSERT INTO `teams` VALUES (1,'Web Development','Команда розроблення вебсайтів','2026-12-01 15:46:09'),(2,'іа','джава','2026-12-01 17:15:11'),(3,'E-Commerce Development','Команда розроблення та тестування системи управління інтернет-магазином.','2026-12-03 10:23:16');
/*!40000 ALTER TABLE `teams` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `id` int NOT NULL AUTO_INCREMENT,
  `full_name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `password_hash` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `role` enum('ADMIN','PROJECT_MANAGER','DEVELOPER') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'DEVELOPER',
  `is_active` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  UNIQUE KEY `email` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (1,'Олександр Коваленко','kovalenko@example.com','2026-12-01 16:42:40',NULL,'DEVELOPER',1),(3,'Андрій Мельник','melnyk@example.com','2026-12-01 16:49:41',NULL,'DEVELOPER',1),(4,'міша','wdede@gmail.com','2026-12-01 17:15:59',NULL,'DEVELOPER',1),(5,'Андрій','andrii@gmail.com','2026-12-03 10:24:11',NULL,'DEVELOPER',1),(6,'Максим','maksym@example.com','2026-12-03 10:24:36','pbkdf2_sha256$600000$RNnbBOGsRkUjDNXscgrF2w==$q+XqfvgwfazXQ4N0Yc+JEzr0EuKS3b0+0G71Mp04ji4=','DEVELOPER',1),(7,'Олена','olena@example.com','2026-12-03 10:25:10',NULL,'DEVELOPER',1),(8,'Адміністратор ProjectHub','admin@projecthub.local','2026-12-03 23:10:46','pbkdf2_sha256$600000$lIj0tagMUz10QapUCS7/sw==$YMy25Np6UdPzyT7gKfol4LWF8L6VU6WEvbim/N1hBME=','ADMIN',1),(9,'Керівник проєкту — тест','manager@projecthub.local','2026-12-04 00:28:48','pbkdf2_sha256$600000$RBX0hwSaR3CZnCjzr490cg==$mZN0RJyci1Ez+GWntQl4qHeNXWHbnMAm9sgMCHJG6Lg=','PROJECT_MANAGER',1),(10,'Розробник — тест','developer@projecthub.local','2026-12-04 00:29:51','pbkdf2_sha256$600000$1w8yB4xaVmGMNvtKqBeDrg==$7MP+VrOumpGAzSooKNXuKvhJBnFi00eftJI3T4ICcDs=','DEVELOPER',1),(11,'Резервний адміністратор','admin2@projecthub.local','2026-12-04 15:34:16','pbkdf2_sha256$600000$1OYckCP5HkWfSlLN2xo6lw==$L2kaJMf6QL76KFWdBDcGLgbgPMmJNzSRcoB6jy3UlBY=','ADMIN',1);
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `version_files`
--

DROP TABLE IF EXISTS `version_files`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `version_files` (
  `id` int NOT NULL AUTO_INCREMENT,
  `version_id` int NOT NULL,
  `file_name` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `file_path` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `file_size` bigint unsigned NOT NULL,
  `uploaded_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `file_path` (`file_path`),
  KEY `version_id` (`version_id`),
  CONSTRAINT `version_files_ibfk_1` FOREIGN KEY (`version_id`) REFERENCES `software_versions` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `version_files`
--

LOCK TABLES `version_files` WRITE;
/*!40000 ALTER TABLE `version_files` DISABLE KEYS */;
INSERT INTO `version_files` VALUES (1,1,'release.txt','e542d6ef-27ea-4238-a6ee-5ad219b2ec16.bin',25,'2026-12-02 01:18:03'),(2,1,'hello.txt','75516fbe-b562-48ab-b092-64d83b3775b8.bin',14,'2026-12-02 15:39:58'),(4,3,'release-demo.bat','c88de184-5e8d-47db-8d7a-57e11e2c7479.bin',102,'2026-12-03 11:23:41');
/*!40000 ALTER TABLE `version_files` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping routines for database 'project_management_course'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-04 18:07:32
