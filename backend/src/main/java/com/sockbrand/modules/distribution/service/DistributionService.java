package com.sockbrand.modules.distribution.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.context.UserContext;
import com.sockbrand.common.util.CodeGenerator;
import com.sockbrand.common.util.MaskUtil;
import com.sockbrand.modules.distribution.entity.*;
import com.sockbrand.modules.distribution.mapper.*;
import com.sockbrand.modules.inventory.service.InventoryService;
import com.sockbrand.modules.order.entity.OrdOrder;
import com.sockbrand.modules.order.mapper.OrdOrderMapper;
import com.sockbrand.modules.order.service.OrderService;
import com.sockbrand.modules.platform.service.QuotaService;
import com.sockbrand.modules.product.entity.PdColor;
import com.sockbrand.modules.product.entity.PdSize;
import com.sockbrand.modules.product.entity.PdSku;
import com.sockbrand.modules.product.entity.PdSpu;
import com.sockbrand.modules.product.mapper.PdColorMapper;
import com.sockbrand.modules.product.mapper.PdSizeMapper;
import com.sockbrand.modules.product.mapper.PdSkuMapper;
import com.sockbrand.modules.product.mapper.PdSpuMapper;
import com.sockbrand.modules.system.entity.SysRole;
import com.sockbrand.modules.system.entity.SysUser;
import com.sockbrand.modules.system.entity.SysUserRole;
import com.sockbrand.modules.system.mapper.SysRoleMapper;
import com.sockbrand.modules.system.mapper.SysUserMapper;
import com.sockbrand.modules.system.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DistributionService {

    private final DistLevelMapper levelMapper;
    private final DistDistributorMapper distributorMapper;
    private final DistCommissionRuleMapper ruleMapper;
    private final DistCommissionMapper commissionMapper;
    private final DistSettlementMapper settlementMapper;
    private final DistWithdrawMapper withdrawMapper;
    private final DistMaterialMapper materialMapper;
    private final OrdOrderMapper orderMapper;
    private final PdSpuMapper spuMapper;
    private final PdSkuMapper skuMapper;
    private final PdColorMapper colorMapper;
    private final PdSizeMapper sizeMapper;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final InventoryService inventoryService;
    private final OrderService orderService;
    private final QuotaService quotaService;
    private final BCryptPasswordEncoder encoder;
    private final CodeGenerator codeGenerator;
    private final ObjectMapper objectMapper;

    // ------------------------- 等级 / 分销商 -------------------------
    public List<DistLevel> levels() {
        return levelMapper.selectList(new LambdaQueryWrapper<DistLevel>().orderByAsc(DistLevel::getId));
    }

    public DistLevel saveLevel(Map<String, Object> req) {
        Long id = lng(req.get("id"));
        DistLevel level = id == null ? new DistLevel() : levelMapper.selectById(id);
        if (level == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        level.setLevelName(str(req.get("levelName")));
        level.setDiscount(dec(req.get("discount"), new BigDecimal("100")));
        level.setCommissionRate(dec(req.get("commissionRate"), BigDecimal.ZERO));
        level.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (level.getId() == null) {
            levelMapper.insert(level);
        } else {
            levelMapper.updateById(level);
        }
        return level;
    }

    public PageResult<Map<String, Object>> distributorPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<DistDistributor> w = new LambdaQueryWrapper<>();
        if (str(p.get("keyword")) != null) {
            w.and(q -> q.like(DistDistributor::getName, p.get("keyword")).or()
                    .like(DistDistributor::getDistributorNo, p.get("keyword")));
        }
        if (str(p.get("status")) != null) {
            w.eq(DistDistributor::getStatus, p.get("status"));
        }
        w.orderByDesc(DistDistributor::getId);
        Page<DistDistributor> page = distributorMapper.selectPage(new Page<>(pageNo, size), w);
        Map<Long, DistLevel> levels = levelMapper.selectList(null).stream()
                .collect(Collectors.toMap(DistLevel::getId, l -> l, (a, b) -> a));
        List<Map<String, Object>> list = page.getRecords().stream().map(d -> {
            Map<String, Object> m = toMap(d);
            m.put("phone", MaskUtil.phone(d.getPhone()));
            DistLevel level = d.getLevelId() == null ? null : levels.get(d.getLevelId());
            m.put("levelName", level == null ? "-" : level.getLevelName());
            m.put("commissionRate", level == null ? BigDecimal.ZERO : level.getCommissionRate());
            m.put("availableCredit", (d.getCreditLimit() == null ? BigDecimal.ZERO : d.getCreditLimit())
                    .subtract(d.getUsedCredit() == null ? BigDecimal.ZERO : d.getUsedCredit()));
            return m;
        }).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    @Transactional
    public Map<String, Object> saveDistributor(Map<String, Object> req) {
        Long id = lng(req.get("id"));
        DistDistributor d = id == null ? new DistDistributor() : distributorMapper.selectById(id);
        if (d == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        d.setName(str(req.get("name")));
        d.setLevelId(lng(req.get("levelId")));
        d.setParentId(req.get("parentId") == null ? 0L : lng(req.get("parentId")));
        d.setPhone(str(req.get("phone")));
        d.setSettleType(str(req.get("settleType")) == null ? "MONTH" : str(req.get("settleType")));
        d.setCreditLimit(dec(req.get("creditLimit"), BigDecimal.ZERO));
        d.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (d.getId() == null) {
            d.setDistributorNo(codeGenerator.orderNo("DS"));
            d.setInviteCode("INV" + (System.currentTimeMillis() % 1000000));
            d.setUsedCredit(BigDecimal.ZERO);
            distributorMapper.insert(d);
            String account = str(req.get("account"));
            if (account != null && !account.isBlank()) {
                quotaService.assertSeatQuota();
                SysUser user = new SysUser();
                user.setUsername(account);
                user.setPassword(encoder.encode(str(req.get("password")) == null ? "123456" : str(req.get("password"))));
                user.setNickname(d.getName());
                user.setPhone(d.getPhone());
                user.setUserType("TENANT");
                user.setRelationId(d.getId());
                user.setStatus("active");
                userMapper.insert(user);
                SysRole role = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getRoleCode, "CHANNEL").last("limit 1"));
                if (role != null) {
                    SysUserRole ur = new SysUserRole();
                    ur.setUserId(user.getId());
                    ur.setRoleId(role.getId());
                    userRoleMapper.insert(ur);
                }
                d.setUserId(user.getId());
                distributorMapper.updateById(d);
            }
        } else {
            distributorMapper.updateById(d);
        }
        return toMap(d);
    }

    // ------------------------- 佣金规则 / 佣金 -------------------------
    public List<DistCommissionRule> rules() {
        return ruleMapper.selectList(new LambdaQueryWrapper<DistCommissionRule>().orderByDesc(DistCommissionRule::getId));
    }

    public DistCommissionRule saveRule(Map<String, Object> req) {
        Long id = lng(req.get("id"));
        DistCommissionRule rule = id == null ? new DistCommissionRule() : ruleMapper.selectById(id);
        if (rule == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        rule.setScope(str(req.get("scope")) == null ? "STORE" : str(req.get("scope")));
        rule.setTargetId(lng(req.get("targetId")));
        rule.setLevelId(lng(req.get("levelId")));
        rule.setRate(dec(req.get("rate"), BigDecimal.ZERO));
        rule.setFixedAmount(dec(req.get("fixedAmount"), BigDecimal.ZERO));
        if (req.get("startAt") != null) {
            rule.setStartAt(LocalDateTime.parse(String.valueOf(req.get("startAt")).replace(" ", "T")));
        }
        if (req.get("endAt") != null) {
            rule.setEndAt(LocalDateTime.parse(String.valueOf(req.get("endAt")).replace(" ", "T")));
        }
        rule.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (rule.getId() == null) {
            ruleMapper.insert(rule);
        } else {
            ruleMapper.updateById(rule);
        }
        return rule;
    }

    public void deleteRule(Long id) {
        ruleMapper.deleteById(id);
    }

    public PageResult<Map<String, Object>> commissionPage(Long distributorId, Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<DistCommission> w = new LambdaQueryWrapper<>();
        if (distributorId != null) {
            w.eq(DistCommission::getDistributorId, distributorId);
        } else if (p.get("distributorId") != null) {
            w.eq(DistCommission::getDistributorId, lng(p.get("distributorId")));
        }
        if (str(p.get("status")) != null) {
            w.eq(DistCommission::getStatus, p.get("status"));
        }
        w.orderByDesc(DistCommission::getId);
        Page<DistCommission> page = commissionMapper.selectPage(new Page<>(pageNo, size), w);
        Map<Long, DistDistributor> distributors = distributorMapper.selectList(null).stream()
                .collect(Collectors.toMap(DistDistributor::getId, d -> d, (a, b) -> a));
        List<Map<String, Object>> list = page.getRecords().stream().map(c -> {
            Map<String, Object> m = toMap(c);
            DistDistributor d = distributors.get(c.getDistributorId());
            m.put("distributorName", d == null ? "-" : d.getName());
            return m;
        }).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    public Map<String, Object> commissionSummary(Long distributorId) {
        List<DistCommission> list = commissionMapper.selectList(new LambdaQueryWrapper<DistCommission>()
                .eq(distributorId != null, DistCommission::getDistributorId, distributorId));
        BigDecimal pending = sum(list, "PENDING");
        BigDecimal withdrawable = sum(list, "WITHDRAWABLE");
        BigDecimal settled = sum(list, "SETTLED");
        return Map.of("pending", pending, "withdrawable", withdrawable, "settled", settled,
                "total", pending.add(withdrawable).add(settled));
    }

    private BigDecimal sum(List<DistCommission> list, String status) {
        return list.stream().filter(c -> status.equals(c.getStatus()))
                .map(DistCommission::getAmount).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ------------------------- 结算 / 提现 -------------------------
    @Transactional
    public int generateSettlements(String period) {
        String target = period == null || period.isBlank()
                ? LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM")) : period;
        List<DistCommission> commissions = commissionMapper.selectList(new LambdaQueryWrapper<DistCommission>()
                .eq(DistCommission::getStatus, "WITHDRAWABLE"));
        Map<Long, List<DistCommission>> byDist = commissions.stream()
                .collect(Collectors.groupingBy(DistCommission::getDistributorId));
        int created = 0;
        for (Map.Entry<Long, List<DistCommission>> e : byDist.entrySet()) {
            long exists = settlementMapper.selectCount(new LambdaQueryWrapper<DistSettlement>()
                    .eq(DistSettlement::getDistributorId, e.getKey()).eq(DistSettlement::getPeriod, target));
            if (exists > 0) {
                continue;
            }
            BigDecimal amount = e.getValue().stream().map(DistCommission::getAmount)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            DistSettlement settlement = new DistSettlement();
            settlement.setSettlementNo(codeGenerator.settlementNo("ST"));
            settlement.setDistributorId(e.getKey());
            settlement.setPeriod(target);
            settlement.setAmount(amount);
            settlement.setStatus("PENDING");
            settlementMapper.insert(settlement);
            for (DistCommission c : e.getValue()) {
                c.setStatus("SETTLED");
                c.setSettleAt(LocalDateTime.now());
                commissionMapper.updateById(c);
            }
            created++;
        }
        return created;
    }

    public PageResult<Map<String, Object>> settlementPage(Long distributorId, Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<DistSettlement> w = new LambdaQueryWrapper<>();
        if (distributorId != null) {
            w.eq(DistSettlement::getDistributorId, distributorId);
        } else if (p.get("distributorId") != null) {
            w.eq(DistSettlement::getDistributorId, lng(p.get("distributorId")));
        }
        w.orderByDesc(DistSettlement::getId);
        Page<DistSettlement> page = settlementMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> list = page.getRecords().stream().map(s -> {
            Map<String, Object> m = toMap(s);
            DistDistributor d = distributorMapper.selectById(s.getDistributorId());
            m.put("distributorName", d == null ? "-" : d.getName());
            return m;
        }).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    public void confirmSettlement(Long id) {
        DistSettlement settlement = settlementMapper.selectById(id);
        if (settlement == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        settlement.setStatus("CONFIRMED");
        settlement.setConfirmedAt(LocalDateTime.now());
        settlementMapper.updateById(settlement);
    }

    public void paySettlement(Long id) {
        DistSettlement settlement = settlementMapper.selectById(id);
        if (settlement == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        settlement.setStatus("PAID");
        settlementMapper.updateById(settlement);
    }

    public DistWithdraw applyWithdraw(Long distributorId, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "提现金额必须大于 0");
        }
        DistWithdraw withdraw = new DistWithdraw();
        withdraw.setWithdrawNo(codeGenerator.settlementNo("WD"));
        withdraw.setDistributorId(distributorId);
        withdraw.setAmount(amount);
        withdraw.setStatus("APPLY");
        withdrawMapper.insert(withdraw);
        return withdraw;
    }

    public List<DistWithdraw> withdraws(Long distributorId) {
        return withdrawMapper.selectList(new LambdaQueryWrapper<DistWithdraw>()
                .eq(distributorId != null, DistWithdraw::getDistributorId, distributorId)
                .orderByDesc(DistWithdraw::getId));
    }

    // ------------------------- 素材 -------------------------
    public List<DistMaterial> materials() {
        return materialMapper.selectList(new LambdaQueryWrapper<DistMaterial>()
                .eq(DistMaterial::getStatus, "active").orderByDesc(DistMaterial::getId));
    }

    public DistMaterial saveMaterial(Map<String, Object> req) {
        Long id = lng(req.get("id"));
        DistMaterial m = id == null ? new DistMaterial() : materialMapper.selectById(id);
        if (m == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        m.setSpuId(lng(req.get("spuId")));
        m.setMaterialType(str(req.get("materialType")) == null ? "MAIN" : str(req.get("materialType")));
        m.setTitle(str(req.get("title")));
        m.setUrl(str(req.get("url")));
        m.setContent(str(req.get("content")));
        m.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (m.getId() == null) {
            materialMapper.insert(m);
        } else {
            materialMapper.updateById(m);
        }
        return m;
    }

    public void deleteMaterial(Long id) {
        materialMapper.deleteById(id);
    }

    // ------------------------- 渠道商端 -------------------------
    public DistDistributor currentDistributor() {
        Long userId = UserContext.getUserId();
        DistDistributor d = distributorMapper.selectOne(new LambdaQueryWrapper<DistDistributor>()
                .eq(DistDistributor::getUserId, userId).last("limit 1"));
        if (d == null) {
            throw new BizException(ErrorCode.FORBIDDEN, "当前账号未绑定分销商");
        }
        return d;
    }

    public Map<String, Object> channelProfile() {
        DistDistributor d = currentDistributor();
        DistLevel level = d.getLevelId() == null ? null : levelMapper.selectById(d.getLevelId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("distributor", toMap(d));
        m.put("level", level);
        m.put("availableCredit", (d.getCreditLimit() == null ? BigDecimal.ZERO : d.getCreditLimit())
                .subtract(d.getUsedCredit() == null ? BigDecimal.ZERO : d.getUsedCredit()));
        m.put("commission", commissionSummary(d.getId()));
        m.put("promotionUrl", "/h5/promotion?inviteCode=" + d.getInviteCode() + "&distributorId=" + d.getId());
        m.put("qrcodeUrl", "https://api.qrserver.com/v1/create-qr-code/?size=240x240&data="
                + java.net.URLEncoder.encode("/h5/promotion?inviteCode=" + d.getInviteCode(), java.nio.charset.StandardCharsets.UTF_8));
        return m;
    }

    public List<Map<String, Object>> channelProducts(String keyword) {
        List<PdSpu> spus = spuMapper.selectList(new LambdaQueryWrapper<PdSpu>()
                .eq(PdSpu::getStatus, "ON_SHELF")
                .and(keyword != null && !keyword.isBlank(),
                        q -> q.like(PdSpu::getName, keyword).or().like(PdSpu::getSpuNo, keyword))
                .orderByDesc(PdSpu::getId).last("limit 100"));
        Map<Long, PdColor> colors = colorMapper.selectList(null).stream()
                .collect(Collectors.toMap(PdColor::getId, c -> c, (a, b) -> a));
        Map<Long, PdSize> sizes = sizeMapper.selectList(null).stream()
                .collect(Collectors.toMap(PdSize::getId, s -> s, (a, b) -> a));
        List<Map<String, Object>> list = new ArrayList<>();
        for (PdSpu spu : spus) {
            List<PdSku> skus = skuMapper.selectList(new LambdaQueryWrapper<PdSku>()
                    .eq(PdSku::getSpuId, spu.getId()).eq(PdSku::getStatus, "active"));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("spu", spu);
            m.put("skus", skus.stream().map(s -> {
                Map<String, Object> sm = toMap(s);
                PdColor color = s.getColorId() == null ? null : colors.get(s.getColorId());
                PdSize size = s.getSizeId() == null ? null : sizes.get(s.getSizeId());
                sm.put("colorName", color == null ? "-" : color.getColorName());
                sm.put("sizeName", size == null ? "-" : size.getSizeName());
                sm.put("stock", inventoryService.availableForSaleSku(s.getId(), "AGENT"));
                return sm;
            }).toList());
            list.add(m);
        }
        return list;
    }

    public Map<String, Object> channelCreateOrder(Map<String, Object> req) {
        DistDistributor d = currentDistributor();
        req.put("orderType", "AGENT");
        req.put("distributorId", d.getId());
        req.put("source", "CHANNEL");
        return orderService.create(req);
    }

    public PageResult<Map<String, Object>> channelOrders(Map<String, Object> p) {
        DistDistributor d = currentDistributor();
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        Page<OrdOrder> page = orderMapper.selectPage(new Page<>(pageNo, size),
                new LambdaQueryWrapper<OrdOrder>().eq(OrdOrder::getDistributorId, d.getId())
                        .orderByDesc(OrdOrder::getId));
        List<Map<String, Object>> list = page.getRecords().stream().map(o -> {
            Map<String, Object> m = toMap(o);
            m.put("receiverPhone", MaskUtil.phone(o.getReceiverPhone()));
            return m;
        }).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    public List<Map<String, Object>> subDistributors() {
        DistDistributor d = currentDistributor();
        return distributorMapper.selectList(new LambdaQueryWrapper<DistDistributor>()
                .eq(DistDistributor::getParentId, d.getId())).stream().map(x -> {
            Map<String, Object> m = toMap(x);
            m.put("phone", MaskUtil.phone(x.getPhone()));
            return m;
        }).toList();
    }

    public Map<String, Object> channelOrderDetail(Long orderId) {
        DistDistributor d = currentDistributor();
        OrdOrder order = orderService.requireOrder(orderId);
        if (!d.getId().equals(order.getDistributorId())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return orderService.detail(orderId);
    }

    private Map<String, Object> toMap(Object bean) {
        return objectMapper.convertValue(bean, new com.fasterxml.jackson.core.type.TypeReference<LinkedHashMap<String, Object>>() {
        });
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
