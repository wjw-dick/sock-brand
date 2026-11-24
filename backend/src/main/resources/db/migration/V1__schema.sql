-- =====================================================================
-- 袜业品牌SaaS平台 V1.0 数据库结构
-- 多租户共享库 + tenant_id 行级隔离；平台表以 platform_ 前缀独立
-- 兼容 MySQL 8 与 H2（MODE=MySQL）
-- =====================================================================

-- ------------------------- 平台侧 -------------------------
CREATE TABLE IF NOT EXISTS platform_plan (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  plan_name VARCHAR(100) NOT NULL,
  price_monthly DECIMAL(12,2) NOT NULL DEFAULT 0,
  period VARCHAR(20) DEFAULT 'MONTH',
  seat_limit INT NOT NULL DEFAULT 10,
  spu_limit INT NOT NULL DEFAULT 1000,
  mp_account_limit INT NOT NULL DEFAULT 5,
  storage_quota_gb INT NOT NULL DEFAULT 50,
  sms_quota INT NOT NULL DEFAULT 10000,
  api_quota INT NOT NULL DEFAULT 1000000,
  trial_days INT NOT NULL DEFAULT 14,
  sort INT DEFAULT 0,
  status VARCHAR(20) NOT NULL DEFAULT 'active',
  remark VARCHAR(500),
  created_at DATETIME,
  updated_at DATETIME
);

CREATE TABLE IF NOT EXISTS platform_tenant (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_code VARCHAR(50) NOT NULL,
  tenant_name VARCHAR(100) NOT NULL,
  industry VARCHAR(50),
  contact_name VARCHAR(50),
  contact_phone VARCHAR(300),
  plan_id BIGINT,
  status VARCHAR(20) NOT NULL DEFAULT 'active',
  trial_end_at DATETIME,
  expire_at DATETIME,
  seat_limit INT NOT NULL DEFAULT 10,
  spu_limit INT NOT NULL DEFAULT 1000,
  mp_account_limit INT NOT NULL DEFAULT 5,
  storage_quota_gb INT NOT NULL DEFAULT 50,
  sms_quota INT NOT NULL DEFAULT 10000,
  api_quota INT NOT NULL DEFAULT 1000000,
  remark VARCHAR(500),
  created_at DATETIME,
  updated_at DATETIME,
  CONSTRAINT uk_tenant_code UNIQUE (tenant_code)
);

CREATE TABLE IF NOT EXISTS platform_quota_usage (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  seats_used INT DEFAULT 0,
  spu_used INT DEFAULT 0,
  mp_used INT DEFAULT 0,
  storage_used_mb DECIMAL(14,2) DEFAULT 0,
  sms_used INT DEFAULT 0,
  api_used BIGINT DEFAULT 0,
  stat_date DATE NOT NULL,
  created_at DATETIME,
  updated_at DATETIME,
  CONSTRAINT uk_quota_tenant_date UNIQUE (tenant_id, stat_date)
);

CREATE TABLE IF NOT EXISTS platform_bill (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  bill_no VARCHAR(50) NOT NULL,
  tenant_id BIGINT NOT NULL,
  period VARCHAR(20) NOT NULL,
  item VARCHAR(120) NOT NULL,
  quantity DECIMAL(12,2) DEFAULT 0,
  unit_price DECIMAL(12,2) DEFAULT 0,
  amount DECIMAL(12,2) DEFAULT 0,
  status VARCHAR(20) NOT NULL DEFAULT 'UNPAID',
  due_date DATE,
  paid_at DATETIME,
  remark VARCHAR(500),
  created_at DATETIME,
  updated_at DATETIME,
  CONSTRAINT uk_bill_no UNIQUE (bill_no)
);

CREATE TABLE IF NOT EXISTS platform_audit (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  operator_id BIGINT,
  operator_name VARCHAR(50),
  action VARCHAR(120),
  target VARCHAR(500),
  result VARCHAR(20),
  detail VARCHAR(1000),
  ip VARCHAR(64),
  user_agent VARCHAR(300),
  tenant_id BIGINT,
  created_at DATETIME,
  updated_at DATETIME
);

CREATE TABLE IF NOT EXISTS platform_announcement (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(200) NOT NULL,
  content TEXT,
  target_type VARCHAR(20) DEFAULT 'ALL',
  target_ids VARCHAR(500),
  status VARCHAR(20) DEFAULT 'DRAFT',
  publish_at DATETIME,
  read_count INT DEFAULT 0,
  created_at DATETIME,
  updated_at DATETIME
);

CREATE TABLE IF NOT EXISTS platform_announcement_read (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  announcement_id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  user_id BIGINT,
  read_at DATETIME,
  created_at DATETIME,
  updated_at DATETIME
);

