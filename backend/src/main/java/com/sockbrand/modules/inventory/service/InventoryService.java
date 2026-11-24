package com.sockbrand.modules.inventory.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.context.UserContext;
import com.sockbrand.common.util.CodeGenerator;
import com.sockbrand.common.util.TenantScope;
import com.sockbrand.modules.inventory.entity.*;
import com.sockbrand.modules.inventory.mapper.*;
import com.sockbrand.modules.platform.entity.PlatformTenant;
import com.sockbrand.modules.platform.mapper.PlatformTenantMapper;
import com.sockbrand.modules.product.entity.PdBom;
import com.sockbrand.modules.product.entity.PdColor;
import com.sockbrand.modules.product.entity.PdSize;
import com.sockbrand.modules.product.entity.PdSku;
import com.sockbrand.modules.product.entity.PdSpu;
import com.sockbrand.modules.product.mapper.PdBomMapper;
import com.sockbrand.modules.product.mapper.PdColorMapper;
import com.sockbrand.modules.product.mapper.PdSizeMapper;
import com.sockbrand.modules.product.mapper.PdSkuMapper;
import com.sockbrand.modules.product.mapper.PdSpuMapper;
import com.sockbrand.modules.system.service.ParamService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InvWarehouseMapper warehouseMapper;
    private final InvStockMapper stockMapper;
    private final InvChannelAllocMapper allocMapper;
    private final InvLockMapper lockMapper;
    private final InvTxnMapper txnMapper;
    private final InvCheckMapper checkMapper;
    private final InvCheckItemMapper checkItemMapper;
    private final InvLossMapper lossMapper;
    private final InvTransferMapper transferMapper;
    private final InvTransferItemMapper transferItemMapper;
    private final PdSkuMapper skuMapper;
    private final PdSpuMapper spuMapper;
    private final PdColorMapper colorMapper;
    private final PdSizeMapper sizeMapper;
    private final PdBomMapper bomMapper;
    private final ParamService paramService;
    private final PlatformTenantMapper tenantMapper;
    private final CodeGenerator codeGenerator;
    private final ObjectMapper objectMapper;

    // ------------------------- 仓库 -------------------------
    public List<InvWarehouse> warehouses() {
        return warehouseMapper.selectList(new LambdaQueryWrapper<InvWarehouse>().orderByAsc(InvWarehouse::getId));
    }

    public InvWarehouse saveWarehouse(Map<String, Object> req) {
        Long id = lng(req.get("id"));
        InvWarehouse w = id == null ? new InvWarehouse() : warehouseMapper.selectById(id);
        if (w == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        w.setCode(str(req.get("code")));
        w.setName(str(req.get("name")));
        w.setType(str(req.get("type")) == null ? "FINISHED" : str(req.get("type")));
        w.setAddress(str(req.get("address")));
        w.setManager(str(req.get("manager")));
        w.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (w.getId() == null) {
            warehouseMapper.insert(w);
        } else {
            warehouseMapper.updateById(w);
        }
        return w;
    }

    public void deleteWarehouse(Long id) {
        Long count = stockMapper.selectCount(new LambdaQueryWrapper<InvStock>().eq(InvStock::getWarehouseId, id));
        if (count > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "仓库仍有库存，不能删除");
        }
        warehouseMapper.deleteById(id);
    }

    // ------------------------- 库存查询 -------------------------
    public PageResult<Map<String, Object>> stockPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        Long warehouseId = p.get("warehouseId") == null ? null : lng(p.get("warehouseId"));
        List<InvStock> all = stockMapper.selectList(new LambdaQueryWrapper<InvStock>()
                .eq(warehouseId != null, InvStock::getWarehouseId, warehouseId));
        Map<Long, List<InvStock>> bySku = all.stream().collect(Collectors.groupingBy(InvStock::getSkuId));
        List<Long> skuIds = new ArrayList<>(bySku.keySet());
        if (skuIds.isEmpty()) {
            return PageResult.of(List.of(), 0, pageNo, size);
        }
        Map<Long, PdSku> skuMap = skuMapper.selectBatchIds(skuIds).stream()
                .collect(Collectors.toMap(PdSku::getId, s -> s, (a, b) -> a));
        Map<Long, PdSpu> spuMap = spuMapper.selectList(null).stream()
                .collect(Collectors.toMap(PdSpu::getId, s -> s, (a, b) -> a));
        Map<Long, PdColor> colorMap = colorMapper.selectList(null).stream()
                .collect(Collectors.toMap(PdColor::getId, c -> c, (a, b) -> a));
        Map<Long, PdSize> sizeMap = sizeMapper.selectList(null).stream()
                .collect(Collectors.toMap(PdSize::getId, s -> s, (a, b) -> a));
        String keyword = str(p.get("keyword"));
        String stockState = str(p.get("stockState"));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Long skuId : skuIds) {
            PdSku sku = skuMap.get(skuId);
            if (sku == null) {
                continue;
            }
            PdSpu spu = spuMap.get(sku.getSpuId());
            if (spu == null) {
                continue;
            }
            if (keyword != null && !keyword.isBlank()
                    && !spu.getName().contains(keyword) && !sku.getSkuCode().contains(keyword)) {
                continue;
            }
            List<InvStock> stocks = bySku.get(skuId);
            int physical = stocks.stream().mapToInt(s -> nz(s.getPhysicalQty())).sum();
            int locked = stocks.stream().mapToInt(s -> nz(s.getLockedQty())).sum();
            int inTransit = stocks.stream().mapToInt(s -> nz(s.getInTransitQty())).sum();
            int safety = stocks.stream().mapToInt(s -> nz(s.getSafetyQty())).max()
                    .orElse(paramService.getInt("stock.safety_qty", 20));
            String state = physical <= 0 ? "OUT" : physical <= safety ? "LOW" : "NORMAL";
            if (stockState != null && !stockState.isBlank() && !stockState.equals(state)) {
                continue;
            }
            PdColor color = sku.getColorId() == null ? null : colorMap.get(sku.getColorId());
            PdSize skuSize = sku.getSizeId() == null ? null : sizeMap.get(sku.getSizeId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("skuId", skuId);
            row.put("skuCode", sku.getSkuCode());
            row.put("barcode", sku.getBarcode());
            row.put("spuId", spu.getId());
            row.put("spuName", spu.getName());
            row.put("spuNo", spu.getSpuNo());
            row.put("colorName", color == null ? "-" : color.getColorName());
            row.put("sizeName", skuSize == null ? "-" : skuSize.getSizeName());
            row.put("imageUrl", sku.getImageUrl());
            row.put("physical", physical);
            row.put("locked", locked);
            row.put("inTransit", inTransit);
            row.put("availableRetail", availableRaw(skuId, "RETAIL"));
            row.put("availableWholesale", availableRaw(skuId, "WHOLESALE"));
            row.put("availableAgent", availableRaw(skuId, "AGENT"));
            row.put("safety", safety);
            row.put("state", state);
            row.put("batchCount", stocks.size());
            rows.add(row);
        }
        rows.sort((a, b) -> ((Integer) a.get("physical")).compareTo((Integer) b.get("physical")));
        int from = (int) Math.min((pageNo - 1) * size, rows.size());
        int to = (int) Math.min(from + size, rows.size());
        return PageResult.of(rows.subList(from, to), rows.size(), pageNo, size);
    }

    public List<Map<String, Object>> batches(Long skuId) {
        return stockMapper.selectList(new LambdaQueryWrapper<InvStock>()
                .eq(InvStock::getSkuId, skuId).orderByAsc(InvStock::getId)).stream().map(s -> {
            Map<String, Object> m = toMap(s);
            m.put("available", Math.max(0, nz(s.getPhysicalQty()) - nz(s.getLockedQty())));
            return m;
        }).toList();
    }

    /**
     * 渠道可售量 = min(实物 − 总锁定, 渠道配额 − 渠道已锁)。套装按 BOM 取各成分最小值。
     */
    public int availableForSaleSku(Long skuId, String channel) {
        List<PdBom> boms = bomMapper.selectList(new LambdaQueryWrapper<PdBom>().eq(PdBom::getSetSkuId, skuId));
        if (!boms.isEmpty()) {
            int min = Integer.MAX_VALUE;
            for (PdBom bom : boms) {
                int available = availableRaw(bom.getItemSkuId(), channel);
                min = Math.min(min, available / Math.max(1, nz(bom.getQty())));
            }
            return min == Integer.MAX_VALUE ? 0 : min;
        }
        return availableRaw(skuId, channel);
    }

    public int availableRaw(Long skuId, String channel) {
        List<InvStock> stocks = stockMapper.selectList(new LambdaQueryWrapper<InvStock>()
                .eq(InvStock::getSkuId, skuId));
        int physical = stocks.stream().mapToInt(s -> nz(s.getPhysicalQty())).sum();
        int lockedTotal = stocks.stream().mapToInt(s -> nz(s.getLockedQty())).sum();
        int channelLocked = lockMapper.selectList(new LambdaQueryWrapper<InvLock>()
                        .eq(InvLock::getSkuId, skuId).eq(InvLock::getChannel, channel).eq(InvLock::getStatus, "LOCKED"))
                .stream().mapToInt(l -> nz(l.getQty())).sum();
        BigDecimal ratio = ratio(skuId, channel);
        int quota = BigDecimal.valueOf(physical).multiply(ratio).divide(BigDecimal.valueOf(100), 0, java.math.RoundingMode.DOWN).intValue();
        int free = Math.max(0, physical - lockedTotal);
        return Math.max(0, Math.min(free, quota - channelLocked));
    }

    public Map<Long, Integer> availableMap(List<Long> skuIds, String channel) {
        Map<Long, Integer> map = new LinkedHashMap<>();
        for (Long skuId : skuIds) {
            map.put(skuId, availableForSaleSku(skuId, channel));
        }
        return map;
    }

    private BigDecimal ratio(Long skuId, String channel) {
        InvChannelAlloc alloc = allocMapper.selectOne(new LambdaQueryWrapper<InvChannelAlloc>()
                .eq(InvChannelAlloc::getSkuId, skuId).eq(InvChannelAlloc::getChannel, channel).last("limit 1"));
        return alloc == null || alloc.getRatio() == null ? new BigDecimal("100") : alloc.getRatio();
    }

    // ------------------------- 锁定 / 释放 / 扣减 -------------------------
    @Transactional
    public void lockStock(Long skuId, String channel, int qty, String bizNo) {
        if (qty <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "锁定数量必须大于 0");
        }
        List<PdBom> boms = bomMapper.selectList(new LambdaQueryWrapper<PdBom>().eq(PdBom::getSetSkuId, skuId));
        if (!boms.isEmpty()) {
            for (PdBom bom : boms) {
                lockSingle(bom.getItemSkuId(), channel, qty * nz(bom.getQty()), bizNo);
            }
            return;
        }
        lockSingle(skuId, channel, qty, bizNo);
    }

    private void lockSingle(Long skuId, String channel, int qty, String bizNo) {
        int available = availableRaw(skuId, channel);
        if (available < qty) {
            PdSku sku = skuMapper.selectById(skuId);
            throw new BizException(ErrorCode.ORDER_STOCK_SHORT,
                    "SKU " + (sku == null ? skuId : sku.getSkuCode()) + " " + channel + " 可售 " + available + "，需 " + qty);
        }
        List<InvStock> rows = stockMapper.selectList(new LambdaQueryWrapper<InvStock>()
                .eq(InvStock::getSkuId, skuId).orderByAsc(InvStock::getId));
        int remaining = qty;
        for (InvStock row : rows) {
            if (remaining <= 0) {
                break;
            }
            int free = nz(row.getPhysicalQty()) - nz(row.getLockedQty());
            if (free <= 0) {
                continue;
            }
            int take = Math.min(free, remaining);
            row.setLockedQty(nz(row.getLockedQty()) + take);
            stockMapper.updateById(row);
            InvLock lock = new InvLock();
            lock.setSkuId(skuId);
            lock.setWarehouseId(row.getWarehouseId());
            lock.setBatchNo(row.getBatchNo());
            lock.setChannel(channel);
            lock.setQty(take);
            lock.setBizNo(bizNo);
            lock.setStatus("LOCKED");
            lockMapper.insert(lock);
            remaining -= take;
        }
        if (remaining > 0) {
            throw new BizException(ErrorCode.STOCK_NOT_ENOUGH);
        }
    }

    @Transactional
    public void releaseStock(String bizNo) {
        List<InvLock> locks = lockMapper.selectList(new LambdaQueryWrapper<InvLock>()
                .eq(InvLock::getBizNo, bizNo).eq(InvLock::getStatus, "LOCKED"));
        for (InvLock lock : locks) {
            InvStock stock = findStock(lock.getSkuId(), lock.getWarehouseId(), lock.getBatchNo());
            if (stock != null) {
                stock.setLockedQty(Math.max(0, nz(stock.getLockedQty()) - nz(lock.getQty())));
                stockMapper.updateById(stock);
            }
            lock.setStatus("RELEASED");
            lockMapper.updateById(lock);
        }
    }

    @Transactional
    public void deductStock(String bizNo, String operator) {
        List<InvLock> locks = lockMapper.selectList(new LambdaQueryWrapper<InvLock>()
                .eq(InvLock::getBizNo, bizNo).eq(InvLock::getStatus, "LOCKED"));
        for (InvLock lock : locks) {
            InvStock stock = findStock(lock.getSkuId(), lock.getWarehouseId(), lock.getBatchNo());
            if (stock == null) {
                continue;
            }
            int before = nz(stock.getPhysicalQty());
            int qty = nz(lock.getQty());
            if (before < qty) {
                throw new BizException(ErrorCode.STOCK_NOT_ENOUGH, "实物库存不足，无法扣减");
            }
            stock.setPhysicalQty(before - qty);
            stock.setLockedQty(Math.max(0, nz(stock.getLockedQty()) - qty));
            stockMapper.updateById(stock);
            lock.setStatus("DEDUCTED");
            lockMapper.updateById(lock);
            txn(lock.getSkuId(), lock.getWarehouseId(), lock.getBatchNo(), "ORDER_OUT",
                    -qty, before, before - qty, bizNo, "订单发货扣减", operator);
        }
    }

    // ------------------------- 入库 / 出库 -------------------------
    @Transactional
    public void inbound(Long skuId, Long warehouseId, String batchNo, int qty, String bizNo, String txnType, String remark) {
        if (qty <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "入库数量必须大于 0");
        }
        InvStock stock = findStock(skuId, warehouseId, batchNo);
        int before;
        if (stock == null) {
            stock = new InvStock();
            stock.setSkuId(skuId);
            stock.setWarehouseId(warehouseId);
            stock.setBatchNo(batchNo == null || batchNo.isBlank() ? codeGenerator.batchNo("D") : batchNo);
            stock.setPhysicalQty(qty);
            stock.setLockedQty(0);
            stock.setInTransitQty(0);
            stock.setSafetyQty(paramService.getInt("stock.safety_qty", 20));
            before = 0;
            stockMapper.insert(stock);
        } else {
            before = nz(stock.getPhysicalQty());
            stock.setPhysicalQty(before + qty);
            stockMapper.updateById(stock);
        }
        txn(skuId, warehouseId, stock.getBatchNo(), txnType == null ? "PROD_IN" : txnType,
                qty, before, before + qty, bizNo, remark, UserContext.getUsername());
    }

    @Transactional
    public void outbound(Long skuId, Long warehouseId, String batchNo, int qty, String txnType, String remark) {
        InvStock stock = findStock(skuId, warehouseId, batchNo);
        if (stock == null || nz(stock.getPhysicalQty()) - nz(stock.getLockedQty()) < qty) {
            throw new BizException(ErrorCode.STOCK_NOT_ENOUGH);
        }
        int before = nz(stock.getPhysicalQty());
        stock.setPhysicalQty(before - qty);
        stockMapper.updateById(stock);
        txn(skuId, warehouseId, stock.getBatchNo(), txnType == null ? "MANUAL_OUT" : txnType,
                -qty, before, before - qty, null, remark, UserContext.getUsername());
    }

    private void txn(Long skuId, Long warehouseId, String batchNo, String type, int qty,
                     int before, int after, String bizNo, String remark, String operator) {
        InvTxn txn = new InvTxn();
        txn.setSkuId(skuId);
        txn.setWarehouseId(warehouseId);
        txn.setBatchNo(batchNo);
        txn.setTxnType(type);
        txn.setQty(qty);
        txn.setBeforeQty(before);
        txn.setAfterQty(after);
        txn.setBizNo(bizNo);
        txn.setRemark(remark);
        txn.setOperator(operator);
        txnMapper.insert(txn);
    }

    private InvStock findStock(Long skuId, Long warehouseId, String batchNo) {
        LambdaQueryWrapper<InvStock> w = new LambdaQueryWrapper<InvStock>()
                .eq(InvStock::getSkuId, skuId).eq(warehouseId != null, InvStock::getWarehouseId, warehouseId);
        if (batchNo != null && !batchNo.isBlank()) {
            w.eq(InvStock::getBatchNo, batchNo);
        }
        w.last("limit 1");
        return stockMapper.selectOne(w);
    }

    // ------------------------- 渠道分配 -------------------------
    public List<Map<String, Object>> channelAlloc(Long skuId) {
        List<InvChannelAlloc> allocs = allocMapper.selectList(new LambdaQueryWrapper<InvChannelAlloc>()
                .eq(skuId != null, InvChannelAlloc::getSkuId, skuId));
        List<Map<String, Object>> list = new ArrayList<>();
        for (String channel : List.of("RETAIL", "WHOLESALE", "AGENT")) {
            InvChannelAlloc alloc = allocs.stream().filter(a -> channel.equals(a.getChannel())).findFirst().orElse(null);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", alloc == null ? null : alloc.getId());
            m.put("skuId", skuId);
            m.put("channel", channel);
            m.put("ratio", alloc == null ? 100 : alloc.getRatio());
            list.add(m);
        }
        return list;
    }

    @Transactional
    public void saveChannelAlloc(Long skuId, List<Map<String, Object>> items) {
        BigDecimal sum = BigDecimal.ZERO;
        for (Map<String, Object> item : items) {
            BigDecimal ratio = new BigDecimal(String.valueOf(item.getOrDefault("ratio", 0)));
            sum = sum.add(ratio);
        }
        if (sum.compareTo(new BigDecimal("100")) != 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "三渠道分配比例合计必须为 100%");
        }
        for (Map<String, Object> item : items) {
            String channel = String.valueOf(item.get("channel"));
            InvChannelAlloc alloc = allocMapper.selectOne(new LambdaQueryWrapper<InvChannelAlloc>()
                    .eq(InvChannelAlloc::getSkuId, skuId).eq(InvChannelAlloc::getChannel, channel).last("limit 1"));
            if (alloc == null) {
                alloc = new InvChannelAlloc();
                alloc.setSkuId(skuId);
                alloc.setChannel(channel);
                alloc.setRatio(new BigDecimal(String.valueOf(item.get("ratio"))));
                allocMapper.insert(alloc);
            } else {
                alloc.setRatio(new BigDecimal(String.valueOf(item.get("ratio"))));
                allocMapper.updateById(alloc);
            }
        }
    }

    // ------------------------- 盘点 / 报损 / 调拨 -------------------------
    public PageResult<InvCheck> checkPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        Page<InvCheck> page = checkMapper.selectPage(new Page<>(pageNo, size),
                new LambdaQueryWrapper<InvCheck>().orderByDesc(InvCheck::getId));
        return PageResult.of(page.getRecords(), page.getTotal(), pageNo, size);
    }

    @Transactional
    public InvCheck createCheck(Map<String, Object> req) {
        InvCheck check = new InvCheck();
        check.setCheckNo(codeGenerator.orderNo("CK"));
        check.setWarehouseId(lng(req.get("warehouseId")));
        check.setCheckType(str(req.get("checkType")) == null ? "SAMPLE" : str(req.get("checkType")));
        check.setStatus("DRAFT");
        check.setCreator(UserContext.getUsername());
        checkMapper.insert(check);
        List<Map<String, Object>> items = list(req.get("items"));
        int diff = 0;
        for (Map<String, Object> item : items) {
            Long skuId = lng(item.get("skuId"));
            String batchNo = str(item.get("batchNo"));
            InvStock stock = findStock(skuId, check.getWarehouseId(), batchNo);
            int book = stock == null ? 0 : nz(stock.getPhysicalQty());
            int actual = (int) num(item.get("actualQty"), 0);
            InvCheckItem ci = new InvCheckItem();
            ci.setCheckId(check.getId());
            ci.setSkuId(skuId);
            ci.setBatchNo(batchNo == null ? (stock == null ? "DEFAULT" : stock.getBatchNo()) : batchNo);
            ci.setBookQty(book);
            ci.setActualQty(actual);
            ci.setDiffQty(actual - book);
            checkItemMapper.insert(ci);
            if (actual != book) {
                diff++;
            }
        }
        check.setDiffCount(diff);
        checkMapper.updateById(check);
        return check;
    }

    public List<InvCheckItem> checkItems(Long checkId) {
        return checkItemMapper.selectList(new LambdaQueryWrapper<InvCheckItem>().eq(InvCheckItem::getCheckId, checkId));
    }

    public void submitCheck(Long id) {
        InvCheck check = checkMapper.selectById(id);
        if (check == null || !"DRAFT".equals(check.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "盘点单状态不允许提交");
        }
        check.setStatus("SUBMITTED");
        checkMapper.updateById(check);
    }

    @Transactional
    public void approveCheck(Long id) {
        InvCheck check = checkMapper.selectById(id);
        if (check == null || !"SUBMITTED".equals(check.getStatus())) {
            throw new BizException(ErrorCode.STOCK_DIFF_PENDING);
        }
        for (InvCheckItem item : checkItems(id)) {
            InvStock stock = findStock(item.getSkuId(), check.getWarehouseId(), item.getBatchNo());
            int before = stock == null ? 0 : nz(stock.getPhysicalQty());
            if (stock == null) {
                stock = new InvStock();
                stock.setSkuId(item.getSkuId());
                stock.setWarehouseId(check.getWarehouseId());
                stock.setBatchNo(item.getBatchNo());
                stock.setPhysicalQty(item.getActualQty());
                stock.setLockedQty(0);
                stock.setInTransitQty(0);
                stock.setSafetyQty(paramService.getInt("stock.safety_qty", 20));
                stockMapper.insert(stock);
            } else {
                stock.setPhysicalQty(item.getActualQty());
                stockMapper.updateById(stock);
            }
            if (item.getDiffQty() != 0) {
                txn(item.getSkuId(), check.getWarehouseId(), item.getBatchNo(), "CHECK",
                        item.getDiffQty(), before, item.getActualQty(), check.getCheckNo(), "盘点差异调整",
                        UserContext.getUsername());
            }
        }
        check.setStatus("APPROVED");
        check.setApprover(UserContext.getUsername());
        check.setApprovedAt(LocalDateTime.now());
        checkMapper.updateById(check);
    }

    public PageResult<InvLoss> lossPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        Page<InvLoss> page = lossMapper.selectPage(new Page<>(pageNo, size),
                new LambdaQueryWrapper<InvLoss>().orderByDesc(InvLoss::getId));
        return PageResult.of(page.getRecords(), page.getTotal(), pageNo, size);
    }

    public InvLoss createLoss(Map<String, Object> req) {
        InvLoss loss = new InvLoss();
        loss.setLossNo(codeGenerator.orderNo("LS"));
        loss.setWarehouseId(lng(req.get("warehouseId")));
        loss.setSkuId(lng(req.get("skuId")));
        loss.setQty((int) num(req.get("qty"), 0));
        loss.setReason(str(req.get("reason")) == null ? "DEFECT" : str(req.get("reason")));
        loss.setStatus("PENDING");
        loss.setCreator(UserContext.getUsername());
        lossMapper.insert(loss);
        return loss;
    }

    @Transactional
    public void approveLoss(Long id) {
        InvLoss loss = lossMapper.selectById(id);
        if (loss == null || !"PENDING".equals(loss.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "报损单状态不允许审批");
        }
        List<InvStock> stocks = stockMapper.selectList(new LambdaQueryWrapper<InvStock>()
                .eq(InvStock::getWarehouseId, loss.getWarehouseId())
                .eq(InvStock::getSkuId, loss.getSkuId()).orderByAsc(InvStock::getId));
        int remaining = chance(loss.getQty(), stocks);
        if (remaining > 0) {
            throw new BizException(ErrorCode.STOCK_NOT_ENOUGH);
        }
        loss.setStatus("APPROVED");
        loss.setApprover(UserContext.getUsername());
        lossMapper.updateById(loss);
    }

    private int chance(int qty, List<InvStock> stocks) {
        int remaining = qty;
        for (InvStock stock : stocks) {
            if (remaining <= 0) {
                break;
            }
            int free = nz(stock.getPhysicalQty()) - nz(stock.getLockedQty());
            int take = Math.min(free, remaining);
            if (take <= 0) {
                continue;
            }
            int before = nz(stock.getPhysicalQty());
            stock.setPhysicalQty(before - take);
            stockMapper.updateById(stock);
            txn(stock.getSkuId(), stock.getWarehouseId(), stock.getBatchNo(), "LOSS",
                    -take, before, before - take, null, "报损", UserContext.getUsername());
            remaining -= take;
        }
        return remaining;
    }

    public PageResult<InvTransfer> transferPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        Page<InvTransfer> page = transferMapper.selectPage(new Page<>(pageNo, size),
                new LambdaQueryWrapper<InvTransfer>().orderByDesc(InvTransfer::getId));
        return PageResult.of(page.getRecords(), page.getTotal(), pageNo, size);
    }

    @Transactional
    public InvTransfer createTransfer(Map<String, Object> req) {
        InvTransfer transfer = new InvTransfer();
        transfer.setTransferNo(codeGenerator.orderNo("TR"));
        transfer.setFromWarehouseId(lng(req.get("fromWarehouseId")));
        transfer.setToWarehouseId(lng(req.get("toWarehouseId")));
        transfer.setStatus("PENDING");
        transfer.setCreator(UserContext.getUsername());
        transferMapper.insert(transfer);
        for (Map<String, Object> item : list(req.get("items"))) {
            InvTransferItem ti = new InvTransferItem();
            ti.setTransferId(transfer.getId());
            ti.setSkuId(lng(item.get("skuId")));
            ti.setQty((int) num(item.get("qty"), 0));
            transferItemMapper.insert(ti);
        }
        return transfer;
    }

    @Transactional
    public void approveTransfer(Long id) {
        InvTransfer transfer = transferMapper.selectById(id);
        if (transfer == null || !"PENDING".equals(transfer.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "调拨单状态不允许审批");
        }
        List<InvTransferItem> items = transferItemMapper.selectList(new LambdaQueryWrapper<InvTransferItem>()
                .eq(InvTransferItem::getTransferId, id));
        for (InvTransferItem item : items) {
            List<InvStock> stocks = stockMapper.selectList(new LambdaQueryWrapper<InvStock>()
                    .eq(InvStock::getWarehouseId, transfer.getFromWarehouseId())
                    .eq(InvStock::getSkuId, item.getSkuId()).orderByAsc(InvStock::getId));
            int remaining = item.getQty();
            for (InvStock stock : stocks) {
                if (remaining <= 0) {
                    break;
                }
                int free = nz(stock.getPhysicalQty()) - nz(stock.getLockedQty());
                int take = Math.min(free, remaining);
                if (take <= 0) {
                    continue;
                }
                int before = nz(stock.getPhysicalQty());
                stock.setPhysicalQty(before - take);
                stockMapper.updateById(stock);
                txn(item.getSkuId(), transfer.getFromWarehouseId(), stock.getBatchNo(), "TRANSFER_OUT",
                        -take, before, before - take, transfer.getTransferNo(), "调拨出库", UserContext.getUsername());
                inbound(item.getSkuId(), transfer.getToWarehouseId(), stock.getBatchNo(), take,
                        transfer.getTransferNo(), "TRANSFER_IN", "调拨入库");
                remaining -= take;
            }
            if (remaining > 0) {
                throw new BizException(ErrorCode.STOCK_NOT_ENOUGH);
            }
        }
        transfer.setStatus("APPROVED");
        transfer.setApprover(UserContext.getUsername());
        transferMapper.updateById(transfer);
    }

    // ------------------------- 预警 / 对账 -------------------------
    public Map<String, Object> alerts() {
        List<InvStock> stocks = stockMapper.selectList(null);
        Map<Long, List<InvStock>> bySku = stocks.stream().collect(Collectors.groupingBy(InvStock::getSkuId));
        List<Map<String, Object>> low = new ArrayList<>();
        List<Map<String, Object>> out = new ArrayList<>();
        List<Map<String, Object>> slow = new ArrayList<>();
        List<Map<String, Object>> over = new ArrayList<>();
        LocalDateTime monthAgo = LocalDateTime.now().minusDays(30);
        for (Map.Entry<Long, List<InvStock>> e : bySku.entrySet()) {
            PdSku sku = skuMapper.selectById(e.getKey());
            if (sku == null) {
                continue;
            }
            PdSpu spu = spuMapper.selectById(sku.getSpuId());
            int physical = e.getValue().stream().mapToInt(s -> nz(s.getPhysicalQty())).sum();
            int safety = paramService.getInt("stock.safety_qty", 20);
            Map<String, Object> row = Map.of("skuId", sku.getId(), "skuCode", sku.getSkuCode(),
                    "spuName", spu == null ? "-" : spu.getName(), "physical", physical, "safety", safety);
            if (physical <= 0) {
                out.add(row);
            } else if (physical <= safety) {
                low.add(row);
            }
            if (physical > safety * 5) {
                over.add(row);
            }
            long recentOut = txnMapper.selectCount(new LambdaQueryWrapper<InvTxn>()
                    .eq(InvTxn::getSkuId, sku.getId()).eq(InvTxn::getTxnType, "ORDER_OUT")
                    .ge(InvTxn::getCreatedAt, monthAgo));
            if (recentOut == 0 && physical > 0) {
                slow.add(row);
            }
        }
        List<Map<String, Object>> breakSize = breakSize();
        return Map.of("lowStock", low, "outOfStock", out, "slowMoving", slow,
                "overStock", over, "breakSize", breakSize);
    }

    private List<Map<String, Object>> breakSize() {
        List<PdSpu> spus = spuMapper.selectList(new LambdaQueryWrapper<PdSpu>().eq(PdSpu::getStatus, "ON_SHELF"));
        List<Map<String, Object>> result = new ArrayList<>();
        Map<Long, PdSize> sizes = sizeMapper.selectList(null).stream()
                .collect(Collectors.toMap(PdSize::getId, s -> s, (a, b) -> a));
        for (PdSpu spu : spus) {
            List<PdSku> skus = skuMapper.selectList(new LambdaQueryWrapper<PdSku>().eq(PdSku::getSpuId, spu.getId()));
            if (skus.isEmpty()) {
                continue;
            }
            List<String> missing = new ArrayList<>();
            for (PdSku sku : skus) {
                if (availableRaw(sku.getId(), "RETAIL") <= 0) {
                    PdSize size = sku.getSizeId() == null ? null : sizes.get(sku.getSizeId());
                    missing.add(size == null ? sku.getSkuCode() : size.getSizeName());
                }
            }
            if (!missing.isEmpty() && missing.size() < skus.size()) {
                result.add(Map.of("spuId", spu.getId(), "spuName", spu.getName(),
                        "totalSizes", skus.size(), "missingSizes", missing));
            }
        }
        return result;
    }

    public Map<String, Object> reconcile() {
        List<InvStock> stocks = stockMapper.selectList(null);
        List<Map<String, Object>> issues = new ArrayList<>();
        for (InvStock s : stocks) {
            int physical = nz(s.getPhysicalQty());
            int locked = nz(s.getLockedQty());
            if (physical < 0 || locked < 0 || locked > physical) {
                issues.add(Map.of("skuId", s.getSkuId(), "batchNo", String.valueOf(s.getBatchNo()),
                        "physical", physical, "locked", locked,
                        "message", "实物/锁定口径异常"));
            }
        }
        return Map.of("checked", stocks.size(), "issues", issues, "passed", issues.isEmpty());
    }

    @Scheduled(cron = "0 30 2 * * ?")
    public void dailyReconcile() {
        List<PlatformTenant> tenants = tenantMapper.selectList(null);
        for (PlatformTenant tenant : tenants) {
            if (!"active".equals(tenant.getStatus()) && !"trial".equals(tenant.getStatus())) {
                continue;
            }
            try {
                TenantScope.run(tenant.getId(), () -> {
                    Map<String, Object> result = reconcile();
                    if (!Boolean.TRUE.equals(result.get("passed"))) {
                        log.warn("租户 {} 库存对账异常: {}", tenant.getTenantCode(), result.get("issues"));
                    }
                });
            } catch (Exception e) {
                log.warn("租户 {} 库存对账失败: {}", tenant.getTenantCode(), e.getMessage());
            }
        }
    }

    public PageResult<InvTxn> txnPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<InvTxn> w = new LambdaQueryWrapper<>();
        if (p.get("skuId") != null) {
            w.eq(InvTxn::getSkuId, lng(p.get("skuId")));
        }
        if (str(p.get("txnType")) != null) {
            w.eq(InvTxn::getTxnType, p.get("txnType"));
        }
        w.orderByDesc(InvTxn::getId);
        Page<InvTxn> page = txnMapper.selectPage(new Page<>(pageNo, size), w);
        return PageResult.of(page.getRecords(), page.getTotal(), pageNo, size);
    }

    private Map<String, Object> toMap(Object bean) {
        return objectMapper.convertValue(bean, new TypeReference<LinkedHashMap<String, Object>>() {
        });
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> list(Object v) {
        if (v instanceof List<?> l) {
            return l.stream().filter(Map.class::isInstance).map(o -> (Map<String, Object>) o).toList();
        }
        return List.of();
    }

    private int nz(Integer v) {
        return v == null ? 0 : v;
    }

    private Long lng(Object v) {
        return v == null || String.valueOf(v).isBlank() ? null : Long.valueOf(String.valueOf(v));
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    private long num(Object v, long def) {
        if (v == null || String.valueOf(v).isBlank()) {
            return def;
        }
        try {
            return Long.parseLong(String.valueOf(v));
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
