-- MySQL dump 10.13  Distrib 8.4.11, for Linux (x86_64)
--
-- Host: 127.0.0.1    Database: social_practice
-- ------------------------------------------------------
-- Server version	8.4.11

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
-- Table structure for table `activities`
--

DROP TABLE IF EXISTS `activities`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `activities` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `project_id` bigint NOT NULL,
  `title` varchar(120) NOT NULL,
  `start_date` date NOT NULL,
  `end_date` date DEFAULT NULL,
  `place` varchar(200) NOT NULL,
  `capacity` int NOT NULL DEFAULT '0',
  `description` varchar(2000) DEFAULT NULL,
  `archived_at` timestamp(6) NULL DEFAULT NULL,
  `created_at` timestamp(6) NOT NULL,
  `updated_at` timestamp(6) NOT NULL,
  `location_seqs` varchar(120) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_activities_project_id` (`project_id`),
  KEY `idx_activities_project_archived` (`project_id`,`archived_at`),
  CONSTRAINT `fk_activities_project` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `activities`
--

LOCK TABLES `activities` WRITE;
/*!40000 ALTER TABLE `activities` DISABLE KEYS */;
/*!40000 ALTER TABLE `activities` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `audit_logs`
--

DROP TABLE IF EXISTS `audit_logs`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `audit_logs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `actor_id` bigint DEFAULT NULL,
  `actor_name` varchar(80) NOT NULL,
  `action` varchar(64) NOT NULL,
  `target_type` varchar(32) NOT NULL,
  `target_id` varchar(64) DEFAULT NULL,
  `target_label` varchar(200) DEFAULT NULL,
  `detail` varchar(500) DEFAULT NULL,
  `ip` varchar(64) DEFAULT NULL,
  `created_at` timestamp(6) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_audit_logs_created_at` (`created_at`),
  KEY `idx_audit_logs_target` (`target_type`,`target_id`)
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `audit_logs`
--

LOCK TABLES `audit_logs` WRITE;
/*!40000 ALTER TABLE `audit_logs` DISABLE KEYS */;
INSERT INTO `audit_logs` VALUES (7,1,'平台管理员','project.approve','project','6','橘子洲红色研学',NULL,'127.0.0.1','2026-08-02 08:16:19.923792'),(8,1,'平台管理员','project.map-config','project','6','橘子洲红色研学',NULL,'127.0.0.1','2026-08-02 08:16:49.998883'),(9,1,'平台管理员','governance.dispose-user','user','15','',NULL,'127.0.0.1','2026-08-03 07:31:31.683225'),(10,1,'平台管理员','project.approve','project','7','一日一生：换位劳动中的社会体察与青年实践',NULL,'127.0.0.1','2026-08-03 07:56:42.642285'),(11,NULL,'系统','alert.fire','alert','1','全局错误率 8.3% 超过阈值 5.0%',NULL,NULL,'2026-08-05 06:41:15.013225'),(12,1,'平台管理员','project.map-config','project','6','橘子洲红色研学',NULL,'127.0.0.1','2026-08-05 07:41:46.562187'),(13,1,'平台管理员','project.map-config','project','7','一日一生：换位劳动中的社会体察与青年实践',NULL,'127.0.0.1','2026-08-05 07:41:46.562186'),(14,1,'平台管理员','governance.allowlist-user','user','15','',NULL,'127.0.0.1','2026-08-05 07:42:31.506621'),(15,1,'平台管理员','project.location-image','project','6','橘子洲红色研学',NULL,'0:0:0:0:0:0:0:1','2026-08-06 06:54:24.982771'),(16,1,'平台管理员','project.location-image','project','6','橘子洲红色研学',NULL,'0:0:0:0:0:0:0:1','2026-08-06 06:54:25.067587');
/*!40000 ALTER TABLE `audit_logs` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `auth_sessions`
--

DROP TABLE IF EXISTS `auth_sessions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `auth_sessions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `token_hash` char(64) NOT NULL,
  `expires_at` timestamp(6) NOT NULL,
  `revoked_at` timestamp(6) NULL DEFAULT NULL,
  `created_at` timestamp(6) NOT NULL,
  `last_seen_at` timestamp(6) NULL DEFAULT NULL,
  `ip_address` varchar(64) DEFAULT NULL,
  `user_agent` varchar(300) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_auth_sessions_token_hash` (`token_hash`),
  KEY `idx_auth_sessions_user_id` (`user_id`),
  KEY `idx_auth_sessions_expires_at` (`expires_at`),
  CONSTRAINT `fk_auth_sessions_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=111 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `auth_sessions`
--

LOCK TABLES `auth_sessions` WRITE;
/*!40000 ALTER TABLE `auth_sessions` DISABLE KEYS */;
INSERT INTO `auth_sessions` VALUES (109,14,'06437b4f1c7dec69534d530746a31cfba8add3f50a2e2bb6d9483c5929f6e466','2026-10-14 19:29:12.415129',NULL,'2026-09-14 19:29:12.415129','2026-09-14 19:30:30.325537','127.0.0.1','Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/150.0.0.0 Safari/537.36'),(110,14,'5899028019352561384134ba271b3444e606128eb056c371339c585940ca6d1b','2026-10-15 18:10:21.048615',NULL,'2026-09-15 18:10:21.048615','2026-09-15 18:29:18.331277','127.0.0.1','Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/150.0.0.0 Safari/537.36');
/*!40000 ALTER TABLE `auth_sessions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `email_verification_codes`
--

DROP TABLE IF EXISTS `email_verification_codes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `email_verification_codes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `email` varchar(160) NOT NULL,
  `purpose` varchar(32) NOT NULL,
  `code_hash` varchar(100) NOT NULL,
  `expires_at` timestamp(6) NOT NULL,
  `consumed_at` timestamp(6) NULL DEFAULT NULL,
  `created_at` timestamp(6) NOT NULL,
  `ip_address` varchar(64) DEFAULT NULL,
  `flow_token_hash` varchar(100) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_email_verification_codes_email_purpose` (`email`,`purpose`),
  KEY `idx_email_verification_codes_expires_at` (`expires_at`)
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `email_verification_codes`
--

LOCK TABLES `email_verification_codes` WRITE;
/*!40000 ALTER TABLE `email_verification_codes` DISABLE KEYS */;
/*!40000 ALTER TABLE `email_verification_codes` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flyway_schema_history`
--

