package com.sockbrand.modules.fulfill.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.context.UserContext;
import com.sockbrand.common.util.CodeGenerator;
import com.sockbrand.modules.fulfill.entity.*;
import com.sockbrand.modules.fulfill.mapper.*;
import com.sockbrand.modules.inventory.entity.InvCheck;
import com.sockbrand.modules.inventory.entity.InvWarehouse;
import com.sockbrand.modules.inventory.mapper.InvCheckMapper;
import com.sockbrand.modules.inventory.mapper.InvWarehouseMapper;
import com.sockbrand.modules.inventory.service.InventoryService;
import com.sockbrand.modules.order.entity.OrdItem;
import com.sockbrand.modules.order.entity.OrdOrder;
import com.sockbrand.modules.order.mapper.OrdItemMapper;
import com.sockbrand.modules.order.mapper.OrdOrderMapper;
import com.sockbrand.modules.order.service.OrderService;
import com.sockbrand.modules.product.entity.PdColor;
import com.sockbrand.modules.product.entity.PdSize;
import com.sockbrand.modules.product.entity.PdSku;
import com.sockbrand.modules.product.mapper.PdColorMapper;
import com.sockbrand.modules.product.mapper.PdSizeMapper;
import com.sockbrand.modules.product.mapper.PdSkuMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class FulfillService {

    private final FulPickTaskMapper pickTaskMapper;
    private final FulPickItemMapper pickItemMapper;
    private final FulPackageMapper packageMapper;
    private final FulShipmentMapper shipmentMapper;
    private final FulReturnMapper returnMapper;
    private final FulReturnItemMapper returnItemMapper;
    private final OrdOrderMapper orderMapper;
    private final OrdItemMapper orderItemMapper;
    private final PdSkuMapper skuMapper;
    private final PdColorMapper colorMapper;
    private final PdSizeMapper sizeMapper;
    private final InvWarehouseMapper warehouseMapper;
    private final InvCheckMapper checkMapper;
    private final InventoryService inventoryService;
    private final OrderService orderService;
    private final CodeGenerator codeGenerator;
    private final ObjectMapper objectMapper;

    public Map<String, Object> workbench() {
        Long pendingPick = pickTaskMapper.selectCount(new LambdaQueryWrapper<FulPickTask>()
                .eq(FulPickTask::getStatus, "PENDING"));
        Long picking = pickTaskMapper.selectCount(new LambdaQueryWrapper<FulPickTask>()
                .eq(FulPickTask::getStatus, "PICKING"));
        Long packed = packageMapper.selectCount(new LambdaQueryWrapper<FulPackage>()
                .eq(FulPackage::getStatus, "PACKED"));
        Long returns = returnMapper.selectCount(new LambdaQueryWrapper<FulReturn>()
                .eq(FulReturn::getStatus, "SIGNED"));
        Long checks = checkMapper.selectCount(new LambdaQueryWrapper<InvCheck>()
                .eq(InvCheck::getStatus, "SUBMITTED"));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("pendingPick", pendingPick);
        m.put("picking", picking);
        m.put("packed", packed);
        m.put("returnQc", returns);
        m.put("checkPending", checks);
        return m;
    }

    public PageResult<Map<String, Object>> pickTaskPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<FulPickTask> w = new LambdaQueryWrapper<>();
        if (str(p.get("status")) != null) {
            w.eq(FulPickTask::getStatus, p.get("status"));
        }
        w.orderByAsc(FulPickTask::getId);
        Page<FulPickTask> page = pickTaskMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> list = page.getRecords().stream().map(t -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("task", t);
            OrdOrder order = orderMapper.selectById(t.getOrderId());
            m.put("orderNo", order == null ? null : order.getOrderNo());
            m.put("orderType", order == null ? null : order.getOrderType());
            m.put("receiver", order == null ? null : order.getReceiverName());
            m.put("items", pickItems(t.getId()));
            return m;
        }).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    public Map<String, Object> pickTask(Long id) {
        FulPickTask task = pickTaskMapper.selectById(id);
        if (task == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "拣货任务不存在");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("task", task);
        m.put("order", orderService.detail(task.getOrderId()));
        m.put("items", pickItems(id));
        return m;
    }

    public List<FulPickItem> pickItems(Long taskId) {
        return pickItemMapper.selectList(new LambdaQueryWrapper<FulPickItem>().eq(FulPickItem::getTaskId, taskId));
    }

    @Transactional
    public void startPick(Long taskId) {
        FulPickTask task = pickTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        if ("PENDING".equals(task.getStatus())) {
            task.setStatus("PICKING");
            task.setPickerId(UserContext.getUserId());
            task.setPickerName(UserContext.getUsername());
            pickTaskMapper.updateById(task);
            OrdOrder order = orderMapper.selectById(task.getOrderId());
            if (order != null) {
                order.setStatus("PICKING");
                orderMapper.updateById(order);
            }
        }
    }

    /**
     * 扫码核对：SKU 编码与数量必须匹配，错扫直接阻断。
     */
    @Transactional
    public Map<String, Object> scan(Long taskId, String skuCode, int qty) {
        FulPickTask task = pickTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        if (!"PICKING".equals(task.getStatus()) && !"PENDING".equals(task.getStatus())) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID, "任务状态不允许扫码");
        }
        if ("PENDING".equals(task.getStatus())) {
            startPick(taskId);
        }
        List<FulPickItem> items = pickItems(taskId);
        FulPickItem target = items.stream().filter(i -> skuCode.equals(i.getSkuCode())).findFirst().orElse(null);
        if (target == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "错扫：该 SKU 不属于本拣货任务");
        }
        int remain = target.getQty() - (target.getPickedQty() == null ? 0 : target.getPickedQty());
        if (qty > remain) {
            throw new BizException(ErrorCode.PARAM_ERROR, "数量超出待拣数量，剩余 " + remain);
        }
        target.setPickedQty((target.getPickedQty() == null ? 0 : target.getPickedQty()) + qty);
        pickItemMapper.updateById(target);
        boolean allPicked = pickItems(taskId).stream()
                .allMatch(i -> (i.getPickedQty() == null ? 0 : i.getPickedQty()) >= i.getQty());
        if (allPicked) {
            task.setStatus("PICKED");
            pickTaskMapper.updateById(task);
        }
        return Map.of("item", target, "allPicked", allPicked);
    }

    @Transactional
    public void shortage(Long taskId, Long itemId, int diffQty, String reason) {
        FulPickItem item = pickItemMapper.selectById(itemId);
        if (item == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        item.setDiffQty(diffQty);
        pickItemMapper.updateById(item);
        FulPickTask task = pickTaskMapper.selectById(taskId);
        task.setStatus("DIFF");
        task.setRemark(reason);
        pickTaskMapper.updateById(task);
        OrdOrder order = orderMapper.selectById(task.getOrderId());
        order.setStatus("STOCK_SHORT");
        order.setRemark((order.getRemark() == null ? "" : order.getRemark()) + " 缺货：" + reason);
        orderMapper.updateById(order);
    }

    @Transactional
    public Map<String, Object> pack(Long orderId, BigDecimal weight, String expressCompany, String expressNo) {
        OrdOrder order = orderService.requireOrder(orderId);
        if (!Set.of("PAID", "PICKED", "PICKING").contains(order.getStatus())) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        FulPackage pkg = packageMapper.selectOne(new LambdaQueryWrapper<FulPackage>()
                .eq(FulPackage::getOrderId, orderId).last("limit 1"));
        if (pkg == null) {
            pkg = new FulPackage();
            pkg.setOrderId(orderId);
            pkg.setPackageNo(codeGenerator.orderNo("BG"));
        }
        pkg.setWeight(weight);
        pkg.setExpressCompany(expressCompany);
        pkg.setExpressNo(expressNo);
        pkg.setStatus("PACKED");
        if (pkg.getId() == null) {
            packageMapper.insert(pkg);
        } else {
            packageMapper.updateById(pkg);
        }
        order.setStatus("PACKED");
        orderMapper.updateById(order);
        return Map.of("package", pkg);
    }

    @Transactional
    public void ship(Long orderId, String expressCompany, String expressNo) {
        OrdOrder order = orderService.requireOrder(orderId);
        orderService.ship(orderId, expressCompany, expressNo);
        FulPackage pkg = packageMapper.selectOne(new LambdaQueryWrapper<FulPackage>()
                .eq(FulPackage::getOrderId, orderId).last("limit 1"));
        if (pkg == null) {
            pkg = new FulPackage();
            pkg.setOrderId(orderId);
            pkg.setPackageNo(codeGenerator.orderNo("BG"));
        }
        pkg.setExpressCompany(expressCompany);
        pkg.setExpressNo(expressNo);
        pkg.setStatus("SHIPPED");
        if (pkg.getId() == null) {
            packageMapper.insert(pkg);
        } else {
            packageMapper.updateById(pkg);
        }
        FulShipment shipment = new FulShipment();
        shipment.setOrderId(orderId);
        shipment.setExpressCompany(expressCompany);
        shipment.setExpressNo(expressNo);
        shipment.setStatus("IN_TRANSIT");
        shipment.setTraces(traces("已揽收", "快递员已揽收包裹"));
        shipmentMapper.insert(shipment);
        order.setStatus("SHIPPED");
        orderMapper.updateById(order);
    }

    public Map<String, Object> logistics(Long orderId) {
        OrdOrder order = orderService.requireOrder(orderId);
        FulShipment shipment = shipmentMapper.selectOne(new LambdaQueryWrapper<FulShipment>()
                .eq(FulShipment::getOrderId, orderId).orderByDesc(FulShipment::getId).last("limit 1"));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("orderNo", order.getOrderNo());
        m.put("orderStatus", order.getStatus());
        m.put("shipment", shipment);
        return m;
    }

    private String traces(String status, String desc) {
        try {
            return objectMapper.writeValueAsString(List.of(Map.of(
                    "time", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                    "status", status, "desc", desc)));
        } catch (Exception e) {
            return "[]";
        }
    }

    // ------------------------- 退货入库 -------------------------
    public PageResult<Map<String, Object>> returnPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        Page<FulReturn> page = returnMapper.selectPage(new Page<>(pageNo, size),
                new LambdaQueryWrapper<FulReturn>().orderByDesc(FulReturn::getId));
        List<Map<String, Object>> list = page.getRecords().stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("ret", r);
            OrdOrder order = orderMapper.selectById(r.getOrderId());
            m.put("orderNo", order == null ? null : order.getOrderNo());
            m.put("items", returnItemMapper.selectList(new LambdaQueryWrapper<FulReturnItem>()
                    .eq(FulReturnItem::getReturnId, r.getId())));
            return m;
        }).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    @Transactional
    public FulReturn signReturn(Long orderId, Long refundId, List<Map<String, Object>> items) {
        OrdOrder order = orderService.requireOrder(orderId);
        FulReturn ret = new FulReturn();
        ret.setReturnNo(codeGenerator.orderNo("RT"));
        ret.setOrderId(orderId);
        ret.setRefundId(refundId);
        ret.setStatus("SIGNED");
        returnMapper.insert(ret);
        if (items == null || items.isEmpty()) {
            List<OrdItem> orderItems = orderItemMapper.selectList(new LambdaQueryWrapper<OrdItem>()
                    .eq(OrdItem::getOrderId, orderId));
            for (OrdItem item : orderItems) {
                FulReturnItem ri = new FulReturnItem();
                ri.setReturnId(ret.getId());
                ri.setSkuId(item.getSkuId());
                ri.setQty(item.getQty() - (item.getRefundQty() == null ? 0 : item.getRefundQty()));
                returnItemMapper.insert(ri);
            }
        } else {
            for (Map<String, Object> item : items) {
                FulReturnItem ri = new FulReturnItem();
                ri.setReturnId(ret.getId());
                ri.setSkuId(Long.valueOf(String.valueOf(item.get("skuId"))));
                ri.setQty(Integer.parseInt(String.valueOf(item.getOrDefault("qty", 1))));
                returnItemMapper.insert(ri);
            }
        }
        order.setStatus("AFTER_SALE");
        orderMapper.updateById(order);
        return ret;
    }

    /**
     * 质检分级：可再售回成品仓，降级退仓，报损不回库存。
     */
    @Transactional
    public void qcReturn(Long returnId, String qcResult, String remark) {
        FulReturn ret = returnMapper.selectById(returnId);
        if (ret == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        if (!Set.of("SIGNED", "QC").contains(ret.getStatus())) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        List<FulReturnItem> items = returnItemMapper.selectList(new LambdaQueryWrapper<FulReturnItem>()
                .eq(FulReturnItem::getReturnId, returnId));
        InvWarehouse finished = warehouseMapper.selectOne(new LambdaQueryWrapper<InvWarehouse>()
                .eq(InvWarehouse::getType, "FINISHED").last("limit 1"));
        InvWarehouse returnWh = warehouseMapper.selectOne(new LambdaQueryWrapper<InvWarehouse>()
                .eq(InvWarehouse::getType, "RETURN").last("limit 1"));
        for (FulReturnItem item : items) {
            String itemResult = qcResult == null ? item.getQcResult() : qcResult;
            if (itemResult == null) {
                itemResult = "RESELL";
            }
            item.setQcResult(itemResult);
            returnItemMapper.updateById(item);
            if ("RESELL".equals(itemResult) && finished != null) {
                inventoryService.inbound(item.getSkuId(), finished.getId(),
                        codeGenerator.batchNo("R"), item.getQty(), ret.getReturnNo(), "RETURN_IN", "退货质检可再售");
            } else if ("DEGRADE".equals(itemResult) && returnWh != null) {
                inventoryService.inbound(item.getSkuId(), returnWh.getId(),
                        codeGenerator.batchNo("D"), item.getQty(), ret.getReturnNo(), "RETURN_IN", "退货降级入退货仓");
            }
        }
        ret.setStatus("STORED");
        ret.setQcResult(qcResult);
        ret.setQcRemark(remark);
        returnMapper.updateById(ret);
        if (ret.getRefundId() != null) {
            orderService.markReturnRefunded(ret.getRefundId());
        }
    }

    private Long num(Object v, long def) {
        if (v == null || String.valueOf(v).isBlank()) {
            return def;
        }
        try {
            return Long.parseLong(String.valueOf(v));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }
}
