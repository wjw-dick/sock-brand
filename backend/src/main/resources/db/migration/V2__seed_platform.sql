-- =====================================================================
-- V2 平台初始数据
-- =====================================================================
INSERT INTO platform_plan (plan_name, price_monthly, period, seat_limit, spu_limit, mp_account_limit, storage_quota_gb, sms_quota, api_quota, trial_days, sort, status, remark, created_at, updated_at)
VALUES ('基础版', 1999.00, 'MONTH', 10, 500, 3, 30, 5000, 300000, 14, 1, 'active', '适合单品牌起步', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO platform_plan (plan_name, price_monthly, period, seat_limit, spu_limit, mp_account_limit, storage_quota_gb, sms_quota, api_quota, trial_days, sort, status, remark, created_at, updated_at)
VALUES ('专业版', 4999.00, 'MONTH', 30, 3000, 8, 100, 20000, 1200000, 14, 2, 'active', '零售 + 批发 + 代发全渠道', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO platform_plan (plan_name, price_monthly, period, seat_limit, spu_limit, mp_account_limit, storage_quota_gb, sms_quota, api_quota, trial_days, sort, status, remark, created_at, updated_at)
VALUES ('旗舰版', 9999.00, 'MONTH', 80, 10000, 20, 300, 60000, 5000000, 30, 3, 'active', '多品牌矩阵与 OEM 协同', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO platform_user (username, password, nickname, role_code, phone, email, status, created_at, updated_at)
VALUES ('admin', 'INIT', '平台超管', 'PLATFORM_SUPER', '13800000001', 'admin@sockbrand.com', 'active', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO platform_user (username, password, nickname, role_code, phone, email, status, created_at, updated_at)
VALUES ('ops', 'INIT', '平台运营', 'PLATFORM_OPS', '13800000002', 'ops@sockbrand.com', 'active', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO platform_user (username, password, nickname, role_code, phone, email, status, created_at, updated_at)
VALUES ('finance', 'INIT', '平台财务', 'PLATFORM_FINANCE', '13800000003', 'finance@sockbrand.com', 'active', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO platform_announcement (title, content, target_type, status, publish_at, read_count, created_at, updated_at)
VALUES ('袜业品牌 SaaS 平台 V1.0 上线', '平台已完成多租户底盘、商品 SKU 矩阵、三渠道库存与公众号运营模块初始化。请各租户完成资质材料与标识要素录入后再上架商品。', 'ALL', 'PUBLISHED', CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO platform_announcement (title, content, target_type, status, publish_at, read_count, created_at, updated_at)
VALUES ('纺织品标识合规提醒（GB 5296.4 / GB 18401）', '自本月起，商品上架前必须完整填写制造者名称与地址、产品名称、号型规格、纤维含量（合计 100%）、维护方法、执行标准、安全类别与质量等级；婴童袜执行 GB 31701 且安全类别须为 A 类。', 'ALL', 'PUBLISHED', CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
