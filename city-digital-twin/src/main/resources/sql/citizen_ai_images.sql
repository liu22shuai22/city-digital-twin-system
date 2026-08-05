-- 市民 AI 生图记录（文生图 / 基于街拍的图生图）
CREATE TABLE IF NOT EXISTS citizen_ai_images (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    source_photo_id BIGINT NULL COMMENT '基于哪张街拍做图生图，可空',
    prompt VARCHAR(512) NOT NULL COMMENT '用户原始描述',
    enhanced_prompt VARCHAR(1024) NULL COMMENT '增强后的提示词',
    image_url VARCHAR(512) NOT NULL COMMENT '本机持久化访问路径',
    model VARCHAR(128) NULL,
    mode VARCHAR(20) NOT NULL DEFAULT 'txt2img' COMMENT 'txt2img / img2img',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_ai_img_user (user_id),
    INDEX idx_ai_img_photo (source_photo_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='市民AI生成街景图';
