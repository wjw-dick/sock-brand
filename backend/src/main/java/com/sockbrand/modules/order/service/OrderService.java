package com.sockbrand.modules.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.context.UserContext;
import com.sockbrand.common.idempotent.IdempotentService;
import com.sockbrand.common.lock.LockService;
import com.sockbrand.common.util.CodeGenerator;
import com.sockbrand.common.util.MaskUtil;
import com.sockbrand.common.util.TenantScope;
import com.sockbrand.modules.distribution.entity.DistCommission;
import com.sockbrand.modules.distribution.entity.DistCommissionRule;
import com.sockbrand.modules.distribution.entity.DistDistributor;
import com.sockbrand.modules.distribution.entity.DistLevel;
import com.sockbrand.modules.distribution.mapper.DistCommissionMapper;
import com.sockbrand.modules.distribution.mapper.DistCommissionRuleMapper;
import com.sockbrand.modules.distribution.mapper.DistDistributorMapper;
import com.sockbrand.modules.distribution.mapper.DistLevelMapper;
import com.sockbrand.modules.fulfill.entity.FulPickItem;
import com.sockbrand.modules.fulfill.entity.FulPickTask;
import com.sockbrand.modules.fulfill.entity.FulShipment;
import com.sockbrand.modules.fulfill.mapper.FulPickItemMapper;
import com.sockbrand.modules.fulfill.mapper.FulPickTaskMapper;
import com.sockbrand.modules.fulfill.mapper.FulShipmentMapper;
import com.sockbrand.modules.inventory.entity.InvWarehouse;
import com.sockbrand.modules.inventory.mapper.InvWarehouseMapper;
import com.sockbrand.modules.inventory.service.InventoryService;
import com.sockbrand.modules.member.entity.MemAddress;
import com.sockbrand.modules.member.entity.MemCoupon;
import com.sockbrand.modules.member.entity.MemCouponTemplate;
import com.sockbrand.modules.member.entity.MemMember;
import com.sockbrand.modules.member.entity.MemPointsLog;
import com.sockbrand.modules.member.mapper.MemAddressMapper;
import com.sockbrand.modules.member.mapper.MemCouponMapper;
import com.sockbrand.modules.member.mapper.MemCouponTemplateMapper;
import com.sockbrand.modules.member.mapper.MemMemberMapper;
import com.sockbrand.modules.member.mapper.MemPointsLogMapper;
import com.sockbrand.modules.order.entity.OrdItem;
import com.sockbrand.modules.order.entity.OrdOrder;
import com.sockbrand.modules.order.entity.OrdPayment;
import com.sockbrand.modules.order.entity.OrdRefund;
import com.sockbrand.modules.order.mapper.OrdItemMapper;
import com.sockbrand.modules.order.mapper.OrdOrderMapper;
import com.sockbrand.modules.order.mapper.OrdPaymentMapper;
import com.sockbrand.modules.order.mapper.OrdRefundMapper;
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
import com.sockbrand.modules.product.service.PriceService;
import com.sockbrand.modules.system.service.ParamService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrdOrderMapper orderMapper;
    private final OrdItemMapper itemMapper;
    private final OrdPaymentMapper paymentMapper;
    private final OrdRefundMapper refundMapper;
    private final PdSkuMapper skuMapper;
    private final PdSpuMapper spuMapper;
    private final PdColorMapper colorMapper;
    private final PdSizeMapper sizeMapper;
    private final PdBomMapper bomMapper;
    private final MemMemberMapper memberMapper;
    private final MemAddressMapper addressMapper;
    private final MemCouponMapper couponMapper;
    private final MemCouponTemplateMapper couponTemplateMapper;
    private final MemPointsLogMapper pointsLogMapper;
    private final DistDistributorMapper distributorMapper;
    private final DistLevelMapper levelMapper;
    private final DistCommissionRuleMapper commissionRuleMapper;
    private final DistCommissionMapper commissionMapper;
    private final FulPickTaskMapper pickTaskMapper;
    private final FulPickItemMapper pickItemMapper;
    private final FulShipmentMapper shipmentMapper;
    private final InvWarehouseMapper warehouseMapper;
    private final InventoryService inventoryService;
    private final PriceService priceService;
    private final ParamService paramService;
    private final PlatformTenantMapper tenantMapper;
    private final CodeGenerator codeGenerator;
    private final IdempotentService idempotentService;
    private final LockService lockService;
    private final ObjectMapper objectMapper;

    private static final Set<String> CLOSABLE = Set.of("PENDING_PAY", "PAID");

    // ------------------------- 下单 -------------------------
    @Transactional
    public Map<String, Object> create(Map<String, Object> req) {
        String type = str(req.get("orderType")) == null ? "RETAIL" : str(req.get("orderType"));
        if (!Set.of("RETAIL", "WHOLESALE", "AGENT").contains(type)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "订单类型不合法");
        }
        String idem = str(req.get("idempotencyKey"));
        if (idem != null && !idem.isBlank()) {
            idempotentService.check("order", idem);
        }
        List<Map<String, Object>> items = list(req.get("items"));
        if (items.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "下单商品不能为空");
        }
        Long memberId = "RETAIL".equals(type) ? UserContext.getMemberId() : lng(req.get("memberId"));
        Long distributorId = "AGENT".equals(type) ? lng(req.get("distributorId")) : null;
        if ("AGENT".equals(type)) {
            if (distributorId == null) {
                distributorId = lng(req.get("distributorId"));
            }
            if (distributorId == null) {
                throw new BizException(ErrorCode.PARAM_ERROR, "代发订单需指定分销商");
            }
        }
        Map<Long, Integer> spuQty = new LinkedHashMap<>();
        List<Line> lines = new ArrayList<>();
        for (Map<String, Object> item : items) {
            Long skuId = lng(item.get("skuId"));
            int qty = (int) num(item.get("qty"), 0);
            if (skuId == null || qty <= 0) {
                throw new BizException(ErrorCode.PARAM_ERROR, "商品与数量不能为空");
            }
            PdSku sku = skuMapper.selectById(skuId);
            if (sku == null || !"active".equals(sku.getStatus())) {
                throw new BizException(ErrorCode.PRODUCT_NOT_FOUND, "SKU 不存在或已停用");
            }
            PdSpu spu = spuMapper.selectById(sku.getSpuId());
            if (spu == null) {
                throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
            }
            if ("RETAIL".equals(type) && !"ON_SHELF".equals(spu.getStatus())) {
                throw new BizException(ErrorCode.PRODUCT_OFF_SHELF);
            }
            Line line = new Line();
            line.sku = sku;
            line.spu = spu;
            line.qty = qty;
            line.channel = type;
            lines.add(line);
            spuQty.merge(spu.getId(), qty, Integer::sum);
        }
        if ("WHOLESALE".equals(type)) {
            for (Map.Entry<Long, Integer> e : spuQty.entrySet()) {
                priceService.assertWholesaleMoq(e.getKey(), e.getValue());
            }
        }
        boolean member = memberId != null;
        BigDecimal total = BigDecimal.ZERO;
        for (Line line : lines) {
            int tierQty = spuQty.getOrDefault(line.spu.getId(), line.qty);
            line.unitPrice = priceService.unitPrice(line.sku, type, tierQty, member);
            line.amount = line.unitPrice.multiply(BigDecimal.valueOf(line.qty));
            total = total.add(line.amount);
        }

        BigDecimal discount = BigDecimal.ZERO;
        MemCoupon coupon = null;
        Long couponId = lng(req.get("couponId"));
        if (couponId != null) {
            coupon = couponMapper.selectById(couponId);
            if (coupon == null || !"UNUSED".equals(coupon.getStatus())
                    || (memberId != null && !memberId.equals(coupon.getMemberId()))) {
                throw new BizException(ErrorCode.PARAM_ERROR, "优惠券不可用");
            }
            MemCouponTemplate template = couponTemplateMapper.selectById(coupon.getTemplateId());
            if (template == null || !"active".equals(template.getStatus())) {
                throw new BizException(ErrorCode.PARAM_ERROR, "优惠券模板已失效");
            }
            if (template.getEndAt() != null && template.getEndAt().isBefore(LocalDateTime.now())) {
                throw new BizException(ErrorCode.PARAM_ERROR, "优惠券已过期");
            }
            if (template.getThresholdAmount() != null && total.compareTo(template.getThresholdAmount()) < 0) {
                throw new BizException(ErrorCode.PARAM_ERROR, "未达到优惠券使用门槛");
            }
            if ("DISCOUNT".equals(template.getType()) && template.getDiscountRate() != null) {
                discount = total.multiply(BigDecimal.ONE.subtract(template.getDiscountRate()))
                        .setScale(2, RoundingMode.HALF_UP);
            } else if ("FULL_REDUCTION".equals(template.getType()) || "NEWCOMER".equals(template.getType())) {
                discount = template.getDiscountAmount() == null ? BigDecimal.ZERO : template.getDiscountAmount();
            } else if ("FREIGHT".equals(template.getType())) {
                discount = BigDecimal.ZERO;
            }
        }
        discount = discount.min(total);

        int usePoints = (int) num(req.get("usePoints"), 0);
        BigDecimal pointsDiscount = BigDecimal.ZERO;
        MemMember memberRow = memberId == null ? null : memberMapper.selectById(memberId);
        if (usePoints > 0 && memberRow != null) {
            usePoints = Math.min(usePoints, memberRow.getPoints() == null ? 0 : memberRow.getPoints());
            BigDecimal maxPointsDiscount = total.subtract(discount).multiply(new BigDecimal("0.1"))
                    .setScale(2, RoundingMode.HALF_UP);
            pointsDiscount = BigDecimal.valueOf(usePoints).multiply(new BigDecimal("0.01"))
                    .min(maxPointsDiscount);
        }
        discount = discount.add(pointsDiscount).min(total);

        BigDecimal freight = BigDecimal.ZERO;
        if ("RETAIL".equals(type)) {
            BigDecimal free = paramService.getDecimal("order.free_freight_amount", new BigDecimal("99"));
            freight = total.compareTo(free) >= 0 ? BigDecimal.ZERO
                    : paramService.getDecimal("order.freight_fee", new BigDecimal("8"));
            if ("FREIGHT".equals(coupon == null ? "" :
                    couponTemplateMapper.selectById(coupon.getTemplateId()).getType())) {
                freight = BigDecimal.ZERO;
            }
        }
        BigDecimal agentFee = "AGENT".equals(type) ? priceService.agentServiceFee() : BigDecimal.ZERO;
        BigDecimal payable = total.subtract(discount).add(freight).add(agentFee).max(BigDecimal.ZERO);

        if ("AGENT".equals(type)) {
            DistDistributor distributor = distributorMapper.selectById(distributorId);
            if (distributor == null || !"active".equals(distributor.getStatus())) {
                throw new BizException(ErrorCode.PARAM_ERROR, "分销商不存在或已停用");
            }
            BigDecimal used = distributor.getUsedCredit() == null ? BigDecimal.ZERO : distributor.getUsedCredit();
            BigDecimal limit = distributor.getCreditLimit() == null ? BigDecimal.ZERO : distributor.getCreditLimit();
            if (limit.compareTo(BigDecimal.ZERO) > 0 && used.add(payable).compareTo(limit) > 0) {
                throw new BizException(ErrorCode.PARAM_ERROR, "超出授信额度，剩余可用 "
                        + limit.subtract(used).toPlainString());
            }
            distributor.setUsedCredit(used.add(payable));
            distributorMapper.updateById(distributor);
        }

        String prefix = "RETAIL".equals(type) ? "R" : "WHOLESALE".equals(type) ? "T" : "A";
        String orderNo = codeGenerator.orderNo(prefix);
        OrdOrder order = new OrdOrder();
        order.setOrderNo(orderNo);
        order.setOrderType(type);
        order.setSource(str(req.get("source")) == null ? ("RETAIL".equals(type) ? "MINI" : "ADMIN") : str(req.get("source")));
        order.setStatus("PENDING_PAY");
        order.setPayStatus("UNPAID");
        order.setMemberId(memberId);
        order.setDistributorId(distributorId);
        applyReceiver(order, req, memberId);
        order.setTotalAmount(total);
        order.setDiscountAmount(discount);
        order.setFreightAmount(freight.add(agentFee));
        order.setPayableAmount(payable);
        order.setPaidAmount(BigDecimal.ZERO);
        order.setDepositAmount("WHOLESALE".equals(type)
                ? payable.multiply(paramService.getDecimal("wholesale.deposit_rate", new BigDecimal("30")))
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);
        order.setCommissionAmount(BigDecimal.ZERO);
        order.setRemark(str(req.get("remark")));
        order.setIdempotentKey(idem);
        orderMapper.insert(order);

        for (Line line : lines) {
            OrdItem item = new OrdItem();
            item.setOrderId(order.getId());
            item.setSkuId(line.sku.getId());
            item.setSpuId(line.spu.getId());
            item.setSpuName(line.spu.getName());
            PdColor color = line.sku.getColorId() == null ? null : colorMapper.selectById(line.sku.getColorId());
            PdSize size = line.sku.getSizeId() == null ? null : sizeMapper.selectById(line.sku.getSizeId());
            item.setColorName(color == null ? "-" : color.getColorName());
            item.setSizeName(size == null ? "-" : size.getSizeName());
            item.setImageUrl(line.sku.getImageUrl());
            item.setPrice(line.unitPrice);
            item.setQty(line.qty);
            item.setAmount(line.amount);
            item.setDiscountAmount(BigDecimal.ZERO);
            item.setRefundQty(0);
            itemMapper.insert(item);

            int qty = line.qty;
            lockService.execute("stock:" + line.sku.getId(), 3000, 8000,
                    () -> {
                        inventoryService.lockStock(line.sku.getId(), type, qty, orderNo);
                        return null;
                    });
        }

        if (coupon != null) {
            coupon.setStatus("USED");
            coupon.setUsedAt(LocalDateTime.now());
            coupon.setOrderId(order.getId());
            couponMapper.updateById(coupon);
        }
        if (usePoints > 0 && memberRow != null) {
            memberRow.setPoints(memberRow.getPoints() - usePoints);
            memberMapper.updateById(memberRow);
            MemPointsLog logRow = new MemPointsLog();
            logRow.setMemberId(memberRow.getId());
            logRow.setPoints(-usePoints);
            logRow.setType("USE");
            logRow.setBizNo(orderNo);
            logRow.setRemark("下单抵扣");
            pointsLogMapper.insert(logRow);
        }
        return detail(order.getId());
    }

    private void applyReceiver(OrdOrder order, Map<String, Object> req, Long memberId) {
        if (req.get("addressId") != null && memberId != null) {
            MemAddress address = addressMapper.selectById(lng(req.get("addressId")));
            if (address != null) {
                order.setReceiverName(address.getReceiver());
                order.setReceiverPhone(address.getPhone());
                order.setReceiverAddress(address.getProvince() + address.getCity() + address.getDistrict() + address.getDetail());
                order.setProvince(address.getProvince());
                order.setCity(address.getCity());
                order.setDistrict(address.getDistrict());
                return;
            }
        }
        order.setReceiverName(str(req.get("receiverName")));
        order.setReceiverPhone(str(req.get("receiverPhone")));
        order.setReceiverAddress(str(req.get("receiverAddress")));
        order.setProvince(str(req.get("province")));
        order.setCity(str(req.get("city")));
        order.setDistrict(str(req.get("district")));
        if (order.getReceiverName() == null) {
            order.setReceiverName("待补充");
        }
        if (order.getReceiverAddress() == null) {
            order.setReceiverAddress("待补充");
        }
    }

    // ------------------------- 支付 -------------------------
    @Transactional
    public Map<String, Object> mockPay(Long orderId, String payType) {
        OrdOrder order = requireOrder(orderId);
        String type = payType == null ? "FULL" : payType;
        boolean balancePay = "BALANCE".equals(type);
        if ("PAID".equals(order.getPayStatus())) {
            return detail(orderId);
        }
        if ("DEPOSIT_PAID".equals(order.getPayStatus()) && !balancePay) {
            return detail(orderId);
        }
        if (!"PENDING_PAY".equals(order.getStatus())
                && !("DEPOSIT_PAID".equals(order.getPayStatus()) && balancePay)) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        BigDecimal amount;
        if ("WHOLESALE".equals(order.getOrderType()) && "DEPOSIT".equals(type)) {
            amount = order.getDepositAmount();
        } else {
            amount = order.getPayableAmount().subtract(order.getPaidAmount());
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID, "无需支付");
        }
        OrdPayment payment = new OrdPayment();
        payment.setOrderId(order.getId());
        payment.setPayNo(codeGenerator.orderNo("P"));
        payment.setPayChannel("MOCK");
        payment.setAmount(amount);
        payment.setStatus("SUCCESS");
        payment.setTradeNo("MOCK" + System.currentTimeMillis());
        payment.setPaidAt(LocalDateTime.now());
        paymentMapper.insert(payment);

        BigDecimal paid = (order.getPaidAmount() == null ? BigDecimal.ZERO : order.getPaidAmount()).add(amount);
        order.setPaidAmount(paid);
        order.setPayAt(LocalDateTime.now());
        boolean depositOnly = "WHOLESALE".equals(order.getOrderType()) && "DEPOSIT".equals(type)
                && paid.compareTo(order.getPayableAmount()) < 0;
        order.setPayStatus(depositOnly ? "DEPOSIT_PAID" : "PAID");
        order.setStatus("PAID");
        orderMapper.updateById(order);

        if (!depositOnly) {
            createPickTask(order);
            settleCommission(order);
            earnPoints(order);
        }
        return detail(orderId);
    }

    @Transactional
    public Map<String, Object> payCallback(String orderNo, String tradeNo, BigDecimal amount) {
        OrdOrder order = orderMapper.selectOne(new LambdaQueryWrapper<OrdOrder>()
                .eq(OrdOrder::getOrderNo, orderNo).last("limit 1"));
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if ("PAID".equals(order.getPayStatus())) {
            return Map.of("duplicate", true, "orderNo", orderNo);
        }
        OrdPayment exists = paymentMapper.selectOne(new LambdaQueryWrapper<OrdPayment>()
                .eq(OrdPayment::getOrderId, order.getId()).eq(OrdPayment::getTradeNo, tradeNo)
                .eq(OrdPayment::getStatus, "SUCCESS").last("limit 1"));
        if (exists != null) {
            return Map.of("duplicate", true, "orderNo", orderNo);
        }
        OrdPayment payment = new OrdPayment();
        payment.setOrderId(order.getId());
        payment.setPayNo(codeGenerator.orderNo("P"));
        payment.setPayChannel("WECHAT");
        payment.setAmount(amount);
        payment.setStatus("SUCCESS");
        payment.setTradeNo(tradeNo);
        payment.setPaidAt(LocalDateTime.now());
        payment.setCallbackRaw("{\"orderNo\":\"" + orderNo + "\",\"tradeNo\":\"" + tradeNo + "\"}");
        paymentMapper.insert(payment);
        order.setPaidAmount(amount);
        order.setPayStatus("PAID");
        order.setStatus("PAID");
        order.setPayAt(LocalDateTime.now());
        orderMapper.updateById(order);
        createPickTask(order);
        settleCommission(order);
        earnPoints(order);
        return Map.of("duplicate", false, "orderNo", orderNo);
    }

    private void earnPoints(OrdOrder order) {
        if (order.getMemberId() == null || !"RETAIL".equals(order.getOrderType())) {
            return;
        }
        int points = order.getPayableAmount().setScale(0, RoundingMode.DOWN).intValue();
        MemMember member = memberMapper.selectById(order.getMemberId());
        if (member == null) {
            return;
        }
        member.setPoints((member.getPoints() == null ? 0 : member.getPoints()) + points);
        memberMapper.updateById(member);
        MemPointsLog logRow = new MemPointsLog();
        logRow.setMemberId(member.getId());
        logRow.setPoints(points);
        logRow.setType("EARN");
        logRow.setBizNo(order.getOrderNo());
        logRow.setRemark("订单支付奖励");
        pointsLogMapper.insert(logRow);
    }

    private void createPickTask(OrdOrder order) {
        Long exists = pickTaskMapper.selectCount(new LambdaQueryWrapper<FulPickTask>()
                .eq(FulPickTask::getOrderId, order.getId()));
        if (exists > 0) {
            return;
        }
        InvWarehouse warehouse = warehouseMapper.selectOne(new LambdaQueryWrapper<InvWarehouse>()
                .eq(InvWarehouse::getType, "FINISHED").last("limit 1"));
        FulPickTask task = new FulPickTask();
        task.setTaskNo(codeGenerator.orderNo("PK"));
        task.setOrderId(order.getId());
        task.setWarehouseId(warehouse == null ? null : warehouse.getId());
        task.setStatus("PENDING");
        pickTaskMapper.insert(task);
        List<OrdItem> items = itemMapper.selectList(new LambdaQueryWrapper<OrdItem>()
                .eq(OrdItem::getOrderId, order.getId()));
        for (OrdItem item : items) {
            List<PdBom> boms = bomMapper.selectList(new LambdaQueryWrapper<PdBom>()
                    .eq(PdBom::getSetSkuId, item.getSkuId()));
            if (boms.isEmpty()) {
                addPickItem(task.getId(), item.getSkuId(), item.getSpuName(), item.getColorName(),
                        item.getSizeName(), item.getQty());
            } else {
                for (PdBom bom : boms) {
                    PdSku component = skuMapper.selectById(bom.getItemSkuId());
                    PdSpu componentSpu = component == null ? null : spuMapper.selectById(component.getSpuId());
                    addPickItem(task.getId(), bom.getItemSkuId(),
                            componentSpu == null ? "套装成分" : componentSpu.getName(), "-", "-",
                            item.getQty() * (bom.getQty() == null ? 1 : bom.getQty()));
                }
            }
        }
    }

    private void addPickItem(Long taskId, Long skuId, String spuName, String color, String size, int qty) {
        PdSku sku = skuMapper.selectById(skuId);
        FulPickItem item = new FulPickItem();
        item.setTaskId(taskId);
        item.setSkuId(skuId);
        item.setSkuCode(sku == null ? String.valueOf(skuId) : sku.getSkuCode());
        item.setSpuName(spuName);
        item.setColorName(color);
        item.setSizeName(size);
        item.setQty(qty);
        item.setPickedQty(0);
        item.setDiffQty(0);
        pickItemMapper.insert(item);
    }

    private void settleCommission(OrdOrder order) {
        if (!"AGENT".equals(order.getOrderType()) || order.getDistributorId() == null) {
            return;
        }
        Long exists = commissionMapper.selectCount(new LambdaQueryWrapper<DistCommission>()
                .eq(DistCommission::getOrderId, order.getId()));
        if (exists > 0) {
            return;
        }
        DistDistributor distributor = distributorMapper.selectById(order.getDistributorId());
        DistLevel level = distributor == null || distributor.getLevelId() == null ? null
                : levelMapper.selectById(distributor.getLevelId());
        BigDecimal amount = BigDecimal.ZERO;
        DistCommissionRule rule = findRule(order, distributor);
        if (rule != null) {
            if (rule.getFixedAmount() != null && rule.getFixedAmount().compareTo(BigDecimal.ZERO) > 0) {
                amount = rule.getFixedAmount();
            } else if (rule.getRate() != null) {
                amount = order.getTotalAmount().multiply(rule.getRate())
                        .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            }
        }
        if (amount.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal rate = level != null && level.getCommissionRate() != null
                    ? level.getCommissionRate() : priceService.commissionRate();
            amount = order.getTotalAmount().multiply(rate).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        }
        DistCommission commission = new DistCommission();
        commission.setDistributorId(order.getDistributorId());
        commission.setOrderId(order.getId());
        commission.setOrderNo(order.getOrderNo());
        commission.setAmount(amount);
        commission.setStatus("PENDING");
        commissionMapper.insert(commission);
        order.setCommissionAmount(amount);
        orderMapper.updateById(order);
    }

    private DistCommissionRule findRule(OrdOrder order, DistDistributor distributor) {
        List<OrdItem> items = itemMapper.selectList(new LambdaQueryWrapper<OrdItem>()
                .eq(OrdItem::getOrderId, order.getId()));
        if (items.isEmpty()) {
            return null;
        }
        OrdItem first = items.get(0);
        PdSpu spu = first.getSpuId() == null ? null : spuMapper.selectById(first.getSpuId());
        List<DistCommissionRule> rules = commissionRuleMapper.selectList(new LambdaQueryWrapper<DistCommissionRule>()
                .eq(DistCommissionRule::getStatus, "active"));
        LocalDateTime now = LocalDateTime.now();
        rules = rules.stream().filter(r -> (r.getStartAt() == null || !r.getStartAt().isAfter(now))
                && (r.getEndAt() == null || !r.getEndAt().isBefore(now))).toList();
        for (DistCommissionRule rule : rules) {
            if (rule.getLevelId() != null && distributor != null && !rule.getLevelId().equals(distributor.getLevelId())) {
                continue;
            }
            if ("PRODUCT".equals(rule.getScope()) && rule.getTargetId() != null
                    && rule.getTargetId().equals(first.getSpuId())) {
                return rule;
            }
            if ("CATEGORY".equals(rule.getScope()) && spu != null && rule.getTargetId() != null
                    && rule.getTargetId().equals(spu.getCategoryId())) {
                return rule;
            }
            if ("STORE".equals(rule.getScope())) {
                return rule;
            }
        }
        return null;
    }

    // ------------------------- 发货 / 收货 / 取消 -------------------------
    @Transactional
    public void ship(Long orderId, String expressCompany, String expressNo) {
        OrdOrder order = requireOrder(orderId);
        if (!Set.of("PAID", "PICKED", "PACKED").contains(order.getStatus())) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        if ("WHOLESALE".equals(order.getOrderType()) && !"PAID".equals(order.getPayStatus())) {
            throw new BizException(ErrorCode.ORDER_DEPOSIT_REQUIRED, "批发订单需付清尾款后发货");
        }
        inventoryService.deductStock(order.getOrderNo(), UserContext.getUsername());
        order.setStatus("SHIPPED");
        order.setShipAt(LocalDateTime.now());
        orderMapper.updateById(order);
    }

    @Transactional
    public void confirm(Long orderId) {
        OrdOrder order = requireOrder(orderId);
        if (!"SHIPPED".equals(order.getStatus())) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        order.setStatus("FINISHED");
        order.setFinishAt(LocalDateTime.now());
        orderMapper.updateById(order);
        List<DistCommission> commissions = commissionMapper.selectList(new LambdaQueryWrapper<DistCommission>()
                .eq(DistCommission::getOrderId, orderId).eq(DistCommission::getStatus, "PENDING"));
        for (DistCommission commission : commissions) {
            commission.setStatus("WITHDRAWABLE");
            commissionMapper.updateById(commission);
        }
    }

    @Transactional
    public void cancel(Long orderId, String reason) {
        OrdOrder order = requireOrder(orderId);
        if (!CLOSABLE.contains(order.getStatus())) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID, "已发货订单请走售后流程");
        }
        inventoryService.releaseStock(order.getOrderNo());
        order.setStatus("CANCELLED");
        order.setCancelReason(reason == null ? "用户取消" : reason);
        order.setCancelAt(LocalDateTime.now());
        orderMapper.updateById(order);
        releaseBenefits(order);
        if (order.getDistributorId() != null) {
            DistDistributor distributor = distributorMapper.selectById(order.getDistributorId());
            if (distributor != null) {
                BigDecimal used = distributor.getUsedCredit() == null ? BigDecimal.ZERO : distributor.getUsedCredit();
                distributor.setUsedCredit(used.subtract(order.getPayableAmount()).max(BigDecimal.ZERO));
                distributorMapper.updateById(distributor);
            }
        }
    }

    private void releaseBenefits(OrdOrder order) {
        List<MemCoupon> coupons = couponMapper.selectList(new LambdaQueryWrapper<MemCoupon>()
                .eq(MemCoupon::getOrderId, order.getId()).eq(MemCoupon::getStatus, "USED"));
        for (MemCoupon coupon : coupons) {
            coupon.setStatus("UNUSED");
            coupon.setUsedAt(null);
            coupon.setOrderId(null);
            couponMapper.updateById(coupon);
        }
        List<MemPointsLog> logs = pointsLogMapper.selectList(new LambdaQueryWrapper<MemPointsLog>()
                .eq(MemPointsLog::getBizNo, order.getOrderNo()).eq(MemPointsLog::getType, "USE"));
        if (!logs.isEmpty() && order.getMemberId() != null) {
            int points = logs.stream().mapToInt(l -> Math.abs(l.getPoints() == null ? 0 : l.getPoints())).sum();
            MemMember member = memberMapper.selectById(order.getMemberId());
            if (member != null) {
                member.setPoints((member.getPoints() == null ? 0 : member.getPoints()) + points);
                memberMapper.updateById(member);
            }
        }
    }

    @Scheduled(fixedDelay = 300_000)
    public void closeTimeoutOrders() {
        int minutes = paramService.getInt("order.pay_timeout_minutes", 30);
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(minutes);
        List<PlatformTenant> tenants = tenantMapper.selectList(null);
        for (PlatformTenant tenant : tenants) {
            if (!"active".equals(tenant.getStatus()) && !"trial".equals(tenant.getStatus())) {
                continue;
            }
            try {
                TenantScope.run(tenant.getId(), () -> {
                    List<OrdOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<OrdOrder>()
                            .eq(OrdOrder::getStatus, "PENDING_PAY").lt(OrdOrder::getCreatedAt, deadline));
                    for (OrdOrder order : orders) {
                        inventoryService.releaseStock(order.getOrderNo());
                        order.setStatus("CANCELLED");
                        order.setCancelReason("超时未支付，系统自动关闭");
                        order.setCancelAt(LocalDateTime.now());
                        orderMapper.updateById(order);
                        releaseBenefits(order);
                    }
                });
            } catch (Exception e) {
                log.warn("租户 {} 关闭超时订单失败: {}", tenant.getTenantCode(), e.getMessage());
            }
        }
    }

    // ------------------------- 售后 -------------------------
    @Transactional
    public OrdRefund applyRefund(Long orderId, Map<String, Object> req) {
        OrdOrder order = requireOrder(orderId);
        if (!Set.of("PAID", "SHIPPED", "FINISHED", "AFTER_SALE").contains(order.getStatus())) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        OrdRefund refund = new OrdRefund();
        refund.setRefundNo(codeGenerator.refundNo());
        refund.setOrderId(orderId);
        refund.setOrderItemId(lng(req.get("orderItemId")));
        refund.setType(str(req.get("type")) == null ? "REFUND_ONLY" : str(req.get("type")));
        refund.setReasonCategory(str(req.get("reasonCategory")) == null ? "QUALITY" : str(req.get("reasonCategory")));
        refund.setReason(str(req.get("reason")));
        BigDecimal amount = dec(req.get("amount"), order.getPaidAmount());
        refund.setAmount(amount.min(order.getPaidAmount() == null ? BigDecimal.ZERO : order.getPaidAmount()));
        refund.setStatus("APPLYING");
        refundMapper.insert(refund);
        return refund;
    }

    @Transactional
    public void approveRefund(Long refundId, boolean approve, String remark) {
        OrdRefund refund = refundMapper.selectById(refundId);
        if (refund == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "退款单不存在");
        }
        if (!"APPLYING".equals(refund.getStatus())) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        refund.setRemark(remark);
        if (!approve) {
            refund.setStatus("REJECTED");
            refundMapper.updateById(refund);
            return;
        }
        if ("RETURN_REFUND".equals(refund.getType())) {
            refund.setStatus("WAIT_RETURN");
            refundMapper.updateById(refund);
            return;
        }
        refund.setStatus("REFUNDED");
        refundMapper.updateById(refund);
        OrdOrder order = requireOrder(refund.getOrderId());
        order.setPayStatus(refund.getAmount().compareTo(order.getPaidAmount()) >= 0 ? "REFUNDED" : "PARTIAL_REFUND");
        order.setStatus("AFTER_SALE");
        orderMapper.updateById(order);
    }

    public void markReturnRefunded(Long refundId) {
        OrdRefund refund = refundMapper.selectById(refundId);
        if (refund == null) {
            return;
        }
        refund.setStatus("REFUNDED");
        refundMapper.updateById(refund);
        OrdOrder order = requireOrder(refund.getOrderId());
        order.setPayStatus("REFUNDED");
        order.setStatus("AFTER_SALE");
        orderMapper.updateById(order);
    }

    // ------------------------- 查询 -------------------------
    public PageResult<Map<String, Object>> page(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<OrdOrder> w = new LambdaQueryWrapper<>();
        if (str(p.get("orderType")) != null) {
            w.eq(OrdOrder::getOrderType, p.get("orderType"));
        }
        if (str(p.get("status")) != null) {
            w.eq(OrdOrder::getStatus, p.get("status"));
        }
        if (str(p.get("keyword")) != null) {
            w.and(q -> q.like(OrdOrder::getOrderNo, p.get("keyword"))
                    .or().like(OrdOrder::getReceiverName, p.get("keyword")));
        }
        if (str(p.get("start")) != null) {
            w.ge(OrdOrder::getCreatedAt, java.time.LocalDate.parse(str(p.get("start"))).atStartOfDay());
        }
        if (str(p.get("end")) != null) {
            w.le(OrdOrder::getCreatedAt, java.time.LocalDate.parse(str(p.get("end"))).atTime(23, 59, 59));
        }
        w.orderByDesc(OrdOrder::getId);
        Page<OrdOrder> page = orderMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> list = page.getRecords().stream().map(o -> orderRow(o, true)).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    public PageResult<Map<String, Object>> memberPage(Long memberId, Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<OrdOrder> w = new LambdaQueryWrapper<OrdOrder>()
                .eq(OrdOrder::getMemberId, memberId);
        if (str(p.get("status")) != null) {
            w.eq(OrdOrder::getStatus, p.get("status"));
        }
        w.orderByDesc(OrdOrder::getId);
        Page<OrdOrder> page = orderMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> list = page.getRecords().stream().map(o -> orderRow(o, false)).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    private Map<String, Object> orderRow(OrdOrder order, boolean mask) {
        Map<String, Object> m = toMap(order);
        if (mask) {
            m.put("receiverPhone", MaskUtil.phone(order.getReceiverPhone()));
            m.put("receiverAddress", MaskUtil.address(order.getReceiverAddress()));
        }
        List<OrdItem> items = itemMapper.selectList(new LambdaQueryWrapper<OrdItem>()
                .eq(OrdItem::getOrderId, order.getId()));
        m.put("items", items);
        m.put("itemCount", items.stream().mapToInt(OrdItem::getQty).sum());
        if (order.getMemberId() != null) {
            MemMember member = memberMapper.selectById(order.getMemberId());
            m.put("memberNickname", member == null ? null : member.getNickname());
        }
        return m;
    }

    public Map<String, Object> detail(Long id) {
        OrdOrder order = requireOrder(id);
        Map<String, Object> m = orderRow(order, false);
        m.put("payments", paymentMapper.selectList(new LambdaQueryWrapper<OrdPayment>()
                .eq(OrdPayment::getOrderId, id).orderByDesc(OrdPayment::getId)));
        m.put("refunds", refundMapper.selectList(new LambdaQueryWrapper<OrdRefund>()
                .eq(OrdRefund::getOrderId, id).orderByDesc(OrdRefund::getId)));
        FulPickTask task = pickTaskMapper.selectOne(new LambdaQueryWrapper<FulPickTask>()
                .eq(FulPickTask::getOrderId, id).last("limit 1"));
        if (task != null) {
            m.put("pickTask", task);
            m.put("pickItems", pickItemMapper.selectList(new LambdaQueryWrapper<FulPickItem>()
                    .eq(FulPickItem::getTaskId, task.getId())));
        }
        FulShipment shipment = shipmentMapper.selectOne(new LambdaQueryWrapper<FulShipment>()
                .eq(FulShipment::getOrderId, id).orderByDesc(FulShipment::getId).last("limit 1"));
        m.put("shipment", shipment);
        return m;
    }

    public Map<String, Object> memberDetail(Long memberId, Long orderId) {
        OrdOrder order = requireOrder(orderId);
        if (order.getMemberId() == null || !order.getMemberId().equals(memberId)) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return detail(orderId);
    }

    public PageResult<Map<String, Object>> refundPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<OrdRefund> w = new LambdaQueryWrapper<>();
        if (str(p.get("status")) != null) {
            w.eq(OrdRefund::getStatus, p.get("status"));
        }
        w.orderByDesc(OrdRefund::getId);
        Page<OrdRefund> page = refundMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> list = page.getRecords().stream().map(r -> {
            Map<String, Object> m = toMap(r);
            OrdOrder order = orderMapper.selectById(r.getOrderId());
            m.put("orderNo", order == null ? null : order.getOrderNo());
            m.put("receiverName", order == null ? null : order.getReceiverName());
            return m;
        }).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    public OrdOrder requireOrder(Long id) {
        OrdOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        return order;
    }

    public Map<String, Object> dashboard() {
        List<OrdOrder> orders = orderMapper.selectList(null);
        BigDecimal sales = orders.stream().filter(o -> "PAID".equals(o.getPayStatus()) || "FINISHED".equals(o.getStatus()))
                .map(OrdOrder::getPaidAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        long today = orders.stream().filter(o -> o.getCreatedAt() != null
                && o.getCreatedAt().toLocalDate().equals(java.time.LocalDate.now())).count();
        long pending = orders.stream().filter(o -> Set.of("PENDING_PAY", "PAID", "PICKING").contains(o.getStatus())).count();
        long afterSale = orders.stream().filter(o -> "AFTER_SALE".equals(o.getStatus())).count();
        BigDecimal avg = orders.isEmpty() ? BigDecimal.ZERO
                : sales.divide(BigDecimal.valueOf(orders.size()), 2, RoundingMode.HALF_UP);
        return Map.of("salesAmount", sales, "orderCount", orders.size(), "todayOrders", today,
                "pendingOrders", pending, "afterSaleOrders", afterSale, "avgOrderAmount", avg);
    }

    private Map<String, Object> toMap(Object bean) {
        return objectMapper.convertValue(bean, new TypeReference<LinkedHashMap<String, Object>>() {
        });
    }

    private static class Line {
        PdSku sku;
        PdSpu spu;
        int qty;
        String channel;
        BigDecimal unitPrice;
        BigDecimal amount;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> list(Object v) {
        if (v instanceof List<?> l) {
            return l.stream().filter(Map.class::isInstance).map(o -> (Map<String, Object>) o).toList();
        }
        return List.of();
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

    private BigDecimal dec(Object v, BigDecimal def) {
        if (v == null || String.valueOf(v).isBlank()) {
            return def;
        }
        try {
            return new BigDecimal(String.valueOf(v));
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
