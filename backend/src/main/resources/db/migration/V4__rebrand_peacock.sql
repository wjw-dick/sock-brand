-- 品牌更名：暖织 → 孔雀鸟（Peacock）
UPDATE platform_tenant
SET tenant_name = REPLACE(tenant_name, '暖织', '孔雀鸟'),
    remark = SUBSTRING(REPLACE(remark, '暖织', '孔雀鸟'), 1, 500)
WHERE tenant_code = 'demo';

UPDATE sys_param
SET param_value = REPLACE(param_value, '暖织', '孔雀鸟'),
    remark = SUBSTRING(REPLACE(remark, '暖织', '孔雀鸟'), 1, 300)
WHERE tenant_id = (SELECT id FROM platform_tenant WHERE tenant_code = 'demo');

UPDATE sys_param
SET param_value = '/brand-logo.png'
WHERE tenant_id = (SELECT id FROM platform_tenant WHERE tenant_code = 'demo')
  AND param_key = 'site.logo';

UPDATE pd_spu
SET name = SUBSTRING(REPLACE(name, '暖织', '孔雀鸟'), 1, 200),
    name_en = SUBSTRING(REPLACE(name_en, 'Nuanzhi', 'Peacock'), 1, 200),
    description = REPLACE(description, '暖织', '孔雀鸟'),
    description_en = REPLACE(description_en, 'Nuanzhi', 'Peacock'),
    brand = SUBSTRING(REPLACE(brand, '暖织', '孔雀鸟'), 1, 100),
    manufacturer = SUBSTRING(REPLACE(manufacturer, '暖织', '孔雀鸟'), 1, 200)
WHERE tenant_id = (SELECT id FROM platform_tenant WHERE tenant_code = 'demo');

UPDATE cms_factory
SET name = SUBSTRING(REPLACE(name, '暖织', '孔雀鸟'), 1, 120),
    intro = REPLACE(intro, '暖织', '孔雀鸟'),
    intro_en = REPLACE(intro_en, 'Nuanzhi', 'Peacock'),
    qc_process = SUBSTRING(REPLACE(qc_process, '暖织', '孔雀鸟'), 1, 1000),
    certifications = REPLACE(certifications, '暖织', '孔雀鸟'),
    cases = REPLACE(cases, '暖织', '孔雀鸟')
WHERE tenant_id = (SELECT id FROM platform_tenant WHERE tenant_code = 'demo');

UPDATE cms_article
SET title = SUBSTRING(REPLACE(title, '暖织', '孔雀鸟'), 1, 200),
    title_en = SUBSTRING(REPLACE(title_en, 'Nuanzhi', 'Peacock'), 1, 200),
    summary = SUBSTRING(REPLACE(summary, '暖织', '孔雀鸟'), 1, 500),
    summary_en = SUBSTRING(REPLACE(summary_en, 'Nuanzhi', 'Peacock'), 1, 500),
    content = REPLACE(content, '暖织', '孔雀鸟'),
    content_en = REPLACE(content_en, 'Nuanzhi', 'Peacock'),
    author = SUBSTRING(REPLACE(author, '暖织', '孔雀鸟'), 1, 50)
WHERE tenant_id = (SELECT id FROM platform_tenant WHERE tenant_code = 'demo');

UPDATE mp_account
SET name = SUBSTRING(REPLACE(name, '暖织', '孔雀鸟'), 1, 120)
WHERE tenant_id = (SELECT id FROM platform_tenant WHERE tenant_code = 'demo');

UPDATE mp_auto_reply
SET content = REPLACE(content, '暖织', '孔雀鸟')
WHERE tenant_id = (SELECT id FROM platform_tenant WHERE tenant_code = 'demo');

UPDATE mem_member
SET nickname = SUBSTRING(REPLACE(nickname, '暖粉', '雀粉'), 1, 80)
WHERE tenant_id = (SELECT id FROM platform_tenant WHERE tenant_code = 'demo');

UPDATE pd_inquiry
SET requirement = REPLACE(requirement, '暖织', '孔雀鸟'),
    follow_remark = SUBSTRING(REPLACE(follow_remark, '暖织', '孔雀鸟'), 1, 1000)
WHERE tenant_id = (SELECT id FROM platform_tenant WHERE tenant_code = 'demo');

UPDATE sys_audit_log
SET target = SUBSTRING(REPLACE(target, '暖织', '孔雀鸟'), 1, 500),
    detail = SUBSTRING(REPLACE(detail, '暖织', '孔雀鸟'), 1, 1000)
WHERE tenant_id = (SELECT id FROM platform_tenant WHERE tenant_code = 'demo');