DROP TABLE IF EXISTS `flyway_schema_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flyway_schema_history` (
  `installed_rank` int NOT NULL,
  `version` varchar(50) DEFAULT NULL,
  `description` varchar(200) NOT NULL,
  `type` varchar(20) NOT NULL,
  `script` varchar(1000) NOT NULL,
  `checksum` int DEFAULT NULL,
  `installed_by` varchar(100) NOT NULL,
  `installed_on` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `execution_time` int NOT NULL,
  `success` tinyint(1) NOT NULL,
  PRIMARY KEY (`installed_rank`),
  KEY `flyway_schema_history_s_idx` (`success`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flyway_schema_history`
--

LOCK TABLES `flyway_schema_history` WRITE;
/*!40000 ALTER TABLE `flyway_schema_history` DISABLE KEYS */;
INSERT INTO `flyway_schema_history` VALUES (1,'1','auth mvp','SQL','V1__auth_mvp.sql',-888386094,'root','2026-07-10 05:52:26',74,1),(2,'2','email verification codes','SQL','V2__email_verification_codes.sql',1165448290,'root','2026-07-10 05:52:26',51,1),(3,'3','make student id optional','SQL','V3__make_student_id_optional.sql',1988395756,'root','2026-07-10 05:52:26',39,1),(4,'4','security rate limits','SQL','V4__security_rate_limits.sql',-1291912802,'root','2026-07-10 05:52:26',46,1),(5,'5','project domain','SQL','V5__project_domain.sql',-1229117702,'root','2026-07-10 05:52:26',63,1),(6,'6','project homepage config','SQL','V6__project_homepage_config.sql',-1674645300,'root','2026-07-10 05:52:26',197,1),(7,'7','activity outcome domain','SQL','V7__activity_outcome_domain.sql',540017455,'root','2026-07-12 09:19:20',79,1),(8,'8','account profile','SQL','V8__account_profile.sql',-257535112,'root','2026-07-12 11:05:35',28,1),(9,'9','profile setup token','SQL','V9__profile_setup_token.sql',-1153200088,'root','2026-07-12 13:39:36',120,1),(10,'10','password reset flow token','SQL','V10__password_reset_flow_token.sql',-908457309,'root','2026-07-25 06:22:31',16,1),(11,'11','project memberships','SQL','V11__project_memberships.sql',-1858808137,'root','2026-07-25 06:22:31',59,1),(12,'12','user governance','SQL','V12__user_governance.sql',137089679,'root','2026-07-25 06:22:32',85,1),(13,'13','notifications','SQL','V13__notifications.sql',996360133,'root','2026-07-25 06:22:32',31,1),(14,'14','archive activities','SQL','V14__archive_activities.sql',-861153904,'root','2026-07-25 06:22:32',24,1),(15,'15','drop project members json','SQL','V15__drop_project_members_json.sql',1677301271,'root','2026-07-25 06:22:32',23,1),(16,'16','ops console','SQL','V16__ops_console.sql',688221022,'root','2026-07-25 06:22:32',64,1),(17,'17','project member limit','SQL','V17__project_member_limit.sql',-4453401,'root','2026-08-01 01:41:32',66,1),(18,'18','outcome file storage','SQL','V18__outcome_file_storage.sql',1883890961,'root','2026-08-01 01:41:33',81,1),(19,'19','project custom category','SQL','V19__project_custom_category.sql',-328610368,'root','2026-08-02 10:29:45',24,1),(20,'20','project content markdown','SQL','V20__project_content_markdown.sql',2096718127,'root','2026-08-02 10:29:45',23,1),(21,'21','remove profile setup token','SQL','V21__remove_profile_setup_token.sql',795479631,'root','2026-08-05 08:19:56',137,1),(22,'22','project image assets','SQL','V22__project_image_assets.sql',1992881772,'root','2026-08-05 12:02:15',46,1),(23,'23','project locations','SQL','V23__project_locations.sql',229863293,'root','2026-08-05 14:12:02',115,1),(24,'24','activity location binding','SQL','V24__activity_location_binding.sql',2118996793,'root','2026-08-06 14:50:11',34,1);
/*!40000 ALTER TABLE `flyway_schema_history` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `governance_flags`
--

DROP TABLE IF EXISTS `governance_flags`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `governance_flags` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `subject_type` varchar(16) NOT NULL,
  `subject_id` bigint NOT NULL,
  `subject_label` varchar(200) NOT NULL,
  `context_label` varchar(200) DEFAULT NULL,
  `rule_key` varchar(64) NOT NULL,
  `reason` varchar(200) NOT NULL,
  `status` varchar(16) NOT NULL,
  `detected_at` timestamp(6) NOT NULL,
  `handled_at` timestamp(6) NULL DEFAULT NULL,
  `handled_by` bigint DEFAULT NULL,
  `created_at` timestamp(6) NOT NULL,
  `updated_at` timestamp(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_governance_flags_subject_rule` (`subject_type`,`subject_id`,`rule_key`),
  KEY `idx_governance_flags_status` (`status`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `governance_flags`
--

LOCK TABLES `governance_flags` WRITE;
/*!40000 ALTER TABLE `governance_flags` DISABLE KEYS */;
INSERT INTO `governance_flags` VALUES (2,'USER',15,'',NULL,'user.login-locked','登录失败次数过多，触发锁定','ALLOWLISTED','2026-08-03 07:20:00.005624','2026-08-05 07:42:31.506406',1,'2026-08-03 07:20:00.005923','2026-08-05 07:42:31.507751');
/*!40000 ALTER TABLE `governance_flags` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `notifications`
--

DROP TABLE IF EXISTS `notifications`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notifications` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `recipient_user_id` bigint NOT NULL,
  `type` varchar(32) NOT NULL,
  `template_key` varchar(120) NOT NULL,
  `payload_json` longtext NOT NULL,
  `resource_type` varchar(32) DEFAULT NULL,
  `resource_id` varchar(64) DEFAULT NULL,
  `dedupe_key` varchar(190) NOT NULL,
  `read_at` timestamp(6) NULL DEFAULT NULL,
  `created_at` timestamp(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_notifications_dedupe_key` (`dedupe_key`),
  KEY `idx_notifications_recipient_id` (`recipient_user_id`,`id`),
  KEY `idx_notifications_recipient_read` (`recipient_user_id`,`read_at`),
  KEY `idx_notifications_created_at` (`created_at`),
  CONSTRAINT `fk_notifications_recipient` FOREIGN KEY (`recipient_user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `notifications`
--

LOCK TABLES `notifications` WRITE;
/*!40000 ALTER TABLE `notifications` DISABLE KEYS */;
INSERT INTO `notifications` VALUES (4,14,'PROJECT','project.review.approved','{\"projectName\":\"橘子洲红色研学\"}','project','6','project-review:6:2026-08-02T16:16:19.905223106Z','2026-08-06 07:58:27.410168','2026-08-02 08:16:19.906669'),(5,15,'PROJECT','project.review.approved','{\"projectName\":\"一日一生：换位劳动中的社会体察与青年实践\"}','project','7','project-review:7:2026-08-03T15:56:42.637812053Z',NULL,'2026-08-03 07:56:42.639013');
/*!40000 ALTER TABLE `notifications` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ops_alerts`
--

DROP TABLE IF EXISTS `ops_alerts`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ops_alerts` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `level` varchar(16) NOT NULL,
  `title` varchar(200) NOT NULL,
  `source` varchar(120) NOT NULL,
  `dedupe_key` varchar(190) NOT NULL,
  `status` varchar(32) NOT NULL,
  `first_fired_at` timestamp(6) NOT NULL,
  `last_fired_at` timestamp(6) NOT NULL,
  `status_changed_at` timestamp(6) NULL DEFAULT NULL,
  `status_changed_by` bigint DEFAULT NULL,
  `created_at` timestamp(6) NOT NULL,
  `updated_at` timestamp(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ops_alerts_dedupe_key` (`dedupe_key`),
  KEY `idx_ops_alerts_status` (`status`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ops_alerts`
--

LOCK TABLES `ops_alerts` WRITE;
/*!40000 ALTER TABLE `ops_alerts` DISABLE KEYS */;
INSERT INTO `ops_alerts` VALUES (1,'CRITICAL','全局错误率 8.3% 超过阈值 5.0%','request-metrics','alert:error-rate','FIRING','2026-08-05 06:41:15.004053','2026-08-05 06:45:15.002814',NULL,NULL,'2026-08-05 06:41:15.008875','2026-08-05 06:45:15.005520');
/*!40000 ALTER TABLE `ops_alerts` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `outcomes`
--

DROP TABLE IF EXISTS `outcomes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `outcomes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `project_id` bigint NOT NULL,
  `submitter_id` bigint NOT NULL,
  `title` varchar(120) NOT NULL,
  `type` varchar(32) NOT NULL,
  `url` varchar(500) DEFAULT NULL,
  `cover` varchar(500) DEFAULT NULL,
  `description` varchar(2000) DEFAULT NULL,
  `review_status` varchar(32) NOT NULL,
  `submitted_at` timestamp(6) NOT NULL,
  `reviewed_at` timestamp(6) NULL DEFAULT NULL,
  `reviewer_id` bigint DEFAULT NULL,
  `review_note` varchar(500) DEFAULT NULL,
  `created_at` timestamp(6) NOT NULL,
  `updated_at` timestamp(6) NOT NULL,
  `resource_storage_key` varchar(255) DEFAULT NULL,
  `resource_original_name` varchar(255) DEFAULT NULL,
  `resource_media_type` varchar(100) DEFAULT NULL,
  `resource_size` bigint DEFAULT NULL,
  `cover_storage_key` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_outcomes_resource_storage_key` (`resource_storage_key`),
  UNIQUE KEY `uk_outcomes_cover_storage_key` (`cover_storage_key`),
  KEY `fk_outcomes_submitter` (`submitter_id`),
  KEY `fk_outcomes_reviewer` (`reviewer_id`),
  KEY `idx_outcomes_project_id` (`project_id`),
  KEY `idx_outcomes_review_status` (`review_status`),
  CONSTRAINT `fk_outcomes_project` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`),
  CONSTRAINT `fk_outcomes_reviewer` FOREIGN KEY (`reviewer_id`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_outcomes_submitter` FOREIGN KEY (`submitter_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `outcomes`
--

LOCK TABLES `outcomes` WRITE;
/*!40000 ALTER TABLE `outcomes` DISABLE KEYS */;
/*!40000 ALTER TABLE `outcomes` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `project_image_assets`
--

DROP TABLE IF EXISTS `project_image_assets`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `project_image_assets` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `project_id` bigint NOT NULL,
  `url` varchar(500) NOT NULL,
  `label` varchar(255) DEFAULT NULL,
  `created_at` timestamp(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_project_image_assets_url` (`url`),
  KEY `idx_project_image_assets_project_id` (`project_id`),
  CONSTRAINT `fk_project_image_assets_project` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `project_image_assets`
--

LOCK TABLES `project_image_assets` WRITE;
/*!40000 ALTER TABLE `project_image_assets` DISABLE KEYS */;
/*!40000 ALTER TABLE `project_image_assets` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `project_locations`
--

DROP TABLE IF EXISTS `project_locations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `project_locations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `project_id` bigint NOT NULL,
  `seq` int NOT NULL,
  `province` varchar(60) DEFAULT NULL,
  `adcode` int DEFAULT NULL,
  `city` varchar(60) DEFAULT NULL,
  `city_adcode` int DEFAULT NULL,
  `address` varchar(200) DEFAULT NULL,
  `lng` double NOT NULL,
  `lat` double NOT NULL,
  `created_at` timestamp(6) NOT NULL,
  `image` varchar(300) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_project_locations_project` (`project_id`,`seq`),
  CONSTRAINT `fk_project_locations_project` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `project_locations`
--

LOCK TABLES `project_locations` WRITE;
/*!40000 ALTER TABLE `project_locations` DISABLE KEYS */;
INSERT INTO `project_locations` VALUES (1,6,0,'湖南省',430000,'长沙市',430100,NULL,112.962069,28.18683,'2026-08-02 01:00:18.095303',NULL),(2,7,0,'上海市',310000,'上海市',310100,NULL,121.436882,31.025626,'2026-08-03 07:28:22.287275',NULL);
/*!40000 ALTER TABLE `project_locations` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `project_memberships`
--

DROP TABLE IF EXISTS `project_memberships`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `project_memberships` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `project_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `request_type` varchar(32) NOT NULL,
  `status` varchar(32) NOT NULL,
  `note` varchar(500) DEFAULT NULL,
  `requested_by` bigint NOT NULL,
  `requested_at` timestamp(6) NOT NULL,
  `decided_by` bigint DEFAULT NULL,
  `joined_at` timestamp(6) NULL DEFAULT NULL,
  `leave_requested_at` timestamp(6) NULL DEFAULT NULL,
  `ended_at` timestamp(6) NULL DEFAULT NULL,
  `created_at` timestamp(6) NOT NULL,
  `updated_at` timestamp(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_project_memberships_project_user` (`project_id`,`user_id`),
  KEY `fk_project_memberships_requested_by` (`requested_by`),
  KEY `fk_project_memberships_decided_by` (`decided_by`),
  KEY `idx_project_memberships_project_status` (`project_id`,`status`),
  KEY `idx_project_memberships_user_status` (`user_id`,`status`),
  CONSTRAINT `fk_project_memberships_decided_by` FOREIGN KEY (`decided_by`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_project_memberships_project` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`),
  CONSTRAINT `fk_project_memberships_requested_by` FOREIGN KEY (`requested_by`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_project_memberships_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `project_memberships`
--

LOCK TABLES `project_memberships` WRITE;
/*!40000 ALTER TABLE `project_memberships` DISABLE KEYS */;
/*!40000 ALTER TABLE `project_memberships` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `projects`
--

DROP TABLE IF EXISTS `projects`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `projects` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(120) NOT NULL,
  `summary` varchar(500) DEFAULT NULL,
  `category` int NOT NULL DEFAULT '0',
  `category_name` varchar(60) DEFAULT NULL,
  `pencil_color` varchar(16) DEFAULT NULL,
  `paper_color` varchar(16) DEFAULT NULL,
  `camera_rotation_y` double DEFAULT NULL,
  `camera_rotation_x` double DEFAULT NULL,
  `camera_elevation` double DEFAULT NULL,
  `cover` varchar(300) DEFAULT NULL,
  `content_markdown` longtext,
  `owner_id` bigint NOT NULL,
  `school` varchar(120) DEFAULT NULL,
  `schedule_json` longtext,
  `outcomes_plan_json` longtext,
  `review_status` varchar(32) NOT NULL,
  `stage` varchar(32) NOT NULL,
  `submitted_at` timestamp(6) NULL DEFAULT NULL,
  `reviewed_at` timestamp(6) NULL DEFAULT NULL,
  `reviewer_id` bigint DEFAULT NULL,
  `review_note` varchar(500) DEFAULT NULL,
  `has_results` tinyint(1) NOT NULL DEFAULT '0',
  `has_registration` tinyint(1) NOT NULL DEFAULT '0',
  `created_at` timestamp(6) NOT NULL,
  `updated_at` timestamp(6) NOT NULL,
  `listing_status` varchar(32) NOT NULL DEFAULT 'ONLINE',
  `on_homepage` tinyint(1) NOT NULL DEFAULT '0',
  `display_title` varchar(120) DEFAULT NULL,
  `display_summary` varchar(500) DEFAULT NULL,
  `display_text` longtext,
  `display_image_id` varchar(64) DEFAULT NULL,
  `member_recruitment_enabled` tinyint(1) NOT NULL DEFAULT '0',
  `member_limit` int NOT NULL DEFAULT '50',
  `province` varchar(60) DEFAULT NULL,
  `adcode` int DEFAULT NULL,
  `city` varchar(60) DEFAULT NULL,
  `city_adcode` int DEFAULT NULL,
  `centroid_lng` double DEFAULT NULL,
  `centroid_lat` double DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_projects_reviewer` (`reviewer_id`),
  KEY `idx_projects_owner_id` (`owner_id`),
  KEY `idx_projects_review_status` (`review_status`),
  KEY `idx_projects_on_homepage` (`on_homepage`),
  CONSTRAINT `fk_projects_owner` FOREIGN KEY (`owner_id`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_projects_reviewer` FOREIGN KEY (`reviewer_id`) REFERENCES `users` (`id`),
  CONSTRAINT `chk_projects_member_limit` CHECK ((`member_limit` between 1 and 500))
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `projects`
--

LOCK TABLES `projects` WRITE;
/*!40000 ALTER TABLE `projects` DISABLE KEYS */;
INSERT INTO `projects` VALUES (6,'橘子洲红色研学','橘子洲作为国家级红色教育基地、长沙城市核心地标，坐拥独特的山水洲城自然风貌与深厚的红色人文、湖湘文脉资源，是集红色思政、人文非遗、生态地理、低碳科普于一体的综合性校外研学实践基地。本研学项目立足橘子洲核心文旅与教育资源，打破传统观光模式，以实景课堂、沉浸式体验、动手实操、任务探究为核心，打造分层、分龄、多元化研学课程。课程紧扣中小学学科课标与思政教育要求，串联红色党史学习、湖湘文化探究、自然地理科考、绿色科技科普等多元内容，让学生走出课本、知行合一，在实景研学中厚植爱国情怀、汲取文脉力量、提升实践探究能力，是适配中小学、高校及企事业单位的优质研学实践项目。',0,NULL,NULL,NULL,NULL,NULL,NULL,'/uploads/project-covers/6-859f6ae6409ad73d81b1c28abc72c7cf.jpg','（一）基地核心资源\n橘子洲位于湘江江心，是国内最大的内河江心洲，兼具红色教育、历史人文、自然生态、科技科普四大核心资源，研学底蕴丰厚、场景载体丰富。一是红色资源底蕴深厚，拥有青年毛泽东艺术雕塑、《沁园春·长沙》诗词碑、指点江山石、《湘江评论》主题展馆等标志性红色点位，完整留存青年毛泽东求学求索、心怀家国的奋斗足迹，是湖南省核心红色研学地标。二是湖湘文脉源远流长，汇聚朱张渡口、拱极楼、江神庙、“江天暮雪”潇湘八景原址等历史遗存，承载朱熹、张栻朱张会讲文脉，沉淀千年湖湘经世致用的精神内核。三是科普配套设施完善，园区设有零碳能源体验厅、湖湘非遗文化园、红色主题书店等专属研学场馆，可开展科技科普、非遗实操、党史研读等多样化课程。四是自然生态独具特色，六公里江心洲湿地、湘江滨江风光带形成独特的冲积沙洲地貌，植被资源丰富，是地理、生态学科户外实践的天然课堂。\n（二）核心研学主题课程\n1. 红色思政沉浸式研学\n本课程为橘子洲王牌核心研学项目，以“传承红色基因、致敬青春初心”为主题，摒弃传统单向讲解模式，采用实景剧本闯关、情景演绎、沉浸式剧场的创新教学模式。研学路线串联海关公廨、乐之红色书店、朱张渡口、青年毛泽东雕塑等核心红色点位，学生化身近代进步青年，通过解密党史知识、复刻历史场景、诵读经典诗词、感悟伟人初心等系列任务，深度了解青年毛泽东在湘求学、探索救国道路的青春历程。同时配套党史专题微课、红色感悟分享会、誓词诵读等环节，引导学生感悟百年前青年的家国担当，筑牢爱国主义思想根基，适用于中小学思政研学、高校党史实践及企事业单位红色培训。\n2. 湖湘人文与非遗研学\n依托橘子洲千年人文遗存，打造集诗词研学、古迹寻访、非遗体验于一体的人文美育课程。课程围绕潇湘文脉展开，实景解读历代文人咏诵湘江、橘洲的经典诗词，对照《沁园春·长沙》品读古今山河变迁，开展实景诗词创作、现场习作训练。同时探访朱张会讲旧址、拱极楼等古迹，解读湖湘理学文化与经世致用的地域精神。配套非遗实操课堂，由专业非遗传承人授课，带领学生体验长沙剪纸、棕编、油纸伞手绘等传统技艺，亲手制作文创作品，沉浸式感受传统非遗魅力，树立文化自信。\n3. 零碳科技绿色科普研学\n紧扣“双碳”教育与科学实践课标，依托橘子洲零碳能源体验厅打造特色科技研学课程。课程以绿色低碳、清洁能源科普为核心，通过参观电力发展时间轴、球幕影院沉浸式观影，系统了解风电、光伏、微电网等新型清洁能源技术，学习城市绿色发展、生态保护相关知识。同时设置太阳能模型拼装、低碳知识闯关、环保手绘等动手实践环节，让学生从理论认知走向实操体验，直观理解碳中和、可持续发展的核心内涵，培养绿色环保、科技创新的新时代素养。\n4. 语文课本实景研学\n专为义务教育阶段学生量身打造的轻量化刚需研学课程，精准对接语文课本核心知识点。以《沁园春·长沙》实景教学为核心，带领学生走进诗词诞生地，实地观察橘子洲山水洲城的独特地貌，结合实景解读诗词意象、创作背景、思想内涵，打破课本与实景的壁垒。通过全员集体诵读、名师精讲、实景观察、现场写作等环节，帮助学生吃透课本知识点，提升诗词鉴赏、写景习作能力，配套专属研学手册，包含知识点梳理、观察思考题、实践任务，完美适配校内课外实践作业要求。\n5. 自然地理生态研学\n依托橘子洲独特的江心冲积沙洲地貌与滨江湿地生态资源，开展户外地理生态科考实践。课程聚焦自然学科知识落地，带领学生探究湘江冲积沙洲的形成原理、湘江水文特征、长沙山水洲城的城市地理格局；开展园区植被科考，识别滨江湿地特色植物、原生绿植种类，学习植物分类、生态保护知识，完成户外观察笔记。同时结合沿江徒步、生态主题分享等活动，让学生亲近自然、探索自然，提升地理观察、科学探究与户外实践能力。\n（三）研学时长适配方案\n项目支持个性化定制，适配不同学校、不同群体的研学需求，分为标准化三类方案。一是半日研学方案，时长3小时，可选课本诗词、非遗体验、零碳科普任意单一主题，轻量化、高效率，适合市区学校短途实践。二是一日标准研学方案，时长6-8小时，采用“红色主线+人文/科普辅线”组合模式，内容饱满、主次分明，配备全程研学导师、任务手册、实操材料，是中小学主流研学选择。三是两日深度研学方案，整合橘子洲全主题课程，联动岳麓书院等周边文旅资源，增设专题研讨、研学报告撰写、沉浸式剧场观看等环节，适合深度实践、研学评比、综合素质拓展。同时可针对机关企业、党员群体定制专属党建红色培训课程。\n（四）项目特色与育人价值\n本研学项目区别于传统观光游览，具备沉浸式、场景化、学科化、分层化四大核心优势。课程严格贴合中小学课标要求，区分小学趣味体验、初高中深度探究、成人专题培训，精准适配不同年龄段认知水平；采用“讲解+任务+实操+研讨”多元教学模式，实现行走式实景教学，真正做到知行合一；配备持证研学导师、专业党史讲师、非遗传承人、科普讲解员分层授课，教学专业性强；配套完善的研学物料、开结营仪式、后勤服务，可提供一站式研学解决方案。\n项目核心育人目标清晰，通过红色研学铸魂育人，传承红色基因、厚植家国情怀；通过人文非遗研学深耕文脉，感悟湖湘精神、增强文化自信；通过自然与科技研学拓展视野，提升科学探究、动手实践能力；全方位助力学生综合素质提升，落实立德树人的根本教育任务。',14,'上海交通大学','[{\"phase\": \"研学\", \"date\": \"2026-08-02\", \"done\": false, \"endDate\": \"2026-08-03\", \"locations\": [0]}]','[\"调研报告一份\"]','APPROVED','ONGOING','2026-08-02 07:55:43.090187','2026-08-02 08:16:19.905223',1,NULL,0,0,'2026-08-02 01:00:18.095303','2026-08-06 07:59:28.315755','ONLINE',1,'长沙','橘子洲作为国家级红色教育基地、长沙城市核心地标，坐拥独特的山水洲城自然风貌与深厚的红色人文、湖湘文脉资源，是集红色思政、人文非遗、生态地理、低碳科普于一体的综合性校外研学实践基地。本研学项目立足橘子洲核心文旅与教育资源，打破传统观光模式，以实景课堂、沉浸式体验、动手实操、任务探究为核心，打造分层、分龄、多元化研学课程。课程紧扣中小学学科课标与思政教育要求，串联红色党史学习、湖湘文化探究、自然地理科考、绿色科技科普等多元内容，让学生走出课本、知行合一，在实景研学中厚植爱国情怀、汲取文脉力量、提升实践探究能力，是适配中小学、高校及企事业单位的优质研学实践项目。','（一）基地核心资源\n橘子洲位于湘江江心，是国内最大的内河江心洲，兼具红色教育、历史人文、自然生态、科技科普四大核心资源，研学底蕴丰厚、场景载体丰富。一是红色资源底蕴深厚，拥有青年毛泽东艺术雕塑、《沁园春·长沙》诗词碑、指点江山石、《湘江评论》主题展馆等标志性红色点位，完整留存青年毛泽东求学求索、心怀家国的奋斗足迹，是湖南省核心红色研学地标。二是湖湘文脉源远流长，汇聚朱张渡口、拱极楼、江神庙、“江天暮雪”潇湘八景原址等历史遗存，承载朱熹、张栻朱张会讲文脉，沉淀千年湖湘经世致用的精神内核。三是科普配套设施完善，园区设有零碳能源体验厅、湖湘非遗文化园、红色主题书店等专属研学场馆，可开展科技科普、非遗实操、党史研读等多样化课程。四是自然生态独具特色，六公里江心洲湿地、湘江滨江风光带形成独特的冲积沙洲地貌，植被资源丰富，是地理、生态学科户外实践的天然课堂。\n（二）核心研学主题课程\n1. 红色思政沉浸式研学\n本课程为橘子洲王牌核心研学项目，以“传承红色基因、致敬青春初心”为主题，摒弃传统单向讲解模式，采用实景剧本闯关、情景演绎、沉浸式剧场的创新教学模式。研学路线串联海关公廨、乐之红色书店、朱张渡口、青年毛泽东雕塑等核心红色点位，学生化身近代进步青年，通过解密党史知识、复刻历史场景、诵读经典诗词、感悟伟人初心等系列任务，深度了解青年毛泽东在湘求学、探索救国道路的青春历程。同时配套党史专题微课、红色感悟分享会、誓词诵读等环节，引导学生感悟百年前青年的家国担当，筑牢爱国主义思想根基，适用于中小学思政研学、高校党史实践及企事业单位红色培训。\n2. 湖湘人文与非遗研学\n依托橘子洲千年人文遗存，打造集诗词研学、古迹寻访、非遗体验于一体的人文美育课程。课程围绕潇湘文脉展开，实景解读历代文人咏诵湘江、橘洲的经典诗词，对照《沁园春·长沙》品读古今山河变迁，开展实景诗词创作、现场习作训练。同时探访朱张会讲旧址、拱极楼等古迹，解读湖湘理学文化与经世致用的地域精神。配套非遗实操课堂，由专业非遗传承人授课，带领学生体验长沙剪纸、棕编、油纸伞手绘等传统技艺，亲手制作文创作品，沉浸式感受传统非遗魅力，树立文化自信。\n3. 零碳科技绿色科普研学\n紧扣“双碳”教育与科学实践课标，依托橘子洲零碳能源体验厅打造特色科技研学课程。课程以绿色低碳、清洁能源科普为核心，通过参观电力发展时间轴、球幕影院沉浸式观影，系统了解风电、光伏、微电网等新型清洁能源技术，学习城市绿色发展、生态保护相关知识。同时设置太阳能模型拼装、低碳知识闯关、环保手绘等动手实践环节，让学生从理论认知走向实操体验，直观理解碳中和、可持续发展的核心内涵，培养绿色环保、科技创新的新时代素养。\n4. 语文课本实景研学\n专为义务教育阶段学生量身打造的轻量化刚需研学课程，精准对接语文课本核心知识点。以《沁园春·长沙》实景教学为核心，带领学生走进诗词诞生地，实地观察橘子洲山水洲城的独特地貌，结合实景解读诗词意象、创作背景、思想内涵，打破课本与实景的壁垒。通过全员集体诵读、名师精讲、实景观察、现场写作等环节，帮助学生吃透课本知识点，提升诗词鉴赏、写景习作能力，配套专属研学手册，包含知识点梳理、观察思考题、实践任务，完美适配校内课外实践作业要求。\n5. 自然地理生态研学\n依托橘子洲独特的江心冲积沙洲地貌与滨江湿地生态资源，开展户外地理生态科考实践。课程聚焦自然学科知识落地，带领学生探究湘江冲积沙洲的形成原理、湘江水文特征、长沙山水洲城的城市地理格局；开展园区植被科考，识别滨江湿地特色植物、原生绿植种类，学习植物分类、生态保护知识，完成户外观察笔记。同时结合沿江徒步、生态主题分享等活动，让学生亲近自然、探索自然，提升地理观察、科学探究与户外实践能力。\n（三）研学时长适配方案\n项目支持个性化定制，适配不同学校、不同群体的研学需求，分为标准化三类方案。一是半日研学方案，时长3小时，可选课本诗词、非遗体验、零碳科普任意单一主题，轻量化、高效率，适合市区学校短途实践。二是一日标准研学方案，时长6-8小时，采用“红色主线+人文/科普辅线”组合模式，内容饱满、主次分明，配备全程研学导师、任务手册、实操材料，是中小学主流研学选择。三是两日深度研学方案，整合橘子洲全主题课程，联动岳麓书院等周边文旅资源，增设专题研讨、研学报告撰写、沉浸式剧场观看等环节，适合深度实践、研学评比、综合素质拓展。同时可针对机关企业、党员群体定制专属党建红色培训课程。\n（四）项目特色与育人价值\n本研学项目区别于传统观光游览，具备沉浸式、场景化、学科化、分层化四大核心优势。课程严格贴合中小学课标要求，区分小学趣味体验、初高中深度探究、成人专题培训，精准适配不同年龄段认知水平；采用“讲解+任务+实操+研讨”多元教学模式，实现行走式实景教学，真正做到知行合一；配备持证研学导师、专业党史讲师、非遗传承人、科普讲解员分层授课，教学专业性强；配套完善的研学物料、开结营仪式、后勤服务，可提供一站式研学解决方案。\n项目核心育人目标清晰，通过红色研学铸魂育人，传承红色基因、厚植家国情怀；通过人文非遗研学深耕文脉，感悟湖湘精神、增强文化自信；通过自然与科技研学拓展视野，提升科学探究、动手实践能力；全方位助力学生综合素质提升，落实立德树人的根本教育任务。',NULL,1,50,'湖南省',430000,'长沙市',430100,112.962069,28.18683),(7,'一日一生：换位劳动中的社会体察与青年实践','近年来，随着城市化进程加快和社会分工不断细化，人们的日常生活越来越依赖于庞大的劳动体系支撑。从粮食生产、渔业捕捞、传统工艺制作，到外卖配送、物流运输、餐饮服务、校园后勤，大量劳动者共同维系着社会正常运转。然而，由于职业分工和生活方式变化，青年学生与真实劳动现场之间的距离正在不断拉大，对劳动过程、劳动价值以及劳动者群体的认知也相对有限。\n与此同时，国家高度重视劳动教育和实践育人工作。《关于全面加强新时代大中小学劳动教育的意见》《关于加强新就业群体服务管理的意见》等文件相继出台，对新时代劳动教育提出了新的要求。如何让青年学生走出课堂、走进社会，在真实劳动中理解中国、认识社会、服务人民，成为新时代实践育人的重要课题。\n基于此，“一日·一生”项目在前期实践基础上进一步深化，围绕生产劳动与服务劳动两大方向，组织学生深入农业、渔业、传统工艺、物流配送、餐饮服务、校园后勤等真实劳动场景，通过沉浸式劳动体验与调查研究相结合的方式，探索新时代劳动教育的新路径。',8,NULL,NULL,NULL,NULL,NULL,NULL,'/uploads/project-covers/7-368551dd32a037924d776db07abd309a.jpg','一、项目背景\n近年来，随着城市化进程加快和社会分工不断细化，人们的日常生活越来越依赖于庞大的劳动体系支撑。从粮食生产、渔业捕捞、传统工艺制作，到外卖配送、物流运输、餐饮服务、校园后勤，大量劳动者共同维系着社会正常运转。然而，由于职业分工和生活方式变化，青年学生与真实劳动现场之间的距离正在不断拉大，对劳动过程、劳动价值以及劳动者群体的认知也相对有限。\n与此同时，国家高度重视劳动教育和实践育人工作。《关于全面加强新时代大中小学劳动教育的意见》《关于加强新就业群体服务管理的意见》等文件相继出台，对新时代劳动教育提出了新的要求。如何让青年学生走出课堂、走进社会，在真实劳动中理解中国、认识社会、服务人民，成为新时代实践育人的重要课题。\n基于此，“一日·一生”项目在前期实践基础上进一步深化，围绕生产劳动与服务劳动两大方向，组织学生深入农业、渔业、传统工艺、物流配送、餐饮服务、校园后勤等真实劳动场景，通过沉浸式劳动体验与调查研究相结合的方式，探索新时代劳动教育的新路径。\n\n二、项目意义\n本项目不仅关注劳动体验本身，更关注劳动背后的社会运行逻辑。\n通过进入不同劳动现场，帮助青年学生理解粮食如何生产、商品如何流通、服务如何供给、文化如何传承，从而重新认识支撑人民城市建设和社会运转的劳动体系。\n项目同时关注传统工艺传承、新就业群体发展、现代农业转型、基层服务保障等现实议题，引导青年学生在实践中发现问题、分析问题，并尝试结合自身专业背景开展进一步探索。\n在劳动教育层面，项目有助于增强青年学生劳动观念和社会责任感；在社会层面，有助于推动社会公众关注劳动者群体，传播劳动价值，营造尊重劳动、尊重劳动者的良好氛围。\n\n三、项目目标\n深入农业、渔业、传统工艺、物流配送、外卖服务、校园后勤等劳动现场，开展沉浸式劳动体验。\n围绕生产劳动与服务劳动开展社会观察与人物访谈，记录劳动者真实工作状态与生活故事。\n聚焦现代农业、传统工艺传承、新就业群体发展等议题，形成专题调研成果。\n探索人工智能、数字化技术与劳动教育结合的可能路径，提升劳动教育传播效果。\n推动劳动教育从“体验劳动”向“发现问题、研究问题、传播问题”进一步深化。\n\n四、实施方法\n项目采用“体验+调研+传播+探索”四位一体的实施模式。\n（一）沉浸式劳动体验\n组织学生进入农业基地、渔业生产现场、传统工艺工坊、物流配送体系、校园后勤系统等真实劳动场景，通过跟岗劳动、岗位实践等形式深入了解劳动过程。\n（二）社会调查与人物访谈\n围绕劳动者工作状态、职业认同、行业发展现状等内容开展访谈与调研，形成劳动观察记录。\n（三）专题研究\n针对智慧农业、传统工艺传承、新就业群体、校园后勤保障等议题开展专题研究，探索劳动教育与社会发展之间的联系。\n（四）数字化传播\n通过纪录片、人物故事、专题推送、影像记录等形式传播实践成果。同时探索利用人工智能技术建设劳动数字档案库，对访谈资料、影像素材和调研成果进行系统整理与展示，扩大劳动教育社会影响力。\n\n五、实际应用价值\n项目成果可为高校劳动教育课程建设、实践育人模式创新和劳动教育案例研究提供参考。\n通过与农业基地、传统工艺工坊、企业和社会组织合作，推动建设长期实践基地，形成可持续开展的劳动教育平台。\n同时，项目形成的劳动观察记录、专题调研成果和数字化档案，可为社会公众了解劳动群体、认识行业发展现状提供真实案例与参考资料。\n\n六、现实指导意义\n本项目尝试突破传统劳动教育“短期体验、即时感悟”的模式，探索“劳动体验—问题发现—调查研究—社会传播”的实践路径。\n项目聚焦人民城市建设背景下的生产劳动与服务劳动，通过真实劳动现场观察，引导青年学生理解社会运行机制、增强社会责任意识，并尝试利用专业知识参与社会问题研究与传播。\n项目对于推动劳动教育高质量发展、提升青年社会认知能力、增强劳动教育社会影响力具有积极意义，也为新时代高校实践育人提供了新的探索方向。',15,'上海交通大学','[{\"phase\": \"江西安徽\", \"date\": \"2026-07-06\", \"endDate\": \"2026-07-10\", \"done\": false, \"locations\": [0]}, {\"phase\": \"福建莆田\", \"date\": \"2026-09-01\", \"endDate\": \"2026-09-03\", \"done\": false, \"locations\": [0]}]','[\"调研报告一份\",\"纪录片两部\"]','APPROVED','ONGOING','2026-08-03 07:30:51.347691','2026-08-03 07:56:42.637812',1,'非常好！',0,0,'2026-08-03 07:28:22.287275','2026-08-05 07:41:46.567032','ONLINE',1,NULL,NULL,NULL,NULL,0,50,'上海市',310000,'上海市',310100,121.436882,31.025626);
/*!40000 ALTER TABLE `projects` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `registrations`
--

DROP TABLE IF EXISTS `registrations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `registrations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activity_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `name` varchar(80) NOT NULL,
  `student_id` varchar(32) NOT NULL,
  `contact` varchar(80) NOT NULL,
  `note` varchar(500) DEFAULT NULL,
  `status` varchar(32) NOT NULL,
  `decided_at` timestamp(6) NULL DEFAULT NULL,
  `decided_by` bigint DEFAULT NULL,
  `created_at` timestamp(6) NOT NULL,
  `updated_at` timestamp(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_registrations_activity_user` (`activity_id`,`user_id`),
  KEY `fk_registrations_user` (`user_id`),
  KEY `fk_registrations_decider` (`decided_by`),
  KEY `idx_registrations_status` (`status`),
  CONSTRAINT `fk_registrations_activity` FOREIGN KEY (`activity_id`) REFERENCES `activities` (`id`),
  CONSTRAINT `fk_registrations_decider` FOREIGN KEY (`decided_by`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_registrations_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `registrations`
--

LOCK TABLES `registrations` WRITE;
/*!40000 ALTER TABLE `registrations` DISABLE KEYS */;
/*!40000 ALTER TABLE `registrations` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `request_metrics`
--

DROP TABLE IF EXISTS `request_metrics`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `request_metrics` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `bucket_start` timestamp(6) NOT NULL,
  `path` varchar(120) NOT NULL,
  `request_count` int NOT NULL,
  `error_count` int NOT NULL,
  `total_millis` bigint NOT NULL,
  `p95_millis` int NOT NULL,
  `created_at` timestamp(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_request_metrics_bucket_path` (`bucket_start`,`path`),
  KEY `idx_request_metrics_bucket` (`bucket_start`)
) ENGINE=InnoDB AUTO_INCREMENT=2977 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `request_metrics`
--

LOCK TABLES `request_metrics` WRITE;
/*!40000 ALTER TABLE `request_metrics` DISABLE KEYS */;
INSERT INTO `request_metrics` VALUES (2045,'2026-08-02 00:25:00.000000','/api/auth/logout',1,0,24,24,'2026-08-02 00:26:05.001251'),(2046,'2026-08-02 00:25:00.000000','/api/public/map/activities',2,0,11,6,'2026-08-02 00:26:05.002528'),(2047,'2026-08-02 00:25:00.000000','/api/public/map/locations',2,0,16,9,'2026-08-02 00:26:05.003349'),(2048,'2026-08-02 00:25:00.000000','/api/locations',3,0,25,9,'2026-08-02 00:26:05.004052'),(2049,'2026-08-02 00:25:00.000000','/api/workspace/projects/stats',2,0,22,13,'2026-08-02 00:26:05.004604'),(2050,'2026-08-02 00:25:00.000000','/api/workspace/project-invitations',2,0,26,15,'2026-08-02 00:26:05.005185'),(2051,'2026-08-02 00:25:00.000000','/api/account/me',2,0,19,11,'2026-08-02 00:26:05.005742'),(2052,'2026-08-02 00:25:00.000000','/api/account/notifications/unread-count',5,0,55,13,'2026-08-02 00:26:05.006411'),(2053,'2026-08-02 00:25:00.000000','/api/workspace/projects',2,0,23,14,'2026-08-02 00:26:05.006833'),(2054,'2026-08-02 00:25:00.000000','/api/auth/login',1,0,124,124,'2026-08-02 00:26:05.007282'),(2055,'2026-08-02 00:25:00.000000','/api/results',2,0,18,9,'2026-08-02 00:26:05.007723'),(2056,'2026-08-02 00:25:00.000000','/api/activities',2,0,16,8,'2026-08-02 00:26:05.008119'),(2057,'2026-08-02 00:26:00.000000','/api/account/me',3,0,27,11,'2026-08-02 00:27:05.001266'),(2058,'2026-08-02 00:26:00.000000','/api/public/map/activities',3,0,21,8,'2026-08-02 00:27:05.002321'),(2059,'2026-08-02 00:26:00.000000','/api/public/map/locations',3,0,30,12,'2026-08-02 00:27:05.002970'),(2060,'2026-08-02 00:26:00.000000','/api/account/notifications/unread-count',7,0,72,12,'2026-08-02 00:27:05.003625'),(2061,'2026-08-02 00:27:00.000000','/api/account/notifications/unread-count',3,0,27,10,'2026-08-02 00:28:05.000791'),(2062,'2026-08-02 00:28:00.000000','/api/account/notifications/unread-count',2,0,20,11,'2026-08-02 00:29:05.000861'),(2063,'2026-08-02 00:31:00.000000','/api/account/notifications/unread-count',2,0,44,29,'2026-08-02 00:32:05.000830'),(2064,'2026-08-02 00:31:00.000000','/api/public/map/locations',1,0,7,7,'2026-08-02 00:32:05.001865'),(2065,'2026-08-02 00:31:00.000000','/api/account/me',1,0,25,25,'2026-08-02 00:32:05.002451'),(2066,'2026-08-02 00:31:00.000000','/api/public/map/activities',1,0,7,7,'2026-08-02 00:32:05.002853'),(2067,'2026-08-02 00:32:00.000000','/api/public/map/activities',2,0,15,9,'2026-08-02 00:33:05.000803'),(2068,'2026-08-02 00:32:00.000000','/api/account/notifications/unread-count',2,0,23,12,'2026-08-02 00:33:05.001852'),(2069,'2026-08-02 00:32:00.000000','/api/public/map/locations',2,0,17,9,'2026-08-02 00:33:05.002555'),(2070,'2026-08-02 00:32:00.000000','/api/account/me',1,0,5,5,'2026-08-02 00:33:05.003171'),(2071,'2026-08-02 00:33:00.000000','/api/account/notifications/unread-count',1,0,11,11,'2026-08-02 00:34:05.000770'),(2072,'2026-08-02 00:51:00.000000','/api/account/notifications/unread-count',1,0,13,13,'2026-08-02 00:52:05.000814'),(2073,'2026-08-02 00:52:00.000000','/api/account/notifications/unread-count',1,0,12,12,'2026-08-02 00:53:05.000785'),(2074,'2026-08-02 00:53:00.000000','/api/account/notifications/unread-count',5,0,46,10,'2026-08-02 00:54:05.001091'),(2075,'2026-08-02 00:54:00.000000','/api/public/map/locations',2,0,19,11,'2026-08-02 00:55:05.001177'),(2076,'2026-08-02 00:54:00.000000','/api/account/notifications/unread-count',8,0,80,11,'2026-08-02 00:55:05.003021'),(2077,'2026-08-02 00:54:00.000000','/api/public/map/activities',2,0,16,9,'2026-08-02 00:55:05.003946'),(2078,'2026-08-02 00:54:00.000000','/api/account/me',2,0,14,9,'2026-08-02 00:55:05.004519'),(2079,'2026-08-02 00:55:00.000000','/api/public/map/locations',2,0,16,9,'2026-08-02 00:56:05.001212'),(2080,'2026-08-02 00:55:00.000000','/api/account/notifications/unread-count',3,0,28,10,'2026-08-02 00:56:05.002969'),(2081,'2026-08-02 00:55:00.000000','/api/account/me',2,0,12,6,'2026-08-02 00:56:05.004125'),(2082,'2026-08-02 00:55:00.000000','/api/public/map/activities',2,0,13,8,'2026-08-02 00:56:05.005217'),(2083,'2026-08-02 00:56:00.000000','/api/account/notifications/unread-count',1,0,15,15,'2026-08-02 00:57:05.000799'),(2084,'2026-08-02 00:59:00.000000','/api/account/notifications/unread-count',1,0,8,8,'2026-08-02 01:00:05.000916'),(2085,'2026-08-02 01:00:00.000000','/api/workspace/projects/{id}',1,0,23,23,'2026-08-02 01:01:05.000825'),(2086,'2026-08-02 01:00:00.000000','/api/workspace/projects',1,0,171,171,'2026-08-02 01:01:05.001814'),(2087,'2026-08-02 01:00:00.000000','/api/account/notifications/unread-count',2,0,14,8,'2026-08-02 01:01:05.002406'),(2088,'2026-08-02 01:01:00.000000','/api/account/notifications/unread-count',1,0,9,9,'2026-08-02 01:02:05.000826'),(2089,'2026-08-02 01:02:00.000000','/api/account/notifications/unread-count',2,0,18,10,'2026-08-02 01:03:05.001138'),(2090,'2026-08-02 01:03:00.000000','/api/account/notifications/unread-count',5,0,52,14,'2026-08-02 01:04:05.001243'),(2091,'2026-08-02 01:08:00.000000','/api/account/notifications/unread-count',3,0,29,11,'2026-08-02 01:09:05.000842'),(2092,'2026-08-02 01:09:00.000000','/api/account/notifications/unread-count',1,0,11,11,'2026-08-02 01:10:05.000839'),(2093,'2026-08-02 01:09:00.000000','/api/workspace/projects/{id}',3,0,73,34,'2026-08-02 01:10:05.001837'),(2094,'2026-08-02 01:10:00.000000','/api/account/notifications/unread-count',3,0,34,15,'2026-08-02 01:11:05.000846'),(2095,'2026-08-02 01:11:00.000000','/api/account/notifications/unread-count',5,0,47,12,'2026-08-02 01:12:05.001151'),(2096,'2026-08-02 01:12:00.000000','/api/public/map/activities',1,0,6,6,'2026-08-02 01:13:05.001144'),(2097,'2026-08-02 01:12:00.000000','/api/account/notifications/unread-count',3,0,26,9,'2026-08-02 01:13:05.002602'),(2098,'2026-08-02 01:12:00.000000','/api/public/map/locations',1,0,7,7,'2026-08-02 01:13:05.003553'),(2099,'2026-08-02 01:12:00.000000','/api/account/me',1,0,8,8,'2026-08-02 01:13:05.004378'),(2100,'2026-08-02 01:12:00.000000','/api/workspace/projects/{id}',1,0,24,24,'2026-08-02 01:13:05.005140'),(2101,'2026-08-02 01:16:00.000000','/api/account/notifications/unread-count',1,0,11,11,'2026-08-02 01:17:05.001074'),(2102,'2026-08-02 01:17:00.000000','/api/account/notifications/unread-count',4,0,40,10,'2026-08-02 01:18:05.001441'),(2103,'2026-08-02 01:19:00.000000','/api/account/notifications/unread-count',1,0,10,10,'2026-08-02 01:20:05.000871'),(2104,'2026-08-02 01:20:00.000000','/api/account/notifications/unread-count',3,0,29,10,'2026-08-02 01:21:05.000838'),(2105,'2026-08-02 01:22:00.000000','/api/account/notifications/unread-count',2,0,16,9,'2026-08-02 01:23:05.001066'),(2106,'2026-08-02 01:29:00.000000','/api/account/notifications/unread-count',5,0,44,10,'2026-08-02 01:30:05.001083'),(2107,'2026-08-02 01:30:00.000000','/api/account/notifications/unread-count',1,0,13,13,'2026-08-02 01:31:05.000777'),(2108,'2026-08-02 01:34:00.000000','/api/account/notifications/unread-count',2,0,20,11,'2026-08-02 01:35:05.000803'),(2109,'2026-08-02 01:36:00.000000','/api/account/notifications/unread-count',2,0,20,11,'2026-08-02 01:37:05.000795'),(2110,'2026-08-02 01:38:00.000000','/api/account/notifications/unread-count',2,0,20,12,'2026-08-02 01:39:05.000844'),(2111,'2026-08-02 01:42:00.000000','/api/account/notifications/unread-count',2,0,21,12,'2026-08-02 01:43:05.000947'),(2112,'2026-08-02 01:43:00.000000','/api/account/notifications/unread-count',4,0,34,10,'2026-08-02 01:44:05.000907'),(2113,'2026-08-02 01:44:00.000000','/api/account/notifications/unread-count',2,0,15,8,'2026-08-02 01:45:05.000817'),(2114,'2026-08-02 01:46:00.000000','/api/account/notifications/unread-count',1,0,10,10,'2026-08-02 01:47:05.000939'),(2115,'2026-08-02 01:48:00.000000','/api/account/notifications/unread-count',3,0,31,11,'2026-08-02 01:49:05.001219'),(2116,'2026-08-02 01:50:00.000000','/api/account/notifications/unread-count',4,0,31,9,'2026-08-02 01:51:05.001096'),(2117,'2026-08-02 01:51:00.000000','/api/account/notifications/unread-count',3,0,29,11,'2026-08-02 01:52:05.000803'),(2118,'2026-08-02 01:52:00.000000','/api/account/notifications/unread-count',1,0,10,10,'2026-08-02 01:53:05.001156'),(2119,'2026-08-02 01:54:00.000000','/api/account/notifications/unread-count',1,0,12,12,'2026-08-02 01:55:05.001254'),(2120,'2026-08-02 01:55:00.000000','/api/account/notifications/unread-count',3,0,30,11,'2026-08-02 01:56:05.001169'),(2121,'2026-08-02 01:56:00.000000','/api/account/notifications/unread-count',3,0,25,10,'2026-08-02 01:57:05.001097'),(2122,'2026-08-02 01:57:00.000000','/api/account/notifications/unread-count',10,0,81,9,'2026-08-02 01:58:05.000767'),(2123,'2026-08-02 01:58:00.000000','/api/account/notifications/unread-count',13,0,101,9,'2026-08-02 01:59:05.000784'),(2124,'2026-08-02 01:59:00.000000','/api/account/notifications/unread-count',1,0,9,9,'2026-08-02 02:00:05.000778'),(2125,'2026-08-02 02:03:00.000000','/api/account/notifications/unread-count',3,0,25,9,'2026-08-02 02:04:05.001127'),(2126,'2026-08-02 02:08:00.000000','/api/account/notifications/unread-count',2,0,20,12,'2026-08-02 02:09:05.001560'),(2127,'2026-08-02 02:09:00.000000','/api/account/notifications/unread-count',4,0,35,10,'2026-08-02 02:10:05.000981'),(2128,'2026-08-02 02:10:00.000000','/api/account/notifications/unread-count',4,0,36,10,'2026-08-02 02:11:05.001197'),(2129,'2026-08-02 02:11:00.000000','/api/account/notifications/unread-count',4,0,36,10,'2026-08-02 02:12:05.001015'),(2130,'2026-08-02 02:12:00.000000','/api/account/me',2,0,10,5,'2026-08-02 02:13:05.000923'),(2131,'2026-08-02 02:12:00.000000','/api/workspace/projects/{id}',2,0,37,24,'2026-08-02 02:13:05.002061'),(2132,'2026-08-02 02:12:00.000000','/api/account/notifications/unread-count',3,0,24,9,'2026-08-02 02:13:05.002751'),(2133,'2026-08-02 02:12:00.000000','/api/public/map/activities',2,0,11,7,'2026-08-02 02:13:05.003445'),(2134,'2026-08-02 02:12:00.000000','/api/public/map/locations',2,0,14,8,'2026-08-02 02:13:05.004020'),(2135,'2026-08-02 02:14:00.000000','/api/public/map/locations',1,0,8,8,'2026-08-02 02:15:05.001095'),(2136,'2026-08-02 02:14:00.000000','/api/account/notifications/unread-count',1,0,8,8,'2026-08-02 02:15:05.002555'),(2137,'2026-08-02 02:14:00.000000','/api/workspace/projects/{id}',1,0,15,15,'2026-08-02 02:15:05.003644'),(2138,'2026-08-02 02:14:00.000000','/api/account/me',1,0,5,5,'2026-08-02 02:15:05.004831'),(2139,'2026-08-02 02:14:00.000000','/api/public/map/activities',1,0,4,4,'2026-08-02 02:15:05.005790'),(2140,'2026-08-02 02:15:00.000000','/api/public/map/locations',4,0,32,9,'2026-08-02 02:16:05.000714'),(2141,'2026-08-02 02:15:00.000000','/api/account/notifications/unread-count',4,0,22,6,'2026-08-02 02:16:05.001809'),(2142,'2026-08-02 02:15:00.000000','/api/public/map/activities',4,0,22,7,'2026-08-02 02:16:05.002408'),(2143,'2026-08-02 02:15:00.000000','/api/workspace/projects/{id}',4,0,78,24,'2026-08-02 02:16:05.002781'),(2144,'2026-08-02 02:19:00.000000','/api/account/me',2,0,10,5,'2026-08-02 02:20:05.001194'),(2145,'2026-08-02 02:19:00.000000','/api/public/map/activities',2,0,10,6,'2026-08-02 02:20:05.002476'),(2146,'2026-08-02 02:19:00.000000','/api/workspace/projects/{id}',2,0,34,18,'2026-08-02 02:20:05.003411'),(2147,'2026-08-02 02:19:00.000000','/api/public/map/locations',2,0,16,8,'2026-08-02 02:20:05.004074'),(2148,'2026-08-02 02:19:00.000000','/api/account/notifications/unread-count',2,0,15,8,'2026-08-02 02:20:05.004637'),(2149,'2026-08-02 02:29:00.000000','/api/account/me',1,0,9,9,'2026-08-02 02:30:05.006575'),(2150,'2026-08-02 03:00:00.000000','/api/account/notifications/unread-count',6,0,179,112,'2026-08-02 03:01:05.003508'),(2151,'2026-08-02 03:00:00.000000','/api/public/map/locations',1,0,18,18,'2026-08-02 03:01:05.014261'),(2152,'2026-08-02 03:00:00.000000','/api/public/map/activities',1,0,20,20,'2026-08-02 03:01:05.016051'),(2153,'2026-08-02 03:00:00.000000','/api/workspace/projects/{id}',1,0,62,62,'2026-08-02 03:01:05.017469'),(2154,'2026-08-02 03:00:00.000000','/api/account/me',1,0,18,18,'2026-08-02 03:01:05.018622'),(2155,'2026-08-02 03:01:00.000000','/api/account/notifications/unread-count',1,0,12,12,'2026-08-02 03:02:05.001756'),(2156,'2026-08-02 03:02:00.000000','/api/account/notifications/unread-count',1,0,11,11,'2026-08-02 03:03:05.001154'),(2157,'2026-08-02 03:08:00.000000','/api/account/notifications/unread-count',2,0,27,16,'2026-08-02 03:09:05.001326'),(2158,'2026-08-02 03:08:00.000000','/api/public/map/locations',2,0,26,13,'2026-08-02 03:09:05.002869'),(2159,'2026-08-02 03:08:00.000000','/api/public/map/activities',2,0,20,11,'2026-08-02 03:09:05.003715'),(2160,'2026-08-02 03:08:00.000000','/api/workspace/projects/{id}',2,0,61,31,'2026-08-02 03:09:05.004439'),(2161,'2026-08-02 03:08:00.000000','/api/account/me',2,0,21,11,'2026-08-02 03:09:05.005085'),(2162,'2026-08-02 03:09:00.000000','/api/workspace/projects/{id}',3,0,74,28,'2026-08-02 03:10:05.001114'),(2163,'2026-08-02 03:10:00.000000','/api/workspace/projects/{id}',4,0,115,34,'2026-08-02 03:11:05.001708'),(2164,'2026-08-02 03:10:00.000000','/api/account/me',2,0,18,11,'2026-08-02 03:11:05.003613'),(2165,'2026-08-02 03:10:00.000000','/api/public/map/locations',2,0,24,13,'2026-08-02 03:11:05.004913'),(2166,'2026-08-02 03:10:00.000000','/api/account/notifications/unread-count',2,0,27,15,'2026-08-02 03:11:05.013133'),(2167,'2026-08-02 03:10:00.000000','/api/public/map/activities',2,0,17,9,'2026-08-02 03:11:05.015922'),(2168,'2026-08-02 03:21:00.000000','/api/workspace/projects/{id}',3,0,129,86,'2026-08-02 03:22:05.001347'),(2169,'2026-08-02 03:21:00.000000','/api/account/notifications/unread-count',3,0,44,18,'2026-08-02 03:22:05.003147'),(2170,'2026-08-02 03:29:00.000000','/api/public/map/activities',1,0,18,18,'2026-08-02 03:30:05.004120'),(2171,'2026-08-02 03:29:00.000000','/api/account/notifications/unread-count',2,0,119,104,'2026-08-02 03:30:05.019041'),(2172,'2026-08-02 03:29:00.000000','/api/account/me',1,0,24,24,'2026-08-02 03:30:05.020626'),(2173,'2026-08-02 03:29:00.000000','/api/public/map/locations',1,0,14,14,'2026-08-02 03:30:05.021541'),(2174,'2026-08-02 03:29:00.000000','/api/workspace/projects/{id}',3,0,185,88,'2026-08-02 03:30:05.022292'),(2175,'2026-08-02 03:30:00.000000','/api/workspace/projects/{id}',2,0,54,37,'2026-08-02 03:31:05.001113'),(2176,'2026-08-02 03:30:00.000000','/api/account/notifications/unread-count',2,0,23,12,'2026-08-02 03:31:05.002538'),(2177,'2026-08-02 03:31:00.000000','/api/workspace/projects/{id}',1,0,20,20,'2026-08-02 03:32:05.001592'),(2178,'2026-08-02 03:32:00.000000','/api/workspace/projects/{id}',4,0,96,29,'2026-08-02 03:33:05.001298'),(2179,'2026-08-02 03:33:00.000000','/api/account/me',2,0,15,8,'2026-08-02 03:34:05.001114'),(2180,'2026-08-02 03:33:00.000000','/api/public/map/activities',2,0,22,13,'2026-08-02 03:34:05.002436'),(2181,'2026-08-02 03:33:00.000000','/api/account/notifications/unread-count',2,0,26,14,'2026-08-02 03:34:05.003327'),(2182,'2026-08-02 03:33:00.000000','/api/public/map/locations',2,0,18,10,'2026-08-02 03:34:05.004168'),(2183,'2026-08-02 03:33:00.000000','/api/workspace/projects/{id}',2,0,51,28,'2026-08-02 03:34:05.004748'),(2184,'2026-08-02 03:34:00.000000','/api/workspace/projects/{id}',3,0,115,52,'2026-08-02 03:35:05.001474'),(2185,'2026-08-02 03:34:00.000000','/api/account/notifications/unread-count',5,0,62,15,'2026-08-02 03:35:05.004415'),(2186,'2026-08-02 03:35:00.000000','/api/account/notifications/unread-count',4,0,47,13,'2026-08-02 03:36:05.001763'),(2187,'2026-08-02 03:35:00.000000','/api/workspace/projects/{id}',1,0,20,20,'2026-08-02 03:36:05.003314'),(2188,'2026-08-02 03:38:00.000000','/api/account/notifications/unread-count',4,0,44,13,'2026-08-02 03:39:05.001532'),(2189,'2026-08-02 03:40:00.000000','/api/workspace/projects/{id}',1,0,23,23,'2026-08-02 03:41:05.001341'),(2190,'2026-08-02 03:41:00.000000','/api/account/me',2,0,17,10,'2026-08-02 03:42:05.001268'),(2191,'2026-08-02 03:41:00.000000','/api/public/map/activities',2,0,16,10,'2026-08-02 03:42:05.002774'),(2192,'2026-08-02 03:41:00.000000','/api/account/notifications/unread-count',2,0,22,12,'2026-08-02 03:42:05.003874'),(2193,'2026-08-02 03:41:00.000000','/api/public/map/locations',2,0,23,12,'2026-08-02 03:42:05.004767'),(2194,'2026-08-02 03:41:00.000000','/api/workspace/projects/{id}',2,0,41,24,'2026-08-02 03:42:05.005635'),(2195,'2026-08-02 03:42:00.000000','/api/account/me',1,0,11,11,'2026-08-02 03:43:05.001580'),(2196,'2026-08-02 03:42:00.000000','/api/account/notifications/unread-count',1,0,13,13,'2026-08-02 03:43:05.003187'),(2197,'2026-08-02 03:42:00.000000','/api/public/map/locations',1,0,12,12,'2026-08-02 03:43:05.004319'),(2198,'2026-08-02 03:42:00.000000','/api/public/map/activities',1,0,10,10,'2026-08-02 03:43:05.005201'),(2199,'2026-08-02 03:42:00.000000','/api/workspace/projects/{id}',1,0,23,23,'2026-08-02 03:43:05.006019'),(2200,'2026-08-02 03:43:00.000000','/api/workspace/projects/{id}',2,0,51,29,'2026-08-02 03:44:05.001537'),(2201,'2026-08-02 03:43:00.000000','/api/account/me',1,0,7,7,'2026-08-02 03:44:05.003506'),(2202,'2026-08-02 03:43:00.000000','/api/public/map/activities',1,0,10,10,'2026-08-02 03:44:05.005422'),(2203,'2026-08-02 03:43:00.000000','/api/account/notifications/unread-count',1,0,12,12,'2026-08-02 03:44:05.007083'),(2204,'2026-08-02 03:43:00.000000','/api/public/map/locations',1,0,10,10,'2026-08-02 03:44:05.007920'),(2205,'2026-08-02 03:58:00.000000','/api/account/notifications/unread-count',1,0,11,11,'2026-08-02 03:59:05.001283'),(2206,'2026-08-02 03:58:00.000000','/api/workspace/projects/{id}',4,0,76,21,'2026-08-02 03:59:05.002928'),(2207,'2026-08-02 03:59:00.000000','/api/account/notifications/unread-count',4,0,52,15,'2026-08-02 04:00:05.001098'),(2208,'2026-08-02 04:02:00.000000','/api/account/notifications/unread-count',2,0,19,10,'2026-08-02 04:03:05.001222'),(2209,'2026-08-02 04:02:00.000000','/api/workspace/projects/{id}',4,0,74,21,'2026-08-02 04:03:05.002667'),(2210,'2026-08-02 04:06:00.000000','/api/account/notifications/unread-count',6,0,57,12,'2026-08-02 04:07:05.000817'),(2211,'2026-08-02 04:07:00.000000','/api/workspace/projects/{id}',2,0,36,20,'2026-08-02 04:08:05.000801'),(2212,'2026-08-02 04:07:00.000000','/api/account/notifications/unread-count',3,0,29,11,'2026-08-02 04:08:05.001763'),(2213,'2026-08-02 04:14:00.000000','/api/account/notifications/unread-count',2,0,22,11,'2026-08-02 04:15:05.001067'),(2214,'2026-08-02 04:14:00.000000','/api/workspace/projects/{id}',1,0,15,15,'2026-08-02 04:15:05.002195'),(2215,'2026-08-02 04:16:00.000000','/api/public/map/locations',1,0,7,7,'2026-08-02 04:17:05.001080'),(2216,'2026-08-02 04:16:00.000000','/api/public/map/activities',1,0,6,6,'2026-08-02 04:17:05.002349'),(2217,'2026-08-02 04:16:00.000000','/api/workspace/projects/{id}',1,0,18,18,'2026-08-02 04:17:05.003106'),(2218,'2026-08-02 04:16:00.000000','/api/account/me',1,0,10,10,'2026-08-02 04:17:05.003757'),(2219,'2026-08-02 04:16:00.000000','/api/account/notifications/unread-count',1,0,14,14,'2026-08-02 04:17:05.004298'),(2220,'2026-08-02 04:18:00.000000','/api/account/me',1,0,9,9,'2026-08-02 04:19:05.000817'),(2221,'2026-08-02 04:18:00.000000','/api/account/notifications/unread-count',2,0,20,10,'2026-08-02 04:19:05.001828'),(2222,'2026-08-02 04:18:00.000000','/api/public/map/locations',1,0,8,8,'2026-08-02 04:19:05.002424'),(2223,'2026-08-02 04:18:00.000000','/api/public/map/activities',1,0,7,7,'2026-08-02 04:19:05.002867'),(2224,'2026-08-02 04:18:00.000000','/api/workspace/projects/{id}',2,0,39,22,'2026-08-02 04:19:05.003286'),(2225,'2026-08-02 04:19:00.000000','/api/workspace/projects/{id}',6,0,89,17,'2026-08-02 04:20:05.000845'),(2226,'2026-08-02 04:19:00.000000','/api/workspace/projects',2,0,40,23,'2026-08-02 04:20:05.001868'),(2227,'2026-08-02 04:19:00.000000','/api/workspace/projects/stats',2,0,35,24,'2026-08-02 04:20:05.002419'),(2228,'2026-08-02 04:19:00.000000','/api/account/notifications/unread-count',1,0,10,10,'2026-08-02 04:20:05.002832'),(2229,'2026-08-02 04:19:00.000000','/api/locations',1,0,37,37,'2026-08-02 04:20:05.003251'),(2230,'2026-08-02 04:19:00.000000','/api/activities',1,0,11,11,'2026-08-02 04:20:05.003659'),(2231,'2026-08-02 04:19:00.000000','/api/workspace/project-invitations',2,0,21,12,'2026-08-02 04:20:05.004072'),(2232,'2026-08-02 04:23:00.000000','/api/account/notifications/unread-count',1,0,7,7,'2026-08-02 04:24:05.000900'),(2233,'2026-08-02 04:24:00.000000','/api/workspace/projects/{id}',7,0,111,19,'2026-08-02 04:25:05.000870'),(2234,'2026-08-02 04:24:00.000000','/api/account/notifications/unread-count',1,0,9,9,'2026-08-02 04:25:05.001834'),(2235,'2026-08-02 04:25:00.000000','/api/account/notifications/unread-count',1,0,8,8,'2026-08-02 04:26:05.000830'),(2236,'2026-08-02 04:25:00.000000','/api/workspace/projects/{id}',2,0,31,16,'2026-08-02 04:26:05.001786'),(2237,'2026-08-02 04:26:00.000000','/api/account/notifications/unread-count',4,0,36,10,'2026-08-02 04:27:05.000950'),(2238,'2026-08-02 04:26:00.000000','/api/workspace/projects/{id}',2,0,36,20,'2026-08-02 04:27:05.002351'),(2239,'2026-08-02 04:27:00.000000','/api/workspace/projects/{id}',8,0,146,22,'2026-08-02 04:28:05.001441'),(2240,'2026-08-02 04:27:00.000000','/api/public/map/activities',1,0,8,8,'2026-08-02 04:28:05.002975'),(2241,'2026-08-02 04:27:00.000000','/api/account/me',1,0,9,9,'2026-08-02 04:28:05.003816'),(2242,'2026-08-02 04:27:00.000000','/api/account/notifications/unread-count',10,0,90,11,'2026-08-02 04:28:05.004292'),(2243,'2026-08-02 04:27:00.000000','/api/public/map/locations',1,0,7,7,'2026-08-02 04:28:05.004712'),(2244,'2026-08-02 04:28:00.000000','/api/account/notifications/unread-count',4,0,36,10,'2026-08-02 04:29:05.001108'),(2245,'2026-08-02 04:35:00.000000','/api/workspace/projects/{id}',2,0,27,14,'2026-08-02 04:36:05.001147'),(2246,'2026-08-02 04:39:00.000000','/api/workspace/projects/{id}',2,0,31,18,'2026-08-02 04:40:05.000858'),(2247,'2026-08-02 04:39:00.000000','/api/public/map/activities',2,0,16,9,'2026-08-02 04:40:05.001790'),(2248,'2026-08-02 04:39:00.000000','/api/account/notifications/unread-count',2,0,19,10,'2026-08-02 04:40:05.002338'),(2249,'2026-08-02 04:39:00.000000','/api/account/me',2,0,17,9,'2026-08-02 04:40:05.002775'),(2250,'2026-08-02 04:39:00.000000','/api/public/map/locations',2,0,20,11,'2026-08-02 04:40:05.003197'),(2251,'2026-08-02 04:40:00.000000','/api/public/map/locations',1,0,4,4,'2026-08-02 04:41:05.000868'),(2252,'2026-08-02 07:07:00.000000','/api/workspace/projects/{id}',3,0,51,18,'2026-08-02 07:08:05.001089'),(2253,'2026-08-02 07:07:00.000000','/api/account/notifications/unread-count',4,0,35,10,'2026-08-02 07:08:05.002440'),(2254,'2026-08-02 07:11:00.000000','/api/workspace/projects/{id}',2,0,27,14,'2026-08-02 07:12:05.001103'),(2255,'2026-08-02 07:26:00.000000','/api/account/notifications/unread-count',1,0,0,0,'2026-08-02 07:27:05.000769'),(2256,'2026-08-02 07:26:00.000000','/api/account/me',1,0,0,0,'2026-08-02 07:27:05.001654'),(2257,'2026-08-02 07:27:00.000000','/api/account/me',4,0,2,2,'2026-08-02 07:28:05.000733'),(2258,'2026-08-02 07:27:00.000000','/api/account/notifications/unread-count',2,0,2,2,'2026-08-02 07:28:05.001824'),(2259,'2026-08-02 07:41:00.000000','/api/account/notifications/unread-count',1,0,10,10,'2026-08-02 07:42:05.000786'),(2260,'2026-08-02 07:41:00.000000','/api/workspace/projects/{id}',1,0,20,20,'2026-08-02 07:42:05.001749'),(2261,'2026-08-02 07:42:00.000000','/api/workspace/projects/{id}',6,0,108,23,'2026-08-02 07:43:05.000793'),(2262,'2026-08-02 07:43:00.000000','/api/workspace/projects/{id}',1,0,16,16,'2026-08-02 07:44:05.001142'),(2263,'2026-08-02 07:43:00.000000','/api/account/notifications/unread-count',3,0,28,11,'2026-08-02 07:44:05.002542'),(2264,'2026-08-02 07:47:00.000000','/api/account/notifications/unread-count',3,0,37,16,'2026-08-02 07:48:05.000787'),(2265,'2026-08-02 07:51:00.000000','/api/account/notifications/unread-count',2,0,17,10,'2026-08-02 07:52:05.000923'),(2266,'2026-08-02 07:52:00.000000','/api/account/notifications/unread-count',2,0,30,15,'2026-08-02 07:53:05.000953'),(2267,'2026-08-02 07:53:00.000000','/api/account/notifications/unread-count',4,0,39,11,'2026-08-02 07:54:05.000739'),(2268,'2026-08-02 07:53:00.000000','/api/workspace/projects/{id}',3,0,50,20,'2026-08-02 07:54:05.001557'),(2269,'2026-08-02 07:54:00.000000','/api/workspace/projects/{id}',1,0,19,19,'2026-08-02 07:55:05.001078'),(2270,'2026-08-02 07:55:00.000000','/api/workspace/projects/{id}',5,0,68,16,'2026-08-02 07:56:05.001329'),(2271,'2026-08-02 07:55:00.000000','/api/results',1,0,12,12,'2026-08-02 07:56:05.002762'),(2272,'2026-08-02 07:55:00.000000','/api/workspace/projects/{id}/submit',1,0,15,15,'2026-08-02 07:56:05.003716'),(2273,'2026-08-02 07:55:00.000000','/api/account/notifications/unread-count',1,0,10,10,'2026-08-02 07:56:05.004407'),(2274,'2026-08-02 07:56:00.000000','/api/workspace/projects/{id}',1,0,12,12,'2026-08-02 07:57:05.001193'),(2275,'2026-08-02 07:56:00.000000','/api/activities',1,0,7,7,'2026-08-02 07:57:05.002220'),(2276,'2026-08-02 07:56:00.000000','/api/workspace/project-invitations',1,0,7,7,'2026-08-02 07:57:05.002943'),(2277,'2026-08-02 07:56:00.000000','/api/account/me',2,0,14,9,'2026-08-02 07:57:05.003546'),(2278,'2026-08-02 07:56:00.000000','/api/account/notifications/unread-count',4,0,30,10,'2026-08-02 07:57:05.004190'),(2279,'2026-08-02 07:56:00.000000','/api/locations',1,0,10,10,'2026-08-02 07:57:05.004806'),(2280,'2026-08-02 07:56:00.000000','/api/workspace/projects',1,0,11,11,'2026-08-02 07:57:05.005464'),(2281,'2026-08-02 07:56:00.000000','/api/workspace/projects/stats',1,0,14,14,'2026-08-02 07:57:05.005994'),(2282,'2026-08-02 07:56:00.000000','/api/account/stats',1,0,29,29,'2026-08-02 07:57:05.006499'),(2283,'2026-08-02 07:57:00.000000','/api/account/notifications/unread-count',1,0,10,10,'2026-08-02 07:58:05.001088'),(2284,'2026-08-02 08:07:00.000000','/api/account/notifications/unread-count',2,0,17,9,'2026-08-02 08:08:05.000735'),(2285,'2026-08-02 08:10:00.000000','/api/account/notifications/unread-count',1,0,9,9,'2026-08-02 08:11:05.001060'),(2286,'2026-08-02 08:13:00.000000','/api/account/notifications/unread-count',2,0,20,12,'2026-08-02 08:14:05.000735'),(2287,'2026-08-02 08:14:00.000000','/api/public/map/locations',1,0,10,10,'2026-08-02 08:15:05.000760'),(2288,'2026-08-02 08:14:00.000000','/api/public/map/activities',1,0,7,7,'2026-08-02 08:15:05.001629'),(2289,'2026-08-02 08:14:00.000000','/api/account/stats',1,0,6,6,'2026-08-02 08:15:05.002125'),(2290,'2026-08-02 08:14:00.000000','/api/auth/logout',1,0,22,22,'2026-08-02 08:15:05.002543'),(2291,'2026-08-02 08:14:00.000000','/api/account/notifications/unread-count',3,0,25,10,'2026-08-02 08:15:05.002913'),(2292,'2026-08-02 08:14:00.000000','/api/account/me',2,0,14,7,'2026-08-02 08:15:05.003248'),(2293,'2026-08-02 08:14:00.000000','/api/auth/login',1,0,94,94,'2026-08-02 08:15:05.003578'),(2294,'2026-08-02 08:15:00.000000','/api/account/me',1,0,7,7,'2026-08-02 08:16:05.000908'),(2295,'2026-08-02 08:15:00.000000','/api/workspace/projects',2,0,21,11,'2026-08-02 08:16:05.002017'),(2296,'2026-08-02 08:15:00.000000','/api/admin/outcomes/reviews',1,0,11,11,'2026-08-02 08:16:05.002617'),(2297,'2026-08-02 08:15:00.000000','/api/workspace/project-invitations',2,0,16,10,'2026-08-02 08:16:05.003107'),(2298,'2026-08-02 08:15:00.000000','/api/admin/projects/reviews/{id}',1,0,12,12,'2026-08-02 08:16:05.003784'),(2299,'2026-08-02 08:15:00.000000','/api/workspace/projects/stats',2,0,16,8,'2026-08-02 08:16:05.004445'),(2300,'2026-08-02 08:15:00.000000','/api/account/notifications/unread-count',3,0,21,7,'2026-08-02 08:16:05.004804'),(2301,'2026-08-02 08:15:00.000000','/api/admin/projects/reviews',1,0,12,12,'2026-08-02 08:16:05.005110'),(2302,'2026-08-02 08:15:00.000000','/api/results',1,0,9,9,'2026-08-02 08:16:05.005400'),(2303,'2026-08-02 08:15:00.000000','/api/locations',1,0,8,8,'2026-08-02 08:16:05.005687'),(2304,'2026-08-02 08:15:00.000000','/api/activities',1,0,7,7,'2026-08-02 08:16:05.005988'),(2305,'2026-08-02 08:15:00.000000','/api/admin/projects/review-stats',1,0,14,14,'2026-08-02 08:16:05.006950'),(2306,'2026-08-02 08:16:00.000000','/api/admin/reviews/records',1,0,16,16,'2026-08-02 08:17:05.000928'),(2307,'2026-08-02 08:16:00.000000','/api/admin/projects/managed',1,0,16,16,'2026-08-02 08:17:05.001815'),(2308,'2026-08-02 08:16:00.000000','/api/admin/projects/published/{id}/config',1,0,23,23,'2026-08-02 08:17:05.002313'),(2309,'2026-08-02 08:16:00.000000','/api/account/me',2,0,14,7,'2026-08-02 08:17:05.002758'),(2310,'2026-08-02 08:16:00.000000','/api/admin/projects/reviews/{id}/decision',1,0,46,46,'2026-08-02 08:17:05.003123'),(2311,'2026-08-02 08:16:00.000000','/api/admin/projects/reviews/{id}',1,0,9,9,'2026-08-02 08:17:05.003459'),(2312,'2026-08-02 08:16:00.000000','/api/public/map/activities',1,0,9,9,'2026-08-02 08:17:05.003897'),(2313,'2026-08-02 08:16:00.000000','/api/admin/outcomes/reviews',1,0,6,6,'2026-08-02 08:17:05.004383'),(2314,'2026-08-02 08:16:00.000000','/api/account/notifications/unread-count',4,0,32,9,'2026-08-02 08:17:05.005029'),(2315,'2026-08-02 08:16:00.000000','/api/admin/projects/published',1,0,14,14,'2026-08-02 08:17:05.005574'),(2316,'2026-08-02 08:16:00.000000','/api/public/map/locations',1,0,12,12,'2026-08-02 08:17:05.006172'),(2317,'2026-08-02 08:16:00.000000','/api/admin/projects/reviews',1,0,12,12,'2026-08-02 08:17:05.006788'),(2318,'2026-08-02 08:17:00.000000','/api/workspace/project-invitations',1,0,8,8,'2026-08-02 08:18:05.000998'),(2319,'2026-08-02 08:17:00.000000','/api/locations/{id}',1,0,12,12,'2026-08-02 08:18:05.002046'),(2320,'2026-08-02 08:17:00.000000','/api/results',3,0,37,14,'2026-08-02 08:18:05.002952'),(2321,'2026-08-02 08:17:00.000000','/api/workspace/projects',1,0,6,6,'2026-08-02 08:18:05.003695'),(2322,'2026-08-02 08:17:00.000000','/api/locations/{id}/activities',4,0,35,10,'2026-08-02 08:18:05.004374'),(2323,'2026-08-02 08:17:00.000000','/api/locations/{id}/membership',1,0,14,14,'2026-08-02 08:18:05.005107'),(2324,'2026-08-02 08:17:00.000000','/api/workspace/projects/stats',1,0,9,9,'2026-08-02 08:18:05.005787'),(2325,'2026-08-02 08:17:00.000000','/api/account/me',1,0,6,6,'2026-08-02 08:18:05.006383'),(2326,'2026-08-02 08:17:00.000000','/api/account/stats',1,0,9,9,'2026-08-02 08:18:05.006879'),(2327,'2026-08-02 08:17:00.000000','/api/locations',3,0,28,11,'2026-08-02 08:18:05.007471'),(2328,'2026-08-02 08:19:00.000000','/api/public/map/activities',1,0,8,8,'2026-08-02 08:20:05.000327'),(2329,'2026-08-02 08:19:00.000000','/api/account/notifications/unread-count',5,0,38,9,'2026-08-02 08:20:05.000985'),(2330,'2026-08-02 08:19:00.000000','/api/public/map/locations',1,0,9,9,'2026-08-02 08:20:05.001412'),(2331,'2026-08-02 08:19:00.000000','/api/auth/logout',1,0,7,7,'2026-08-02 08:20:05.001807'),(2332,'2026-08-02 08:19:00.000000','/api/locations',1,0,9,9,'2026-08-02 08:20:05.002151'),(2333,'2026-08-02 08:19:00.000000','/api/account/me',1,0,9,9,'2026-08-02 08:20:05.002544'),(2334,'2026-08-02 08:19:00.000000','/api/auth/login',1,0,78,78,'2026-08-02 08:20:05.002943'),(2335,'2026-08-02 08:19:00.000000','/api/locations/{id}/activities',1,0,6,6,'2026-08-02 08:20:05.003330'),(2336,'2026-08-02 08:20:00.000000','/api/superadmin/monitoring',1,0,12,12,'2026-08-02 08:21:05.001147'),(2337,'2026-08-02 08:20:00.000000','/api/admin/outcomes/reviews',1,0,7,7,'2026-08-02 08:21:05.002492'),(2338,'2026-08-02 08:20:00.000000','/api/superadmin/stats',1,0,16,16,'2026-08-02 08:21:05.003511'),(2339,'2026-08-02 08:20:00.000000','/api/account/notifications/unread-count',2,0,17,9,'2026-08-02 08:21:05.004328'),(2340,'2026-08-02 08:20:00.000000','/api/admin/projects/review-stats',1,0,6,6,'2026-08-02 08:21:05.005065'),(2341,'2026-08-02 08:20:00.000000','/api/admin/projects/reviews',1,0,13,13,'2026-08-02 08:21:05.005745'),(2342,'2026-08-02 08:20:00.000000','/api/superadmin/alerts',1,0,10,10,'2026-08-02 08:21:05.006328'),(2343,'2026-08-02 08:20:00.000000','/api/workspace/projects/stats',1,0,9,9,'2026-08-02 08:21:05.006654'),(2344,'2026-08-02 08:20:00.000000','/api/superadmin/admins',1,0,11,11,'2026-08-02 08:21:05.006958'),(2345,'2026-08-02 08:20:00.000000','/api/superadmin/audit-logs',3,0,31,13,'2026-08-02 08:21:05.007247'),(2346,'2026-08-02 08:20:00.000000','/api/superadmin/governance',1,0,17,17,'2026-08-02 08:21:05.007943'),(2347,'2026-08-02 08:20:00.000000','/api/admin/reviews/records',1,0,10,10,'2026-08-02 08:21:05.008605'),(2348,'2026-08-02 08:20:00.000000','/api/superadmin/overview',3,0,39,17,'2026-08-02 08:21:05.009216'),(2349,'2026-08-02 08:20:00.000000','/api/account/me',2,0,12,6,'2026-08-02 08:21:05.009840'),(2350,'2026-08-02 08:20:00.000000','/api/superadmin/users',1,0,18,18,'2026-08-02 08:21:05.010390'),(2351,'2026-08-02 08:20:00.000000','/api/workspace/project-invitations',1,0,10,10,'2026-08-02 08:21:05.010816'),(2352,'2026-08-02 08:20:00.000000','/api/results',1,0,13,13,'2026-08-02 08:21:05.011232'),(2353,'2026-08-02 08:20:00.000000','/api/workspace/projects',1,0,10,10,'2026-08-02 08:21:05.011715'),(2354,'2026-08-02 08:20:00.000000','/api/superadmin/overview/trends',3,0,49,25,'2026-08-02 08:21:05.012246'),(2355,'2026-08-03 06:56:00.000000','/api/account/notifications/unread-count',1,0,15,15,'2026-08-03 06:57:05.004994'),(2356,'2026-08-03 06:56:00.000000','/api/account/me',1,0,15,15,'2026-08-03 06:57:05.027222'),(2357,'2026-08-03 06:57:00.000000','/api/account/stats',1,0,32,32,'2026-08-03 06:58:05.001200'),(2358,'2026-08-03 06:57:00.000000','/api/account/me',2,0,28,19,'2026-08-03 06:58:05.002604'),(2359,'2026-08-03 06:57:00.000000','/api/public/map/activities',1,0,24,24,'2026-08-03 06:58:05.003457'),(2360,'2026-08-03 06:57:00.000000','/api/public/map/locations',2,0,112,94,'2026-08-03 06:58:05.004219'),(2361,'2026-08-03 06:57:00.000000','/api/workspace/projects',1,0,20,20,'2026-08-03 06:58:05.004965'),(2362,'2026-08-03 06:57:00.000000','/api/workspace/projects/stats',1,0,18,18,'2026-08-03 06:58:05.005664'),(2363,'2026-08-03 06:57:00.000000','/api/workspace/project-invitations',1,0,22,22,'2026-08-03 06:58:05.006322'),(2364,'2026-08-03 06:57:00.000000','/api/account/notifications/unread-count',1,0,26,26,'2026-08-03 06:58:05.006960'),(2365,'2026-08-03 06:57:00.000000','/api/auth/login',1,0,145,145,'2026-08-03 06:58:05.007580'),(2366,'2026-08-03 06:58:00.000000','/api/results',1,0,18,18,'2026-08-03 06:59:05.001221'),(2367,'2026-08-03 06:58:00.000000','/api/workspace/project-invitations',1,0,11,11,'2026-08-03 06:59:05.002507'),(2368,'2026-08-03 06:58:00.000000','/api/locations/{id}/activities',2,0,28,17,'2026-08-03 06:59:05.005881'),(2369,'2026-08-03 06:58:00.000000','/api/locations/{id}',1,0,15,15,'2026-08-03 06:59:05.007186'),(2370,'2026-08-03 06:58:00.000000','/api/account/notifications/unread-count',5,0,52,14,'2026-08-03 06:59:05.008226'),(2371,'2026-08-03 06:58:00.000000','/api/workspace/projects',1,0,11,11,'2026-08-03 06:59:05.009165'),(2372,'2026-08-03 06:58:00.000000','/api/locations',1,0,16,16,'2026-08-03 06:59:05.010228'),(2373,'2026-08-03 06:58:00.000000','/api/workspace/projects/stats',1,0,11,11,'2026-08-03 06:59:05.011272'),(2374,'2026-08-03 06:58:00.000000','/api/locations/{id}/membership',1,0,23,23,'2026-08-03 06:59:05.012061'),(2375,'2026-08-03 06:59:00.000000','/api/account/notifications/unread-count',6,0,100,34,'2026-08-03 07:00:05.001065'),(2376,'2026-08-03 07:12:00.000000','/api/account/notifications/unread-count',1,0,10,10,'2026-08-03 07:13:05.000948'),(2377,'2026-08-03 07:14:00.000000','/api/locations/{id}/activities',1,0,18,18,'2026-08-03 07:15:05.001019'),(2378,'2026-08-03 07:14:00.000000','/api/locations/{id}',1,0,11,11,'2026-08-03 07:15:05.002592'),(2379,'2026-08-03 07:14:00.000000','/api/auth/login',1,0,37,37,'2026-08-03 07:15:05.003127'),(2380,'2026-08-03 07:14:00.000000','/api/account/me',2,0,9,9,'2026-08-03 07:15:05.004090'),(2381,'2026-08-03 07:14:00.000000','/api/account/notifications/unread-count',3,0,26,14,'2026-08-03 07:15:05.005153'),(2382,'2026-08-03 07:14:00.000000','/api/public/map/locations',1,0,11,11,'2026-08-03 07:15:05.006220'),(2383,'2026-08-03 07:14:00.000000','/api/locations/{id}/membership',1,0,21,21,'2026-08-03 07:15:05.007671'),(2384,'2026-08-03 07:14:00.000000','/api/public/map/activities',1,0,23,23,'2026-08-03 07:15:05.008826'),(2385,'2026-08-03 07:15:00.000000','/api/auth/login',2,0,29,16,'2026-08-03 07:16:05.001995'),(2386,'2026-08-03 07:16:00.000000','/api/account/notifications/unread-count',5,0,61,21,'2026-08-03 07:17:05.001173'),(2387,'2026-08-03 07:16:00.000000','/api/auth/email/verify',1,0,166,166,'2026-08-03 07:17:05.002882'),(2388,'2026-08-03 07:16:00.000000','/api/superadmin/overview/trends',1,0,38,38,'2026-08-03 07:17:05.003559'),(2389,'2026-08-03 07:16:00.000000','/api/superadmin/overview',1,0,18,18,'2026-08-03 07:17:05.004022'),(2390,'2026-08-03 07:16:00.000000','/api/auth/register',1,0,2753,2753,'2026-08-03 07:17:05.004491'),(2391,'2026-08-03 07:16:00.000000','/api/auth/login',4,0,170,81,'2026-08-03 07:17:05.005001'),(2392,'2026-08-03 07:16:00.000000','/api/account/me',1,0,7,7,'2026-08-03 07:17:05.005524'),(2393,'2026-08-03 07:17:00.000000','/api/superadmin/governance',1,0,26,26,'2026-08-03 07:18:05.001075'),(2394,'2026-08-03 07:17:00.000000','/api/superadmin/admins',1,0,15,15,'2026-08-03 07:18:05.002353'),(2395,'2026-08-03 07:17:00.000000','/api/auth/login',2,0,9,5,'2026-08-03 07:18:05.002957'),(2396,'2026-08-03 07:17:00.000000','/api/superadmin/audit-logs',1,0,22,22,'2026-08-03 07:18:05.003492'),(2397,'2026-08-03 07:17:00.000000','/api/superadmin/alerts',1,0,15,15,'2026-08-03 07:18:05.003929'),(2398,'2026-08-03 07:17:00.000000','/api/superadmin/users',1,0,25,25,'2026-08-03 07:18:05.004675'),(2399,'2026-08-03 07:17:00.000000','/api/account/notifications/unread-count',4,0,39,11,'2026-08-03 07:18:05.005348'),(2400,'2026-08-03 07:17:00.000000','/api/superadmin/stats',1,0,20,20,'2026-08-03 07:18:05.005768'),(2401,'2026-08-03 07:18:00.000000','/api/auth/login',5,0,18,4,'2026-08-03 07:19:05.001534'),(2402,'2026-08-03 07:18:00.000000','/api/account/notifications/unread-count',4,0,38,11,'2026-08-03 07:19:05.003037'),(2403,'2026-08-03 07:21:00.000000','/api/auth/login',1,0,76,76,'2026-08-03 07:22:05.001262'),(2404,'2026-08-03 07:21:00.000000','/api/account/me',1,0,6,6,'2026-08-03 07:22:05.002805'),(2405,'2026-08-03 07:21:00.000000','/api/workspace/projects',1,0,8,8,'2026-08-03 07:22:05.003835'),(2406,'2026-08-03 07:21:00.000000','/api/account/notifications/unread-count',2,0,17,10,'2026-08-03 07:22:05.004733'),(2407,'2026-08-03 07:21:00.000000','/api/locations/{id}/membership',1,0,12,12,'2026-08-03 07:22:05.005479'),(2408,'2026-08-03 07:21:00.000000','/api/public/map/activities',1,0,9,9,'2026-08-03 07:22:05.005934'),(2409,'2026-08-03 07:21:00.000000','/api/locations/{id}',1,0,8,8,'2026-08-03 07:22:05.006371'),(2410,'2026-08-03 07:21:00.000000','/api/public/map/locations',1,0,8,8,'2026-08-03 07:22:05.006813'),(2411,'2026-08-03 07:21:00.000000','/api/results',1,0,15,15,'2026-08-03 07:22:05.007310'),(2412,'2026-08-03 07:21:00.000000','/api/locations',1,0,9,9,'2026-08-03 07:22:05.007733'),(2413,'2026-08-03 07:21:00.000000','/api/workspace/projects/stats',1,0,7,7,'2026-08-03 07:22:05.008130'),(2414,'2026-08-03 07:21:00.000000','/api/locations/{id}/activities',2,0,16,9,'2026-08-03 07:22:05.008498'),(2415,'2026-08-03 07:21:00.000000','/api/workspace/project-invitations',1,0,9,9,'2026-08-03 07:22:05.008891'),(2416,'2026-08-03 07:22:00.000000','/api/superadmin/users',3,0,35,16,'2026-08-03 07:23:05.000921'),(2417,'2026-08-03 07:22:00.000000','/api/account/me',1,0,6,6,'2026-08-03 07:23:05.002301'),(2418,'2026-08-03 07:22:00.000000','/api/account/notifications/unread-count',1,0,8,8,'2026-08-03 07:23:05.003418'),(2419,'2026-08-03 07:23:00.000000','/api/account/notifications/unread-count',4,0,43,15,'2026-08-03 07:24:05.000960'),(2420,'2026-08-03 07:23:00.000000','/api/account/stats',1,0,5,5,'2026-08-03 07:24:05.002002'),(2421,'2026-08-03 07:23:00.000000','/api/account/me',2,0,15,8,'2026-08-03 07:24:05.002699'),(2422,'2026-08-03 07:23:00.000000','/api/public/map/locations',1,0,8,8,'2026-08-03 07:24:05.003207'),(2423,'2026-08-03 07:23:00.000000','/api/public/map/activities',1,0,8,8,'2026-08-03 07:24:05.003879'),(2424,'2026-08-03 07:24:00.000000','/api/public/map/locations',1,0,8,8,'2026-08-03 07:25:05.001122'),(2425,'2026-08-03 07:24:00.000000','/api/account/notifications/unread-count',3,0,27,11,'2026-08-03 07:25:05.002776'),(2426,'2026-08-03 07:24:00.000000','/api/account/profile/college',1,0,20,20,'2026-08-03 07:25:05.004061'),(2427,'2026-08-03 07:24:00.000000','/api/account/stats',1,0,4,4,'2026-08-03 07:25:05.004856'),(2428,'2026-08-03 07:24:00.000000','/api/public/map/activities',1,0,11,11,'2026-08-03 07:25:05.005626'),(2429,'2026-08-03 07:24:00.000000','/api/account/profile/name',1,0,11,11,'2026-08-03 07:25:05.006375'),(2430,'2026-08-03 07:24:00.000000','/api/account/me',3,0,19,8,'2026-08-03 07:25:05.006966'),(2431,'2026-08-03 07:24:00.000000','/api/account/profile/studentId',1,0,20,20,'2026-08-03 07:25:05.007775'),(2432,'2026-08-03 07:24:00.000000','/api/account/profile/grade',1,0,9,9,'2026-08-03 07:25:05.008534'),(2433,'2026-08-03 07:24:00.000000','/api/superadmin/users',1,0,10,10,'2026-08-03 07:25:05.009262'),(2434,'2026-08-03 07:25:00.000000','/api/workspace/projects/stats',1,0,7,7,'2026-08-03 07:26:05.001089'),(2435,'2026-08-03 07:25:00.000000','/api/workspace/project-invitations',1,0,8,8,'2026-08-03 07:26:05.002611'),(2436,'2026-08-03 07:25:00.000000','/api/account/profile/phone',1,0,11,11,'2026-08-03 07:26:05.003765'),(2437,'2026-08-03 07:25:00.000000','/api/workspace/projects',1,0,11,11,'2026-08-03 07:26:05.004715'),(2438,'2026-08-03 07:27:00.000000','/api/superadmin/users',1,0,8,8,'2026-08-03 07:28:05.000989'),(2439,'2026-08-03 07:27:00.000000','/api/account/notifications/unread-count',5,0,43,11,'2026-08-03 07:28:05.001938'),(2440,'2026-08-03 07:27:00.000000','/api/account/me',1,0,6,6,'2026-08-03 07:28:05.002338'),(2441,'2026-08-03 07:28:00.000000','/api/workspace/projects',1,0,661,661,'2026-08-03 07:29:05.001099'),(2442,'2026-08-03 07:28:00.000000','/api/workspace/projects/{id}',3,0,47,19,'2026-08-03 07:29:05.001964'),(2443,'2026-08-03 07:29:00.000000','/api/account/notifications/unread-count',2,0,21,11,'2026-08-03 07:30:05.001080'),(2444,'2026-08-03 07:29:00.000000','/api/workspace/projects/{id}',1,0,24,24,'2026-08-03 07:30:05.002245'),(2445,'2026-08-03 07:30:00.000000','/api/workspace/projects/{id}/submit',1,0,18,18,'2026-08-03 07:31:05.001273'),(2446,'2026-08-03 07:30:00.000000','/api/account/notifications/unread-count',2,0,15,8,'2026-08-03 07:31:05.002694'),(2447,'2026-08-03 07:30:00.000000','/api/workspace/projects/{id}',3,0,56,23,'2026-08-03 07:31:05.003256'),(2448,'2026-08-03 07:31:00.000000','/api/workspace/project-invitations',2,0,14,7,'2026-08-03 07:32:05.000828'),(2449,'2026-08-03 07:31:00.000000','/api/account/notifications/unread-count',2,0,16,9,'2026-08-03 07:32:05.001732'),(2450,'2026-08-03 07:31:00.000000','/api/workspace/projects/stats',2,0,26,16,'2026-08-03 07:32:05.002205'),(2451,'2026-08-03 07:31:00.000000','/api/superadmin/governance',1,0,10,10,'2026-08-03 07:32:05.002526'),(2452,'2026-08-03 07:31:00.000000','/api/account/notifications',1,0,13,13,'2026-08-03 07:32:05.002849'),(2453,'2026-08-03 07:31:00.000000','/api/superadmin/admins',1,0,9,9,'2026-08-03 07:32:05.003171'),(2454,'2026-08-03 07:31:00.000000','/api/account/stats',1,0,7,7,'2026-08-03 07:32:05.003523'),(2455,'2026-08-03 07:31:00.000000','/api/account/me',1,0,5,5,'2026-08-03 07:32:05.003853'),(2456,'2026-08-03 07:31:00.000000','/api/locations',2,0,18,10,'2026-08-03 07:32:05.004168'),(2457,'2026-08-03 07:31:00.000000','/api/locations/{id}/activities',1,0,7,7,'2026-08-03 07:32:05.004475'),(2458,'2026-08-03 07:31:00.000000','/api/superadmin/governance/flags/{id}/dispose',1,0,15,15,'2026-08-03 07:32:05.004762'),(2459,'2026-08-03 07:31:00.000000','/api/workspace/projects',2,0,24,15,'2026-08-03 07:32:05.005044'),(2460,'2026-08-03 07:31:00.000000','/api/results',2,0,22,12,'2026-08-03 07:32:05.005335'),(2461,'2026-08-03 07:33:00.000000','/api/workspace/projects/stats',2,0,24,14,'2026-08-03 07:34:05.000880'),(2462,'2026-08-03 07:33:00.000000','/api/workspace/projects/{id}',1,0,12,12,'2026-08-03 07:34:05.001899'),(2463,'2026-08-03 07:33:00.000000','/api/results',1,0,7,7,'2026-08-03 07:34:05.002576'),(2464,'2026-08-03 07:33:00.000000','/api/locations',1,0,7,7,'2026-08-03 07:34:05.003092'),(2465,'2026-08-03 07:33:00.000000','/api/workspace/project-invitations',2,0,14,8,'2026-08-03 07:34:05.003553'),(2466,'2026-08-03 07:33:00.000000','/api/locations/{id}/activities',1,0,10,10,'2026-08-03 07:34:05.003968'),(2467,'2026-08-03 07:33:00.000000','/api/account/notifications',1,0,7,7,'2026-08-03 07:34:05.004486'),(2468,'2026-08-03 07:33:00.000000','/api/workspace/projects',2,0,23,12,'2026-08-03 07:34:05.004984'),(2469,'2026-08-03 07:34:00.000000','/api/superadmin/monitoring',1,0,15,15,'2026-08-03 07:35:05.000794'),(2470,'2026-08-03 07:34:00.000000','/api/account/notifications/unread-count',3,0,21,8,'2026-08-03 07:35:05.001778'),(2471,'2026-08-03 07:34:00.000000','/api/superadmin/overview/trends',1,0,23,23,'2026-08-03 07:35:05.002316'),(2472,'2026-08-03 07:34:00.000000','/api/superadmin/overview',1,0,15,15,'2026-08-03 07:35:05.002780'),(2473,'2026-08-03 07:34:00.000000','/api/superadmin/users',2,0,18,10,'2026-08-03 07:35:05.003141'),(2474,'2026-08-03 07:34:00.000000','/api/superadmin/alerts',1,0,9,9,'2026-08-03 07:35:05.003530'),(2475,'2026-08-03 07:34:00.000000','/api/superadmin/admins',1,0,7,7,'2026-08-03 07:35:05.004083'),(2476,'2026-08-03 07:34:00.000000','/api/superadmin/audit-logs',1,0,11,11,'2026-08-03 07:35:05.004546'),(2477,'2026-08-03 07:35:00.000000','/api/admin/outcomes/reviews',3,0,29,15,'2026-08-03 07:36:05.001064'),(2478,'2026-08-03 07:35:00.000000','/api/admin/projects/review-stats',2,0,19,10,'2026-08-03 07:36:05.002148'),(2479,'2026-08-03 07:35:00.000000','/api/account/notifications/unread-count',6,0,43,10,'2026-08-03 07:36:05.002663'),(2480,'2026-08-03 07:35:00.000000','/api/account/me',1,0,7,7,'2026-08-03 07:36:05.003147'),(2481,'2026-08-03 07:35:00.000000','/api/admin/projects/reviews',5,0,69,18,'2026-08-03 07:36:05.003473'),(2482,'2026-08-03 07:36:00.000000','/api/account/notifications/unread-count',2,0,14,8,'2026-08-03 07:37:05.001040'),(2483,'2026-08-03 07:36:00.000000','/api/admin/projects/reviews',1,0,0,0,'2026-08-03 07:37:05.002174'),(2484,'2026-08-03 07:37:00.000000','/api/account/me',2,0,12,7,'2026-08-03 07:38:05.000877'),(2485,'2026-08-03 07:37:00.000000','/api/public/map/activities',1,0,10,10,'2026-08-03 07:38:05.001910'),(2486,'2026-08-03 07:37:00.000000','/api/account/notifications/unread-count',7,0,61,10,'2026-08-03 07:38:05.002529'),(2487,'2026-08-03 07:37:00.000000','/api/public/map/locations',1,0,8,8,'2026-08-03 07:38:05.003025'),(2488,'2026-08-03 07:37:00.000000','/api/admin/projects/reviews',1,0,9,9,'2026-08-03 07:38:05.003672'),(2489,'2026-08-03 07:37:00.000000','/api/workspace/projects/{id}',1,0,11,11,'2026-08-03 07:38:05.004606'),(2490,'2026-08-03 07:38:00.000000','/api/auth/login',1,0,76,76,'2026-08-03 07:39:05.000891'),(2491,'2026-08-03 07:38:00.000000','/api/admin/projects/reviews',1,0,8,8,'2026-08-03 07:39:05.001964'),(2492,'2026-08-03 07:38:00.000000','/api/admin/projects/reviews/{id}',1,0,14,14,'2026-08-03 07:39:05.002687'),(2493,'2026-08-03 07:39:00.000000','/api/account/me',2,0,6,6,'2026-08-03 07:40:05.000800'),(2494,'2026-08-03 07:39:00.000000','/api/admin/projects/reviews',1,0,14,14,'2026-08-03 07:40:05.001727'),(2495,'2026-08-03 07:39:00.000000','/api/account/notifications/unread-count',2,0,5,5,'2026-08-03 07:40:05.002390'),(2496,'2026-08-03 07:39:00.000000','/api/auth/login',1,0,77,77,'2026-08-03 07:40:05.002910'),(2497,'2026-08-03 07:43:00.000000','/api/account/notifications/unread-count',3,0,19,7,'2026-08-03 07:44:05.000842'),(2498,'2026-08-03 07:45:00.000000','/api/account/me',2,0,4,4,'2026-08-03 07:46:05.001176'),(2499,'2026-08-03 07:45:00.000000','/api/auth/login',1,0,73,73,'2026-08-03 07:46:05.002587'),(2500,'2026-08-03 07:45:00.000000','/api/account/notifications/unread-count',17,0,127,10,'2026-08-03 07:46:05.003626'),(2501,'2026-08-03 07:45:00.000000','/api/admin/projects/reviews',1,0,13,13,'2026-08-03 07:46:05.004576'),(2502,'2026-08-03 07:46:00.000000','/api/account/me',1,0,8,8,'2026-08-03 07:47:05.001897'),(2503,'2026-08-03 07:46:00.000000','/api/admin/projects/reviews',1,0,14,14,'2026-08-03 07:47:05.004032'),(2504,'2026-08-03 07:46:00.000000','/api/account/notifications/unread-count',4,0,35,10,'2026-08-03 07:47:05.005479'),(2505,'2026-08-03 07:47:00.000000','/api/account/me',2,0,6,6,'2026-08-03 07:48:05.001046'),(2506,'2026-08-03 07:47:00.000000','/api/admin/projects/reviews',1,0,9,9,'2026-08-03 07:48:05.002004'),(2507,'2026-08-03 07:47:00.000000','/api/account/notifications/unread-count',2,0,9,9,'2026-08-03 07:48:05.002421'),(2508,'2026-08-03 07:47:00.000000','/api/auth/login',1,0,76,76,'2026-08-03 07:48:05.002754'),(2509,'2026-08-03 07:48:00.000000','/api/admin/projects/reviews',2,0,25,13,'2026-08-03 07:49:05.000897'),(2510,'2026-08-03 07:48:00.000000','/api/account/me',2,0,14,8,'2026-08-03 07:49:05.002286'),(2511,'2026-08-03 07:48:00.000000','/api/account/notifications/unread-count',4,0,31,8,'2026-08-03 07:49:05.003257'),(2512,'2026-08-03 07:49:00.000000','/api/public/map/activities',1,0,11,11,'2026-08-03 07:50:05.000880'),(2513,'2026-08-03 07:49:00.000000','/api/account/notifications/unread-count',3,0,23,9,'2026-08-03 07:50:05.001747'),(2514,'2026-08-03 07:49:00.000000','/api/public/map/locations',1,0,7,7,'2026-08-03 07:50:05.002260'),(2515,'2026-08-03 07:49:00.000000','/api/admin/projects/reviews',2,0,24,15,'2026-08-03 07:50:05.002682'),(2516,'2026-08-03 07:49:00.000000','/api/workspace/projects/{id}',1,0,11,11,'2026-08-03 07:50:05.003110'),(2517,'2026-08-03 07:49:00.000000','/api/admin/projects/reviews/{id}',1,0,8,8,'2026-08-03 07:50:05.003524'),(2518,'2026-08-03 07:49:00.000000','/api/account/me',3,0,18,7,'2026-08-03 07:50:05.003878'),(2519,'2026-08-03 07:50:00.000000','/api/account/notifications/unread-count',2,0,5,5,'2026-08-03 07:51:05.000770'),(2520,'2026-08-03 07:50:00.000000','/api/admin/projects/reviews/{id}',1,0,10,10,'2026-08-03 07:51:05.001609'),(2521,'2026-08-03 07:50:00.000000','/api/account/me',2,0,5,5,'2026-08-03 07:51:05.002146'),(2522,'2026-08-03 07:50:00.000000','/api/auth/login',1,0,73,73,'2026-08-03 07:51:05.002599'),(2523,'2026-08-03 07:50:00.000000','/api/admin/projects/reviews',1,0,10,10,'2026-08-03 07:51:05.003092'),(2524,'2026-08-03 07:56:00.000000','/api/admin/projects/published',1,0,15,15,'2026-08-03 07:57:05.000777'),(2525,'2026-08-03 07:56:00.000000','/api/admin/projects/reviews',1,0,12,12,'2026-08-03 07:57:05.001771'),(2526,'2026-08-03 07:56:00.000000','/api/admin/projects/reviews/{id}/decision',1,0,24,24,'2026-08-03 07:57:05.002360'),(2527,'2026-08-03 07:56:00.000000','/api/admin/projects/reviews/{id}',2,0,22,14,'2026-08-03 07:57:05.002790'),(2528,'2026-08-03 07:56:00.000000','/api/account/notifications/unread-count',3,0,23,8,'2026-08-03 07:57:05.003177'),(2529,'2026-08-03 07:57:00.000000','/api/account/notifications/unread-count',2,0,14,8,'2026-08-03 07:58:05.000718'),(2530,'2026-08-03 07:59:00.000000','/api/locations/{id}/activities',2,0,15,8,'2026-08-03 08:00:05.000776'),(2531,'2026-08-03 07:59:00.000000','/api/public/map/activities',1,0,9,9,'2026-08-03 08:00:05.001656'),(2532,'2026-08-03 07:59:00.000000','/api/account/notifications/unread-count',2,0,15,10,'2026-08-03 08:00:05.002196'),(2533,'2026-08-03 07:59:00.000000','/api/account/me',1,0,7,7,'2026-08-03 08:00:05.002739'),(2534,'2026-08-03 07:59:00.000000','/api/public/map/locations',1,0,11,11,'2026-08-03 08:00:05.003288'),(2535,'2026-08-03 07:59:00.000000','/api/locations',1,0,7,7,'2026-08-03 08:00:05.004385'),(2536,'2026-08-03 08:03:00.000000','/api/locations',1,0,10,10,'2026-08-03 08:04:05.000933'),(2537,'2026-08-03 08:03:00.000000','/api/locations/{id}/activities',4,0,41,16,'2026-08-03 08:04:05.002013'),(2538,'2026-08-03 08:03:00.000000','/api/locations/{id}/membership',2,0,25,16,'2026-08-03 08:04:05.002521'),(2539,'2026-08-03 08:03:00.000000','/api/locations/{id}',2,0,24,16,'2026-08-03 08:04:05.003078'),(2540,'2026-08-03 08:04:00.000000','/api/public/map/locations',1,0,8,8,'2026-08-03 08:05:05.000797'),(2541,'2026-08-03 08:04:00.000000','/api/public/map/activities',1,0,10,10,'2026-08-03 08:05:05.001701'),(2542,'2026-08-03 08:04:00.000000','/api/account/me',1,0,6,6,'2026-08-03 08:05:05.002286'),(2543,'2026-08-03 08:04:00.000000','/api/workspace/projects/{id}',1,0,14,14,'2026-08-03 08:05:05.002790'),(2544,'2026-08-03 08:04:00.000000','/api/workspace/projects/{id}/membership-applications',1,0,8,8,'2026-08-03 08:05:05.003336'),(2545,'2026-08-03 08:04:00.000000','/api/account/notifications/unread-count',6,0,45,8,'2026-08-03 08:05:05.003789'),(2546,'2026-08-03 08:24:00.000000','/api/account/notifications',1,0,8,8,'2026-08-03 08:25:05.000825'),(2547,'2026-08-03 08:26:00.000000','/api/account/notifications/unread-count',7,0,57,13,'2026-08-03 08:27:05.001057'),(2548,'2026-08-03 08:27:00.000000','/api/account/notifications/unread-count',1,0,7,7,'2026-08-03 08:28:05.000724'),(2549,'2026-08-05 00:09:00.000000','/api/public/map/locations',1,0,63,63,'2026-08-05 00:10:05.006777'),(2550,'2026-08-05 00:09:00.000000','/api/account/me',2,0,161,145,'2026-08-05 00:10:05.031741'),(2551,'2026-08-05 00:09:00.000000','/api/admin/projects/review-stats',1,0,34,34,'2026-08-05 00:10:05.034660'),(2552,'2026-08-05 00:09:00.000000','/api/account/notifications/unread-count',2,0,163,142,'2026-08-05 00:10:05.036899'),(2553,'2026-08-05 00:09:00.000000','/api/admin/outcomes/reviews',1,0,20,20,'2026-08-05 00:10:05.038545'),(2554,'2026-08-05 00:09:00.000000','/api/public/map/activities',1,0,41,41,'2026-08-05 00:10:05.039968'),(2555,'2026-08-05 00:09:00.000000','/api/admin/projects/reviews',1,0,48,48,'2026-08-05 00:10:05.041333'),(2556,'2026-08-05 00:15:00.000000','/api/admin/projects/reviews',1,0,24,24,'2026-08-05 00:16:05.002971'),(2557,'2026-08-05 00:15:00.000000','/api/account/me',1,0,16,16,'2026-08-05 00:16:05.007341'),(2558,'2026-08-05 00:15:00.000000','/api/admin/projects/review-stats',1,0,18,18,'2026-08-05 00:16:05.010794'),(2559,'2026-08-05 00:15:00.000000','/api/account/notifications/unread-count',1,0,18,18,'2026-08-05 00:16:05.014981'),(2560,'2026-08-05 00:15:00.000000','/api/admin/outcomes/reviews',1,0,13,13,'2026-08-05 00:16:05.018050'),(2561,'2026-08-05 00:18:00.000000','/api/account/me',1,0,20,20,'2026-08-05 00:19:05.002314'),(2562,'2026-08-05 00:18:00.000000','/api/admin/projects/reviews',1,0,28,28,'2026-08-05 00:19:05.005500'),(2563,'2026-08-05 00:18:00.000000','/api/account/notifications/unread-count',1,0,25,25,'2026-08-05 00:19:05.007850'),(2564,'2026-08-05 00:18:00.000000','/api/admin/projects/review-stats',1,0,33,33,'2026-08-05 00:19:05.009455'),(2565,'2026-08-05 00:18:00.000000','/api/admin/outcomes/reviews',1,0,20,20,'2026-08-05 00:19:05.010698'),(2566,'2026-08-05 00:20:00.000000','/api/admin/outcomes/reviews',1,0,35,35,'2026-08-05 00:21:05.009414'),(2567,'2026-08-05 00:20:00.000000','/api/account/me',2,0,260,237,'2026-08-05 00:21:05.037099'),(2568,'2026-08-05 00:20:00.000000','/api/admin/projects/reviews',2,0,164,121,'2026-08-05 00:21:05.041072'),(2569,'2026-08-05 00:20:00.000000','/api/account/notifications/unread-count',4,0,315,234,'2026-08-05 00:21:05.043897'),(2570,'2026-08-05 00:20:00.000000','/api/admin/projects/reviews/{id}',2,0,82,52,'2026-08-05 00:21:05.045789'),(2571,'2026-08-05 00:22:00.000000','/api/account/notifications/unread-count',1,0,21,21,'2026-08-05 00:23:05.003117'),(2572,'2026-08-05 04:03:00.000000','/api/public/map/locations',1,0,50,50,'2026-08-05 04:04:05.009340'),(2573,'2026-08-05 04:03:00.000000','/api/account/notifications/unread-count',1,0,174,174,'2026-08-05 04:04:05.032675'),(2574,'2026-08-05 04:03:00.000000','/api/account/me',1,0,174,174,'2026-08-05 04:04:05.036775'),(2575,'2026-08-05 04:03:00.000000','/api/public/map/activities',1,0,59,59,'2026-08-05 04:04:05.041589'),(2576,'2026-08-05 04:04:00.000000','/api/account/notifications/unread-count',9,0,215,32,'2026-08-05 04:05:05.002691'),(2577,'2026-08-05 04:06:00.000000','/api/account/notifications/unread-count',4,0,111,31,'2026-08-05 04:07:05.002595'),(2578,'2026-08-05 04:07:00.000000','/api/account/notifications/unread-count',6,0,133,27,'2026-08-05 04:08:05.001984'),(2579,'2026-08-05 04:08:00.000000','/api/account/notifications/unread-count',3,0,33,13,'2026-08-05 04:09:05.002267'),(2580,'2026-08-05 04:55:00.000000','/api/admin/projects/published',1,0,26,26,'2026-08-05 04:56:05.000995'),(2581,'2026-08-05 04:55:00.000000','/api/account/me',1,0,9,9,'2026-08-05 04:56:05.003533'),(2582,'2026-08-05 04:55:00.000000','/api/admin/projects/review-stats',1,0,21,21,'2026-08-05 04:56:05.005315'),(2583,'2026-08-05 04:55:00.000000','/api/account/notifications/unread-count',6,0,58,14,'2026-08-05 04:56:05.006089'),(2584,'2026-08-05 04:55:00.000000','/api/admin/outcomes/reviews',2,0,25,13,'2026-08-05 04:56:05.006856'),(2585,'2026-08-05 04:55:00.000000','/api/admin/reviews/records',2,0,38,19,'2026-08-05 04:56:05.007774'),(2586,'2026-08-05 04:55:00.000000','/api/admin/projects/managed',1,0,21,21,'2026-08-05 04:56:05.008716'),(2587,'2026-08-05 04:55:00.000000','/api/admin/projects/reviews',2,0,53,33,'2026-08-05 04:56:05.009573'),(2588,'2026-08-05 04:56:00.000000','/api/account/notifications/unread-count',8,0,83,13,'2026-08-05 04:57:05.001241'),(2589,'2026-08-05 04:57:00.000000','/api/account/notifications/unread-count',4,0,44,12,'2026-08-05 04:58:05.001596'),(2590,'2026-08-05 04:58:00.000000','/api/account/notifications/unread-count',2,0,16,9,'2026-08-05 04:59:05.001227'),(2591,'2026-08-05 05:10:00.000000','/api/account/notifications/unread-count',2,0,23,13,'2026-08-05 05:11:05.002000'),(2592,'2026-08-05 05:27:00.000000','/api/account/notifications/unread-count',2,0,15,9,'2026-08-05 05:28:05.001050'),(2593,'2026-08-05 05:32:00.000000','/api/account/notifications/unread-count',1,0,9,9,'2026-08-05 05:33:05.001026'),(2594,'2026-08-05 05:32:00.000000','/api/account/me',1,0,8,8,'2026-08-05 05:33:05.002744'),(2595,'2026-08-05 05:32:00.000000','/api/admin/projects/published',1,0,10,10,'2026-08-05 05:33:05.003815'),(2596,'2026-08-05 05:33:00.000000','/api/account/me',1,0,6,6,'2026-08-05 05:34:05.001514'),(2597,'2026-08-05 05:33:00.000000','/api/admin/projects/published',1,0,10,10,'2026-08-05 05:34:05.003774'),(2598,'2026-08-05 05:33:00.000000','/api/account/notifications/unread-count',1,0,9,9,'2026-08-05 05:34:05.005319'),(2599,'2026-08-05 05:36:00.000000','/api/admin/projects/published',2,0,18,9,'2026-08-05 05:37:05.001846'),(2600,'2026-08-05 05:40:00.000000','/api/account/notifications/unread-count',4,0,37,10,'2026-08-05 05:41:05.001168'),(2601,'2026-08-05 05:40:00.000000','/api/admin/projects/published',4,0,46,14,'2026-08-05 05:41:05.002574'),(2602,'2026-08-05 05:40:00.000000','/api/account/me',4,0,27,9,'2026-08-05 05:41:05.003511'),(2603,'2026-08-05 05:56:00.000000','/api/account/notifications/unread-count',2,0,21,11,'2026-08-05 05:57:05.001020'),(2604,'2026-08-05 05:56:00.000000','/api/admin/projects/published',2,0,32,16,'2026-08-05 05:57:05.003587'),(2605,'2026-08-05 05:56:00.000000','/api/account/me',2,0,17,9,'2026-08-05 05:57:05.004751'),(2606,'2026-08-05 05:57:00.000000','/api/account/notifications/unread-count',1,0,7,7,'2026-08-05 05:58:05.001013'),(2607,'2026-08-05 06:10:00.000000','/api/public/map/locations',1,0,4,4,'2026-08-05 06:11:05.001921'),(2608,'2026-08-05 06:12:00.000000','/api/public/map/locations',2,0,77,70,'2026-08-05 06:13:05.004830'),(2609,'2026-08-05 06:12:00.000000','/api/auth/login',1,0,107,107,'2026-08-05 06:13:05.015376'),(2610,'2026-08-05 06:13:00.000000','/api/auth/login',2,0,177,89,'2026-08-05 06:14:05.001798'),(2611,'2026-08-05 06:16:00.000000','/api/account/notifications/unread-count',11,0,128,14,'2026-08-05 06:17:05.001021'),(2612,'2026-08-05 06:16:00.000000','/api/public/map/locations',11,0,131,15,'2026-08-05 06:17:05.002909'),(2613,'2026-08-05 06:16:00.000000','/api/locations',1,0,18,18,'2026-08-05 06:17:05.003678'),(2614,'2026-08-05 06:16:00.000000','/api/results',1,0,14,14,'2026-08-05 06:17:05.004245'),(2615,'2026-08-05 06:16:00.000000','/api/public/map/activities',11,0,135,15,'2026-08-05 06:17:05.004770'),(2616,'2026-08-05 06:16:00.000000','/api/account/me',22,0,165,11,'2026-08-05 06:17:05.005228'),(2617,'2026-08-05 06:16:00.000000','/api/workspace/projects',5,0,214,124,'2026-08-05 06:17:05.005664'),(2618,'2026-08-05 06:16:00.000000','/api/auth/login',2,0,178,98,'2026-08-05 06:17:05.006116'),(2619,'2026-08-05 06:17:00.000000','/api/public/map/activities',29,0,295,13,'2026-08-05 06:18:05.001201'),(2620,'2026-08-05 06:17:00.000000','/api/public/map/locations',29,0,280,12,'2026-08-05 06:18:05.002854'),(2621,'2026-08-05 06:17:00.000000','/api/account/me',58,0,382,9,'2026-08-05 06:18:05.004071'),(2622,'2026-08-05 06:17:00.000000','/api/account/notifications/unread-count',29,0,274,13,'2026-08-05 06:18:05.004989'),(2623,'2026-08-05 06:18:00.000000','/api/public/map/activities',20,0,201,14,'2026-08-05 06:19:05.001313'),(2624,'2026-08-05 06:18:00.000000','/api/account/me',40,0,214,7,'2026-08-05 06:19:05.003171'),(2625,'2026-08-05 06:18:00.000000','/api/account/notifications/unread-count',20,0,174,10,'2026-08-05 06:19:05.004613'),(2626,'2026-08-05 06:18:00.000000','/api/public/map/locations',20,0,162,13,'2026-08-05 06:19:05.006044'),(2627,'2026-08-05 06:19:00.000000','/api/public/map/activities',20,0,157,10,'2026-08-05 06:20:05.001348'),(2628,'2026-08-05 06:19:00.000000','/api/account/notifications/unread-count',20,0,152,9,'2026-08-05 06:20:05.002599'),(2629,'2026-08-05 06:19:00.000000','/api/account/me',40,0,194,6,'2026-08-05 06:20:05.003515'),(2630,'2026-08-05 06:19:00.000000','/api/public/map/locations',20,0,170,10,'2026-08-05 06:20:05.008060'),(2631,'2026-08-05 06:20:00.000000','/api/public/map/locations',25,0,204,10,'2026-08-05 06:21:05.000644'),(2632,'2026-08-05 06:20:00.000000','/api/account/notifications/unread-count',25,0,177,8,'2026-08-05 06:21:05.001523'),(2633,'2026-08-05 06:20:00.000000','/api/public/map/activities',25,0,185,9,'2026-08-05 06:21:05.002023'),(2634,'2026-08-05 06:20:00.000000','/api/account/me',50,0,202,5,'2026-08-05 06:21:05.002492'),(2635,'2026-08-05 06:21:00.000000','/api/auth/login',1,0,85,85,'2026-08-05 06:22:05.001532'),(2636,'2026-08-05 06:21:00.000000','/api/account/me',35,0,144,6,'2026-08-05 06:22:05.003087'),(2637,'2026-08-05 06:21:00.000000','/api/workspace/projects',3,0,18,7,'2026-08-05 06:22:05.003901'),(2638,'2026-08-05 06:21:00.000000','/api/superadmin/users',1,0,18,18,'2026-08-05 06:22:05.004598'),(2639,'2026-08-05 06:21:00.000000','/api/admin/projects/review-stats',1,0,14,14,'2026-08-05 06:22:05.005113'),(2640,'2026-08-05 06:21:00.000000','/api/account/notifications/unread-count',20,0,146,9,'2026-08-05 06:22:05.005599'),(2641,'2026-08-05 06:21:00.000000','/api/public/map/activities',15,0,111,9,'2026-08-05 06:22:05.007730'),(2642,'2026-08-05 06:21:00.000000','/api/public/map/locations',15,0,129,11,'2026-08-05 06:22:05.008142'),(2643,'2026-08-05 06:21:00.000000','/api/admin/projects/reviews',3,0,34,13,'2026-08-05 06:22:05.008533'),(2644,'2026-08-05 06:21:00.000000','/api/locations',1,0,11,11,'2026-08-05 06:22:05.009107'),(2645,'2026-08-05 06:21:00.000000','/api/results',1,0,8,8,'2026-08-05 06:22:05.009505'),(2646,'2026-08-05 06:21:00.000000','/api/admin/outcomes/reviews',3,0,21,10,'2026-08-05 06:22:05.009870'),(2647,'2026-08-05 06:21:00.000000','/api/admin/projects/reviews/{id}',1,0,12,12,'2026-08-05 06:22:05.010219'),(2648,'2026-08-05 06:21:00.000000','/api/admin/reviews/records',1,0,12,12,'2026-08-05 06:22:05.010560'),(2649,'2026-08-05 06:22:00.000000','/api/superadmin/overview',3,0,35,18,'2026-08-05 06:23:05.001584'),(2650,'2026-08-05 06:22:00.000000','/api/admin/reviews/records',3,0,32,13,'2026-08-05 06:23:05.003102'),(2651,'2026-08-05 06:22:00.000000','/api/admin/projects/managed',4,0,43,12,'2026-08-05 06:23:05.004049'),(2652,'2026-08-05 06:22:00.000000','/api/superadmin/users',3,0,18,7,'2026-08-05 06:23:05.004907'),(2653,'2026-08-05 06:22:00.000000','/api/admin/projects/reviews',9,0,89,14,'2026-08-05 06:23:05.005625'),(2654,'2026-08-05 06:22:00.000000','/api/account/notifications/unread-count',50,0,356,11,'2026-08-05 06:23:05.006795'),(2655,'2026-08-05 06:22:00.000000','/api/superadmin/stats',3,0,27,12,'2026-08-05 06:23:05.007372'),(2656,'2026-08-05 06:22:00.000000','/api/admin/projects/reviews/{id}',3,0,24,10,'2026-08-05 06:23:05.007926'),(2657,'2026-08-05 06:22:00.000000','/api/superadmin/users/{id}',3,0,18,6,'2026-08-05 06:23:05.008344'),(2658,'2026-08-05 06:22:00.000000','/api/account/me',50,0,304,8,'2026-08-05 06:23:05.008730'),(2659,'2026-08-05 06:22:00.000000','/api/admin/projects/published',4,0,48,17,'2026-08-05 06:23:05.009114'),(2660,'2026-08-05 06:22:00.000000','/api/superadmin/governance',3,0,29,11,'2026-08-05 06:23:05.009621'),(2661,'2026-08-05 06:22:00.000000','/api/superadmin/alerts',3,0,22,11,'2026-08-05 06:23:05.009993'),(2662,'2026-08-05 06:22:00.000000','/api/superadmin/audit-logs',3,0,23,10,'2026-08-05 06:23:05.010348'),(2663,'2026-08-05 06:22:00.000000','/api/admin/projects/review-stats',6,0,49,10,'2026-08-05 06:23:05.010720'),(2664,'2026-08-05 06:22:00.000000','/api/superadmin/monitoring',3,0,24,12,'2026-08-05 06:23:05.011109'),(2665,'2026-08-05 06:22:00.000000','/api/admin/outcomes/reviews',9,0,48,7,'2026-08-05 06:23:05.011464'),(2666,'2026-08-05 06:22:00.000000','/api/superadmin/overview/trends',3,0,38,18,'2026-08-05 06:23:05.011792'),(2667,'2026-08-05 06:23:00.000000','/api/superadmin/users',3,0,18,7,'2026-08-05 06:24:05.001126'),(2668,'2026-08-05 06:23:00.000000','/api/superadmin/overview',3,0,29,10,'2026-08-05 06:24:05.002688'),(2669,'2026-08-05 06:23:00.000000','/api/account/notifications/unread-count',41,0,276,8,'2026-08-05 06:24:05.003773'),(2670,'2026-08-05 06:23:00.000000','/api/admin/reviews/records',2,0,21,11,'2026-08-05 06:24:05.004545'),(2671,'2026-08-05 06:23:00.000000','/api/admin/projects/managed',2,0,18,9,'2026-08-05 06:24:05.005268'),(2672,'2026-08-05 06:23:00.000000','/api/admin/projects/reviews',7,0,66,12,'2026-08-05 06:24:05.005824'),(2673,'2026-08-05 06:23:00.000000','/api/admin/projects/reviews/{id}',2,0,18,9,'2026-08-05 06:24:05.006271'),(2674,'2026-08-05 06:23:00.000000','/api/superadmin/stats',3,0,26,12,'2026-08-05 06:24:05.006773'),(2675,'2026-08-05 06:23:00.000000','/api/superadmin/users/{id}',3,0,14,6,'2026-08-05 06:24:05.007360'),(2676,'2026-08-05 06:23:00.000000','/api/superadmin/alerts',3,0,15,6,'2026-08-05 06:24:05.007850'),(2677,'2026-08-05 06:23:00.000000','/api/superadmin/overview/trends',3,0,42,16,'2026-08-05 06:24:05.008246'),(2678,'2026-08-05 06:23:00.000000','/api/admin/projects/published',2,0,20,11,'2026-08-05 06:24:05.008651'),(2679,'2026-08-05 06:23:00.000000','/api/superadmin/governance',3,0,22,8,'2026-08-05 06:24:05.009032'),(2680,'2026-08-05 06:23:00.000000','/api/superadmin/audit-logs',3,0,17,7,'2026-08-05 06:24:05.009387'),(2681,'2026-08-05 06:23:00.000000','/api/account/me',41,0,234,7,'2026-08-05 06:24:05.009730'),(2682,'2026-08-05 06:23:00.000000','/api/admin/outcomes/reviews',7,0,44,8,'2026-08-05 06:24:05.010080'),(2683,'2026-08-05 06:23:00.000000','/api/admin/projects/review-stats',5,0,34,8,'2026-08-05 06:24:05.010437'),(2684,'2026-08-05 06:23:00.000000','/api/superadmin/monitoring',3,0,22,8,'2026-08-05 06:24:05.010823'),(2685,'2026-08-05 06:27:00.000000','/api/account/me',2,0,0,0,'2026-08-05 06:28:05.001000'),(2686,'2026-08-05 06:27:00.000000','/api/account/notifications/unread-count',2,0,2,2,'2026-08-05 06:28:05.002203'),(2687,'2026-08-05 06:28:00.000000','/api/public/map/activities',1,0,10,10,'2026-08-05 06:29:05.001474'),(2688,'2026-08-05 06:28:00.000000','/api/account/me',2,0,9,5,'2026-08-05 06:29:05.003101'),(2689,'2026-08-05 06:28:00.000000','/api/auth/login',1,0,76,76,'2026-08-05 06:29:05.004338'),(2690,'2026-08-05 06:28:00.000000','/api/public/map/locations',1,0,9,9,'2026-08-05 06:29:05.005246'),(2691,'2026-08-05 06:28:00.000000','/api/account/notifications/unread-count',1,0,7,7,'2026-08-05 06:29:05.006003'),(2692,'2026-08-05 06:30:00.000000','/api/account/me',2,0,9,5,'2026-08-05 06:31:05.001246'),(2693,'2026-08-05 06:30:00.000000','/api/public/map/locations',1,0,7,7,'2026-08-05 06:31:05.002886'),(2694,'2026-08-05 06:30:00.000000','/api/public/map/activities',1,0,9,9,'2026-08-05 06:31:05.003879'),(2695,'2026-08-05 06:30:00.000000','/api/auth/login',1,0,72,72,'2026-08-05 06:31:05.004675'),(2696,'2026-08-05 06:30:00.000000','/api/account/notifications/unread-count',1,0,8,8,'2026-08-05 06:31:05.005407'),(2697,'2026-08-05 06:30:00.000000','/api/account/setup',1,0,34,34,'2026-08-05 06:31:05.006052'),(2698,'2026-08-05 06:31:00.000000','/api/account/me',2,0,7,4,'2026-08-05 06:32:05.001856'),(2699,'2026-08-05 06:31:00.000000','/api/public/map/locations',1,0,11,11,'2026-08-05 06:32:05.003510'),(2700,'2026-08-05 06:31:00.000000','/api/public/map/activities',1,0,6,6,'2026-08-05 06:32:05.005347'),(2701,'2026-08-05 06:31:00.000000','/api/auth/login',1,0,78,78,'2026-08-05 06:32:05.006679'),(2702,'2026-08-05 06:31:00.000000','/api/account/setup',1,0,8,8,'2026-08-05 06:32:05.007662'),(2703,'2026-08-05 06:31:00.000000','/api/account/notifications/unread-count',1,0,6,6,'2026-08-05 06:32:05.008510'),(2704,'2026-08-05 06:32:00.000000','/api/locations/{id}/membership',1,0,17,17,'2026-08-05 06:33:05.001279'),(2705,'2026-08-05 06:32:00.000000','/api/locations/{id}/activities',1,0,16,16,'2026-08-05 06:33:05.002476'),(2706,'2026-08-05 06:32:00.000000','/api/locations/{id}',1,0,12,12,'2026-08-05 06:33:05.003173'),(2707,'2026-08-05 06:37:00.000000','/api/workspace/projects',1,0,0,0,'2026-08-05 06:38:05.001145'),(2708,'2026-08-05 06:37:00.000000','/api/public/map/locations',1,0,5,5,'2026-08-05 06:38:05.002638'),(2709,'2026-08-05 06:37:00.000000','/api/public/map/activities',1,0,6,6,'2026-08-05 06:38:05.003464'),(2710,'2026-08-05 06:39:00.000000','/api/workspace/projects/{id}/submit',1,0,5,5,'2026-08-05 06:40:05.000972'),(2711,'2026-08-05 06:39:00.000000','/api/workspace/projects',2,0,22,14,'2026-08-05 06:40:05.002393'),(2712,'2026-08-05 06:39:00.000000','/api/auth/login',2,0,90,80,'2026-08-05 06:40:05.003347'),(2713,'2026-08-05 06:39:00.000000','/api/workspace/projects/{id}',1,0,11,11,'2026-08-05 06:40:05.004410'),(2714,'2026-08-05 06:40:00.000000','/api/workspace/projects',3,1,38,15,'2026-08-05 06:41:05.001053'),(2715,'2026-08-05 06:41:00.000000','/api/workspace/projects/{id}',2,1,19,13,'2026-08-05 06:42:05.001886'),(2716,'2026-08-05 06:41:00.000000','/api/workspace/projects',1,0,17,17,'2026-08-05 06:42:05.004178'),(2717,'2026-08-05 06:42:00.000000','/api/account/notifications/unread-count',1,0,0,0,'2026-08-05 06:43:05.001347'),(2718,'2026-08-05 06:42:00.000000','/api/account/me',1,0,0,0,'2026-08-05 06:43:05.003232'),(2719,'2026-08-05 06:43:00.000000','/api/account/notifications/unread-count',3,0,0,0,'2026-08-05 06:44:05.001875'),(2720,'2026-08-05 06:43:00.000000','/api/account/me',3,0,0,0,'2026-08-05 06:44:05.004158'),(2721,'2026-08-05 06:43:00.000000','/api/auth/login',1,0,73,73,'2026-08-05 06:44:05.005380'),(2722,'2026-08-05 06:46:00.000000','/api/account/me',2,0,13,8,'2026-08-05 06:47:05.001960'),(2723,'2026-08-05 06:46:00.000000','/api/public/map/locations',2,0,24,13,'2026-08-05 06:47:05.003960'),(2724,'2026-08-05 06:46:00.000000','/api/account/notifications/unread-count',2,0,15,8,'2026-08-05 06:47:05.005520'),(2725,'2026-08-05 06:46:00.000000','/api/public/map/activities',2,0,21,11,'2026-08-05 06:47:05.008476'),(2726,'2026-08-05 06:46:00.000000','/api/auth/login',3,0,230,77,'2026-08-05 06:47:05.011337'),(2727,'2026-08-05 06:47:00.000000','/api/account/me',1,0,5,5,'2026-08-05 06:48:05.001060'),(2728,'2026-08-05 06:47:00.000000','/api/public/map/locations',1,0,9,9,'2026-08-05 06:48:05.002518'),(2729,'2026-08-05 06:47:00.000000','/api/locations/{id}/activities',1,0,11,11,'2026-08-05 06:48:05.003412'),(2730,'2026-08-05 06:47:00.000000','/api/locations/{id}/membership',1,0,9,9,'2026-08-05 06:48:05.004260'),(2731,'2026-08-05 06:47:00.000000','/api/public/map/activities',1,0,8,8,'2026-08-05 06:48:05.004805'),(2732,'2026-08-05 06:47:00.000000','/api/account/notifications/unread-count',1,0,5,5,'2026-08-05 06:48:05.005560'),(2733,'2026-08-05 06:47:00.000000','/api/auth/login',1,0,79,79,'2026-08-05 06:48:05.006388'),(2734,'2026-08-05 06:47:00.000000','/api/locations/{id}',1,0,9,9,'2026-08-05 06:48:05.007065'),(2735,'2026-08-05 06:57:00.000000','/api/account/notifications/unread-count',1,0,55,55,'2026-08-05 06:58:05.005276'),(2736,'2026-08-05 06:57:00.000000','/api/public/map/locations',2,0,84,77,'2026-08-05 06:58:05.015651'),(2737,'2026-08-05 07:07:00.000000','/api/account/notifications/unread-count',2,0,35,20,'2026-08-05 07:08:05.001564'),(2738,'2026-08-05 07:40:00.000000','/api/public/map/locations',1,0,26,26,'2026-08-05 07:41:05.003121'),(2739,'2026-08-05 07:40:00.000000','/api/public/map/activities',1,0,25,25,'2026-08-05 07:41:05.012964'),(2740,'2026-08-05 07:40:00.000000','/api/account/me',1,0,90,90,'2026-08-05 07:41:05.014433'),(2741,'2026-08-05 07:40:00.000000','/api/account/notifications/unread-count',4,0,137,89,'2026-08-05 07:41:05.016272'),(2742,'2026-08-05 07:41:00.000000','/api/account/me',2,0,26,14,'2026-08-05 07:42:05.001588'),(2743,'2026-08-05 07:41:00.000000','/api/admin/projects/review-stats',1,0,16,16,'2026-08-05 07:42:05.003971'),(2744,'2026-08-05 07:41:00.000000','/api/admin/projects/published',1,0,34,34,'2026-08-05 07:42:05.006190'),(2745,'2026-08-05 07:41:00.000000','/api/locations/{id}/membership',1,0,20,20,'2026-08-05 07:42:05.007787'),(2746,'2026-08-05 07:41:00.000000','/api/admin/projects/reviews',3,0,79,37,'2026-08-05 07:42:05.008946'),(2747,'2026-08-05 07:41:00.000000','/api/account/notifications/unread-count',4,0,60,17,'2026-08-05 07:42:05.009894'),(2748,'2026-08-05 07:41:00.000000','/api/locations/{id}',1,0,24,24,'2026-08-05 07:42:05.010725'),(2749,'2026-08-05 07:41:00.000000','/api/public/map/locations',1,0,18,18,'2026-08-05 07:42:05.011713'),(2750,'2026-08-05 07:41:00.000000','/api/admin/projects/published/{id}/config',2,0,138,71,'2026-08-05 07:42:05.012817'),(2751,'2026-08-05 07:41:00.000000','/api/locations/{id}/activities',1,0,24,24,'2026-08-05 07:42:05.013532'),(2752,'2026-08-05 07:41:00.000000','/api/admin/outcomes/reviews',2,0,25,15,'2026-08-05 07:42:05.014199'),(2753,'2026-08-05 07:41:00.000000','/api/admin/projects/reviews/{id}',1,0,26,26,'2026-08-05 07:42:05.014819'),(2754,'2026-08-05 07:41:00.000000','/api/public/map/activities',1,0,14,14,'2026-08-05 07:42:05.015442'),(2755,'2026-08-05 07:42:00.000000','/api/superadmin/overview',1,0,21,21,'2026-08-05 07:43:05.001571'),(2756,'2026-08-05 07:42:00.000000','/api/account/me',2,0,16,9,'2026-08-05 07:43:05.003208'),(2757,'2026-08-05 07:42:00.000000','/api/superadmin/users/{id}',1,0,24,24,'2026-08-05 07:43:05.004479'),(2758,'2026-08-05 07:42:00.000000','/api/superadmin/monitoring',1,0,14,14,'2026-08-05 07:43:05.005546'),(2759,'2026-08-05 07:42:00.000000','/api/superadmin/audit-logs',1,0,17,17,'2026-08-05 07:43:05.006350'),(2760,'2026-08-05 07:42:00.000000','/api/account/stats',1,0,31,31,'2026-08-05 07:43:05.006948'),(2761,'2026-08-05 07:42:00.000000','/api/superadmin/governance',2,0,33,20,'2026-08-05 07:43:05.007481'),(2762,'2026-08-05 07:42:00.000000','/api/superadmin/admins',2,0,23,12,'2026-08-05 07:43:05.007885'),(2763,'2026-08-05 07:42:00.000000','/api/superadmin/governance/flags/{id}/allowlist',1,0,20,20,'2026-08-05 07:43:05.008378'),(2764,'2026-08-05 07:42:00.000000','/api/account/notifications/unread-count',1,0,10,10,'2026-08-05 07:43:05.008822'),(2765,'2026-08-05 07:42:00.000000','/api/superadmin/overview/trends',1,0,32,32,'2026-08-05 07:43:05.009255'),(2766,'2026-08-05 07:42:00.000000','/api/superadmin/users',1,0,27,27,'2026-08-05 07:43:05.009668'),(2767,'2026-08-05 07:43:00.000000','/api/superadmin/overview/trends',1,0,24,24,'2026-08-05 07:44:05.001348'),(2768,'2026-08-05 07:43:00.000000','/api/superadmin/overview',1,0,16,16,'2026-08-05 07:44:05.002522'),(2769,'2026-08-05 07:43:00.000000','/api/superadmin/stats',1,0,21,21,'2026-08-05 07:44:05.003186'),(2770,'2026-08-05 07:43:00.000000','/api/superadmin/users',1,0,10,10,'2026-08-05 07:44:05.003783'),(2771,'2026-08-06 04:17:00.000000','/api/public/map/locations',1,0,75,75,'2026-08-06 04:18:05.009191'),(2772,'2026-08-06 04:17:00.000000','/api/account/me',1,0,169,169,'2026-08-06 04:18:05.039962'),(2773,'2026-08-06 04:17:00.000000','/api/account/notifications/unread-count',2,0,202,166,'2026-08-06 04:18:05.043232'),(2774,'2026-08-06 04:17:00.000000','/api/public/map/activities',1,0,43,43,'2026-08-06 04:18:05.045963'),(2775,'2026-08-06 04:18:00.000000','/api/account/notifications/unread-count',3,0,75,28,'2026-08-06 04:19:05.002546'),(2776,'2026-08-06 04:20:00.000000','/api/account/notifications/unread-count',4,0,93,27,'2026-08-06 04:21:05.003200'),(2777,'2026-08-06 04:21:00.000000','/api/account/notifications/unread-count',3,0,76,27,'2026-08-06 04:22:05.003119'),(2778,'2026-08-06 04:22:00.000000','/api/account/notifications/unread-count',1,0,23,23,'2026-08-06 04:23:05.001177'),(2779,'2026-08-06 04:25:00.000000','/api/public/map/locations',1,0,19,19,'2026-08-06 04:26:05.001473'),(2780,'2026-08-06 04:25:00.000000','/api/account/me',1,0,9,9,'2026-08-06 04:26:05.003140'),(2781,'2026-08-06 04:25:00.000000','/api/account/notifications/unread-count',2,0,23,15,'2026-08-06 04:26:05.004167'),(2782,'2026-08-06 04:25:00.000000','/api/public/map/activities',1,0,16,16,'2026-08-06 04:26:05.004914'),(2783,'2026-08-06 04:26:00.000000','/api/auth/login',1,0,149,149,'2026-08-06 04:27:05.001551'),(2784,'2026-08-06 04:26:00.000000','/api/account/me',1,0,11,11,'2026-08-06 04:27:05.003069'),(2785,'2026-08-06 04:26:00.000000','/api/public/map/activities',1,0,20,20,'2026-08-06 04:27:05.004627'),(2786,'2026-08-06 04:26:00.000000','/api/account/notifications/unread-count',1,0,12,12,'2026-08-06 04:27:05.006504'),(2787,'2026-08-06 04:26:00.000000','/api/public/map/locations',1,0,20,20,'2026-08-06 04:27:05.007773'),(2788,'2026-08-06 04:28:00.000000','/api/auth/login',1,0,1,1,'2026-08-06 04:29:05.001326'),(2789,'2026-08-06 04:30:00.000000','/api/auth/login',2,0,169,87,'2026-08-06 04:31:05.001418'),(2790,'2026-08-06 04:30:00.000000','/api/account/me',2,0,18,10,'2026-08-06 04:31:05.003420'),(2791,'2026-08-06 04:30:00.000000','/api/public/map/activities',2,0,34,17,'2026-08-06 04:31:05.004564'),(2792,'2026-08-06 04:30:00.000000','/api/account/notifications/unread-count',2,0,24,13,'2026-08-06 04:31:05.005604'),(2793,'2026-08-06 04:30:00.000000','/api/public/map/locations',2,0,39,20,'2026-08-06 04:31:05.006491'),(2794,'2026-08-06 04:31:00.000000','/api/public/map/activities',1,0,12,12,'2026-08-06 04:32:05.001232'),(2795,'2026-08-06 04:31:00.000000','/api/public/map/locations',1,0,24,24,'2026-08-06 04:32:05.004142'),(2796,'2026-08-06 04:31:00.000000','/api/auth/login',1,0,83,83,'2026-08-06 04:32:05.005958'),(2797,'2026-08-06 04:31:00.000000','/api/account/me',1,0,10,10,'2026-08-06 04:32:05.007500'),(2798,'2026-08-06 04:31:00.000000','/api/account/notifications/unread-count',1,0,14,14,'2026-08-06 04:32:05.008522'),(2799,'2026-08-06 05:14:00.000000','/api/account/notifications/unread-count',1,0,19,19,'2026-08-06 05:15:05.001694'),(2800,'2026-08-06 05:15:00.000000','/api/account/notifications/unread-count',2,0,18,12,'2026-08-06 05:16:05.002092'),(2801,'2026-08-06 05:16:00.000000','/api/account/notifications/unread-count',1,0,10,10,'2026-08-06 05:17:05.002177'),(2802,'2026-08-06 05:16:00.000000','/api/public/map/locations',1,0,16,16,'2026-08-06 05:17:05.004346'),(2803,'2026-08-06 05:16:00.000000','/api/public/map/activities',1,0,10,10,'2026-08-06 05:17:05.005791'),(2804,'2026-08-06 05:17:00.000000','/api/account/notifications/unread-count',1,0,9,9,'2026-08-06 05:18:05.001566'),(2805,'2026-08-06 05:17:00.000000','/api/auth/login',1,0,82,82,'2026-08-06 05:18:05.003669'),(2806,'2026-08-06 05:17:00.000000','/api/account/me',1,0,8,8,'2026-08-06 05:18:05.005054'),(2807,'2026-08-06 05:17:00.000000','/api/public/map/activities',1,0,13,13,'2026-08-06 05:18:05.005967'),(2808,'2026-08-06 05:17:00.000000','/api/public/map/locations',1,0,11,11,'2026-08-06 05:18:05.006676'),(2809,'2026-08-06 05:20:00.000000','/api/account/notifications/unread-count',1,0,8,8,'2026-08-06 05:21:05.001427'),(2810,'2026-08-06 05:22:00.000000','/api/public/map/locations',1,0,7,7,'2026-08-06 05:23:05.001190'),(2811,'2026-08-06 05:22:00.000000','/api/public/map/activities',1,0,5,5,'2026-08-06 05:23:05.002769'),(2812,'2026-08-06 05:26:00.000000','/api/account/notifications/unread-count',1,0,11,11,'2026-08-06 05:27:05.000935'),(2813,'2026-08-06 05:30:00.000000','/api/account/notifications/unread-count',1,0,43,43,'2026-08-06 05:31:05.003417'),(2814,'2026-08-06 05:30:00.000000','/api/public/map/locations',1,0,40,40,'2026-08-06 05:31:05.010567'),(2815,'2026-08-06 05:30:00.000000','/api/public/map/activities',3,0,112,79,'2026-08-06 05:31:05.013277'),(2816,'2026-08-06 05:30:00.000000','/api/auth/login',1,0,187,187,'2026-08-06 05:31:05.015295'),(2817,'2026-08-06 05:30:00.000000','/api/account/me',1,0,38,38,'2026-08-06 05:31:05.017033'),(2818,'2026-08-06 05:32:00.000000','/api/public/map/activities',1,0,13,13,'2026-08-06 05:33:05.001788'),(2819,'2026-08-06 05:33:00.000000','/api/account/notifications/unread-count',1,0,19,19,'2026-08-06 05:34:05.001500'),(2820,'2026-08-06 05:34:00.000000','/api/account/notifications/unread-count',2,0,26,13,'2026-08-06 05:35:05.001246'),(2821,'2026-08-06 06:31:00.000000','/api/account/notifications/unread-count',1,0,13,13,'2026-08-06 06:32:05.001597'),(2822,'2026-08-06 06:33:00.000000','/api/account/notifications/unread-count',2,0,24,12,'2026-08-06 06:34:05.001105'),(2823,'2026-08-06 06:36:00.000000','/api/account/notifications/unread-count',1,0,13,13,'2026-08-06 06:37:05.001832'),(2824,'2026-08-06 06:38:00.000000','/api/public/map/locations',4,0,55,16,'2026-08-06 06:39:05.000950'),(2825,'2026-08-06 06:38:00.000000','/api/public/map/activities',4,0,38,14,'2026-08-06 06:39:05.002075'),(2826,'2026-08-06 06:38:00.000000','/api/account/notifications/unread-count',13,0,126,13,'2026-08-06 06:39:05.002787'),(2827,'2026-08-06 06:40:00.000000','/api/account/me',6,0,38,8,'2026-08-06 06:41:05.001039'),(2828,'2026-08-06 06:40:00.000000','/api/account/notifications/unread-count',7,0,76,13,'2026-08-06 06:41:05.002431'),(2829,'2026-08-06 06:40:00.000000','/api/public/map/locations',6,0,73,14,'2026-08-06 06:41:05.003434'),(2830,'2026-08-06 06:40:00.000000','/api/public/map/activities',6,0,53,13,'2026-08-06 06:41:05.004336'),(2831,'2026-08-06 06:42:00.000000','/api/public/map/locations',5,0,64,16,'2026-08-06 06:43:05.001209'),(2832,'2026-08-06 06:42:00.000000','/api/public/map/activities',5,0,54,14,'2026-08-06 06:43:05.003230'),(2833,'2026-08-06 06:42:00.000000','/api/account/notifications/unread-count',9,0,68,10,'2026-08-06 06:43:05.004504'),(2834,'2026-08-06 06:46:00.000000','/api/public/map/locations',2,0,28,15,'2026-08-06 06:47:05.001203'),(2835,'2026-08-06 06:46:00.000000','/api/public/map/activities',2,0,19,11,'2026-08-06 06:47:05.002223'),(2836,'2026-08-06 06:46:00.000000','/api/account/me',2,0,15,8,'2026-08-06 06:47:05.002885'),(2837,'2026-08-06 06:46:00.000000','/api/account/notifications/unread-count',2,0,21,11,'2026-08-06 06:47:05.003479'),(2838,'2026-08-06 06:50:00.000000','/api/health',1,0,9,9,'2026-08-06 06:51:05.005668'),(2839,'2026-08-06 06:51:00.000000','/api/auth/login',1,0,185,185,'2026-08-06 06:52:05.001759'),(2840,'2026-08-06 06:51:00.000000','/api/account/me',2,0,33,23,'2026-08-06 06:52:05.005029'),(2841,'2026-08-06 06:51:00.000000','/api/public/map/activities',1,0,23,23,'2026-08-06 06:52:05.008377'),(2842,'2026-08-06 06:51:00.000000','/api/account/notifications/unread-count',1,0,26,26,'2026-08-06 06:52:05.010497'),(2843,'2026-08-06 06:51:00.000000','/api/public/map/locations',1,0,32,32,'2026-08-06 06:52:05.012082'),(2844,'2026-08-06 06:53:00.000000','/api/auth/login',1,0,83,83,'2026-08-06 06:54:05.001702'),(2845,'2026-08-06 06:53:00.000000','/api/account/me',1,0,9,9,'2026-08-06 06:54:05.003883'),(2846,'2026-08-06 06:53:00.000000','/api/public/map/activities',1,0,15,15,'2026-08-06 06:54:05.005448'),(2847,'2026-08-06 06:53:00.000000','/api/account/notifications/unread-count',1,0,12,12,'2026-08-06 06:54:05.006777'),(2848,'2026-08-06 06:53:00.000000','/api/public/map/locations',1,0,18,18,'2026-08-06 06:54:05.007774'),(2849,'2026-08-06 06:54:00.000000','/api/locations',1,0,16,16,'2026-08-06 06:55:05.001737'),(2850,'2026-08-06 06:54:00.000000','/api/admin/projects/published/{id}/locations/{id}/image',3,0,70,37,'2026-08-06 06:55:05.003798'),(2851,'2026-08-06 06:54:00.000000','/api/admin/projects/published',1,0,28,28,'2026-08-06 06:55:05.005211'),(2852,'2026-08-06 06:54:00.000000','/api/auth/login',1,0,86,86,'2026-08-06 06:55:05.006269'),(2853,'2026-08-06 06:58:00.000000','/api/account/notifications/unread-count',7,0,87,14,'2026-08-06 06:59:05.001696'),(2854,'2026-08-06 07:57:00.000000','/api/auth/logout',1,0,16,16,'2026-08-06 07:58:05.002078'),(2855,'2026-08-06 07:57:00.000000','/api/account/stats',1,0,43,43,'2026-08-06 07:58:05.004768'),(2856,'2026-08-06 07:57:00.000000','/api/locations/{id}/membership',1,0,19,19,'2026-08-06 07:58:05.005995'),(2857,'2026-08-06 07:57:00.000000','/api/account/notifications/unread-count',1,0,13,13,'2026-08-06 07:58:05.006763'),(2858,'2026-08-06 07:57:00.000000','/api/locations/{id}/activities',1,0,19,19,'2026-08-06 07:58:05.007403'),(2859,'2026-08-06 07:57:00.000000','/api/locations/{id}',1,0,15,15,'2026-08-06 07:58:05.008067'),(2860,'2026-08-06 07:57:00.000000','/api/account/me',1,0,10,10,'2026-08-06 07:58:05.008609'),(2861,'2026-08-06 07:58:00.000000','/api/workspace/projects/{id}',2,0,53,29,'2026-08-06 07:59:05.001025'),(2862,'2026-08-06 07:58:00.000000','/api/workspace/projects',1,0,26,26,'2026-08-06 07:59:05.002278'),(2863,'2026-08-06 07:58:00.000000','/api/account/me',2,0,18,9,'2026-08-06 07:59:05.003009'),(2864,'2026-08-06 07:58:00.000000','/api/public/map/activities',1,0,15,15,'2026-08-06 07:59:05.003721'),(2865,'2026-08-06 07:58:00.000000','/api/account/notifications/{id}/read',1,0,14,14,'2026-08-06 07:59:05.004281'),(2866,'2026-08-06 07:58:00.000000','/api/workspace/project-invitations',1,0,14,14,'2026-08-06 07:59:05.004789'),(2867,'2026-08-06 07:58:00.000000','/api/public/map/locations',1,0,11,11,'2026-08-06 07:59:05.005268'),(2868,'2026-08-06 07:58:00.000000','/api/workspace/projects/stats',1,0,21,21,'2026-08-06 07:59:05.005735'),(2869,'2026-08-06 07:58:00.000000','/api/account/stats',1,0,9,9,'2026-08-06 07:59:05.006194'),(2870,'2026-08-06 07:58:00.000000','/api/account/notifications',2,0,38,26,'2026-08-06 07:59:05.006634'),(2871,'2026-08-06 07:58:00.000000','/api/auth/login',1,0,78,78,'2026-08-06 07:59:05.007057'),(2872,'2026-08-06 07:58:00.000000','/api/account/notifications/unread-count',4,0,41,11,'2026-08-06 07:59:05.007458'),(2873,'2026-08-06 07:58:00.000000','/api/workspace/projects/{id}/membership-applications',2,0,27,15,'2026-08-06 07:59:05.007893'),(2874,'2026-08-06 07:59:00.000000','/api/workspace/projects',2,0,51,28,'2026-08-06 08:00:05.001480'),(2875,'2026-08-06 07:59:00.000000','/api/workspace/projects/{id}/activities',5,0,60,14,'2026-08-06 08:00:05.003273'),(2876,'2026-08-06 07:59:00.000000','/api/account/notifications/unread-count',1,0,9,9,'2026-08-06 08:00:05.004789'),(2877,'2026-08-06 07:59:00.000000','/api/workspace/projects/stats',2,0,30,15,'2026-08-06 08:00:05.006084'),(2878,'2026-08-06 07:59:00.000000','/api/workspace/project-invitations',2,0,19,10,'2026-08-06 08:00:05.007411'),(2879,'2026-08-06 07:59:00.000000','/api/workspace/projects/{id}/recruitment',1,0,40,40,'2026-08-06 08:00:05.008418'),(2880,'2026-08-06 08:00:00.000000','/api/account/notifications/unread-count',2,0,30,15,'2026-08-06 08:01:05.002288'),(2881,'2026-08-06 08:04:00.000000','/api/account/notifications/unread-count',2,0,25,15,'2026-08-06 08:05:05.001053'),(2882,'2026-08-06 08:04:00.000000','/api/workspace/projects/{id}/membership-applications',2,0,17,9,'2026-08-06 08:05:05.002369'),(2883,'2026-08-06 08:04:00.000000','/api/workspace/project-invitations',3,0,35,13,'2026-08-06 08:05:05.003328'),(2884,'2026-08-06 08:04:00.000000','/api/workspace/projects/stats',3,0,47,16,'2026-08-06 08:05:05.004088'),(2885,'2026-08-06 08:04:00.000000','/api/workspace/projects/{id}',2,0,47,24,'2026-08-06 08:05:05.004673'),(2886,'2026-08-06 08:04:00.000000','/api/workspace/projects',3,0,68,23,'2026-08-06 08:05:05.005161'),(2887,'2026-08-06 08:05:00.000000','/api/locations',1,0,15,15,'2026-08-06 08:06:05.001922'),(2888,'2026-08-06 08:05:00.000000','/api/workspace/projects/stats',3,0,43,16,'2026-08-06 08:06:05.004529'),(2889,'2026-08-06 08:05:00.000000','/api/locations/{id}/activities',2,0,19,10,'2026-08-06 08:06:05.005504'),(2890,'2026-08-06 08:05:00.000000','/api/workspace/project-invitations',3,0,30,11,'2026-08-06 08:06:05.006691'),(2891,'2026-08-06 08:05:00.000000','/api/account/notifications/unread-count',4,0,38,11,'2026-08-06 08:06:05.007307'),(2892,'2026-08-06 08:05:00.000000','/api/workspace/projects',3,0,60,22,'2026-08-06 08:06:05.007729'),(2893,'2026-08-06 08:05:00.000000','/api/results',1,0,18,18,'2026-08-06 08:06:05.008251'),(2894,'2026-08-06 08:17:00.000000','/api/account/notifications/unread-count',1,0,11,11,'2026-08-06 08:18:05.002472'),(2895,'2026-08-06 08:17:00.000000','/api/workspace/projects',1,0,20,20,'2026-08-06 08:18:05.005469'),(2896,'2026-08-06 08:17:00.000000','/api/public/map/activities',1,0,12,12,'2026-08-06 08:18:05.007985'),(2897,'2026-08-06 08:17:00.000000','/api/workspace/projects/stats',1,0,15,15,'2026-08-06 08:18:05.009898'),(2898,'2026-08-06 08:17:00.000000','/api/public/map/locations',1,0,10,10,'2026-08-06 08:18:05.011341'),(2899,'2026-08-06 08:17:00.000000','/api/workspace/project-invitations',1,0,12,12,'2026-08-06 08:18:05.012552'),(2900,'2026-08-06 08:17:00.000000','/api/account/me',1,0,9,9,'2026-08-06 08:18:05.013457'),(2901,'2026-08-06 08:22:00.000000','/api/public/map/activities',1,0,40,40,'2026-08-06 08:23:05.001000'),(2902,'2026-08-06 08:22:00.000000','/api/account/me',1,0,21,21,'2026-08-06 08:23:05.002113'),(2903,'2026-08-06 08:22:00.000000','/api/public/map/locations',1,0,33,33,'2026-08-06 08:23:05.002763'),(2904,'2026-08-06 08:22:00.000000','/api/account/notifications/unread-count',1,0,22,22,'2026-08-06 08:23:05.003223'),(2905,'2026-08-06 08:23:00.000000','/api/account/me',1,0,13,13,'2026-08-06 08:24:05.002811'),(2906,'2026-08-06 08:23:00.000000','/api/public/map/activities',1,0,21,21,'2026-08-06 08:24:05.005875'),(2907,'2026-08-06 08:23:00.000000','/api/public/map/locations',1,0,24,24,'2026-08-06 08:24:05.007248'),(2908,'2026-08-06 08:23:00.000000','/api/account/notifications/unread-count',1,0,20,20,'2026-08-06 08:24:05.008323'),(2909,'2026-08-06 08:31:00.000000','/api/workspace/projects',3,0,165,92,'2026-08-06 08:32:05.006020'),(2910,'2026-08-06 08:31:00.000000','/api/workspace/projects/{id}/membership-applications',1,0,16,16,'2026-08-06 08:32:05.021317'),(2911,'2026-08-06 08:31:00.000000','/api/locations/{id}/activities',1,0,19,19,'2026-08-06 08:32:05.023014'),(2912,'2026-08-06 08:31:00.000000','/api/account/me',1,0,14,14,'2026-08-06 08:32:05.024401'),(2913,'2026-08-06 08:31:00.000000','/api/workspace/projects/{id}',1,0,41,41,'2026-08-06 08:32:05.026022'),(2914,'2026-08-06 08:31:00.000000','/api/results',1,0,33,33,'2026-08-06 08:32:05.028333'),(2915,'2026-08-06 08:31:00.000000','/api/account/notifications/unread-count',1,0,128,128,'2026-08-06 08:32:05.030277'),(2916,'2026-08-06 08:31:00.000000','/api/locations/{id}',1,0,25,25,'2026-08-06 08:32:05.031731'),(2917,'2026-08-06 08:31:00.000000','/api/workspace/project-invitations',3,0,55,24,'2026-08-06 08:32:05.033006'),(2918,'2026-08-06 08:31:00.000000','/api/locations/{id}/membership',1,0,20,20,'2026-08-06 08:32:05.034236'),(2919,'2026-08-06 08:31:00.000000','/api/workspace/projects/stats',3,0,83,37,'2026-08-06 08:32:05.035472'),(2920,'2026-08-06 08:31:00.000000','/api/account/notifications',1,0,39,39,'2026-08-06 08:32:05.036731'),(2921,'2026-08-06 08:31:00.000000','/api/account/stats',1,0,36,36,'2026-08-06 08:32:05.037867'),(2922,'2026-09-14 19:27:00.000000','/api/locations',1,0,16,16,'2026-09-14 19:28:05.014047'),(2923,'2026-09-14 19:28:00.000000','/api/account/me',1,0,16,16,'2026-09-14 19:29:05.017539'),(2924,'2026-09-14 19:28:00.000000','/api/account/notifications/unread-count',1,0,16,16,'2026-09-14 19:29:05.076217'),(2925,'2026-09-14 19:29:00.000000','/api/workspace/projects/{id}/membership-applications',1,0,35,35,'2026-09-14 19:30:05.002994'),(2926,'2026-09-14 19:29:00.000000','/api/locations/{id}/activities',1,0,41,41,'2026-09-14 19:30:05.007487'),(2927,'2026-09-14 19:29:00.000000','/api/workspace/projects/{id}',1,0,69,69,'2026-09-14 19:30:05.010264'),(2928,'2026-09-14 19:29:00.000000','/api/workspace/projects/{id}/activities',1,0,27,27,'2026-09-14 19:30:05.012553'),(2929,'2026-09-14 19:29:00.000000','/api/locations/{id}/membership',1,0,46,46,'2026-09-14 19:30:05.014272'),(2930,'2026-09-14 19:29:00.000000','/api/account/me',2,0,65,43,'2026-09-14 19:30:05.015770'),(2931,'2026-09-14 19:29:00.000000','/api/workspace/projects/stats',1,0,71,71,'2026-09-14 19:30:05.017194'),(2932,'2026-09-14 19:29:00.000000','/api/account/stats',1,0,86,86,'2026-09-14 19:30:05.018506'),(2933,'2026-09-14 19:29:00.000000','/api/locations',2,0,86,47,'2026-09-14 19:30:05.019735'),(2934,'2026-09-14 19:29:00.000000','/api/public/map/locations',1,0,73,73,'2026-09-14 19:30:05.020966'),(2935,'2026-09-14 19:29:00.000000','/api/workspace/project-invitations',1,0,46,46,'2026-09-14 19:30:05.022348'),(2936,'2026-09-14 19:29:00.000000','/api/account/notifications',1,0,59,59,'2026-09-14 19:30:05.023635'),(2937,'2026-09-14 19:29:00.000000','/api/public/map/activities',1,0,50,50,'2026-09-14 19:30:05.025023'),(2938,'2026-09-14 19:29:00.000000','/api/account/notifications/unread-count',3,0,110,56,'2026-09-14 19:30:05.026376'),(2939,'2026-09-14 19:29:00.000000','/api/auth/login',1,0,375,375,'2026-09-14 19:30:05.027713'),(2940,'2026-09-14 19:29:00.000000','/api/locations/{id}',1,0,33,33,'2026-09-14 19:30:05.029058'),(2941,'2026-09-14 19:29:00.000000','/api/activities',2,0,60,30,'2026-09-14 19:30:05.030329'),(2942,'2026-09-14 19:29:00.000000','/api/results',2,0,73,46,'2026-09-14 19:30:05.031529'),(2943,'2026-09-14 19:29:00.000000','/api/workspace/projects',1,0,138,138,'2026-09-14 19:30:05.032880'),(2944,'2026-09-14 19:30:00.000000','/api/account/notifications/unread-count',2,0,49,27,'2026-09-14 19:31:05.002977'),(2945,'2026-09-14 19:37:00.000000','/api/locations',1,0,1,1,'2026-09-14 19:38:05.004122'),(2946,'2026-09-14 19:38:00.000000','/api/public/map/locations',6,0,72,13,'2026-09-14 19:39:05.003432'),(2947,'2026-09-14 19:38:00.000000','/api/public/map/activities',6,0,64,15,'2026-09-14 19:39:05.007477'),(2948,'2026-09-14 19:38:00.000000','/api/auth/login',1,0,198,198,'2026-09-14 19:39:05.010265'),(2949,'2026-09-14 19:39:00.000000','/api/public/map/activities',6,0,87,17,'2026-09-14 19:40:05.002965'),(2950,'2026-09-14 19:39:00.000000','/api/public/map/locations',6,0,81,17,'2026-09-14 19:40:05.005696'),(2951,'2026-09-15 18:10:00.000000','/api/workspace/projects/{id}',1,0,65,65,'2026-09-15 18:11:05.004696'),(2952,'2026-09-15 18:10:00.000000','/api/workspace/projects/{id}/activities',1,0,25,25,'2026-09-15 18:11:05.011764'),(2953,'2026-09-15 18:10:00.000000','/api/workspace/projects/{id}/membership-applications',1,0,41,41,'2026-09-15 18:11:05.014018'),(2954,'2026-09-15 18:10:00.000000','/api/locations/{id}/activities',2,0,73,45,'2026-09-15 18:11:05.016084'),(2955,'2026-09-15 18:10:00.000000','/api/locations/{id}',2,0,75,45,'2026-09-15 18:11:05.018117'),(2956,'2026-09-15 18:10:00.000000','/api/workspace/projects',1,0,103,103,'2026-09-15 18:11:05.019971'),(2957,'2026-09-15 18:10:00.000000','/api/public/map/activities',1,0,52,52,'2026-09-15 18:11:05.021590'),(2958,'2026-09-15 18:10:00.000000','/api/results',1,0,42,42,'2026-09-15 18:11:05.023221'),(2959,'2026-09-15 18:10:00.000000','/api/auth/login',1,0,438,438,'2026-09-15 18:11:05.025011'),(2960,'2026-09-15 18:10:00.000000','/api/workspace/project-invitations',1,0,35,35,'2026-09-15 18:11:05.026605'),(2961,'2026-09-15 18:10:00.000000','/api/account/me',2,0,83,64,'2026-09-15 18:11:05.028167'),(2962,'2026-09-15 18:10:00.000000','/api/account/notifications/unread-count',3,0,128,82,'2026-09-15 18:11:05.029618'),(2963,'2026-09-15 18:10:00.000000','/api/public/map/locations',1,0,61,61,'2026-09-15 18:11:05.031247'),(2964,'2026-09-15 18:10:00.000000','/api/locations',2,0,79,48,'2026-09-15 18:11:05.033016'),(2965,'2026-09-15 18:10:00.000000','/api/workspace/projects/stats',1,0,48,48,'2026-09-15 18:11:05.034800'),(2966,'2026-09-15 18:10:00.000000','/api/locations/{id}/membership',2,0,79,54,'2026-09-15 18:11:05.036399'),(2967,'2026-09-15 18:11:00.000000','/api/workspace/projects',2,0,106,54,'2026-09-15 18:12:05.002802'),(2968,'2026-09-15 18:11:00.000000','/api/results',1,0,40,40,'2026-09-15 18:12:05.005191'),(2969,'2026-09-15 18:11:00.000000','/api/workspace/project-invitations',2,0,49,27,'2026-09-15 18:12:05.006770'),(2970,'2026-09-15 18:11:00.000000','/api/locations',2,0,67,36,'2026-09-15 18:12:05.008241'),(2971,'2026-09-15 18:11:00.000000','/api/workspace/projects/stats',2,0,90,52,'2026-09-15 18:12:05.009475'),(2972,'2026-09-15 18:12:00.000000','/api/account/notifications/unread-count',3,0,75,25,'2026-09-15 18:13:05.003056'),(2973,'2026-09-15 18:19:00.000000','/api/account/notifications/unread-count',1,0,23,23,'2026-09-15 18:20:05.004706'),(2974,'2026-09-15 18:19:00.000000','/api/account/me',2,0,23,14,'2026-09-15 18:20:05.013486'),(2975,'2026-09-15 18:27:00.000000','/api/account/notifications/unread-count',1,0,14,14,'2026-09-15 18:28:05.003233'),(2976,'2026-09-15 18:27:00.000000','/api/account/me',2,0,22,13,'2026-09-15 18:28:05.005716');
/*!40000 ALTER TABLE `request_metrics` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `security_rate_limits`
--

DROP TABLE IF EXISTS `security_rate_limits`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `security_rate_limits` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `rate_key` varchar(190) NOT NULL,
  `request_count` int NOT NULL,
  `window_started_at` timestamp(6) NOT NULL,
  `locked_until` timestamp(6) NULL DEFAULT NULL,
  `updated_at` timestamp(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_security_rate_limits_rate_key` (`rate_key`),
  KEY `idx_security_rate_limits_locked_until` (`locked_until`),
  KEY `idx_security_rate_limits_updated_at` (`updated_at`)
) ENGINE=InnoDB AUTO_INCREMENT=142 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `security_rate_limits`
--

LOCK TABLES `security_rate_limits` WRITE;
/*!40000 ALTER TABLE `security_rate_limits` DISABLE KEYS */;
INSERT INTO `security_rate_limits` VALUES (140,'login:ip:127.0.0.1',1,'2026-09-14 19:38:18.158702',NULL,'2026-09-14 19:38:18.197373'),(141,'login:email:admin',1,'2026-09-14 19:38:18.196529',NULL,'2026-09-14 19:38:18.204066');
/*!40000 ALTER TABLE `security_rate_limits` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(80) NOT NULL,
  `student_id` varchar(32) DEFAULT NULL,
  `email` varchar(160) NOT NULL,
  `password_hash` varchar(100) NOT NULL,
  `role` varchar(32) NOT NULL,
  `status` varchar(32) NOT NULL,
  `email_verified` tinyint(1) NOT NULL DEFAULT '0',
  `phone` varchar(32) DEFAULT NULL,
  `college` varchar(120) DEFAULT NULL,
  `grade_label` varchar(40) DEFAULT NULL,
  `avatar_color` varchar(16) DEFAULT NULL,
  `bio` varchar(500) DEFAULT NULL,
  `joined_at` date NOT NULL,
  `created_at` timestamp(6) NOT NULL,
  `updated_at` timestamp(6) NOT NULL,
  `avatar_url` varchar(200) DEFAULT NULL,
  `status_reason` varchar(200) DEFAULT NULL,
  `status_changed_at` timestamp(6) NULL DEFAULT NULL,
  `status_changed_by` bigint DEFAULT NULL,
  `profile_setup_token_hash` varchar(100) DEFAULT NULL,
  `profile_setup_expires_at` timestamp(6) NULL DEFAULT NULL,
  `profile_setup_completed_at` timestamp(6) NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_email` (`email`),
  UNIQUE KEY `uk_users_student_id` (`student_id`),
  KEY `idx_users_role_status` (`role`,`status`),
  KEY `idx_users_status_changed_by` (`status_changed_by`)
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (1,'平台管理员',NULL,'admin','$2a$10$PrARPX66f8JoG5FAjX9Y7.zvcAP8UNeZnpkS4W9wL6nKUGjyxluPq','SUPERADMIN','ACTIVE',1,NULL,'软件学院',NULL,NULL,NULL,'2026-07-10','2026-07-09 21:52:30.556663','2026-07-26 03:59:06.422015','/uploads/avatars/1-6c9ac0a877903b607f23b3df8033e577.png',NULL,NULL,NULL,NULL,NULL,NULL),(14,'黄俊艺','524031910360','accelerators@sjtu.edu.cn','$2a$10$E2CemkdWJUJKyyv87E0JzuqjnGbIY7/Od6vRUKh7Ik6jsnLSgTJXe','STUDENT','ACTIVE',1,'15386428521','计算机学院','大二',NULL,NULL,'2026-07-12','2026-07-12 04:26:53.328363','2026-07-12 06:17:26.329604','/uploads/avatars/14-0afa0e8990eb9c4aa9548920579d0f8f.png',NULL,NULL,NULL,NULL,NULL,NULL),(15,'邱比恒','524031910377','qqqqbbhh@sjtu.edu.cn','$2a$10$Wn2ptOXWzT.6y2/UOnGO.upg3oPEXRqatFl6IjWrneT/w6C3sdip.','STUDENT','ACTIVE',1,'15207183642','集成电路学院','本科二年级',NULL,NULL,'2026-08-03','2026-08-03 07:16:06.719234','2026-08-03 07:25:05.013553',NULL,NULL,NULL,NULL,NULL,NULL,NULL);
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `visit_stats`
--

DROP TABLE IF EXISTS `visit_stats`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `visit_stats` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `stat_date` date NOT NULL,
  `visits` bigint NOT NULL,
  `created_at` timestamp(6) NOT NULL,
  `updated_at` timestamp(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_visit_stats_date` (`stat_date`)
) ENGINE=InnoDB AUTO_INCREMENT=14 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `visit_stats`
--

LOCK TABLES `visit_stats` WRITE;
/*!40000 ALTER TABLE `visit_stats` DISABLE KEYS */;
INSERT INTO `visit_stats` VALUES (6,'2026-08-02',547,'2026-08-02 00:26:05.009244','2026-08-02 07:58:05.003748'),(7,'2026-08-03',417,'2026-08-02 08:08:05.002499','2026-08-03 08:00:05.006280'),(8,'2026-08-04',29,'2026-08-03 08:04:05.004619','2026-08-03 08:28:05.002651'),(9,'2026-08-05',1182,'2026-08-05 00:10:05.055125','2026-08-05 07:44:05.005545'),(10,'2026-08-06',210,'2026-08-06 04:18:05.060028','2026-08-06 08:00:05.010709'),(11,'2026-08-07',68,'2026-08-06 08:01:05.008090','2026-08-06 08:32:05.046651'),(12,'2026-09-15',56,'2026-09-14 19:28:05.091025','2026-09-14 19:40:05.009817'),(13,'2026-09-16',41,'2026-09-15 18:11:05.049355','2026-09-15 18:28:05.009717');
/*!40000 ALTER TABLE `visit_stats` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping events for database 'social_practice'
--

--
-- Dumping routines for database 'social_practice'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-09-17 13:55:30
