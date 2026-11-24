-- 用本地实拍图替换 trae-api 生成的占位图（详情图 / 场景图 / 颜色图 / SKU 图）
-- 图片文件位于 backend/data/storage/products，通过 /uploads/** 静态映射访问

-- 详情图
UPDATE pd_spu_image SET url = '/uploads/products/detail-spu1.jpg' WHERE spu_id = 1 AND image_type = 'DETAIL';
UPDATE pd_spu_image SET url = '/uploads/products/detail-spu2.jpg' WHERE spu_id = 2 AND image_type = 'DETAIL';
UPDATE pd_spu_image SET url = '/uploads/products/detail-spu3.jpg' WHERE spu_id = 3 AND image_type = 'DETAIL';
UPDATE pd_spu_image SET url = '/uploads/products/detail-spu4.jpg' WHERE spu_id = 4 AND image_type = 'DETAIL';

-- 场景图
UPDATE pd_spu_image SET url = '/uploads/products/scene-spu1.jpg' WHERE spu_id = 1 AND image_type = 'SCENE';
UPDATE pd_spu_image SET url = '/uploads/products/scene-spu2.jpg' WHERE spu_id = 2 AND image_type = 'SCENE';
UPDATE pd_spu_image SET url = '/uploads/products/scene-spu3.jpg' WHERE spu_id = 3 AND image_type = 'SCENE';
UPDATE pd_spu_image SET url = '/uploads/products/scene-spu4.jpg' WHERE spu_id = 4 AND image_type = 'SCENE';

-- 颜色图
UPDATE pd_spu_image SET url = '/uploads/products/color-1.jpg' WHERE image_type = 'COLOR' AND color_id = 1;
UPDATE pd_spu_image SET url = '/uploads/products/color-2.jpg' WHERE image_type = 'COLOR' AND color_id = 2;
UPDATE pd_spu_image SET url = '/uploads/products/color-3.jpg' WHERE image_type = 'COLOR' AND color_id = 3;
UPDATE pd_spu_image SET url = '/uploads/products/color-4.jpg' WHERE image_type = 'COLOR' AND color_id = 4;
UPDATE pd_spu_image SET url = '/uploads/products/color-5.jpg' WHERE image_type = 'COLOR' AND color_id = 5;
UPDATE pd_spu_image SET url = '/uploads/products/color-6.jpg' WHERE image_type = 'COLOR' AND color_id = 6;

-- SKU 图（与颜色图保持一致）
UPDATE pd_sku SET image_url = '/uploads/products/color-1.jpg' WHERE color_id = 1;
UPDATE pd_sku SET image_url = '/uploads/products/color-2.jpg' WHERE color_id = 2;
UPDATE pd_sku SET image_url = '/uploads/products/color-3.jpg' WHERE color_id = 3;
UPDATE pd_sku SET image_url = '/uploads/products/color-4.jpg' WHERE color_id = 4;
UPDATE pd_sku SET image_url = '/uploads/products/color-5.jpg' WHERE color_id = 5;
UPDATE pd_sku SET image_url = '/uploads/products/color-6.jpg' WHERE color_id = 6;
