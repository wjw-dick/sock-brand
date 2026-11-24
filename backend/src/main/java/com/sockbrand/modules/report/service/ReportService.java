package com.sockbrand.modules.report.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.modules.distribution.entity.DistCommission;
import com.sockbrand.modules.distribution.entity.DistDistributor;
import com.sockbrand.modules.distribution.mapper.DistCommissionMapper;
import com.sockbrand.modules.distribution.mapper.DistDistributorMapper;
import com.sockbrand.modules.inventory.entity.InvStock;
import com.sockbrand.modules.inventory.mapper.InvStockMapper;
import com.sockbrand.modules.inventory.service.InventoryService;
import com.sockbrand.modules.member.entity.MemMember;
import com.sockbrand.modules.member.mapper.MemMemberMapper;
import com.sockbrand.modules.order.entity.OrdItem;
import com.sockbrand.modules.order.entity.OrdOrder;
import com.sockbrand.modules.order.mapper.OrdItemMapper;
import com.sockbrand.modules.order.mapper.OrdOrderMapper;
import com.sockbrand.modules.product.entity.PdCategory;
import com.sockbrand.modules.product.entity.PdColor;
import com.sockbrand.modules.product.entity.PdSize;
import com.sockbrand.modules.product.entity.PdSku;
import com.sockbrand.modules.product.entity.PdSpu;
import com.sockbrand.modules.product.mapper.PdCategoryMapper;
import com.sockbrand.modules.product.mapper.PdColorMapper;
import com.sockbrand.modules.product.mapper.PdSizeMapper;
import com.sockbrand.modules.product.mapper.PdSkuMapper;
import com.sockbrand.modules.product.mapper.PdSpuMapper;
import com.sockbrand.modules.supply.entity.SupPurchaseOrder;
import com.sockbrand.modules.supply.entity.SupReconciliation;
import com.sockbrand.modules.supply.entity.SupSupplier;
import com.sockbrand.modules.supply.mapper.SupPurchaseOrderMapper;
import com.sockbrand.modules.supply.mapper.SupReconciliationMapper;
import com.sockbrand.modules.supply.mapper.SupSupplierMapper;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final OrdOrderMapper orderMapper;
    private final OrdItemMapper itemMapper;
    private final PdSpuMapper spuMapper;
    private final PdSkuMapper skuMapper;
    private final PdColorMapper colorMapper;
    private final PdSizeMapper sizeMapper;
    private final PdCategoryMapper categoryMapper;
    private final InvStockMapper stockMapper;
    private final MemMemberMapper memberMapper;
    private final DistCommissionMapper commissionMapper;
    private final DistDistributorMapper distributorMapper;
    private final SupPurchaseOrderMapper poMapper;
    private final SupReconciliationMapper reconciliationMapper;
    private final SupSupplierMapper supplierMapper;
    private final InventoryService inventoryService;

    public Map<String, Object> dashboard() {
        List<OrdOrder> orders = orderMapper.selectList(null);
        BigDecimal sales = orders.stream()
                .filter(o -> "PAID".equals(o.getPayStatus()) || "FINISHED".equals(o.getStatus()))
                .map(OrdOrder::getPaidAmount).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long todayOrders = orders.stream().filter(o -> o.getCreatedAt() != null
                && o.getCreatedAt().toLocalDate().equals(LocalDate.now())).count();
        long pending = orders.stream().filter(o -> Set.of("PENDING_PAY", "PAID", "PICKING", "PACKED").contains(o.getStatus())).count();
        long afterSale = orders.stream().filter(o -> "AFTER_SALE".equals(o.getStatus())).count();
        long members = memberMapper.selectCount(null);
        long products = spuMapper.selectCount(new LambdaQueryWrapper<PdSpu>().eq(PdSpu::getStatus, "ON_SHELF"));
        Map<String, Object> alerts = inventoryService.alerts();
        int lowStock = ((List<?>) alerts.get("lowStock")).size() + ((List<?>) alerts.get("outOfStock")).size();
        BigDecimal pendingCommission = commissionMapper.selectList(new LambdaQueryWrapper<DistCommission>()
                        .eq(DistCommission::getStatus, "PENDING")).stream()
                .map(DistCommission::getAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, BigDecimal> trend = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) {
            trend.put(LocalDate.now().minusDays(i).toString(), BigDecimal.ZERO);
        }
        for (OrdOrder order : orders) {
            if (order.getCreatedAt() == null) {
                continue;
            }
            String key = order.getCreatedAt().toLocalDate().toString();
            if (trend.containsKey(key) && ("PAID".equals(order.getPayStatus()) || "FINISHED".equals(order.getStatus()))
                    && order.getPaidAmount() != null) {
                trend.put(key, trend.get(key).add(order.getPaidAmount()));
            }
        }
        Map<String, BigDecimal> channelAmount = new LinkedHashMap<>();
        for (OrdOrder order : orders) {
            if (order.getPaidAmount() == null) {
                continue;
            }
            channelAmount.merge(order.getOrderType(), order.getPaidAmount(), BigDecimal::add);
        }
        Map<String, Integer> topProducts = new LinkedHashMap<>();
        for (OrdOrder order : orders) {
            if (!"PAID".equals(order.getPayStatus()) && !"FINISHED".equals(order.getStatus())) {
                continue;
            }
            for (OrdItem item : itemMapper.selectList(new LambdaQueryWrapper<OrdItem>()
                    .eq(OrdItem::getOrderId, order.getId()))) {
                topProducts.merge(item.getSpuName(), item.getQty(), Integer::sum);
            }
        }
        List<Map<String, Object>> top = topProducts.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue())).limit(6)
                .map(e -> {
                    Map<String, Object> mm = new LinkedHashMap<>();
                    mm.put("name", e.getKey());
                    mm.put("qty", e.getValue());
                    return mm;
                }).toList();
        List<Map<String, Object>> recent = orders.stream().sorted((a, b) -> Long.compare(b.getId(), a.getId()))
                .limit(8).map(o -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("orderNo", o.getOrderNo());
                    m.put("orderType", o.getOrderType());
                    m.put("status", o.getStatus());
                    m.put("payableAmount", o.getPayableAmount());
                    m.put("createdAt", o.getCreatedAt());
                    return m;
                }).toList();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("salesAmount", sales);
        result.put("orderCount", orders.size());
        result.put("todayOrders", todayOrders);
        result.put("pendingOrders", pending);
        result.put("afterSaleOrders", afterSale);
        result.put("memberCount", members);
        result.put("onShelfProducts", products);
        result.put("lowStockCount", lowStock);
        result.put("pendingCommission", pendingCommission);
        result.put("salesTrend", trend.entrySet().stream()
                .map(e -> Map.of("date", e.getKey(), "amount", e.getValue())).toList());
        result.put("channelDistribution", channelAmount.entrySet().stream()
                .map(e -> Map.of("name", e.getKey(), "value", e.getValue())).toList());
        result.put("topProducts", top);
        result.put("recentOrders", recent);
        result.put("alerts", alerts);
        return result;
    }

    public Map<String, Object> sales(Map<String, Object> p) {
        List<OrdOrder> orders = filterOrders(p);
        List<Long> orderIds = orders.stream().map(OrdOrder::getId).toList();
        List<OrdItem> items = orderIds.isEmpty() ? List.of() : itemMapper.selectList(
                new LambdaQueryWrapper<OrdItem>().in(OrdItem::getOrderId, orderIds));
        BigDecimal amount = orders.stream().map(OrdOrder::getPaidAmount).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int qty = items.stream().mapToInt(OrdItem::getQty).sum();
        Map<Long, PdColor> colors = colorMapper.selectList(null).stream()
                .collect(Collectors.toMap(PdColor::getId, c -> c, (a, b) -> a));
        Map<Long, PdSize> sizes = sizeMapper.selectList(null).stream()
                .collect(Collectors.toMap(PdSize::getId, s -> s, (a, b) -> a));
        Map<String, BigDecimal> byChannel = new LinkedHashMap<>();
        Map<String, BigDecimal> bySpu = new LinkedHashMap<>();
        Map<String, Integer> qtyBySpu = new LinkedHashMap<>();
        Map<String, Integer> byColor = new LinkedHashMap<>();
        Map<String, Integer> bySize = new LinkedHashMap<>();
        Map<String, BigDecimal> trend = new TreeMap<>();
        Map<Long, OrdOrder> orderMap = orders.stream().collect(Collectors.toMap(OrdOrder::getId, o -> o, (a, b) -> a));
        for (OrdOrder order : orders) {
            if (order.getPaidAmount() != null) {
                byChannel.merge(order.getOrderType(), order.getPaidAmount(), BigDecimal::add);
                String date = order.getCreatedAt() == null ? "" : order.getCreatedAt().toLocalDate().toString();
                trend.merge(date, order.getPaidAmount(), BigDecimal::add);
            }
        }
        for (OrdItem item : items) {
            OrdOrder order = orderMap.get(item.getOrderId());
            if (order != null && !"PAID".equals(order.getPayStatus()) && !"FINISHED".equals(order.getStatus())) {
                continue;
            }
            bySpu.merge(item.getSpuName(), item.getAmount(), BigDecimal::add);
            qtyBySpu.merge(item.getSpuName(), item.getQty(), Integer::sum);
            PdSku sku = skuMapper.selectById(item.getSkuId());
            if (sku != null) {
                PdColor color = sku.getColorId() == null ? null : colors.get(sku.getColorId());
                PdSize size = sku.getSizeId() == null ? null : sizes.get(sku.getSizeId());
                if (color != null) {
                    byColor.merge(color.getColorName(), item.getQty(), Integer::sum);
                }
                if (size != null) {
                    bySize.merge(size.getSizeName(), item.getQty(), Integer::sum);
                }
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("summary", Map.of("amount", amount, "orders", orders.size(), "qty", qty,
                "avgAmount", orders.isEmpty() ? BigDecimal.ZERO
                        : amount.divide(BigDecimal.valueOf(orders.size()), 2, RoundingMode.HALF_UP)));
        m.put("byChannel", byChannel.entrySet().stream()
                .map(e -> Map.of("channel", e.getKey(), "amount", e.getValue())).toList());
        m.put("bySpu", bySpu.entrySet().stream().sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .map(e -> Map.of("name", e.getKey(), "amount", e.getValue(),
                        "qty", qtyBySpu.getOrDefault(e.getKey(), 0))).toList());
        m.put("byColor", byColor.entrySet().stream()
                .map(e -> Map.of("name", e.getKey(), "qty", e.getValue())).toList());
        m.put("bySize", bySize.entrySet().stream()
                .map(e -> Map.of("name", e.getKey(), "qty", e.getValue())).toList());
        m.put("trend", trend.entrySet().stream()
                .map(e -> Map.of("date", e.getKey(), "amount", e.getValue())).toList());
        return m;
    }

    private List<OrdOrder> filterOrders(Map<String, Object> p) {
        LambdaQueryWrapper<OrdOrder> w = new LambdaQueryWrapper<>();
        if (p.get("start") != null && !String.valueOf(p.get("start")).isBlank()) {
            w.ge(OrdOrder::getCreatedAt, LocalDate.parse(String.valueOf(p.get("start"))).atStartOfDay());
        }
        if (p.get("end") != null && !String.valueOf(p.get("end")).isBlank()) {
            w.le(OrdOrder::getCreatedAt, LocalDate.parse(String.valueOf(p.get("end"))).atTime(23, 59, 59));
        }
        if (p.get("orderType") != null && !String.valueOf(p.get("orderType")).isBlank()) {
            w.eq(OrdOrder::getOrderType, p.get("orderType"));
        }
        return orderMapper.selectList(w);
    }

    public Map<String, Object> inventory(Map<String, Object> p) {
        List<InvStock> stocks = stockMapper.selectList(null);
        Map<Long, List<InvStock>> bySku = stocks.stream().collect(Collectors.groupingBy(InvStock::getSkuId));
        BigDecimal stockValue = BigDecimal.ZERO;
        int physical = 0;
        int locked = 0;
        for (Map.Entry<Long, List<InvStock>> e : bySku.entrySet()) {
            PdSku sku = skuMapper.selectById(e.getKey());
            int qty = e.getValue().stream().mapToInt(s -> s.getPhysicalQty() == null ? 0 : s.getPhysicalQty()).sum();
            physical += qty;
            locked += e.getValue().stream().mapToInt(s -> s.getLockedQty() == null ? 0 : s.getLockedQty()).sum();
            if (sku != null && sku.getCostPrice() != null) {
                stockValue = stockValue.add(sku.getCostPrice().multiply(BigDecimal.valueOf(qty)));
            }
        }
        Map<String, Object> alerts = inventoryService.alerts();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("summary", Map.of("skuCount", bySku.size(), "physical", physical, "locked", locked,
                "available", Math.max(0, physical - locked), "stockValue", stockValue));
        m.put("slowMoving", alerts.get("slowMoving"));
        m.put("breakSize", alerts.get("breakSize"));
        m.put("lowStock", alerts.get("lowStock"));
        m.put("outOfStock", alerts.get("outOfStock"));
        m.put("overStock", alerts.get("overStock"));
        return m;
    }

    public Map<String, Object> channel() {
        List<DistDistributor> distributors = distributorMapper.selectList(null);
        List<DistCommission> commissions = commissionMapper.selectList(null);
        List<OrdOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<OrdOrder>()
                .eq(OrdOrder::getOrderType, "AGENT"));
        Map<Long, BigDecimal> commissionByDist = commissions.stream()
                .collect(Collectors.groupingBy(DistCommission::getDistributorId,
                        Collectors.reducing(BigDecimal.ZERO, c -> c.getAmount() == null ? BigDecimal.ZERO : c.getAmount(), BigDecimal::add)));
        Map<Long, BigDecimal> orderByDist = orders.stream().filter(o -> o.getDistributorId() != null && o.getPayableAmount() != null)
                .collect(Collectors.groupingBy(OrdOrder::getDistributorId,
                        Collectors.reducing(BigDecimal.ZERO, OrdOrder::getPayableAmount, BigDecimal::add)));
        List<Map<String, Object>> ranking = distributors.stream().map(d -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", d.getName());
            m.put("level", d.getLevelId());
            m.put("orderAmount", orderByDist.getOrDefault(d.getId(), BigDecimal.ZERO));
            m.put("commission", commissionByDist.getOrDefault(d.getId(), BigDecimal.ZERO));
            return m;
        }).sorted((a, b) -> ((BigDecimal) b.get("orderAmount")).compareTo((BigDecimal) a.get("orderAmount"))).toList();
        BigDecimal commissionTotal = commissions.stream().map(DistCommission::getAmount).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long shipped = orders.stream().filter(o -> o.getShipAt() != null && o.getPayAt() != null).count();
        double avgHours = orders.stream().filter(o -> o.getShipAt() != null && o.getPayAt() != null)
                .mapToLong(o -> Duration.between(o.getPayAt(), o.getShipAt()).toHours()).average().orElse(0);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ranking", ranking);
        m.put("commissionTotal", commissionTotal);
        m.put("agentOrders", orders.size());
        m.put("shippedOrders", shipped);
        m.put("avgShipHours", Math.round(avgHours * 10) / 10.0);
        return m;
    }

    public Map<String, Object> supply() {
        List<SupSupplier> suppliers = supplierMapper.selectList(null);
        List<SupPurchaseOrder> pos = poMapper.selectList(null);
        List<SupReconciliation> reconciliations = reconciliationMapper.selectList(null);
        List<Map<String, Object>> fulfillment = suppliers.stream().map(s -> {
            List<SupPurchaseOrder> list = pos.stream().filter(p -> s.getId().equals(p.getSupplierId())).toList();
            long received = list.stream().filter(p -> "RECEIVED".equals(p.getStatus())).count();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("supplier", s.getName());
            m.put("type", s.getType());
            m.put("poCount", list.size());
            m.put("receivedCount", received);
            m.put("fulfillmentRate", list.isEmpty() ? 0 : Math.round(received * 1000.0 / list.size()) / 10.0);
            m.put("amount", list.stream().map(SupPurchaseOrder::getTotalAmount).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            return m;
        }).toList();
        List<SupReconciliation> disputes = reconciliations.stream()
                .filter(r -> "DISPUTED".equals(r.getStatus())).toList();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("suppliers", fulfillment);
        m.put("reconciliationCount", reconciliations.size());
        m.put("disputeCount", disputes.size());
        m.put("disputeAmount", disputes.stream().map(SupReconciliation::getAmount).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        return m;
    }

    public byte[] export(String type, Map<String, Object> p) {
        Object data = switch (type) {
            case "sales" -> sales(p);
            case "inventory" -> inventory(p);
            case "channel" -> channel();
            case "supply" -> supply();
            default -> throw new BizException(ErrorCode.PARAM_ERROR, "未知报表类型");
        };
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("报表");
            Row head = sheet.createRow(0);
            head.createCell(0).setCellValue("指标");
            head.createCell(1).setCellValue("值 / 明细");
            int rowIndex = 1;
            rowIndex = writeMap(sheet, rowIndex, data);
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "导出失败");
        }
    }

    @SuppressWarnings("unchecked")
    private int writeMap(Sheet sheet, int rowIndex, Object data) {
        if (data instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> e : map.entrySet()) {
                Object value = e.getValue();
                if (value instanceof Map<?, ?> || value instanceof List<?>) {
                    Row row = sheet.createRow(rowIndex++);
                    row.createCell(0).setCellValue(String.valueOf(e.getKey()));
                    row.createCell(1).setCellValue("--");
                    if (value instanceof Map<?, ?> nested) {
                        rowIndex = writeMap(sheet, rowIndex, nested);
                    } else {
                        for (Object item : (List<?>) value) {
                            Row itemRow = sheet.createRow(rowIndex++);
                            itemRow.createCell(0).setCellValue("-");
                            itemRow.createCell(1).setCellValue(String.valueOf(item));
                        }
                    }
                } else {
                    Row row = sheet.createRow(rowIndex++);
                    row.createCell(0).setCellValue(String.valueOf(e.getKey()));
                    row.createCell(1).setCellValue(value == null ? "" : String.valueOf(value));
                }
            }
        }
        return rowIndex;
    }
}
