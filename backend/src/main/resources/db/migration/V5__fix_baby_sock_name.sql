UPDATE pd_spu
SET name = '婴童无骨缝精梳棉袜',
    name_en = 'Baby Seamless Combed Cotton Socks'
WHERE name = '婴童无骨缝纯棉袜';

INSERT INTO ful_shipment (tenant_id, order_id, express_company, express_no, status, traces, updated_at, created_at, deleted)
SELECT o.tenant_id,
       o.id,
       '顺丰速运',
       CONCAT('SF', o.order_no),
       'IN_TRANSIT',
       '[{"time":"2026-11-20 10:30:00","status":"已揽收","desc":"快递员已揽收包裹"},{"time":"2026-11-20 18:20:00","status":"运输中","desc":"快件已到达杭州转运中心"}]',
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP,
       0
FROM ord_order o
WHERE o.status = 'SHIPPED'
  AND NOT EXISTS (SELECT 1 FROM ful_shipment s WHERE s.order_id = o.id AND s.deleted = 0);
