package com.sockbrand.modules.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.context.TenantContext;
import com.sockbrand.common.util.TenantScope;
import com.sockbrand.modules.cms.entity.CmsFactory;
import com.sockbrand.modules.cms.mapper.CmsFactoryMapper;
import com.sockbrand.modules.inventory.entity.InvWarehouse;
import com.sockbrand.modules.inventory.mapper.InvWarehouseMapper;
import com.sockbrand.modules.platform.TenantDefaults;
import com.sockbrand.modules.platform.entity.PlatformBill;
import com.sockbrand.modules.platform.entity.PlatformPlan;
import com.sockbrand.modules.platform.entity.PlatformTenant;
import com.sockbrand.modules.platform.mapper.PlatformBillMapper;
import com.sockbrand.modules.platform.mapper.PlatformPlanMapper;
import com.sockbrand.modules.platform.mapper.PlatformTenantMapper;
import com.sockbrand.modules.product.entity.PdCategory;
import com.sockbrand.modules.product.entity.PdColor;
import com.sockbrand.modules.product.entity.PdSize;
import com.sockbrand.modules.product.mapper.PdCategoryMapper;
import com.sockbrand.modules.product.mapper.PdColorMapper;
import com.sockbrand.modules.product.mapper.PdSizeMapper;
import com.sockbrand.modules.system.entity.SysLanguage;
import com.sockbrand.modules.system.entity.SysMenu;
import com.sockbrand.modules.system.entity.SysMsgConfig;
import com.sockbrand.modules.system.entity.SysParam;
import com.sockbrand.modules.system.entity.SysRole;
import com.sockbrand.modules.system.entity.SysStorageConfig;
import com.sockbrand.modules.system.entity.SysUser;
import com.sockbrand.modules.system.entity.SysUserRole;
import com.sockbrand.modules.system.mapper.SysLanguageMapper;
import com.sockbrand.modules.system.mapper.SysMenuMapper;
import com.sockbrand.modules.system.mapper.SysMsgConfigMapper;
import com.sockbrand.modules.system.mapper.SysParamMapper;
import com.sockbrand.modules.system.mapper.SysRoleMapper;
import com.sockbrand.modules.system.mapper.SysStorageConfigMapper;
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
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlatformAdminService {

    private final PlatformTenantMapper tenantMapper;
    private final PlatformPlanMapper planMapper;
    private final PlatformBillMapper billMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysParamMapper paramMapper;
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysStorageConfigMapper storageConfigMapper;
    private final SysMsgConfigMapper msgConfigMapper;
    private final SysLanguageMapper languageMapper;
    private final InvWarehouseMapper warehouseMapper;
    private final PdCategoryMapper categoryMapper;
    private final PdColorMapper colorMapper;
    private final PdSizeMapper sizeMapper;
    private final CmsFactoryMapper factoryMapper;
    private final QuotaService quotaService;
    private final BCryptPasswordEncoder encoder;
    private final ObjectMapper objectMapper;

    public PageResult<Map<String, Object>> tenantPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<PlatformTenant> w = new LambdaQueryWrapper<>();
        if (str(p.get("keyword")) != null) {
            w.and(q -> q.like(PlatformTenant::getTenantCode, p.get("keyword"))
                    .or().like(PlatformTenant::getTenantName, p.get("keyword")));
        }
        if (str(p.get("status")) != null) {
            w.eq(PlatformTenant::getStatus, p.get("status"));
        }
        if (p.get("planId") != null) {
            w.eq(PlatformTenant::getPlanId, num(p.get("planId"), 0));
        }
        if (p.get("expiringDays") != null) {
            w.le(PlatformTenant::getExpireAt, LocalDateTime.now().plusDays(num(p.get("expiringDays"), 30)));
        }
        w.orderByDesc(PlatformTenant::getId);
        Page<PlatformTenant> result = tenantMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> list = result.getRecords().stream().map(this::tenantRow).collect(Collectors.toList());
        return PageResult.of(list, result.getTotal(), pageNo, size);
    }

    private Map<String, Object> tenantRow(PlatformTenant t) {
        Map<String, Object> m = beanToMap(t);
        m.put("contactPhone", com.sockbrand.common.util.MaskUtil.phone(t.getContactPhone()));
        PlatformPlan plan = t.getPlanId() == null ? null : planMapper.selectById(t.getPlanId());
        m.put("planName", plan == null ? "-" : plan.getPlanName());
        m.put("quota", quotaService.usage(t.getId()));
        return m;
    }

    public Map<String, Object> tenantDetail(Long id) {
        PlatformTenant t = tenantMapper.selectById(id);
        if (t == null) {
            throw new BizException(ErrorCode.PLATFORM_TENANT_NOT_FOUND);
        }
        Map<String, Object> m = tenantRow(t);
        m.put("recentBills", billMapper.selectList(new LambdaQueryWrapper<PlatformBill>()
                .eq(PlatformBill::getTenantId, id).orderByDesc(PlatformBill::getId).last("limit 6")));
        return m;
    }

    @Transactional
    public Map<String, Object> openTenant(Map<String, Object> req) {
        String code = str(req.get("tenantCode"));
        String name = str(req.get("tenantName"));
        if (code == null || !code.matches("^[a-z0-9-]{3,30}$")) {
            throw new BizException(ErrorCode.PARAM_ERROR, "租户编码需为 3-30 位小写字母/数字/短横线");
        }
        if (name == null || name.isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "租户名称不能为空");
        }
        if (tenantMapper.selectCount(new LambdaQueryWrapper<PlatformTenant>().eq(PlatformTenant::getTenantCode, code)) > 0) {
            throw new BizException(ErrorCode.PLATFORM_TENANT_CODE_EXISTS);
        }
        Long planId = req.get("planId") == null ? null : num(req.get("planId"), 0);
        PlatformPlan plan = planId == null ? planMapper.selectList(new LambdaQueryWrapper<PlatformPlan>()
                .orderByAsc(PlatformPlan::getSort).last("limit 1")).stream().findFirst().orElse(null)
                : planMapper.selectById(planId);
        if (plan == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "请选择套餐");
        }
        int trialDays = (int) num(req.get("trialDays"), plan.getTrialDays() == null ? 0 : plan.getTrialDays());
        PlatformTenant t = new PlatformTenant();
        t.setTenantCode(code);
        t.setTenantName(name);
        t.setIndustry(str(req.get("industry")));
        t.setContactName(str(req.get("contactName")));
        t.setContactPhone(str(req.get("contactPhone")));
        t.setPlanId(plan.getId());
        t.setSeatLimit(plan.getSeatLimit());
        t.setSpuLimit(plan.getSpuLimit());
        t.setMpAccountLimit(plan.getMpAccountLimit());
        t.setStorageQuotaGb(plan.getStorageQuotaGb());
        t.setSmsQuota(plan.getSmsQuota());
        t.setApiQuota(plan.getApiQuota());
        t.setStatus(trialDays > 0 ? "trial" : "active");
        t.setTrialEndAt(trialDays > 0 ? LocalDateTime.now().plusDays(trialDays) : null);
        t.setExpireAt(LocalDateTime.now().plusDays(trialDays > 0 ? trialDays : 365));
        t.setRemark(str(req.get("remark")));
        tenantMapper.insert(t);

        String adminAccount = str(req.get("adminAccount")) == null ? "admin" : str(req.get("adminAccount"));
        String adminPassword = str(req.get("adminPassword")) == null ? "admin123" : str(req.get("adminPassword"));
        initTenantDefaults(t, adminAccount, adminPassword);
        TenantScope.run(t.getId(), () -> quotaService.recalc());
        return tenantDetail(t.getId());
    }

    /**
     * 租户初始化：默认角色、主管理员、菜单、参数、仓库、存储、消息渠道、语言、商品字典、工厂档案。
     */
    @Transactional
    public void initTenantDefaults(PlatformTenant tenant, String adminAccount, String adminPassword) {
        Long tenantId = tenant.getId();
        TenantScope.run(tenantId, () -> {
            Map<String, Long> roleIds = new HashMap<>();
            for (String[] r : TenantDefaults.ROLES) {
                SysRole role = new SysRole();
                role.setRoleCode(r[0]);
                role.setRoleName(r[1]);
                role.setDescription(r[2]);
                role.setDataScope("ALL");
                role.setStatus("active");
                roleMapper.insert(role);
                roleIds.put(r[0], role.getId());
            }

            SysUser admin = new SysUser();
            admin.setUsername(adminAccount);
            admin.setPassword(encoder.encode(adminPassword));
            admin.setNickname("租户管理员");
            admin.setUserType("TENANT");
            admin.setStatus("active");
            userMapper.insert(admin);
            SysUserRole ur = new SysUserRole();
            ur.setUserId(admin.getId());
            ur.setRoleId(roleIds.get("TENANT_ADMIN"));
            userRoleMapper.insert(ur);

            Map<String, Long> parentIds = new HashMap<>();
            insertMenus(parentIds, TenantDefaults.PC_MENUS, "PC_ADMIN");
            insertMenus(parentIds, TenantDefaults.PORTAL_MENUS, "PORTAL");
            insertMenus(parentIds, TenantDefaults.MINI_TABBAR, "MINI");
            insertMenus(parentIds, TenantDefaults.H5_MENUS, "H5");
            insertMenus(parentIds, TenantDefaults.WECHAT_MENUS, "WECHAT");

            for (Map<String, Object> p : TenantDefaults.PARAMS) {
                SysParam param = new SysParam();
                param.setParamGroup((String) p.get("group"));
                param.setParamKey((String) p.get("key"));
                param.setParamValue((String) p.get("value"));
                param.setValueType("STRING");
                param.setRemark((String) p.get("remark"));
                paramMapper.insert(param);
            }

            String[][] warehouses = {
                    {"W001", "成品仓", "FINISHED", "园区 1 号库"},
                    {"W002", "档口仓", "STALL", "批发市场 A 区"},
                    {"W003", "退货仓", "RETURN", "园区 2 号库"}
            };
            for (String[] w : warehouses) {
                InvWarehouse wh = new InvWarehouse();
                wh.setCode(w[0]);
                wh.setName(w[1]);
                wh.setType(w[2]);
                wh.setAddress(w[3]);
                wh.setStatus("active");
                warehouseMapper.insert(wh);
            }

            SysStorageConfig sc = new SysStorageConfig();
            sc.setDriver("local");
            sc.setConfigJson("{}");
            sc.setStatus("active");
            storageConfigMapper.insert(sc);

            String[] channels = {"MP_TEMPLATE", "MINI_SUBSCRIBE", "APP_PUSH", "INBOX",
                    "SMS_ALIYUN", "SMS_TENCENT", "SMS_HUAWEI", "SMS_JD", "SMS_AWS", "SMS_LOCAL"};
            for (String ch : channels) {
                SysMsgConfig mc = new SysMsgConfig();
                mc.setChannel(ch);
                mc.setEnabled(0);
                mc.setConfigJson("{}");
                msgConfigMapper.insert(mc);
            }

            SysLanguage zh = new SysLanguage();
            zh.setLangCode("zh-CN");
            zh.setLangName("简体中文");
            zh.setEnabled(1);
            zh.setIsDefault(1);
            zh.setSort(1);
            languageMapper.insert(zh);
            SysLanguage en = new SysLanguage();
            en.setLangCode("en");
            en.setLangName("English");
            en.setEnabled(1);
            en.setIsDefault(0);
            en.setSort(2);
            languageMapper.insert(en);

            for (String[] c : TenantDefaults.CATEGORIES) {
                PdCategory cat = new PdCategory();
                cat.setParentId(0L);
                cat.setName(c[0]);
                cat.setNameEn(c[1]);
                cat.setSort(Integer.parseInt(c[2]));
                cat.setStatus("active");
                categoryMapper.insert(cat);
            }
            for (String[] c : TenantDefaults.COLORS) {
                PdColor color = new PdColor();
                color.setColorCode(c[0]);
                color.setColorName(c[1]);
                color.setColorNameEn(c[2]);
                color.setRgb(c[3]);
                color.setStatus("active");
                colorMapper.insert(color);
            }
            for (String[] s : TenantDefaults.SIZES) {
                PdSize size = new PdSize();
                size.setSizeCode(s[0]);
                size.setSizeName(s[1]);
                size.setSizeType(s[2]);
                if (s[3] != null) {
                    size.setFootMin(new BigDecimal(s[3]));
                }
                if (s[4] != null) {
                    size.setFootMax(new BigDecimal(s[4]));
                }
                if (s[5] != null) {
                    size.setShoeMin(Integer.parseInt(s[5]));
                }
                if (s[6] != null) {
                    size.setShoeMax(Integer.parseInt(s[6]));
                }
                if (s[7] != null) {
                    size.setAgeMinMonth(Integer.parseInt(s[7]));
                }
                if (s[8] != null) {
                    size.setAgeMaxMonth(Integer.parseInt(s[8]));
                }
                size.setStatus("active");
                sizeMapper.insert(size);
            }

            CmsFactory factory = new CmsFactory();
            factory.setName(tenant.getTenantName());
            factory.setNeedleTypes("168 针 / 200 针");
            factory.setMonthlyCapacity("月产能 120 万双");
            factory.setIntro("自有袜机车间、定型染色后整与质检包装，支持品牌零售、批发代发与 OEM/ODM。");
            factory.setIntroEn("Own knitting workshop, finishing, dyeing and QC. Supporting retail, wholesale dropship and OEM/ODM.");
            factoryMapper.insert(factory);
            return null;
        });
    }

    private void insertMenus(Map<String, Long> parentIds, List<String[]> defs, String endType) {
        int order = 0;
        for (String[] d : defs) {
            SysMenu menu = new SysMenu();
            menu.setEndType(endType);
            menu.setMenuName(d[1]);
            menu.setMenuNameEn(d[2]);
            menu.setPath(d[3]);
            menu.setIcon(d[4]);
            menu.setSort(Integer.parseInt(d[5]));
            menu.setVisible(1);
            menu.setMenuType(d[0] == null ? "DIR" : "MENU");
            Long parentId = d[0] == null ? 0L : parentIds.get(endType + ":" + d[0]);
            menu.setParentId(parentId == null ? 0L : parentId);
            menuMapper.insert(menu);
            if (d[0] == null) {
                parentIds.put(endType + ":" + d[1], menu.getId());
            }
            order++;
        }
    }

    public Map<String, Object> updateTenant(Long id, Map<String, Object> req) {
        PlatformTenant t = tenantMapper.selectById(id);
        if (t == null) {
            throw new BizException(ErrorCode.PLATFORM_TENANT_NOT_FOUND);
        }
        if (req.get("tenantName") != null) {
            t.setTenantName(str(req.get("tenantName")));
        }
        if (req.get("industry") != null) {
            t.setIndustry(str(req.get("industry")));
        }
        if (req.get("contactName") != null) {
            t.setContactName(str(req.get("contactName")));
        }
        if (req.get("contactPhone") != null) {
            t.setContactPhone(str(req.get("contactPhone")));
        }
        if (req.get("remark") != null) {
            t.setRemark(str(req.get("remark")));
        }
        if (req.get("seatLimit") != null) {
            t.setSeatLimit((int) num(req.get("seatLimit"), t.getSeatLimit()));
        }
        if (req.get("spuLimit") != null) {
            t.setSpuLimit((int) num(req.get("spuLimit"), t.getSpuLimit()));
        }
        if (req.get("mpAccountLimit") != null) {
            t.setMpAccountLimit((int) num(req.get("mpAccountLimit"), t.getMpAccountLimit()));
        }
        if (req.get("storageQuotaGb") != null) {
            t.setStorageQuotaGb((int) num(req.get("storageQuotaGb"), t.getStorageQuotaGb()));
        }
        if (req.get("smsQuota") != null) {
            t.setSmsQuota((int) num(req.get("smsQuota"), t.getSmsQuota()));
        }
        if (req.get("apiQuota") != null) {
            t.setApiQuota((int) num(req.get("apiQuota"), t.getApiQuota()));
        }
        tenantMapper.updateById(t);
        return tenantDetail(id);
    }

    public void changeStatus(Long id, String action, Integer months) {
        PlatformTenant t = tenantMapper.selectById(id);
        if (t == null) {
            throw new BizException(ErrorCode.PLATFORM_TENANT_NOT_FOUND);
        }
        switch (action) {
            case "suspend" -> t.setStatus("suspended");
            case "resume" -> {
                t.setStatus(LocalDateTime.now().isAfter(t.getExpireAt()) ? "expired" : "active");
            }
            case "overdue" -> t.setStatus("overdue");
            case "renew" -> {
                LocalDateTime base = t.getExpireAt() == null || t.getExpireAt().isBefore(LocalDateTime.now())
                        ? LocalDateTime.now() : t.getExpireAt();
                t.setExpireAt(base.plusMonths(months == null ? 12 : months));
                t.setStatus("active");
            }
            case "delete" -> {
                t.setStatus("expired");
                t.setRemark("已归档（" + LocalDateTime.now().toLocalDate() + "）" + (t.getRemark() == null ? "" : " " + t.getRemark()));
            }
            default -> throw new BizException(ErrorCode.PARAM_ERROR, "不支持的操作");
        }
        tenantMapper.updateById(t);
    }

    public Map<String, Object> dashboard() {
        List<PlatformTenant> all = tenantMapper.selectList(null);
        long total = all.size();
        long active = all.stream().filter(t -> "active".equals(t.getStatus())).count();
        long trial = all.stream().filter(t -> "trial".equals(t.getStatus())).count();
        long expiring = all.stream().filter(t -> t.getExpireAt() != null
                && t.getExpireAt().isBefore(LocalDateTime.now().plusDays(30))).count();
        long suspended = all.stream().filter(t -> "suspended".equals(t.getStatus())).count();

        List<PlatformBill> bills = billMapper.selectList(null);
        BigDecimal revenue = bills.stream().filter(b -> "PAID".equals(b.getStatus()))
                .map(PlatformBill::getAmount).filter(a -> a != null).reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, BigDecimal> trend = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusMonths(i);
            String key = d.getYear() + "-" + String.format("%02d", d.getMonthValue());
            trend.put(key, BigDecimal.ZERO);
        }
        for (PlatformBill b : bills) {
            if (!"PAID".equals(b.getStatus()) || b.getCreatedAt() == null || b.getAmount() == null) {
                continue;
            }
            String key = b.getCreatedAt().getYear() + "-" + String.format("%02d", b.getCreatedAt().getMonthValue());
            if (trend.containsKey(key)) {
                trend.put(key, trend.get(key).add(b.getAmount()));
            }
        }
        Map<String, Long> planDist = new LinkedHashMap<>();
        for (PlatformTenant t : all) {
            PlatformPlan p = t.getPlanId() == null ? null : planMapper.selectById(t.getPlanId());
            planDist.merge(p == null ? "未分配" : p.getPlanName(), 1L, Long::sum);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalTenants", total);
        m.put("activeTenants", active);
        m.put("trialTenants", trial);
        m.put("expiringTenants", expiring);
        m.put("suspendedTenants", suspended);
        m.put("revenueTotal", revenue);
        m.put("revenueTrend", trend.entrySet().stream()
                .map(e -> Map.of("month", e.getKey(), "amount", e.getValue())).toList());
        m.put("planDistribution", planDist.entrySet().stream()
                .map(e -> Map.of("name", e.getKey(), "value", e.getValue())).toList());
        m.put("recentTenants", all.stream().sorted((a, b) -> Long.compare(b.getId(), a.getId()))
                .limit(6).map(this::tenantRow).toList());
        return m;
    }

    public List<PlatformPlan> plans() {
        return planMapper.selectList(new LambdaQueryWrapper<PlatformPlan>().orderByAsc(PlatformPlan::getSort));
    }

    public PlatformPlan savePlan(Map<String, Object> req) {
        Long id = req.get("id") == null ? null : num(req.get("id"), 0);
        PlatformPlan p = id == null ? new PlatformPlan() : planMapper.selectById(id);
        if (p == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "套餐不存在");
        }
        p.setPlanName(str(req.get("planName")));
        p.setPriceMonthly(req.get("priceMonthly") == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(req.get("priceMonthly"))));
        p.setPeriod(str(req.get("period")) == null ? "MONTH" : str(req.get("period")));
        p.setSeatLimit((int) num(req.get("seatLimit"), 10));
        p.setSpuLimit((int) num(req.get("spuLimit"), 1000));
        p.setMpAccountLimit((int) num(req.get("mpAccountLimit"), 5));
        p.setStorageQuotaGb((int) num(req.get("storageQuotaGb"), 50));
        p.setSmsQuota((int) num(req.get("smsQuota"), 10000));
        p.setApiQuota((int) num(req.get("apiQuota"), 1000000));
        p.setTrialDays((int) num(req.get("trialDays"), 14));
        p.setSort((int) num(req.get("sort"), 0));
        p.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        p.setRemark(str(req.get("remark")));
        if (p.getId() == null) {
            planMapper.insert(p);
        } else {
            planMapper.updateById(p);
        }
        return p;
    }

    public void deletePlan(Long id) {
        long used = tenantMapper.selectCount(new LambdaQueryWrapper<PlatformTenant>().eq(PlatformTenant::getPlanId, id));
        if (used > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "该套餐仍有 " + used + " 个租户在用，不能删除");
        }
        planMapper.deleteById(id);
    }

    private Map<String, Object> beanToMap(Object bean) {
        try {
            return objectMapper.convertValue(bean, new com.fasterxml.jackson.core.type.TypeReference<LinkedHashMap<String, Object>>() {
            });
        } catch (Exception e) {
            return new LinkedHashMap<>();
        }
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
