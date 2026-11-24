-- 商品主图换成本地图片，摆脱外部 trae-api 依赖
UPDATE pd_spu_image SET url = '/uploads/products/main-spu1.jpg' WHERE spu_id = 1 AND image_type = 'MAIN';
UPDATE pd_spu_image SET url = '/uploads/products/main-spu2.jpg' WHERE spu_id = 2 AND image_type = 'MAIN';
UPDATE pd_spu_image SET url = '/uploads/products/main-spu3.jpg' WHERE spu_id = 3 AND image_type = 'MAIN';
UPDATE pd_spu_image SET url = '/uploads/products/main-spu4.jpg' WHERE spu_id = 4 AND image_type = 'MAIN';
