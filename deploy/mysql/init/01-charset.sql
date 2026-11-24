-- MySQL 8 初始化：确保数据库与连接使用 utf8mb4。
-- docker-entrypoint-initdb.d 只在数据卷首次初始化时执行。
-- 库名与 docker-compose.yml 中 MYSQL_DATABASE 保持一致（sockbrand）。

ALTER DATABASE `sockbrand`
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

SET NAMES utf8mb4;
