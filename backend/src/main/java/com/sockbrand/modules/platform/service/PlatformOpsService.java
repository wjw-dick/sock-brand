package com.sockbrand.modules.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.util.CodeGenerator;
import com.sockbrand.common.util.TenantScope;
import com.sockbrand.modules.platform.entity.PlatformAnnouncement;
import com.sockbrand.modules.platform.entity.PlatformAnnouncementRead;
import com.sockbrand.modules.platform.entity.PlatformAudit;
import com.sockbrand.modules.platform.entity.PlatformBill;
import com.sockbrand.modules.platform.entity.PlatformPlan;
import com.sockbrand.modules.platform.entity.PlatformTenant;
import com.sockbrand.modules.platform.entity.PlatformUser;
import com.sockbrand.modules.platform.mapper.PlatformAnnouncementMapper;
import com.sockbrand.modules.platform.mapper.PlatformAnnouncementReadMapper;
import com.sockbrand.modules.platform.mapper.PlatformAuditMapper;
import com.sockbrand.modules.platform.mapper.PlatformBillMapper;
import com.sockbrand.modules.platform.mapper.PlatformPlanMapper;
import com.sockbrand.modules.platform.mapper.PlatformTenantMapper;
import com.sockbrand.modules.platform.mapper.PlatformUserMapper;
import com.sockbrand.modules.system.entity.SysUser;
import com.sockbrand.modules.system.mapper.SysStorageFileMapper;
import com.sockbrand.modules.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PlatformOpsService {

    private final PlatformBillMapper billMapper;
    private final PlatformTenantMapper tenantMapper;
    private final PlatformPlanMapper planMapper;
    private final PlatformAuditMapper auditMapper;
    private final PlatformAnnouncementMapper announcementMapper;
    private final PlatformAnnouncementReadMapper announcementReadMapper;
    private final PlatformUserMapper platformUserMapper;
    private final SysUserMapper sysUserMapper;
    private final SysStorageFileMapper storageFileMapper;
    private final CodeGenerator codeGenerator;
    private final BCryptPasswordEncoder encoder;
    private final ObjectMapper objectMapper;

    public PageResult<Map<String, Object>> billPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<PlatformBill> w = new LambdaQueryWrapper<>();
        if (p.get("tenantId") != null) {
            w.eq(PlatformBill::getTenantId, num(p.get("tenantId"), 0));
        }
        if (str(p.get("period")) != null) {
            w.eq(PlatformBill::getPeriod, str(p.get("period")));
        }
        if (str(p.get("status")) != null) {
            w.eq(PlatformBill::getStatus, str(p.get("status")));
        }
        w.orderByDesc(PlatformBill::getId);
        Page<PlatformBill> page = billMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> list = page.getRecords().stream().map(b -> {
            Map<String, Object> m = toMap(b);
            PlatformTenant t = tenantMapper.selectById(b.getTenantId());
            m.put("tenantName", t == null ? "-" : t.getTenantName());
            m.put("tenantCode", t == null ? "-" : t.getTenantCode());
            return m;
        }).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    @Transactional
    public int generateBills(String period) {
        String target = period == null || period.isBlank()
                ? LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM")) : period;
        List<PlatformTenant> tenants = tenantMapper.selectList(new LambdaQueryWrapper<PlatformTenant>()
                .ne(PlatformTenant::getStatus, "expired"));
        int created = 0;
        for (PlatformTenant t : tenants) {
            long exists = billMapper.selectCount(new LambdaQueryWrapper<PlatformBill>()
                    .eq(PlatformBill::getTenantId, t.getId()).eq(PlatformBill::getPeriod, target));
            if (exists > 0) {
                continue;
            }
            PlatformPlan plan = t.getPlanId() == null ? null : planMapper.selectById(t.getPlanId());
            BigDecimal unit = plan == null || plan.getPriceMonthly() == null ? BigDecimal.ZERO : plan.getPriceMonthly();
            long seats = TenantScope.run(t.getId(), () -> sysUserMapper.selectCount(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getStatus, "active")));
            PlatformBill seatBill = new PlatformBill();
            seatBill.setBillNo(codeGenerator.billNo());
            seatBill.setTenantId(t.getId());
            seatBill.setPeriod(target);
            seatBill.setItem("席位费");
            seatBill.setQuantity(BigDecimal.valueOf(seats));
            seatBill.setUnitPrice(unit);
            seatBill.setAmount(unit.multiply(BigDecimal.valueOf(seats)));
            seatBill.setStatus("UNPAID");
            seatBill.setDueDate(LocalDate.now().plusDays(15));
            billMapper.insert(seatBill);

            BigDecimal storageGb = TenantScope.run(t.getId(), () -> {
                long bytes = storageFileMapper.selectList(null).stream()
                        .mapToLong(f -> f.getSizeBytes() == null ? 0 : f.getSizeBytes()).sum();
                return BigDecimal.valueOf(bytes).divide(BigDecimal.valueOf(1024L * 1024 * 1024), 2, RoundingMode.HALF_UP);
            });
            PlatformBill storageBill = new PlatformBill();
            storageBill.setBillNo(codeGenerator.billNo());
            storageBill.setTenantId(t.getId());
            storageBill.setPeriod(target);
            storageBill.setItem("存储费");
            storageBill.setQuantity(storageGb);
            storageBill.setUnitPrice(new BigDecimal("2.00"));
            storageBill.setAmount(storageGb.multiply(new BigDecimal("2.00")));
            storageBill.setStatus("UNPAID");
            storageBill.setDueDate(LocalDate.now().plusDays(15));
            billMapper.insert(storageBill);
            created += 2;
        }
        return created;
    }

    public void markPaid(Long id) {
        PlatformBill bill = billMapper.selectById(id);
        if (bill == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "账单不存在");
        }
        bill.setStatus("PAID");
        bill.setPaidAt(LocalDateTime.now());
        billMapper.updateById(bill);
    }

    public byte[] exportBills(Map<String, Object> p) {
        List<PlatformBill> bills = billMapper.selectList(new LambdaQueryWrapper<PlatformBill>()
                .orderByDesc(PlatformBill::getId));
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("平台账单");
            String[] headers = {"账单号", "租户", "账期", "计费项", "数量", "单价", "金额", "状态", "到期日"};
            Row head = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                head.createCell(i).setCellValue(headers[i]);
            }
            int r = 1;
            for (PlatformBill b : bills) {
                PlatformTenant t = tenantMapper.selectById(b.getTenantId());
                Row row = sheet.createRow(r++);
                row.createCell(0).setCellValue(b.getBillNo());
                row.createCell(1).setCellValue(t == null ? "-" : t.getTenantName());
                row.createCell(2).setCellValue(b.getPeriod());
                row.createCell(3).setCellValue(b.getItem());
                row.createCell(4).setCellValue(b.getQuantity() == null ? 0 : b.getQuantity().doubleValue());
                row.createCell(5).setCellValue(b.getUnitPrice() == null ? 0 : b.getUnitPrice().doubleValue());
                row.createCell(6).setCellValue(b.getAmount() == null ? 0 : b.getAmount().doubleValue());
                row.createCell(7).setCellValue(b.getStatus());
                row.createCell(8).setCellValue(b.getDueDate() == null ? "" : b.getDueDate().toString());
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "导出失败");
        }
    }

    public PageResult<PlatformAudit> auditPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<PlatformAudit> w = new LambdaQueryWrapper<>();
        if (p.get("tenantId") != null) {
            w.eq(PlatformAudit::getTenantId, num(p.get("tenantId"), 0));
        }
        if (str(p.get("operator")) != null) {
            w.like(PlatformAudit::getOperatorName, p.get("operator"));
        }
        if (str(p.get("action")) != null) {
            w.like(PlatformAudit::getAction, p.get("action"));
        }
        if (str(p.get("start")) != null) {
            w.ge(PlatformAudit::getCreatedAt, LocalDate.parse(str(p.get("start"))).atStartOfDay());
        }
        if (str(p.get("end")) != null) {
            w.le(PlatformAudit::getCreatedAt, LocalDate.parse(str(p.get("end"))).atTime(23, 59, 59));
        }
        w.orderByDesc(PlatformAudit::getId);
        Page<PlatformAudit> page = auditMapper.selectPage(new Page<>(pageNo, size), w);
        return PageResult.of(page.getRecords(), page.getTotal(), pageNo, size);
    }

    public PageResult<PlatformAnnouncement> announcementPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        Page<PlatformAnnouncement> page = announcementMapper.selectPage(new Page<>(pageNo, size),
                new LambdaQueryWrapper<PlatformAnnouncement>().orderByDesc(PlatformAnnouncement::getId));
        return PageResult.of(page.getRecords(), page.getTotal(), pageNo, size);
    }

    public PlatformAnnouncement saveAnnouncement(Map<String, Object> req) {
        Long id = req.get("id") == null ? null : num(req.get("id"), 0);
        PlatformAnnouncement a = id == null ? new PlatformAnnouncement() : announcementMapper.selectById(id);
        if (a == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        a.setTitle(str(req.get("title")));
        a.setContent(str(req.get("content")));
        a.setTargetType(str(req.get("targetType")) == null ? "ALL" : str(req.get("targetType")));
        a.setTargetIds(str(req.get("targetIds")));
        a.setStatus(str(req.get("status")) == null ? "DRAFT" : str(req.get("status")));
        if ("PUBLISHED".equals(a.getStatus()) && a.getPublishAt() == null) {
            a.setPublishAt(LocalDateTime.now());
        }
        if (a.getId() == null) {
            announcementMapper.insert(a);
        } else {
            announcementMapper.updateById(a);
        }
        return a;
    }

    public void deleteAnnouncement(Long id) {
        announcementMapper.deleteById(id);
    }

    public Map<String, Object> announcementReadStats(Long id) {
        long total = tenantMapper.selectCount(null);
        long read = announcementReadMapper.selectCount(new LambdaQueryWrapper<PlatformAnnouncementRead>()
                .eq(PlatformAnnouncementRead::getAnnouncementId, id));
        return Map.of("total", total, "read", read, "unread", Math.max(0, total - read));
    }

    public PageResult<Map<String, Object>> platformUserPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        Page<PlatformUser> page = platformUserMapper.selectPage(new Page<>(pageNo, size),
                new LambdaQueryWrapper<PlatformUser>().orderByAsc(PlatformUser::getId));
        List<Map<String, Object>> list = page.getRecords().stream().map(u -> {
            Map<String, Object> m = toMap(u);
            m.remove("password");
            return m;
        }).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    public void savePlatformUser(Map<String, Object> req) {
        Long id = req.get("id") == null ? null : num(req.get("id"), 0);
        PlatformUser u = id == null ? new PlatformUser() : platformUserMapper.selectById(id);
        if (u == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        u.setUsername(str(req.get("username")));
        u.setNickname(str(req.get("nickname")));
        u.setRoleCode(str(req.get("roleCode")) == null ? "PLATFORM_OPS" : str(req.get("roleCode")));
        u.setPhone(str(req.get("phone")));
        u.setEmail(str(req.get("email")));
        u.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (u.getId() == null) {
            String pwd = str(req.get("password")) == null ? "123456" : str(req.get("password"));
            u.setPassword(encoder.encode(pwd));
            platformUserMapper.insert(u);
        } else {
            platformUserMapper.updateById(u);
        }
    }

    public void resetPlatformUserPassword(Long id, String password) {
        PlatformUser u = platformUserMapper.selectById(id);
        if (u == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        u.setPassword(encoder.encode(password == null || password.isBlank() ? "123456" : password));
        platformUserMapper.updateById(u);
    }

    private Map<String, Object> toMap(Object bean) {
        return objectMapper.convertValue(bean, new com.fasterxml.jackson.core.type.TypeReference<LinkedHashMap<String, Object>>() {
        });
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
