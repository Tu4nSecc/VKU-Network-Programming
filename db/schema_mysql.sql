-- db/schema_mysql.sql
-- MySQL 8+ schema for the chat application. All timestamps are UTC.
-- Ensure the database/session has: SET time_zone = '+00:00';
CREATE TABLE IF NOT EXISTS users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(191) UNIQUE NOT NULL,
  display_name VARCHAR(255),
  avatar_url VARCHAR(512),
  password_hash VARCHAR(255) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  last_seen_at TIMESTAMP NULL DEFAULT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS conversations (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  type ENUM('dm','group') NOT NULL,
  title VARCHAR(255),
  created_by BIGINT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  last_message_id BIGINT NULL,
  CONSTRAINT fk_conversations_created_by FOREIGN KEY (created_by) REFERENCES users(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS conversation_members (
  conversation_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  role VARCHAR(32) NOT NULL DEFAULT 'member',
  joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  muted_until TIMESTAMP NULL DEFAULT NULL,
  last_read_message_id BIGINT NULL,
  PRIMARY KEY (conversation_id, user_id),
  CONSTRAINT fk_conv_members_conv FOREIGN KEY (conversation_id) REFERENCES conversations(id) ON DELETE CASCADE,
  CONSTRAINT fk_conv_members_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS messages (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  conversation_id BIGINT NOT NULL,
  sender_id BIGINT NULL,
  content_text MEDIUMTEXT NULL,
  content_type VARCHAR(32) NOT NULL DEFAULT 'text',
  reply_to_message_id BIGINT NULL,
  edited_at TIMESTAMP NULL DEFAULT NULL,
  deleted_at TIMESTAMP NULL DEFAULT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_messages_conv FOREIGN KEY (conversation_id) REFERENCES conversations(id) ON DELETE CASCADE,
  CONSTRAINT fk_messages_sender FOREIGN KEY (sender_id) REFERENCES users(id),
  CONSTRAINT fk_messages_reply FOREIGN KEY (reply_to_message_id) REFERENCES messages(id)
) ENGINE=InnoDB;

CREATE INDEX idx_messages_conv_created_at_desc ON messages(conversation_id, created_at DESC);
CREATE INDEX idx_messages_conv_id_desc ON messages(conversation_id, id);

CREATE TABLE IF NOT EXISTS message_receipts (
  message_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  delivered_at TIMESTAMP NULL DEFAULT NULL,
  read_at TIMESTAMP NULL DEFAULT NULL,
  PRIMARY KEY (message_id, user_id),
  CONSTRAINT fk_receipts_msg FOREIGN KEY (message_id) REFERENCES messages(id) ON DELETE CASCADE,
  CONSTRAINT fk_receipts_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS attachments (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  message_id BIGINT NOT NULL,
  storage_key VARCHAR(512) NOT NULL,
  file_name VARCHAR(255),
  mime_type VARCHAR(127),
  size_bytes BIGINT,
  width INT,
  height INT,
  CONSTRAINT fk_attachments_msg FOREIGN KEY (message_id) REFERENCES messages(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX idx_conv_members_user ON conversation_members(user_id);
