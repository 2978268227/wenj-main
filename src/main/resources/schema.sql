CREATE DATABASE IF NOT EXISTS file_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE file_db;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL UNIQUE,
    password_hash VARCHAR(120) NOT NULL,
    nickname VARCHAR(80) NOT NULL,
    role VARCHAR(16) NOT NULL,
    storage_limit_bytes BIGINT NOT NULL,
    created_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS folders (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(160) NOT NULL,
    parent_id BIGINT NULL,
    owner_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL,
    CONSTRAINT fk_folders_parent FOREIGN KEY (parent_id) REFERENCES folders(id),
    CONSTRAINT fk_folders_owner FOREIGN KEY (owner_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS files (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    original_name VARCHAR(255) NOT NULL,
    save_path VARCHAR(500) NOT NULL,
    size_bytes BIGINT NOT NULL,
    content_type VARCHAR(120),
    owner_id BIGINT NOT NULL,
    folder_id BIGINT NULL,
    deleted BIT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT fk_files_owner FOREIGN KEY (owner_id) REFERENCES users(id),
    CONSTRAINT fk_files_folder FOREIGN KEY (folder_id) REFERENCES folders(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS file_shares (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    file_id BIGINT NOT NULL,
    owner_id BIGINT NOT NULL,
    share_token VARCHAR(64) NOT NULL UNIQUE,
    extraction_code VARCHAR(32) NOT NULL,
    expire_time DATETIME NOT NULL,
    active BIT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL,
    CONSTRAINT fk_file_shares_file FOREIGN KEY (file_id) REFERENCES files(id),
    CONSTRAINT fk_file_shares_owner FOREIGN KEY (owner_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
