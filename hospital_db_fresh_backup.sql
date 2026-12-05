-- MySQL dump 10.13  Distrib 8.4.13, for Linux (x86_64)
--
-- Host: localhost    Database: hospital_db_fresh
-- ------------------------------------------------------
-- Server version	8.4.13

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `hospital_db_fresh`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `hospital_db_fresh` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `hospital_db_fresh`;

--
-- Table structure for table `address`
--

DROP TABLE IF EXISTS `address`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `address` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `active` bit(1) NOT NULL,
  `address_line` varchar(1000) DEFAULT NULL,
  `country` varchar(120) DEFAULT NULL,
  `district` varchar(120) DEFAULT NULL,
  `locality` varchar(120) DEFAULT NULL,
  `mandal` varchar(120) DEFAULT NULL,
  `mobile_number` varchar(24) DEFAULT NULL,
  `pin` varchar(16) DEFAULT NULL,
  `pmrn` varchar(32) DEFAULT NULL,
  `state` varchar(120) DEFAULT NULL,
  `village` varchar(120) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=66 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `address`
--

LOCK TABLES `address` WRITE;
/*!40000 ALTER TABLE `address` DISABLE KEYS */;
INSERT INTO `address` VALUES (1,_binary '','H.No 72-48, Housing Board Colony, Miyapur','India','Khammam','Miyapur','Miyapur','9848008497','500001','PMRN-202612030001','Telangana','Miyapur'),(2,_binary '','H.No 104-91, Gandhi Chowk, Begumpet','India','Hyderabad','Begumpet','Begumpet','9848012927','500001','PMRN-202612030002','Telangana','Begumpet'),(3,_binary '','H.No 63-22, MG Road, Begumpet','India','Nizamabad','Begumpet','Begumpet','9848007263','500001','PMRN-202612030003','Telangana','Begumpet'),(4,_binary '','H.No 23-91, Nehru Nagar, Dilsukhnagar','India','Nizamabad','Dilsukhnagar','Dilsukhnagar','9848001843','500001','PMRN-202612030004','Telangana','Dilsukhnagar'),(5,_binary '','H.No 58-24, Nehru Nagar, Ameerpet','India','Karimnagar','Ameerpet','Ameerpet','9848006585','500001','PMRN-202612030005','Telangana','Ameerpet'),(6,_binary '','H.No 35-67, Main Road, Madhapur','India','Hyderabad','Madhapur','Madhapur','9848003457','500001','PMRN-202612030006','Telangana','Madhapur'),(7,_binary '','H.No 24-20, Gandhi Chowk, Begumpet','India','Warangal','Begumpet','Begumpet','9848001919','500001','PMRN-202612030007','Telangana','Begumpet'),(8,_binary '','H.No 89-38, Green Park Avenue, Gachibowli','India','Hyderabad','Gachibowli','Gachibowli','9848010870','500001','PMRN-202612030008','Telangana','Gachibowli'),(9,_binary '','H.No 49-82, Main Road, Banjara Hills','India','Khammam','Banjara Hills','Banjara Hills','9848005424','500001','PMRN-202612030009','Telangana','Banjara Hills'),(10,_binary '','H.No 32-73, Lake View Colony, Madhapur','India','Warangal','Madhapur','Madhapur','9848003036','500001','PMRN-202612030010','Telangana','Madhapur'),(11,_binary '','H.No 47-64, Nehru Nagar, Gachibowli','India','Khammam','Gachibowli','Gachibowli','9848005120','500001','PMRN-202612030011','Telangana','Gachibowli'),(12,_binary '','H.No 12-29, MG Road, Banjara Hills','India','Karimnagar','Banjara Hills','Banjara Hills','9848000281','500001','PMRN-202612030012','Telangana','Banjara Hills'),(13,_binary '',NULL,'India','Siddipet',NULL,'Siddipet',NULL,NULL,NULL,'Telangana','Siddipet'),(14,_binary '',NULL,'India','Medak',NULL,'Medak',NULL,NULL,NULL,'Telangana','Medak'),(15,_binary '','siddipet','India','Siddipet',NULL,'Siddipet',NULL,NULL,'PMRN-202612030013','Telangana','Siddipet'),(16,_binary '','siddipet','India','Siddipet',NULL,'Siddipet','9502423408','502375','PMRN-202612050001','Telangana','Siddipet'),(17,_binary '','H.No 57-55, Green Park Avenue, Dilsukhnagar','India','Hyderabad','Dilsukhnagar','Dilsukhnagar','9848006447','500001','PMRN-202612050002','Telangana','Dilsukhnagar'),(18,_binary '','H.No 92-19, Green Park Avenue, Miyapur','India','Nizamabad','Miyapur','Miyapur','9848011237','500001','PMRN-202612050003','Telangana','Miyapur'),(19,_binary '','H.No 106-99, MG Road, Begumpet','India','Warangal','Begumpet','Begumpet','9848013188','500001','PMRN-202612050004','Telangana','Begumpet'),(20,_binary '','H.No 79-50, MG Road, Begumpet','India','Karimnagar','Begumpet','Begumpet','9848009479','500001','PMRN-202612050005','Telangana','Begumpet'),(21,_binary '','H.No 38-1, Nehru Nagar, Begumpet','India','Nizamabad','Begumpet','Begumpet','9848003854','500001','PMRN-202612050006','Telangana','Begumpet'),(22,_binary '','H.No 42-92, Banjara Lane, Madhapur','India','Hyderabad','Madhapur','Madhapur','9848004406','500001','PMRN-202612050007','Telangana','Madhapur'),(23,_binary '','H.No 76-34, Banjara Lane, Ameerpet','India','Warangal','Ameerpet','Ameerpet','9848009106','500001','PMRN-202612050008','Telangana','Ameerpet'),(24,_binary '','H.No 52-50, Banjara Lane, Secunderabad','India','Hyderabad','Secunderabad','Secunderabad','9848005787','500001','PMRN-202612050009','Telangana','Secunderabad'),(25,_binary '','H.No 97-20, Station Road, Banjara Hills','India','Hyderabad','Banjara Hills','Banjara Hills','9848011942','500001','PMRN-202612050010','Telangana','Banjara Hills'),(26,_binary '','H.No 71-64, Temple Street, Ameerpet','India','Khammam','Ameerpet','Ameerpet','9848008372','500001','PMRN-202612050011','Telangana','Ameerpet'),(27,_binary '','H.No 108-13, Main Road, Dilsukhnagar','India','Karimnagar','Dilsukhnagar','Dilsukhnagar','9848013488','500001','PMRN-202612050012','Telangana','Dilsukhnagar'),(28,_binary '','H.No 107-18, Temple Street, Ameerpet','India','Karimnagar','Ameerpet','Ameerpet','9848013376','500001','PMRN-202612050013','Telangana','Ameerpet'),(29,_binary '','H.No 22-46, Temple Street, Jubilee Hills','India','Khammam','Jubilee Hills','Jubilee Hills','9848001648','500001','PMRN-202612050014','Telangana','Jubilee Hills'),(30,_binary '','H.No 45-88, Lake View Colony, Madhapur','India','Nizamabad','Madhapur','Madhapur','9848004824','500001','PMRN-202612050015','Telangana','Madhapur'),(31,_binary '','H.No 66-4, MG Road, Secunderabad','India','Warangal','Secunderabad','Secunderabad','9848007693','500001','PMRN-202612050016','Telangana','Secunderabad'),(32,_binary '',NULL,'India','Siddipet',NULL,'Siddipet',NULL,'502375',NULL,'Telangana','Mittapally'),(33,_binary '',NULL,'India','Siddipet','Mundrai','Nanganoor',NULL,'502375',NULL,'Telangana','Mundrai'),(34,_binary '','H.No 50-34, Main Road, Begumpet','India','Nizamabad','Begumpet','Begumpet','9848005481','500001','PMRN-202612050017','Telangana','Begumpet'),(35,_binary '','H.No 82-30, Main Road, Miyapur','India','Khammam','Miyapur','Miyapur','9848009908','500001','PMRN-202612050018','Telangana','Miyapur'),(36,_binary '','H.No 41-34, Lake View Colony, Secunderabad','India','Hyderabad','Secunderabad','Secunderabad','9848004317','500001','PMRN-202612050019','Telangana','Secunderabad'),(37,_binary '','H.No 73-46, Housing Board Colony, Secunderabad','India','Hyderabad','Secunderabad','Secunderabad','9848008709','500001','PMRN-202612050020','Telangana','Secunderabad'),(38,_binary '','H.No 44-53, Housing Board Colony, Gachibowli','India','Karimnagar','Gachibowli','Gachibowli','9848004691','500001','PMRN-202612050021','Telangana','Gachibowli'),(39,_binary '','H.No 30-95, Temple Street, Secunderabad','India','Warangal','Secunderabad','Secunderabad','9848002762','500001','PMRN-202612050022','Telangana','Secunderabad'),(40,_binary '','H.No 10-97, Station Road, Gachibowli','India','Nizamabad','Gachibowli','Gachibowli','9848000079','500001','PMRN-202612050023','Telangana','Gachibowli'),(41,_binary '','H.No 81-42, MG Road, Dilsukhnagar','India','Warangal','Dilsukhnagar','Dilsukhnagar','9848009774','500001','PMRN-202612050024','Telangana','Dilsukhnagar'),(42,_binary '','H.No 67-23, Temple Street, Banjara Hills','India','Nizamabad','Banjara Hills','Banjara Hills','9848007877','500001','PMRN-202612050025','Telangana','Banjara Hills'),(43,_binary '','H.No 94-46, Green Park Avenue, Jubilee Hills','India','Karimnagar','Jubilee Hills','Jubilee Hills','9848011552','500001','PMRN-202612050026','Telangana','Jubilee Hills'),(44,_binary '','H.No 103-58, Banjara Lane, Dilsukhnagar','India','Warangal','Dilsukhnagar','Dilsukhnagar','9848012828','500001','PMRN-202612050027','Telangana','Dilsukhnagar'),(45,_binary '','Mittapally, Siddipet, Siddipet, Telangana, India, 502375','India','Siddipet',NULL,'Siddipet','900000003','502375','PMRN-202612050028','Telangana','Mittapally'),(46,_binary '','Mittapally, Siddipet, Siddipet, Telangana, India, 502375','India','Siddipet',NULL,'Siddipet','9848533365','502375','202612050029','Telangana','Mittapally'),(47,_binary '','Medak, Medak, Medak, Telangana, India','India','Medak',NULL,'Medak',NULL,NULL,'202612050030','Telangana','Medak'),(48,_binary '','Mittapally, Siddipet, Siddipet, Telangana, India, 502375','India','Siddipet',NULL,'Siddipet','6752365425','502375','202612050031','Telangana','Mittapally'),(49,_binary '','H.No 96-63, Gandhi Chowk, Secunderabad','India','Hyderabad','Secunderabad','Secunderabad','9848011818','500001','202612040001','Telangana','Secunderabad'),(50,_binary '','H.No 11-63, Main Road, Begumpet','India','Karimnagar','Begumpet','Begumpet','9848000144','500001','202612040002','Telangana','Begumpet'),(51,_binary '','H.No 87-55, Banjara Lane, Banjara Hills','India','Nizamabad','Banjara Hills','Banjara Hills','9848010610','500001','202612040003','Telangana','Banjara Hills'),(52,_binary '','H.No 83-53, Banjara Lane, Jubilee Hills','India','Warangal','Jubilee Hills','Jubilee Hills','9848010018','500001','202612040004','Telangana','Jubilee Hills'),(53,_binary '','H.No 20-6, MG Road, Begumpet','India','Hyderabad','Begumpet','Begumpet','9848001413','500001','202612040005','Telangana','Begumpet'),(54,_binary '','H.No 90-80, Temple Street, Dilsukhnagar','India','Hyderabad','Dilsukhnagar','Dilsukhnagar','9848011025','500001','202612040006','Telangana','Dilsukhnagar'),(55,_binary '','H.No 70-16, Main Road, Dilsukhnagar','India','Karimnagar','Dilsukhnagar','Dilsukhnagar','9848008227','500001','202612040007','Telangana','Dilsukhnagar'),(56,_binary '','H.No 31-92, Station Road, Dilsukhnagar','India','Karimnagar','Dilsukhnagar','Dilsukhnagar','9848002882','500001','202612040008','Telangana','Dilsukhnagar'),(57,_binary '','H.No 46-63, Gandhi Chowk, Kukatpally','India','Khammam','Kukatpally','Kukatpally','9848004964','500001','202612040009','Telangana','Kukatpally'),(58,_binary '','H.No 25-66, Housing Board Colony, Banjara Hills','India','Karimnagar','Banjara Hills','Banjara Hills','9848002124','500001','202612040010','Telangana','Banjara Hills'),(59,_binary '','H.No 54-37, Nehru Nagar, Miyapur','India','Karimnagar','Miyapur','Miyapur','9848006101','500001','202612040011','Telangana','Miyapur'),(60,_binary '','H.No 84-88, Green Park Avenue, Jubilee Hills','India','Khammam','Jubilee Hills','Jubilee Hills','9848010202','500001','202612040012','Telangana','Jubilee Hills'),(61,_binary '','H.No 39-48, Temple Street, Madhapur','India','Khammam','Madhapur','Madhapur','9848004026','500001','202612040013','Telangana','Madhapur'),(62,_binary '','H.No 16-19, Green Park Avenue, Begumpet','India','Karimnagar','Begumpet','Begumpet','9848000834','500001','202612040014','Telangana','Begumpet'),(63,_binary '','H.No 29-5, Temple Street, Dilsukhnagar','India','Warangal','Dilsukhnagar','Dilsukhnagar','9848002609','500001','202612040015','Telangana','Dilsukhnagar'),(64,_binary '','H.No 19-13, Temple Street, Kukatpally','India','Karimnagar','Kukatpally','Kukatpally','9848001301','500001','202612040016','Telangana','Kukatpally'),(65,_binary '','H.No 85-74, Main Road, Miyapur','India','Warangal','Miyapur','Miyapur','9848010343','500001','202612040017','Telangana','Miyapur');
/*!40000 ALTER TABLE `address` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `app_login_audit`
--

DROP TABLE IF EXISTS `app_login_audit`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `app_login_audit` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `event_time` datetime(6) NOT NULL,
  `ip_address` varchar(64) DEFAULT NULL,
  `status` varchar(24) NOT NULL,
  `user_agent` varchar(255) DEFAULT NULL,
  `user_id` bigint DEFAULT NULL,
  `username` varchar(60) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_login_audit_user` (`username`),
  KEY `idx_login_audit_time` (`event_time`)
) ENGINE=InnoDB AUTO_INCREMENT=34 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `app_login_audit`
--

LOCK TABLES `app_login_audit` WRITE;
/*!40000 ALTER TABLE `app_login_audit` DISABLE KEYS */;
INSERT INTO `app_login_audit` VALUES (1,'2026-12-03 13:07:21.007895','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT; Windows NT 10.0; en-US) WindowsPowerShell/5.1.19041.6456',1,'admin'),(2,'2026-12-03 13:09:10.104889','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT; Windows NT 10.0; en-US) WindowsPowerShell/5.1.19041.6456',1,'admin'),(3,'2026-12-03 13:09:59.007919','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT; Windows NT 10.0; en-US) WindowsPowerShell/5.1.19041.6456',1,'admin'),(4,'2026-12-03 13:10:25.910080','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT; Windows NT 10.0; en-US) WindowsPowerShell/5.1.19041.6456',1,'admin'),(5,'2026-12-03 13:10:57.934597','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT; Windows NT 10.0; en-US) WindowsPowerShell/5.1.19041.6456',1,'admin'),(6,'2026-12-03 13:11:53.377236','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT; Windows NT 10.0; en-US) WindowsPowerShell/5.1.19041.6456',1,'admin'),(7,'2026-12-03 13:19:06.950187','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT; Windows NT 10.0; en-US) WindowsPowerShell/5.1.19041.6456',1,'admin'),(8,'2026-12-03 13:22:19.742497','127.0.0.1','SUCCESS','Mozilla/5.0 (Windows NT; Windows NT 10.0; en-US) WindowsPowerShell/5.1.19041.6456',1,'admin'),(9,'2026-12-03 13:31:11.083875','127.0.0.1','SUCCESS','Mozilla/5.0 (Windows NT; Windows NT 10.0; en-US) WindowsPowerShell/5.1.19041.6456',1,'admin'),(10,'2026-12-03 13:43:35.399870','127.0.0.1','SUCCESS','Mozilla/5.0 (Windows NT; Windows NT 10.0; en-US) WindowsPowerShell/5.1.19041.6456',1,'admin'),(11,'2026-12-03 14:10:41.815796','127.0.0.1','BAD_CREDENTIALS','Mozilla/5.0 (Windows NT; Windows NT 10.0; en-US) WindowsPowerShell/5.1.19041.6456',NULL,'otstaff'),(12,'2026-12-03 14:11:02.098939','127.0.0.1','SUCCESS','Mozilla/5.0 (Windows NT; Windows NT 10.0; en-US) WindowsPowerShell/5.1.19041.6456',1,'admin'),(13,'2026-12-03 14:13:23.213145','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36',1,'admin'),(14,'2026-12-03 14:13:44.951513','127.0.0.1','SUCCESS','Mozilla/5.0 (Windows NT; Windows NT 10.0; en-US) WindowsPowerShell/5.1.19041.6456',1,'admin'),(15,'2026-12-03 14:13:45.734200','127.0.0.1','SUCCESS','Mozilla/5.0 (Windows NT; Windows NT 10.0; en-US) WindowsPowerShell/5.1.19041.6456',11,'otstaff'),(16,'2026-12-03 14:16:00.234998','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36',1,'admin'),(17,'2026-12-03 15:00:48.164263','103.174.80.91','SUCCESS','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36',1,'admin'),(18,'2026-12-03 15:06:28.315176','2409:40f0:dc:31f9:5847:e7ff:fe29:e1a4','SUCCESS','Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Mobile Safari/537.36',1,'admin'),(19,'2026-12-03 15:57:22.694812','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36',1,'admin'),(20,'2026-12-03 19:29:37.808759','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36',1,'admin'),(21,'2026-12-04 09:41:47.768897','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36',1,'admin'),(22,'2026-12-04 09:55:59.139791','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36',1,'admin'),(23,'2026-12-05 11:27:42.759544','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36',1,'admin'),(24,'2026-12-05 11:41:08.322921','103.174.80.89','SUCCESS','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36',1,'admin'),(25,'2026-12-05 11:41:09.167885','117.213.201.122','SUCCESS','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/109.0.0.0 Safari/537.36',1,'admin'),(26,'2026-12-05 12:50:49.693640','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT; Windows NT 10.0; en-US) WindowsPowerShell/5.1.19041.6456',1,'admin'),(27,'2026-12-05 12:52:04.832804','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT; Windows NT 10.0; en-US) WindowsPowerShell/5.1.19041.6456',1,'admin'),(28,'2026-12-05 13:45:03.425452','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36',1,'admin'),(29,'2026-12-05 15:54:02.031978','117.213.201.122','SUCCESS','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36',1,'admin'),(30,'2026-12-05 19:22:29.919574','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36',1,'admin'),(31,'2026-12-05 20:18:07.851619','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36',1,'admin'),(32,'2026-12-05 20:41:46.764458','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36',1,'admin'),(33,'2026-12-05 22:13:02.679454','0:0:0:0:0:0:0:1','SUCCESS','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36',1,'admin');
/*!40000 ALTER TABLE `app_login_audit` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `app_permission`
--

DROP TABLE IF EXISTS `app_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `app_permission` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `code` varchar(64) NOT NULL,
  `description` varchar(250) DEFAULT NULL,
  `module` varchar(40) NOT NULL,
  `name` varchar(120) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_app_perm_code` (`code`),
  KEY `idx_app_perm_module` (`module`)
) ENGINE=InnoDB AUTO_INCREMENT=65 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `app_permission`
--

LOCK TABLES `app_permission` WRITE;
/*!40000 ALTER TABLE `app_permission` DISABLE KEYS */;
INSERT INTO `app_permission` VALUES (1,'2026-12-03 10:30:30.194993','SYSTEM','2026-12-03 10:30:30.194993','SYSTEM',_binary '','OP_VIEW','Search OP patients and view visit history','OP','OP Patient Search & View'),(2,'2026-12-03 10:30:30.284881','SYSTEM','2026-12-03 10:30:30.284881','SYSTEM',_binary '','OP_REG','New/Old OP registration and patient search','OP','OP Registration & Search'),(3,'2026-12-03 10:30:30.294848','SYSTEM','2026-12-03 10:30:30.294848','SYSTEM',_binary '','OP_REPORTS','View and export OP registration reports','REPORTS','OP Registration Reports'),(4,'2026-12-03 10:30:30.304309','SYSTEM','2026-12-03 10:30:30.304309','SYSTEM',_binary '','IP_VIEW','View IP admissions and bed availability','IP','IP Admission & Bed View'),(5,'2026-12-03 10:30:30.314581','SYSTEM','2026-12-03 10:30:30.314581','SYSTEM',_binary '','IP_ADMIT','Admit inpatients, transfer beds, discharge, view beds','IP','IP Admission & Bed Management'),(6,'2026-12-03 10:30:30.323835','SYSTEM','2026-12-03 10:30:30.323835','SYSTEM',_binary '','IP_REPORTS','View and export IP admission/ward reports','REPORTS','IP Admission Reports'),(7,'2026-12-03 10:30:30.333482','SYSTEM','2026-12-03 10:30:30.333482','SYSTEM',_binary '','BULK_OPERATIONS','Run bulk registration and bulk free investigations','BULK','Bulk OP/IP & Free Investigations'),(8,'2026-12-03 10:30:30.342236','SYSTEM','2026-12-03 10:30:30.342236','SYSTEM',_binary '','BILLING_OP','Create OP bills and collect OP payments','BILLING','OP Billing & Receipts'),(9,'2026-12-03 10:30:30.352563','SYSTEM','2026-12-03 10:30:30.352563','SYSTEM',_binary '','BILLING_IP','Post IP charges, bed rent, advances, finalize discharge bills','BILLING','IP Charges, Advances & Final Bill'),(10,'2026-12-03 10:30:30.366089','SYSTEM','2026-12-03 10:30:30.366089','SYSTEM',_binary '','BILLING_CANCEL','Cancel OP bills and void IP charges','BILLING','Cancel Bills & IP Charges'),(11,'2026-12-03 10:30:30.377355','SYSTEM','2026-12-03 10:30:30.377355','SYSTEM',_binary '','BILLING_TARIFF','Manage hospital service catalogue and tariff rates','BILLING','Service & Tariff Master'),(12,'2026-12-03 10:30:30.388522','SYSTEM','2026-12-03 10:30:30.388522','SYSTEM',_binary '','BILLING_REPORTS','View and export OP/IP billing analytics reports','REPORTS','OP & IP Billing Reports'),(13,'2026-12-03 10:30:30.398518','SYSTEM','2026-12-03 10:30:30.398518','SYSTEM',_binary '','LAB_WORKBENCH','Collect specimens and enter lab investigation results','LAB','Lab Sample Collection & Result Entry'),(14,'2026-12-03 10:30:30.408134','SYSTEM','2026-12-03 10:30:30.408134','SYSTEM',_binary '','LAB_VERIFY','Pathologist authorization and release of lab reports','LAB','Verify & Release Lab Reports'),(15,'2026-12-03 10:30:30.418088','SYSTEM','2026-12-03 10:30:30.418088','SYSTEM',_binary '','LAB_MASTERS','Configure lab departments, samples, tests, parameters, templates','LAB','Central Lab Masters'),(16,'2026-12-03 10:30:30.428201','SYSTEM','2026-12-03 10:30:30.428201','SYSTEM',_binary '','LAB_REPORTS','View lab register, department/test analytics, print verified reports','REPORTS','OP & IP Laboratory Reports'),(17,'2026-12-03 10:30:30.439436','SYSTEM','2026-12-03 10:30:30.439436','SYSTEM',_binary '','ADMIN_MASTER','Manage OP specializations, IP wards/beds, address masters','ADMIN','Hospital Setup Masters'),(18,'2026-12-03 10:30:30.448495','SYSTEM','2026-12-03 10:30:30.448495','SYSTEM',_binary '','ADMIN_USERS','Create staff users, manage roles/permissions, view login audits','ADMIN','User & Role Security Management'),(19,'2026-12-03 12:09:08.110607','SYSTEM','2026-12-03 12:09:08.110607','SYSTEM',_binary '','BB_DONOR','Register blood donors, screen vitals, collect bags, split components','BLOOD_BANK','Blood Donor & Collection'),(20,'2026-12-03 12:09:08.200811','SYSTEM','2026-12-03 12:09:08.200811','SYSTEM',_binary '','BB_STOCK_LAB','Verify TTI screening, manage stock, perform compatibility cross-matching','BLOOD_BANK','Blood Stock, TTI & Cross-Match'),(21,'2026-12-03 12:09:08.217500','SYSTEM','2026-12-03 12:09:08.217500','SYSTEM',_binary '','BB_ISSUE','Create requisitions, release units with billing, log transfusion reactions','BLOOD_BANK','Blood Requests, Issue & Haemovigilance'),(22,'2026-12-03 12:09:08.230382','SYSTEM','2026-12-03 12:09:08.230382','SYSTEM',_binary '','BB_REPORTS','View and export blood stock, donor, TTI, issue, and discard reports','REPORTS','Blood Bank Reports'),(31,'2026-12-03 14:10:41.455749','SYSTEM','2026-12-03 14:10:41.455749','SYSTEM',_binary '','OT_SCHEDULE','Create, reschedule, cancel surgery bookings and manage OT room board','OT','OT Scheduling & Live Board'),(32,'2026-12-03 14:10:41.551023','SYSTEM','2026-12-03 14:10:41.551023','SYSTEM',_binary '','OT_CLINICAL','Perform PAC clearance, WHO checklists, surgical notes, PACU discharge, and OT billing','OT','Pre-Op PAC, WHO Checklist & Intra-Op/PACU'),(33,'2026-12-03 14:10:41.570961','SYSTEM','2026-12-03 14:10:41.570961','SYSTEM',_binary '','OT_MASTERS','Configure multi-speciality OT rooms and surgical procedure masters','OT','OT Suites & Procedure Catalog'),(34,'2026-12-03 14:10:41.620763','SYSTEM','2026-12-03 14:10:41.620763','SYSTEM',_binary '','OT_REPORTS','View OT register, room utilization, cancellations, and safety audits','REPORTS','Operation Theater Register & Utilization'),(35,'2026-12-05 18:59:16.205038','SYSTEM','2026-12-05 18:59:16.205038','SYSTEM',_binary '','REPORT_PATIENT_SOURCE','Filter Actual vs System patient source across all reports','REPORTS','Patient List Source'),(36,'2026-12-05 19:19:57.184497','SYSTEM','2026-12-05 19:19:57.184497','SYSTEM',_binary '','APPOINTMENT_MANAGE','Schedule, check in, reschedule, and cancel outpatient appointments','OPD','Appointment Management'),(37,'2026-12-05 19:19:57.238141','SYSTEM','2026-12-05 19:19:57.238141','SYSTEM',_binary '','QUEUE_MANAGE','View live OPD queue board and manage consultation tokens','OPD','Queue Management'),(38,'2026-12-05 19:19:57.250626','SYSTEM','2026-12-05 19:19:57.250626','SYSTEM',_binary '','CLINICAL_EMR','Record vitals, clinical notes, diagnoses, and review patient EMR','OPD','Consultation & EMR'),(39,'2026-12-05 19:19:57.264901','SYSTEM','2026-12-05 19:19:57.264901','SYSTEM',_binary '','EPRESCRIPTION','Write digital prescriptions and schedule follow-up visits','OPD','ePrescription & Follow-up'),(40,'2026-12-05 20:18:01.238876','SYSTEM','2026-12-05 20:18:01.238876','SYSTEM',_binary '','IP_DISCHARGE_SUMMARY','Create, clear, finalize, and print IP clinical discharge summaries','IP','IP Discharge Summary & Clearance'),(59,'2026-12-05 20:39:18.191840','SYSTEM','2026-12-05 20:39:18.191840','SYSTEM',_binary '','IP_ROUNDS','Record and view inpatient daily doctor round notes','IP','IP Daily Rounds & Progress Notes'),(60,'2026-12-05 20:39:18.246054','SYSTEM','2026-12-05 20:39:18.246054','SYSTEM',_binary '','IP_DIET_SERVICES','Manage inpatient diet orders, meal sheets, and clinical service requisitions','IP','IP Diet & Ward Services'),(61,'2026-12-05 20:39:18.294339','SYSTEM','2026-12-05 20:39:18.294339','SYSTEM',_binary '','NURSING_VIEW','View Nurse Dashboard, admitted ward census, vitals, MAR, and handovers','NURSING','Nursing Station View'),(62,'2026-12-05 20:39:18.309379','SYSTEM','2026-12-05 20:39:18.309379','SYSTEM',_binary '','NURSING_CARE','Manage care plans, nursing tasks, vitals/I&O charts, and shift handovers','NURSING','Nursing Care Plans, Tasks & Vitals'),(63,'2026-12-05 20:39:18.322834','SYSTEM','2026-12-05 20:39:18.322834','SYSTEM',_binary '','NURSING_MAR','Manage medication orders and record scheduled/PRN doses','NURSING','Medication Administration (MAR)'),(64,'2026-12-05 20:39:18.332310','SYSTEM','2026-12-05 20:39:18.332310','SYSTEM',_binary '','NURSING_REPORTS','View and export nursing handover and ward activity reports','NURSING','Nursing Shift Handover Reports');
/*!40000 ALTER TABLE `app_permission` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `app_role`
--

DROP TABLE IF EXISTS `app_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `app_role` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `code` varchar(40) NOT NULL,
  `description` varchar(300) DEFAULT NULL,
  `name` varchar(100) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_app_role_code` (`code`)
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `app_role`
--

LOCK TABLES `app_role` WRITE;
/*!40000 ALTER TABLE `app_role` DISABLE KEYS */;
INSERT INTO `app_role` VALUES (1,'2026-12-03 10:30:30.464777','SYSTEM','2026-12-05 19:19:58.048837','SYSTEM',_binary '','ADMIN','Full system access across all clinical, billing, lab, reporting, and security modules','Hospital Administrator'),(2,'2026-12-03 10:30:30.491282','SYSTEM','2026-12-03 10:30:30.491282','SYSTEM',_binary '','OP_DESK','OP registrations, patient search, OP billing counter, and OP reports','OP Front Desk Executive'),(3,'2026-12-03 10:30:30.501782','SYSTEM','2026-12-03 10:30:30.501782','SYSTEM',_binary '','IP_DESK','IP admissions, bed transfers, bed status, IP billing ledger, and IP reports','IP Admission Desk'),(4,'2026-12-03 10:30:30.512722','SYSTEM','2026-12-03 10:30:30.512722','SYSTEM',_binary '','BILLING_CLERK','OP & IP billing counters, service tariffs, and billing reports','Billing & Cashier Executive'),(5,'2026-12-03 10:30:30.521648','SYSTEM','2026-12-03 10:30:30.521648','SYSTEM',_binary '','LAB_TECH','Sample collection, test processing, result entry, and lab reports','Laboratory Technician'),(6,'2026-12-03 10:30:30.533893','SYSTEM','2026-12-03 10:30:30.533893','SYSTEM',_binary '','PATHOLOGIST','Full central lab access including result verification and master setup','Consultant Pathologist'),(7,'2026-12-03 10:30:30.544309','SYSTEM','2026-12-03 10:30:30.544309','SYSTEM',_binary '','DOCTOR','View clinical registrations, admissions, verified lab reports, and analytics','Consultant Doctor'),(8,'2026-12-03 12:09:08.376574','SYSTEM','2026-12-03 12:09:08.376574','SYSTEM',_binary '','BLOOD_BANK_OFFICER','Donor registration, component separation, TTI screening, cross-matching, issue, and blood bank reports','Blood Bank Officer & Technician'),(11,'2026-12-03 14:10:41.954428','SYSTEM','2026-12-03 14:10:41.954428','SYSTEM',_binary '','OT_COORDINATOR','Full Operation Theater scheduling, PAC/WHO safety, intra-op/PACU, masters, and OT reports','Operation Theater Coordinator'),(15,'2026-12-05 20:39:18.605730','SYSTEM','2026-12-05 20:39:18.605730','SYSTEM',_binary '','NURSE','Nursing Station dashboard, care plans & tasks, MAR, vitals monitoring, diet sheets, and shift handovers','Staff Nurse');
/*!40000 ALTER TABLE `app_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `app_role_permission`
--

DROP TABLE IF EXISTS `app_role_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `app_role_permission` (
  `role_id` bigint NOT NULL,
  `permission_id` bigint NOT NULL,
  PRIMARY KEY (`role_id`,`permission_id`),
  KEY `fk_role_perm_perm` (`permission_id`),
  CONSTRAINT `fk_role_perm_perm` FOREIGN KEY (`permission_id`) REFERENCES `app_permission` (`id`),
  CONSTRAINT `fk_role_perm_role` FOREIGN KEY (`role_id`) REFERENCES `app_role` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `app_role_permission`
--

LOCK TABLES `app_role_permission` WRITE;
/*!40000 ALTER TABLE `app_role_permission` DISABLE KEYS */;
INSERT INTO `app_role_permission` VALUES (1,1),(7,1),(8,1),(11,1),(15,1),(1,2),(2,2),(3,2),(4,2),(1,3),(2,3),(7,3),(1,4),(7,4),(8,4),(11,4),(15,4),(1,5),(3,5),(4,5),(1,6),(3,6),(7,6),(1,7),(1,8),(2,8),(4,8),(1,9),(3,9),(4,9),(1,10),(1,11),(4,11),(1,12),(4,12),(7,12),(1,13),(5,13),(6,13),(1,14),(6,14),(1,15),(6,15),(1,16),(5,16),(6,16),(7,16),(1,17),(1,18),(1,19),(8,19),(1,20),(8,20),(1,21),(8,21),(1,22),(8,22),(1,31),(11,31),(1,32),(11,32),(1,33),(11,33),(1,34),(11,34),(1,36),(1,37),(1,38),(1,39),(1,40),(1,59),(1,60),(15,60),(1,61),(15,61),(1,62),(15,62),(1,63),(15,63),(1,64),(15,64);
/*!40000 ALTER TABLE `app_role_permission` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `app_user`
--

DROP TABLE IF EXISTS `app_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `app_user` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `department` varchar(80) DEFAULT NULL,
  `designation` varchar(80) DEFAULT NULL,
  `email` varchar(120) DEFAULT NULL,
  `employee_code` varchar(32) DEFAULT NULL,
  `failed_attempts` int NOT NULL,
  `full_name` varchar(120) NOT NULL,
  `last_login_at` datetime(6) DEFAULT NULL,
  `locked` bit(1) NOT NULL,
  `mobile_number` varchar(20) DEFAULT NULL,
  `must_change_password` bit(1) NOT NULL,
  `password_hash` varchar(120) NOT NULL,
  `username` varchar(60) NOT NULL,
  `role_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_app_user_username` (`username`),
  UNIQUE KEY `uk_app_user_emp_code` (`employee_code`),
  UNIQUE KEY `uk_app_user_email` (`email`),
  KEY `idx_app_user_username` (`username`),
  KEY `idx_app_user_role` (`role_id`),
  KEY `idx_app_user_active` (`active`),
  CONSTRAINT `fk_app_user_role` FOREIGN KEY (`role_id`) REFERENCES `app_role` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `app_user`
--

LOCK TABLES `app_user` WRITE;
/*!40000 ALTER TABLE `app_user` DISABLE KEYS */;
INSERT INTO `app_user` VALUES (1,'2026-12-03 10:30:30.693671','SYSTEM','2026-12-05 22:13:02.825717','SYSTEM',_binary '','Administration','Chief Administrator',NULL,'EMP-001',0,'Hospital Administrator','2026-12-05 22:13:02.669682',_binary '\0',NULL,_binary '\0','$2a$10$5pxqAxtYT/EzoM2jpFWVge6MBVR7Es.1HRKZsT5OZM5GKVHTbKpda','admin',1),(2,'2026-12-03 10:30:30.830330','SYSTEM','2026-12-03 10:30:30.830330','SYSTEM',_binary '','Outpatient','Front Desk Executive',NULL,'EMP-002',0,'Kavya OP Desk',NULL,_binary '\0',NULL,_binary '\0','$2a$10$gQjUspObpuQKPmJQKdgFjeSbfosFEdmn4aW5rhfz87CVkJ3Zl.RVK','opdesk',2),(3,'2026-12-03 10:30:30.966983','SYSTEM','2026-12-03 10:30:30.966983','SYSTEM',_binary '','Inpatient','IP Admission Officer',NULL,'EMP-003',0,'Suresh IP Coordinator',NULL,_binary '\0',NULL,_binary '\0','$2a$10$aHw4Cv6clIBwZl/d0ntvP.0Oir3RZMNS7ZafjksHcdUI7CL9HHhCq','ipdesk',3),(4,'2026-12-03 10:30:31.106588','SYSTEM','2026-12-03 10:30:31.106588','SYSTEM',_binary '','Billing','Billing Executive',NULL,'EMP-004',0,'Ramesh Billing',NULL,_binary '\0',NULL,_binary '\0','$2a$10$lJHCImhpD89fHNfXY3Z4Iu5hGfeCnXWuSyNxxbNZs1BYv5y1sCKH.','billing',4),(5,'2026-12-03 10:30:31.242396','SYSTEM','2026-12-03 10:30:31.242396','SYSTEM',_binary '','Central Laboratory','Senior Lab Technician',NULL,'EMP-005',0,'Anitha Lab Tech',NULL,_binary '\0',NULL,_binary '\0','$2a$10$GM9bsMLlmzpbCrkb7fgDweoVOCzmFPKsJVeaFsCShhcABzkLQ5hjC','labtech',5),(6,'2026-12-03 10:30:31.383381','SYSTEM','2026-12-03 10:30:31.383381','SYSTEM',_binary '','Central Laboratory','Consultant Pathologist',NULL,'EMP-006',0,'Dr. Meera Pathologist',NULL,_binary '\0',NULL,_binary '\0','$2a$10$z.lDD7Mq39zGaGs/sNxQgOgER892Me6dSUQHrwuRFMRsmsTrfgDca','pathologist',6),(7,'2026-12-03 10:30:31.518725','SYSTEM','2026-12-03 10:30:31.518725','SYSTEM',_binary '','General Medicine','Consultant Physician',NULL,'EMP-007',0,'Dr. Arjun Consultant',NULL,_binary '\0',NULL,_binary '\0','$2a$10$abgghsRhIpHXvkkvVLOmEefCiUoyoj1.WSKu3xYOHBITmY2uuQ9ji','doctor',7),(8,'2026-12-03 12:09:08.638729','SYSTEM','2026-12-03 12:09:08.638729','SYSTEM',_binary '','Blood Bank','Blood Bank Medical Officer',NULL,'EMP-008',0,'Karthik Blood Bank',NULL,_binary '\0',NULL,_binary '\0','$2a$10$o18ltinDZbGPpDFtrkff1.Sad9jLnKkfsXCVndAe7OdxvdTwMqeKS','bloodbank',8),(11,'2026-12-03 14:10:42.360660','SYSTEM','2026-12-03 14:13:45.739768','SYSTEM',_binary '','Operation Theater','OT Coordinator',NULL,'EMP-010',0,'Dr. Vikram OT Lead','2026-12-03 14:13:45.734200',_binary '\0',NULL,_binary '\0','$2a$10$tgridgraulXHKv2OILwydOWfdykQu4yxSjNlb/1SayT1ESWzbPgxa','otstaff',11),(15,'2026-12-05 20:39:18.952086','SYSTEM','2026-12-05 20:39:18.952086','SYSTEM',_binary '','Nursing Station','Senior Nursing Officer',NULL,'EMP-009',0,'Priya Staff Nurse',NULL,_binary '\0',NULL,_binary '\0','$2a$10$wssupNHt0GmQo7UC/V3wleoOhGQxcucVL7k7DJ0ldC7KnhiPti9CO','nurse',15);
/*!40000 ALTER TABLE `app_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bb_blood_unit`
--

DROP TABLE IF EXISTS `bb_blood_unit`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bb_blood_unit` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `blood_group` varchar(8) NOT NULL,
  `collection_date` date NOT NULL,
  `component_type` varchar(32) NOT NULL,
  `discard_approved_by` varchar(100) DEFAULT NULL,
  `discard_date` date DEFAULT NULL,
  `discard_reason` varchar(120) DEFAULT NULL,
  `disposal_method` varchar(80) DEFAULT NULL,
  `expiry_date` date NOT NULL,
  `hbs_ag_status` varchar(24) DEFAULT NULL,
  `hcv_status` varchar(24) DEFAULT NULL,
  `hiv_status` varchar(24) DEFAULT NULL,
  `malaria_status` varchar(24) DEFAULT NULL,
  `nat_status` varchar(24) DEFAULT NULL,
  `screening_result` varchar(24) NOT NULL,
  `status` varchar(24) NOT NULL,
  `storage_tempc` varchar(24) DEFAULT NULL,
  `storage_unit` varchar(64) DEFAULT NULL,
  `tested_at` datetime(6) DEFAULT NULL,
  `tested_by` varchar(100) DEFAULT NULL,
  `unit_number` varchar(48) NOT NULL,
  `vdrl_status` varchar(24) DEFAULT NULL,
  `volume_ml` int DEFAULT NULL,
  `donation_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKow8ie8yp8eacmv5r91gsxo710` (`unit_number`),
  KEY `idx_bb_unit_num` (`unit_number`),
  KEY `idx_bb_unit_stock` (`blood_group`,`component_type`,`status`),
  KEY `FK3q976051wu89eoiwo0uj3uaji` (`donation_id`),
  CONSTRAINT `FK3q976051wu89eoiwo0uj3uaji` FOREIGN KEY (`donation_id`) REFERENCES `bb_donation` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bb_blood_unit`
--

LOCK TABLES `bb_blood_unit` WRITE;
/*!40000 ALTER TABLE `bb_blood_unit` DISABLE KEYS */;
INSERT INTO `bb_blood_unit` VALUES (1,'2026-12-03 12:32:41.135734','admin','2026-12-03 13:32:32.262619','admin','O+','2026-12-03','PRBC',NULL,NULL,NULL,NULL,'2027-01-14','NON_REACTIVE','NON_REACTIVE','NON_REACTIVE','NON_REACTIVE','NOT_DONE','NON_REACTIVE','CROSS_MATCHED','2–6°C','Blood Refrigerator #1','2026-12-03 12:34:22.266631','Hospital Administrator','BAG-2026-02-PRBC','NON_REACTIVE',227,1),(2,'2026-12-03 12:32:41.140103','admin','2026-12-03 12:34:19.199250','admin','O+','2026-12-03','FFP',NULL,NULL,NULL,NULL,'2027-12-03','NON_REACTIVE','NON_REACTIVE','NON_REACTIVE','NON_REACTIVE','NOT_DONE','NON_REACTIVE','AVAILABLE','-30°C','Deep Freezer -30C','2026-12-03 12:34:19.198455','Hospital Administrator','BAG-2026-02-FFP','NON_REACTIVE',175,1),(3,'2026-12-03 12:32:41.144021','admin','2026-12-03 12:34:27.272421','admin','O+','2026-12-03','PLATELET_RDP',NULL,NULL,NULL,NULL,'2026-12-08','NON_REACTIVE','NON_REACTIVE','NON_REACTIVE','NON_REACTIVE','NOT_DONE','NON_REACTIVE','AVAILABLE','20–24°C','Platelet Agitator','2026-12-03 12:34:27.271879','Hospital Administrator','BAG-2026-02-RDP','NON_REACTIVE',60,1),(4,'2026-12-03 12:32:41.148222','admin','2026-12-03 12:34:25.245055','admin','O+','2026-12-03','WHOLE_BLOOD',NULL,NULL,NULL,NULL,'2027-01-07','NON_REACTIVE','NON_REACTIVE','NON_REACTIVE','NON_REACTIVE','NOT_DONE','NON_REACTIVE','AVAILABLE','2–6°C','Blood Refrigerator #1','2026-12-03 12:34:25.244456','Hospital Administrator','BAG-2026-02-WB','NON_REACTIVE',350,1);
/*!40000 ALTER TABLE `bb_blood_unit` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bb_cross_match`
--

DROP TABLE IF EXISTS `bb_cross_match`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bb_cross_match` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `antibody_screen` varchar(48) DEFAULT NULL,
  `compatibility_result` varchar(24) NOT NULL,
  `cross_match_no` varchar(32) NOT NULL,
  `cross_matched_at` datetime(6) NOT NULL,
  `cross_matched_by` varchar(100) DEFAULT NULL,
  `direct_coombs` varchar(24) DEFAULT NULL,
  `indirect_coombs` varchar(24) DEFAULT NULL,
  `remarks` varchar(250) DEFAULT NULL,
  `valid_until` datetime(6) DEFAULT NULL,
  `verified_by` varchar(100) DEFAULT NULL,
  `blood_unit_id` bigint NOT NULL,
  `request_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKkxwq6e4d6j2m5jjux1opv2c31` (`cross_match_no`),
  KEY `idx_bb_xm_no` (`cross_match_no`),
  KEY `FKd6t1o4dmqt48kjy4ymleru2l4` (`blood_unit_id`),
  KEY `FKh4ivhcecy6icrfhnqortlwgit` (`request_id`),
  CONSTRAINT `FKd6t1o4dmqt48kjy4ymleru2l4` FOREIGN KEY (`blood_unit_id`) REFERENCES `bb_blood_unit` (`id`),
  CONSTRAINT `FKh4ivhcecy6icrfhnqortlwgit` FOREIGN KEY (`request_id`) REFERENCES `bb_request` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bb_cross_match`
--

LOCK TABLES `bb_cross_match` WRITE;
/*!40000 ALTER TABLE `bb_cross_match` DISABLE KEYS */;
INSERT INTO `bb_cross_match` VALUES (1,'2026-12-03 13:32:32.257123','admin','2026-12-03 13:32:32.257123','admin','NEGATIVE','COMPATIBLE','BBX-20261203-0001','2026-12-03 13:32:32.256122','Hospital Administrator','NEGATIVE','NEGATIVE',NULL,'2026-12-06 13:32:32.256122','Hospital Administrator',1,1);
/*!40000 ALTER TABLE `bb_cross_match` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bb_donation`
--

DROP TABLE IF EXISTS `bb_donation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bb_donation` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `bag_number` varchar(40) NOT NULL,
  `bag_type` varchar(24) NOT NULL,
  `blood_pressure` varchar(24) DEFAULT NULL,
  `collection_center` varchar(120) DEFAULT NULL,
  `collection_date` date NOT NULL,
  `collection_volume_ml` int DEFAULT NULL,
  `consent_signed` bit(1) NOT NULL,
  `donation_no` varchar(32) NOT NULL,
  `donor_reaction` varchar(80) DEFAULT NULL,
  `donor_type` varchar(24) NOT NULL,
  `hemoglobin_gdl` decimal(5,2) DEFAULT NULL,
  `linked_encounter_no` varchar(32) DEFAULT NULL,
  `linked_pmrn` varchar(32) DEFAULT NULL,
  `phlebotomist_name` varchar(100) DEFAULT NULL,
  `pulse_bpm` int DEFAULT NULL,
  `remarks` varchar(300) DEFAULT NULL,
  `separated` bit(1) NOT NULL,
  `temperaturef` decimal(5,2) DEFAULT NULL,
  `weight_kg` decimal(6,2) DEFAULT NULL,
  `donor_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK31gkgwlhuaqhbmcg84on2hmeo` (`bag_number`),
  UNIQUE KEY `UKqtet3gcmhdh447fp6qlqfes3` (`donation_no`),
  KEY `idx_bb_donation_bag` (`bag_number`),
  KEY `FK3lg1orx1oip9n2o34vge3n1tw` (`donor_id`),
  CONSTRAINT `FK3lg1orx1oip9n2o34vge3n1tw` FOREIGN KEY (`donor_id`) REFERENCES `bb_donor` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bb_donation`
--

LOCK TABLES `bb_donation` WRITE;
/*!40000 ALTER TABLE `bb_donation` DISABLE KEYS */;
INSERT INTO `bb_donation` VALUES (1,'2026-12-03 12:32:41.116030','admin','2026-12-03 12:32:41.153315','admin','BAG-2026-02','TRIPLE','120/80','Main Hospital Blood Bank','2026-12-03',350,_binary '','BBC-20261203-0001','NONE','VOLUNTARY',13.80,NULL,NULL,'Hospital Administrator',76,NULL,_binary '',98.40,62.00,1);
/*!40000 ALTER TABLE `bb_donation` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bb_donor`
--

DROP TABLE IF EXISTS `bb_donor`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bb_donor` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `address` varchar(300) DEFAULT NULL,
  `age` int NOT NULL,
  `blood_group` varchar(8) NOT NULL,
  `deferral_reason` varchar(250) DEFAULT NULL,
  `district` varchar(120) DEFAULT NULL,
  `donor_code` varchar(32) NOT NULL,
  `donor_type` varchar(24) NOT NULL,
  `eligibility_status` varchar(24) NOT NULL,
  `email` varchar(120) DEFAULT NULL,
  `full_name` varchar(120) NOT NULL,
  `gender` varchar(16) NOT NULL,
  `id_proof_no` varchar(64) DEFAULT NULL,
  `id_proof_type` varchar(32) DEFAULT NULL,
  `last_donation_date` date DEFAULT NULL,
  `linked_pmrn` varchar(32) DEFAULT NULL,
  `mobile_number` varchar(24) DEFAULT NULL,
  `pin` varchar(16) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK39gw6mumnv5v7ylxbya39lqfl` (`donor_code`),
  KEY `idx_bb_donor_code` (`donor_code`),
  KEY `idx_bb_donor_bg` (`blood_group`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bb_donor`
--

LOCK TABLES `bb_donor` WRITE;
/*!40000 ALTER TABLE `bb_donor` DISABLE KEYS */;
INSERT INTO `bb_donor` VALUES (1,'2026-12-03 12:32:17.820609','admin','2026-12-03 12:32:41.153315','admin',_binary '','siddipet',29,'O+',NULL,'Siddipet','BBD-20261203-0001','VOLUNTARY','ELIGIBLE',NULL,'Mr lucky k','Male',NULL,'Aadhaar','2026-12-03',NULL,NULL,NULL);
/*!40000 ALTER TABLE `bb_donor` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bb_issue`
--

DROP TABLE IF EXISTS `bb_issue`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bb_issue` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `action_taken` varchar(250) DEFAULT NULL,
  `billing_ref` varchar(64) DEFAULT NULL,
  `issue_no` varchar(32) NOT NULL,
  `issued_at` datetime(6) NOT NULL,
  `issued_by` varchar(100) DEFAULT NULL,
  `issued_to_ward_or_ot` varchar(100) DEFAULT NULL,
  `processing_fee` decimal(12,2) DEFAULT NULL,
  `reaction_occurred` bit(1) NOT NULL,
  `reaction_type` varchar(48) DEFAULT NULL,
  `received_by_staff` varchar(100) DEFAULT NULL,
  `reported_by` varchar(100) DEFAULT NULL,
  `return_reason` varchar(200) DEFAULT NULL,
  `returned_at` datetime(6) DEFAULT NULL,
  `severity` varchar(32) DEFAULT NULL,
  `status` varchar(24) NOT NULL,
  `transfusion_end_at` datetime(6) DEFAULT NULL,
  `transfusion_start_at` datetime(6) DEFAULT NULL,
  `vitals15min` varchar(120) DEFAULT NULL,
  `vitals_post` varchar(120) DEFAULT NULL,
  `vitals_pre` varchar(120) DEFAULT NULL,
  `blood_unit_id` bigint NOT NULL,
  `cross_match_id` bigint NOT NULL,
  `request_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK64j1jd815ryeb7jmm8vev014x` (`issue_no`),
  KEY `idx_bb_issue_no` (`issue_no`),
  KEY `FKs97tj2l3kymceidthcyefe8f` (`blood_unit_id`),
  KEY `FKqnofgbuube2gd9m60kh98m2af` (`cross_match_id`),
  KEY `FKij38ufykem6r143aj9uyidj95` (`request_id`),
  CONSTRAINT `FKij38ufykem6r143aj9uyidj95` FOREIGN KEY (`request_id`) REFERENCES `bb_request` (`id`),
  CONSTRAINT `FKqnofgbuube2gd9m60kh98m2af` FOREIGN KEY (`cross_match_id`) REFERENCES `bb_cross_match` (`id`),
  CONSTRAINT `FKs97tj2l3kymceidthcyefe8f` FOREIGN KEY (`blood_unit_id`) REFERENCES `bb_blood_unit` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bb_issue`
--

LOCK TABLES `bb_issue` WRITE;
/*!40000 ALTER TABLE `bb_issue` DISABLE KEYS */;
/*!40000 ALTER TABLE `bb_issue` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bb_request`
--

DROP TABLE IF EXISTS `bb_request`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bb_request` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `age_gender` varchar(48) DEFAULT NULL,
  `clinical_indication` varchar(120) DEFAULT NULL,
  `clinical_notes` varchar(300) DEFAULT NULL,
  `component_type` varchar(32) NOT NULL,
  `department` varchar(80) DEFAULT NULL,
  `encounter_type` varchar(16) NOT NULL,
  `ipid` varchar(32) DEFAULT NULL,
  `opid` varchar(32) DEFAULT NULL,
  `patient_blood_group` varchar(8) NOT NULL,
  `patient_name` varchar(140) NOT NULL,
  `pmrn` varchar(32) DEFAULT NULL,
  `request_no` varchar(32) NOT NULL,
  `requesting_doctor` varchar(120) DEFAULT NULL,
  `sample_received_at` datetime(6) DEFAULT NULL,
  `status` varchar(24) NOT NULL,
  `units_issued` int NOT NULL,
  `units_requested` int NOT NULL,
  `urgency` varchar(24) NOT NULL,
  `ward_bed` varchar(80) DEFAULT NULL,
  `ip_admission_id` bigint DEFAULT NULL,
  `patient_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKfxr8ldtiipovjh9ky61vsomdi` (`request_no`),
  KEY `idx_bb_req_no` (`request_no`),
  KEY `idx_bb_req_status` (`status`),
  KEY `FKauyxbl9cjmaf11f1e2xks9jg1` (`ip_admission_id`),
  KEY `FKimoxeo21dv78g85s39dx4o9kt` (`patient_id`),
  CONSTRAINT `FKauyxbl9cjmaf11f1e2xks9jg1` FOREIGN KEY (`ip_admission_id`) REFERENCES `ip_admissions` (`id`),
  CONSTRAINT `FKimoxeo21dv78g85s39dx4o9kt` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bb_request`
--

LOCK TABLES `bb_request` WRITE;
/*!40000 ALTER TABLE `bb_request` DISABLE KEYS */;
INSERT INTO `bb_request` VALUES (1,'2026-12-03 13:32:16.902708','admin','2026-12-03 13:32:32.262073','admin','29 / Male',NULL,NULL,'PRBC','General Medicine','OP',NULL,'OP-202612030013','O+','Mr lucky k','PMRN-202612030013','BBR-20261203-0001','General Medicine','2026-12-03 13:32:16.902153','CROSS_MATCHED',0,1,'ROUTINE','Outpatient',NULL,13);
/*!40000 ALTER TABLE `bb_request` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bulk_patient_pool`
--

DROP TABLE IF EXISTS `bulk_patient_pool`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bulk_patient_pool` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `address` varchar(1000) NOT NULL,
  `age` int NOT NULL,
  `area` varchar(255) DEFAULT NULL,
  `city` varchar(255) DEFAULT NULL,
  `country` varchar(255) DEFAULT NULL,
  `date_of_birth` date DEFAULT NULL,
  `father_name` varchar(255) DEFAULT NULL,
  `first_name` varchar(255) NOT NULL,
  `gender` varchar(255) NOT NULL,
  `last_name` varchar(255) NOT NULL,
  `middle_name` varchar(255) DEFAULT NULL,
  `mobile_number` varchar(255) DEFAULT NULL,
  `mother_name` varchar(255) DEFAULT NULL,
  `religion` varchar(255) DEFAULT NULL,
  `remarks` varchar(2000) DEFAULT NULL,
  `state` varchar(255) DEFAULT NULL,
  `title` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=101 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bulk_patient_pool`
--

LOCK TABLES `bulk_patient_pool` WRITE;
/*!40000 ALTER TABLE `bulk_patient_pool` DISABLE KEYS */;
INSERT INTO `bulk_patient_pool` VALUES (1,'H.No 10-97, Station Road, Gachibowli',46,'Gachibowli','Nizamabad','India','1980-05-27','Surya Babu','Aditya','Male','Babu',NULL,'9848000079','Sridevi Babu','Muslim','Pool record #1','Telangana','Mr'),(2,'H.No 11-63, Main Road, Begumpet',76,'Begumpet','Karimnagar','India','1950-08-05','Raghava Rao','Lakshmi','Female','Rao','Sri','9848000144','Annapurna Rao','Other','Pool record #2','Telangana','Mrs'),(3,'H.No 12-29, MG Road, Banjara Hills',10,'Banjara Hills','Karimnagar','India','2016-09-27','Satyanarayana Varma','Arjun','Male','Varma','Prasad','9848000281','Usha Varma','Muslim','Pool record #3','Telangana','Master'),(4,'H.No 13-5, Main Road, Kukatpally',57,'Kukatpally','Khammam','India','1969-06-22','Satyanarayana Singh','Pooja','Female','Singh','Kumar','9848000472','Vijaya Singh','Hindu','Pool record #4','Telangana','Mrs'),(5,'H.No 14-79, Main Road, Gachibowli',75,'Gachibowli','Hyderabad','India','1951-03-16','Narasimha Reddy','Deepak','Male','Reddy','Sri','9848000635','Padma Reddy','Muslim','Pool record #5','Telangana','Mr'),(6,'H.No 15-98, Station Road, Miyapur',56,'Miyapur','Hyderabad','India','1970-09-06','Rama Krishna Menon','Aishwarya','Female','Menon','Prasad','9848000714','Shanti Menon','Hindu','Pool record #6','Telangana','Mrs'),(7,'H.No 16-19, Green Park Avenue, Begumpet',43,'Begumpet','Karimnagar','India','1983-11-10','Surya Iyer','Vikram','Male','Iyer','Sri','9848000834','Padma Iyer','Other','Pool record #7','Telangana','Mr'),(8,'H.No 17-5, MG Road, Secunderabad',25,'Secunderabad','Hyderabad','India','2001-02-14','Prakash Singh','Pavani','Female','Singh','Devi','9848001046','Shanti Singh','Muslim','Pool record #8','Telangana','Ms'),(9,'H.No 18-36, Temple Street, Jubilee Hills',61,'Jubilee Hills','Warangal','India','1965-02-22','Surya Verma','Kalyan','Male','Verma','Reddy','9848001099','Madhavi Verma','Christian','Pool record #9','Telangana','Mr'),(10,'H.No 19-13, Temple Street, Kukatpally',63,'Kukatpally','Karimnagar','India','1963-10-31','Bhaskar Babu','Pavani','Female','Babu',NULL,'9848001301','Saroja Babu','Muslim','Pool record #10','Telangana','Mrs'),(11,'H.No 20-6, MG Road, Begumpet',46,'Begumpet','Hyderabad','India','1980-01-20','Raghava Bhat','Srinivas','Male','Bhat','Prasad','9848001413','Sridevi Bhat','Christian','Pool record #11','Telangana','Mr'),(12,'H.No 21-96, Gandhi Chowk, Begumpet',47,'Begumpet','Nizamabad','India','1979-04-30','Prakash Naidu','Swathi','Female','Naidu','Prasad','9848001531','Radha Naidu','Hindu','Pool record #12','Telangana','Mrs'),(13,'H.No 22-46, Temple Street, Jubilee Hills',14,'Jubilee Hills','Khammam','India','2011-12-10','Bhaskar Babu','Rajesh','Male','Babu','Chandra','9848001648','Radha Babu','Hindu','Pool record #13','Telangana','Mr'),(14,'H.No 23-91, Nehru Nagar, Dilsukhnagar',19,'Dilsukhnagar','Nizamabad','India','2007-05-06','Venkatesh Varma','Shreya','Female','Varma','Sri','9848001843','Vijaya Varma','Muslim','Pool record #14','Telangana','Ms'),(15,'H.No 24-20, Gandhi Chowk, Begumpet',74,'Begumpet','Warangal','India','1952-02-28','Prakash Naidu','Deepak','Male','Naidu','Rao','9848001919','Kalyani Naidu','Other','Pool record #15','Telangana','Mr'),(16,'H.No 25-66, Housing Board Colony, Banjara Hills',20,'Banjara Hills','Karimnagar','India','2006-10-09','Bhaskar Rao','Shreya','Female','Rao','Rao','9848002124','Madhavi Rao','Other','Pool record #16','Telangana','Ms'),(17,'H.No 26-85, MG Road, Dilsukhnagar',26,'Dilsukhnagar','Warangal','India','2000-01-06','Prakash Patel','Sai','Male','Patel','Chandra','9848002199','Kalyani Patel','Other','Pool record #17','Telangana','Mr'),(18,'H.No 27-96, MG Road, Gachibowli',27,'Gachibowli','Khammam','India','1999-03-29','Raghava Iyer','Divya','Female','Iyer','Kumar','9848002345','Radha Iyer','Hindu','Pool record #18','Telangana','Mrs'),(19,'H.No 28-52, Banjara Lane, Jubilee Hills',22,'Jubilee Hills','Karimnagar','India','2004-11-11','Satyanarayana Goud','Arjun','Male','Goud','Rao','9848002470','Vijaya Goud','Muslim','Pool record #19','Telangana','Mr'),(20,'H.No 29-5, Temple Street, Dilsukhnagar',76,'Dilsukhnagar','Warangal','India','1950-04-10','Raghava Kulkarni','Keerthi','Female','Kulkarni','Babu','9848002609','Saroja Kulkarni','Other','Pool record #20','Telangana','Mrs'),(21,'H.No 30-95, Temple Street, Secunderabad',45,'Secunderabad','Warangal','India','1981-02-19','Prakash Nair','Harsha','Male','Nair',NULL,'9848002762','Shanti Nair','Muslim','Pool record #21','Telangana','Mr'),(22,'H.No 31-92, Station Road, Dilsukhnagar',21,'Dilsukhnagar','Karimnagar','India','2005-10-21','Bhaskar Goud','Sneha','Female','Goud','Mohan','9848002882','Annapurna Goud','Other','Pool record #22','Telangana','Ms'),(23,'H.No 32-73, Lake View Colony, Madhapur',77,'Madhapur','Warangal','India','1949-05-08','Surya Verma','Arjun','Male','Verma','Reddy','9848003036','Padma Verma','Other','Pool record #23','Telangana','Mr'),(24,'H.No 33-60, Gandhi Chowk, Gachibowli',60,'Gachibowli','Nizamabad','India','1966-01-30','Bhaskar Murthy','Divya','Female','Murthy','Prasad','9848003183','Madhavi Murthy','Hindu','Pool record #24','Telangana','Mrs'),(25,'H.No 34-19, Banjara Lane, Kukatpally',16,'Kukatpally','Karimnagar','India','2010-09-22','Prakash Reddy','Vivaan','Male','Reddy','Mohan','9848003364','Annapurna Reddy','Christian','Pool record #25','Telangana','Mr'),(26,'H.No 35-67, Main Road, Madhapur',9,'Madhapur','Hyderabad','India','2017-07-13','Raghava Verma','Aishwarya','Female','Verma','Rao','9848003457','Kalyani Verma','Christian','Pool record #26','Telangana','Baby'),(27,'H.No 36-52, Housing Board Colony, Ameerpet',77,'Ameerpet','Karimnagar','India','1949-07-04','Subba Rao Singh','Teja','Male','Singh','Devi','9848003601','Kalyani Singh','Christian','Pool record #27','Telangana','Mr'),(28,'H.No 37-42, Temple Street, Miyapur',57,'Miyapur','Hyderabad','India','1969-06-29','Mohan Naidu','Nandini','Female','Naidu','Babu','9848003783','Padma Naidu','Christian','Pool record #28','Telangana','Mrs'),(29,'H.No 38-1, Nehru Nagar, Begumpet',79,'Begumpet','Nizamabad','India','1947-05-10','Rama Krishna Rao','Vivaan','Male','Rao','Kumar','9848003854','Vijaya Rao','Hindu','Pool record #29','Telangana','Mr'),(30,'H.No 39-48, Temple Street, Madhapur',49,'Madhapur','Khammam','India','1977-09-24','Subba Rao Patel','Priya','Female','Patel','Mohan','9848004026','Shanti Patel','Hindu','Pool record #30','Telangana','Mrs'),(31,'H.No 40-63, Temple Street, Secunderabad',11,'Secunderabad','Karimnagar','India','2015-07-22','Bhaskar Babu','Siddharth','Male','Babu','Kumar','9848004173','Shanti Babu','Other','Pool record #31','Telangana','Master'),(32,'H.No 41-34, Lake View Colony, Secunderabad',43,'Secunderabad','Hyderabad','India','1983-04-09','Satyanarayana Goud','Meghana','Female','Goud','Reddy','9848004317','Vijaya Goud','Other','Pool record #32','Telangana','Mrs'),(33,'H.No 42-92, Banjara Lane, Madhapur',49,'Madhapur','Hyderabad','India','1977-10-19','Narasimha Iyer','Srinivas','Male','Iyer','Devi','9848004406','Saroja Iyer','Other','Pool record #33','Telangana','Mr'),(34,'H.No 43-74, Green Park Avenue, Begumpet',72,'Begumpet','Hyderabad','India','1954-06-07','Rama Krishna Babu','Lakshmi','Female','Babu','Reddy','9848004549','Saroja Babu','Other','Pool record #34','Telangana','Mrs'),(35,'H.No 44-53, Housing Board Colony, Gachibowli',18,'Gachibowli','Karimnagar','India','2008-01-19','Bhaskar Reddy','Kalyan','Male','Reddy','Babu','9848004691','Padma Reddy','Hindu','Pool record #35','Telangana','Mr'),(36,'H.No 45-88, Lake View Colony, Madhapur',47,'Madhapur','Nizamabad','India','1979-02-26','Narasimha Kulkarni','Divya','Female','Kulkarni','Rao','9848004824','Vijaya Kulkarni','Other','Pool record #36','Telangana','Mrs'),(37,'H.No 46-63, Gandhi Chowk, Kukatpally',57,'Kukatpally','Khammam','India','1969-07-13','Narasimha Sharma','Srinivas','Male','Sharma','Mohan','9848004964','Vijaya Sharma','Other','Pool record #37','Telangana','Mr'),(38,'H.No 47-64, Nehru Nagar, Gachibowli',14,'Gachibowli','Khammam','India','2012-07-29','Rama Krishna Naidu','Pavani','Female','Naidu','Prasad','9848005120','Annapurna Naidu','Christian','Pool record #38','Telangana','Ms'),(39,'H.No 48-46, Main Road, Ameerpet',9,'Ameerpet','Warangal','India','2017-08-29','Surya Das','Aarav','Male','Das','Prasad','9848005209','Usha Das','Christian','Pool record #39','Telangana','Master'),(40,'H.No 49-82, Main Road, Banjara Hills',79,'Banjara Hills','Khammam','India','1947-02-26','Satyanarayana Choudhary','Swathi','Female','Choudhary','Prasad','9848005424','Kalyani Choudhary','Christian','Pool record #40','Telangana','Mrs'),(41,'H.No 50-34, Main Road, Begumpet',36,'Begumpet','Nizamabad','India','1990-01-08','Venkatesh Das','Siddharth','Male','Das','Devi','9848005481','Annapurna Das','Other','Pool record #41','Telangana','Mr'),(42,'H.No 51-32, Gandhi Chowk, Banjara Hills',30,'Banjara Hills','Karimnagar','India','1996-02-19','Satyanarayana Iyer','Meghana','Female','Iyer','Kumar','9848005646','Usha Iyer','Hindu','Pool record #42','Telangana','Mrs'),(43,'H.No 52-50, Banjara Lane, Secunderabad',11,'Secunderabad','Hyderabad','India','2015-10-03','Prakash Rao','Teja','Male','Rao','Chandra','9848005787','Sridevi Rao','Muslim','Pool record #43','Telangana','Master'),(44,'H.No 53-24, Station Road, Secunderabad',48,'Secunderabad','Karimnagar','India','1978-03-08','Rama Krishna Choudhary','Lakshmi','Female','Choudhary','Devi','9848005945','Radha Choudhary','Muslim','Pool record #44','Telangana','Mrs'),(45,'H.No 54-37, Nehru Nagar, Miyapur',32,'Miyapur','Karimnagar','India','1994-01-05','Narasimha Kulkarni','Varun','Male','Kulkarni','Prasad','9848006101','Kalyani Kulkarni','Muslim','Pool record #45','Telangana','Mr'),(46,'H.No 55-29, Temple Street, Madhapur',40,'Madhapur','Warangal','India','1986-11-08','Bhaskar Reddy','Priya','Female','Reddy','Sri','9848006234','Saroja Reddy','Other','Pool record #46','Telangana','Mrs'),(47,'H.No 56-7, MG Road, Banjara Hills',75,'Banjara Hills','Hyderabad','India','1951-08-27','Mohan Sharma','Aarav','Male','Sharma','Chandra','9848006391','Vijaya Sharma','Christian','Pool record #47','Telangana','Mr'),(48,'H.No 57-55, Green Park Avenue, Dilsukhnagar',13,'Dilsukhnagar','Hyderabad','India','2013-06-08','Subba Rao Sharma','Pavani','Female','Sharma','Chandra','9848006447','Radha Sharma','Muslim','Pool record #48','Telangana','Ms'),(49,'H.No 58-24, Nehru Nagar, Ameerpet',12,'Ameerpet','Karimnagar','India','2014-09-26','Bhaskar Kulkarni','Rohan','Male','Kulkarni',NULL,'9848006585','Shanti Kulkarni','Other','Pool record #49','Telangana','Mr'),(50,'H.No 59-3, MG Road, Secunderabad',26,'Secunderabad','Khammam','India','2000-11-07','Satyanarayana Das','Meghana','Female','Das','Mohan','9848006739','Padma Das','Hindu','Pool record #50','Telangana','Ms'),(51,'H.No 60-60, Housing Board Colony, Ameerpet',49,'Ameerpet','Hyderabad','India','1976-12-16','Venkatesh Varma','Aditya','Male','Varma','Rao','9848006905','Padma Varma','Hindu','Pool record #51','Telangana','Mr'),(52,'H.No 61-18, Nehru Nagar, Ameerpet',37,'Ameerpet','Hyderabad','India','1989-07-01','Surya Verma','Meghana','Female','Verma','Chandra','9848007008','Shanti Verma','Muslim','Pool record #52','Telangana','Mrs'),(53,'H.No 62-93, Lake View Colony, Begumpet',18,'Begumpet','Nizamabad','India','2008-04-29','Mohan Sharma','Arjun','Male','Sharma','Devi','9848007165','Annapurna Sharma','Hindu','Pool record #53','Telangana','Mr'),(54,'H.No 63-22, MG Road, Begumpet',45,'Begumpet','Nizamabad','India','1981-06-26','Mohan Reddy','Shreya','Female','Reddy','Mohan','9848007263','Usha Reddy','Muslim','Pool record #54','Telangana','Mrs'),(55,'H.No 64-83, Green Park Avenue, Miyapur',49,'Miyapur','Warangal','India','1977-03-15','Narasimha Naidu','Teja','Male','Naidu','Chandra','9848007467','Usha Naidu','Muslim','Pool record #55','Telangana','Mr'),(56,'H.No 65-69, Gandhi Chowk, Banjara Hills',71,'Banjara Hills','Nizamabad','India','1955-11-15','Narasimha Kulkarni','Ananya','Female','Kulkarni','Prasad','9848007608','Kalyani Kulkarni','Hindu','Pool record #56','Telangana','Mrs'),(57,'H.No 66-4, MG Road, Secunderabad',68,'Secunderabad','Warangal','India','1958-04-07','Venkatesh Joshi','Srinivas','Male','Joshi','Prasad','9848007693','Radha Joshi','Christian','Pool record #57','Telangana','Mr'),(58,'H.No 67-23, Temple Street, Banjara Hills',52,'Banjara Hills','Nizamabad','India','1974-02-24','Bhaskar Varma','Harika','Female','Varma','Sri','9848007877','Shanti Varma','Muslim','Pool record #58','Telangana','Mrs'),(59,'H.No 68-14, Nehru Nagar, Miyapur',26,'Miyapur','Khammam','India','2000-05-06','Venkatesh Joshi','Karthik','Male','Joshi','Rao','9848007957','Radha Joshi','Christian','Pool record #59','Telangana','Mr'),(60,'H.No 69-37, MG Road, Banjara Hills',11,'Banjara Hills','Hyderabad','India','2015-11-11','Raghava Iyer','Pavani','Female','Iyer','Mohan','9848008102','Shanti Iyer','Hindu','Pool record #60','Telangana','Baby'),(61,'H.No 70-16, Main Road, Dilsukhnagar',21,'Dilsukhnagar','Karimnagar','India','2005-10-26','Satyanarayana Nair','Vikram','Male','Nair','Chandra','9848008227','Shanti Nair','Other','Pool record #61','Telangana','Mr'),(62,'H.No 71-64, Temple Street, Ameerpet',60,'Ameerpet','Khammam','India','1966-07-29','Satyanarayana Sharma','Neha','Female','Sharma','Sri','9848008372','Saroja Sharma','Hindu','Pool record #62','Telangana','Mrs'),(63,'H.No 72-48, Housing Board Colony, Miyapur',22,'Miyapur','Khammam','India','2004-07-02','Surya Iyer','Kalyan','Male','Iyer',NULL,'9848008497','Shanti Iyer','Other','Pool record #63','Telangana','Mr'),(64,'H.No 73-46, Housing Board Colony, Secunderabad',67,'Secunderabad','Hyderabad','India','1959-01-21','Prakash Rao','Kavya','Female','Rao','Mohan','9848008709','Madhavi Rao','Muslim','Pool record #64','Telangana','Mrs'),(65,'H.No 74-91, Green Park Avenue, Jubilee Hills',31,'Jubilee Hills','Nizamabad','India','1995-05-22','Rama Krishna Naidu','Varun','Male','Naidu','Kumar','9848008845','Kalyani Naidu','Other','Pool record #65','Telangana','Mr'),(66,'H.No 75-96, MG Road, Madhapur',45,'Madhapur','Nizamabad','India','1981-11-16','Prakash Joshi','Sravani','Female','Joshi','Prasad','9848008982','Sridevi Joshi','Muslim','Pool record #66','Telangana','Mrs'),(67,'H.No 76-34, Banjara Lane, Ameerpet',16,'Ameerpet','Warangal','India','2010-06-29','Narasimha Nair','Nikhil','Male','Nair','Mohan','9848009106','Usha Nair','Hindu','Pool record #67','Telangana','Mr'),(68,'H.No 77-87, Gandhi Chowk, Kukatpally',29,'Kukatpally','Hyderabad','India','1997-09-24','Subba Rao Patel','Ramya','Female','Patel',NULL,'9848009188','Annapurna Patel','Christian','Pool record #68','Telangana','Mrs'),(69,'H.No 78-21, Lake View Colony, Kukatpally',43,'Kukatpally','Nizamabad','India','1983-09-12','Narasimha Murthy','Karthik','Male','Murthy','Chandra','9848009367','Padma Murthy','Other','Pool record #69','Telangana','Mr'),(70,'H.No 79-50, MG Road, Begumpet',65,'Begumpet','Karimnagar','India','1961-08-05','Rama Krishna Patel','Kavya','Female','Patel','Sri','9848009479','Padma Patel','Muslim','Pool record #70','Telangana','Mrs'),(71,'H.No 80-45, Gandhi Chowk, Miyapur',75,'Miyapur','Nizamabad','India','1951-06-05','Bhaskar Joshi','Varun','Male','Joshi',NULL,'9848009611','Annapurna Joshi','Muslim','Pool record #71','Telangana','Mr'),(72,'H.No 81-42, MG Road, Dilsukhnagar',69,'Dilsukhnagar','Warangal','India','1957-01-15','Mohan Menon','Sneha','Female','Menon','Rao','9848009774','Kalyani Menon','Hindu','Pool record #72','Telangana','Mrs'),(73,'H.No 82-30, Main Road, Miyapur',58,'Miyapur','Khammam','India','1968-11-03','Subba Rao Singh','Deepak','Male','Singh','Prasad','9848009908','Sridevi Singh','Muslim','Pool record #73','Telangana','Mr'),(74,'H.No 83-53, Banjara Lane, Jubilee Hills',67,'Jubilee Hills','Warangal','India','1959-07-24','Prakash Menon','Neha','Female','Menon','Mohan','9848010018','Madhavi Menon','Muslim','Pool record #74','Telangana','Mrs'),(75,'H.No 84-88, Green Park Avenue, Jubilee Hills',78,'Jubilee Hills','Khammam','India','1948-09-15','Venkatesh Nair','Sai','Male','Nair','Mohan','9848010202','Sridevi Nair','Other','Pool record #75','Telangana','Mr'),(76,'H.No 85-74, Main Road, Miyapur',63,'Miyapur','Warangal','India','1963-11-30','Mohan Iyer','Sneha','Female','Iyer','Rao','9848010343','Saroja Iyer','Muslim','Pool record #76','Telangana','Mrs'),(77,'H.No 86-64, Gandhi Chowk, Gachibowli',51,'Gachibowli','Nizamabad','India','1974-12-15','Subba Rao Menon','Arjun','Male','Menon','Sri','9848010486','Padma Menon','Other','Pool record #77','Telangana','Mr'),(78,'H.No 87-55, Banjara Lane, Banjara Hills',38,'Banjara Hills','Nizamabad','India','1988-10-15','Surya Verma','Pavani','Female','Verma','Kumar','9848010610','Saroja Verma','Other','Pool record #78','Telangana','Mrs'),(79,'H.No 88-7, Green Park Avenue, Ameerpet',77,'Ameerpet','Nizamabad','India','1949-07-29','Prakash Nair','Varun','Male','Nair','Babu','9848010754','Annapurna Nair','Christian','Pool record #79','Telangana','Mr'),(80,'H.No 89-38, Green Park Avenue, Gachibowli',27,'Gachibowli','Hyderabad','India','1999-09-01','Bhaskar Goud','Neha','Female','Goud','Reddy','9848010870','Shanti Goud','Other','Pool record #80','Telangana','Mrs'),(81,'H.No 90-80, Temple Street, Dilsukhnagar',65,'Dilsukhnagar','Hyderabad','India','1961-09-19','Rama Krishna Singh','Siddharth','Male','Singh','Devi','9848011025','Saroja Singh','Muslim','Pool record #81','Telangana','Mr'),(82,'H.No 91-63, Lake View Colony, Jubilee Hills',67,'Jubilee Hills','Warangal','India','1959-04-23','Bhaskar Das','Bhavana','Female','Das',NULL,'9848011177','Radha Das','Muslim','Pool record #82','Telangana','Mrs'),(83,'H.No 92-19, Green Park Avenue, Miyapur',72,'Miyapur','Nizamabad','India','1954-10-07','Narasimha Rao','Karthik','Male','Rao','Mohan','9848011237','Saroja Rao','Christian','Pool record #83','Telangana','Mr'),(84,'H.No 93-34, MG Road, Madhapur',78,'Madhapur','Nizamabad','India','1948-06-28','Venkatesh Babu','Keerthi','Female','Babu','Prasad','9848011443','Madhavi Babu','Christian','Pool record #84','Telangana','Mrs'),(85,'H.No 94-46, Green Park Avenue, Jubilee Hills',71,'Jubilee Hills','Karimnagar','India','1955-10-05','Mohan Goud','Varun','Male','Goud','Devi','9848011552','Sridevi Goud','Muslim','Pool record #85','Telangana','Mr'),(86,'H.No 95-21, Nehru Nagar, Ameerpet',77,'Ameerpet','Khammam','India','1949-05-20','Surya Choudhary','Pooja','Female','Choudhary','Prasad','9848011718','Radha Choudhary','Muslim','Pool record #86','Telangana','Mrs'),(87,'H.No 96-63, Gandhi Chowk, Secunderabad',72,'Secunderabad','Hyderabad','India','1954-08-17','Surya Kulkarni','Deepak','Male','Kulkarni','Sri','9848011818','Shanti Kulkarni','Muslim','Pool record #87','Telangana','Mr'),(88,'H.No 97-20, Station Road, Banjara Hills',34,'Banjara Hills','Hyderabad','India','1992-02-13','Venkatesh Iyer','Nandini','Female','Iyer','Kumar','9848011942','Madhavi Iyer','Muslim','Pool record #88','Telangana','Mrs'),(89,'H.No 98-56, Gandhi Chowk, Dilsukhnagar',58,'Dilsukhnagar','Khammam','India','1968-04-16','Mohan Das','Karthik','Male','Das','Kumar','9848012072','Annapurna Das','Other','Pool record #89','Telangana','Mr'),(90,'H.No 99-11, Nehru Nagar, Jubilee Hills',54,'Jubilee Hills','Hyderabad','India','1972-08-06','Rama Krishna Menon','Sujatha','Female','Menon','Kumar','9848012193','Shanti Menon','Hindu','Pool record #90','Telangana','Mrs'),(91,'H.No 100-89, Station Road, Miyapur',61,'Miyapur','Nizamabad','India','1965-10-11','Subba Rao Gupta','Rohan','Male','Gupta','Rao','9848012405','Annapurna Gupta','Hindu','Pool record #91','Telangana','Mr'),(92,'H.No 101-98, Main Road, Miyapur',22,'Miyapur','Nizamabad','India','2004-08-19','Prakash Bhat','Priya','Female','Bhat','Kumar','9848012488','Sridevi Bhat','Muslim','Pool record #92','Telangana','Ms'),(93,'H.No 102-45, Green Park Avenue, Madhapur',79,'Madhapur','Warangal','India','1947-03-23','Prakash Menon','Rajesh','Male','Menon','Sri','9848012665','Shanti Menon','Christian','Pool record #93','Telangana','Mr'),(94,'H.No 103-58, Banjara Lane, Dilsukhnagar',47,'Dilsukhnagar','Warangal','India','1979-09-11','Venkatesh Patel','Bhavana','Female','Patel','Chandra','9848012828','Madhavi Patel','Christian','Pool record #94','Telangana','Mrs'),(95,'H.No 104-91, Gandhi Chowk, Begumpet',71,'Begumpet','Hyderabad','India','1955-01-31','Subba Rao Reddy','Pranav','Male','Reddy','Rao','9848012927','Vijaya Reddy','Hindu','Pool record #95','Telangana','Mr'),(96,'H.No 105-75, Gandhi Chowk, Kukatpally',35,'Kukatpally','Warangal','India','1991-09-27','Satyanarayana Joshi','Ananya','Female','Joshi','Sri','9848013026','Annapurna Joshi','Muslim','Pool record #96','Telangana','Mrs'),(97,'H.No 106-99, MG Road, Begumpet',10,'Begumpet','Warangal','India','2016-05-01','Narasimha Choudhary','Pranav','Male','Choudhary','Mohan','9848013188','Saroja Choudhary','Christian','Pool record #97','Telangana','Master'),(98,'H.No 107-18, Temple Street, Ameerpet',14,'Ameerpet','Karimnagar','India','2012-07-02','Rama Krishna Joshi','Shreya','Female','Joshi','Reddy','9848013376','Madhavi Joshi','Christian','Pool record #98','Telangana','Ms'),(99,'H.No 108-13, Main Road, Dilsukhnagar',27,'Dilsukhnagar','Karimnagar','India','1999-02-11','Narasimha Singh','Varun','Male','Singh','Rao','9848013488','Shanti Singh','Other','Pool record #99','Telangana','Mr'),(100,'H.No 109-89, Temple Street, Ameerpet',26,'Ameerpet','Nizamabad','India','2000-01-24','Surya Nair','Keerthi','Female','Nair','Babu','9848013599','Annapurna Nair','Christian','Pool record #100','Telangana','Ms');
/*!40000 ALTER TABLE `bulk_patient_pool` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `clinical_consultation_emr`
--

DROP TABLE IF EXISTS `clinical_consultation_emr`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `clinical_consultation_emr` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `allergies` varchar(500) DEFAULT NULL,
  `bmi` decimal(5,2) DEFAULT NULL,
  `bp_diastolic` int DEFAULT NULL,
  `bp_systolic` int DEFAULT NULL,
  `chief_complaint` varchar(2000) DEFAULT NULL,
  `clinical_advice` varchar(2000) DEFAULT NULL,
  `diagnosis_code` varchar(60) DEFAULT NULL,
  `doctor` varchar(120) NOT NULL,
  `examination_findings` varchar(2000) DEFAULT NULL,
  `height_cm` decimal(6,2) DEFAULT NULL,
  `history_of_present_illness` varchar(2000) DEFAULT NULL,
  `opid` varchar(32) NOT NULL,
  `past_medical_history` varchar(2000) DEFAULT NULL,
  `pmrn` varchar(32) NOT NULL,
  `provisional_diagnosis` varchar(1000) DEFAULT NULL,
  `pulse_rate` int DEFAULT NULL,
  `queue_entry_id` bigint DEFAULT NULL,
  `respiratory_rate` int DEFAULT NULL,
  `specialization` varchar(120) NOT NULL,
  `spo2` int DEFAULT NULL,
  `temperaturef` decimal(5,1) DEFAULT NULL,
  `visit_date` date NOT NULL,
  `weight_kg` decimal(6,2) DEFAULT NULL,
  `consultation_id` bigint DEFAULT NULL,
  `patient_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_emr_patient` (`patient_id`),
  KEY `idx_emr_opid` (`opid`),
  KEY `idx_emr_visit_date` (`visit_date`),
  KEY `fk_emr_consultation` (`consultation_id`),
  CONSTRAINT `fk_emr_consultation` FOREIGN KEY (`consultation_id`) REFERENCES `op_consultations` (`id`),
  CONSTRAINT `fk_emr_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `clinical_consultation_emr`
--

LOCK TABLES `clinical_consultation_emr` WRITE;
/*!40000 ALTER TABLE `clinical_consultation_emr` DISABLE KEYS */;
INSERT INTO `clinical_consultation_emr` VALUES (1,'2026-12-05 19:31:33.260069','admin','2026-12-05 19:31:33.260069','admin',NULL,NULL,NULL,NULL,'fever past 10 days',NULL,NULL,'Dr. Ramesh Kumar',NULL,NULL,NULL,'202612050002',NULL,'202612050030',NULL,NULL,1,NULL,'General Medicine',NULL,NULL,'2026-12-05',NULL,62,43);
/*!40000 ALTER TABLE `clinical_consultation_emr` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `eprescription_items`
--

DROP TABLE IF EXISTS `eprescription_items`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `eprescription_items` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `dosage` varchar(80) DEFAULT NULL,
  `duration` varchar(40) DEFAULT NULL,
  `frequency` varchar(80) DEFAULT NULL,
  `instructions` varchar(400) DEFAULT NULL,
  `medicine_name` varchar(200) NOT NULL,
  `quantity` int DEFAULT NULL,
  `route` varchar(40) DEFAULT NULL,
  `timing` varchar(60) DEFAULT NULL,
  `eprescription_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_rx_item_parent` (`eprescription_id`),
  CONSTRAINT `fk_rx_item_parent` FOREIGN KEY (`eprescription_id`) REFERENCES `eprescriptions` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `eprescription_items`
--

LOCK TABLES `eprescription_items` WRITE;
/*!40000 ALTER TABLE `eprescription_items` DISABLE KEYS */;
INSERT INTO `eprescription_items` VALUES (1,'500mg','2','1-0-1',NULL,'paracetomol',10,'Oral','After Food',1),(2,'500 mg','5 days','1-0-1',NULL,'paracetemol',10,'Oral','After Food',2),(3,'100','5 days','1-0-1',NULL,'cold',10,'Oral','After Food',3),(4,'100mg','5 days','1-0-1',NULL,'paracetemol',10,'Oral','After Food',4);
/*!40000 ALTER TABLE `eprescription_items` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `eprescriptions`
--

DROP TABLE IF EXISTS `eprescriptions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `eprescriptions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `diagnosis_summary` varchar(1000) DEFAULT NULL,
  `doctor` varchar(120) NOT NULL,
  `emr_id` bigint DEFAULT NULL,
  `follow_up_appointment_id` bigint DEFAULT NULL,
  `follow_up_date` date DEFAULT NULL,
  `follow_up_notes` varchar(500) DEFAULT NULL,
  `follow_up_status` varchar(24) NOT NULL,
  `general_instructions` varchar(2000) DEFAULT NULL,
  `opid` varchar(32) NOT NULL,
  `pmrn` varchar(32) NOT NULL,
  `rx_date` date NOT NULL,
  `rx_no` varchar(32) NOT NULL,
  `specialization` varchar(120) NOT NULL,
  `consultation_id` bigint DEFAULT NULL,
  `patient_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_eprescription_rx_no` (`rx_no`),
  KEY `idx_rx_patient` (`patient_id`),
  KEY `idx_rx_opid` (`opid`),
  KEY `idx_rx_followup` (`follow_up_date`),
  KEY `fk_rx_consultation` (`consultation_id`),
  CONSTRAINT `fk_rx_consultation` FOREIGN KEY (`consultation_id`) REFERENCES `op_consultations` (`id`),
  CONSTRAINT `fk_rx_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `eprescriptions`
--

LOCK TABLES `eprescriptions` WRITE;
/*!40000 ALTER TABLE `eprescriptions` DISABLE KEYS */;
INSERT INTO `eprescriptions` VALUES (1,'2026-12-05 19:24:10.928768','admin','2026-12-05 19:24:10.928768','admin',NULL,'Dr. Subba Reddy',NULL,NULL,NULL,NULL,'NONE',NULL,'OP-202612050047','PMRN-202612050028','2026-12-05','RX-202612050001','ENT',60,41),(2,'2026-12-05 19:25:56.825071','admin','2026-12-05 19:25:56.869157','admin','fever','Dr. Subba Reddy',NULL,1,'2026-12-11',NULL,'BOOKED',NULL,'OP-202612050047','PMRN-202612050028','2026-12-05','RX-202612050002','ENT',60,41),(3,'2026-12-05 19:29:07.301118','admin','2026-12-05 19:29:07.301118','admin','fever','Dr. Subba Reddy',NULL,NULL,NULL,'cbp','NONE',NULL,'202612050001','202612050029','2026-12-05','RX-202612050003','ENT',61,42),(4,'2026-12-05 19:31:58.728774','admin','2026-12-05 19:31:58.728774','admin',NULL,'Dr. Ramesh Kumar',1,NULL,NULL,NULL,'NONE',NULL,'202612050002','202612050030','2026-12-05','RX-202612050004','General Medicine',62,43);
/*!40000 ALTER TABLE `eprescriptions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ip_admissions`
--

DROP TABLE IF EXISTS `ip_admissions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ip_admissions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `address` varchar(1000) DEFAULT NULL,
  `admission_type` varchar(255) NOT NULL,
  `admit_date_time` datetime(6) NOT NULL,
  `area` varchar(255) DEFAULT NULL,
  `bed_number` varchar(255) NOT NULL,
  `bed_type` varchar(255) NOT NULL,
  `city` varchar(255) DEFAULT NULL,
  `country` varchar(255) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `data_source` varchar(16) DEFAULT NULL,
  `discharge_date_time` datetime(6) DEFAULT NULL,
  `doctor` varchar(255) NOT NULL,
  `emergency_contact` varchar(255) DEFAULT NULL,
  `father_name` varchar(255) DEFAULT NULL,
  `fee_type` varchar(255) DEFAULT NULL,
  `height_cm` varchar(255) DEFAULT NULL,
  `husband_name` varchar(255) DEFAULT NULL,
  `ipid` varchar(32) NOT NULL,
  `marital_status` varchar(255) DEFAULT NULL,
  `mobile_number` varchar(255) DEFAULT NULL,
  `nationality` varchar(255) DEFAULT NULL,
  `next_of_kin` varchar(255) DEFAULT NULL,
  `opid` varchar(32) NOT NULL,
  `patient_type` varchar(255) NOT NULL,
  `pmrn` varchar(32) NOT NULL,
  `remarks` varchar(2000) DEFAULT NULL,
  `specialization` varchar(255) NOT NULL,
  `state` varchar(255) DEFAULT NULL,
  `status` varchar(24) NOT NULL,
  `sub_department` varchar(255) DEFAULT NULL,
  `unit_name` varchar(255) DEFAULT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `ward_name` varchar(255) NOT NULL,
  `weight_kg` varchar(255) DEFAULT NULL,
  `patient_id` bigint NOT NULL,
  `aadhar_number` varchar(20) DEFAULT NULL,
  `abha_id` varchar(32) DEFAULT NULL,
  `mlc` bit(1) DEFAULT NULL,
  `mlc_number` varchar(80) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ip_admission_ipid` (`ipid`),
  KEY `FKesvqtehro6yayewulpe7wv4ju` (`patient_id`),
  CONSTRAINT `FKesvqtehro6yayewulpe7wv4ju` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ip_admissions`
--

LOCK TABLES `ip_admissions` WRITE;
/*!40000 ALTER TABLE `ip_admissions` DISABLE KEYS */;
INSERT INTO `ip_admissions` VALUES (1,'Mittapally, Siddipet, Siddipet, Telangana, India, 502375','NORMAL','2026-12-05 17:32:00.000000',NULL,'MMW1 - B1','GENERAL BED','Siddipet','India','2026-12-05 17:36:14.981433','admin','ACTUAL',NULL,'Dr. Subba Reddy',NULL,'raju','CASH',NULL,NULL,'IP-202612050001',NULL,'9848533365','Indian',NULL,'202612050001','General','202612050029',NULL,'ENT','Telangana','ADMITTED','ENT','unit - 11','admin','MALE MEDICINE WARD - I',NULL,42,NULL,NULL,NULL,NULL),(2,'Mittapally, Siddipet, Siddipet, Telangana, India, 502375','NORMAL','2026-12-05 17:46:00.000000',NULL,'MMW - 3','GENERAL BED','Siddipet','India','2026-12-05 17:47:40.785103','admin','ACTUAL','2026-12-05 21:05:11.695413','Dr. Subba Reddy',NULL,'raju','CASH',NULL,NULL,'IP-202612050002',NULL,'900000003','Indian',NULL,'OP-202612050047','General','PMRN-202612050028',NULL,'ENT','Telangana','DISCHARGED','ENT','unit - 11','admin','MALE MEDICINE WARD - I',NULL,41,NULL,NULL,NULL,NULL),(3,'Mittapally, Siddipet, Siddipet, Telangana, India, 502375','MLC','2026-12-05 21:51:25.661469',NULL,'MMW1 - B2','GENERAL BED','Siddipet','India','2026-12-05 21:51:25.675241','admin','ACTUAL',NULL,'Dr. Ramesh Kumar',NULL,'srinivas','CASH',NULL,NULL,'IP-202612050003','Single','6752365425','Indian',NULL,'202612050003','General','202612050031',NULL,'General Medicine','Telangana','ADMITTED','General Medicine','Unit - 1','admin','MALE MEDICINE WARD - I',NULL,44,'252336554233','new123',_binary '','MLC2');
/*!40000 ALTER TABLE `ip_admissions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ip_advance`
--

DROP TABLE IF EXISTS `ip_advance`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ip_advance` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `amount` decimal(10,2) NOT NULL,
  `cancelled` bit(1) NOT NULL,
  `entry_type` varchar(24) NOT NULL,
  `ipid` varchar(32) NOT NULL,
  `payment_mode` varchar(24) NOT NULL,
  `receipt_no` varchar(32) NOT NULL,
  `received_at` datetime(6) NOT NULL,
  `reference_no` varchar(80) DEFAULT NULL,
  `remarks` varchar(300) DEFAULT NULL,
  `ip_admission_id` bigint NOT NULL,
  `patient_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ip_advance_receipt` (`receipt_no`),
  KEY `idx_ip_adv_admission` (`ip_admission_id`),
  KEY `idx_ip_adv_ipid` (`ipid`),
  KEY `fk_ip_adv_patient` (`patient_id`),
  CONSTRAINT `fk_ip_adv_admission` FOREIGN KEY (`ip_admission_id`) REFERENCES `ip_admissions` (`id`),
  CONSTRAINT `fk_ip_adv_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ip_advance`
--

LOCK TABLES `ip_advance` WRITE;
/*!40000 ALTER TABLE `ip_advance` DISABLE KEYS */;
/*!40000 ALTER TABLE `ip_advance` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ip_bed_transfers`
--

DROP TABLE IF EXISTS `ip_bed_transfers`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ip_bed_transfers` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `allotted_bed_type` varchar(255) NOT NULL,
  `from_bed_number` varchar(255) NOT NULL,
  `from_bed_type` varchar(255) NOT NULL,
  `from_ward_name` varchar(255) NOT NULL,
  `ipid` varchar(32) NOT NULL,
  `pmrn` varchar(32) NOT NULL,
  `requested_bed_type` varchar(255) NOT NULL,
  `tariff_to_bill` varchar(255) NOT NULL,
  `to_bed_number` varchar(255) NOT NULL,
  `to_ward_name` varchar(255) NOT NULL,
  `transferred_at` datetime(6) NOT NULL,
  `admission_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKc82g1pnd3lptl914gwd9i19q5` (`admission_id`),
  CONSTRAINT `FKc82g1pnd3lptl914gwd9i19q5` FOREIGN KEY (`admission_id`) REFERENCES `ip_admissions` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ip_bed_transfers`
--

LOCK TABLES `ip_bed_transfers` WRITE;
/*!40000 ALTER TABLE `ip_bed_transfers` DISABLE KEYS */;
INSERT INTO `ip_bed_transfers` VALUES (1,'GENERAL BED','MMW1 - B2','GENERAL BED','MALE MEDICINE WARD - I','IP-202612050002','PMRN-202612050028','GENERAL BED','Allotted Bed Tariff','MMW - 3','MALE MEDICINE WARD - I','2026-12-05 17:49:46.527490',2);
/*!40000 ALTER TABLE `ip_bed_transfers` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ip_charge`
--

DROP TABLE IF EXISTS `ip_charge`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ip_charge` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `bed_number` varchar(32) DEFAULT NULL,
  `cancelled` bit(1) NOT NULL,
  `category_name` varchar(80) DEFAULT NULL,
  `charge_date` datetime(6) NOT NULL,
  `description` varchar(200) NOT NULL,
  `discount_amount` decimal(10,2) NOT NULL,
  `final_bill_id` bigint DEFAULT NULL,
  `ipid` varchar(32) NOT NULL,
  `item_code` varchar(32) DEFAULT NULL,
  `lab_test_id` bigint DEFAULT NULL,
  `net_amount` decimal(10,2) NOT NULL,
  `quantity` int NOT NULL,
  `source_type` varchar(24) NOT NULL,
  `unit_price` decimal(10,2) NOT NULL,
  `ward_name` varchar(80) DEFAULT NULL,
  `ip_admission_id` bigint NOT NULL,
  `patient_id` bigint NOT NULL,
  `service_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_ip_charge_admission` (`ip_admission_id`),
  KEY `idx_ip_charge_ipid` (`ipid`),
  KEY `idx_ip_charge_final_bill` (`final_bill_id`),
  KEY `fk_ip_charge_patient` (`patient_id`),
  KEY `fk_ip_charge_service` (`service_id`),
  CONSTRAINT `fk_ip_charge_admission` FOREIGN KEY (`ip_admission_id`) REFERENCES `ip_admissions` (`id`),
  CONSTRAINT `fk_ip_charge_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`),
  CONSTRAINT `fk_ip_charge_service` FOREIGN KEY (`service_id`) REFERENCES `service_master` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ip_charge`
--

LOCK TABLES `ip_charge` WRITE;
/*!40000 ALTER TABLE `ip_charge` DISABLE KEYS */;
/*!40000 ALTER TABLE `ip_charge` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ip_daily_round_notes`
--

DROP TABLE IF EXISTS `ip_daily_round_notes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ip_daily_round_notes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `assessment` varchar(1500) DEFAULT NULL,
  `doctor_name` varchar(120) NOT NULL,
  `ipid` varchar(32) NOT NULL,
  `objective_findings` varchar(1500) DEFAULT NULL,
  `plan_and_advice` varchar(2000) DEFAULT NULL,
  `pmrn` varchar(32) NOT NULL,
  `round_code` varchar(32) NOT NULL,
  `round_date_time` datetime(6) NOT NULL,
  `round_type` varchar(24) NOT NULL,
  `severity_flag` varchar(20) NOT NULL,
  `subjective_findings` varchar(1500) DEFAULT NULL,
  `ip_admission_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ip_round_code` (`round_code`),
  KEY `idx_ip_round_admission` (`ip_admission_id`),
  KEY `idx_ip_round_ipid` (`ipid`),
  KEY `idx_ip_round_dt` (`round_date_time`),
  CONSTRAINT `fk_ip_round_admission` FOREIGN KEY (`ip_admission_id`) REFERENCES `ip_admissions` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ip_daily_round_notes`
--

LOCK TABLES `ip_daily_round_notes` WRITE;
/*!40000 ALTER TABLE `ip_daily_round_notes` DISABLE KEYS */;
/*!40000 ALTER TABLE `ip_daily_round_notes` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ip_departments`
--

DROP TABLE IF EXISTS `ip_departments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ip_departments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `active` bit(1) NOT NULL,
  `code` varchar(24) DEFAULT NULL,
  `name` varchar(80) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ip_department_name` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ip_departments`
--

LOCK TABLES `ip_departments` WRITE;
/*!40000 ALTER TABLE `ip_departments` DISABLE KEYS */;
INSERT INTO `ip_departments` VALUES (1,_binary '','GENMED','General Medicine'),(2,_binary '','CARD','Cardiology'),(3,_binary '','ORTHO','Orthopedics'),(4,_binary '','PED','Pediatrics'),(5,_binary '','GENSURG','General Surgery'),(6,_binary '','OBG','Obst & Gynaec'),(7,_binary '','ENT','ENT'),(8,_binary '','OPHTH','Ophthalmology'),(9,_binary '','CAS','Casualty'),(10,_binary '','CHEST','Chest & TB'),(11,_binary '','DENT','Dental'),(12,_binary '','NRP','NRP');
/*!40000 ALTER TABLE `ip_departments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ip_diet_meal_logs`
--

DROP TABLE IF EXISTS `ip_diet_meal_logs`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ip_diet_meal_logs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `delivery_status` varchar(24) NOT NULL,
  `ipid` varchar(32) NOT NULL,
  `meal_date` date NOT NULL,
  `meal_slot` varchar(24) NOT NULL,
  `notes` varchar(400) DEFAULT NULL,
  `served_at` datetime(6) DEFAULT NULL,
  `served_by` varchar(80) DEFAULT NULL,
  `diet_order_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_ip_meal_order` (`diet_order_id`),
  KEY `idx_ip_meal_date_slot` (`meal_date`,`meal_slot`),
  CONSTRAINT `fk_ip_meal_diet_order` FOREIGN KEY (`diet_order_id`) REFERENCES `ip_diet_orders` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ip_diet_meal_logs`
--

LOCK TABLES `ip_diet_meal_logs` WRITE;
/*!40000 ALTER TABLE `ip_diet_meal_logs` DISABLE KEYS */;
/*!40000 ALTER TABLE `ip_diet_meal_logs` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ip_diet_orders`
--

DROP TABLE IF EXISTS `ip_diet_orders`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ip_diet_orders` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `allergies_and_restrictions` varchar(500) DEFAULT NULL,
  `calories_target` int DEFAULT NULL,
  `diet_code` varchar(32) NOT NULL,
  `diet_type` varchar(40) NOT NULL,
  `end_date_time` datetime(6) DEFAULT NULL,
  `instructions` varchar(1000) DEFAULT NULL,
  `ipid` varchar(32) NOT NULL,
  `npo` bit(1) NOT NULL,
  `ordered_by` varchar(120) DEFAULT NULL,
  `pmrn` varchar(32) NOT NULL,
  `start_date_time` datetime(6) NOT NULL,
  `status` varchar(20) NOT NULL,
  `ip_admission_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ip_diet_code` (`diet_code`),
  KEY `idx_ip_diet_admission` (`ip_admission_id`),
  KEY `idx_ip_diet_ipid` (`ipid`),
  KEY `idx_ip_diet_status` (`status`),
  CONSTRAINT `fk_ip_diet_admission` FOREIGN KEY (`ip_admission_id`) REFERENCES `ip_admissions` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ip_diet_orders`
--

LOCK TABLES `ip_diet_orders` WRITE;
/*!40000 ALTER TABLE `ip_diet_orders` DISABLE KEYS */;
/*!40000 ALTER TABLE `ip_diet_orders` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ip_discharge_summaries`
--

DROP TABLE IF EXISTS `ip_discharge_summaries`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ip_discharge_summaries` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `admission_diagnosis` varchar(1000) DEFAULT NULL,
  `billing_cleared` bit(1) NOT NULL,
  `billing_cleared_at` datetime(6) DEFAULT NULL,
  `billing_cleared_by` varchar(80) DEFAULT NULL,
  `condition_on_discharge` varchar(40) DEFAULT NULL,
  `diet_and_activity_advice` varchar(2000) DEFAULT NULL,
  `discharge_medications` varchar(3000) DEFAULT NULL,
  `discharge_type` varchar(40) DEFAULT NULL,
  `final_diagnosis` varchar(1000) DEFAULT NULL,
  `finalized_at` datetime(6) DEFAULT NULL,
  `finalized_by` varchar(80) DEFAULT NULL,
  `follow_up_date` date DEFAULT NULL,
  `follow_up_instructions` varchar(1000) DEFAULT NULL,
  `hospital_course` varchar(3000) DEFAULT NULL,
  `ipid` varchar(32) NOT NULL,
  `nursing_cleared` bit(1) NOT NULL,
  `nursing_cleared_at` datetime(6) DEFAULT NULL,
  `nursing_cleared_by` varchar(80) DEFAULT NULL,
  `pharmacy_cleared` bit(1) NOT NULL,
  `pmrn` varchar(32) NOT NULL,
  `procedures_performed` varchar(2000) DEFAULT NULL,
  `remarks` varchar(2000) DEFAULT NULL,
  `status` varchar(24) NOT NULL,
  `summary_code` varchar(32) NOT NULL,
  `ip_admission_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ip_ds_code` (`summary_code`),
  UNIQUE KEY `uk_ip_ds_admission` (`ip_admission_id`),
  KEY `idx_ip_ds_ipid` (`ipid`),
  KEY `idx_ip_ds_status` (`status`),
  CONSTRAINT `fk_ip_ds_admission` FOREIGN KEY (`ip_admission_id`) REFERENCES `ip_admissions` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ip_discharge_summaries`
--

LOCK TABLES `ip_discharge_summaries` WRITE;
/*!40000 ALTER TABLE `ip_discharge_summaries` DISABLE KEYS */;
INSERT INTO `ip_discharge_summaries` VALUES (1,'2026-12-05 21:04:56.037338','admin','2026-12-05 21:05:11.703816','admin',NULL,_binary '','2026-12-05 21:04:56.035727','admin','STABLE',NULL,NULL,'NORMAL','fever','2026-12-05 21:05:11.688318','admin',NULL,NULL,NULL,'IP-202612050002',_binary '','2026-12-05 21:04:56.035727','admin',_binary '','PMRN-202612050028',NULL,NULL,'FINALIZED','DS-202612050001',2),(2,'2026-12-05 21:08:04.678168','admin','2026-12-05 21:08:04.678168','admin',NULL,_binary '\0',NULL,NULL,'STABLE',NULL,NULL,'NORMAL',NULL,NULL,NULL,NULL,NULL,NULL,'IP-202612050001',_binary '\0',NULL,NULL,_binary '\0','202612050029',NULL,NULL,'DRAFT','DS-202612050002',1);
/*!40000 ALTER TABLE `ip_discharge_summaries` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ip_final_bill`
--

DROP TABLE IF EXISTS `ip_final_bill`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ip_final_bill` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `advance_adjusted` decimal(10,2) NOT NULL,
  `balance_paid` decimal(10,2) NOT NULL,
  `bill_date` date NOT NULL,
  `bill_no` varchar(32) NOT NULL,
  `charity_amount` decimal(10,2) NOT NULL,
  `discount_amount` decimal(10,2) NOT NULL,
  `due_amount` decimal(10,2) NOT NULL,
  `gross_amount` decimal(10,2) NOT NULL,
  `ipid` varchar(32) NOT NULL,
  `net_amount` decimal(10,2) NOT NULL,
  `refund_amount` decimal(10,2) NOT NULL,
  `remarks` varchar(400) DEFAULT NULL,
  `status` varchar(24) NOT NULL,
  `ip_admission_id` bigint NOT NULL,
  `patient_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ip_final_bill_no` (`bill_no`),
  KEY `idx_ip_bill_admission` (`ip_admission_id`),
  KEY `idx_ip_bill_ipid` (`ipid`),
  KEY `idx_ip_bill_date` (`bill_date`),
  KEY `fk_ip_bill_patient` (`patient_id`),
  CONSTRAINT `fk_ip_bill_admission` FOREIGN KEY (`ip_admission_id`) REFERENCES `ip_admissions` (`id`),
  CONSTRAINT `fk_ip_bill_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ip_final_bill`
--

LOCK TABLES `ip_final_bill` WRITE;
/*!40000 ALTER TABLE `ip_final_bill` DISABLE KEYS */;
/*!40000 ALTER TABLE `ip_final_bill` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ip_service_orders`
--

DROP TABLE IF EXISTS `ip_service_orders`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ip_service_orders` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `billed_charge_id` bigint DEFAULT NULL,
  `category_name` varchar(80) DEFAULT NULL,
  `completed_at` datetime(6) DEFAULT NULL,
  `completed_by` varchar(80) DEFAULT NULL,
  `estimated_rate` decimal(10,2) NOT NULL,
  `ipid` varchar(32) NOT NULL,
  `notes` varchar(800) DEFAULT NULL,
  `order_code` varchar(32) NOT NULL,
  `ordered_by` varchar(120) DEFAULT NULL,
  `pmrn` varchar(32) NOT NULL,
  `post_to_billing` bit(1) NOT NULL,
  `priority` varchar(20) NOT NULL,
  `quantity` int NOT NULL,
  `scheduled_at` datetime(6) NOT NULL,
  `service_code` varchar(32) DEFAULT NULL,
  `service_name` varchar(180) NOT NULL,
  `status` varchar(24) NOT NULL,
  `ip_admission_id` bigint NOT NULL,
  `service_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ip_srv_order_code` (`order_code`),
  KEY `idx_ip_srv_admission` (`ip_admission_id`),
  KEY `idx_ip_srv_ipid` (`ipid`),
  KEY `idx_ip_srv_status` (`status`),
  KEY `fk_ip_srv_master` (`service_id`),
  CONSTRAINT `fk_ip_srv_admission` FOREIGN KEY (`ip_admission_id`) REFERENCES `ip_admissions` (`id`),
  CONSTRAINT `fk_ip_srv_master` FOREIGN KEY (`service_id`) REFERENCES `service_master` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ip_service_orders`
--

LOCK TABLES `ip_service_orders` WRITE;
/*!40000 ALTER TABLE `ip_service_orders` DISABLE KEYS */;
/*!40000 ALTER TABLE `ip_service_orders` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ip_ward_beds`
--

DROP TABLE IF EXISTS `ip_ward_beds`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ip_ward_beds` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `bed_number` varchar(32) NOT NULL,
  `bed_type` varchar(32) NOT NULL,
  `current_ipid` varchar(32) DEFAULT NULL,
  `status` varchar(24) NOT NULL,
  `ward_name` varchar(64) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ward_bed_number` (`bed_number`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ip_ward_beds`
--

LOCK TABLES `ip_ward_beds` WRITE;
/*!40000 ALTER TABLE `ip_ward_beds` DISABLE KEYS */;
INSERT INTO `ip_ward_beds` VALUES (2,'MMW1 - B1','GENERAL BED','IP-202612050001','OCCUPIED','MALE MEDICINE WARD - I'),(5,'MMW1 - B2','GENERAL BED','IP-202612050003','OCCUPIED','MALE MEDICINE WARD - I'),(6,'MMW - 3','GENERAL BED',NULL,'AVAILABLE','MALE MEDICINE WARD - I');
/*!40000 ALTER TABLE `ip_ward_beds` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ip_wards`
--

DROP TABLE IF EXISTS `ip_wards`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ip_wards` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `active` bit(1) NOT NULL,
  `department_name` varchar(80) NOT NULL,
  `floor` varchar(40) DEFAULT NULL,
  `ward_name` varchar(64) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ip_ward_name` (`ward_name`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ip_wards`
--

LOCK TABLES `ip_wards` WRITE;
/*!40000 ALTER TABLE `ip_wards` DISABLE KEYS */;
INSERT INTO `ip_wards` VALUES (1,_binary '','General Medicine','Ground','MALE MEDICINE WARD - I');
/*!40000 ALTER TABLE `ip_wards` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `lab_department`
--

DROP TABLE IF EXISTS `lab_department`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lab_department` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `code` varchar(24) NOT NULL,
  `description` varchar(500) DEFAULT NULL,
  `display_order` int NOT NULL,
  `name` varchar(120) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_lab_department_code` (`code`),
  KEY `idx_lab_dept_name` (`name`),
  KEY `idx_lab_dept_active` (`active`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `lab_department`
--

LOCK TABLES `lab_department` WRITE;
/*!40000 ALTER TABLE `lab_department` DISABLE KEYS */;
INSERT INTO `lab_department` VALUES (1,'2026-12-03 10:30:31.775295','SYSTEM','2026-12-03 10:30:31.775295','SYSTEM',_binary '','HEM','Complete blood counts, indices, and coagulation studies',1,'Hematology'),(2,'2026-12-03 10:30:31.785667','SYSTEM','2026-12-03 10:30:31.785667','SYSTEM',_binary '','BIO','Organ function panels, glucose, and lipids',2,'Clinical Biochemistry'),(3,'2026-12-03 10:30:31.793844','SYSTEM','2026-12-03 10:30:31.793844','SYSTEM',_binary '','CPH','Urine, stool, and body fluid microscopy',3,'Clinical Pathology'),(4,'2026-12-03 10:30:31.803065','SYSTEM','2026-12-03 10:30:31.803065','SYSTEM',_binary '','MIC','Culture isolation and antibiotic sensitivity',4,'Microbiology'),(5,'2026-12-03 10:30:31.811490','SYSTEM','2026-12-03 10:30:31.811490','SYSTEM',_binary '','SER','Infectious disease serology and immune markers',5,'Serology / Immunology'),(6,'2026-12-03 10:30:31.818602','SYSTEM','2026-12-03 10:30:31.818602','SYSTEM',_binary '','HIS','Surgical biopsy tissue processing and reporting',6,'Histopathology'),(7,'2026-12-03 10:30:31.827137','SYSTEM','2026-12-03 10:30:31.827137','SYSTEM',_binary '','CYP','FNAC and cellular smear cytopathology',7,'Cytopathology'),(8,'2026-12-03 10:30:31.834105','SYSTEM','2026-12-03 10:30:31.834105','SYSTEM',_binary '','BBK','Blood grouping and cross matching compatibility',8,'Blood Bank / Transfusion Medicine'),(9,'2026-12-03 10:30:31.842069','SYSTEM','2026-12-03 10:30:31.842069','SYSTEM',_binary '\0','MOL','PCR and nucleic acid diagnostic assays',9,'Molecular Diagnostics');
/*!40000 ALTER TABLE `lab_department` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `lab_order`
--

DROP TABLE IF EXISTS `lab_order`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lab_order` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `bed_number` varchar(32) DEFAULT NULL,
  `bill_ref_no` varchar(32) DEFAULT NULL,
  `billing_status` varchar(16) NOT NULL,
  `encounter_type` varchar(8) NOT NULL,
  `ipid` varchar(32) DEFAULT NULL,
  `lab_order_no` varchar(32) NOT NULL,
  `notes` varchar(400) DEFAULT NULL,
  `opid` varchar(32) DEFAULT NULL,
  `order_date_time` datetime(6) NOT NULL,
  `ordering_doctor` varchar(120) DEFAULT NULL,
  `pmrn` varchar(32) NOT NULL,
  `priority` varchar(16) NOT NULL,
  `status` varchar(24) NOT NULL,
  `ward_name` varchar(80) DEFAULT NULL,
  `consultation_id` bigint DEFAULT NULL,
  `ip_admission_id` bigint DEFAULT NULL,
  `patient_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_lab_order_no` (`lab_order_no`),
  KEY `idx_lab_order_encounter` (`encounter_type`,`status`),
  KEY `idx_lab_order_pmrn` (`pmrn`),
  KEY `idx_lab_order_opid` (`opid`),
  KEY `idx_lab_order_ipid` (`ipid`),
  KEY `idx_lab_order_date` (`order_date_time`),
  KEY `fk_lab_order_consult` (`consultation_id`),
  KEY `fk_lab_order_admission` (`ip_admission_id`),
  KEY `fk_lab_order_patient` (`patient_id`),
  CONSTRAINT `fk_lab_order_admission` FOREIGN KEY (`ip_admission_id`) REFERENCES `ip_admissions` (`id`),
  CONSTRAINT `fk_lab_order_consult` FOREIGN KEY (`consultation_id`) REFERENCES `op_consultations` (`id`),
  CONSTRAINT `fk_lab_order_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `lab_order`
--

LOCK TABLES `lab_order` WRITE;
/*!40000 ALTER TABLE `lab_order` DISABLE KEYS */;
INSERT INTO `lab_order` VALUES (1,'2026-12-05 18:03:55.735986','admin','2026-12-05 18:03:55.735986','admin',NULL,'OPB-202612050001','FREE','OP',NULL,'OPL-202612050001','Bulk Free Auto-Processed','OP-202612050046','2026-12-05 18:03:55.725397','Dr. On Duty','PMRN-202612050027','ROUTINE','VERIFIED',NULL,59,NULL,40),(2,'2026-12-05 18:03:56.099064','admin','2026-12-05 18:03:56.099064','admin',NULL,'OPB-202612050002','FREE','OP',NULL,'OPL-202612050002','Bulk Free Auto-Processed','OP-202612050044','2026-12-05 18:03:56.093785','Dr. On Duty','PMRN-202612030003','ROUTINE','VERIFIED',NULL,57,NULL,3),(3,'2026-12-05 18:03:56.334507','admin','2026-12-05 18:03:56.334507','admin',NULL,'OPB-202612050003','FREE','OP',NULL,'OPL-202612050003','Bulk Free Auto-Processed','OP-202612050042','2026-12-05 18:03:56.324245','Dr. Subba Reddy','PMRN-202612050025','ROUTINE','VERIFIED',NULL,55,NULL,38),(4,'2026-12-05 18:03:56.578633','admin','2026-12-05 18:03:56.578633','admin',NULL,'OPB-202612050004','FREE','OP',NULL,'OPL-202612050004','Bulk Free Auto-Processed','OP-202612050040','2026-12-05 18:03:56.570168','Dr. On Duty','PMRN-202612050024','ROUTINE','VERIFIED',NULL,53,NULL,37),(5,'2026-12-05 18:03:56.836526','admin','2026-12-05 18:03:56.836526','admin',NULL,'OPB-202612050005','FREE','OP',NULL,'OPL-202612050005','Bulk Free Auto-Processed','OP-202612050041','2026-12-05 18:03:56.830453','Dr. Subba Reddy','PMRN-202612050020','ROUTINE','VERIFIED',NULL,54,NULL,33);
/*!40000 ALTER TABLE `lab_order` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `lab_order_test`
--

DROP TABLE IF EXISTS `lab_order_test`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lab_order_test` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `charged_to_ip` bit(1) NOT NULL,
  `collected_at` datetime(6) DEFAULT NULL,
  `culture_colony_count` varchar(120) DEFAULT NULL,
  `culture_organism` varchar(160) DEFAULT NULL,
  `department_name_snapshot` varchar(120) DEFAULT NULL,
  `descriptive_findings` text,
  `descriptive_impression` text,
  `entered_at` datetime(6) DEFAULT NULL,
  `entered_by` varchar(80) DEFAULT NULL,
  `footer_disclaimer_snapshot` varchar(600) DEFAULT NULL,
  `header_note_snapshot` varchar(400) DEFAULT NULL,
  `pathologist_note` varchar(500) DEFAULT NULL,
  `sample_barcode` varchar(40) DEFAULT NULL,
  `sample_code_snapshot` varchar(32) DEFAULT NULL,
  `sample_name_snapshot` varchar(120) DEFAULT NULL,
  `sensitivity_json` text,
  `signatory_title_snapshot` varchar(120) DEFAULT NULL,
  `status` varchar(24) NOT NULL,
  `template_code_snapshot` varchar(32) DEFAULT NULL,
  `template_name_snapshot` varchar(140) DEFAULT NULL,
  `template_type_snapshot` varchar(24) DEFAULT NULL,
  `test_code_snapshot` varchar(32) NOT NULL,
  `test_name_snapshot` varchar(160) NOT NULL,
  `test_type_snapshot` varchar(32) NOT NULL,
  `verified_at` datetime(6) DEFAULT NULL,
  `verified_by` varchar(80) DEFAULT NULL,
  `lab_order_id` bigint NOT NULL,
  `lab_test_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_lab_ot_order` (`lab_order_id`),
  KEY `idx_lab_ot_status` (`status`),
  KEY `fk_lab_ot_test` (`lab_test_id`),
  CONSTRAINT `fk_lab_ot_order` FOREIGN KEY (`lab_order_id`) REFERENCES `lab_order` (`id`),
  CONSTRAINT `fk_lab_ot_test` FOREIGN KEY (`lab_test_id`) REFERENCES `lab_test` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `lab_order_test`
--

LOCK TABLES `lab_order_test` WRITE;
/*!40000 ALTER TABLE `lab_order_test` DISABLE KEYS */;
INSERT INTO `lab_order_test` VALUES (1,'2026-12-05 18:03:55.783602','admin','2026-12-05 18:03:57.060011','admin',_binary '\0','2026-12-05 18:03:55.725397',NULL,NULL,'Hematology',NULL,NULL,'2026-12-05 18:03:55.725397','Auto-Analyzer (Bulk Free)','Results correlate clinically. Partial reproduction is not valid.','Central Diagnostic Laboratory — Accredited Clinical Reporting','All parameters within normal reference limits.','AUTO-000001','WB-EDTA','Whole Blood - EDTA',NULL,'Consultant Pathologist','VERIFIED','RPT-CBC','CBC Report','PARAMETER','HEM001','Complete Blood Count (CBC)','MULTI_PARAMETER','2026-12-05 18:03:55.725397','Consultant Pathologist',1,1),(2,'2026-12-05 18:03:56.023002','admin','2026-12-05 18:03:57.060011','admin',_binary '\0','2026-12-05 18:03:55.725397',NULL,NULL,'Hematology',NULL,NULL,'2026-12-05 18:03:55.725397','Auto-Analyzer (Bulk Free)',NULL,NULL,'All parameters within normal reference limits.','AUTO-000002','WB-EDTA','Whole Blood - EDTA',NULL,'Consultant Pathologist','VERIFIED','RPT-GENERIC','ESR Report','PARAMETER','HEM003','ESR','SINGLE','2026-12-05 18:03:55.725397','Consultant Pathologist',1,3),(3,'2026-12-05 18:03:56.046737','admin','2026-12-05 18:03:57.060011','admin',_binary '\0','2026-12-05 18:03:55.725397',NULL,NULL,'Hematology',NULL,NULL,'2026-12-05 18:03:55.725397','Auto-Analyzer (Bulk Free)',NULL,NULL,'All parameters within normal reference limits.','AUTO-000003','WB-EDTA','Whole Blood - EDTA',NULL,'Consultant Pathologist','VERIFIED','RPT-GENERIC','Hemoglobin Report','PARAMETER','HEM002','Hemoglobin','SINGLE','2026-12-05 18:03:55.725397','Consultant Pathologist',1,2),(4,'2026-12-05 18:03:56.115435','admin','2026-12-05 18:03:57.060535','admin',_binary '\0','2026-12-05 18:03:56.093785',NULL,NULL,'Hematology',NULL,NULL,'2026-12-05 18:03:56.093785','Auto-Analyzer (Bulk Free)','Results correlate clinically. Partial reproduction is not valid.','Central Diagnostic Laboratory — Accredited Clinical Reporting','All parameters within normal reference limits.','AUTO-000004','WB-EDTA','Whole Blood - EDTA',NULL,'Consultant Pathologist','VERIFIED','RPT-CBC','CBC Report','PARAMETER','HEM001','Complete Blood Count (CBC)','MULTI_PARAMETER','2026-12-05 18:03:56.093785','Consultant Pathologist',2,1),(5,'2026-12-05 18:03:56.254476','admin','2026-12-05 18:03:57.060535','admin',_binary '\0','2026-12-05 18:03:56.093785',NULL,NULL,'Hematology',NULL,NULL,'2026-12-05 18:03:56.093785','Auto-Analyzer (Bulk Free)',NULL,NULL,'All parameters within normal reference limits.','AUTO-000005','WB-EDTA','Whole Blood - EDTA',NULL,'Consultant Pathologist','VERIFIED','RPT-GENERIC','ESR Report','PARAMETER','HEM003','ESR','SINGLE','2026-12-05 18:03:56.093785','Consultant Pathologist',2,3),(6,'2026-12-05 18:03:56.281770','admin','2026-12-05 18:03:57.060535','admin',_binary '\0','2026-12-05 18:03:56.093785',NULL,NULL,'Hematology',NULL,NULL,'2026-12-05 18:03:56.093785','Auto-Analyzer (Bulk Free)',NULL,NULL,'All parameters within normal reference limits.','AUTO-000006','WB-EDTA','Whole Blood - EDTA',NULL,'Consultant Pathologist','VERIFIED','RPT-GENERIC','Hemoglobin Report','PARAMETER','HEM002','Hemoglobin','SINGLE','2026-12-05 18:03:56.093785','Consultant Pathologist',2,2),(7,'2026-12-05 18:03:56.349321','admin','2026-12-05 18:03:57.060535','admin',_binary '\0','2026-12-05 18:03:56.324245',NULL,NULL,'Hematology',NULL,NULL,'2026-12-05 18:03:56.324245','Auto-Analyzer (Bulk Free)','Results correlate clinically. Partial reproduction is not valid.','Central Diagnostic Laboratory — Accredited Clinical Reporting','All parameters within normal reference limits.','AUTO-000007','WB-EDTA','Whole Blood - EDTA',NULL,'Consultant Pathologist','VERIFIED','RPT-CBC','CBC Report','PARAMETER','HEM001','Complete Blood Count (CBC)','MULTI_PARAMETER','2026-12-05 18:03:56.324245','Consultant Pathologist',3,1),(8,'2026-12-05 18:03:56.465624','admin','2026-12-05 18:03:57.060535','admin',_binary '\0','2026-12-05 18:03:56.324245',NULL,NULL,'Hematology',NULL,NULL,'2026-12-05 18:03:56.324245','Auto-Analyzer (Bulk Free)',NULL,NULL,'All parameters within normal reference limits.','AUTO-000008','WB-EDTA','Whole Blood - EDTA',NULL,'Consultant Pathologist','VERIFIED','RPT-GENERIC','ESR Report','PARAMETER','HEM003','ESR','SINGLE','2026-12-05 18:03:56.324245','Consultant Pathologist',3,3),(9,'2026-12-05 18:03:56.512100','admin','2026-12-05 18:03:57.060535','admin',_binary '\0','2026-12-05 18:03:56.324245',NULL,NULL,'Hematology',NULL,NULL,'2026-12-05 18:03:56.324245','Auto-Analyzer (Bulk Free)',NULL,NULL,'All parameters within normal reference limits.','AUTO-000009','WB-EDTA','Whole Blood - EDTA',NULL,'Consultant Pathologist','VERIFIED','RPT-GENERIC','Hemoglobin Report','PARAMETER','HEM002','Hemoglobin','SINGLE','2026-12-05 18:03:56.324245','Consultant Pathologist',3,2),(10,'2026-12-05 18:03:56.599931','admin','2026-12-05 18:03:57.060535','admin',_binary '\0','2026-12-05 18:03:56.570168',NULL,NULL,'Hematology',NULL,NULL,'2026-12-05 18:03:56.570168','Auto-Analyzer (Bulk Free)','Results correlate clinically. Partial reproduction is not valid.','Central Diagnostic Laboratory — Accredited Clinical Reporting','All parameters within normal reference limits.','AUTO-000010','WB-EDTA','Whole Blood - EDTA',NULL,'Consultant Pathologist','VERIFIED','RPT-CBC','CBC Report','PARAMETER','HEM001','Complete Blood Count (CBC)','MULTI_PARAMETER','2026-12-05 18:03:56.570168','Consultant Pathologist',4,1),(11,'2026-12-05 18:03:56.749751','admin','2026-12-05 18:03:57.060535','admin',_binary '\0','2026-12-05 18:03:56.570168',NULL,NULL,'Hematology',NULL,NULL,'2026-12-05 18:03:56.570168','Auto-Analyzer (Bulk Free)',NULL,NULL,'All parameters within normal reference limits.','AUTO-000011','WB-EDTA','Whole Blood - EDTA',NULL,'Consultant Pathologist','VERIFIED','RPT-GENERIC','ESR Report','PARAMETER','HEM003','ESR','SINGLE','2026-12-05 18:03:56.570168','Consultant Pathologist',4,3),(12,'2026-12-05 18:03:56.779249','admin','2026-12-05 18:03:57.060535','admin',_binary '\0','2026-12-05 18:03:56.570168',NULL,NULL,'Hematology',NULL,NULL,'2026-12-05 18:03:56.570168','Auto-Analyzer (Bulk Free)',NULL,NULL,'All parameters within normal reference limits.','AUTO-000012','WB-EDTA','Whole Blood - EDTA',NULL,'Consultant Pathologist','VERIFIED','RPT-GENERIC','Hemoglobin Report','PARAMETER','HEM002','Hemoglobin','SINGLE','2026-12-05 18:03:56.570168','Consultant Pathologist',4,2),(13,'2026-12-05 18:03:56.854740','admin','2026-12-05 18:03:57.060535','admin',_binary '\0','2026-12-05 18:03:56.830453',NULL,NULL,'Hematology',NULL,NULL,'2026-12-05 18:03:56.830453','Auto-Analyzer (Bulk Free)','Results correlate clinically. Partial reproduction is not valid.','Central Diagnostic Laboratory — Accredited Clinical Reporting','All parameters within normal reference limits.','AUTO-000013','WB-EDTA','Whole Blood - EDTA',NULL,'Consultant Pathologist','VERIFIED','RPT-CBC','CBC Report','PARAMETER','HEM001','Complete Blood Count (CBC)','MULTI_PARAMETER','2026-12-05 18:03:56.830453','Consultant Pathologist',5,1),(14,'2026-12-05 18:03:57.015105','admin','2026-12-05 18:03:57.061060','admin',_binary '\0','2026-12-05 18:03:56.830453',NULL,NULL,'Hematology',NULL,NULL,'2026-12-05 18:03:56.830453','Auto-Analyzer (Bulk Free)',NULL,NULL,'All parameters within normal reference limits.','AUTO-000014','WB-EDTA','Whole Blood - EDTA',NULL,'Consultant Pathologist','VERIFIED','RPT-GENERIC','ESR Report','PARAMETER','HEM003','ESR','SINGLE','2026-12-05 18:03:56.830453','Consultant Pathologist',5,3),(15,'2026-12-05 18:03:57.045799','admin','2026-12-05 18:03:57.061060','admin',_binary '\0','2026-12-05 18:03:56.830453',NULL,NULL,'Hematology',NULL,NULL,'2026-12-05 18:03:56.830453','Auto-Analyzer (Bulk Free)',NULL,NULL,'All parameters within normal reference limits.','AUTO-000015','WB-EDTA','Whole Blood - EDTA',NULL,'Consultant Pathologist','VERIFIED','RPT-GENERIC','Hemoglobin Report','PARAMETER','HEM002','Hemoglobin','SINGLE','2026-12-05 18:03:56.830453','Consultant Pathologist',5,2);
/*!40000 ALTER TABLE `lab_order_test` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `lab_reference_range`
--

DROP TABLE IF EXISTS `lab_reference_range`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lab_reference_range` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `applicable_conditions` varchar(300) DEFAULT NULL,
  `approved` bit(1) NOT NULL,
  `approved_by` varchar(80) DEFAULT NULL,
  `critical_high` decimal(12,4) DEFAULT NULL,
  `critical_low` decimal(12,4) DEFAULT NULL,
  `display_range` varchar(160) DEFAULT NULL,
  `effective_from` date DEFAULT NULL,
  `effective_to` date DEFAULT NULL,
  `gender` varchar(16) NOT NULL,
  `max_age_days` int DEFAULT NULL,
  `method_name` varchar(120) DEFAULT NULL,
  `min_age_days` int DEFAULT NULL,
  `normal_high` decimal(12,4) DEFAULT NULL,
  `normal_low` decimal(12,4) DEFAULT NULL,
  `parameter_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_lab_ref_param` (`parameter_id`,`active`),
  CONSTRAINT `fk_lab_ref_param` FOREIGN KEY (`parameter_id`) REFERENCES `lab_test_parameter` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `lab_reference_range`
--

LOCK TABLES `lab_reference_range` WRITE;
/*!40000 ALTER TABLE `lab_reference_range` DISABLE KEYS */;
INSERT INTO `lab_reference_range` VALUES (1,'2026-12-03 10:30:32.224115','SYSTEM','2026-12-03 10:30:32.224115','SYSTEM',_binary '',NULL,_binary '','Lab Director',NULL,NULL,'13.0 - 17.0 g/dL','2026-01-01',NULL,'MALE',45000,'Automated Hematology Analyzer',0,17.0000,13.0000,1),(2,'2026-12-03 10:30:32.230639','SYSTEM','2026-12-03 10:30:32.230639','SYSTEM',_binary '',NULL,_binary '','Lab Director',NULL,NULL,'12.0 - 15.5 g/dL','2026-01-01',NULL,'FEMALE',45000,'Automated Hematology Analyzer',0,15.5000,12.0000,1),(3,'2026-12-03 10:30:32.238578','SYSTEM','2026-12-03 10:30:32.238578','SYSTEM',_binary '',NULL,_binary '','Lab Director',NULL,NULL,'4000 - 11000 cells/µL','2026-01-01',NULL,'ALL',45000,'Automated Hematology Analyzer',0,11000.0000,4000.0000,2),(4,'2026-12-03 10:30:32.246519','SYSTEM','2026-12-03 10:30:32.246519','SYSTEM',_binary '',NULL,_binary '','Lab Director',NULL,NULL,'4.5 - 5.9 million/µL','2026-01-01',NULL,'MALE',45000,'Automated Hematology Analyzer',0,5.9000,4.5000,3),(5,'2026-12-03 10:30:32.250370','SYSTEM','2026-12-03 10:30:32.250370','SYSTEM',_binary '',NULL,_binary '','Lab Director',NULL,NULL,'4.1 - 5.1 million/µL','2026-01-01',NULL,'FEMALE',45000,'Automated Hematology Analyzer',0,5.1000,4.1000,3),(6,'2026-12-03 10:30:32.258360','SYSTEM','2026-12-03 10:30:32.258360','SYSTEM',_binary '',NULL,_binary '','Lab Director',NULL,NULL,'150000 - 450000 cells/µL','2026-01-01',NULL,'ALL',45000,'Automated Hematology Analyzer',0,450000.0000,150000.0000,4),(7,'2026-12-03 10:30:32.266229','SYSTEM','2026-12-03 10:30:32.266229','SYSTEM',_binary '',NULL,_binary '','Lab Director',NULL,NULL,'40.0 - 52.0 %','2026-01-01',NULL,'MALE',45000,'Automated Hematology Analyzer',0,52.0000,40.0000,5),(8,'2026-12-03 10:30:32.270405','SYSTEM','2026-12-03 10:30:32.270405','SYSTEM',_binary '',NULL,_binary '','Lab Director',NULL,NULL,'36.0 - 46.0 %','2026-01-01',NULL,'FEMALE',45000,'Automated Hematology Analyzer',0,46.0000,36.0000,5),(9,'2026-12-03 10:30:32.278039','SYSTEM','2026-12-03 10:30:32.278039','SYSTEM',_binary '',NULL,_binary '','Lab Director',NULL,NULL,'80.0 - 100.0 fL','2026-01-01',NULL,'ALL',45000,'Automated Hematology Analyzer',0,100.0000,80.0000,6),(10,'2026-12-03 10:30:32.285466','SYSTEM','2026-12-03 10:30:32.285466','SYSTEM',_binary '',NULL,_binary '','Lab Director',NULL,NULL,'27.0 - 32.0 pg','2026-01-01',NULL,'ALL',45000,'Automated Hematology Analyzer',0,32.0000,27.0000,7),(11,'2026-12-03 10:30:32.292615','SYSTEM','2026-12-03 10:30:32.292615','SYSTEM',_binary '',NULL,_binary '','Lab Director',NULL,NULL,'32.0 - 36.0 g/dL','2026-01-01',NULL,'ALL',45000,'Automated Hematology Analyzer',0,36.0000,32.0000,8),(12,'2026-12-03 10:30:32.313323','SYSTEM','2026-12-03 10:30:32.313323','SYSTEM',_binary '',NULL,_binary '','Lab Director',NULL,NULL,'0.2 - 1.2 mg/dL','2026-01-01',NULL,'ALL',45000,'Diazo Method',0,1.2000,0.2000,9),(13,'2026-12-03 10:30:32.325048','SYSTEM','2026-12-03 10:30:32.325048','SYSTEM',_binary '',NULL,_binary '','Lab Director',NULL,NULL,'5 - 40 U/L','2026-01-01',NULL,'ALL',45000,'IFCC Kinetic',0,40.0000,5.0000,10),(14,'2026-12-03 10:30:32.335182','SYSTEM','2026-12-03 10:30:32.335182','SYSTEM',_binary '',NULL,_binary '','Lab Director',NULL,NULL,'5 - 40 U/L','2026-01-01',NULL,'ALL',45000,'IFCC Kinetic',0,40.0000,5.0000,11);
/*!40000 ALTER TABLE `lab_reference_range` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `lab_report_parameter_mapping`
--

DROP TABLE IF EXISTS `lab_report_parameter_mapping`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lab_report_parameter_mapping` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `custom_label` varchar(140) DEFAULT NULL,
  `display_order` int NOT NULL,
  `visible` bit(1) NOT NULL,
  `parameter_id` bigint NOT NULL,
  `test_report_mapping_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_lab_rpt_param` (`test_report_mapping_id`,`parameter_id`),
  KEY `idx_lab_rpm_trm_order` (`test_report_mapping_id`,`display_order`),
  KEY `fk_lab_rpm_param` (`parameter_id`),
  CONSTRAINT `fk_lab_rpm_param` FOREIGN KEY (`parameter_id`) REFERENCES `lab_test_parameter` (`id`),
  CONSTRAINT `fk_lab_rpm_trm` FOREIGN KEY (`test_report_mapping_id`) REFERENCES `lab_test_report_mapping` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `lab_report_parameter_mapping`
--

LOCK TABLES `lab_report_parameter_mapping` WRITE;
/*!40000 ALTER TABLE `lab_report_parameter_mapping` DISABLE KEYS */;
INSERT INTO `lab_report_parameter_mapping` VALUES (1,'2026-12-03 10:30:32.474267','SYSTEM','2026-12-03 10:30:32.474267','SYSTEM',NULL,1,_binary '',12,1),(2,'2026-12-03 10:30:32.478392','SYSTEM','2026-12-03 10:30:32.478392','SYSTEM',NULL,2,_binary '',13,1),(3,'2026-12-03 10:30:32.481684','SYSTEM','2026-12-03 10:30:32.481684','SYSTEM',NULL,3,_binary '',14,1),(4,'2026-12-03 10:30:32.529692','SYSTEM','2026-12-03 10:30:32.529692','SYSTEM',NULL,1,_binary '',9,4),(5,'2026-12-03 10:30:32.533499','SYSTEM','2026-12-03 10:30:32.533499','SYSTEM',NULL,2,_binary '',10,4),(6,'2026-12-03 10:30:32.536753','SYSTEM','2026-12-03 10:30:32.536753','SYSTEM',NULL,3,_binary '',11,4),(7,'2026-12-03 10:30:32.600701','SYSTEM','2026-12-03 10:30:32.600701','SYSTEM',NULL,1,_binary '',1,8),(8,'2026-12-03 10:30:32.603422','SYSTEM','2026-12-03 10:30:32.603422','SYSTEM',NULL,2,_binary '',2,8),(9,'2026-12-03 10:30:32.607433','SYSTEM','2026-12-03 10:30:32.607433','SYSTEM',NULL,3,_binary '',3,8),(10,'2026-12-03 10:30:32.612042','SYSTEM','2026-12-03 10:30:32.612042','SYSTEM',NULL,4,_binary '',4,8),(11,'2026-12-03 10:30:32.617518','SYSTEM','2026-12-03 10:30:32.617518','SYSTEM',NULL,5,_binary '',5,8),(12,'2026-12-03 10:30:32.621817','SYSTEM','2026-12-03 10:30:32.621817','SYSTEM',NULL,6,_binary '',6,8),(13,'2026-12-03 10:30:32.625580','SYSTEM','2026-12-03 10:30:32.625580','SYSTEM',NULL,7,_binary '',7,8),(14,'2026-12-03 10:30:32.628789','SYSTEM','2026-12-03 10:30:32.628789','SYSTEM',NULL,8,_binary '',8,8);
/*!40000 ALTER TABLE `lab_report_parameter_mapping` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `lab_report_template`
--

DROP TABLE IF EXISTS `lab_report_template`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lab_report_template` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `footer_disclaimer` varchar(600) DEFAULT NULL,
  `header_note` varchar(400) DEFAULT NULL,
  `signatory_title` varchar(120) DEFAULT NULL,
  `template_code` varchar(32) NOT NULL,
  `template_name` varchar(140) NOT NULL,
  `template_type` varchar(24) NOT NULL,
  `template_version` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_lab_template_code` (`template_code`),
  KEY `idx_lab_template_type` (`template_type`),
  KEY `idx_lab_template_active` (`active`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `lab_report_template`
--

LOCK TABLES `lab_report_template` WRITE;
/*!40000 ALTER TABLE `lab_report_template` DISABLE KEYS */;
INSERT INTO `lab_report_template` VALUES (1,'2026-12-03 10:30:32.371389','SYSTEM','2026-12-03 10:30:32.371389','SYSTEM',_binary '','Results correlate clinically. Partial reproduction is not valid.','Central Diagnostic Laboratory — Accredited Clinical Reporting','Consultant Pathologist','RPT-CBC','CBC Report','PARAMETER',1),(2,'2026-12-03 10:30:32.381778','SYSTEM','2026-12-03 10:30:32.381778','SYSTEM',_binary '','Results correlate clinically. Partial reproduction is not valid.','Central Diagnostic Laboratory — Accredited Clinical Reporting','Consultant Pathologist','RPT-BIO','Biochemistry Report','PARAMETER',1),(3,'2026-12-03 10:30:32.396231','SYSTEM','2026-12-03 10:30:32.396231','SYSTEM',_binary '','Results correlate clinically. Partial reproduction is not valid.','Central Diagnostic Laboratory — Accredited Clinical Reporting','Consultant Pathologist','RPT-URINE','Urine Routine Report','PARAMETER',1),(4,'2026-12-03 10:30:32.405402','SYSTEM','2026-12-03 10:30:32.405402','SYSTEM',_binary '','Results correlate clinically. Partial reproduction is not valid.','Central Diagnostic Laboratory — Accredited Clinical Reporting','Consultant Pathologist','RPT-CULTURE','Culture Report','CULTURE',1),(5,'2026-12-03 10:30:32.414994','SYSTEM','2026-12-03 10:30:32.414994','SYSTEM',_binary '','Results correlate clinically. Partial reproduction is not valid.','Central Diagnostic Laboratory — Accredited Clinical Reporting','Consultant Pathologist','RPT-SERO','Serology Report','PARAMETER',1),(6,'2026-12-03 10:30:32.425901','SYSTEM','2026-12-03 10:30:32.425901','SYSTEM',_binary '','Results correlate clinically. Partial reproduction is not valid.','Central Diagnostic Laboratory — Accredited Clinical Reporting','Consultant Pathologist','RPT-HISTO','Histopathology Report','DESCRIPTIVE',1),(7,'2026-12-03 10:30:32.435791','SYSTEM','2026-12-03 10:30:32.435791','SYSTEM',_binary '','Results correlate clinically. Partial reproduction is not valid.','Central Diagnostic Laboratory — Accredited Clinical Reporting','Consultant Pathologist','RPT-CYTO','Cytology Report','DESCRIPTIVE',1),(8,'2026-12-03 10:30:32.444747','SYSTEM','2026-12-03 10:30:32.444747','SYSTEM',_binary '','Results correlate clinically. Partial reproduction is not valid.','Central Diagnostic Laboratory — Accredited Clinical Reporting','Consultant Pathologist','RPT-BB','Blood Bank Report','PARAMETER',1),(9,'2026-12-03 10:30:32.455597','SYSTEM','2026-12-03 10:30:32.455597','SYSTEM',_binary '','Results correlate clinically. Partial reproduction is not valid.','Central Diagnostic Laboratory — Accredited Clinical Reporting','Consultant Pathologist','RPT-GENERIC','Generic Lab Report','GENERIC',1);
/*!40000 ALTER TABLE `lab_report_template` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `lab_result_value`
--

DROP TABLE IF EXISTS `lab_result_value`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lab_result_value` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `abnormal_flag` varchar(24) DEFAULT NULL,
  `allowed_options_snapshot` varchar(500) DEFAULT NULL,
  `critical_high_snapshot` decimal(12,4) DEFAULT NULL,
  `critical_low_snapshot` decimal(12,4) DEFAULT NULL,
  `data_type_snapshot` varchar(24) NOT NULL,
  `display_order` int NOT NULL,
  `group_header_snapshot` varchar(100) DEFAULT NULL,
  `normal_high_snapshot` decimal(12,4) DEFAULT NULL,
  `normal_low_snapshot` decimal(12,4) DEFAULT NULL,
  `parameter_code_snapshot` varchar(40) DEFAULT NULL,
  `parameter_id` bigint DEFAULT NULL,
  `parameter_name_snapshot` varchar(140) NOT NULL,
  `reference_range_snapshot` varchar(160) DEFAULT NULL,
  `remarks` varchar(300) DEFAULT NULL,
  `result_value` varchar(500) DEFAULT NULL,
  `unit_snapshot` varchar(48) DEFAULT NULL,
  `lab_order_test_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_lab_rv_ot_order` (`lab_order_test_id`,`display_order`),
  CONSTRAINT `fk_lab_rv_ot` FOREIGN KEY (`lab_order_test_id`) REFERENCES `lab_order_test` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=41 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `lab_result_value`
--

LOCK TABLES `lab_result_value` WRITE;
/*!40000 ALTER TABLE `lab_result_value` DISABLE KEYS */;
INSERT INTO `lab_result_value` VALUES (1,'2026-12-05 18:03:55.948058','admin','2026-12-05 18:03:55.948058','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',1,'Blood Counts',15.5000,12.0000,'CBC-HB',1,'Hemoglobin','12.0 - 15.5 g/dL',NULL,'13.87','g/dL',1),(2,'2026-12-05 18:03:55.982279','admin','2026-12-05 18:03:55.982279','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',2,'Blood Counts',11000.0000,4000.0000,'CBC-WBC',2,'Total WBC Count','4000 - 11000 cells/µL',NULL,'6663','cells/µL',1),(3,'2026-12-05 18:03:55.985522','admin','2026-12-05 18:03:55.985522','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',3,'Blood Counts',5.1000,4.1000,'CBC-RBC',3,'RBC Count','4.1 - 5.1 million/µL',NULL,'4.37','million/µL',1),(4,'2026-12-05 18:03:55.989738','admin','2026-12-05 18:03:55.989738','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',4,'Blood Counts',450000.0000,150000.0000,'CBC-PLT',4,'Platelet Count','150000 - 450000 cells/µL',NULL,'299262','cells/µL',1),(5,'2026-12-05 18:03:55.993542','admin','2026-12-05 18:03:55.993542','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',5,'RBC Indices',46.0000,36.0000,'CBC-HCT',5,'Hematocrit','36.0 - 46.0 %',NULL,'42.2','%',1),(6,'2026-12-05 18:03:55.996781','admin','2026-12-05 18:03:55.996781','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',6,'RBC Indices',100.0000,80.0000,'CBC-MCV',6,'MCV','80.0 - 100.0 fL',NULL,'94.3','fL',1),(7,'2026-12-05 18:03:56.000042','admin','2026-12-05 18:03:56.000042','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',7,'RBC Indices',32.0000,27.0000,'CBC-MCH',7,'MCH','27.0 - 32.0 pg',NULL,'30.9','pg',1),(8,'2026-12-05 18:03:56.004187','admin','2026-12-05 18:03:56.004187','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',8,'RBC Indices',36.0000,32.0000,'CBC-MCHC',8,'MCHC','32.0 - 36.0 g/dL',NULL,'34.21','g/dL',1),(9,'2026-12-05 18:03:56.213149','admin','2026-12-05 18:03:56.213149','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',1,'Blood Counts',15.5000,12.0000,'CBC-HB',1,'Hemoglobin','12.0 - 15.5 g/dL',NULL,'13.96','g/dL',4),(10,'2026-12-05 18:03:56.216575','admin','2026-12-05 18:03:56.216575','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',2,'Blood Counts',11000.0000,4000.0000,'CBC-WBC',2,'Total WBC Count','4000 - 11000 cells/µL',NULL,'6177','cells/µL',4),(11,'2026-12-05 18:03:56.220019','admin','2026-12-05 18:03:56.220019','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',3,'Blood Counts',5.1000,4.1000,'CBC-RBC',3,'RBC Count','4.1 - 5.1 million/µL',NULL,'4.57','million/µL',4),(12,'2026-12-05 18:03:56.223211','admin','2026-12-05 18:03:56.223211','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',4,'Blood Counts',450000.0000,150000.0000,'CBC-PLT',4,'Platelet Count','150000 - 450000 cells/µL',NULL,'208738','cells/µL',4),(13,'2026-12-05 18:03:56.227359','admin','2026-12-05 18:03:56.227359','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',5,'RBC Indices',46.0000,36.0000,'CBC-HCT',5,'Hematocrit','36.0 - 46.0 %',NULL,'42.9','%',4),(14,'2026-12-05 18:03:56.231183','admin','2026-12-05 18:03:56.231183','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',6,'RBC Indices',100.0000,80.0000,'CBC-MCV',6,'MCV','80.0 - 100.0 fL',NULL,'85.5','fL',4),(15,'2026-12-05 18:03:56.236001','admin','2026-12-05 18:03:56.236001','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',7,'RBC Indices',32.0000,27.0000,'CBC-MCH',7,'MCH','27.0 - 32.0 pg',NULL,'29.5','pg',4),(16,'2026-12-05 18:03:56.240204','admin','2026-12-05 18:03:56.240204','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',8,'RBC Indices',36.0000,32.0000,'CBC-MCHC',8,'MCHC','32.0 - 36.0 g/dL',NULL,'34.13','g/dL',4),(17,'2026-12-05 18:03:56.412644','admin','2026-12-05 18:03:56.412644','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',1,'Blood Counts',15.5000,12.0000,'CBC-HB',1,'Hemoglobin','12.0 - 15.5 g/dL',NULL,'14.16','g/dL',7),(18,'2026-12-05 18:03:56.417053','admin','2026-12-05 18:03:56.417053','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',2,'Blood Counts',11000.0000,4000.0000,'CBC-WBC',2,'Total WBC Count','4000 - 11000 cells/µL',NULL,'8517','cells/µL',7),(19,'2026-12-05 18:03:56.422119','admin','2026-12-05 18:03:56.422119','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',3,'Blood Counts',5.1000,4.1000,'CBC-RBC',3,'RBC Count','4.1 - 5.1 million/µL',NULL,'4.33','million/µL',7),(20,'2026-12-05 18:03:56.427818','admin','2026-12-05 18:03:56.427818','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',4,'Blood Counts',450000.0000,150000.0000,'CBC-PLT',4,'Platelet Count','150000 - 450000 cells/µL',NULL,'363367','cells/µL',7),(21,'2026-12-05 18:03:56.432933','admin','2026-12-05 18:03:56.432933','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',5,'RBC Indices',46.0000,36.0000,'CBC-HCT',5,'Hematocrit','36.0 - 46.0 %',NULL,'43.4','%',7),(22,'2026-12-05 18:03:56.437407','admin','2026-12-05 18:03:56.437407','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',6,'RBC Indices',100.0000,80.0000,'CBC-MCV',6,'MCV','80.0 - 100.0 fL',NULL,'91.1','fL',7),(23,'2026-12-05 18:03:56.441322','admin','2026-12-05 18:03:56.441322','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',7,'RBC Indices',32.0000,27.0000,'CBC-MCH',7,'MCH','27.0 - 32.0 pg',NULL,'29.9','pg',7),(24,'2026-12-05 18:03:56.445789','admin','2026-12-05 18:03:56.445789','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',8,'RBC Indices',36.0000,32.0000,'CBC-MCHC',8,'MCHC','32.0 - 36.0 g/dL',NULL,'33.3','g/dL',7),(25,'2026-12-05 18:03:56.694119','admin','2026-12-05 18:03:56.694119','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',1,'Blood Counts',15.5000,12.0000,'CBC-HB',1,'Hemoglobin','12.0 - 15.5 g/dL',NULL,'13.72','g/dL',10),(26,'2026-12-05 18:03:56.698349','admin','2026-12-05 18:03:56.698349','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',2,'Blood Counts',11000.0000,4000.0000,'CBC-WBC',2,'Total WBC Count','4000 - 11000 cells/µL',NULL,'6001','cells/µL',10),(27,'2026-12-05 18:03:56.702105','admin','2026-12-05 18:03:56.702105','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',3,'Blood Counts',5.1000,4.1000,'CBC-RBC',3,'RBC Count','4.1 - 5.1 million/µL',NULL,'4.87','million/µL',10),(28,'2026-12-05 18:03:56.707112','admin','2026-12-05 18:03:56.707112','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',4,'Blood Counts',450000.0000,150000.0000,'CBC-PLT',4,'Platelet Count','150000 - 450000 cells/µL',NULL,'299389','cells/µL',10),(29,'2026-12-05 18:03:56.712466','admin','2026-12-05 18:03:56.712466','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',5,'RBC Indices',46.0000,36.0000,'CBC-HCT',5,'Hematocrit','36.0 - 46.0 %',NULL,'41.4','%',10),(30,'2026-12-05 18:03:56.717063','admin','2026-12-05 18:03:56.717063','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',6,'RBC Indices',100.0000,80.0000,'CBC-MCV',6,'MCV','80.0 - 100.0 fL',NULL,'83.8','fL',10),(31,'2026-12-05 18:03:56.722848','admin','2026-12-05 18:03:56.722848','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',7,'RBC Indices',32.0000,27.0000,'CBC-MCH',7,'MCH','27.0 - 32.0 pg',NULL,'30.9','pg',10),(32,'2026-12-05 18:03:56.730047','admin','2026-12-05 18:03:56.730047','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',8,'RBC Indices',36.0000,32.0000,'CBC-MCHC',8,'MCHC','32.0 - 36.0 g/dL',NULL,'32.98','g/dL',10),(33,'2026-12-05 18:03:56.941554','admin','2026-12-05 18:03:56.941554','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',1,'Blood Counts',15.5000,12.0000,'CBC-HB',1,'Hemoglobin','12.0 - 15.5 g/dL',NULL,'14.12','g/dL',13),(34,'2026-12-05 18:03:56.947595','admin','2026-12-05 18:03:56.947595','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',2,'Blood Counts',11000.0000,4000.0000,'CBC-WBC',2,'Total WBC Count','4000 - 11000 cells/µL',NULL,'8444','cells/µL',13),(35,'2026-12-05 18:03:56.954825','admin','2026-12-05 18:03:56.954825','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',3,'Blood Counts',5.1000,4.1000,'CBC-RBC',3,'RBC Count','4.1 - 5.1 million/µL',NULL,'4.33','million/µL',13),(36,'2026-12-05 18:03:56.963056','admin','2026-12-05 18:03:56.963056','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',4,'Blood Counts',450000.0000,150000.0000,'CBC-PLT',4,'Platelet Count','150000 - 450000 cells/µL',NULL,'338595','cells/µL',13),(37,'2026-12-05 18:03:56.969053','admin','2026-12-05 18:03:56.969053','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',5,'RBC Indices',46.0000,36.0000,'CBC-HCT',5,'Hematocrit','36.0 - 46.0 %',NULL,'44','%',13),(38,'2026-12-05 18:03:56.978646','admin','2026-12-05 18:03:56.978646','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',6,'RBC Indices',100.0000,80.0000,'CBC-MCV',6,'MCV','80.0 - 100.0 fL',NULL,'94.2','fL',13),(39,'2026-12-05 18:03:56.985326','admin','2026-12-05 18:03:56.985326','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',7,'RBC Indices',32.0000,27.0000,'CBC-MCH',7,'MCH','27.0 - 32.0 pg',NULL,'30.3','pg',13),(40,'2026-12-05 18:03:56.994304','admin','2026-12-05 18:03:56.994304','admin','NORMAL',NULL,NULL,NULL,'NUMERIC',8,'RBC Indices',36.0000,32.0000,'CBC-MCHC',8,'MCHC','32.0 - 36.0 g/dL',NULL,'35.25','g/dL',13);
/*!40000 ALTER TABLE `lab_result_value` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `lab_sample_type`
--

DROP TABLE IF EXISTS `lab_sample_type`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lab_sample_type` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `container_name` varchar(120) DEFAULT NULL,
  `description` varchar(500) DEFAULT NULL,
  `sample_code` varchar(32) NOT NULL,
  `sample_name` varchar(120) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_lab_sample_code` (`sample_code`),
  KEY `idx_lab_sample_name` (`sample_name`),
  KEY `idx_lab_sample_active` (`active`)
) ENGINE=InnoDB AUTO_INCREMENT=14 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `lab_sample_type`
--

LOCK TABLES `lab_sample_type` WRITE;
/*!40000 ALTER TABLE `lab_sample_type` DISABLE KEYS */;
INSERT INTO `lab_sample_type` VALUES (1,'2026-12-03 10:30:31.851896','SYSTEM','2026-12-03 10:30:31.851896','SYSTEM',_binary '','Lavender Cap Tube',NULL,'WB-EDTA','Whole Blood - EDTA'),(2,'2026-12-03 10:30:31.859330','SYSTEM','2026-12-03 10:30:31.859330','SYSTEM',_binary '','Grey Cap Tube',NULL,'WB-NAF','Whole Blood - Fluoride'),(3,'2026-12-03 10:30:31.868481','SYSTEM','2026-12-03 10:30:31.868481','SYSTEM',_binary '','Red / Yellow Cap Tube',NULL,'SERUM','Serum'),(4,'2026-12-03 10:30:31.876640','SYSTEM','2026-12-03 10:30:31.876640','SYSTEM',_binary '','Appropriate Anticoagulant Tube',NULL,'PLASMA','Plasma'),(5,'2026-12-03 10:30:31.884067','SYSTEM','2026-12-03 10:30:31.884067','SYSTEM',_binary '','Urine Container',NULL,'URINE','Urine'),(6,'2026-12-03 10:30:31.891155','SYSTEM','2026-12-03 10:30:31.891155','SYSTEM',_binary '','Stool Container',NULL,'STOOL','Stool'),(7,'2026-12-03 10:30:31.899458','SYSTEM','2026-12-03 10:30:31.899458','SYSTEM',_binary '','Sterile Container',NULL,'SPUTUM','Sputum'),(8,'2026-12-03 10:30:31.908427','SYSTEM','2026-12-03 10:30:31.908427','SYSTEM',_binary '','Transport Medium',NULL,'SWAB','Swab'),(9,'2026-12-03 10:30:31.916749','SYSTEM','2026-12-03 10:30:31.916749','SYSTEM',_binary '','Sterile Container',NULL,'CSF','Cerebrospinal Fluid'),(10,'2026-12-03 10:30:31.923789','SYSTEM','2026-12-03 10:30:31.923789','SYSTEM',_binary '','Appropriate Specimen Container',NULL,'TISSUE','Tissue / Biopsy'),(11,'2026-12-03 10:30:31.931018','SYSTEM','2026-12-03 10:30:31.931018','SYSTEM',_binary '','Slides / Specimen Container',NULL,'FNAC','FNAC Material'),(12,'2026-12-03 10:30:31.939916','SYSTEM','2026-12-03 10:30:31.939916','SYSTEM',_binary '','Sterile Container',NULL,'SEMEN','Semen'),(13,'2026-12-03 10:30:31.947340','SYSTEM','2026-12-03 10:30:31.947340','SYSTEM',_binary '','Blood Collection Bag',NULL,'BLOOD-DONOR','Donor Blood');
/*!40000 ALTER TABLE `lab_sample_type` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `lab_test`
--

DROP TABLE IF EXISTS `lab_test`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lab_test` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `outsourced` bit(1) NOT NULL,
  `tat_hours` int NOT NULL,
  `test_category` varchar(80) DEFAULT NULL,
  `test_code` varchar(32) NOT NULL,
  `test_name` varchar(160) NOT NULL,
  `test_price` decimal(10,2) NOT NULL,
  `test_type` varchar(32) NOT NULL,
  `default_sample_type_id` bigint DEFAULT NULL,
  `department_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_lab_test_code` (`test_code`),
  KEY `idx_lab_test_name` (`test_name`),
  KEY `idx_lab_test_dept` (`department_id`),
  KEY `idx_lab_test_active` (`active`),
  KEY `fk_lab_test_default_sample` (`default_sample_type_id`),
  CONSTRAINT `fk_lab_test_default_sample` FOREIGN KEY (`default_sample_type_id`) REFERENCES `lab_sample_type` (`id`),
  CONSTRAINT `fk_lab_test_dept` FOREIGN KEY (`department_id`) REFERENCES `lab_department` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=20 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `lab_test`
--

LOCK TABLES `lab_test` WRITE;
/*!40000 ALTER TABLE `lab_test` DISABLE KEYS */;
INSERT INTO `lab_test` VALUES (1,'2026-12-03 10:30:31.959871','SYSTEM','2026-12-03 10:30:31.959871','SYSTEM',_binary '',_binary '\0',2,'Routine','HEM001','Complete Blood Count (CBC)',350.00,'MULTI_PARAMETER',1,1),(2,'2026-12-03 10:30:31.972888','SYSTEM','2026-12-03 10:30:31.972888','SYSTEM',_binary '',_binary '\0',1,'Routine','HEM002','Hemoglobin',120.00,'SINGLE',1,1),(3,'2026-12-03 10:30:31.985865','SYSTEM','2026-12-03 10:30:31.985865','SYSTEM',_binary '',_binary '\0',2,'Routine','HEM003','ESR',100.00,'SINGLE',1,1),(4,'2026-12-03 10:30:31.999558','SYSTEM','2026-12-03 10:30:31.999558','SYSTEM',_binary '',_binary '\0',4,'Panel','BIO001','Liver Function Test (LFT)',600.00,'MULTI_PARAMETER',3,2),(5,'2026-12-03 10:30:32.013677','SYSTEM','2026-12-03 10:30:32.013677','SYSTEM',_binary '',_binary '\0',4,'Panel','BIO002','Kidney Function Test (KFT)',550.00,'MULTI_PARAMETER',3,2),(6,'2026-12-03 10:30:32.026944','SYSTEM','2026-12-03 10:30:32.026944','SYSTEM',_binary '',_binary '\0',4,'Panel','BIO003','Lipid Profile',500.00,'MULTI_PARAMETER',3,2),(7,'2026-12-03 10:30:32.037959','SYSTEM','2026-12-03 10:30:32.037959','SYSTEM',_binary '',_binary '\0',1,'Routine','BIO004','Blood Glucose',80.00,'SINGLE',2,2),(8,'2026-12-03 10:30:32.048932','SYSTEM','2026-12-03 10:30:32.048932','SYSTEM',_binary '',_binary '\0',2,'Routine','CPH001','Urine Routine Examination',150.00,'MULTI_PARAMETER',5,3),(9,'2026-12-03 10:30:32.062933','SYSTEM','2026-12-03 10:30:32.062933','SYSTEM',_binary '',_binary '\0',2,'Routine','CPH002','Stool Routine Examination',150.00,'MULTI_PARAMETER',6,3),(10,'2026-12-03 10:30:32.074932','SYSTEM','2026-12-03 10:30:32.074932','SYSTEM',_binary '',_binary '\0',48,'Culture','MIC001','Urine Culture & Sensitivity',750.00,'CULTURE',5,4),(11,'2026-12-03 10:30:32.085933','SYSTEM','2026-12-03 10:30:32.085933','SYSTEM',_binary '',_binary '\0',48,'Culture','MIC002','Sputum Culture',800.00,'CULTURE',7,4),(12,'2026-12-03 10:30:32.101382','SYSTEM','2026-12-03 10:30:32.101382','SYSTEM',_binary '',_binary '\0',3,'Serology','SER001','Dengue Profile',900.00,'MULTI_PARAMETER',3,5),(13,'2026-12-03 10:30:32.116187','SYSTEM','2026-12-03 10:30:32.116187','SYSTEM',_binary '',_binary '\0',2,'Serology','SER002','Widal Test',250.00,'MULTI_PARAMETER',3,5),(14,'2026-12-03 10:30:32.127480','SYSTEM','2026-12-03 10:30:32.127480','SYSTEM',_binary '',_binary '\0',2,'Screening','SER003','HBsAg',300.00,'SINGLE',3,5),(15,'2026-12-03 10:30:32.140484','SYSTEM','2026-12-03 10:30:32.140484','SYSTEM',_binary '',_binary '\0',72,'Pathology','HIS001','Histopathology - Biopsy',1500.00,'DESCRIPTIVE',10,6),(16,'2026-12-03 10:30:32.151794','SYSTEM','2026-12-03 10:30:32.151794','SYSTEM',_binary '',_binary '\0',24,'Pathology','CYP001','FNAC Examination',950.00,'DESCRIPTIVE',11,7),(17,'2026-12-03 10:30:32.163502','SYSTEM','2026-12-03 10:30:32.163502','SYSTEM',_binary '',_binary '\0',1,'Immunohematology','BBK001','Blood Grouping',150.00,'SINGLE',1,8),(18,'2026-12-03 10:30:32.174949','SYSTEM','2026-12-03 10:30:32.174949','SYSTEM',_binary '',_binary '\0',2,'Immunohematology','BBK002','Cross Matching',450.00,'SINGLE',13,8),(19,'2026-12-03 10:30:32.186974','SYSTEM','2026-12-03 10:30:32.186974','SYSTEM',_binary '\0',_binary '\0',12,'Molecular','MOL001','PCR Test',1800.00,'SINGLE',8,9);
/*!40000 ALTER TABLE `lab_test` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `lab_test_parameter`
--

DROP TABLE IF EXISTS `lab_test_parameter`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lab_test_parameter` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `allowed_options` varchar(500) DEFAULT NULL,
  `data_type` varchar(24) NOT NULL,
  `decimal_places` int DEFAULT NULL,
  `display_order` int NOT NULL,
  `group_header` varchar(100) DEFAULT NULL,
  `parameter_code` varchar(40) NOT NULL,
  `parameter_name` varchar(140) NOT NULL,
  `required` bit(1) NOT NULL,
  `unit` varchar(48) DEFAULT NULL,
  `test_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_lab_param_code` (`test_id`,`parameter_code`),
  KEY `idx_lab_param_test_order` (`test_id`,`display_order`),
  CONSTRAINT `fk_lab_param_test` FOREIGN KEY (`test_id`) REFERENCES `lab_test` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `lab_test_parameter`
--

LOCK TABLES `lab_test_parameter` WRITE;
/*!40000 ALTER TABLE `lab_test_parameter` DISABLE KEYS */;
INSERT INTO `lab_test_parameter` VALUES (1,'2026-12-03 10:30:32.219379','SYSTEM','2026-12-03 10:30:32.219379','SYSTEM',_binary '',NULL,'NUMERIC',1,1,'Blood Counts','CBC-HB','Hemoglobin',_binary '','g/dL',1),(2,'2026-12-03 10:30:32.235214','SYSTEM','2026-12-03 10:30:32.235214','SYSTEM',_binary '',NULL,'NUMERIC',0,2,'Blood Counts','CBC-WBC','Total WBC Count',_binary '','cells/µL',1),(3,'2026-12-03 10:30:32.242500','SYSTEM','2026-12-03 10:30:32.242500','SYSTEM',_binary '',NULL,'NUMERIC',1,3,'Blood Counts','CBC-RBC','RBC Count',_binary '','million/µL',1),(4,'2026-12-03 10:30:32.254344','SYSTEM','2026-12-03 10:30:32.254344','SYSTEM',_binary '',NULL,'NUMERIC',0,4,'Blood Counts','CBC-PLT','Platelet Count',_binary '','cells/µL',1),(5,'2026-12-03 10:30:32.262791','SYSTEM','2026-12-03 10:30:32.262791','SYSTEM',_binary '',NULL,'NUMERIC',1,5,'RBC Indices','CBC-HCT','Hematocrit',_binary '','%',1),(6,'2026-12-03 10:30:32.274222','SYSTEM','2026-12-03 10:30:32.274222','SYSTEM',_binary '',NULL,'NUMERIC',1,6,'RBC Indices','CBC-MCV','MCV',_binary '','fL',1),(7,'2026-12-03 10:30:32.282017','SYSTEM','2026-12-03 10:30:32.282017','SYSTEM',_binary '',NULL,'NUMERIC',1,7,'RBC Indices','CBC-MCH','MCH',_binary '','pg',1),(8,'2026-12-03 10:30:32.289292','SYSTEM','2026-12-03 10:30:32.289292','SYSTEM',_binary '',NULL,'NUMERIC',1,8,'RBC Indices','CBC-MCHC','MCHC',_binary '','g/dL',1),(9,'2026-12-03 10:30:32.304104','SYSTEM','2026-12-03 10:30:32.304104','SYSTEM',_binary '',NULL,'NUMERIC',1,1,NULL,'LFT-TBIL','Total Bilirubin',_binary '','mg/dL',4),(10,'2026-12-03 10:30:32.318897','SYSTEM','2026-12-03 10:30:32.318897','SYSTEM',_binary '',NULL,'NUMERIC',1,2,NULL,'LFT-SGOT','SGOT (AST)',_binary '','U/L',4),(11,'2026-12-03 10:30:32.330838','SYSTEM','2026-12-03 10:30:32.330838','SYSTEM',_binary '',NULL,'NUMERIC',1,3,NULL,'LFT-SGPT','SGPT (ALT)',_binary '','U/L',4),(12,'2026-12-03 10:30:32.346946','SYSTEM','2026-12-03 10:30:32.346946','SYSTEM',_binary '','Pale Yellow,Yellow,Amber,Reddish','DROPDOWN',2,1,'Physical Examination','URN-COL','Color',_binary '',NULL,8),(13,'2026-12-03 10:30:32.351354','SYSTEM','2026-12-03 10:30:32.351354','SYSTEM',_binary '','Nil,Trace,1+,2+,3+','DROPDOWN',2,2,'Chemical Examination','URN-PRO','Urine Protein',_binary '',NULL,8),(14,'2026-12-03 10:30:32.357752','SYSTEM','2026-12-03 10:30:32.357752','SYSTEM',_binary '','Nil,Trace,1+,2+,3+','DROPDOWN',2,3,'Chemical Examination','URN-SUG','Urine Sugar',_binary '',NULL,8);
/*!40000 ALTER TABLE `lab_test_parameter` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `lab_test_report_mapping`
--

DROP TABLE IF EXISTS `lab_test_report_mapping`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lab_test_report_mapping` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `default_mapping` bit(1) NOT NULL,
  `template_id` bigint NOT NULL,
  `test_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_lab_test_template` (`test_id`,`template_id`),
  KEY `idx_lab_trm_test` (`test_id`),
  KEY `fk_lab_trm_template` (`template_id`),
  CONSTRAINT `fk_lab_trm_template` FOREIGN KEY (`template_id`) REFERENCES `lab_report_template` (`id`),
  CONSTRAINT `fk_lab_trm_test` FOREIGN KEY (`test_id`) REFERENCES `lab_test` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `lab_test_report_mapping`
--

LOCK TABLES `lab_test_report_mapping` WRITE;
/*!40000 ALTER TABLE `lab_test_report_mapping` DISABLE KEYS */;
INSERT INTO `lab_test_report_mapping` VALUES (1,'2026-12-03 10:30:32.465347','SYSTEM','2026-12-03 10:30:32.465347','SYSTEM',_binary '',_binary '',3,8),(2,'2026-12-03 10:30:32.495379','SYSTEM','2026-12-03 10:30:32.495379','SYSTEM',_binary '',_binary '',7,16),(3,'2026-12-03 10:30:32.508618','SYSTEM','2026-12-03 10:30:32.508618','SYSTEM',_binary '',_binary '',8,17),(4,'2026-12-03 10:30:32.521692','SYSTEM','2026-12-03 10:30:32.521692','SYSTEM',_binary '',_binary '',2,4),(5,'2026-12-03 10:30:32.545577','SYSTEM','2026-12-03 10:30:32.545577','SYSTEM',_binary '',_binary '',2,5),(6,'2026-12-03 10:30:32.560490','SYSTEM','2026-12-03 10:30:32.560490','SYSTEM',_binary '',_binary '',4,10),(7,'2026-12-03 10:30:32.574698','SYSTEM','2026-12-03 10:30:32.574698','SYSTEM',_binary '',_binary '',6,15),(8,'2026-12-03 10:30:32.589601','SYSTEM','2026-12-03 10:30:32.589601','SYSTEM',_binary '',_binary '',1,1);
/*!40000 ALTER TABLE `lab_test_report_mapping` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `lab_test_sample_mapping`
--

DROP TABLE IF EXISTS `lab_test_sample_mapping`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lab_test_sample_mapping` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `default_sample` bit(1) NOT NULL,
  `sample_type_id` bigint NOT NULL,
  `test_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_lab_test_sample` (`test_id`,`sample_type_id`),
  KEY `idx_lab_tsm_test` (`test_id`),
  KEY `idx_lab_tsm_sample` (`sample_type_id`),
  CONSTRAINT `fk_lab_tsm_sample` FOREIGN KEY (`sample_type_id`) REFERENCES `lab_sample_type` (`id`),
  CONSTRAINT `fk_lab_tsm_test` FOREIGN KEY (`test_id`) REFERENCES `lab_test` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=20 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `lab_test_sample_mapping`
--

LOCK TABLES `lab_test_sample_mapping` WRITE;
/*!40000 ALTER TABLE `lab_test_sample_mapping` DISABLE KEYS */;
INSERT INTO `lab_test_sample_mapping` VALUES (1,'2026-12-03 10:30:31.964792','SYSTEM','2026-12-03 10:30:31.964792','SYSTEM',_binary '',_binary '',1,1),(2,'2026-12-03 10:30:31.977594','SYSTEM','2026-12-03 10:30:31.977594','SYSTEM',_binary '',_binary '',1,2),(3,'2026-12-03 10:30:31.990475','SYSTEM','2026-12-03 10:30:31.990475','SYSTEM',_binary '',_binary '',1,3),(4,'2026-12-03 10:30:32.004262','SYSTEM','2026-12-03 10:30:32.004262','SYSTEM',_binary '',_binary '',3,4),(5,'2026-12-03 10:30:32.017532','SYSTEM','2026-12-03 10:30:32.017532','SYSTEM',_binary '',_binary '',3,5),(6,'2026-12-03 10:30:32.030189','SYSTEM','2026-12-03 10:30:32.030189','SYSTEM',_binary '',_binary '',3,6),(7,'2026-12-03 10:30:32.041337','SYSTEM','2026-12-03 10:30:32.041337','SYSTEM',_binary '',_binary '',2,7),(8,'2026-12-03 10:30:32.052935','SYSTEM','2026-12-03 10:30:32.052935','SYSTEM',_binary '',_binary '',5,8),(9,'2026-12-03 10:30:32.065933','SYSTEM','2026-12-03 10:30:32.065933','SYSTEM',_binary '',_binary '',6,9),(10,'2026-12-03 10:30:32.078935','SYSTEM','2026-12-03 10:30:32.078935','SYSTEM',_binary '',_binary '',5,10),(11,'2026-12-03 10:30:32.090266','SYSTEM','2026-12-03 10:30:32.090266','SYSTEM',_binary '',_binary '',7,11),(12,'2026-12-03 10:30:32.106916','SYSTEM','2026-12-03 10:30:32.106916','SYSTEM',_binary '',_binary '',3,12),(13,'2026-12-03 10:30:32.119437','SYSTEM','2026-12-03 10:30:32.119437','SYSTEM',_binary '',_binary '',3,13),(14,'2026-12-03 10:30:32.131207','SYSTEM','2026-12-03 10:30:32.131207','SYSTEM',_binary '',_binary '',3,14),(15,'2026-12-03 10:30:32.143514','SYSTEM','2026-12-03 10:30:32.143514','SYSTEM',_binary '',_binary '',10,15),(16,'2026-12-03 10:30:32.155659','SYSTEM','2026-12-03 10:30:32.155659','SYSTEM',_binary '',_binary '',11,16),(17,'2026-12-03 10:30:32.167359','SYSTEM','2026-12-03 10:30:32.167359','SYSTEM',_binary '',_binary '',1,17),(18,'2026-12-03 10:30:32.178288','SYSTEM','2026-12-03 10:30:32.178288','SYSTEM',_binary '',_binary '',13,18),(19,'2026-12-03 10:30:32.189729','SYSTEM','2026-12-03 10:30:32.189729','SYSTEM',_binary '',_binary '',8,19);
/*!40000 ALTER TABLE `lab_test_sample_mapping` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `nursing_care_plans`
--

DROP TABLE IF EXISTS `nursing_care_plans`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nursing_care_plans` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `created_by_nurse` varchar(80) DEFAULT NULL,
  `expected_goal` varchar(1000) DEFAULT NULL,
  `interventions` varchar(2000) DEFAULT NULL,
  `ipid` varchar(32) NOT NULL,
  `nursing_diagnosis` varchar(500) NOT NULL,
  `plan_code` varchar(32) NOT NULL,
  `pmrn` varchar(32) NOT NULL,
  `priority` varchar(20) NOT NULL,
  `status` varchar(24) NOT NULL,
  `target_date` date DEFAULT NULL,
  `ip_admission_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ncp_code` (`plan_code`),
  KEY `idx_ncp_admission` (`ip_admission_id`),
  KEY `idx_ncp_ipid` (`ipid`),
  KEY `idx_ncp_status` (`status`),
  CONSTRAINT `fk_ncp_admission` FOREIGN KEY (`ip_admission_id`) REFERENCES `ip_admissions` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `nursing_care_plans`
--

LOCK TABLES `nursing_care_plans` WRITE;
/*!40000 ALTER TABLE `nursing_care_plans` DISABLE KEYS */;
/*!40000 ALTER TABLE `nursing_care_plans` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `nursing_care_tasks`
--

DROP TABLE IF EXISTS `nursing_care_tasks`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nursing_care_tasks` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `assigned_nurse` varchar(80) DEFAULT NULL,
  `completed_at` datetime(6) DEFAULT NULL,
  `completed_by` varchar(80) DEFAULT NULL,
  `completion_notes` varchar(600) DEFAULT NULL,
  `due_at` datetime(6) NOT NULL,
  `frequency` varchar(20) DEFAULT NULL,
  `instructions` varchar(1000) DEFAULT NULL,
  `ipid` varchar(32) NOT NULL,
  `priority` varchar(20) NOT NULL,
  `status` varchar(24) NOT NULL,
  `task_category` varchar(32) NOT NULL,
  `title` varchar(200) NOT NULL,
  `care_plan_id` bigint DEFAULT NULL,
  `ip_admission_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_nct_admission` (`ip_admission_id`),
  KEY `idx_nct_ipid` (`ipid`),
  KEY `idx_nct_status` (`status`),
  KEY `idx_nct_due` (`due_at`),
  KEY `fk_nct_care_plan` (`care_plan_id`),
  CONSTRAINT `fk_nct_admission` FOREIGN KEY (`ip_admission_id`) REFERENCES `ip_admissions` (`id`),
  CONSTRAINT `fk_nct_care_plan` FOREIGN KEY (`care_plan_id`) REFERENCES `nursing_care_plans` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `nursing_care_tasks`
--

LOCK TABLES `nursing_care_tasks` WRITE;
/*!40000 ALTER TABLE `nursing_care_tasks` DISABLE KEYS */;
/*!40000 ALTER TABLE `nursing_care_tasks` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `nursing_handover_items`
--

DROP TABLE IF EXISTS `nursing_handover_items`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nursing_handover_items` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `active_diet_summary` varchar(200) DEFAULT NULL,
  `assessment` varchar(600) DEFAULT NULL,
  `background` varchar(600) DEFAULT NULL,
  `bed_number` varchar(32) DEFAULT NULL,
  `doctor` varchar(120) DEFAULT NULL,
  `due_meds_count` int NOT NULL,
  `ipid` varchar(32) NOT NULL,
  `latest_vitals_summary` varchar(300) DEFAULT NULL,
  `patient_name` varchar(160) DEFAULT NULL,
  `pending_tasks_count` int NOT NULL,
  `recommendation` varchar(600) DEFAULT NULL,
  `situation` varchar(600) DEFAULT NULL,
  `handover_id` bigint NOT NULL,
  `ip_admission_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_nhi_handover` (`handover_id`),
  KEY `idx_nhi_ipid` (`ipid`),
  KEY `fk_nhi_admission` (`ip_admission_id`),
  CONSTRAINT `fk_nhi_admission` FOREIGN KEY (`ip_admission_id`) REFERENCES `ip_admissions` (`id`),
  CONSTRAINT `fk_nhi_handover` FOREIGN KEY (`handover_id`) REFERENCES `nursing_shift_handovers` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `nursing_handover_items`
--

LOCK TABLES `nursing_handover_items` WRITE;
/*!40000 ALTER TABLE `nursing_handover_items` DISABLE KEYS */;
/*!40000 ALTER TABLE `nursing_handover_items` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `nursing_mar_logs`
--

DROP TABLE IF EXISTS `nursing_mar_logs`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nursing_mar_logs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `action_status` varchar(20) NOT NULL,
  `administered_at` datetime(6) DEFAULT NULL,
  `administered_by` varchar(80) DEFAULT NULL,
  `dose_given` varchar(80) DEFAULT NULL,
  `ipid` varchar(32) NOT NULL,
  `notes` varchar(500) DEFAULT NULL,
  `prn` bit(1) NOT NULL,
  `scheduled_date` date NOT NULL,
  `scheduled_time_label` varchar(24) NOT NULL,
  `ip_admission_id` bigint NOT NULL,
  `medication_order_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_mar_order` (`medication_order_id`),
  KEY `idx_mar_ipid_date` (`ipid`,`scheduled_date`),
  KEY `idx_mar_status` (`action_status`),
  KEY `fk_mar_admission` (`ip_admission_id`),
  CONSTRAINT `fk_mar_admission` FOREIGN KEY (`ip_admission_id`) REFERENCES `ip_admissions` (`id`),
  CONSTRAINT `fk_mar_med_order` FOREIGN KEY (`medication_order_id`) REFERENCES `nursing_medication_orders` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `nursing_mar_logs`
--

LOCK TABLES `nursing_mar_logs` WRITE;
/*!40000 ALTER TABLE `nursing_mar_logs` DISABLE KEYS */;
/*!40000 ALTER TABLE `nursing_mar_logs` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `nursing_medication_orders`
--

DROP TABLE IF EXISTS `nursing_medication_orders`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nursing_medication_orders` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `dose` varchar(60) NOT NULL,
  `drug_name` varchar(180) NOT NULL,
  `end_date` date DEFAULT NULL,
  `frequency` varchar(24) NOT NULL,
  `instructions` varchar(600) DEFAULT NULL,
  `ipid` varchar(32) NOT NULL,
  `order_code` varchar(32) NOT NULL,
  `ordered_by_doctor` varchar(120) DEFAULT NULL,
  `pmrn` varchar(32) NOT NULL,
  `route` varchar(24) NOT NULL,
  `schedule_times` varchar(120) NOT NULL,
  `start_date` date NOT NULL,
  `status` varchar(24) NOT NULL,
  `ip_admission_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_med_order_code` (`order_code`),
  KEY `idx_med_order_admission` (`ip_admission_id`),
  KEY `idx_med_order_ipid` (`ipid`),
  KEY `idx_med_order_status` (`status`),
  CONSTRAINT `fk_med_order_admission` FOREIGN KEY (`ip_admission_id`) REFERENCES `ip_admissions` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `nursing_medication_orders`
--

LOCK TABLES `nursing_medication_orders` WRITE;
/*!40000 ALTER TABLE `nursing_medication_orders` DISABLE KEYS */;
/*!40000 ALTER TABLE `nursing_medication_orders` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `nursing_shift_handovers`
--

DROP TABLE IF EXISTS `nursing_shift_handovers`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nursing_shift_handovers` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `acknowledged_at` datetime(6) DEFAULT NULL,
  `admitted_count` int NOT NULL,
  `critical_count` int NOT NULL,
  `handover_code` varchar(32) NOT NULL,
  `incoming_nurse` varchar(80) DEFAULT NULL,
  `outgoing_nurse` varchar(80) NOT NULL,
  `shift_date` date NOT NULL,
  `shift_type` varchar(20) NOT NULL,
  `status` varchar(24) NOT NULL,
  `submitted_at` datetime(6) DEFAULT NULL,
  `ward_name` varchar(80) NOT NULL,
  `ward_summary_notes` varchar(2000) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_nsh_code` (`handover_code`),
  KEY `idx_nsh_date_ward` (`shift_date`,`ward_name`),
  KEY `idx_nsh_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `nursing_shift_handovers`
--

LOCK TABLES `nursing_shift_handovers` WRITE;
/*!40000 ALTER TABLE `nursing_shift_handovers` DISABLE KEYS */;
/*!40000 ALTER TABLE `nursing_shift_handovers` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `nursing_vitals_records`
--

DROP TABLE IF EXISTS `nursing_vitals_records`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nursing_vitals_records` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `alert_flag` varchar(20) NOT NULL,
  `blood_sugar_mg_dl` int DEFAULT NULL,
  `bp_diastolic` int DEFAULT NULL,
  `bp_systolic` int DEFAULT NULL,
  `gcs_score` int DEFAULT NULL,
  `intake_ml` int DEFAULT NULL,
  `ipid` varchar(32) NOT NULL,
  `notes` varchar(600) DEFAULT NULL,
  `output_ml` int DEFAULT NULL,
  `pain_score` int DEFAULT NULL,
  `pulse_bpm` int DEFAULT NULL,
  `recorded_at` datetime(6) NOT NULL,
  `recorded_by_nurse` varchar(80) DEFAULT NULL,
  `resp_rate` int DEFAULT NULL,
  `shift` varchar(20) NOT NULL,
  `spo2pct` int DEFAULT NULL,
  `tempf` decimal(5,1) DEFAULT NULL,
  `ip_admission_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_nv_admission` (`ip_admission_id`),
  KEY `idx_nv_ipid_dt` (`ipid`,`recorded_at`),
  KEY `idx_nv_alert` (`alert_flag`),
  CONSTRAINT `fk_nv_admission` FOREIGN KEY (`ip_admission_id`) REFERENCES `ip_admissions` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `nursing_vitals_records`
--

LOCK TABLES `nursing_vitals_records` WRITE;
/*!40000 ALTER TABLE `nursing_vitals_records` DISABLE KEYS */;
/*!40000 ALTER TABLE `nursing_vitals_records` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `op_appointments`
--

DROP TABLE IF EXISTS `op_appointments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `op_appointments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `age` int DEFAULT NULL,
  `age_unit` varchar(4) DEFAULT NULL,
  `appointment_date` date NOT NULL,
  `appointment_no` varchar(32) NOT NULL,
  `consultation_id` bigint DEFAULT NULL,
  `doctor` varchar(120) NOT NULL,
  `gender` varchar(24) DEFAULT NULL,
  `mobile_number` varchar(24) DEFAULT NULL,
  `notes` varchar(1000) DEFAULT NULL,
  `opid` varchar(32) DEFAULT NULL,
  `patient_name` varchar(160) NOT NULL,
  `pmrn` varchar(32) DEFAULT NULL,
  `slot_time` varchar(24) NOT NULL,
  `specialization` varchar(120) NOT NULL,
  `status` varchar(24) NOT NULL,
  `unit_name` varchar(80) DEFAULT NULL,
  `visit_type` varchar(24) NOT NULL,
  `patient_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_appointment_no` (`appointment_no`),
  KEY `idx_apt_date` (`appointment_date`),
  KEY `idx_apt_doctor` (`doctor`),
  KEY `idx_apt_status` (`status`),
  KEY `idx_apt_patient` (`patient_id`),
  CONSTRAINT `fk_apt_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `op_appointments`
--

LOCK TABLES `op_appointments` WRITE;
/*!40000 ALTER TABLE `op_appointments` DISABLE KEYS */;
INSERT INTO `op_appointments` VALUES (1,'2026-12-05 19:25:56.855878','admin','2026-12-05 19:25:56.855878','admin',26,'Y','2026-12-11','APT-202612110001',NULL,'Dr. Subba Reddy','Male','900000003','Follow-up from Rx RX-202612050002',NULL,'Mr lucky k','PMRN-202612050028','10:00 AM','ENT','SCHEDULED','unit - 11','FOLLOW_UP',41);
/*!40000 ALTER TABLE `op_appointments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `op_bill`
--

DROP TABLE IF EXISTS `op_bill`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `op_bill` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `bill_date` date NOT NULL,
  `bill_no` varchar(32) NOT NULL,
  `charity_amount` decimal(10,2) NOT NULL,
  `discount_amount` decimal(10,2) NOT NULL,
  `due_amount` decimal(10,2) NOT NULL,
  `gross_amount` decimal(10,2) NOT NULL,
  `net_amount` decimal(10,2) NOT NULL,
  `opid` varchar(32) DEFAULT NULL,
  `paid_amount` decimal(10,2) NOT NULL,
  `payment_mode` varchar(24) NOT NULL,
  `pmrn` varchar(32) NOT NULL,
  `remarks` varchar(400) DEFAULT NULL,
  `status` varchar(24) NOT NULL,
  `consultation_id` bigint DEFAULT NULL,
  `patient_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_op_bill_no` (`bill_no`),
  KEY `idx_op_bill_pmrn` (`pmrn`),
  KEY `idx_op_bill_opid` (`opid`),
  KEY `idx_op_bill_date` (`bill_date`),
  KEY `idx_op_bill_status` (`status`),
  KEY `fk_op_bill_consult` (`consultation_id`),
  KEY `fk_op_bill_patient` (`patient_id`),
  CONSTRAINT `fk_op_bill_consult` FOREIGN KEY (`consultation_id`) REFERENCES `op_consultations` (`id`),
  CONSTRAINT `fk_op_bill_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `op_bill`
--

LOCK TABLES `op_bill` WRITE;
/*!40000 ALTER TABLE `op_bill` DISABLE KEYS */;
INSERT INTO `op_bill` VALUES (1,'2026-12-03 12:55:15.216151','admin','2026-12-03 12:55:15.216151','admin','2026-12-03','OPB-202612030001',0.00,0.00,0.00,1250.00,1250.00,'OP-202612030013',1250.00,'CASH','PMRN-202612030013',NULL,'PAID',13,13),(2,'2026-12-03 14:19:44.170600','admin','2026-12-03 14:19:44.170600','admin','2026-12-03','OPB-202612030002',0.00,0.00,28000.00,28000.00,28000.00,'OP-202612030013',0.00,'CASH','PMRN-202612030013','OT Surgery Charges: Laparoscopic Cholecystectomy','DUE',13,13),(3,'2026-12-05 18:03:55.670593','admin','2026-12-05 18:03:55.670593','admin','2026-12-05','OPB-202612050001',0.00,0.00,0.00,0.00,0.00,'OP-202612050046',0.00,'FREE','PMRN-202612050027','Bulk Free OP Investigation','PAID',59,40),(4,'2026-12-05 18:03:56.076914','admin','2026-12-05 18:03:56.076914','admin','2026-12-05','OPB-202612050002',0.00,0.00,0.00,0.00,0.00,'OP-202612050044',0.00,'FREE','PMRN-202612030003','Bulk Free OP Investigation','PAID',57,3),(5,'2026-12-05 18:03:56.312043','admin','2026-12-05 18:03:56.312043','admin','2026-12-05','OPB-202612050003',0.00,0.00,0.00,0.00,0.00,'OP-202612050042',0.00,'FREE','PMRN-202612050025','Bulk Free OP Investigation','PAID',55,38),(6,'2026-12-05 18:03:56.552952','admin','2026-12-05 18:03:56.552952','admin','2026-12-05','OPB-202612050004',0.00,0.00,0.00,0.00,0.00,'OP-202612050040',0.00,'FREE','PMRN-202612050024','Bulk Free OP Investigation','PAID',53,37),(7,'2026-12-05 18:03:56.815776','admin','2026-12-05 18:03:56.815776','admin','2026-12-05','OPB-202612050005',0.00,0.00,0.00,0.00,0.00,'OP-202612050041',0.00,'FREE','PMRN-202612050020','Bulk Free OP Investigation','PAID',54,33);
/*!40000 ALTER TABLE `op_bill` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `op_bill_item`
--

DROP TABLE IF EXISTS `op_bill_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `op_bill_item` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `category_name` varchar(80) DEFAULT NULL,
  `discount_amount` decimal(10,2) NOT NULL,
  `item_code` varchar(32) DEFAULT NULL,
  `item_name` varchar(160) NOT NULL,
  `lab_test_id` bigint DEFAULT NULL,
  `net_amount` decimal(10,2) NOT NULL,
  `quantity` int NOT NULL,
  `unit_price` decimal(10,2) NOT NULL,
  `op_bill_id` bigint NOT NULL,
  `service_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_op_bill_item_bill` (`op_bill_id`),
  KEY `fk_op_bill_item_service` (`service_id`),
  CONSTRAINT `fk_op_bill_item_bill` FOREIGN KEY (`op_bill_id`) REFERENCES `op_bill` (`id`),
  CONSTRAINT `fk_op_bill_item_service` FOREIGN KEY (`service_id`) REFERENCES `service_master` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `op_bill_item`
--

LOCK TABLES `op_bill_item` WRITE;
/*!40000 ALTER TABLE `op_bill_item` DISABLE KEYS */;
INSERT INTO `op_bill_item` VALUES (1,'2026-12-03 12:55:15.231924','admin','2026-12-03 12:55:15.231924','admin','Blood Bank & Components',0.00,'BBK-PRBC','Packed Red Blood Cells (PRBC) Processing',NULL,1250.00,1,1250.00,1,32),(2,'2026-12-03 14:19:44.180769','admin','2026-12-03 14:19:44.180769','admin','Operation Theater & Surgery',0.00,'OT-PKG-MAJOR','Laparoscopic Cholecystectomy (MINOR Package)',NULL,28000.00,1,28000.00,2,39),(3,'2026-12-05 18:03:55.698940','admin','2026-12-05 18:03:55.698940','admin','Laboratory',0.00,'LAB-HEM001','Complete Blood Count (CBC)',1,0.00,1,0.00,3,12),(4,'2026-12-05 18:03:55.713590','admin','2026-12-05 18:03:55.713590','admin','Laboratory',0.00,'LAB-HEM003','ESR',3,0.00,1,0.00,3,14),(5,'2026-12-05 18:03:55.718018','admin','2026-12-05 18:03:55.718018','admin','Laboratory',0.00,'LAB-HEM002','Hemoglobin',2,0.00,1,0.00,3,13),(6,'2026-12-05 18:03:56.080972','admin','2026-12-05 18:03:56.080972','admin','Laboratory',0.00,'LAB-HEM001','Complete Blood Count (CBC)',1,0.00,1,0.00,4,12),(7,'2026-12-05 18:03:56.084817','admin','2026-12-05 18:03:56.084817','admin','Laboratory',0.00,'LAB-HEM003','ESR',3,0.00,1,0.00,4,14),(8,'2026-12-05 18:03:56.088156','admin','2026-12-05 18:03:56.088156','admin','Laboratory',0.00,'LAB-HEM002','Hemoglobin',2,0.00,1,0.00,4,13),(9,'2026-12-05 18:03:56.315283','admin','2026-12-05 18:03:56.315283','admin','Laboratory',0.00,'LAB-HEM001','Complete Blood Count (CBC)',1,0.00,1,0.00,5,12),(10,'2026-12-05 18:03:56.318008','admin','2026-12-05 18:03:56.318008','admin','Laboratory',0.00,'LAB-HEM003','ESR',3,0.00,1,0.00,5,14),(11,'2026-12-05 18:03:56.320999','admin','2026-12-05 18:03:56.320999','admin','Laboratory',0.00,'LAB-HEM002','Hemoglobin',2,0.00,1,0.00,5,13),(12,'2026-12-05 18:03:56.557562','admin','2026-12-05 18:03:56.557562','admin','Laboratory',0.00,'LAB-HEM001','Complete Blood Count (CBC)',1,0.00,1,0.00,6,12),(13,'2026-12-05 18:03:56.561635','admin','2026-12-05 18:03:56.561635','admin','Laboratory',0.00,'LAB-HEM003','ESR',3,0.00,1,0.00,6,14),(14,'2026-12-05 18:03:56.566161','admin','2026-12-05 18:03:56.566161','admin','Laboratory',0.00,'LAB-HEM002','Hemoglobin',2,0.00,1,0.00,6,13),(15,'2026-12-05 18:03:56.819815','admin','2026-12-05 18:03:56.819815','admin','Laboratory',0.00,'LAB-HEM001','Complete Blood Count (CBC)',1,0.00,1,0.00,7,12),(16,'2026-12-05 18:03:56.823030','admin','2026-12-05 18:03:56.823030','admin','Laboratory',0.00,'LAB-HEM003','ESR',3,0.00,1,0.00,7,14),(17,'2026-12-05 18:03:56.826933','admin','2026-12-05 18:03:56.826933','admin','Laboratory',0.00,'LAB-HEM002','Hemoglobin',2,0.00,1,0.00,7,13);
/*!40000 ALTER TABLE `op_bill_item` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `op_consultations`
--

DROP TABLE IF EXISTS `op_consultations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `op_consultations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `case_type` varchar(255) DEFAULT NULL,
  `charity` decimal(10,2) DEFAULT NULL,
  `consultation_fee` decimal(10,2) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `data_source` varchar(16) DEFAULT NULL,
  `doctor` varchar(255) NOT NULL,
  `fee_type` varchar(255) DEFAULT NULL,
  `net_amount` decimal(10,2) DEFAULT NULL,
  `opid` varchar(32) NOT NULL,
  `patient_type` varchar(255) NOT NULL,
  `registration_date` date NOT NULL,
  `registration_type` varchar(16) DEFAULT NULL,
  `specialization` varchar(255) NOT NULL,
  `unit_name` varchar(255) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `patient_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_consultation_opid` (`opid`),
  KEY `FKsuvexj26dj0nn83jvqlu9b8ev` (`patient_id`),
  CONSTRAINT `FKsuvexj26dj0nn83jvqlu9b8ev` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=94 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `op_consultations`
--

LOCK TABLES `op_consultations` WRITE;
/*!40000 ALTER TABLE `op_consultations` DISABLE KEYS */;
INSERT INTO `op_consultations` VALUES (1,'New',0.00,0.00,'2026-12-03 11:08:58.777343','admin','SYSTEM','Dr. Ramesh Kumar','Free',0.00,'OP-202612030001','General','2026-12-03','NEW','General Medicine','Unit 2','admin',1),(2,'New',0.00,0.00,'2026-12-03 11:08:58.825050','admin','SYSTEM','Dr. Divya','Free',0.00,'OP-202612030002','General','2026-12-03','NEW','Orthopedics','Unit 1','admin',2),(3,'New',0.00,0.00,'2026-12-03 11:08:58.862890','admin','SYSTEM','Dr. Divya','Free',0.00,'OP-202612030003','General','2026-12-03','NEW','Orthopedics','Unit 3','admin',3),(4,'New',0.00,0.00,'2026-12-03 11:08:58.904028','admin','SYSTEM','Dr. Anitha Rao','Free',0.00,'OP-202612030004','General','2026-12-03','NEW','General Medicine','Unit 2','admin',4),(5,'New',0.00,0.00,'2026-12-03 11:08:58.973587','admin','SYSTEM','Dr. Arun','Free',0.00,'OP-202612030005','General','2026-12-03','NEW','Pediatrics','Unit 1','admin',5),(6,'Review',0.00,0.00,'2026-12-03 11:08:59.017874','admin','SYSTEM','Dr. Arun','Free',0.00,'OP-202612030006','General','2026-12-03','OLD','Pediatrics','Unit 2','admin',6),(7,'Review',0.00,0.00,'2026-12-03 11:08:59.062245','admin','SYSTEM','Dr. Anitha Rao','Free',0.00,'OP-202612030007','General','2026-12-03','OLD','General Medicine','Unit 2','admin',7),(8,'Review',0.00,0.00,'2026-12-03 11:08:59.104938','admin','SYSTEM','Dr. Divya','Free',0.00,'OP-202612030008','General','2026-12-03','OLD','Orthopedics','Unit 1','admin',8),(9,'Follow-up',0.00,0.00,'2026-12-03 11:08:59.144020','admin','SYSTEM','Dr. Ramesh Kumar','Free',0.00,'OP-202612030009','General','2026-12-03','OLD','General Medicine','Unit 2','admin',9),(10,'Follow-up',0.00,0.00,'2026-12-03 11:08:59.184869','admin','SYSTEM','Dr. Kiran Kumar','Free',0.00,'OP-202612030010','General','2026-12-03','OLD','Orthopedics','Unit 3','admin',10),(11,'New',0.00,0.00,'2026-12-03 11:08:59.224598','admin','SYSTEM','Dr. Lakshmi','Free',0.00,'OP-202612030011','General','2026-12-03','NEW','Pediatrics','Unit 1','admin',11),(12,'Follow-up',0.00,0.00,'2026-12-03 11:08:59.268995','admin','SYSTEM','Dr. Lakshmi','Free',0.00,'OP-202612030012','General','2026-12-03','OLD','Pediatrics','Unit 3','admin',12),(13,'New',0.00,0.00,'2026-12-03 12:31:46.277363','admin','ACTUAL','General Medicine','Free',0.00,'OP-202612030013','General','2026-12-03','NEW','General Medicine','Unit - 1','admin',13),(14,'New',0.00,100.00,'2026-12-05 11:43:55.794352','admin','ACTUAL','General Medicine','Cash',100.00,'OP-202612050001','General','2026-12-05','NEW','General Medicine','Unit - 1','admin',14),(15,'New',0.00,0.00,'2026-12-05 11:49:05.942383','admin','SYSTEM','Dr. Lakshmi','Free',0.00,'OP-202612050002','General','2026-12-05','NEW','Pediatrics','Unit 3','admin',15),(16,'New',0.00,0.00,'2026-12-05 11:49:05.991026','admin','SYSTEM','Dr. Divya','Free',0.00,'OP-202612050003','General','2026-12-05','NEW','Orthopedics','Unit 2','admin',16),(17,'New',0.00,0.00,'2026-12-05 11:49:06.038502','admin','SYSTEM','Dr. Arun','Free',0.00,'OP-202612050004','General','2026-12-05','NEW','Pediatrics','Unit 2','admin',17),(18,'New',0.00,0.00,'2026-12-05 11:49:06.078433','admin','SYSTEM','General Medicine','Free',0.00,'OP-202612050005','General','2026-12-05','NEW','General Medicine','Unit 3','admin',18),(19,'Review',0.00,0.00,'2026-12-05 11:49:06.099871','admin','SYSTEM','Dr. Kiran Kumar','Free',0.00,'OP-202612050006','General','2026-12-05','OLD','Orthopedics','Unit 3','admin',7),(20,'New',0.00,0.00,'2026-12-05 11:49:06.141636','admin','SYSTEM','Dr. Kiran Kumar','Free',0.00,'OP-202612050007','General','2026-12-05','NEW','Orthopedics','Unit 2','admin',19),(21,'New',0.00,0.00,'2026-12-05 11:49:06.196634','admin','SYSTEM','Dr. Ramesh Kumar','Free',0.00,'OP-202612050008','General','2026-12-05','NEW','General Medicine','Unit 1','admin',20),(22,'Review',0.00,0.00,'2026-12-05 11:49:06.218206','admin','SYSTEM','Dr. Arun','Free',0.00,'OP-202612050009','General','2026-12-05','OLD','Pediatrics','Unit 1','admin',5),(23,'Follow-up',0.00,0.00,'2026-12-05 11:49:06.238475','admin','SYSTEM','Dr. Arun','Free',0.00,'OP-202612050010','General','2026-12-05','OLD','Pediatrics','Unit 1','admin',11),(24,'New',0.00,0.00,'2026-12-05 11:49:06.285212','admin','SYSTEM','Dr. Kiran Kumar','Free',0.00,'OP-202612050011','General','2026-12-05','NEW','General Medicine','Unit 2','admin',21),(25,'New',0.00,0.00,'2026-12-05 11:49:06.324298','admin','SYSTEM','Dr. Lakshmi','Free',0.00,'OP-202612050012','General','2026-12-05','NEW','Pediatrics','Unit 1','admin',22),(26,'New',0.00,0.00,'2026-12-05 11:49:06.362368','admin','SYSTEM','Dr. Kiran Kumar','Free',0.00,'OP-202612050013','General','2026-12-05','NEW','Orthopedics','Unit 1','admin',23),(27,'New',0.00,0.00,'2026-12-05 11:49:06.404963','admin','SYSTEM','General Medicine','Free',0.00,'OP-202612050014','General','2026-12-05','NEW','General Medicine','Unit 3','admin',24),(28,'New',0.00,0.00,'2026-12-05 11:49:06.445306','admin','SYSTEM','Dr. Anitha Rao','Free',0.00,'OP-202612050015','General','2026-12-05','NEW','General Medicine','Unit 1','admin',25),(29,'Review',0.00,0.00,'2026-12-05 11:49:06.467232','admin','SYSTEM','Dr. Kiran Kumar','Free',0.00,'OP-202612050016','General','2026-12-05','OLD','Orthopedics','Unit 1','admin',3),(30,'New',0.00,0.00,'2026-12-05 11:49:06.504608','admin','SYSTEM','Dr. Arun','Free',0.00,'OP-202612050017','General','2026-12-05','NEW','Pediatrics','Unit 3','admin',26),(31,'Review',0.00,0.00,'2026-12-05 11:49:06.524994','admin','SYSTEM','Dr. Arun','Free',0.00,'OP-202612050018','General','2026-12-05','OLD','Pediatrics','Unit 1','admin',6),(32,'Review',0.00,0.00,'2026-12-05 11:49:06.553410','admin','SYSTEM','Dr. Ramesh Kumar','Free',0.00,'OP-202612050019','General','2026-12-05','OLD','General Medicine','Unit 2','admin',4),(33,'Review',0.00,0.00,'2026-12-05 11:49:06.573002','admin','SYSTEM','Dr. Kiran Kumar','Free',0.00,'OP-202612050020','General','2026-12-05','OLD','Orthopedics','Unit 3','admin',8),(34,'Follow-up',0.00,0.00,'2026-12-05 11:49:06.594194','admin','SYSTEM','Dr. Anitha Rao','Free',0.00,'OP-202612050021','General','2026-12-05','OLD','General Medicine','Unit 1','admin',10),(35,'Follow-up',0.00,0.00,'2026-12-05 11:49:06.616678','admin','SYSTEM','Dr. Divya','Free',0.00,'OP-202612050022','General','2026-12-05','OLD','Orthopedics','Unit 3','admin',1),(36,'New',0.00,0.00,'2026-12-05 11:49:06.655718','admin','SYSTEM','Dr. Arun','Free',0.00,'OP-202612050023','General','2026-12-05','NEW','Pediatrics','Unit 3','admin',27),(37,'New',0.00,0.00,'2026-12-05 11:49:06.692725','admin','SYSTEM','Dr. Kiran Kumar','Free',0.00,'OP-202612050024','General','2026-12-05','NEW','Orthopedics','Unit 3','admin',28),(38,'New',0.00,0.00,'2026-12-05 11:49:06.735316','admin','SYSTEM','Dr. Divya','Free',0.00,'OP-202612050025','General','2026-12-05','NEW','Orthopedics','Unit 3','admin',29),(39,'Review',0.00,0.00,'2026-12-05 16:09:53.063931','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050026','General','2026-12-05','OLD','Emergency Medicine','Unit 3','admin',3),(40,'Follow-up',0.00,0.00,'2026-12-05 16:09:53.119184','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050027','General','2026-12-05','OLD','Emergency Medicine','Unit 2','admin',29),(41,'New',0.00,0.00,'2026-12-05 16:09:53.211557','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050028','General','2026-12-05','NEW','Emergency Medicine','Unit 1','admin',30),(42,'New',0.00,0.00,'2026-12-05 16:09:53.423269','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050029','General','2026-12-05','NEW','Dermatology','Unit 2','admin',31),(43,'Follow-up',0.00,0.00,'2026-12-05 16:09:53.555157','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050030','General','2026-12-05','OLD','Dermatology','Unit 3','admin',16),(44,'New',0.00,0.00,'2026-12-05 16:09:53.711919','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050031','General','2026-12-05','NEW','Emergency Medicine','Unit 3','admin',32),(45,'Follow-up',0.00,0.00,'2026-12-05 16:09:53.755888','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050032','General','2026-12-05','OLD','Dermatology','Unit 1','admin',24),(46,'New',0.00,0.00,'2026-12-05 16:09:53.836287','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050033','General','2026-12-05','NEW','Dermatology','Unit 3','admin',33),(47,'Review',0.00,0.00,'2026-12-05 16:10:06.371936','admin','SYSTEM','Dr. Subba Reddy','Free',0.00,'OP-202612050034','General','2026-12-05','OLD','ENT','Unit 3','admin',19),(48,'Review',0.00,0.00,'2026-12-05 16:10:06.390454','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050035','General','2026-12-05','OLD','Dermatology','Unit 2','admin',20),(49,'New',0.00,0.00,'2026-12-05 16:10:06.430513','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050036','General','2026-12-05','NEW','Dermatology','Unit 3','admin',34),(50,'New',0.00,0.00,'2026-12-05 16:10:06.472479','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050037','General','2026-12-05','NEW','Dermatology','Unit 3','admin',35),(51,'New',0.00,0.00,'2026-12-05 16:10:06.515849','admin','SYSTEM','Dr. Subba Reddy','Free',0.00,'OP-202612050038','General','2026-12-05','NEW','ENT','Unit 2','admin',36),(52,'Follow-up',0.00,0.00,'2026-12-05 16:10:06.542023','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050039','General','2026-12-05','OLD','Emergency Medicine','Unit 2','admin',32),(53,'New',0.00,0.00,'2026-12-05 16:10:06.584500','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050040','General','2026-12-05','NEW','Emergency Medicine','Unit 1','admin',37),(54,'Follow-up',0.00,0.00,'2026-12-05 16:10:06.606500','admin','SYSTEM','Dr. Subba Reddy','Free',0.00,'OP-202612050041','General','2026-12-05','OLD','ENT','Unit 2','admin',33),(55,'New',0.00,0.00,'2026-12-05 16:10:06.651011','admin','SYSTEM','Dr. Subba Reddy','Free',0.00,'OP-202612050042','General','2026-12-05','NEW','ENT','Unit 3','admin',38),(56,'Follow-up',0.00,0.00,'2026-12-05 16:10:06.672009','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050043','General','2026-12-05','OLD','Emergency Medicine','Unit 2','admin',21),(57,'Follow-up',0.00,0.00,'2026-12-05 16:10:06.694184','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050044','General','2026-12-05','OLD','Dermatology','Unit 3','admin',3),(58,'New',0.00,0.00,'2026-12-05 16:10:06.739500','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050045','General','2026-12-05','NEW','Emergency Medicine','Unit 3','admin',39),(59,'New',0.00,0.00,'2026-12-05 16:10:06.785891','admin','SYSTEM','Dr. On Duty','Free',0.00,'OP-202612050046','General','2026-12-05','NEW','Dermatology','Unit 1','admin',40),(60,'New',0.00,300.00,'2026-12-05 16:40:24.537450','admin','ACTUAL','Dr. Subba Reddy','Cash',300.00,'OP-202612050047','General','2026-12-05','NEW','ENT','unit - 11','admin',41),(61,'New',0.00,300.00,'2026-12-05 17:07:03.557765','admin','ACTUAL','Dr. Subba Reddy','Cash',300.00,'202612050001','General','2026-12-05','NEW','ENT','unit - 11','admin',42),(62,'New',0.00,0.00,'2026-12-05 19:30:41.260283','admin','ACTUAL','Dr. Ramesh Kumar','Cash',0.00,'202612050002','General','2026-12-05','NEW','General Medicine','Unit - 1','admin',43),(63,'New',0.00,0.00,'2026-12-05 21:49:48.589857','admin','ACTUAL','Dr. Ramesh Kumar','Cash',0.00,'202612050003','General','2026-12-05','NEW','General Medicine','Unit - 1','admin',44),(64,'Follow-up',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. On Duty','Free',0.00,'202612040001','General','2026-12-04','OLD','Dermatology','Unit 1','admin',38),(65,'Follow-up',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. Ramesh Kumar','Free',0.00,'202612040002','General','2026-12-04','OLD','General Medicine','Unit 1','admin',30),(66,'Follow-up',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. Subba Reddy','Free',0.00,'202612040003','General','2026-12-04','OLD','ENT','Unit 3','admin',20),(67,'Follow-up',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. Subba Reddy','Free',0.00,'202612040004','General','2026-12-04','OLD','ENT','Unit 2','admin',40),(68,'Follow-up',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. Subba Reddy','Free',0.00,'202612040005','General','2026-12-04','OLD','ENT','Unit 2','admin',33),(69,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. Anitha Rao','Free',0.00,'202612040006','General','2026-12-04','NEW','General Medicine','Unit 2','admin',45),(70,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','General Medicine','Free',0.00,'202612040007','General','2026-12-04','NEW','General Medicine','Unit 1','admin',46),(71,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. On Duty','Free',0.00,'202612040008','General','2026-12-04','NEW','General Surgery','Unit 3','admin',47),(72,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. On Duty','Free',0.00,'202612040009','General','2026-12-04','NEW','Dermatology','Unit 2','admin',48),(73,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. On Duty','Free',0.00,'202612040010','General','2026-12-04','NEW','Emergency Medicine','Unit 1','admin',49),(74,'Review',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. On Duty','Free',0.00,'202612040011','General','2026-12-04','OLD','General Surgery','Unit 3','admin',7),(75,'Follow-up',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. Subba Reddy','Free',0.00,'202612040012','General','2026-12-04','OLD','ENT','Unit 3','admin',31),(76,'Review',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. On Duty','Free',0.00,'202612040013','General','2026-12-04','OLD','Dermatology','Unit 2','admin',2),(77,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. Subba Reddy','Free',0.00,'202612040014','General','2026-12-04','NEW','ENT','Unit 2','admin',50),(78,'Follow-up',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. On Duty','Free',0.00,'202612040015','General','2026-12-04','OLD','Emergency Medicine','Unit 2','admin',35),(79,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. On Duty','Free',0.00,'202612040016','General','2026-12-04','NEW','General Surgery','Unit 2','admin',51),(80,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','General Medicine','Free',0.00,'202612040017','General','2026-12-04','NEW','General Medicine','Unit 1','admin',52),(81,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. Ramesh Kumar','Free',0.00,'202612040018','General','2026-12-04','NEW','General Medicine','Unit 3','admin',53),(82,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. On Duty','Free',0.00,'202612040019','General','2026-12-04','NEW','General Surgery','Unit 2','admin',54),(83,'Review',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. On Duty','Free',0.00,'202612040020','General','2026-12-04','OLD','Emergency Medicine','Unit 3','admin',32),(84,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. On Duty','Free',0.00,'202612040021','General','2026-12-04','NEW','General Surgery','Unit 3','admin',55),(85,'Follow-up',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. Divya','Free',0.00,'202612040022','General','2026-12-04','OLD','Orthopedics','Unit 3','admin',1),(86,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. On Duty','Free',0.00,'202612040023','General','2026-12-04','NEW','Dermatology','Unit 1','admin',56),(87,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. Subba Reddy','Free',0.00,'202612040024','General','2026-12-04','NEW','ENT','Unit 2','admin',57),(88,'Follow-up',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. On Duty','Free',0.00,'202612040025','General','2026-12-04','OLD','General Surgery','Unit 2','admin',4),(89,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. Divya','Free',0.00,'202612040026','General','2026-12-04','NEW','Orthopedics','Unit 2','admin',58),(90,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. On Duty','Free',0.00,'202612040027','General','2026-12-04','NEW','General Surgery','Unit 3','admin',59),(91,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. On Duty','Free',0.00,'202612040028','General','2026-12-04','NEW','Emergency Medicine','Unit 1','admin',60),(92,'New',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. Divya','Free',0.00,'202612040029','General','2026-12-04','NEW','Orthopedics','Unit 1','admin',61),(93,'Review',0.00,0.00,'2026-12-04 10:04:00.000000','admin','SYSTEM','Dr. Ramesh Kumar','Free',0.00,'202612040030','General','2026-12-04','OLD','General Medicine','Unit 2','admin',37);
/*!40000 ALTER TABLE `op_consultations` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `op_department`
--

DROP TABLE IF EXISTS `op_department`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `op_department` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `active` bit(1) NOT NULL,
  `code` varchar(24) DEFAULT NULL,
  `doctors` varchar(1000) DEFAULT NULL,
  `max_age` int DEFAULT NULL,
  `min_age` int DEFAULT NULL,
  `name` varchar(80) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_op_department_name` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `op_department`
--

LOCK TABLES `op_department` WRITE;
/*!40000 ALTER TABLE `op_department` DISABLE KEYS */;
INSERT INTO `op_department` VALUES (1,_binary '','GENMED','Dr. Ramesh Kumar, Dr. Anitha Rao, General Medicine, Dr. Kiran Kumar',NULL,NULL,'General Medicine'),(2,_binary '\0','CARD','Dr. Suresh Reddy, Dr. Meera Shah',NULL,NULL,'Cardiology'),(3,_binary '','ORTHO','Dr. Kiran Kumar, Dr. Divya',NULL,NULL,'Orthopedics'),(4,_binary '','PED','Dr. Lakshmi, Dr. Arun',14,NULL,'Pediatrics'),(5,_binary '\0','RES','Dr. Kiran Kumar',NULL,NULL,'Respiratory Medicine'),(6,_binary '','DER',NULL,NULL,NULL,'Dermatology'),(7,_binary '',NULL,NULL,NULL,NULL,'General Surgery'),(8,_binary '','ENT','Dr. Subba Reddy',NULL,NULL,'ENT'),(9,_binary '','PSY',NULL,NULL,NULL,'Psychiatry'),(10,_binary '','EME',NULL,NULL,NULL,'Emergency Medicine');
/*!40000 ALTER TABLE `op_department` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `op_doctor_schedule`
--

DROP TABLE IF EXISTS `op_doctor_schedule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `op_doctor_schedule` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `day_of_week` varchar(20) NOT NULL,
  `doctor_name` varchar(120) NOT NULL,
  `unit_name` varchar(60) NOT NULL,
  `department_id` bigint NOT NULL,
  `consultation_fee` decimal(12,2) DEFAULT NULL,
  `fee_type` varchar(60) NOT NULL DEFAULT 'Cash',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_op_doc_sched_dept_doc_unit_day_fee` (`department_id`,`doctor_name`,`unit_name`,`day_of_week`,`fee_type`),
  UNIQUE KEY `uk_op_doc_sched_dept_doc_unit_day` (`department_id`,`doctor_name`,`unit_name`,`day_of_week`),
  KEY `idx_op_doc_sched_dept_day` (`department_id`,`day_of_week`),
  CONSTRAINT `FK1ydxutp0n6sscbuyhmm5u1bx2` FOREIGN KEY (`department_id`) REFERENCES `op_department` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `op_doctor_schedule`
--

LOCK TABLES `op_doctor_schedule` WRITE;
/*!40000 ALTER TABLE `op_doctor_schedule` DISABLE KEYS */;
INSERT INTO `op_doctor_schedule` VALUES (1,'2026-12-03 12:20:59.199182','admin','2026-12-03 12:20:59.199182','admin',_binary '','MONDAY','General Medicine','Unit - 1',1,NULL,'Cash'),(2,'2026-12-03 12:20:59.203978','admin','2026-12-03 12:20:59.203978','admin',_binary '','THURSDAY','General Medicine','Unit - 1',1,NULL,'Cash'),(3,'2026-12-03 20:43:56.484925','admin','2026-12-03 20:43:56.484925','admin',_binary '','MONDAY','Dr. Kiran Kumar','Unit - 1',3,100.00,'Cash'),(4,'2026-12-03 20:43:56.509377','admin','2026-12-03 20:43:56.509377','admin',_binary '','FRIDAY','Dr. Kiran Kumar','Unit - 1',3,100.00,'Cash'),(5,'2026-12-03 20:43:56.514269','admin','2026-12-03 20:43:56.514269','admin',_binary '','THURSDAY','Dr. Kiran Kumar','Unit - 1',3,100.00,'Cash'),(6,'2026-12-03 21:00:57.353952','admin','2026-12-03 21:00:57.353952','admin',_binary '','MONDAY','Dr. Ramesh Kumar','Unit - 1',1,300.00,'Cash'),(7,'2026-12-03 21:00:57.359304','admin','2026-12-03 21:00:57.359304','admin',_binary '','THURSDAY','Dr. Ramesh Kumar','Unit - 1',1,300.00,'Cash'),(8,'2026-12-03 21:01:22.198096','admin','2026-12-03 21:01:22.198096','admin',_binary '','MONDAY','Dr. Kiran Kumar','Unit - 1',1,NULL,'Cash'),(9,'2026-12-03 21:01:22.205029','admin','2026-12-03 21:01:22.205029','admin',_binary '','FRIDAY','Dr. Kiran Kumar','Unit - 1',1,NULL,'Cash'),(10,'2026-12-03 21:01:22.207800','admin','2026-12-03 21:01:22.207800','admin',_binary '','THURSDAY','Dr. Kiran Kumar','Unit - 1',1,NULL,'Cash'),(12,'2026-12-05 12:53:16.072217','admin','2026-12-05 12:53:16.072217','admin',_binary '','MONDAY','Dr. Kiran Kumar','unit - 11',5,300.00,'Cash'),(13,'2026-12-05 12:54:14.585486','admin','2026-12-05 12:54:14.585486','admin',_binary '','MONDAY','Dr. Subba Reddy','unit - 11',8,300.00,'Cash'),(14,'2026-12-05 12:54:14.588754','admin','2026-12-05 12:54:14.588754','admin',_binary '','SATURDAY','Dr. Subba Reddy','unit - 11',8,300.00,'Cash');
/*!40000 ALTER TABLE `op_doctor_schedule` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `op_payment`
--

DROP TABLE IF EXISTS `op_payment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `op_payment` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `amount` decimal(10,2) NOT NULL,
  `payment_mode` varchar(24) NOT NULL,
  `receipt_no` varchar(32) NOT NULL,
  `reference_no` varchar(80) DEFAULT NULL,
  `remarks` varchar(300) DEFAULT NULL,
  `op_bill_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_op_payment_receipt` (`receipt_no`),
  KEY `idx_op_payment_bill` (`op_bill_id`),
  CONSTRAINT `fk_op_payment_bill` FOREIGN KEY (`op_bill_id`) REFERENCES `op_bill` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `op_payment`
--

LOCK TABLES `op_payment` WRITE;
/*!40000 ALTER TABLE `op_payment` DISABLE KEYS */;
INSERT INTO `op_payment` VALUES (1,'2026-12-03 12:55:15.267714','admin','2026-12-03 12:55:15.267714','admin',1250.00,'CASH','OPR-202612030001',NULL,'Initial payment against OPB-202612030001',1);
/*!40000 ALTER TABLE `op_payment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `op_queue_entries`
--

DROP TABLE IF EXISTS `op_queue_entries`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `op_queue_entries` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `age` int DEFAULT NULL,
  `age_unit` varchar(4) DEFAULT NULL,
  `appointment_id` bigint DEFAULT NULL,
  `called_at` datetime(6) DEFAULT NULL,
  `check_in_time` datetime(6) NOT NULL,
  `completed_at` datetime(6) DEFAULT NULL,
  `consultation_started_at` datetime(6) DEFAULT NULL,
  `doctor` varchar(120) NOT NULL,
  `gender` varchar(24) DEFAULT NULL,
  `mobile_number` varchar(24) DEFAULT NULL,
  `notes` varchar(500) DEFAULT NULL,
  `opid` varchar(32) NOT NULL,
  `patient_name` varchar(160) NOT NULL,
  `pmrn` varchar(32) NOT NULL,
  `priority` varchar(16) NOT NULL,
  `queue_date` date NOT NULL,
  `specialization` varchar(120) NOT NULL,
  `status` varchar(24) NOT NULL,
  `token_code` varchar(24) NOT NULL,
  `token_number` int NOT NULL,
  `unit_name` varchar(80) DEFAULT NULL,
  `consultation_id` bigint DEFAULT NULL,
  `patient_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_queue_date_doc` (`queue_date`,`doctor`),
  KEY `idx_queue_status` (`status`),
  KEY `idx_queue_opid` (`opid`),
  KEY `fk_queue_consultation` (`consultation_id`),
  KEY `fk_queue_patient` (`patient_id`),
  CONSTRAINT `fk_queue_consultation` FOREIGN KEY (`consultation_id`) REFERENCES `op_consultations` (`id`),
  CONSTRAINT `fk_queue_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `op_queue_entries`
--

LOCK TABLES `op_queue_entries` WRITE;
/*!40000 ALTER TABLE `op_queue_entries` DISABLE KEYS */;
INSERT INTO `op_queue_entries` VALUES (1,'2026-12-05 19:30:41.316213','admin','2026-12-05 19:34:54.809910','admin',20,'Y',NULL,'2026-12-05 19:31:04.551407','2026-12-05 19:30:41.315673','2026-12-05 19:34:54.809391','2026-12-05 19:31:04.551407','Dr. Ramesh Kumar','Male',NULL,NULL,'202612050002','Mr jashwanth k','202612050030','NORMAL','2026-12-05','General Medicine','COMPLETED','Q-001',1,'Unit - 1',62,43);
/*!40000 ALTER TABLE `op_queue_entries` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ot_charge_item`
--

DROP TABLE IF EXISTS `ot_charge_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ot_charge_item` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `billing_ref` varchar(64) DEFAULT NULL,
  `charge_type` varchar(24) NOT NULL,
  `description` varchar(200) NOT NULL,
  `discount_amount` decimal(12,2) NOT NULL,
  `net_amount` decimal(12,2) NOT NULL,
  `quantity` int NOT NULL,
  `service_code` varchar(32) DEFAULT NULL,
  `unit_price` decimal(12,2) NOT NULL,
  `schedule_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKb5tov6yk0y7fbq3t3b97wae6t` (`schedule_id`),
  CONSTRAINT `FKb5tov6yk0y7fbq3t3b97wae6t` FOREIGN KEY (`schedule_id`) REFERENCES `ot_schedule` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ot_charge_item`
--

LOCK TABLES `ot_charge_item` WRITE;
/*!40000 ALTER TABLE `ot_charge_item` DISABLE KEYS */;
INSERT INTO `ot_charge_item` VALUES (1,'2026-12-03 14:19:44.195109','admin','2026-12-03 14:19:44.195109','admin','OPB-202612030002','PACKAGE','Laparoscopic Cholecystectomy (MINOR Package)',0.00,28000.00,1,'OT-PKG-MAJOR',28000.00,1);
/*!40000 ALTER TABLE `ot_charge_item` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ot_pacu_record`
--

DROP TABLE IF EXISTS `ot_pacu_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ot_pacu_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `aldrete_score` int DEFAULT NULL,
  `arrived_at` datetime(6) DEFAULT NULL,
  `cleared_by` varchar(120) DEFAULT NULL,
  `discharged_at` datetime(6) DEFAULT NULL,
  `drain_output_ml` int DEFAULT NULL,
  `pain_score` int DEFAULT NULL,
  `post_op_orders` varchar(500) DEFAULT NULL,
  `status` varchar(24) NOT NULL,
  `transfer_destination` varchar(24) DEFAULT NULL,
  `urine_output_ml` int DEFAULT NULL,
  `vitals_on_arrival` varchar(160) DEFAULT NULL,
  `vitals_on_discharge` varchar(160) DEFAULT NULL,
  `schedule_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ot_pacu_schedule` (`schedule_id`),
  CONSTRAINT `FK5sdi9gfpqxx0gtvqiikmsd5yr` FOREIGN KEY (`schedule_id`) REFERENCES `ot_schedule` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ot_pacu_record`
--

LOCK TABLES `ot_pacu_record` WRITE;
/*!40000 ALTER TABLE `ot_pacu_record` DISABLE KEYS */;
INSERT INTO `ot_pacu_record` VALUES (1,'2026-12-03 14:19:44.222987','admin','2026-12-03 14:20:06.041202','admin',9,'2026-12-03 14:19:44.135787','Hospital Administrator','2026-12-03 14:20:06.037285',0,2,'IV antibiotics, analgesics, vitals q2h','TRANSFERRED','DAYCARE_HOME',150,'BP 118/76, HR 78, SpO2 99%','BP 120/78, HR 74, SpO2 99%',1);
/*!40000 ALTER TABLE `ot_pacu_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ot_pre_op_assessment`
--

DROP TABLE IF EXISTS `ot_pre_op_assessment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ot_pre_op_assessment` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `anaesthesia_fitness` varchar(24) NOT NULL,
  `asa_grade` varchar(16) NOT NULL,
  `blood_ready_verified` bit(1) NOT NULL,
  `consent_signed` bit(1) NOT NULL,
  `evaluated_at` datetime(6) DEFAULT NULL,
  `evaluated_by` varchar(120) DEFAULT NULL,
  `mallampati_score` varchar(16) DEFAULT NULL,
  `npo_hours` int DEFAULT NULL,
  `npo_verified` bit(1) NOT NULL,
  `remarks` varchar(400) DEFAULT NULL,
  `site_marked` bit(1) NOT NULL,
  `who_sign_in_airway_risk_checked` bit(1) NOT NULL,
  `who_sign_in_allergy_checked` bit(1) NOT NULL,
  `who_sign_in_blood_loss_risk` bit(1) NOT NULL,
  `who_sign_in_patient_confirmed` bit(1) NOT NULL,
  `schedule_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ot_preop_schedule` (`schedule_id`),
  CONSTRAINT `FK5s6e6dosj2rhhnld7pxrfk57i` FOREIGN KEY (`schedule_id`) REFERENCES `ot_schedule` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ot_pre_op_assessment`
--

LOCK TABLES `ot_pre_op_assessment` WRITE;
/*!40000 ALTER TABLE `ot_pre_op_assessment` DISABLE KEYS */;
INSERT INTO `ot_pre_op_assessment` VALUES (1,'2026-12-03 14:18:39.907486','admin','2026-12-03 14:18:39.907486','admin','FIT','ASA I',_binary '',_binary '','2026-12-03 14:18:39.906921','Hospital Administrator','Class I',8,_binary '',NULL,_binary '',_binary '',_binary '',_binary '\0',_binary '',1);
/*!40000 ALTER TABLE `ot_pre_op_assessment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ot_procedure_master`
--

DROP TABLE IF EXISTS `ot_procedure_master`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ot_procedure_master` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `default_anaesthesia` varchar(32) DEFAULT NULL,
  `estimated_minutes` int NOT NULL,
  `name` varchar(160) NOT NULL,
  `package_rate` decimal(12,2) DEFAULT NULL,
  `procedure_code` varchar(32) NOT NULL,
  `service_code` varchar(32) DEFAULT NULL,
  `speciality` varchar(80) NOT NULL,
  `surgery_grade` varchar(24) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ot_proc_code` (`procedure_code`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ot_procedure_master`
--

LOCK TABLES `ot_procedure_master` WRITE;
/*!40000 ALTER TABLE `ot_procedure_master` DISABLE KEYS */;
INSERT INTO `ot_procedure_master` VALUES (1,'2026-12-03 14:10:45.867776','SYSTEM','2026-12-03 14:10:45.867776','SYSTEM',_binary '','GA',75,'Laparoscopic Appendicectomy',16000.00,'PROC-APP','OT-PKG-INTER','General Surgery','INTERMEDIATE'),(2,'2026-12-03 14:10:45.875379','SYSTEM','2026-12-03 14:10:45.875379','SYSTEM',_binary '','GA',90,'Laparoscopic Cholecystectomy',28000.00,'PROC-CHOLE','OT-PKG-MAJOR','General Surgery','MAJOR'),(3,'2026-12-03 14:10:45.879698','SYSTEM','2026-12-03 14:10:45.879698','SYSTEM',_binary '','SPINAL',60,'Inguinal Hernioplasty (Mesh)',14000.00,'PROC-HERNIA','OT-PKG-INTER','General Surgery','INTERMEDIATE'),(4,'2026-12-03 14:10:45.885303','SYSTEM','2026-12-03 14:10:45.885303','SYSTEM',_binary '','SPINAL',150,'Total Knee Replacement (TKR)',95000.00,'PROC-TKR','OT-PKG-SUPER','Orthopedics','SUPER_MAJOR'),(5,'2026-12-03 14:10:45.890887','SYSTEM','2026-12-03 14:10:45.890887','SYSTEM',_binary '','REGIONAL',110,'Fracture Fixation (ORIF + Plating)',32000.00,'PROC-ORIF','OT-PKG-MAJOR','Orthopedics','MAJOR'),(6,'2026-12-03 14:10:45.897006','SYSTEM','2026-12-03 14:10:45.897006','SYSTEM',_binary '','SPINAL',75,'Lower Segment Caesarean Section (LSCS)',26000.00,'PROC-LSCS','OT-PKG-MAJOR','OBG','MAJOR'),(7,'2026-12-03 14:10:45.901587','SYSTEM','2026-12-03 14:10:45.901587','SYSTEM',_binary '','GA',240,'Coronary Artery Bypass Grafting (CABG)',145000.00,'PROC-CABG','OT-PKG-SUPER','Cardiology','SUPER_MAJOR'),(8,'2026-12-03 14:10:45.907910','SYSTEM','2026-12-03 14:10:45.907910','SYSTEM',_binary '','GA',180,'Craniotomy & Hematoma Evacuation',110000.00,'PROC-CRANIO','OT-PKG-SUPER','Neurosurgery','SUPER_MAJOR'),(9,'2026-12-03 14:10:45.912870','SYSTEM','2026-12-03 14:10:45.912870','SYSTEM',_binary '','LOCAL',40,'Cataract Phacoemulsification + IOL',8500.00,'PROC-PHACO','OT-PKG-MINOR','Ophthalmology','MINOR');
/*!40000 ALTER TABLE `ot_procedure_master` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ot_room`
--

DROP TABLE IF EXISTS `ot_room`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ot_room` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `c_arm_available` bit(1) NOT NULL,
  `floor_or_wing` varchar(64) DEFAULT NULL,
  `laminar_flow` bit(1) NOT NULL,
  `laparoscopy_ready` bit(1) NOT NULL,
  `name` varchar(100) NOT NULL,
  `room_code` varchar(24) NOT NULL,
  `speciality_scope` varchar(100) NOT NULL,
  `status` varchar(32) NOT NULL,
  `ventilator_attached` bit(1) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ot_room_code` (`room_code`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ot_room`
--

LOCK TABLES `ot_room` WRITE;
/*!40000 ALTER TABLE `ot_room` DISABLE KEYS */;
INSERT INTO `ot_room` VALUES (1,'2026-12-03 14:10:45.824454','SYSTEM','2026-12-03 14:10:45.824454','SYSTEM',_binary '',_binary '','3rd Floor OT Wing',_binary '',_binary '\0','Modular OT-1 (Cardiac & Neuro)','OT-1','Cardiology / Neurosurgery','AVAILABLE',_binary ''),(2,'2026-12-03 14:10:45.829987','SYSTEM','2026-12-03 14:10:45.829987','SYSTEM',_binary '',_binary '','3rd Floor OT Wing',_binary '',_binary '\0','Modular OT-2 (Ortho & Joint)','OT-2','Orthopedics / Spine','AVAILABLE',_binary ''),(3,'2026-12-03 14:10:45.834964','SYSTEM','2026-12-03 14:10:45.834964','SYSTEM',_binary '',_binary '\0','3rd Floor OT Wing',_binary '\0',_binary '','OT-3 (General & Laparoscopy)','OT-3','General Surgery / GI / Urology','AVAILABLE',_binary ''),(4,'2026-12-03 14:10:45.843355','SYSTEM','2026-12-03 15:22:22.693505','admin',_binary '',_binary '','2nd Floor Emergency Wing',_binary '\0',_binary '','OT-4 (OBG & 24x7 Emergency)','OT-4','OBG / Trauma / Emergency','AVAILABLE',_binary ''),(5,'2026-12-03 14:10:45.851461','SYSTEM','2026-12-03 14:10:45.851461','SYSTEM',_binary '',_binary '\0','Ground Floor Surgical OPD',_binary '\0',_binary '\0','Minor & Daycare OT','MINOR-OT','Ophthalmology / ENT / Minor','AVAILABLE',_binary '\0');
/*!40000 ALTER TABLE `ot_room` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ot_schedule`
--

DROP TABLE IF EXISTS `ot_schedule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ot_schedule` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `age_gender` varchar(48) DEFAULT NULL,
  `anaesthetist` varchar(120) DEFAULT NULL,
  `assistant_surgeon` varchar(120) DEFAULT NULL,
  `blood_cross_match_status` varchar(24) NOT NULL,
  `blood_group_needed` varchar(8) DEFAULT NULL,
  `blood_request_ref` varchar(32) DEFAULT NULL,
  `blood_required` bit(1) NOT NULL,
  `blood_units_requested` int DEFAULT NULL,
  `booking_no` varchar(32) NOT NULL,
  `cancellation_reason` varchar(240) DEFAULT NULL,
  `circulating_nurse` varchar(120) DEFAULT NULL,
  `emergency_override_reason` varchar(240) DEFAULT NULL,
  `encounter_type` varchar(16) NOT NULL,
  `end_time` time(6) NOT NULL,
  `ipid` varchar(32) DEFAULT NULL,
  `notes` varchar(400) DEFAULT NULL,
  `opid` varchar(32) DEFAULT NULL,
  `patient_name` varchar(140) NOT NULL,
  `pmrn` varchar(32) DEFAULT NULL,
  `pre_op_diagnosis` varchar(240) DEFAULT NULL,
  `primary_surgeon` varchar(120) NOT NULL,
  `procedure_name` varchar(160) NOT NULL,
  `scheduled_date` date NOT NULL,
  `scrub_nurse` varchar(120) DEFAULT NULL,
  `speciality` varchar(80) NOT NULL,
  `start_time` time(6) NOT NULL,
  `status` varchar(24) NOT NULL,
  `surgery_grade` varchar(24) NOT NULL,
  `urgency` varchar(24) NOT NULL,
  `ward_bed` varchar(80) DEFAULT NULL,
  `ip_admission_id` bigint DEFAULT NULL,
  `ot_room_id` bigint NOT NULL,
  `patient_id` bigint NOT NULL,
  `procedure_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKln8ri4gub605x63ab60qklgfk` (`booking_no`),
  KEY `idx_ot_sched_no` (`booking_no`),
  KEY `idx_ot_sched_date` (`scheduled_date`),
  KEY `idx_ot_sched_status` (`status`),
  KEY `FKso8h3559tginsd05jfwsvsp3s` (`ip_admission_id`),
  KEY `FK3eawcu0fbedrrylpjgtai33mj` (`ot_room_id`),
  KEY `FKhwh97p2il9vjjcepd0yv4pcxa` (`patient_id`),
  KEY `FKbblokm4gccai6o4ft58hdvo3s` (`procedure_id`),
  CONSTRAINT `FK3eawcu0fbedrrylpjgtai33mj` FOREIGN KEY (`ot_room_id`) REFERENCES `ot_room` (`id`),
  CONSTRAINT `FKbblokm4gccai6o4ft58hdvo3s` FOREIGN KEY (`procedure_id`) REFERENCES `ot_procedure_master` (`id`),
  CONSTRAINT `FKhwh97p2il9vjjcepd0yv4pcxa` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`),
  CONSTRAINT `FKso8h3559tginsd05jfwsvsp3s` FOREIGN KEY (`ip_admission_id`) REFERENCES `ip_admissions` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ot_schedule`
--

LOCK TABLES `ot_schedule` WRITE;
/*!40000 ALTER TABLE `ot_schedule` DISABLE KEYS */;
INSERT INTO `ot_schedule` VALUES (1,'2026-12-03 14:18:09.389443','admin','2026-12-03 14:20:06.040294','admin','29 Y / Male',NULL,NULL,'NOT_REQUIRED','O+',NULL,_binary '\0',0,'OTS-20261203-0001',NULL,NULL,NULL,'OP','11:00:00.000000',NULL,NULL,'OP-202612030013','Mr lucky k','PMRN-202612030013',NULL,'General Medicine','Laparoscopic Cholecystectomy','2026-12-03',NULL,'General Surgery','09:30:00.000000','COMPLETED','MINOR','ELECTIVE','Daycare / OP OT',NULL,4,13,2);
/*!40000 ALTER TABLE `ot_schedule` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ot_surgical_record`
--

DROP TABLE IF EXISTS `ot_surgical_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ot_surgical_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `anaesthesia_start_at` datetime(6) DEFAULT NULL,
  `anaesthesia_type` varchar(32) DEFAULT NULL,
  `billing_mode` varchar(24) DEFAULT NULL,
  `billing_ref` varchar(64) DEFAULT NULL,
  `closure_at` datetime(6) DEFAULT NULL,
  `complications` varchar(400) DEFAULT NULL,
  `estimated_blood_loss_ml` int DEFAULT NULL,
  `implants_used` varchar(300) DEFAULT NULL,
  `incision_at` datetime(6) DEFAULT NULL,
  `operative_findings` varchar(1200) DEFAULT NULL,
  `post_op_destination` varchar(24) DEFAULT NULL,
  `recorded_by` varchar(120) DEFAULT NULL,
  `specimens_sent` varchar(200) DEFAULT NULL,
  `sponge_instrument_count` varchar(24) NOT NULL,
  `total_billed_amount` decimal(12,2) DEFAULT NULL,
  `wheels_in_at` datetime(6) DEFAULT NULL,
  `wheels_out_at` datetime(6) DEFAULT NULL,
  `who_sign_out_done` bit(1) NOT NULL,
  `who_time_out_done` bit(1) NOT NULL,
  `schedule_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ot_surg_schedule` (`schedule_id`),
  CONSTRAINT `FK9eslnqmr5sh0cvww3ovk1ov21` FOREIGN KEY (`schedule_id`) REFERENCES `ot_schedule` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ot_surgical_record`
--

LOCK TABLES `ot_surgical_record` WRITE;
/*!40000 ALTER TABLE `ot_surgical_record` DISABLE KEYS */;
INSERT INTO `ot_surgical_record` VALUES (1,'2026-12-03 14:19:35.486580','admin','2026-12-03 14:19:44.205935','admin','2026-12-03 14:19:35.467794','GA','PACKAGE','OPB-202612030002','2026-12-03 14:19:44.135787',NULL,120,NULL,'2026-12-03 14:19:35.467794',NULL,'PACU','Hospital Administrator',NULL,'CORRECT',28000.00,'2026-12-03 14:19:35.467794','2026-12-03 14:19:44.135787',_binary '',_binary '',1);
/*!40000 ALTER TABLE `ot_surgical_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `patients`
--

DROP TABLE IF EXISTS `patients`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `patients` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `address` varchar(1000) NOT NULL,
  `age` int NOT NULL,
  `age_unit` varchar(4) DEFAULT NULL,
  `area` varchar(255) DEFAULT NULL,
  `case_type` varchar(255) DEFAULT NULL,
  `charity` decimal(10,2) DEFAULT NULL,
  `city` varchar(255) DEFAULT NULL,
  `consultation_fee` decimal(10,2) DEFAULT NULL,
  `country` varchar(255) DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `data_source` varchar(16) DEFAULT NULL,
  `date_of_birth` date DEFAULT NULL,
  `doctor` varchar(255) NOT NULL,
  `father_name` varchar(255) DEFAULT NULL,
  `fee_type` varchar(255) DEFAULT NULL,
  `first_name` varchar(255) NOT NULL,
  `gender` varchar(255) DEFAULT NULL,
  `last_name` varchar(255) NOT NULL,
  `middle_name` varchar(255) DEFAULT NULL,
  `mobile_number` varchar(255) DEFAULT NULL,
  `mother_name` varchar(255) DEFAULT NULL,
  `net_amount` decimal(10,2) DEFAULT NULL,
  `opid` varchar(32) NOT NULL,
  `patient_type` varchar(255) NOT NULL,
  `pmrn` varchar(32) NOT NULL,
  `registration_date` date DEFAULT NULL,
  `religion` varchar(255) DEFAULT NULL,
  `remarks` varchar(2000) DEFAULT NULL,
  `specialization` varchar(255) NOT NULL,
  `state` varchar(255) DEFAULT NULL,
  `title` varchar(255) DEFAULT NULL,
  `unit_name` varchar(255) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `address_id` bigint DEFAULT NULL,
  `aadhar_number` varchar(20) DEFAULT NULL,
  `abha_id` varchar(32) DEFAULT NULL,
  `marital_status` varchar(30) DEFAULT NULL,
  `mlc` bit(1) DEFAULT NULL,
  `mlc_number` varchar(80) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_patient_pmrn` (`pmrn`),
  UNIQUE KEY `uk_patient_opid` (`opid`),
  UNIQUE KEY `UKpveescs3fe3p1eaabryivpydo` (`address_id`),
  CONSTRAINT `FKal1p2pxwhp0c8l3uwdah843b3` FOREIGN KEY (`address_id`) REFERENCES `address` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=62 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `patients`
--

LOCK TABLES `patients` WRITE;
/*!40000 ALTER TABLE `patients` DISABLE KEYS */;
INSERT INTO `patients` VALUES (1,'H.No 72-48, Housing Board Colony, Miyapur',22,'Y','Miyapur','New',0.00,'Khammam',0.00,'India','2026-12-03 11:08:58.688982','admin','SYSTEM','2004-07-02','Dr. Ramesh Kumar','Surya Iyer','Free','Kalyan','Male','Iyer',NULL,'9848008497','Shanti Iyer',0.00,'OP-202612030001','General','PMRN-202612030001','2026-12-03','Other','Pool record #63','General Medicine','Telangana','Mr','Unit 2','admin',1,NULL,NULL,NULL,NULL,NULL),(2,'H.No 104-91, Gandhi Chowk, Begumpet',71,'Y','Begumpet','New',0.00,'Hyderabad',0.00,'India','2026-12-03 11:08:58.817178','admin','SYSTEM','1955-01-31','Dr. Divya','Subba Rao Reddy','Free','Pranav','Male','Reddy','Rao','9848012927','Vijaya Reddy',0.00,'OP-202612030002','General','PMRN-202612030002','2026-12-03','Hindu','Pool record #95','Orthopedics','Telangana','Mr','Unit 1','admin',2,NULL,NULL,NULL,NULL,NULL),(3,'H.No 63-22, MG Road, Begumpet',45,'Y','Begumpet','New',0.00,'Nizamabad',0.00,'India','2026-12-03 11:08:58.856270','admin','SYSTEM','1981-06-26','Dr. Divya','Mohan Reddy','Free','Shreya','Female','Reddy','Mohan','9848007263','Usha Reddy',0.00,'OP-202612030003','General','PMRN-202612030003','2026-12-03','Muslim','Pool record #54','Orthopedics','Telangana','Mrs','Unit 3','admin',3,NULL,NULL,NULL,NULL,NULL),(4,'H.No 23-91, Nehru Nagar, Dilsukhnagar',19,'Y','Dilsukhnagar','New',0.00,'Nizamabad',0.00,'India','2026-12-03 11:08:58.896763','admin','SYSTEM','2007-05-06','Dr. Anitha Rao','Venkatesh Varma','Free','Shreya','Female','Varma','Sri','9848001843','Vijaya Varma',0.00,'OP-202612030004','General','PMRN-202612030004','2026-12-03','Muslim','Pool record #14','General Medicine','Telangana','Ms','Unit 2','admin',4,NULL,NULL,NULL,NULL,NULL),(5,'H.No 58-24, Nehru Nagar, Ameerpet',12,'Y','Ameerpet','New',0.00,'Karimnagar',0.00,'India','2026-12-03 11:08:58.964042','admin','SYSTEM','2014-09-26','Dr. Arun','Bhaskar Kulkarni','Free','Rohan','Male','Kulkarni',NULL,'9848006585','Shanti Kulkarni',0.00,'OP-202612030005','General','PMRN-202612030005','2026-12-03','Other','Pool record #49','Pediatrics','Telangana','Mr','Unit 1','admin',5,NULL,NULL,NULL,NULL,NULL),(6,'H.No 35-67, Main Road, Madhapur',9,'Y','Madhapur','Review',0.00,'Hyderabad',0.00,'India','2026-12-03 11:08:59.011223','admin','SYSTEM','2017-07-13','Dr. Arun','Raghava Verma','Free','Aishwarya','Female','Verma','Rao','9848003457','Kalyani Verma',0.00,'OP-202612030006','General','PMRN-202612030006','2026-12-03','Christian','Pool record #26','Pediatrics','Telangana','Baby','Unit 2','admin',6,NULL,NULL,NULL,NULL,NULL),(7,'H.No 24-20, Gandhi Chowk, Begumpet',74,'Y','Begumpet','Review',0.00,'Warangal',0.00,'India','2026-12-03 11:08:59.056245','admin','SYSTEM','1952-02-28','Dr. Anitha Rao','Prakash Naidu','Free','Deepak','Male','Naidu','Rao','9848001919','Kalyani Naidu',0.00,'OP-202612030007','General','PMRN-202612030007','2026-12-03','Other','Pool record #15','General Medicine','Telangana','Mr','Unit 2','admin',7,NULL,NULL,NULL,NULL,NULL),(8,'H.No 89-38, Green Park Avenue, Gachibowli',27,'Y','Gachibowli','Review',0.00,'Hyderabad',0.00,'India','2026-12-03 11:08:59.097939','admin','SYSTEM','1999-09-01','Dr. Divya','Bhaskar Goud','Free','Neha','Female','Goud','Reddy','9848010870','Shanti Goud',0.00,'OP-202612030008','General','PMRN-202612030008','2026-12-03','Other','Pool record #80','Orthopedics','Telangana','Mrs','Unit 1','admin',8,NULL,NULL,NULL,NULL,NULL),(9,'H.No 49-82, Main Road, Banjara Hills',79,'Y','Banjara Hills','Follow-up',0.00,'Khammam',0.00,'India','2026-12-03 11:08:59.138107','admin','SYSTEM','1947-02-26','Dr. Ramesh Kumar','Satyanarayana Choudhary','Free','Swathi','Female','Choudhary','Prasad','9848005424','Kalyani Choudhary',0.00,'OP-202612030009','General','PMRN-202612030009','2026-12-03','Christian','Pool record #40','General Medicine','Telangana','Mrs','Unit 2','admin',9,NULL,NULL,NULL,NULL,NULL),(10,'H.No 32-73, Lake View Colony, Madhapur',77,'Y','Madhapur','Follow-up',0.00,'Warangal',0.00,'India','2026-12-03 11:08:59.177366','admin','SYSTEM','1949-05-08','Dr. Kiran Kumar','Surya Verma','Free','Arjun','Male','Verma','Reddy','9848003036','Padma Verma',0.00,'OP-202612030010','General','PMRN-202612030010','2026-12-03','Other','Pool record #23','Orthopedics','Telangana','Mr','Unit 3','admin',10,NULL,NULL,NULL,NULL,NULL),(11,'H.No 47-64, Nehru Nagar, Gachibowli',14,'Y','Gachibowli','New',0.00,'Khammam',0.00,'India','2026-12-03 11:08:59.218357','admin','SYSTEM','2012-07-29','Dr. Lakshmi','Rama Krishna Naidu','Free','Pavani','Female','Naidu','Prasad','9848005120','Annapurna Naidu',0.00,'OP-202612030011','General','PMRN-202612030011','2026-12-03','Christian','Pool record #38','Pediatrics','Telangana','Ms','Unit 1','admin',11,NULL,NULL,NULL,NULL,NULL),(12,'H.No 12-29, MG Road, Banjara Hills',10,'Y','Banjara Hills','Follow-up',0.00,'Karimnagar',0.00,'India','2026-12-03 11:08:59.261318','admin','SYSTEM','2016-09-27','Dr. Lakshmi','Satyanarayana Varma','Free','Arjun','Male','Varma','Prasad','9848000281','Usha Varma',0.00,'OP-202612030012','General','PMRN-202612030012','2026-12-03','Muslim','Pool record #3','Pediatrics','Telangana','Master','Unit 3','admin',12,NULL,NULL,NULL,NULL,NULL),(13,'siddipet',29,'Y',NULL,'New',0.00,'Siddipet',0.00,'India','2026-12-03 12:31:46.277363','admin','ACTUAL',NULL,'General Medicine',NULL,'Free','lucky','Male','k',NULL,NULL,NULL,0.00,'OP-202612030013','General','PMRN-202612030013','2026-12-03',NULL,NULL,'General Medicine','Telangana','Mr','Unit - 1','admin',15,NULL,NULL,NULL,NULL,NULL),(14,'siddipet',32,'Y',NULL,'New',0.00,'Siddipet',100.00,'India','2026-12-05 11:43:55.794352','admin','ACTUAL','1994-07-26','General Medicine','nagabhushanam reddy','Cash','subba reddy','Male','b',NULL,'9502423408',NULL,100.00,'OP-202612050001','General','PMRN-202612050001','2026-12-05','Hindu','no','General Medicine','Telangana','Mr','Unit - 1','admin',16,NULL,NULL,NULL,NULL,NULL),(15,'H.No 57-55, Green Park Avenue, Dilsukhnagar',13,'Y','Dilsukhnagar','New',0.00,'Hyderabad',0.00,'India','2026-12-05 11:49:05.916742','admin','SYSTEM','2013-06-08','Dr. Lakshmi','Subba Rao Sharma','Free','Pavani','Female','Sharma','Chandra','9848006447','Radha Sharma',0.00,'OP-202612050002','General','PMRN-202612050002','2026-12-05','Muslim','Pool record #48','Pediatrics','Telangana','Ms','Unit 3','admin',17,NULL,NULL,NULL,NULL,NULL),(16,'H.No 92-19, Green Park Avenue, Miyapur',72,'Y','Miyapur','New',0.00,'Nizamabad',0.00,'India','2026-12-05 11:49:05.982898','admin','SYSTEM','1954-10-07','Dr. Divya','Narasimha Rao','Free','Karthik','Male','Rao','Mohan','9848011237','Saroja Rao',0.00,'OP-202612050003','General','PMRN-202612050003','2026-12-05','Christian','Pool record #83','Orthopedics','Telangana','Mr','Unit 2','admin',18,NULL,NULL,NULL,NULL,NULL),(17,'H.No 106-99, MG Road, Begumpet',10,'Y','Begumpet','New',0.00,'Warangal',0.00,'India','2026-12-05 11:49:06.028729','admin','SYSTEM','2016-05-01','Dr. Arun','Narasimha Choudhary','Free','Pranav','Male','Choudhary','Mohan','9848013188','Saroja Choudhary',0.00,'OP-202612050004','General','PMRN-202612050004','2026-12-05','Christian','Pool record #97','Pediatrics','Telangana','Master','Unit 2','admin',19,NULL,NULL,NULL,NULL,NULL),(18,'H.No 79-50, MG Road, Begumpet',65,'Y','Begumpet','New',0.00,'Karimnagar',0.00,'India','2026-12-05 11:49:06.071091','admin','SYSTEM','1961-08-05','General Medicine','Rama Krishna Patel','Free','Kavya','Female','Patel','Sri','9848009479','Padma Patel',0.00,'OP-202612050005','General','PMRN-202612050005','2026-12-05','Muslim','Pool record #70','General Medicine','Telangana','Mrs','Unit 3','admin',20,NULL,NULL,NULL,NULL,NULL),(19,'H.No 38-1, Nehru Nagar, Begumpet',79,'Y','Begumpet','New',0.00,'Nizamabad',0.00,'India','2026-12-05 11:49:06.135131','admin','SYSTEM','1947-05-10','Dr. Kiran Kumar','Rama Krishna Rao','Free','Vivaan','Male','Rao','Kumar','9848003854','Vijaya Rao',0.00,'OP-202612050007','General','PMRN-202612050006','2026-12-05','Hindu','Pool record #29','Orthopedics','Telangana','Mr','Unit 2','admin',21,NULL,NULL,NULL,NULL,NULL),(20,'H.No 42-92, Banjara Lane, Madhapur',49,'Y','Madhapur','New',0.00,'Hyderabad',0.00,'India','2026-12-05 11:49:06.188761','admin','SYSTEM','1977-10-19','Dr. Ramesh Kumar','Narasimha Iyer','Free','Srinivas','Male','Iyer','Devi','9848004406','Saroja Iyer',0.00,'OP-202612050008','General','PMRN-202612050007','2026-12-05','Other','Pool record #33','General Medicine','Telangana','Mr','Unit 1','admin',22,NULL,NULL,NULL,NULL,NULL),(21,'H.No 76-34, Banjara Lane, Ameerpet',16,'Y','Ameerpet','New',0.00,'Warangal',0.00,'India','2026-12-05 11:49:06.278654','admin','SYSTEM','2010-06-29','Dr. Kiran Kumar','Narasimha Nair','Free','Nikhil','Male','Nair','Mohan','9848009106','Usha Nair',0.00,'OP-202612050011','General','PMRN-202612050008','2026-12-05','Hindu','Pool record #67','General Medicine','Telangana','Mr','Unit 2','admin',23,NULL,NULL,NULL,NULL,NULL),(22,'H.No 52-50, Banjara Lane, Secunderabad',11,'Y','Secunderabad','New',0.00,'Hyderabad',0.00,'India','2026-12-05 11:49:06.318354','admin','SYSTEM','2015-10-03','Dr. Lakshmi','Prakash Rao','Free','Teja','Male','Rao','Chandra','9848005787','Sridevi Rao',0.00,'OP-202612050012','General','PMRN-202612050009','2026-12-05','Muslim','Pool record #43','Pediatrics','Telangana','Master','Unit 1','admin',24,NULL,NULL,NULL,NULL,NULL),(23,'H.No 97-20, Station Road, Banjara Hills',34,'Y','Banjara Hills','New',0.00,'Hyderabad',0.00,'India','2026-12-05 11:49:06.356448','admin','SYSTEM','1992-02-13','Dr. Kiran Kumar','Venkatesh Iyer','Free','Nandini','Female','Iyer','Kumar','9848011942','Madhavi Iyer',0.00,'OP-202612050013','General','PMRN-202612050010','2026-12-05','Muslim','Pool record #88','Orthopedics','Telangana','Mrs','Unit 1','admin',25,NULL,NULL,NULL,NULL,NULL),(24,'H.No 71-64, Temple Street, Ameerpet',60,'Y','Ameerpet','New',0.00,'Khammam',0.00,'India','2026-12-05 11:49:06.399139','admin','SYSTEM','1966-07-29','General Medicine','Satyanarayana Sharma','Free','Neha','Female','Sharma','Sri','9848008372','Saroja Sharma',0.00,'OP-202612050014','General','PMRN-202612050011','2026-12-05','Hindu','Pool record #62','General Medicine','Telangana','Mrs','Unit 3','admin',26,NULL,NULL,NULL,NULL,NULL),(25,'H.No 108-13, Main Road, Dilsukhnagar',27,'Y','Dilsukhnagar','New',0.00,'Karimnagar',0.00,'India','2026-12-05 11:49:06.439387','admin','SYSTEM','1999-02-11','Dr. Anitha Rao','Narasimha Singh','Free','Varun','Male','Singh','Rao','9848013488','Shanti Singh',0.00,'OP-202612050015','General','PMRN-202612050012','2026-12-05','Other','Pool record #99','General Medicine','Telangana','Mr','Unit 1','admin',27,NULL,NULL,NULL,NULL,NULL),(26,'H.No 107-18, Temple Street, Ameerpet',14,'Y','Ameerpet','New',0.00,'Karimnagar',0.00,'India','2026-12-05 11:49:06.498514','admin','SYSTEM','2012-07-02','Dr. Arun','Rama Krishna Joshi','Free','Shreya','Female','Joshi','Reddy','9848013376','Madhavi Joshi',0.00,'OP-202612050017','General','PMRN-202612050013','2026-12-05','Christian','Pool record #98','Pediatrics','Telangana','Ms','Unit 3','admin',28,NULL,NULL,NULL,NULL,NULL),(27,'H.No 22-46, Temple Street, Jubilee Hills',14,'Y','Jubilee Hills','New',0.00,'Khammam',0.00,'India','2026-12-05 11:49:06.649016','admin','SYSTEM','2011-12-10','Dr. Arun','Bhaskar Babu','Free','Rajesh','Male','Babu','Chandra','9848001648','Radha Babu',0.00,'OP-202612050023','General','PMRN-202612050014','2026-12-05','Hindu','Pool record #13','Pediatrics','Telangana','Mr','Unit 3','admin',29,NULL,NULL,NULL,NULL,NULL),(28,'H.No 45-88, Lake View Colony, Madhapur',47,'Y','Madhapur','New',0.00,'Nizamabad',0.00,'India','2026-12-05 11:49:06.686726','admin','SYSTEM','1979-02-26','Dr. Kiran Kumar','Narasimha Kulkarni','Free','Divya','Female','Kulkarni','Rao','9848004824','Vijaya Kulkarni',0.00,'OP-202612050024','General','PMRN-202612050015','2026-12-05','Other','Pool record #36','Orthopedics','Telangana','Mrs','Unit 3','admin',30,NULL,NULL,NULL,NULL,NULL),(29,'H.No 66-4, MG Road, Secunderabad',68,'Y','Secunderabad','New',0.00,'Warangal',0.00,'India','2026-12-05 11:49:06.727888','admin','SYSTEM','1958-04-07','Dr. Divya','Venkatesh Joshi','Free','Srinivas','Male','Joshi','Prasad','9848007693','Radha Joshi',0.00,'OP-202612050025','General','PMRN-202612050016','2026-12-05','Christian','Pool record #57','Orthopedics','Telangana','Mr','Unit 3','admin',31,NULL,NULL,NULL,NULL,NULL),(30,'H.No 50-34, Main Road, Begumpet',36,'Y','Begumpet','New',0.00,'Nizamabad',0.00,'India','2026-12-05 16:09:53.177274','admin','SYSTEM','1990-01-08','Dr. On Duty','Venkatesh Das','Free','Siddharth','Male','Das','Devi','9848005481','Annapurna Das',0.00,'OP-202612050028','General','PMRN-202612050017','2026-12-05','Other','Pool record #41','Emergency Medicine','Telangana','Mr','Unit 1','admin',34,NULL,NULL,NULL,NULL,NULL),(31,'H.No 82-30, Main Road, Miyapur',58,'Y','Miyapur','New',0.00,'Khammam',0.00,'India','2026-12-05 16:09:53.371834','admin','SYSTEM','1968-11-03','Dr. On Duty','Subba Rao Singh','Free','Deepak','Male','Singh','Prasad','9848009908','Sridevi Singh',0.00,'OP-202612050029','General','PMRN-202612050018','2026-12-05','Muslim','Pool record #73','Dermatology','Telangana','Mr','Unit 2','admin',35,NULL,NULL,NULL,NULL,NULL),(32,'H.No 41-34, Lake View Colony, Secunderabad',43,'Y','Secunderabad','New',0.00,'Hyderabad',0.00,'India','2026-12-05 16:09:53.701505','admin','SYSTEM','1983-04-09','Dr. On Duty','Satyanarayana Goud','Free','Meghana','Female','Goud','Reddy','9848004317','Vijaya Goud',0.00,'OP-202612050031','General','PMRN-202612050019','2026-12-05','Other','Pool record #32','Emergency Medicine','Telangana','Mrs','Unit 3','admin',36,NULL,NULL,NULL,NULL,NULL),(33,'H.No 73-46, Housing Board Colony, Secunderabad',67,'Y','Secunderabad','New',0.00,'Hyderabad',0.00,'India','2026-12-05 16:09:53.823930','admin','SYSTEM','1959-01-21','Dr. On Duty','Prakash Rao','Free','Kavya','Female','Rao','Mohan','9848008709','Madhavi Rao',0.00,'OP-202612050033','General','PMRN-202612050020','2026-12-05','Muslim','Pool record #64','Dermatology','Telangana','Mrs','Unit 3','admin',37,NULL,NULL,NULL,NULL,NULL),(34,'H.No 44-53, Housing Board Colony, Gachibowli',18,'Y','Gachibowli','New',0.00,'Karimnagar',0.00,'India','2026-12-05 16:10:06.422699','admin','SYSTEM','2008-01-19','Dr. On Duty','Bhaskar Reddy','Free','Kalyan','Male','Reddy','Babu','9848004691','Padma Reddy',0.00,'OP-202612050036','General','PMRN-202612050021','2026-12-05','Hindu','Pool record #35','Dermatology','Telangana','Mr','Unit 3','admin',38,NULL,NULL,NULL,NULL,NULL),(35,'H.No 30-95, Temple Street, Secunderabad',45,'Y','Secunderabad','New',0.00,'Warangal',0.00,'India','2026-12-05 16:10:06.466486','admin','SYSTEM','1981-02-19','Dr. On Duty','Prakash Nair','Free','Harsha','Male','Nair',NULL,'9848002762','Shanti Nair',0.00,'OP-202612050037','General','PMRN-202612050022','2026-12-05','Muslim','Pool record #21','Dermatology','Telangana','Mr','Unit 3','admin',39,NULL,NULL,NULL,NULL,NULL),(36,'H.No 10-97, Station Road, Gachibowli',46,'Y','Gachibowli','New',0.00,'Nizamabad',0.00,'India','2026-12-05 16:10:06.508610','admin','SYSTEM','1980-05-27','Dr. Subba Reddy','Surya Babu','Free','Aditya','Male','Babu',NULL,'9848000079','Sridevi Babu',0.00,'OP-202612050038','General','PMRN-202612050023','2026-12-05','Muslim','Pool record #1','ENT','Telangana','Mr','Unit 2','admin',40,NULL,NULL,NULL,NULL,NULL),(37,'H.No 81-42, MG Road, Dilsukhnagar',69,'Y','Dilsukhnagar','New',0.00,'Warangal',0.00,'India','2026-12-05 16:10:06.576282','admin','SYSTEM','1957-01-15','Dr. On Duty','Mohan Menon','Free','Sneha','Female','Menon','Rao','9848009774','Kalyani Menon',0.00,'OP-202612050040','General','PMRN-202612050024','2026-12-05','Hindu','Pool record #72','Emergency Medicine','Telangana','Mrs','Unit 1','admin',41,NULL,NULL,NULL,NULL,NULL),(38,'H.No 67-23, Temple Street, Banjara Hills',52,'Y','Banjara Hills','New',0.00,'Nizamabad',0.00,'India','2026-12-05 16:10:06.643112','admin','SYSTEM','1974-02-24','Dr. Subba Reddy','Bhaskar Varma','Free','Harika','Female','Varma','Sri','9848007877','Shanti Varma',0.00,'OP-202612050042','General','PMRN-202612050025','2026-12-05','Muslim','Pool record #58','ENT','Telangana','Mrs','Unit 3','admin',42,NULL,NULL,NULL,NULL,NULL),(39,'H.No 94-46, Green Park Avenue, Jubilee Hills',71,'Y','Jubilee Hills','New',0.00,'Karimnagar',0.00,'India','2026-12-05 16:10:06.731324','admin','SYSTEM','1955-10-05','Dr. On Duty','Mohan Goud','Free','Varun','Male','Goud','Devi','9848011552','Sridevi Goud',0.00,'OP-202612050045','General','PMRN-202612050026','2026-12-05','Muslim','Pool record #85','Emergency Medicine','Telangana','Mr','Unit 3','admin',43,NULL,NULL,NULL,NULL,NULL),(40,'H.No 103-58, Banjara Lane, Dilsukhnagar',47,'Y','Dilsukhnagar','New',0.00,'Warangal',0.00,'India','2026-12-05 16:10:06.776109','admin','SYSTEM','1979-09-11','Dr. On Duty','Venkatesh Patel','Free','Bhavana','Female','Patel','Chandra','9848012828','Madhavi Patel',0.00,'OP-202612050046','General','PMRN-202612050027','2026-12-05','Christian','Pool record #94','Dermatology','Telangana','Mrs','Unit 1','admin',44,NULL,NULL,NULL,NULL,NULL),(41,'Mittapally, Siddipet, Siddipet, Telangana, India, 502375',26,'Y',NULL,'New',0.00,'Siddipet',300.00,'India','2026-12-05 16:40:24.537450','admin','ACTUAL','2000-06-10','Dr. Subba Reddy','raju','Cash','lucky','Male','k',NULL,'900000003',NULL,300.00,'OP-202612050047','General','PMRN-202612050028','2026-12-05','Hindu',NULL,'ENT','Telangana','Mr','unit - 11','admin',45,'212235211212',NULL,'Single',_binary '\0',NULL),(42,'Mittapally, Siddipet, Siddipet, Telangana, India, 502375',30,'Y',NULL,'New',0.00,'Siddipet',300.00,'India','2026-12-05 17:07:03.557765','admin','ACTUAL',NULL,'Dr. Subba Reddy','raju','Cash','srinivas','Male','s',NULL,'9848533365',NULL,300.00,'202612050001','General','202612050029','2026-12-05','Hindu',NULL,'ENT','Telangana','Mr','unit - 11','admin',46,NULL,'fdf2323','Married',_binary '','MLC1'),(43,'Medak, Medak, Medak, Telangana, India',20,'Y',NULL,'New',0.00,'Medak',0.00,'India','2026-12-05 19:30:41.260283','admin','ACTUAL',NULL,'Dr. Ramesh Kumar','lucky','Cash','jashwanth','Male','k',NULL,NULL,NULL,0.00,'202612050002','General','202612050030','2026-12-05','Hindu',NULL,'General Medicine','Telangana','Mr','Unit - 1','admin',47,NULL,NULL,'Single',_binary '\0',NULL),(44,'Mittapally, Siddipet, Siddipet, Telangana, India, 502375',25,'Y',NULL,'New',0.00,'Siddipet',0.00,'India','2026-12-05 21:49:48.589857','admin','ACTUAL',NULL,'Dr. Ramesh Kumar','srinivas','Cash','santhosh','Male','a',NULL,'6752365425',NULL,0.00,'202612050003','General','202612050031','2026-12-05','Hindu',NULL,'General Medicine','Telangana','Mr','Unit - 1','admin',48,'252336554233','new123','Single',_binary '','MLC2'),(45,'H.No 96-63, Gandhi Chowk, Secunderabad',72,'Y','Secunderabad','New',0.00,'Hyderabad',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','1954-08-17','Dr. Anitha Rao','Surya Kulkarni','Free','Deepak','Male','Kulkarni','Sri','9848011818','Shanti Kulkarni',0.00,'202612040006','General','202612040001','2026-12-04','Muslim','Pool record #87','General Medicine','Telangana','Mr','Unit 2','admin',49,NULL,NULL,NULL,_binary '\0',NULL),(46,'H.No 11-63, Main Road, Begumpet',76,'Y','Begumpet','New',0.00,'Karimnagar',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','1950-08-05','General Medicine','Raghava Rao','Free','Lakshmi','Female','Rao','Sri','9848000144','Annapurna Rao',0.00,'202612040007','General','202612040002','2026-12-04','Other','Pool record #2','General Medicine','Telangana','Mrs','Unit 1','admin',50,NULL,NULL,NULL,_binary '\0',NULL),(47,'H.No 87-55, Banjara Lane, Banjara Hills',38,'Y','Banjara Hills','New',0.00,'Nizamabad',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','1988-10-15','Dr. On Duty','Surya Verma','Free','Pavani','Female','Verma','Kumar','9848010610','Saroja Verma',0.00,'202612040008','General','202612040003','2026-12-04','Other','Pool record #78','General Surgery','Telangana','Mrs','Unit 3','admin',51,NULL,NULL,NULL,_binary '\0',NULL),(48,'H.No 83-53, Banjara Lane, Jubilee Hills',67,'Y','Jubilee Hills','New',0.00,'Warangal',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','1959-07-24','Dr. On Duty','Prakash Menon','Free','Neha','Female','Menon','Mohan','9848010018','Madhavi Menon',0.00,'202612040009','General','202612040004','2026-12-04','Muslim','Pool record #74','Dermatology','Telangana','Mrs','Unit 2','admin',52,NULL,NULL,NULL,_binary '\0',NULL),(49,'H.No 20-6, MG Road, Begumpet',46,'Y','Begumpet','New',0.00,'Hyderabad',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','1980-01-20','Dr. On Duty','Raghava Bhat','Free','Srinivas','Male','Bhat','Prasad','9848001413','Sridevi Bhat',0.00,'202612040010','General','202612040005','2026-12-04','Christian','Pool record #11','Emergency Medicine','Telangana','Mr','Unit 1','admin',53,NULL,NULL,NULL,_binary '\0',NULL),(50,'H.No 90-80, Temple Street, Dilsukhnagar',65,'Y','Dilsukhnagar','New',0.00,'Hyderabad',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','1961-09-19','Dr. Subba Reddy','Rama Krishna Singh','Free','Siddharth','Male','Singh','Devi','9848011025','Saroja Singh',0.00,'202612040014','General','202612040006','2026-12-04','Muslim','Pool record #81','ENT','Telangana','Mr','Unit 2','admin',54,NULL,NULL,NULL,_binary '\0',NULL),(51,'H.No 70-16, Main Road, Dilsukhnagar',21,'Y','Dilsukhnagar','New',0.00,'Karimnagar',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','2005-10-26','Dr. On Duty','Satyanarayana Nair','Free','Vikram','Male','Nair','Chandra','9848008227','Shanti Nair',0.00,'202612040016','General','202612040007','2026-12-04','Other','Pool record #61','General Surgery','Telangana','Mr','Unit 2','admin',55,NULL,NULL,NULL,_binary '\0',NULL),(52,'H.No 31-92, Station Road, Dilsukhnagar',21,'Y','Dilsukhnagar','New',0.00,'Karimnagar',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','2005-10-21','General Medicine','Bhaskar Goud','Free','Sneha','Female','Goud','Mohan','9848002882','Annapurna Goud',0.00,'202612040017','General','202612040008','2026-12-04','Other','Pool record #22','General Medicine','Telangana','Ms','Unit 1','admin',56,NULL,NULL,NULL,_binary '\0',NULL),(53,'H.No 46-63, Gandhi Chowk, Kukatpally',57,'Y','Kukatpally','New',0.00,'Khammam',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','1969-07-13','Dr. Ramesh Kumar','Narasimha Sharma','Free','Srinivas','Male','Sharma','Mohan','9848004964','Vijaya Sharma',0.00,'202612040018','General','202612040009','2026-12-04','Other','Pool record #37','General Medicine','Telangana','Mr','Unit 3','admin',57,NULL,NULL,NULL,_binary '\0',NULL),(54,'H.No 25-66, Housing Board Colony, Banjara Hills',20,'Y','Banjara Hills','New',0.00,'Karimnagar',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','2006-10-09','Dr. On Duty','Bhaskar Rao','Free','Shreya','Female','Rao','Rao','9848002124','Madhavi Rao',0.00,'202612040019','General','202612040010','2026-12-04','Other','Pool record #16','General Surgery','Telangana','Ms','Unit 2','admin',58,NULL,NULL,NULL,_binary '\0',NULL),(55,'H.No 54-37, Nehru Nagar, Miyapur',32,'Y','Miyapur','New',0.00,'Karimnagar',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','1994-01-05','Dr. On Duty','Narasimha Kulkarni','Free','Varun','Male','Kulkarni','Prasad','9848006101','Kalyani Kulkarni',0.00,'202612040021','General','202612040011','2026-12-04','Muslim','Pool record #45','General Surgery','Telangana','Mr','Unit 3','admin',59,NULL,NULL,NULL,_binary '\0',NULL),(56,'H.No 84-88, Green Park Avenue, Jubilee Hills',78,'Y','Jubilee Hills','New',0.00,'Khammam',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','1948-09-15','Dr. On Duty','Venkatesh Nair','Free','Sai','Male','Nair','Mohan','9848010202','Sridevi Nair',0.00,'202612040023','General','202612040012','2026-12-04','Other','Pool record #75','Dermatology','Telangana','Mr','Unit 1','admin',60,NULL,NULL,NULL,_binary '\0',NULL),(57,'H.No 39-48, Temple Street, Madhapur',49,'Y','Madhapur','New',0.00,'Khammam',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','1977-09-24','Dr. Subba Reddy','Subba Rao Patel','Free','Priya','Female','Patel','Mohan','9848004026','Shanti Patel',0.00,'202612040024','General','202612040013','2026-12-04','Hindu','Pool record #30','ENT','Telangana','Mrs','Unit 2','admin',61,NULL,NULL,NULL,_binary '\0',NULL),(58,'H.No 16-19, Green Park Avenue, Begumpet',43,'Y','Begumpet','New',0.00,'Karimnagar',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','1983-11-10','Dr. Divya','Surya Iyer','Free','Vikram','Male','Iyer','Sri','9848000834','Padma Iyer',0.00,'202612040026','General','202612040014','2026-12-04','Other','Pool record #7','Orthopedics','Telangana','Mr','Unit 2','admin',62,NULL,NULL,NULL,_binary '\0',NULL),(59,'H.No 29-5, Temple Street, Dilsukhnagar',76,'Y','Dilsukhnagar','New',0.00,'Warangal',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','1950-04-10','Dr. On Duty','Raghava Kulkarni','Free','Keerthi','Female','Kulkarni','Babu','9848002609','Saroja Kulkarni',0.00,'202612040027','General','202612040015','2026-12-04','Other','Pool record #20','General Surgery','Telangana','Mrs','Unit 3','admin',63,NULL,NULL,NULL,_binary '\0',NULL),(60,'H.No 19-13, Temple Street, Kukatpally',63,'Y','Kukatpally','New',0.00,'Karimnagar',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','1963-10-31','Dr. On Duty','Bhaskar Babu','Free','Pavani','Female','Babu',NULL,'9848001301','Saroja Babu',0.00,'202612040028','General','202612040016','2026-12-04','Muslim','Pool record #10','Emergency Medicine','Telangana','Mrs','Unit 1','admin',64,NULL,NULL,NULL,_binary '\0',NULL),(61,'H.No 85-74, Main Road, Miyapur',63,'Y','Miyapur','New',0.00,'Warangal',0.00,'India','2026-12-04 10:04:00.000000','admin','SYSTEM','1963-11-30','Dr. Divya','Mohan Iyer','Free','Sneha','Female','Iyer','Rao','9848010343','Saroja Iyer',0.00,'202612040029','General','202612040017','2026-12-04','Muslim','Pool record #76','Orthopedics','Telangana','Mrs','Unit 1','admin',65,NULL,NULL,NULL,_binary '\0',NULL);
/*!40000 ALTER TABLE `patients` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `print_template`
--

DROP TABLE IF EXISTS `print_template`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `print_template` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `contact_numbers` varchar(120) DEFAULT NULL,
  `custom_css` longtext,
  `custom_html` longtext,
  `document_title` varchar(160) NOT NULL,
  `footer_text` varchar(300) DEFAULT NULL,
  `hospital_address` varchar(300) DEFAULT NULL,
  `hospital_name` varchar(160) NOT NULL,
  `hospital_subtitle` varchar(200) DEFAULT NULL,
  `left_fields_json` text,
  `logo_data_url` longtext,
  `module_name` varchar(32) NOT NULL,
  `paper_size` varchar(24) NOT NULL,
  `right_fields_json` text,
  `show_investigations_rail` bit(1) NOT NULL,
  `show_rx_symbol` bit(1) NOT NULL,
  `template_code` varchar(48) NOT NULL,
  `template_name` varchar(120) NOT NULL,
  `use_custom_html` bit(1) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_print_template_code` (`template_code`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `print_template`
--

LOCK TABLES `print_template` WRITE;
/*!40000 ALTER TABLE `print_template` DISABLE KEYS */;
INSERT INTO `print_template` VALUES (1,'2026-12-04 10:42:03.896427','SYSTEM','2026-12-04 10:42:03.896427','SYSTEM',_binary '','9876543210, 9123456789','.slip-header { display: flex; align-items: flex-start; gap: 14px; margin-bottom: 10px; }\n.slip-logo { width: 72px; flex-shrink: 0; }\n.slip-title-block { flex: 1; text-align: center; }\n.slip-contact { text-align: right; font-size: 12px; font-weight: 700; margin-bottom: 4px; }\n.slip-hosp-name { margin: 0; font-size: 21px; font-weight: 800; letter-spacing: 0.4px; }\n.slip-hosp-sub { font-size: 13px; font-weight: 700; margin-top: 2px; }\n.slip-hosp-addr { font-size: 12px; margin-top: 2px; }\n.slip-doc-title { margin-top: 8px; font-size: 14px; font-weight: 800; }\n.slip-doc-title span { border-bottom: 1.5px solid #111; padding-bottom: 1px; }\n.slip-meta-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; font-size: 12px; line-height: 1.55; margin: 10px 0; }\n.slip-divider { border: none; border-top: 1.5px solid #111; margin: 8px 0 0; }\n.slip-clinical-body { display: grid; grid-template-columns: 155px 1fr; min-height: 520px; }\n.slip-investigations { border-right: 1.5px solid #111; padding: 10px 8px; }\n.slip-inv-heading { font-size: 11px; font-weight: 800; letter-spacing: 0.4px; }\n.slip-rx-pad { padding: 8px 14px; }\n.slip-rx-symbol { font-size: 28px; font-weight: 700; }\n.slip-footer { text-align: right; font-size: 11px; padding-top: 12px; }','<div class=\"slip-header\">\n  <div class=\"slip-logo\">{{logoImg}}</div>\n  <div class=\"slip-title-block\">\n    <div class=\"slip-contact\"><u>Contact No : {{contactNumbers}}</u></div>\n    <h1 class=\"slip-hosp-name\">{{hospitalName}}</h1>\n    <div class=\"slip-hosp-sub\">{{hospitalSubtitle}}</div>\n    <div class=\"slip-hosp-addr\">{{hospitalAddress}}</div>\n    <div class=\"slip-doc-title\"><span>{{documentTitle}}</span></div>\n  </div>\n</div>\n<div class=\"slip-meta-grid\">\n  <div>\n    <div><strong>P.M.R.N</strong> : {{pmrn}}</div>\n    <div><strong>OP.ID</strong> : {{opid}}</div>\n    <div><strong>Name</strong> : {{patientName}}</div>\n    <div><strong>Guardian</strong> : {{guardian}}</div>\n    <div><strong>Patient Type</strong> : {{patientType}}</div>\n    <div><strong>Address</strong> : {{address}}</div>\n  </div>\n  <div>\n    <div><strong>Date</strong> : {{visitDateTime}}</div>\n    <div><strong>Age-Sex</strong> : {{ageSex}}</div>\n    <div><strong>Department</strong> : {{department}}</div>\n    <div><strong>Unit</strong> : {{unit}}</div>\n    <div><strong>Mobile No</strong> : {{mobile}}</div>\n    <div><strong>Doctor</strong> : {{doctor}}</div>\n    <div><strong>Fee</strong> : {{fee}}</div>\n    <div><strong>Provisional Diagnosis</strong> : {{diagnosis}}</div>\n  </div>\n</div>\n<hr class=\"slip-divider\" />\n<div class=\"slip-clinical-body\">\n  <div class=\"slip-investigations\">\n    <div class=\"slip-inv-heading\">INVESTIGATIONS</div>\n    <div class=\"slip-inv-hint\"></div>\n  </div>\n  <div class=\"slip-rx-pad\">\n    <div class=\"slip-rx-symbol\">&#8478;</div>\n  </div>\n</div>\n<div class=\"slip-footer\">{{footerText}}</div>','NEW : OUT PATIENT REGISTRATION','Doctor Signature & Date','Main Road, Sector 4, Hyderabad, T.S. - 500001','HOSPITAL','MULTI SPECIALITY HOSPITAL','[{\"key\":\"pmrn\",\"label\":\"P.M.R.N\",\"enabled\":true},{\"key\":\"opid\",\"label\":\"OP.ID\",\"enabled\":true},{\"key\":\"patientName\",\"label\":\"Name\",\"enabled\":true},{\"key\":\"guardian\",\"label\":\"Guardian\",\"enabled\":true},{\"key\":\"patientType\",\"label\":\"Patient Type\",\"enabled\":true},{\"key\":\"address\",\"label\":\"Address\",\"enabled\":true}]',NULL,'OP','A4','[{\"key\":\"visitDateTime\",\"label\":\"Date\",\"enabled\":true},{\"key\":\"ageSex\",\"label\":\"Age-Sex\",\"enabled\":true},{\"key\":\"department\",\"label\":\"Department\",\"enabled\":true},{\"key\":\"unit\",\"label\":\"Unit\",\"enabled\":true},{\"key\":\"mobile\",\"label\":\"Mobile No\",\"enabled\":true},{\"key\":\"doctor\",\"label\":\"Doctor\",\"enabled\":true},{\"key\":\"fee\",\"label\":\"Fee\",\"enabled\":true},{\"key\":\"diagnosis\",\"label\":\"Provisional Diagnosis\",\"enabled\":true}]',_binary '',_binary '','OP_NEW_SLIP','New OP Registration Slip',_binary '\0'),(2,'2026-12-04 10:42:03.982906','SYSTEM','2026-12-04 10:42:03.982906','SYSTEM',_binary '','9876543210, 9123456789','.slip-header { display: flex; align-items: flex-start; gap: 14px; margin-bottom: 10px; }\n.slip-logo { width: 72px; flex-shrink: 0; }\n.slip-title-block { flex: 1; text-align: center; }\n.slip-contact { text-align: right; font-size: 12px; font-weight: 700; margin-bottom: 4px; }\n.slip-hosp-name { margin: 0; font-size: 21px; font-weight: 800; letter-spacing: 0.4px; }\n.slip-hosp-sub { font-size: 13px; font-weight: 700; margin-top: 2px; }\n.slip-hosp-addr { font-size: 12px; margin-top: 2px; }\n.slip-doc-title { margin-top: 8px; font-size: 14px; font-weight: 800; }\n.slip-doc-title span { border-bottom: 1.5px solid #111; padding-bottom: 1px; }\n.slip-meta-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; font-size: 12px; line-height: 1.55; margin: 10px 0; }\n.slip-divider { border: none; border-top: 1.5px solid #111; margin: 8px 0 0; }\n.slip-clinical-body { display: grid; grid-template-columns: 155px 1fr; min-height: 520px; }\n.slip-investigations { border-right: 1.5px solid #111; padding: 10px 8px; }\n.slip-inv-heading { font-size: 11px; font-weight: 800; letter-spacing: 0.4px; }\n.slip-rx-pad { padding: 8px 14px; }\n.slip-rx-symbol { font-size: 28px; font-weight: 700; }\n.slip-footer { text-align: right; font-size: 11px; padding-top: 12px; }','<div class=\"slip-header\">\n  <div class=\"slip-logo\">{{logoImg}}</div>\n  <div class=\"slip-title-block\">\n    <div class=\"slip-contact\"><u>Contact No : {{contactNumbers}}</u></div>\n    <h1 class=\"slip-hosp-name\">{{hospitalName}}</h1>\n    <div class=\"slip-hosp-sub\">{{hospitalSubtitle}}</div>\n    <div class=\"slip-hosp-addr\">{{hospitalAddress}}</div>\n    <div class=\"slip-doc-title\"><span>{{documentTitle}}</span></div>\n  </div>\n</div>\n<div class=\"slip-meta-grid\">\n  <div>\n    <div><strong>P.M.R.N</strong> : {{pmrn}}</div>\n    <div><strong>OP.ID</strong> : {{opid}}</div>\n    <div><strong>Name</strong> : {{patientName}}</div>\n    <div><strong>Guardian</strong> : {{guardian}}</div>\n    <div><strong>Patient Type</strong> : {{patientType}}</div>\n    <div><strong>Address</strong> : {{address}}</div>\n  </div>\n  <div>\n    <div><strong>Date</strong> : {{visitDateTime}}</div>\n    <div><strong>Age-Sex</strong> : {{ageSex}}</div>\n    <div><strong>Department</strong> : {{department}}</div>\n    <div><strong>Unit</strong> : {{unit}}</div>\n    <div><strong>Mobile No</strong> : {{mobile}}</div>\n    <div><strong>Doctor</strong> : {{doctor}}</div>\n    <div><strong>Fee</strong> : {{fee}}</div>\n    <div><strong>Provisional Diagnosis</strong> : {{diagnosis}}</div>\n  </div>\n</div>\n<hr class=\"slip-divider\" />\n<div class=\"slip-clinical-body\">\n  <div class=\"slip-investigations\">\n    <div class=\"slip-inv-heading\">INVESTIGATIONS</div>\n    <div class=\"slip-inv-hint\"></div>\n  </div>\n  <div class=\"slip-rx-pad\">\n    <div class=\"slip-rx-symbol\">&#8478;</div>\n  </div>\n</div>\n<div class=\"slip-footer\">{{footerText}}</div>','OLD : OUT PATIENT REGISTRATION','Doctor Signature & Date','Main Road, Sector 4, Hyderabad, T.S. - 500001','HOSPITAL','MULTI SPECIALITY HOSPITAL','[{\"key\":\"pmrn\",\"label\":\"P.M.R.N\",\"enabled\":true},{\"key\":\"opid\",\"label\":\"OP.ID\",\"enabled\":true},{\"key\":\"patientName\",\"label\":\"Name\",\"enabled\":true},{\"key\":\"guardian\",\"label\":\"Guardian\",\"enabled\":true},{\"key\":\"patientType\",\"label\":\"Patient Type\",\"enabled\":true},{\"key\":\"address\",\"label\":\"Address\",\"enabled\":true}]',NULL,'OP','A4','[{\"key\":\"visitDateTime\",\"label\":\"Date\",\"enabled\":true},{\"key\":\"ageSex\",\"label\":\"Age-Sex\",\"enabled\":true},{\"key\":\"department\",\"label\":\"Department\",\"enabled\":true},{\"key\":\"unit\",\"label\":\"Unit\",\"enabled\":true},{\"key\":\"mobile\",\"label\":\"Mobile No\",\"enabled\":true},{\"key\":\"doctor\",\"label\":\"Doctor\",\"enabled\":true},{\"key\":\"fee\",\"label\":\"Fee\",\"enabled\":true},{\"key\":\"diagnosis\",\"label\":\"Provisional Diagnosis\",\"enabled\":true}]',_binary '',_binary '','OP_OLD_SLIP','Old / Revisit OP Registration Slip',_binary '\0'),(3,'2026-12-04 10:42:03.999971','SYSTEM','2026-12-04 10:42:03.999971','SYSTEM',_binary '','9876543210, 9123456789','.slip-header { display: flex; align-items: flex-start; gap: 14px; margin-bottom: 10px; }\n.slip-logo { width: 72px; flex-shrink: 0; }\n.slip-title-block { flex: 1; text-align: center; }\n.slip-contact { text-align: right; font-size: 12px; font-weight: 700; margin-bottom: 4px; }\n.slip-hosp-name { margin: 0; font-size: 21px; font-weight: 800; letter-spacing: 0.4px; }\n.slip-hosp-sub { font-size: 13px; font-weight: 700; margin-top: 2px; }\n.slip-hosp-addr { font-size: 12px; margin-top: 2px; }\n.slip-doc-title { margin-top: 8px; font-size: 14px; font-weight: 800; }\n.slip-doc-title span { border-bottom: 1.5px solid #111; padding-bottom: 1px; }\n.slip-meta-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; font-size: 12px; line-height: 1.55; margin: 10px 0; }\n.slip-divider { border: none; border-top: 1.5px solid #111; margin: 8px 0 0; }\n.slip-clinical-body { display: grid; grid-template-columns: 155px 1fr; min-height: 520px; }\n.slip-investigations { border-right: 1.5px solid #111; padding: 10px 8px; }\n.slip-inv-heading { font-size: 11px; font-weight: 800; letter-spacing: 0.4px; }\n.slip-rx-pad { padding: 8px 14px; }\n.slip-rx-symbol { font-size: 28px; font-weight: 700; }\n.slip-footer { text-align: right; font-size: 11px; padding-top: 12px; }','<div class=\"slip-header\">\n  <div class=\"slip-logo\">{{logoImg}}</div>\n  <div class=\"slip-title-block\">\n    <div class=\"slip-contact\"><u>Contact No : {{contactNumbers}}</u></div>\n    <h1 class=\"slip-hosp-name\">{{hospitalName}}</h1>\n    <div class=\"slip-hosp-sub\">{{hospitalSubtitle}}</div>\n    <div class=\"slip-hosp-addr\">{{hospitalAddress}}</div>\n    <div class=\"slip-doc-title\"><span>{{documentTitle}}</span></div>\n  </div>\n</div>\n<div class=\"slip-meta-grid\">\n  <div>\n    <div><strong>P.M.R.N</strong> : {{pmrn}}</div>\n    <div><strong>OP.ID</strong> : {{opid}}</div>\n    <div><strong>Name</strong> : {{patientName}}</div>\n    <div><strong>Guardian</strong> : {{guardian}}</div>\n    <div><strong>Patient Type</strong> : {{patientType}}</div>\n    <div><strong>Address</strong> : {{address}}</div>\n  </div>\n  <div>\n    <div><strong>Date</strong> : {{visitDateTime}}</div>\n    <div><strong>Age-Sex</strong> : {{ageSex}}</div>\n    <div><strong>Department</strong> : {{department}}</div>\n    <div><strong>Unit</strong> : {{unit}}</div>\n    <div><strong>Mobile No</strong> : {{mobile}}</div>\n    <div><strong>Doctor</strong> : {{doctor}}</div>\n    <div><strong>Fee</strong> : {{fee}}</div>\n    <div><strong>Provisional Diagnosis</strong> : {{diagnosis}}</div>\n  </div>\n</div>\n<hr class=\"slip-divider\" />\n<div class=\"slip-clinical-body\">\n  <div class=\"slip-investigations\">\n    <div class=\"slip-inv-heading\">INVESTIGATIONS</div>\n    <div class=\"slip-inv-hint\"></div>\n  </div>\n  <div class=\"slip-rx-pad\">\n    <div class=\"slip-rx-symbol\">&#8478;</div>\n  </div>\n</div>\n<div class=\"slip-footer\">{{footerText}}</div>','OUT PATIENT BILL CUM RECEIPT','Authorized Billing Signatory','Main Road, Sector 4, Hyderabad, T.S. - 500001','HOSPITAL','MULTI SPECIALITY HOSPITAL','[{\"key\":\"pmrn\",\"label\":\"P.M.R.N\",\"enabled\":true},{\"key\":\"opid\",\"label\":\"OP.ID\",\"enabled\":true},{\"key\":\"patientName\",\"label\":\"Patient Name\",\"enabled\":true},{\"key\":\"mobile\",\"label\":\"Mobile No\",\"enabled\":true},{\"key\":\"address\",\"label\":\"Address\",\"enabled\":true}]',NULL,'BILLING','A4','[{\"key\":\"billNumber\",\"label\":\"Bill No\",\"enabled\":true},{\"key\":\"visitDateTime\",\"label\":\"Bill Date\",\"enabled\":true},{\"key\":\"ageSex\",\"label\":\"Age-Sex\",\"enabled\":true},{\"key\":\"department\",\"label\":\"Department\",\"enabled\":true},{\"key\":\"doctor\",\"label\":\"Doctor\",\"enabled\":true},{\"key\":\"paymentMode\",\"label\":\"Payment Mode\",\"enabled\":true},{\"key\":\"netAmount\",\"label\":\"Net Amount\",\"enabled\":true}]',_binary '\0',_binary '\0','OP_BILL','OP Billing Receipt',_binary '\0'),(4,'2026-12-04 10:42:04.018294','SYSTEM','2026-12-04 10:42:04.018294','SYSTEM',_binary '','9876543210, 9123456789','.slip-header { display: flex; align-items: flex-start; gap: 14px; margin-bottom: 10px; }\n.slip-logo { width: 72px; flex-shrink: 0; }\n.slip-title-block { flex: 1; text-align: center; }\n.slip-contact { text-align: right; font-size: 12px; font-weight: 700; margin-bottom: 4px; }\n.slip-hosp-name { margin: 0; font-size: 21px; font-weight: 800; letter-spacing: 0.4px; }\n.slip-hosp-sub { font-size: 13px; font-weight: 700; margin-top: 2px; }\n.slip-hosp-addr { font-size: 12px; margin-top: 2px; }\n.slip-doc-title { margin-top: 8px; font-size: 14px; font-weight: 800; }\n.slip-doc-title span { border-bottom: 1.5px solid #111; padding-bottom: 1px; }\n.slip-meta-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; font-size: 12px; line-height: 1.55; margin: 10px 0; }\n.slip-divider { border: none; border-top: 1.5px solid #111; margin: 8px 0 0; }\n.slip-clinical-body { display: grid; grid-template-columns: 155px 1fr; min-height: 520px; }\n.slip-investigations { border-right: 1.5px solid #111; padding: 10px 8px; }\n.slip-inv-heading { font-size: 11px; font-weight: 800; letter-spacing: 0.4px; }\n.slip-rx-pad { padding: 8px 14px; }\n.slip-rx-symbol { font-size: 28px; font-weight: 700; }\n.slip-footer { text-align: right; font-size: 11px; padding-top: 12px; }','<div class=\"slip-header\">\n  <div class=\"slip-logo\">{{logoImg}}</div>\n  <div class=\"slip-title-block\">\n    <div class=\"slip-contact\"><u>Contact No : {{contactNumbers}}</u></div>\n    <h1 class=\"slip-hosp-name\">{{hospitalName}}</h1>\n    <div class=\"slip-hosp-sub\">{{hospitalSubtitle}}</div>\n    <div class=\"slip-hosp-addr\">{{hospitalAddress}}</div>\n    <div class=\"slip-doc-title\"><span>{{documentTitle}}</span></div>\n  </div>\n</div>\n<div class=\"slip-meta-grid\">\n  <div>\n    <div><strong>P.M.R.N</strong> : {{pmrn}}</div>\n    <div><strong>OP.ID</strong> : {{opid}}</div>\n    <div><strong>Name</strong> : {{patientName}}</div>\n    <div><strong>Guardian</strong> : {{guardian}}</div>\n    <div><strong>Patient Type</strong> : {{patientType}}</div>\n    <div><strong>Address</strong> : {{address}}</div>\n  </div>\n  <div>\n    <div><strong>Date</strong> : {{visitDateTime}}</div>\n    <div><strong>Age-Sex</strong> : {{ageSex}}</div>\n    <div><strong>Department</strong> : {{department}}</div>\n    <div><strong>Unit</strong> : {{unit}}</div>\n    <div><strong>Mobile No</strong> : {{mobile}}</div>\n    <div><strong>Doctor</strong> : {{doctor}}</div>\n    <div><strong>Fee</strong> : {{fee}}</div>\n    <div><strong>Provisional Diagnosis</strong> : {{diagnosis}}</div>\n  </div>\n</div>\n<hr class=\"slip-divider\" />\n<div class=\"slip-clinical-body\">\n  <div class=\"slip-investigations\">\n    <div class=\"slip-inv-heading\">INVESTIGATIONS</div>\n    <div class=\"slip-inv-hint\"></div>\n  </div>\n  <div class=\"slip-rx-pad\">\n    <div class=\"slip-rx-symbol\">&#8478;</div>\n  </div>\n</div>\n<div class=\"slip-footer\">{{footerText}}</div>','IN-PATIENT ADMISSION RECORD','Admitting Officer / Patient Attendant Signature','Main Road, Sector 4, Hyderabad, T.S. - 500001','HOSPITAL','MULTI SPECIALITY HOSPITAL','[{\"key\":\"pmrn\",\"label\":\"P.M.R.N\",\"enabled\":true},{\"key\":\"ipNumber\",\"label\":\"IP Number\",\"enabled\":true},{\"key\":\"patientName\",\"label\":\"Patient Name\",\"enabled\":true},{\"key\":\"guardian\",\"label\":\"Guardian\",\"enabled\":true},{\"key\":\"mobile\",\"label\":\"Mobile No\",\"enabled\":true},{\"key\":\"address\",\"label\":\"Address\",\"enabled\":true}]',NULL,'IP','A4','[{\"key\":\"visitDateTime\",\"label\":\"Admission Date\",\"enabled\":true},{\"key\":\"ageSex\",\"label\":\"Age-Sex\",\"enabled\":true},{\"key\":\"department\",\"label\":\"Department\",\"enabled\":true},{\"key\":\"wardBed\",\"label\":\"Ward / Bed\",\"enabled\":true},{\"key\":\"doctor\",\"label\":\"Admitting Doctor\",\"enabled\":true},{\"key\":\"patientType\",\"label\":\"Patient Type\",\"enabled\":true},{\"key\":\"diagnosis\",\"label\":\"Provisional Diagnosis\",\"enabled\":true}]',_binary '\0',_binary '\0','IP_ADMISSION','IP Admission Record',_binary '\0'),(5,'2026-12-04 10:42:04.058375','SYSTEM','2026-12-04 10:42:04.058375','SYSTEM',_binary '','9876543210, 9123456789','.slip-header { display: flex; align-items: flex-start; gap: 14px; margin-bottom: 10px; }\n.slip-logo { width: 72px; flex-shrink: 0; }\n.slip-title-block { flex: 1; text-align: center; }\n.slip-contact { text-align: right; font-size: 12px; font-weight: 700; margin-bottom: 4px; }\n.slip-hosp-name { margin: 0; font-size: 21px; font-weight: 800; letter-spacing: 0.4px; }\n.slip-hosp-sub { font-size: 13px; font-weight: 700; margin-top: 2px; }\n.slip-hosp-addr { font-size: 12px; margin-top: 2px; }\n.slip-doc-title { margin-top: 8px; font-size: 14px; font-weight: 800; }\n.slip-doc-title span { border-bottom: 1.5px solid #111; padding-bottom: 1px; }\n.slip-meta-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; font-size: 12px; line-height: 1.55; margin: 10px 0; }\n.slip-divider { border: none; border-top: 1.5px solid #111; margin: 8px 0 0; }\n.slip-clinical-body { display: grid; grid-template-columns: 155px 1fr; min-height: 520px; }\n.slip-investigations { border-right: 1.5px solid #111; padding: 10px 8px; }\n.slip-inv-heading { font-size: 11px; font-weight: 800; letter-spacing: 0.4px; }\n.slip-rx-pad { padding: 8px 14px; }\n.slip-rx-symbol { font-size: 28px; font-weight: 700; }\n.slip-footer { text-align: right; font-size: 11px; padding-top: 12px; }','<div class=\"slip-header\">\n  <div class=\"slip-logo\">{{logoImg}}</div>\n  <div class=\"slip-title-block\">\n    <div class=\"slip-contact\"><u>Contact No : {{contactNumbers}}</u></div>\n    <h1 class=\"slip-hosp-name\">{{hospitalName}}</h1>\n    <div class=\"slip-hosp-sub\">{{hospitalSubtitle}}</div>\n    <div class=\"slip-hosp-addr\">{{hospitalAddress}}</div>\n    <div class=\"slip-doc-title\"><span>{{documentTitle}}</span></div>\n  </div>\n</div>\n<div class=\"slip-meta-grid\">\n  <div>\n    <div><strong>P.M.R.N</strong> : {{pmrn}}</div>\n    <div><strong>OP.ID</strong> : {{opid}}</div>\n    <div><strong>Name</strong> : {{patientName}}</div>\n    <div><strong>Guardian</strong> : {{guardian}}</div>\n    <div><strong>Patient Type</strong> : {{patientType}}</div>\n    <div><strong>Address</strong> : {{address}}</div>\n  </div>\n  <div>\n    <div><strong>Date</strong> : {{visitDateTime}}</div>\n    <div><strong>Age-Sex</strong> : {{ageSex}}</div>\n    <div><strong>Department</strong> : {{department}}</div>\n    <div><strong>Unit</strong> : {{unit}}</div>\n    <div><strong>Mobile No</strong> : {{mobile}}</div>\n    <div><strong>Doctor</strong> : {{doctor}}</div>\n    <div><strong>Fee</strong> : {{fee}}</div>\n    <div><strong>Provisional Diagnosis</strong> : {{diagnosis}}</div>\n  </div>\n</div>\n<hr class=\"slip-divider\" />\n<div class=\"slip-clinical-body\">\n  <div class=\"slip-investigations\">\n    <div class=\"slip-inv-heading\">INVESTIGATIONS</div>\n    <div class=\"slip-inv-hint\"></div>\n  </div>\n  <div class=\"slip-rx-pad\">\n    <div class=\"slip-rx-symbol\">&#8478;</div>\n  </div>\n</div>\n<div class=\"slip-footer\">{{footerText}}</div>','IN-PATIENT FINAL BILL SUMMARY','Authorized Signatory','Main Road, Sector 4, Hyderabad, T.S. - 500001','HOSPITAL','MULTI SPECIALITY HOSPITAL','[{\"key\":\"pmrn\",\"label\":\"P.M.R.N\",\"enabled\":true},{\"key\":\"ipNumber\",\"label\":\"IP Number\",\"enabled\":true},{\"key\":\"patientName\",\"label\":\"Patient Name\",\"enabled\":true},{\"key\":\"wardBed\",\"label\":\"Ward / Bed\",\"enabled\":true},{\"key\":\"address\",\"label\":\"Address\",\"enabled\":true}]',NULL,'IP','A4','[{\"key\":\"billNumber\",\"label\":\"Final Bill No\",\"enabled\":true},{\"key\":\"visitDateTime\",\"label\":\"Bill Date\",\"enabled\":true},{\"key\":\"ageSex\",\"label\":\"Age-Sex\",\"enabled\":true},{\"key\":\"doctor\",\"label\":\"Consultant\",\"enabled\":true},{\"key\":\"netAmount\",\"label\":\"Net Payable\",\"enabled\":true},{\"key\":\"paymentMode\",\"label\":\"Payment Mode\",\"enabled\":true}]',_binary '\0',_binary '\0','IP_FINAL_BILL','IP Final Bill Summary',_binary '\0'),(6,'2026-12-04 10:42:04.078067','SYSTEM','2026-12-04 10:42:04.078067','SYSTEM',_binary '','9876543210, 9123456789','.slip-header { display: flex; align-items: flex-start; gap: 14px; margin-bottom: 10px; }\n.slip-logo { width: 72px; flex-shrink: 0; }\n.slip-title-block { flex: 1; text-align: center; }\n.slip-contact { text-align: right; font-size: 12px; font-weight: 700; margin-bottom: 4px; }\n.slip-hosp-name { margin: 0; font-size: 21px; font-weight: 800; letter-spacing: 0.4px; }\n.slip-hosp-sub { font-size: 13px; font-weight: 700; margin-top: 2px; }\n.slip-hosp-addr { font-size: 12px; margin-top: 2px; }\n.slip-doc-title { margin-top: 8px; font-size: 14px; font-weight: 800; }\n.slip-doc-title span { border-bottom: 1.5px solid #111; padding-bottom: 1px; }\n.slip-meta-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; font-size: 12px; line-height: 1.55; margin: 10px 0; }\n.slip-divider { border: none; border-top: 1.5px solid #111; margin: 8px 0 0; }\n.slip-clinical-body { display: grid; grid-template-columns: 155px 1fr; min-height: 520px; }\n.slip-investigations { border-right: 1.5px solid #111; padding: 10px 8px; }\n.slip-inv-heading { font-size: 11px; font-weight: 800; letter-spacing: 0.4px; }\n.slip-rx-pad { padding: 8px 14px; }\n.slip-rx-symbol { font-size: 28px; font-weight: 700; }\n.slip-footer { text-align: right; font-size: 11px; padding-top: 12px; }','<div class=\"slip-header\">\n  <div class=\"slip-logo\">{{logoImg}}</div>\n  <div class=\"slip-title-block\">\n    <div class=\"slip-contact\"><u>Contact No : {{contactNumbers}}</u></div>\n    <h1 class=\"slip-hosp-name\">{{hospitalName}}</h1>\n    <div class=\"slip-hosp-sub\">{{hospitalSubtitle}}</div>\n    <div class=\"slip-hosp-addr\">{{hospitalAddress}}</div>\n    <div class=\"slip-doc-title\"><span>{{documentTitle}}</span></div>\n  </div>\n</div>\n<div class=\"slip-meta-grid\">\n  <div>\n    <div><strong>P.M.R.N</strong> : {{pmrn}}</div>\n    <div><strong>OP.ID</strong> : {{opid}}</div>\n    <div><strong>Name</strong> : {{patientName}}</div>\n    <div><strong>Guardian</strong> : {{guardian}}</div>\n    <div><strong>Patient Type</strong> : {{patientType}}</div>\n    <div><strong>Address</strong> : {{address}}</div>\n  </div>\n  <div>\n    <div><strong>Date</strong> : {{visitDateTime}}</div>\n    <div><strong>Age-Sex</strong> : {{ageSex}}</div>\n    <div><strong>Department</strong> : {{department}}</div>\n    <div><strong>Unit</strong> : {{unit}}</div>\n    <div><strong>Mobile No</strong> : {{mobile}}</div>\n    <div><strong>Doctor</strong> : {{doctor}}</div>\n    <div><strong>Fee</strong> : {{fee}}</div>\n    <div><strong>Provisional Diagnosis</strong> : {{diagnosis}}</div>\n  </div>\n</div>\n<hr class=\"slip-divider\" />\n<div class=\"slip-clinical-body\">\n  <div class=\"slip-investigations\">\n    <div class=\"slip-inv-heading\">INVESTIGATIONS</div>\n    <div class=\"slip-inv-hint\"></div>\n  </div>\n  <div class=\"slip-rx-pad\">\n    <div class=\"slip-rx-symbol\">&#8478;</div>\n  </div>\n</div>\n<div class=\"slip-footer\">{{footerText}}</div>','DIAGNOSTIC LABORATORY REPORT','Pathologist / Lab Technician Signature','Main Road, Sector 4, Hyderabad, T.S. - 500001','HOSPITAL','MULTI SPECIALITY HOSPITAL','[{\"key\":\"pmrn\",\"label\":\"P.M.R.N\",\"enabled\":true},{\"key\":\"patientName\",\"label\":\"Patient Name\",\"enabled\":true},{\"key\":\"ageSex\",\"label\":\"Age-Sex\",\"enabled\":true},{\"key\":\"mobile\",\"label\":\"Mobile No\",\"enabled\":true},{\"key\":\"address\",\"label\":\"Address\",\"enabled\":true}]',NULL,'LAB','A4','[{\"key\":\"labOrderNo\",\"label\":\"Lab Order No\",\"enabled\":true},{\"key\":\"visitDateTime\",\"label\":\"Reported On\",\"enabled\":true},{\"key\":\"department\",\"label\":\"Sample Type\",\"enabled\":true},{\"key\":\"doctor\",\"label\":\"Referred By\",\"enabled\":true},{\"key\":\"diagnosis\",\"label\":\"Clinical Notes\",\"enabled\":true}]',_binary '\0',_binary '\0','LAB_REPORT','Laboratory Diagnostic Report',_binary '\0');
/*!40000 ALTER TABLE `print_template` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `service_category`
--

DROP TABLE IF EXISTS `service_category`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `service_category` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `code` varchar(24) NOT NULL,
  `description` varchar(400) DEFAULT NULL,
  `display_order` int NOT NULL,
  `name` varchar(120) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_service_category_code` (`code`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `service_category`
--

LOCK TABLES `service_category` WRITE;
/*!40000 ALTER TABLE `service_category` DISABLE KEYS */;
INSERT INTO `service_category` VALUES (1,'2026-12-03 10:30:32.653731','SYSTEM','2026-12-03 10:30:32.653731','SYSTEM',_binary '','CONS','OP & IP doctor consultation fees',1,'Consultation'),(2,'2026-12-03 10:30:32.660723','SYSTEM','2026-12-03 10:30:32.660723','SYSTEM',_binary '','LAB','Central laboratory diagnostic investigations',2,'Laboratory'),(3,'2026-12-03 10:30:32.669087','SYSTEM','2026-12-03 10:30:32.669087','SYSTEM',_binary '','BED','Daily inpatient ward & ICU bed rent',3,'Ward & Bed Charges'),(4,'2026-12-03 10:30:32.676805','SYSTEM','2026-12-03 10:30:32.676805','SYSTEM',_binary '','PROC','Clinical, nursing, and minor procedures',4,'Procedures'),(5,'2026-12-03 10:30:32.683619','SYSTEM','2026-12-03 10:30:32.683619','SYSTEM',_binary '','RAD','X-Ray, Ultrasound, ECG & imaging',5,'Radiology & Imaging'),(6,'2026-12-03 10:30:32.690127','SYSTEM','2026-12-03 10:30:32.690127','SYSTEM',_binary '','MISC','IV fluids, dressings, and disposables',6,'Nursing & Consumables'),(7,'2026-12-03 12:09:09.797308','SYSTEM','2026-12-03 12:09:09.797308','SYSTEM',_binary '','BBK','Blood components, screening, and cross-matching fees',7,'Blood Bank & Components'),(8,'2026-12-03 14:10:45.257910','SYSTEM','2026-12-03 14:10:45.257910','SYSTEM',_binary '','OT','Surgery packages, OT room, surgeon, anaesthetist, and implant fees',7,'Operation Theater & Surgery');
/*!40000 ALTER TABLE `service_category` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `service_master`
--

DROP TABLE IF EXISTS `service_master`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `service_master` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `created_by` varchar(80) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` varchar(80) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  `code` varchar(32) NOT NULL,
  `ip_general_rate` decimal(10,2) NOT NULL,
  `ip_icu_rate` decimal(10,2) NOT NULL,
  `ip_special_rate` decimal(10,2) NOT NULL,
  `name` varchar(160) NOT NULL,
  `op_rate` decimal(10,2) NOT NULL,
  `tax_percent` decimal(5,2) NOT NULL,
  `category_id` bigint NOT NULL,
  `lab_test_id` bigint DEFAULT NULL,
  `fee_type` varchar(60) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_service_master_code` (`code`),
  KEY `idx_service_name` (`name`),
  KEY `idx_service_active` (`active`),
  KEY `fk_service_category` (`category_id`),
  KEY `fk_service_lab_test` (`lab_test_id`),
  CONSTRAINT `fk_service_category` FOREIGN KEY (`category_id`) REFERENCES `service_category` (`id`),
  CONSTRAINT `fk_service_lab_test` FOREIGN KEY (`lab_test_id`) REFERENCES `lab_test` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=46 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `service_master`
--

LOCK TABLES `service_master` WRITE;
/*!40000 ALTER TABLE `service_master` DISABLE KEYS */;
INSERT INTO `service_master` VALUES (1,'2026-12-03 10:30:32.699386','SYSTEM','2026-12-03 10:30:32.699386','SYSTEM',_binary '','CONS-OP',200.00,400.00,300.00,'OP Consultation Fee',200.00,0.00,1,NULL,'Cash'),(2,'2026-12-03 10:30:32.706907','SYSTEM','2026-12-03 10:30:32.706907','SYSTEM',_binary '','CONS-IP',300.00,700.00,500.00,'IP Doctor Daily Visit',300.00,0.00,1,NULL,'Cash'),(3,'2026-12-03 10:30:32.714621','SYSTEM','2026-12-03 10:30:32.714621','SYSTEM',_binary '','BED-GEN',800.00,2500.00,1200.00,'General Ward Bed Charge (Per Day)',0.00,0.00,3,NULL,'Cash'),(4,'2026-12-03 10:30:32.721715','SYSTEM','2026-12-03 10:30:32.721715','SYSTEM',_binary '','BED-SEMI',1500.00,2500.00,1500.00,'Semi-Private Bed Charge (Per Day)',0.00,0.00,3,NULL,'Cash'),(5,'2026-12-03 10:30:32.728726','SYSTEM','2026-12-03 10:30:32.728726','SYSTEM',_binary '','BED-PVT',2500.00,3000.00,2500.00,'Private Room Charge (Per Day)',0.00,0.00,3,NULL,'Cash'),(6,'2026-12-03 10:30:32.735439','SYSTEM','2026-12-03 10:30:32.735439','SYSTEM',_binary '','BED-ICU',4000.00,4000.00,4000.00,'ICU Bed Charge (Per Day)',0.00,0.00,3,NULL,'Cash'),(7,'2026-12-03 10:30:32.742043','SYSTEM','2026-12-03 10:30:32.742043','SYSTEM',_binary '','PROC-ECG',250.00,450.00,350.00,'12-Lead ECG',250.00,0.00,5,NULL,'Cash'),(8,'2026-12-03 10:30:32.749930','SYSTEM','2026-12-03 10:30:32.749930','SYSTEM',_binary '','RAD-XRAY',450.00,650.00,550.00,'Digital X-Ray Chest',450.00,0.00,5,NULL,'Cash'),(9,'2026-12-03 10:30:32.756623','SYSTEM','2026-12-03 10:30:32.756623','SYSTEM',_binary '','PROC-DRESS',150.00,300.00,200.00,'Wound Dressing & Nursing Care',150.00,0.00,4,NULL,'Cash'),(10,'2026-12-03 10:30:32.763360','SYSTEM','2026-12-03 10:30:32.763360','SYSTEM',_binary '','PROC-NEB',100.00,200.00,150.00,'Nebulization Session',100.00,0.00,4,NULL,'Cash'),(11,'2026-12-03 10:30:32.770554','SYSTEM','2026-12-03 10:30:32.770554','SYSTEM',_binary '','MISC-IV',250.00,450.00,350.00,'IV Cannulation & Fluids',200.00,0.00,6,NULL,'Cash'),(12,'2026-12-03 10:30:32.821824','SYSTEM','2026-12-03 10:30:32.821824','SYSTEM',_binary '','LAB-HEM001',350.00,455.00,402.50,'Complete Blood Count (CBC)',350.00,0.00,2,1,'Cash'),(13,'2026-12-03 10:30:32.834416','SYSTEM','2026-12-03 10:30:32.834416','SYSTEM',_binary '','LAB-HEM002',120.00,156.00,138.00,'Hemoglobin',120.00,0.00,2,2,'Cash'),(14,'2026-12-03 10:30:32.852141','SYSTEM','2026-12-03 10:30:32.852141','SYSTEM',_binary '','LAB-HEM003',100.00,130.00,115.00,'ESR',100.00,0.00,2,3,'Cash'),(15,'2026-12-03 10:30:32.865741','SYSTEM','2026-12-03 10:30:32.865741','SYSTEM',_binary '','LAB-BIO001',600.00,780.00,690.00,'Liver Function Test (LFT)',600.00,0.00,2,4,'Cash'),(16,'2026-12-03 10:30:32.878745','SYSTEM','2026-12-03 10:30:32.878745','SYSTEM',_binary '','LAB-BIO002',550.00,715.00,632.50,'Kidney Function Test (KFT)',550.00,0.00,2,5,'Cash'),(17,'2026-12-03 10:30:32.891631','SYSTEM','2026-12-03 10:30:32.891631','SYSTEM',_binary '','LAB-BIO003',500.00,650.00,575.00,'Lipid Profile',500.00,0.00,2,6,'Cash'),(18,'2026-12-03 10:30:32.903752','SYSTEM','2026-12-03 10:30:32.903752','SYSTEM',_binary '','LAB-BIO004',80.00,104.00,92.00,'Blood Glucose',80.00,0.00,2,7,'Cash'),(19,'2026-12-03 10:30:32.916964','SYSTEM','2026-12-03 10:30:32.916964','SYSTEM',_binary '','LAB-CPH001',150.00,195.00,172.50,'Urine Routine Examination',150.00,0.00,2,8,'Cash'),(20,'2026-12-03 10:30:32.956543','SYSTEM','2026-12-03 10:30:32.956543','SYSTEM',_binary '','LAB-CPH002',150.00,195.00,172.50,'Stool Routine Examination',150.00,0.00,2,9,'Cash'),(21,'2026-12-03 10:30:32.973525','SYSTEM','2026-12-03 10:30:32.973525','SYSTEM',_binary '','LAB-MIC001',750.00,975.00,862.50,'Urine Culture & Sensitivity',750.00,0.00,2,10,'Cash'),(22,'2026-12-03 10:30:32.985527','SYSTEM','2026-12-03 10:30:32.985527','SYSTEM',_binary '','LAB-MIC002',800.00,1040.00,920.00,'Sputum Culture',800.00,0.00,2,11,'Cash'),(23,'2026-12-03 10:30:32.998661','SYSTEM','2026-12-03 10:30:32.998661','SYSTEM',_binary '','LAB-SER001',900.00,1170.00,1035.00,'Dengue Profile',900.00,0.00,2,12,'Cash'),(24,'2026-12-03 10:30:33.012190','SYSTEM','2026-12-03 10:30:33.012190','SYSTEM',_binary '','LAB-SER002',250.00,325.00,287.50,'Widal Test',250.00,0.00,2,13,'Cash'),(25,'2026-12-03 10:30:33.026804','SYSTEM','2026-12-03 10:30:33.026804','SYSTEM',_binary '','LAB-SER003',300.00,390.00,345.00,'HBsAg',300.00,0.00,2,14,'Cash'),(26,'2026-12-03 10:30:33.039309','SYSTEM','2026-12-03 10:30:33.039309','SYSTEM',_binary '','LAB-HIS001',1500.00,1950.00,1725.00,'Histopathology - Biopsy',1500.00,0.00,2,15,'Cash'),(27,'2026-12-03 10:30:33.056330','SYSTEM','2026-12-03 10:30:33.056330','SYSTEM',_binary '','LAB-CYP001',950.00,1235.00,1092.50,'FNAC Examination',950.00,0.00,2,16,'Cash'),(28,'2026-12-03 10:30:33.070480','SYSTEM','2026-12-03 10:30:33.070480','SYSTEM',_binary '','LAB-BBK001',150.00,195.00,172.50,'Blood Grouping',150.00,0.00,2,17,'Cash'),(29,'2026-12-03 10:30:33.084710','SYSTEM','2026-12-03 10:30:33.084710','SYSTEM',_binary '','LAB-BBK002',450.00,585.00,517.50,'Cross Matching',450.00,0.00,2,18,'Cash'),(30,'2026-12-03 10:30:33.097759','SYSTEM','2026-12-03 10:30:33.097759','SYSTEM',_binary '\0','LAB-MOL001',1800.00,2340.00,2070.00,'PCR Test',1800.00,0.00,2,19,'Cash'),(31,'2026-12-03 12:09:09.882277','SYSTEM','2026-12-03 12:09:09.882277','SYSTEM',_binary '','BBK-WB',1050.00,1400.00,1200.00,'Whole Blood Unit Processing Fee',1050.00,0.00,7,NULL,'Cash'),(32,'2026-12-03 12:09:09.896854','SYSTEM','2026-12-03 12:09:09.896854','SYSTEM',_binary '','BBK-PRBC',1250.00,1650.00,1450.00,'Packed Red Blood Cells (PRBC) Processing',1250.00,0.00,7,NULL,'Cash'),(33,'2026-12-03 12:09:09.908802','SYSTEM','2026-12-03 12:09:09.908802','SYSTEM',_binary '','BBK-FFP',600.00,850.00,700.00,'Fresh Frozen Plasma (FFP) Processing',600.00,0.00,7,NULL,'Cash'),(34,'2026-12-03 12:09:09.923252','SYSTEM','2026-12-03 12:09:09.923252','SYSTEM',_binary '','BBK-RDP',750.00,1050.00,900.00,'Platelet Concentrate (RDP) Processing',750.00,0.00,7,NULL,'Cash'),(35,'2026-12-03 12:09:09.937767','SYSTEM','2026-12-03 12:09:09.937767','SYSTEM',_binary '','BBK-SDP',8500.00,9500.00,9000.00,'Single Donor Platelet (SDP Apheresis)',8500.00,0.00,7,NULL,'Cash'),(36,'2026-12-03 12:09:09.956567','SYSTEM','2026-12-03 12:09:09.956567','SYSTEM',_binary '','BBK-CRYO',800.00,1000.00,900.00,'Cryoprecipitate Unit Processing',800.00,0.00,7,NULL,'Cash'),(37,'2026-12-03 14:10:45.417679','SYSTEM','2026-12-03 14:10:45.417679','SYSTEM',_binary '','OT-PKG-MINOR',4000.00,7000.00,5500.00,'Minor Surgery Package',3500.00,0.00,8,NULL,'Cash'),(38,'2026-12-03 14:10:45.445598','SYSTEM','2026-12-03 14:10:45.445598','SYSTEM',_binary '','OT-PKG-INTER',14000.00,22000.00,18000.00,'Intermediate Surgery Package',12000.00,0.00,8,NULL,'Cash'),(39,'2026-12-03 14:10:45.458561','SYSTEM','2026-12-03 14:10:45.458561','SYSTEM',_binary '','OT-PKG-MAJOR',30000.00,55000.00,42000.00,'Major Surgery Package',28000.00,0.00,8,NULL,'Cash'),(40,'2026-12-03 14:10:45.472790','SYSTEM','2026-12-03 14:10:45.472790','SYSTEM',_binary '','OT-PKG-SUPER',70000.00,120000.00,90000.00,'Super-Major Speciality Surgery Package',65000.00,0.00,8,NULL,'Cash'),(41,'2026-12-03 14:10:45.486443','SYSTEM','2026-12-03 14:10:45.486443','SYSTEM',_binary '','OT-THEATER',5000.00,10000.00,7500.00,'OT Theater & Equipment Usage Fee',4000.00,0.00,8,NULL,'Cash'),(42,'2026-12-03 14:10:45.504553','SYSTEM','2026-12-03 14:10:45.504553','SYSTEM',_binary '','OT-SURGEON',10000.00,22000.00,15000.00,'Primary Surgeon Operative Fee',8000.00,0.00,8,NULL,'Cash'),(43,'2026-12-03 14:10:45.517421','SYSTEM','2026-12-03 14:10:45.517421','SYSTEM',_binary '','OT-ANAES',4000.00,8500.00,6000.00,'Anaesthetist & OT Monitoring Fee',3000.00,0.00,8,NULL,'Cash'),(44,'2026-12-03 14:10:45.539278','SYSTEM','2026-12-03 14:10:45.539278','SYSTEM',_binary '','OT-IMPLANT',5000.00,7500.00,6000.00,'OT Implants, Prosthesis & Consumables',5000.00,0.00,8,NULL,'Cash'),(45,'2026-12-03 21:17:03.420350','admin','2026-12-03 21:18:17.441430','admin',_binary '','GENMED',299.99,299.99,299.99,'General Medicine',300.00,0.00,1,NULL,'Cash');
/*!40000 ALTER TABLE `service_master` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping routines for database 'hospital_db_fresh'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-05 17:19:18