CREATE TABLE IF NOT EXISTS platform_user (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL,
  password VARCHAR(120) NOT NULL,
  nickname VARCHAR(50),
  role_code VARCHAR(30) NOT NULL DEFAULT 'PLATFORM_OPS',
  phone VARCHAR(300),
  email VARCHAR(100),
  status VARCHAR(20) DEFAULT 'active',
  last_login_at DATETIME,
  created_at DATETIME,
  updated_at DATETIME,
  CONSTRAINT uk_platform_username UNIQUE (username)
);

-- ------------------------- 租户系统 -------------------------
CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  username VARCHAR(50) NOT NULL,
  password VARCHAR(120) NOT NULL,
  nickname VARCHAR(50),
  phone VARCHAR(200),
  email VARCHAR(100),
  avatar VARCHAR(500),
  user_type VARCHAR(20) NOT NULL DEFAULT 'TENANT',
  relation_id BIGINT,
  warehouse_id BIGINT,
  status VARCHAR(20) NOT NULL DEFAULT 'active',
  last_login_at DATETIME,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_sys_user_username UNIQUE (tenant_id, username)
);

CREATE TABLE IF NOT EXISTS sys_role (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  role_code VARCHAR(50) NOT NULL,
  role_name VARCHAR(50) NOT NULL,
  description VARCHAR(200),
  data_scope VARCHAR(20) DEFAULT 'ALL',
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_sys_role_code UNIQUE (tenant_id, role_code)
);

