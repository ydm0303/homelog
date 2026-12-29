-- ============================================================================
-- 家记 V5：浏览器 Web Push 订阅表（(user_id, endpoint) 唯一，支持多设备订阅）
-- ============================================================================

CREATE TABLE IF NOT EXISTS `homelog_push_subscription` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id`     BIGINT       NOT NULL COMMENT '订阅所属用户ID',
    `endpoint`    VARCHAR(512) NOT NULL COMMENT '推送服务端签发的订阅 endpoint（全局唯一标识一个订阅）',
    `p256dh`      VARCHAR(255) NOT NULL COMMENT '订阅端 ECDH 公钥 keys.p256dh（base64url）',
    `auth`        VARCHAR(255) NOT NULL COMMENT '订阅端鉴权密钥 keys.auth（base64url）',
    `platform`    VARCHAR(20)  DEFAULT NULL COMMENT '来源平台：ios/android/desktop，仅用于展示与排查',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_endpoint` (`user_id`, `endpoint`),
    KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='浏览器 Web Push 订阅表';

