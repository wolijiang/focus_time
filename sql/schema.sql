-- FocusTime 初始化脚本
-- 执行方式: mysql -u root -p < sql/schema.sql

CREATE DATABASE IF NOT EXISTS `focus_time`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `focus_time`;

-- 用户表
CREATE TABLE IF NOT EXISTS `user` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `email`         VARCHAR(254)    NOT NULL COMMENT '邮箱（统一转小写存储）',
    `password_hash` VARCHAR(100)    NOT NULL COMMENT 'BCrypt 哈希，60 字符，留余量',
    `nickname`      VARCHAR(50)     NOT NULL DEFAULT '' COMMENT '昵称',
    `status`        TINYINT         NOT NULL DEFAULT 1 COMMENT '1=正常 0=禁用',
    `last_login_at` DATETIME        NULL COMMENT '最近登录时间',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP
                                    ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_email` (`email`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '用户表';

-- 邮箱验证码表
CREATE TABLE IF NOT EXISTS `email_verification_code` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `email`       VARCHAR(254)    NOT NULL COMMENT '目标邮箱（小写）',
    `scene`       VARCHAR(20)     NOT NULL COMMENT '场景: REGISTER / RESET_PWD',
    `code_hash`   VARCHAR(100)    NOT NULL COMMENT '验证码哈希（BCrypt）',
    `expires_at`  DATETIME        NOT NULL COMMENT '过期时间（发送后 5 分钟）',
    `used`        TINYINT         NOT NULL DEFAULT 0 COMMENT '0=未使用 1=已使用',
    `attempts`    INT             NOT NULL DEFAULT 0 COMMENT '已尝试错误次数',
    `ip`          VARCHAR(45)     NULL COMMENT '请求方 IP，用于风控',
    `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_email_scene_created` (`email`, `scene`, `created_at`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '邮箱验证码';

-- 刷新令牌表
CREATE TABLE IF NOT EXISTS `refresh_token` (
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `user_id`    BIGINT UNSIGNED NOT NULL,
    `token_hash` CHAR(64)        NOT NULL COMMENT '随机令牌的 SHA-256',
    `expires_at` DATETIME        NOT NULL,
    `revoked`    TINYINT         NOT NULL DEFAULT 0,
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_token_hash` (`token_hash`),
    KEY `idx_user` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '刷新令牌';