CREATE TABLE IF NOT EXISTS sys_user_role (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS sys_menu (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  end_type VARCHAR(20) NOT NULL DEFAULT 'PC_ADMIN',
  parent_id BIGINT DEFAULT 0,
  menu_name VARCHAR(60) NOT NULL,
  menu_name_en VARCHAR(60),
  path VARCHAR(200),
  icon VARCHAR(60),
  sort INT DEFAULT 0,
  visible TINYINT DEFAULT 1,
  menu_type VARCHAR(20) DEFAULT 'MENU',
  perm_code VARCHAR(100),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS sys_param (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  param_group VARCHAR(50) NOT NULL,
  param_key VARCHAR(80) NOT NULL,
  param_value TEXT,
  value_type VARCHAR(20) DEFAULT 'STRING',
  remark VARCHAR(300),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_sys_param_key UNIQUE (tenant_id, param_key)
);

CREATE TABLE IF NOT EXISTS sys_audit_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  user_id BIGINT,
  username VARCHAR(50),
  module VARCHAR(60),
  action VARCHAR(60),
  target VARCHAR(500),
  result VARCHAR(20),
  detail VARCHAR(1000),
  ip VARCHAR(64),
  user_agent VARCHAR(300),
  cost_ms BIGINT,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS sys_storage_config (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  driver VARCHAR(20) NOT NULL DEFAULT 'local',
  config_json TEXT,
  status VARCHAR(20) DEFAULT 'active',
  last_test_at DATETIME,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_storage_tenant UNIQUE (tenant_id)
);

CREATE TABLE IF NOT EXISTS sys_storage_file (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  driver VARCHAR(20),
  path VARCHAR(500),
  url VARCHAR(1000),
  size_bytes BIGINT DEFAULT 0,
  content_type VARCHAR(120),
  biz_type VARCHAR(50),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS sys_msg_config (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  channel VARCHAR(40) NOT NULL,
  enabled TINYINT DEFAULT 0,
  config_json TEXT,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_msg_channel UNIQUE (tenant_id, channel)
);

CREATE TABLE IF NOT EXISTS sys_msg_template (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  node VARCHAR(60) NOT NULL,
  channel VARCHAR(40) NOT NULL,
  template_id VARCHAR(120),
  field_mapping VARCHAR(1000),
  title VARCHAR(120),
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS sys_sso_config (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  enabled TINYINT DEFAULT 0,
  protocol VARCHAR(20) DEFAULT 'OIDC',
  root_url VARCHAR(300),
  service_url VARCHAR(300),
  client_id VARCHAR(120),
  client_secret VARCHAR(300),
  account_mapping TEXT,
  updated_at DATETIME,
  created_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_sso_tenant UNIQUE (tenant_id)
);

CREATE TABLE IF NOT EXISTS sys_language (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  lang_code VARCHAR(20) NOT NULL,
  lang_name VARCHAR(50) NOT NULL,
  enabled TINYINT DEFAULT 1,
  is_default TINYINT DEFAULT 0,
  sort INT DEFAULT 0,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_lang_code UNIQUE (tenant_id, lang_code)
);

CREATE TABLE IF NOT EXISTS sys_entry (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  entry_type VARCHAR(30) NOT NULL,
  name VARCHAR(80) NOT NULL,
  url VARCHAR(1000),
  qr_url VARCHAR(1000),
  status VARCHAR(20) DEFAULT 'active',
  expire_at DATETIME,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

-- ------------------------- 商品中心 -------------------------
CREATE TABLE IF NOT EXISTS pd_category (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  parent_id BIGINT DEFAULT 0,
  name VARCHAR(60) NOT NULL,
  name_en VARCHAR(60),
  icon VARCHAR(500),
  sort INT DEFAULT 0,
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS pd_series (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  name VARCHAR(60) NOT NULL,
  name_en VARCHAR(60),
  description VARCHAR(300),
  sort INT DEFAULT 0,
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS pd_color (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  color_code VARCHAR(30) NOT NULL,
  color_name VARCHAR(50) NOT NULL,
  color_name_en VARCHAR(50),
  rgb VARCHAR(20),
  image_url VARCHAR(1000),
  sort INT DEFAULT 0,
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_color_code UNIQUE (tenant_id, color_code)
);

CREATE TABLE IF NOT EXISTS pd_size (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  size_code VARCHAR(30) NOT NULL,
  size_name VARCHAR(50) NOT NULL,
  size_type VARCHAR(20) DEFAULT 'ADULT',
  foot_min DECIMAL(6,2),
  foot_max DECIMAL(6,2),
  shoe_min INT,
  shoe_max INT,
  age_min_month INT,
  age_max_month INT,
  sort INT DEFAULT 0,
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_size_code UNIQUE (tenant_id, size_code)
);

CREATE TABLE IF NOT EXISTS pd_spu (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  spu_no VARCHAR(50) NOT NULL,
  name VARCHAR(200) NOT NULL,
  name_en VARCHAR(200),
  category_id BIGINT,
  series_id BIGINT,
  needle_count VARCHAR(20),
  craft VARCHAR(300),
  material VARCHAR(300),
  thickness VARCHAR(20),
  season VARCHAR(50),
  scene VARCHAR(50),
  origin VARCHAR(100),
  manufacturer VARCHAR(200),
  manufacturer_addr VARCHAR(300),
  brand VARCHAR(100),
  spec VARCHAR(100),
  description TEXT,
  description_en TEXT,
  safety_category VARCHAR(2),
  exec_standard VARCHAR(100),
  quality_grade VARCHAR(50),
  care_method VARCHAR(300),
  has_cert_report TINYINT DEFAULT 0,
  cert_report_no VARCHAR(120),
  cert_org VARCHAR(120),
  baby_months INT,
  price_low DECIMAL(12,2),
  status VARCHAR(20) DEFAULT 'DRAFT',
  listed_at DATETIME,
  sort INT DEFAULT 0,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_spu_no UNIQUE (tenant_id, spu_no)
);

CREATE TABLE IF NOT EXISTS pd_spu_fiber (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  spu_id BIGINT NOT NULL,
  fiber_name VARCHAR(50) NOT NULL,
  percent DECIMAL(5,2) NOT NULL,
  sort INT DEFAULT 0,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS pd_sku (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  spu_id BIGINT NOT NULL,
  sku_code VARCHAR(80) NOT NULL,
  barcode VARCHAR(30),
  color_id BIGINT,
  size_id BIGINT,
  retail_price DECIMAL(12,2) DEFAULT 0,
  member_price DECIMAL(12,2) DEFAULT 0,
  agent_price DECIMAL(12,2) DEFAULT 0,
  cost_price DECIMAL(12,2) DEFAULT 0,
  min_price DECIMAL(12,2) DEFAULT 0,
  image_url VARCHAR(1000),
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_sku_code UNIQUE (tenant_id, sku_code),
  CONSTRAINT uk_sku_barcode UNIQUE (tenant_id, barcode)
);

CREATE TABLE IF NOT EXISTS pd_wholesale_price (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  spu_id BIGINT NOT NULL,
  min_qty INT NOT NULL,
  max_qty INT,
  price DECIMAL(12,2) NOT NULL,
  sort INT DEFAULT 0,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS pd_spu_image (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  spu_id BIGINT NOT NULL,
  color_id BIGINT,
  image_type VARCHAR(20) DEFAULT 'MAIN',
  url VARCHAR(1000) NOT NULL,
  sort INT DEFAULT 0,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS pd_bom (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  set_sku_id BIGINT NOT NULL,
  item_sku_id BIGINT NOT NULL,
  qty INT NOT NULL DEFAULT 1,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS pd_inquiry (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  inquiry_no VARCHAR(50),
  type VARCHAR(20) DEFAULT 'OEM',
  contact_name VARCHAR(50),
  phone VARCHAR(200),
  company VARCHAR(120),
  email VARCHAR(120),
  requirement TEXT,
  status VARCHAR(20) DEFAULT 'NEW',
  source VARCHAR(30) DEFAULT 'PORTAL',
  follow_remark VARCHAR(1000),
  assignee VARCHAR(50),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS pd_quote (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  inquiry_id BIGINT NOT NULL,
  quote_no VARCHAR(50),
  amount DECIMAL(12,2),
  detail TEXT,
  valid_days INT DEFAULT 30,
  status VARCHAR(20) DEFAULT 'SENT',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS pd_sample (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  inquiry_id BIGINT NOT NULL,
  sample_no VARCHAR(50),
  status VARCHAR(20) DEFAULT 'PLANNED',
  feedback VARCHAR(500),
  sent_at DATETIME,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

-- ------------------------- 库存中心 -------------------------
CREATE TABLE IF NOT EXISTS inv_warehouse (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  code VARCHAR(30) NOT NULL,
  name VARCHAR(80) NOT NULL,
  type VARCHAR(20) DEFAULT 'FINISHED',
  address VARCHAR(300),
  manager VARCHAR(50),
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_wh_code UNIQUE (tenant_id, code)
);

CREATE TABLE IF NOT EXISTS inv_stock (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  sku_id BIGINT NOT NULL,
  warehouse_id BIGINT NOT NULL,
  batch_no VARCHAR(50) NOT NULL,
  color_batch VARCHAR(50),
  physical_qty INT DEFAULT 0,
  locked_qty INT DEFAULT 0,
  in_transit_qty INT DEFAULT 0,
  safety_qty INT DEFAULT 0,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_stock_batch UNIQUE (tenant_id, sku_id, warehouse_id, batch_no)
);

CREATE TABLE IF NOT EXISTS inv_channel_alloc (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  sku_id BIGINT NOT NULL,
  channel VARCHAR(20) NOT NULL,
  ratio DECIMAL(5,2) DEFAULT 100,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_alloc_sku_channel UNIQUE (tenant_id, sku_id, channel)
);

CREATE TABLE IF NOT EXISTS inv_lock (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  sku_id BIGINT NOT NULL,
  warehouse_id BIGINT,
  batch_no VARCHAR(50),
  channel VARCHAR(20),
  qty INT NOT NULL,
  biz_no VARCHAR(50),
  status VARCHAR(20) DEFAULT 'LOCKED',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS inv_txn (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  sku_id BIGINT NOT NULL,
  warehouse_id BIGINT,
  batch_no VARCHAR(50),
  txn_type VARCHAR(30) NOT NULL,
  qty INT NOT NULL,
  before_qty INT,
  after_qty INT,
  biz_no VARCHAR(50),
  remark VARCHAR(300),
  operator VARCHAR(50),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS inv_check (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  check_no VARCHAR(50) NOT NULL,
  warehouse_id BIGINT NOT NULL,
  check_type VARCHAR(20) DEFAULT 'SAMPLE',
  status VARCHAR(20) DEFAULT 'DRAFT',
  diff_count INT DEFAULT 0,
  creator VARCHAR(50),
  approver VARCHAR(50),
  approved_at DATETIME,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS inv_check_item (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  check_id BIGINT NOT NULL,
  sku_id BIGINT NOT NULL,
  batch_no VARCHAR(50),
  book_qty INT DEFAULT 0,
  actual_qty INT DEFAULT 0,
  diff_qty INT DEFAULT 0,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS inv_loss (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  loss_no VARCHAR(50),
  warehouse_id BIGINT NOT NULL,
  sku_id BIGINT NOT NULL,
  qty INT NOT NULL,
  reason VARCHAR(30) DEFAULT 'DEFECT',
  status VARCHAR(20) DEFAULT 'PENDING',
  creator VARCHAR(50),
  approver VARCHAR(50),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS inv_transfer (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  transfer_no VARCHAR(50),
  from_warehouse_id BIGINT NOT NULL,
  to_warehouse_id BIGINT NOT NULL,
  status VARCHAR(20) DEFAULT 'PENDING',
  creator VARCHAR(50),
  approver VARCHAR(50),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS inv_transfer_item (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  transfer_id BIGINT NOT NULL,
  sku_id BIGINT NOT NULL,
  qty INT NOT NULL,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

-- ------------------------- 订单中心 -------------------------
CREATE TABLE IF NOT EXISTS ord_order (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  order_no VARCHAR(50) NOT NULL,
  order_type VARCHAR(20) NOT NULL DEFAULT 'RETAIL',
  source VARCHAR(20) DEFAULT 'MINI',
  status VARCHAR(30) NOT NULL DEFAULT 'PENDING_PAY',
  pay_status VARCHAR(20) NOT NULL DEFAULT 'UNPAID',
  member_id BIGINT,
  distributor_id BIGINT,
  receiver_name VARCHAR(50),
  receiver_phone VARCHAR(300),
  receiver_address VARCHAR(1000),
  province VARCHAR(50),
  city VARCHAR(50),
  district VARCHAR(50),
  total_amount DECIMAL(12,2) DEFAULT 0,
  discount_amount DECIMAL(12,2) DEFAULT 0,
  freight_amount DECIMAL(12,2) DEFAULT 0,
  payable_amount DECIMAL(12,2) DEFAULT 0,
  paid_amount DECIMAL(12,2) DEFAULT 0,
  deposit_amount DECIMAL(12,2) DEFAULT 0,
  commission_amount DECIMAL(12,2) DEFAULT 0,
  remark VARCHAR(500),
  cancel_reason VARCHAR(300),
  cancel_at DATETIME,
  pay_at DATETIME,
  ship_at DATETIME,
  finish_at DATETIME,
  idempotent_key VARCHAR(100),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_order_no UNIQUE (tenant_id, order_no)
);

CREATE TABLE IF NOT EXISTS ord_item (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  order_id BIGINT NOT NULL,
  sku_id BIGINT NOT NULL,
  spu_id BIGINT,
  spu_name VARCHAR(200),
  color_name VARCHAR(50),
  size_name VARCHAR(50),
  image_url VARCHAR(1000),
  price DECIMAL(12,2) DEFAULT 0,
  qty INT NOT NULL,
  amount DECIMAL(12,2) DEFAULT 0,
  discount_amount DECIMAL(12,2) DEFAULT 0,
  refund_qty INT DEFAULT 0,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS ord_payment (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  order_id BIGINT NOT NULL,
  pay_no VARCHAR(50),
  pay_channel VARCHAR(20) DEFAULT 'MOCK',
  amount DECIMAL(12,2) DEFAULT 0,
  status VARCHAR(20) DEFAULT 'INIT',
  trade_no VARCHAR(100),
  callback_raw TEXT,
  paid_at DATETIME,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS ord_refund (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  refund_no VARCHAR(50) NOT NULL,
  order_id BIGINT NOT NULL,
  order_item_id BIGINT,
  type VARCHAR(20) DEFAULT 'REFUND_ONLY',
  reason_category VARCHAR(20),
  reason VARCHAR(500),
  amount DECIMAL(12,2) DEFAULT 0,
  status VARCHAR(20) DEFAULT 'APPLYING',
  logistics_no VARCHAR(100),
  remark VARCHAR(500),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS ord_cart (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  sku_id BIGINT NOT NULL,
  qty INT DEFAULT 1,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_cart_member_sku UNIQUE (tenant_id, member_id, sku_id)
);

-- ------------------------- 发货中心 -------------------------
CREATE TABLE IF NOT EXISTS ful_pick_task (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  task_no VARCHAR(50) NOT NULL,
  order_id BIGINT NOT NULL,
  warehouse_id BIGINT,
  wave_no VARCHAR(50),
  status VARCHAR(20) DEFAULT 'PENDING',
  picker_id BIGINT,
  picker_name VARCHAR(50),
  remark VARCHAR(300),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS ful_pick_item (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  task_id BIGINT NOT NULL,
  sku_id BIGINT NOT NULL,
  sku_code VARCHAR(80),
  spu_name VARCHAR(200),
  color_name VARCHAR(50),
  size_name VARCHAR(50),
  qty INT NOT NULL,
  picked_qty INT DEFAULT 0,
  diff_qty INT DEFAULT 0,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS ful_package (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  order_id BIGINT NOT NULL,
  package_no VARCHAR(50),
  weight DECIMAL(10,2),
  express_company VARCHAR(50),
  express_no VARCHAR(100),
  status VARCHAR(20) DEFAULT 'PACKED',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS ful_shipment (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  order_id BIGINT NOT NULL,
  express_company VARCHAR(50),
  express_no VARCHAR(100),
  status VARCHAR(20) DEFAULT 'IN_TRANSIT',
  traces TEXT,
  updated_at DATETIME,
  created_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS ful_return (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  return_no VARCHAR(50) NOT NULL,
  order_id BIGINT NOT NULL,
  refund_id BIGINT,
  status VARCHAR(20) DEFAULT 'SIGNED',
  qc_result VARCHAR(20),
  qc_remark VARCHAR(500),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS ful_return_item (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  return_id BIGINT NOT NULL,
  sku_id BIGINT NOT NULL,
  qty INT NOT NULL,
  qc_result VARCHAR(20),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

-- ------------------------- 分销中心 -------------------------
CREATE TABLE IF NOT EXISTS dist_level (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  level_name VARCHAR(50) NOT NULL,
  discount DECIMAL(5,2) DEFAULT 100,
  commission_rate DECIMAL(5,2) DEFAULT 0,
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS dist_distributor (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  user_id BIGINT,
  distributor_no VARCHAR(50),
  name VARCHAR(100) NOT NULL,
  level_id BIGINT,
  parent_id BIGINT DEFAULT 0,
  phone VARCHAR(200),
  settle_type VARCHAR(20) DEFAULT 'MONTH',
  credit_limit DECIMAL(14,2) DEFAULT 0,
  used_credit DECIMAL(14,2) DEFAULT 0,
  invite_code VARCHAR(50),
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_dist_no UNIQUE (tenant_id, distributor_no)
);

CREATE TABLE IF NOT EXISTS dist_commission_rule (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  scope VARCHAR(20) DEFAULT 'STORE',
  target_id BIGINT,
  level_id BIGINT,
  rate DECIMAL(5,2) DEFAULT 0,
  fixed_amount DECIMAL(12,2) DEFAULT 0,
  start_at DATETIME,
  end_at DATETIME,
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS dist_commission (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  distributor_id BIGINT NOT NULL,
  order_id BIGINT,
  order_no VARCHAR(50),
  amount DECIMAL(12,2) DEFAULT 0,
  status VARCHAR(20) DEFAULT 'PENDING',
  settle_at DATETIME,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS dist_settlement (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  settlement_no VARCHAR(50),
  distributor_id BIGINT NOT NULL,
  period VARCHAR(20),
  amount DECIMAL(12,2) DEFAULT 0,
  status VARCHAR(20) DEFAULT 'PENDING',
  confirmed_at DATETIME,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS dist_withdraw (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  withdraw_no VARCHAR(50),
  distributor_id BIGINT NOT NULL,
  amount DECIMAL(12,2) DEFAULT 0,
  status VARCHAR(20) DEFAULT 'APPLY',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS dist_material (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  spu_id BIGINT,
  material_type VARCHAR(20) DEFAULT 'MAIN',
  title VARCHAR(120),
  url VARCHAR(1000),
  content TEXT,
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

-- ------------------------- 供应链 -------------------------
CREATE TABLE IF NOT EXISTS sup_supplier (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  supplier_no VARCHAR(50),
  name VARCHAR(120) NOT NULL,
  type VARCHAR(20) DEFAULT 'YARN',
  contact VARCHAR(50),
  phone VARCHAR(200),
  account_period INT DEFAULT 30,
  license_url VARCHAR(1000),
  license_expire DATE,
  report_url VARCHAR(1000),
  report_expire DATE,
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS sup_purchase_order (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  po_no VARCHAR(50) NOT NULL,
  supplier_id BIGINT NOT NULL,
  po_type VARCHAR(20) DEFAULT 'PURCHASE',
  total_amount DECIMAL(12,2) DEFAULT 0,
  delivery_date DATE,
  status VARCHAR(20) DEFAULT 'PENDING',
  reject_reason VARCHAR(300),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS sup_purchase_item (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  po_id BIGINT NOT NULL,
  item_name VARCHAR(120),
  spec VARCHAR(120),
  qty DECIMAL(12,2) DEFAULT 0,
  unit_price DECIMAL(12,2) DEFAULT 0,
  amount DECIMAL(12,2) DEFAULT 0,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS sup_reconciliation (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  reconciliation_no VARCHAR(50),
  supplier_id BIGINT NOT NULL,
  period VARCHAR(20),
  amount DECIMAL(12,2) DEFAULT 0,
  status VARCHAR(20) DEFAULT 'PENDING',
  dispute_reason VARCHAR(500),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS sup_settlement (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  settlement_no VARCHAR(50),
  supplier_id BIGINT NOT NULL,
  reconciliation_id BIGINT,
  amount DECIMAL(12,2) DEFAULT 0,
  invoice_status VARCHAR(20) DEFAULT 'NONE',
  paid_at DATETIME,
  status VARCHAR(20) DEFAULT 'PENDING',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

-- ------------------------- 会员与营销 -------------------------
CREATE TABLE IF NOT EXISTS mem_member (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  union_id VARCHAR(80),
  open_id VARCHAR(80),
  phone VARCHAR(300),
  phone_hash VARCHAR(64),
  nickname VARCHAR(80),
  avatar VARCHAR(1000),
  gender INT DEFAULT 0,
  city VARCHAR(50),
  level VARCHAR(20) DEFAULT 'NORMAL',
  points INT DEFAULT 0,
  birthday DATE,
  foot_length DECIMAL(5,1),
  shoe_size INT,
  source VARCHAR(20),
  status VARCHAR(20) DEFAULT 'active',
  last_login_at DATETIME,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS mem_address (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  receiver VARCHAR(50),
  phone VARCHAR(300),
  province VARCHAR(50),
  city VARCHAR(50),
  district VARCHAR(50),
  detail VARCHAR(300),
  is_default TINYINT DEFAULT 0,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS mem_coupon_template (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  name VARCHAR(100) NOT NULL,
  type VARCHAR(20) DEFAULT 'FULL_REDUCTION',
  threshold_amount DECIMAL(12,2) DEFAULT 0,
  discount_amount DECIMAL(12,2) DEFAULT 0,
  discount_rate DECIMAL(5,2),
  scope VARCHAR(20) DEFAULT 'ALL',
  total INT DEFAULT 0,
  received INT DEFAULT 0,
  start_at DATETIME,
  end_at DATETIME,
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS mem_coupon (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  template_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  status VARCHAR(20) DEFAULT 'UNUSED',
  received_at DATETIME,
  used_at DATETIME,
  order_id BIGINT,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS mem_points_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  points INT NOT NULL,
  type VARCHAR(20),
  biz_no VARCHAR(50),
  remark VARCHAR(300),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS mem_favorite (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  spu_id BIGINT NOT NULL,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_fav_member_spu UNIQUE (tenant_id, member_id, spu_id)
);

CREATE TABLE IF NOT EXISTS mkt_activity (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  name VARCHAR(120) NOT NULL,
  type VARCHAR(20) DEFAULT 'DISCOUNT',
  rules TEXT,
  start_at DATETIME,
  end_at DATETIME,
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS mem_review (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  spu_id BIGINT NOT NULL,
  sku_id BIGINT,
  member_id BIGINT,
  order_id BIGINT,
  rating INT DEFAULT 5,
  content VARCHAR(1000),
  images VARCHAR(2000),
  reply VARCHAR(500),
  status VARCHAR(20) DEFAULT 'SHOW',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

-- ------------------------- CMS -------------------------
CREATE TABLE IF NOT EXISTS cms_factory (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  name VARCHAR(120),
  area_sqm INT,
  machine_count INT,
  needle_types VARCHAR(200),
  monthly_capacity VARCHAR(100),
  finishing VARCHAR(300),
  qc_process VARCHAR(1000),
  certifications TEXT,
  cases TEXT,
  video_url VARCHAR(1000),
  intro TEXT,
  intro_en TEXT,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_factory_tenant UNIQUE (tenant_id)
);

CREATE TABLE IF NOT EXISTS cms_asset (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  asset_type VARCHAR(20) DEFAULT 'WORKSHOP',
  title VARCHAR(120),
  url VARCHAR(1000),
  cover_url VARCHAR(1000),
  target VARCHAR(20) DEFAULT 'BOTH',
  sort INT DEFAULT 0,
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS cms_article (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  article_type VARCHAR(20) DEFAULT 'NEWS',
  title VARCHAR(200) NOT NULL,
  title_en VARCHAR(200),
  summary VARCHAR(500),
  summary_en VARCHAR(500),
  content TEXT,
  content_en TEXT,
  cover VARCHAR(1000),
  author VARCHAR(50),
  status VARCHAR(20) DEFAULT 'DRAFT',
  publish_at DATETIME,
  seo_title VARCHAR(200),
  seo_keywords VARCHAR(300),
  seo_description VARCHAR(500),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS cms_banner (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  name VARCHAR(120),
  image_url VARCHAR(1000),
  link_url VARCHAR(1000),
  end_type VARCHAR(20) DEFAULT 'PORTAL',
  sort INT DEFAULT 0,
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

-- ------------------------- 公众号 -------------------------
CREATE TABLE IF NOT EXISTS mp_account (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  app_id VARCHAR(64) NOT NULL,
  app_secret VARCHAR(500),
  account_type VARCHAR(20) DEFAULT 'MP',
  name VARCHAR(120),
  server_url VARCHAR(300),
  token VARCHAR(500),
  aes_key VARCHAR(500),
  web_auth_domain VARCHAR(200),
  js_domain VARCHAR(200),
  request_domain VARCHAR(300),
  upload_domain VARCHAR(300),
  download_domain VARCHAR(300),
  status VARCHAR(20) DEFAULT 'active',
  quota_used BIGINT DEFAULT 0,
  quota_limit BIGINT DEFAULT 100000,
  checked_flag VARCHAR(20) DEFAULT 'PENDING',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_mp_appid UNIQUE (tenant_id, app_id)
);

CREATE TABLE IF NOT EXISTS mp_fan (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  app_id VARCHAR(64) NOT NULL,
  open_id VARCHAR(80) NOT NULL,
  union_id VARCHAR(80),
  nickname VARCHAR(100),
  avatar VARCHAR(1000),
  gender INT DEFAULT 0,
  region VARCHAR(100),
  remark VARCHAR(200),
  tags VARCHAR(500),
  subscribe_status INT DEFAULT 1,
  subscribe_time DATETIME,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_fan_app_openid UNIQUE (tenant_id, app_id, open_id)
);

CREATE TABLE IF NOT EXISTS mp_tag (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  app_id VARCHAR(64) NOT NULL,
  tag_id BIGINT,
  name VARCHAR(60) NOT NULL,
  fan_count INT DEFAULT 0,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS mp_message_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  app_id VARCHAR(64),
  open_id VARCHAR(80),
  msg_type VARCHAR(30),
  direction VARCHAR(10) DEFAULT 'IN',
  content TEXT,
  err_code INT,
  err_msg VARCHAR(300),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS mp_template (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  app_id VARCHAR(64),
  template_id VARCHAR(120),
  title VARCHAR(200),
  content TEXT,
  example TEXT,
  industry VARCHAR(100),
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS mp_menu (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  app_id VARCHAR(64) NOT NULL,
  menu_json TEXT,
  status VARCHAR(20) DEFAULT 'DRAFT',
  published_at DATETIME,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_mp_menu_appid UNIQUE (tenant_id, app_id)
);

CREATE TABLE IF NOT EXISTS mp_auto_reply (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  app_id VARCHAR(64),
  scene VARCHAR(20) DEFAULT 'MESSAGE',
  match_type VARCHAR(20) DEFAULT 'HALF',
  keyword VARCHAR(100),
  reply_type VARCHAR(20) DEFAULT 'TEXT',
  content TEXT,
  status VARCHAR(20) DEFAULT 'active',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS mp_material (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  app_id VARCHAR(64),
  material_type VARCHAR(20),
  media_id VARCHAR(200),
  name VARCHAR(200),
  url VARCHAR(1000),
  thumb_url VARCHAR(1000),
  permanent TINYINT DEFAULT 0,
  size_bytes BIGINT DEFAULT 0,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS mp_draft (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  app_id VARCHAR(64),
  media_id VARCHAR(200),
  articles TEXT,
  status VARCHAR(20) DEFAULT 'SAVED',
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS mp_publish_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  app_id VARCHAR(64),
  msg_id VARCHAR(100),
  article_title VARCHAR(200),
  status VARCHAR(20) DEFAULT 'SUCCESS',
  fail_reason VARCHAR(500),
  publish_at DATETIME,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS mp_stat (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  app_id VARCHAR(64) NOT NULL,
  stat_date DATE NOT NULL,
  new_users INT DEFAULT 0,
  total_users INT DEFAULT 0,
  msg_count INT DEFAULT 0,
  api_count INT DEFAULT 0,
  created_at DATETIME,
  updated_at DATETIME,
  deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_mp_stat UNIQUE (tenant_id, app_id, stat_date)
);

-- ------------------------- 索引 -------------------------
CREATE INDEX idx_menu_tenant_end ON sys_menu (tenant_id, end_type, parent_id);
CREATE INDEX idx_audit_tenant_time ON sys_audit_log (tenant_id, created_at);
CREATE INDEX idx_spu_tenant_status ON pd_spu (tenant_id, status);
CREATE INDEX idx_sku_tenant_spu ON pd_sku (tenant_id, spu_id);
CREATE INDEX idx_stock_tenant_sku ON inv_stock (tenant_id, sku_id);
CREATE INDEX idx_order_tenant_status ON ord_order (tenant_id, status);
CREATE INDEX idx_order_tenant_created ON ord_order (tenant_id, created_at);
CREATE INDEX idx_order_member ON ord_order (tenant_id, member_id);
CREATE INDEX idx_order_dist ON ord_order (tenant_id, distributor_id);
CREATE INDEX idx_item_order ON ord_item (tenant_id, order_id);
CREATE INDEX idx_commission_dist ON dist_commission (tenant_id, distributor_id, status);
CREATE INDEX idx_pick_status ON ful_pick_task (tenant_id, status);
CREATE INDEX idx_member_union ON mem_member (tenant_id, union_id);
CREATE INDEX idx_member_phone_hash ON mem_member (tenant_id, phone_hash);
CREATE INDEX idx_mp_fan_union ON mp_fan (tenant_id, union_id);
CREATE INDEX idx_mp_msg_time ON mp_message_log (tenant_id, created_at);
CREATE INDEX idx_txn_sku_time ON inv_txn (tenant_id, sku_id, created_at);
CREATE INDEX idx_bill_tenant_period ON platform_bill (tenant_id, period);
CREATE INDEX idx_platform_audit_time ON platform_audit (created_at);
