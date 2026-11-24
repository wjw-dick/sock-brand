package com.sockbrand.modules.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.context.TenantContext;
import com.sockbrand.common.util.TenantScope;
import com.sockbrand.modules.inventory.entity.InvStock;
import com.sockbrand.modules.inventory.mapper.InvStockMapper;
import com.sockbrand.modules.mp.entity.MpAccount;
import com.sockbrand.modules.mp.mapper.MpAccountMapper;
import com.sockbrand.modules.platform.entity.PlatformQuotaUsage;
import com.sockbrand.modules.platform.entity.PlatformTenant;
import com.sockbrand.modules.platform.mapper.PlatformQuotaUsageMapper;
import com.sockbrand.modules.platform.mapper.PlatformTenantMapper;
import com.sockbrand.modules.product.entity.PdSpu;
import com.sockbrand.modules.product.mapper.PdSpuMapper;
import com.sockbrand.modules.system.entity.SysStorageFile;
import com.sockbrand.modules.system.entity.SysUser;
import com.sockbrand.modules.system.mapper.SysStorageFileMapper;
import com.sockbrand.modules.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class QuotaService {

    private final PlatformTenantMapper tenantMapper;
    private final PlatformQuotaUsageMapper usageMapper;
    private final SysUserMapper userMapper;
    private final PdSpuMapper spuMapper;
    private final MpAccountMapper mpAccountMapper;
    private final SysStorageFileMapper storageFileMapper;
    private final InvStockMapper stockMapper;

    public PlatformTenant tenant() {
        Long tenantId = TenantContext.requireTenantId();
        PlatformTenant t = tenantMapper.selectById(tenantId);
        if (t == null) {
            throw new BizException(ErrorCode.PLATFORM_TENANT_NOT_FOUND);
        }
        return t;
    }

    public Map<String, Object> usage(Long tenantId) {
        PlatformTenant tenant = tenantMapper.selectById(tenantId);
        if (tenant == null) {
            throw new BizException(ErrorCode.PLATFORM_TENANT_NOT_FOUND);
        }
        long seats = TenantScope.run(tenantId, () -> userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getStatus, "active")));
        long spus = TenantScope.run(tenantId, () -> spuMapper.selectCount(null));
        long mps = TenantScope.run(tenantId, () -> mpAccountMapper.selectCount(new LambdaQueryWrapper<MpAccount>()
                .eq(MpAccount::getAccountType, "MP")));
        BigDecimal storageMb = TenantScope.run(tenantId, () -> {
            var files = storageFileMapper.selectList(null);
            long bytes = files.stream().mapToLong(f -> f.getSizeBytes() == null ? 0 : f.getSizeBytes()).sum();
            return BigDecimal.valueOf(bytes).divide(BigDecimal.valueOf(1024 * 1024), 2, RoundingMode.HALF_UP);
        });
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("seatUsed", seats);
        map.put("seatLimit", tenant.getSeatLimit());
        map.put("spuUsed", spus);
        map.put("spuLimit", tenant.getSpuLimit());
        map.put("mpUsed", mps);
        map.put("mpLimit", tenant.getMpAccountLimit());
        map.put("storageUsedMb", storageMb);
        map.put("storageLimitGb", tenant.getStorageQuotaGb());
        map.put("smsUsed", 0);
        map.put("smsLimit", tenant.getSmsQuota());
        map.put("apiUsed", 0);
        map.put("apiLimit", tenant.getApiQuota());
        return map;
    }

    public void assertSpuQuota() {
        PlatformTenant tenant = tenant();
        long used = spuMapper.selectCount(null);
        if (tenant.getSpuLimit() != null && used >= tenant.getSpuLimit()) {
            throw new BizException(ErrorCode.TENANT_SPU_EXCEEDED,
                    "SPU 已达套餐上限 " + tenant.getSpuLimit() + "，请升级套餐");
        }
    }

    public void assertSeatQuota() {
        PlatformTenant tenant = tenant();
        long used = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getStatus, "active"));
        if (tenant.getSeatLimit() != null && used >= tenant.getSeatLimit()) {
            throw new BizException(ErrorCode.TENANT_SEAT_EXCEEDED,
                    "席位已达上限 " + tenant.getSeatLimit() + "，请升级套餐");
        }
    }

    public void assertMpQuota() {
        PlatformTenant tenant = tenant();
        long used = mpAccountMapper.selectCount(new LambdaQueryWrapper<MpAccount>().eq(MpAccount::getAccountType, "MP"));
        if (tenant.getMpAccountLimit() != null && used >= tenant.getMpAccountLimit()) {
            throw new BizException(ErrorCode.TENANT_QUOTA_EXCEEDED,
                    "公众号数量已达上限 " + tenant.getMpAccountLimit());
        }
    }

    public void assertStorageQuota(long additionalBytes) {
        PlatformTenant tenant = tenant();
        BigDecimal limitMb = BigDecimal.valueOf(tenant.getStorageQuotaGb() == null ? 0 : tenant.getStorageQuotaGb())
                .multiply(BigDecimal.valueOf(1024));
        var files = storageFileMapper.selectList(null);
        long bytes = files.stream().mapToLong(f -> f.getSizeBytes() == null ? 0 : f.getSizeBytes()).sum();
        BigDecimal usedMb = BigDecimal.valueOf(bytes + additionalBytes)
                .divide(BigDecimal.valueOf(1024 * 1024), 2, RoundingMode.HALF_UP);
        if (usedMb.compareTo(limitMb) > 0) {
            throw new BizException(ErrorCode.TENANT_STORAGE_EXCEEDED,
                    "存储已超过 " + tenant.getStorageQuotaGb() + "GB 套餐配额");
        }
    }

    public void recordFile(SysStorageFile file) {
        storageFileMapper.insert(file);
        recalc();
    }

    public void recalc() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null || tenantId == 0) {
            return;
        }
        Map<String, Object> u = usage(tenantId);
        LocalDate today = LocalDate.now();
        PlatformQuotaUsage usage = usageMapper.selectOne(new LambdaQueryWrapper<PlatformQuotaUsage>()
                .eq(PlatformQuotaUsage::getTenantId, tenantId)
                .eq(PlatformQuotaUsage::getStatDate, today).last("limit 1"));
        if (usage == null) {
            usage = new PlatformQuotaUsage();
            usage.setTenantId(tenantId);
            usage.setStatDate(today);
        }
        usage.setSeatsUsed(((Number) u.get("seatUsed")).intValue());
        usage.setSpuUsed(((Number) u.get("spuUsed")).intValue());
        usage.setMpUsed(((Number) u.get("mpUsed")).intValue());
        usage.setStorageUsedMb((BigDecimal) u.get("storageUsedMb"));
        usage.setSmsUsed(0);
        usage.setApiUsed(0L);
        if (usage.getId() == null) {
            usageMapper.insert(usage);
        } else {
            usageMapper.updateById(usage);
        }
    }

    public long stockTotal(Long tenantId) {
        return TenantScope.run(tenantId, () -> {
            var list = stockMapper.selectList(null);
            return list.stream().mapToLong(s -> s.getPhysicalQty() == null ? 0 : s.getPhysicalQty()).sum();
        });
    }
}
