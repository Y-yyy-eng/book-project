USE `y`;

CREATE TABLE IF NOT EXISTS `cart_item` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     INT             NOT NULL COMMENT '用户ID',
    `book_id`     BIGINT UNSIGNED NOT NULL COMMENT '图书ID',
    `qty`         INT             NOT NULL DEFAULT 1 COMMENT '数量',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    -- 同一用户同一本书只有一行，这是 ON DUPLICATE KEY 原子累加的前提
    UNIQUE KEY `uk_cart_user_book` (`user_id`, `book_id`),
    KEY `idx_cart_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='购物车';
