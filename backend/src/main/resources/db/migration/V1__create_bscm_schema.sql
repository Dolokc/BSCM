CREATE TABLE `users` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `nickname` VARCHAR(64) NOT NULL,
    `account` VARCHAR(64) NOT NULL,
    `password` VARCHAR(255) NOT NULL,
    `avatar` VARCHAR(512) NULL,
    `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `phone` VARCHAR(64) NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_users_account` (`account`),
    UNIQUE KEY `uk_users_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `foods` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(64) NOT NULL,
    `introduction` VARCHAR(1000) NULL,
    `status` TINYINT NOT NULL DEFAULT 1,
    PRIMARY KEY (`id`),
    KEY `idx_barbers_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `drinks` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(64) NULL,
    `introduction` VARCHAR(1000) NULL,
    `status` TINYINT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `shops` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `amap_id` VARCHAR(128) NULL,
    `name` VARCHAR(128) NOT NULL,
    `type` VARCHAR(255) NULL,
    `category` VARCHAR(64) NULL,
    `typecode` VARCHAR(64) NULL,
    `address` VARCHAR(512) NULL,
    `province` VARCHAR(64) NULL,
    `city` VARCHAR(64) NULL,
    `district` VARCHAR(64) NULL,
    `longitude` VARCHAR(32) NULL,
    `latitude` VARCHAR(32) NULL,
    `telephone` VARCHAR(128) NULL,
    `business_area` VARCHAR(128) NULL,
    `navigation_longitude` VARCHAR(32) NULL,
    `navigation_latitude` VARCHAR(32) NULL,
    `cover_image` LONGTEXT NULL,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_shops_amap_id` (`amap_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `shop_food_drink` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `shop_id` BIGINT NOT NULL,
    `food_id` BIGINT NULL,
    `drink_id` BIGINT NULL,
    `barber_id` BIGINT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_shop_barber` (`shop_id`, `barber_id`),
    UNIQUE KEY `uk_shop_barbers_barber` (`barber_id`),
    KEY `fk_shop_food_drink_food` (`food_id`),
    KEY `fk_shop_food_drink_drink` (`drink_id`),
    CONSTRAINT `fk_shop_barbers_shop`
        FOREIGN KEY (`shop_id`) REFERENCES `shops` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_shop_food_drink_drink`
        FOREIGN KEY (`drink_id`) REFERENCES `drinks` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_shop_food_drink_food`
        FOREIGN KEY (`food_id`) REFERENCES `foods` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `articles` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `food_id` BIGINT NULL,
    `drink_id` BIGINT NULL,
    `barber_id` BIGINT NULL,
    `title` VARCHAR(200) NOT NULL,
    `content` LONGTEXT NOT NULL,
    `published_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `status` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_articles_user_time` (`user_id`, `published_at`),
    KEY `idx_articles_barber_time` (`barber_id`, `published_at`),
    KEY `fk_articles_food` (`food_id`),
    KEY `fk_articles_drink` (`drink_id`),
    CONSTRAINT `fk_articles_drink`
        FOREIGN KEY (`drink_id`) REFERENCES `drinks` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_articles_food`
        FOREIGN KEY (`food_id`) REFERENCES `foods` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_articles_user`
        FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `article_images` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `article_id` BIGINT NOT NULL,
    `image_url` LONGTEXT NOT NULL,
    `sort_order` INT UNSIGNED NOT NULL DEFAULT 0,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_article_images_order` (`article_id`, `sort_order`),
    KEY `idx_article_images_article` (`article_id`),
    CONSTRAINT `fk_article_images_article`
        FOREIGN KEY (`article_id`) REFERENCES `articles` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `comments` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `article_id` BIGINT NOT NULL,
    `user_id` BIGINT NOT NULL,
    `parent_id` BIGINT NULL,
    `content` VARCHAR(2000) NOT NULL,
    `published_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `status` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_article_comments_id_article` (`id`, `article_id`),
    KEY `idx_article_comments_article_time` (`article_id`, `status`, `published_at`),
    KEY `idx_article_comments_user` (`user_id`),
    KEY `fk_article_comments_parent_same_article` (`parent_id`, `article_id`),
    CONSTRAINT `fk_article_comments_article`
        FOREIGN KEY (`article_id`) REFERENCES `articles` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_article_comments_parent_same_article`
        FOREIGN KEY (`parent_id`, `article_id`)
        REFERENCES `comments` (`id`, `article_id`) ON DELETE CASCADE,
    CONSTRAINT `fk_article_comments_user`
        FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `user_shop_favorites` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `shop_id` BIGINT NOT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_shop_favorite` (`user_id`, `shop_id`),
    KEY `idx_favorite_shop` (`shop_id`),
    CONSTRAINT `fk_favorite_shop`
        FOREIGN KEY (`shop_id`) REFERENCES `shops` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_favorite_user`
        FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
