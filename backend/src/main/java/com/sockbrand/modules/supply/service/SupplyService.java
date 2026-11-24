package com.sockbrand.modules.supply.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.context.UserContext;
import com.sockbrand.common.util.CodeGenerator;
import com.sockbrand.common.util.MaskUtil;
import com.sockbrand.modules.platform.service.QuotaService;
import com.sockbrand.modules.supply.entity.*;
import com.sockbrand.modules.supply.mapper.*;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SupplyService {

    private final SupSupplierMapper supplierMapper;
    private final SupPurchaseOrderMapper poMapper;
    private final SupPurchaseItemMapper poItemMapper;
    private final SupReconciliationMapper reconciliationMapper;
    private final SupSettlementMapper settlementMapper;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final QuotaService quotaService;
    private final BCryptPasswordEncoder encoder;
    private final CodeGenerator codeGenerator;
    private final ObjectMapper objectMapper;

    // ------------------------- 供应商档案 -------------------------
    public PageResult<Map<String, Object>> supplierPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<SupSupplier> w = new LambdaQueryWrapper<>();
        if (str(p.get("keyword")) != null) {
            w.and(q -> q.like(SupSupplier::getName, p.get("keyword"))
                    .or().like(SupSupplier::getSupplierNo, p.get("keyword")));
        }
        if (str(p.get("type")) != null) {
            w.eq(SupSupplier::getType, p.get("type"));
        }
        w.orderByDesc(SupSupplier::getId);
        Page<SupSupplier> page = supplierMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> list = page.getRecords().stream().map(s -> {
            Map<String, Object> m = toMap(s);
            m.put("phone", MaskUtil.phone(s.getPhone()));
            m.put("qualified", qualified(s));
            m.put("licenseExpired", s.getLicenseExpire() != null && s.getLicenseExpire().isBefore(LocalDate.now()));
            m.put("reportExpired", s.getReportExpire() != null && s.getReportExpire().isBefore(LocalDate.now()));
            return m;
        }).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    private boolean qualified(SupSupplier s) {
        LocalDate today = LocalDate.now();
        boolean licenseOk = s.getLicenseExpire() == null || !s.getLicenseExpire().isBefore(today);
        boolean reportOk = s.getReportExpire() == null || !s.getReportExpire().isBefore(today);
        return licenseOk && reportOk && "active".equals(s.getStatus());
    }

    @Transactional
    public Map<String, Object> saveSupplier(Map<String, Object> req) {
        Long id = lng(req.get("id"));
        SupSupplier s = id == null ? new SupSupplier() : supplierMapper.selectById(id);
        if (s == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        s.setName(str(req.get("name")));
        s.setType(str(req.get("type")) == null ? "YARN" : str(req.get("type")));
        s.setContact(str(req.get("contact")));
        s.setPhone(str(req.get("phone")));
        s.setAccountPeriod(req.get("accountPeriod") == null ? 30 : Integer.parseInt(String.valueOf(req.get("accountPeriod"))));
        s.setLicenseUrl(str(req.get("licenseUrl")));
        if (req.get("licenseExpire") != null && !String.valueOf(req.get("licenseExpire")).isBlank()) {
            s.setLicenseExpire(LocalDate.parse(String.valueOf(req.get("licenseExpire"))));
        }
        s.setReportUrl(str(req.get("reportUrl")));
        if (req.get("reportExpire") != null && !String.valueOf(req.get("reportExpire")).isBlank()) {
            s.setReportExpire(LocalDate.parse(String.valueOf(req.get("reportExpire"))));
        }
        s.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (s.getId() == null) {
            s.setSupplierNo(codeGenerator.orderNo("SUP"));
            supplierMapper.insert(s);
            String account = str(req.get("account"));
            if (account != null && !account.isBlank()) {
                quotaService.assertSeatQuota();
                SysUser user = new SysUser();
                user.setUsername(account);
                user.setPassword(encoder.encode(str(req.get("password")) == null ? "123456" : str(req.get("password"))));
                user.setNickname(s.getName());
                user.setPhone(s.getPhone());
                user.setUserType("TENANT");
                user.setRelationId(s.getId());
                user.setStatus("active");
                userMapper.insert(user);
                SysRole role = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getRoleCode, "SUPPLIER").last("limit 1"));
                if (role != null) {
                    SysUserRole ur = new SysUserRole();
                    ur.setUserId(user.getId());
                    ur.setRoleId(role.getId());
                    userRoleMapper.insert(ur);
                }
            }
        } else {
            supplierMapper.updateById(s);
        }
        Map<String, Object> m = toMap(s);
        m.put("phone", MaskUtil.phone(s.getPhone()));
        return m;
    }

    // ------------------------- 供货单 -------------------------
    public PageResult<Map<String, Object>> poPage(Long supplierId, Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<SupPurchaseOrder> w = new LambdaQueryWrapper<>();
        if (supplierId != null) {
            w.eq(SupPurchaseOrder::getSupplierId, supplierId);
        } else if (p.get("supplierId") != null) {
            w.eq(SupPurchaseOrder::getSupplierId, lng(p.get("supplierId")));
        }
        if (str(p.get("status")) != null) {
            w.eq(SupPurchaseOrder::getStatus, p.get("status"));
        }
        w.orderByDesc(SupPurchaseOrder::getId);
        Page<SupPurchaseOrder> page = poMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> list = page.getRecords().stream().map(po -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("po", po);
            SupSupplier supplier = supplierMapper.selectById(po.getSupplierId());
            m.put("supplierName", supplier == null ? "-" : supplier.getName());
            m.put("items", poItemMapper.selectList(new LambdaQueryWrapper<SupPurchaseItem>()
                    .eq(SupPurchaseItem::getPoId, po.getId())));
            return m;
        }).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    @Transactional
    public Map<String, Object> savePo(Map<String, Object> req) {
        Long supplierId = lng(req.get("supplierId"));
        SupSupplier supplier = supplierId == null ? null : supplierMapper.selectById(supplierId);
        if (supplier == null) {
            throw new BizException(ErrorCode.SUPPLIER_NOT_FOUND);
        }
        if (!qualified(supplier)) {
            throw new BizException(ErrorCode.SUPPLIER_QUALIFICATION_EXPIRED,
                    "供应商资质已过期或停用，已阻断新采购：" + supplier.getName());
        }
        SupPurchaseOrder po = new SupPurchaseOrder();
        po.setPoNo(codeGenerator.orderNo("PO"));
        po.setSupplierId(supplierId);
        po.setPoType(str(req.get("poType")) == null ? "PURCHASE" : str(req.get("poType")));
        po.setStatus("PENDING");
        if (req.get("deliveryDate") != null && !String.valueOf(req.get("deliveryDate")).isBlank()) {
            po.setDeliveryDate(LocalDate.parse(String.valueOf(req.get("deliveryDate"))));
        }
        BigDecimal total = BigDecimal.ZERO;
        po.setTotalAmount(BigDecimal.ZERO);
        poMapper.insert(po);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) req.getOrDefault("items", List.of());
        for (Map<String, Object> item : items) {
            SupPurchaseItem pi = new SupPurchaseItem();
            pi.setPoId(po.getId());
            pi.setItemName(str(item.get("itemName")));
            pi.setSpec(str(item.get("spec")));
            pi.setQty(new BigDecimal(String.valueOf(item.getOrDefault("qty", 0))));
            pi.setUnitPrice(new BigDecimal(String.valueOf(item.getOrDefault("unitPrice", 0))));
            pi.setAmount(pi.getQty().multiply(pi.getUnitPrice()));
            poItemMapper.insert(pi);
            total = total.add(pi.getAmount());
        }
        po.setTotalAmount(total);
        poMapper.updateById(po);
        Map<String, Object> m = toMap(po);
        m.put("supplierName", supplier.getName());
        return m;
    }

    public void acceptPo(Long id) {
        changePoStatus(id, "ACCEPTED", null);
    }

    public void rejectPo(Long id, String reason) {
        changePoStatus(id, "REJECTED", reason);
    }

    public void shipPo(Long id) {
        changePoStatus(id, "SHIPPED", null);
    }

    public void receivePo(Long id) {
        changePoStatus(id, "RECEIVED", null);
    }

    private void changePoStatus(Long id, String status, String reason) {
        SupPurchaseOrder po = poMapper.selectById(id);
        if (po == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        po.setStatus(status);
        po.setRejectReason(reason);
        poMapper.updateById(po);
    }

    // ------------------------- 对账 / 结算 -------------------------
    public PageResult<Map<String, Object>> reconciliationPage(Long supplierId, Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<SupReconciliation> w = new LambdaQueryWrapper<>();
        if (supplierId != null) {
            w.eq(SupReconciliation::getSupplierId, supplierId);
        }
        w.orderByDesc(SupReconciliation::getId);
        Page<SupReconciliation> page = reconciliationMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> list = page.getRecords().stream().map(r -> {
            Map<String, Object> m = toMap(r);
            SupSupplier s = supplierMapper.selectById(r.getSupplierId());
            m.put("supplierName", s == null ? "-" : s.getName());
            return m;
        }).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    public SupReconciliation createReconciliation(Map<String, Object> req) {
        SupReconciliation r = new SupReconciliation();
        r.setReconciliationNo(codeGenerator.settlementNo("RC"));
        r.setSupplierId(lng(req.get("supplierId")));
        r.setPeriod(str(req.get("period")) == null ? LocalDate.now().toString().substring(0, 7) : str(req.get("period")));
        r.setAmount(new BigDecimal(String.valueOf(req.getOrDefault("amount", 0))));
        r.setStatus("PENDING");
        reconciliationMapper.insert(r);
        return r;
    }

    public void disputeReconciliation(Long id, String reason) {
        SupReconciliation r = reconciliationMapper.selectById(id);
        if (r == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        r.setStatus("DISPUTED");
        r.setDisputeReason(reason);
        reconciliationMapper.updateById(r);
    }

    public void confirmReconciliation(Long id) {
        SupReconciliation r = reconciliationMapper.selectById(id);
        if (r == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        r.setStatus("CONFIRMED");
        reconciliationMapper.updateById(r);
    }

    public PageResult<Map<String, Object>> settlementPage(Long supplierId, Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<SupSettlement> w = new LambdaQueryWrapper<>();
        if (supplierId != null) {
            w.eq(SupSettlement::getSupplierId, supplierId);
        }
        w.orderByDesc(SupSettlement::getId);
        Page<SupSettlement> page = settlementMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> list = page.getRecords().stream().map(s -> {
            Map<String, Object> m = toMap(s);
            SupSupplier sup = supplierMapper.selectById(s.getSupplierId());
            m.put("supplierName", sup == null ? "-" : sup.getName());
            return m;
        }).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    public SupSettlement createSettlement(Map<String, Object> req) {
        SupSettlement s = new SupSettlement();
        s.setSettlementNo(codeGenerator.settlementNo("SS"));
        s.setSupplierId(lng(req.get("supplierId")));
        s.setReconciliationId(lng(req.get("reconciliationId")));
        s.setAmount(new BigDecimal(String.valueOf(req.getOrDefault("amount", 0))));
        s.setInvoiceStatus("NONE");
        s.setStatus("PENDING");
        settlementMapper.insert(s);
        return s;
    }

    public void requestInvoice(Long settlementId) {
        SupSettlement s = settlementMapper.selectById(settlementId);
        if (s == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        s.setInvoiceStatus("REQUESTED");
        settlementMapper.updateById(s);
    }

    public void issueInvoice(Long settlementId) {
        SupSettlement s = settlementMapper.selectById(settlementId);
        if (s == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        s.setInvoiceStatus("ISSUED");
        settlementMapper.updateById(s);
    }

    public void paySettlement(Long settlementId) {
        SupSettlement s = settlementMapper.selectById(settlementId);
        if (s == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        s.setStatus("PAID");
        s.setPaidAt(LocalDateTime.now());
        settlementMapper.updateById(s);
    }

    // ------------------------- 供应商端 -------------------------
    public SupSupplier currentSupplier() {
        Long userId = UserContext.getUserId();
        SysUser user = userMapper.selectById(userId);
        if (user == null || user.getRelationId() == null) {
            throw new BizException(ErrorCode.FORBIDDEN, "当前账号未绑定供应商");
        }
        SupSupplier supplier = supplierMapper.selectById(user.getRelationId());
        if (supplier == null) {
            throw new BizException(ErrorCode.SUPPLIER_NOT_FOUND);
        }
        return supplier;
    }

    public Map<String, Object> supplierProfile() {
        SupSupplier s = currentSupplier();
        Map<String, Object> m = toMap(s);
        m.put("phone", MaskUtil.phone(s.getPhone()));
        m.put("qualified", qualified(s));
        m.put("licenseExpire", s.getLicenseExpire());
        m.put("reportExpire", s.getReportExpire());
        return m;
    }

    public void updateQualification(Map<String, Object> req) {
        SupSupplier s = currentSupplier();
        if (req.get("licenseUrl") != null) {
            s.setLicenseUrl(str(req.get("licenseUrl")));
        }
        if (req.get("licenseExpire") != null && !String.valueOf(req.get("licenseExpire")).isBlank()) {
            s.setLicenseExpire(LocalDate.parse(String.valueOf(req.get("licenseExpire"))));
        }
        if (req.get("reportUrl") != null) {
            s.setReportUrl(str(req.get("reportUrl")));
        }
        if (req.get("reportExpire") != null && !String.valueOf(req.get("reportExpire")).isBlank()) {
            s.setReportExpire(LocalDate.parse(String.valueOf(req.get("reportExpire"))));
        }
        supplierMapper.updateById(s);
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
}
