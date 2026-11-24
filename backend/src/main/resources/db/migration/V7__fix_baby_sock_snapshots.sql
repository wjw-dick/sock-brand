-- 统一婴童袜命名：由「纯棉袜」改为与成分一致的「精梳棉袜」，覆盖商品描述、拣货快照与分销素材
UPDATE pd_spu
SET description = REPLACE(description, '婴童无骨缝纯棉袜', '婴童无骨缝精梳棉袜')
WHERE description LIKE '%婴童无骨缝纯棉袜%';

UPDATE ful_pick_item
SET spu_name = '婴童无骨缝精梳棉袜'
WHERE spu_name = '婴童无骨缝纯棉袜';

UPDATE dist_material
SET title = REPLACE(title, '婴童无骨缝纯棉袜', '婴童无骨缝精梳棉袜'),
    content = REPLACE(content, '婴童无骨缝纯棉袜', '婴童无骨缝精梳棉袜')
WHERE title LIKE '%婴童无骨缝纯棉袜%' OR content LIKE '%婴童无骨缝纯棉袜%';
