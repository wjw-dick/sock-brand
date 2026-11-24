package com.sockbrand.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.context.TenantContext;
import com.sockbrand.common.util.MaskUtil;
import com.sockbrand.modules.platform.entity.PlatformAnnouncement;
import com.sockbrand.modules.platform.entity.PlatformAnnouncementRead;
import com.sockbrand.modules.platform.mapper.PlatformAnnouncementMapper;
import com.sockbrand.modules.platform.mapper.PlatformAnnouncementReadMapper;
import com.sockbrand.modules.platform.service.QuotaService;
import com.sockbrand.modules.system.entity.*;
import com.sockbrand.modules.system.mapper.*;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SystemAdminService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysMenuMapper menuMapper;
    private final SysParamMapper paramMapper;
    private final SysLanguageMapper languageMapper;
    private final SysEntryMapper entryMapper;
    private final SysAuditLogMapper auditLogMapper;
    private final PlatformAnnouncementMapper announcementMapper;
    private final PlatformAnnouncementReadMapper announcementReadMapper;
    private final QuotaService quotaService;
    private final ParamService paramService;
    private final BCryptPasswordEncoder encoder;
    private final ObjectMapper objectMapper;

    // ------------------------- 用户与角色 -------------------------
    public PageResult<Map<String, Object>> userPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<SysUser> w = new LambdaQueryWrapper<>();
        if (str(p.get("keyword")) != null) {
            w.and(q -> q.like(SysUser::getUsername, p.get("keyword")).or().like(SysUser::getNickname, p.get("keyword")));
        }
        if (str(p.get("status")) != null) {
            w.eq(SysUser::getStatus, p.get("status"));
        }
        w.orderByAsc(SysUser::getId);
        Page<SysUser> page = userMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> list = page.getRecords().stream().map(this::userRow).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    private Map<String, Object> userRow(SysUser u) {
        Map<String, Object> m = toMap(u);
        m.remove("password");
        m.put("phone", MaskUtil.phone(u.getPhone()));
        List<SysUserRole> urs = userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, u.getId()));
        if (!urs.isEmpty()) {
            List<Long> ids = urs.stream().map(SysUserRole::getRoleId).toList();
            List<SysRole> roles = roleMapper.selectBatchIds(ids);
            m.put("roles", roles.stream().map(SysRole::getRoleCode).toList());
            m.put("roleNames", roles.stream().map(SysRole::getRoleName).toList());
        } else {
            m.put("roles", List.of());
            m.put("roleNames", List.of());
        }
        return m;
    }

    @Transactional
    public Map<String, Object> saveUser(Map<String, Object> req) {
        Long id = req.get("id") == null ? null : num(req.get("id"), 0);
        SysUser user;
        boolean create = id == null;
        if (create) {
            quotaService.assertSeatQuota();
            user = new SysUser();
            user.setUsername(str(req.get("username")));
            String pwd = str(req.get("password"));
            user.setPassword(encoder.encode(pwd == null || pwd.isBlank() ? "123456" : pwd));
            user.setUserType("TENANT");
            user.setStatus("active");
        } else {
            user = userMapper.selectById(id);
            if (user == null) {
                throw new BizException(ErrorCode.NOT_FOUND, "用户不存在");
            }
        }
        if (req.get("nickname") != null) {
            user.setNickname(str(req.get("nickname")));
        }
        if (req.get("phone") != null) {
            user.setPhone(str(req.get("phone")));
        }
        if (req.get("email") != null) {
            user.setEmail(str(req.get("email")));
        }
        if (req.get("warehouseId") != null) {
            user.setWarehouseId(num(req.get("warehouseId"), 0));
        }
        if (req.get("relationId") != null) {
            user.setRelationId(num(req.get("relationId"), 0));
        }
        if (create) {
            userMapper.insert(user);
        } else {
            userMapper.updateById(user);
        }
        if (req.get("roleCodes") instanceof List<?> codes) {
            List<SysRole> roles = roleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                    .in(SysRole::getRoleCode, codes.stream().map(String::valueOf).toList()));
            userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, user.getId()));
            for (SysRole role : roles) {
                SysUserRole ur = new SysUserRole();
                ur.setUserId(user.getId());
                ur.setRoleId(role.getId());
                userRoleMapper.insert(ur);
            }
        }
        return userRow(user);
    }

    public void resetPassword(Long id, String password) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        user.setPassword(encoder.encode(password == null || password.isBlank() ? "123456" : password));
        userMapper.updateById(user);
    }

    public void toggleUserStatus(Long id, String status) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        user.setStatus(status);
        userMapper.updateById(user);
    }

    public List<Map<String, Object>> roles() {
        List<SysRole> roles = roleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId));
        return roles.stream().map(r -> {
            Map<String, Object> m = toMap(r);
            m.put("userCount", userRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>()
                    .eq(SysUserRole::getRoleId, r.getId())));
            return m;
        }).toList();
    }

    public SysRole saveRole(Map<String, Object> req) {
        Long id = req.get("id") == null ? null : num(req.get("id"), 0);
        SysRole role = id == null ? new SysRole() : roleMapper.selectById(id);
        if (role == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        role.setRoleCode(str(req.get("roleCode")));
        role.setRoleName(str(req.get("roleName")));
        role.setDescription(str(req.get("description")));
        role.setDataScope(str(req.get("dataScope")) == null ? "ALL" : str(req.get("dataScope")));
        role.setStatus("active");
        if (role.getId() == null) {
            roleMapper.insert(role);
        } else {
            roleMapper.updateById(role);
        }
        return role;
    }

    public void deleteRole(Long id) {
        long used = userRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getRoleId, id));
        if (used > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "该角色仍被 " + used + " 个用户使用");
        }
        roleMapper.deleteById(id);
    }

    // ------------------------- 菜单可视化 -------------------------
    public List<Map<String, Object>> menuTree(String endType) {
        List<SysMenu> menus = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getEndType, endType == null ? "PC_ADMIN" : endType)
                .orderByAsc(SysMenu::getSort).orderByAsc(SysMenu::getId));
        Map<Long, Map<String, Object>> nodes = new LinkedHashMap<>();
        for (SysMenu m : menus) {
            Map<String, Object> n = toMap(m);
            n.put("children", new ArrayList<Map<String, Object>>());
            nodes.put(m.getId(), n);
        }
        List<Map<String, Object>> roots = new ArrayList<>();
        for (SysMenu m : menus) {
            Map<String, Object> n = nodes.get(m.getId());
            if (m.getParentId() == null || m.getParentId() == 0 || !nodes.containsKey(m.getParentId())) {
                roots.add(n);
            } else {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> children = (List<Map<String, Object>>) nodes.get(m.getParentId()).get("children");
                children.add(n);
            }
        }
        return roots;
    }

    public SysMenu saveMenu(Map<String, Object> req) {
        Long id = req.get("id") == null ? null : num(req.get("id"), 0);
        SysMenu menu = id == null ? new SysMenu() : menuMapper.selectById(id);
        if (menu == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        menu.setEndType(str(req.get("endType")) == null ? "PC_ADMIN" : str(req.get("endType")));
        menu.setParentId(req.get("parentId") == null ? 0L : num(req.get("parentId"), 0));
        menu.setMenuName(str(req.get("menuName")));
        menu.setMenuNameEn(str(req.get("menuNameEn")));
        menu.setPath(str(req.get("path")));
        menu.setIcon(str(req.get("icon")));
        menu.setSort((int) num(req.get("sort"), 0));
        menu.setVisible(req.get("visible") == null ? 1 : (int) num(req.get("visible"), 1));
        menu.setMenuType(str(req.get("menuType")) == null ? "MENU" : str(req.get("menuType")));
        menu.setPermCode(str(req.get("permCode")));
        if (menu.getId() == null) {
            menuMapper.insert(menu);
        } else {
            menuMapper.updateById(menu);
        }
        return menu;
    }

    public void deleteMenu(Long id) {
        menuMapper.delete(new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, id));
        menuMapper.deleteById(id);
    }

    /**
     * 整树保存：请求 {endType, items:[{menuName,menuNameEn,path,icon,sort,visible,menuType,children:[...]}]}
     * 旧节点逻辑删除后按层级重建，保存后前台刷新即生效。
     */
    @Transactional
    public void saveMenuTree(Map<String, Object> req) {
        String endType = str(req.get("endType"));
        if (endType == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "缺少端类型");
        }
        List<Map<String, Object>> items = castList(req.get("items"));
        menuMapper.delete(new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getEndType, endType));
        insertMenuNodes(endType, 0L, items);
    }

    private void insertMenuNodes(String endType, Long parentId, List<Map<String, Object>> items) {
        int sort = 0;
        for (Map<String, Object> item : items) {
            SysMenu menu = new SysMenu();
            menu.setEndType(endType);
            menu.setParentId(parentId);
            menu.setMenuName(str(item.get("menuName")));
            menu.setMenuNameEn(str(item.get("menuNameEn")));
            menu.setPath(str(item.get("path")));
            menu.setIcon(str(item.get("icon")));
            menu.setSort(item.get("sort") == null ? sort++ : (int) num(item.get("sort"), sort++));
            menu.setVisible(item.get("visible") == null ? 1 : (int) num(item.get("visible"), 1));
            menu.setMenuType(str(item.get("menuType")) == null ? "MENU" : str(item.get("menuType")));
            menu.setPermCode(str(item.get("permCode")));
            menuMapper.insert(menu);
            List<Map<String, Object>> children = castList(item.get("children"));
            if (!children.isEmpty()) {
                insertMenuNodes(endType, menu.getId(), children);
            }
        }
    }

    public List<String> endTypes() {
        return List.of("PC_ADMIN", "PORTAL", "MINI", "H5", "WECHAT");
    }

    // ------------------------- 参数 / 语言 / 入口 -------------------------
    public List<SysParam> params() {
        return paramMapper.selectList(new LambdaQueryWrapper<SysParam>()
                .orderByAsc(SysParam::getParamGroup).orderByAsc(SysParam::getParamKey));
    }

    @Transactional
    public void saveParams(Map<String, String> values) {
        if (values == null) {
            return;
        }
        for (Map.Entry<String, String> e : values.entrySet()) {
            SysParam param = paramMapper.selectOne(new LambdaQueryWrapper<SysParam>()
                    .eq(SysParam::getParamKey, e.getKey()).last("limit 1"));
            if (param == null) {
                param = new SysParam();
                param.setParamGroup("custom");
                param.setParamKey(e.getKey());
                param.setParamValue(e.getValue());
                param.setValueType("STRING");
                paramMapper.insert(param);
            } else {
                param.setParamValue(e.getValue());
                paramMapper.updateById(param);
            }
        }
        paramService.invalidate();
    }

    public List<SysLanguage> languages() {
        return languageMapper.selectList(new LambdaQueryWrapper<SysLanguage>().orderByAsc(SysLanguage::getSort));
    }

    public SysLanguage saveLanguage(Map<String, Object> req) {
        Long id = req.get("id") == null ? null : num(req.get("id"), 0);
        SysLanguage lang = id == null ? new SysLanguage() : languageMapper.selectById(id);
        if (lang == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        lang.setLangCode(str(req.get("langCode")));
        lang.setLangName(str(req.get("langName")));
        lang.setEnabled(req.get("enabled") == null ? 1 : (int) num(req.get("enabled"), 1));
        lang.setIsDefault(req.get("isDefault") == null ? 0 : (int) num(req.get("isDefault"), 0));
        lang.setSort((int) num(req.get("sort"), 0));
        if (lang.getId() == null) {
            languageMapper.insert(lang);
        } else {
            languageMapper.updateById(lang);
        }
        if (lang.getIsDefault() != null && lang.getIsDefault() == 1) {
            for (SysLanguage other : languageMapper.selectList(null)) {
                if (!other.getId().equals(lang.getId()) && other.getIsDefault() == 1) {
                    other.setIsDefault(0);
                    languageMapper.updateById(other);
                }
            }
        }
        return lang;
    }

    public void deleteLanguage(Long id) {
        languageMapper.deleteById(id);
    }

    public List<SysEntry> entries() {
        return entryMapper.selectList(new LambdaQueryWrapper<SysEntry>().orderByAsc(SysEntry::getEntryType));
    }

    public SysEntry saveEntry(Map<String, Object> req) {
        Long id = req.get("id") == null ? null : num(req.get("id"), 0);
        SysEntry entry = id == null ? new SysEntry() : entryMapper.selectById(id);
        if (entry == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        entry.setEntryType(str(req.get("entryType")));
        entry.setName(str(req.get("name")));
        entry.setUrl(str(req.get("url")));
        entry.setQrUrl(str(req.get("qrUrl")));
        entry.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (req.get("expireAt") != null) {
            entry.setExpireAt(LocalDateTime.parse(String.valueOf(req.get("expireAt")).replace(" ", "T")));
        }
        if (entry.getId() == null) {
            entryMapper.insert(entry);
        } else {
            entryMapper.updateById(entry);
        }
        return entry;
    }

    public void deleteEntry(Long id) {
        entryMapper.deleteById(id);
    }

    // ------------------------- 审计 / 公告 -------------------------
    public PageResult<SysAuditLog> auditPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<SysAuditLog> w = new LambdaQueryWrapper<>();
        if (str(p.get("username")) != null) {
            w.like(SysAuditLog::getUsername, p.get("username"));
        }
        if (str(p.get("module")) != null) {
            w.eq(SysAuditLog::getModule, p.get("module"));
        }
        if (str(p.get("start")) != null) {
            w.ge(SysAuditLog::getCreatedAt, LocalDate.parse(str(p.get("start"))).atStartOfDay());
        }
        if (str(p.get("end")) != null) {
            w.le(SysAuditLog::getCreatedAt, LocalDate.parse(str(p.get("end"))).atTime(23, 59, 59));
        }
        w.orderByDesc(SysAuditLog::getId);
        Page<SysAuditLog> page = auditLogMapper.selectPage(new Page<>(pageNo, size), w);
        return PageResult.of(page.getRecords(), page.getTotal(), pageNo, size);
    }

    public byte[] exportAudit(Map<String, Object> p) {
        List<SysAuditLog> logs = auditLogMapper.selectList(new LambdaQueryWrapper<SysAuditLog>()
                .orderByDesc(SysAuditLog::getId).last("limit 5000"));
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("审计日志");
            String[] headers = {"时间", "操作人", "模块", "动作", "目标", "结果", "IP"};
            Row head = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                head.createCell(i).setCellValue(headers[i]);
            }
            int r = 1;
            for (SysAuditLog log : logs) {
                Row row = sheet.createRow(r++);
                row.createCell(0).setCellValue(log.getCreatedAt() == null ? "" : log.getCreatedAt().toString());
                row.createCell(1).setCellValue(log.getUsername());
                row.createCell(2).setCellValue(log.getModule());
                row.createCell(3).setCellValue(log.getAction());
                row.createCell(4).setCellValue(log.getTarget());
                row.createCell(5).setCellValue(log.getResult());
                row.createCell(6).setCellValue(log.getIp());
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "导出失败");
        }
    }

    public List<Map<String, Object>> tenantAnnouncements() {
        Long tenantId = TenantContext.getTenantId();
        List<PlatformAnnouncement> list = announcementMapper.selectList(new LambdaQueryWrapper<PlatformAnnouncement>()
                .eq(PlatformAnnouncement::getStatus, "PUBLISHED")
                .orderByDesc(PlatformAnnouncement::getPublishAt).last("limit 20"));
        List<Map<String, Object>> result = new ArrayList<>();
        for (PlatformAnnouncement a : list) {
            boolean target = "ALL".equals(a.getTargetType())
                    || ("TENANT".equals(a.getTargetType()) && a.getTargetIds() != null
                    && Arrays.asList(a.getTargetIds().split(",")).contains(String.valueOf(tenantId)));
            if (!target) {
                continue;
            }
            Map<String, Object> m = toMap(a);
            long read = announcementReadMapper.selectCount(new LambdaQueryWrapper<PlatformAnnouncementRead>()
                    .eq(PlatformAnnouncementRead::getAnnouncementId, a.getId())
                    .eq(PlatformAnnouncementRead::getTenantId, tenantId));
            m.put("read", read > 0);
            result.add(m);
        }
        return result;
    }

    public void readAnnouncement(Long id) {
        Long tenantId = TenantContext.getTenantId();
        long exists = announcementReadMapper.selectCount(new LambdaQueryWrapper<PlatformAnnouncementRead>()
                .eq(PlatformAnnouncementRead::getAnnouncementId, id)
                .eq(PlatformAnnouncementRead::getTenantId, tenantId));
        if (exists > 0) {
            return;
        }
        PlatformAnnouncementRead read = new PlatformAnnouncementRead();
        read.setAnnouncementId(id);
        read.setTenantId(tenantId);
        read.setReadAt(LocalDateTime.now());
        announcementReadMapper.insert(read);
        PlatformAnnouncement a = announcementMapper.selectById(id);
        if (a != null) {
            a.setReadCount((a.getReadCount() == null ? 0 : a.getReadCount()) + 1);
            announcementMapper.updateById(a);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> castList(Object v) {
        if (v instanceof List<?> list) {
            return list.stream().filter(Map.class::isInstance).map(o -> (Map<String, Object>) o)
                    .collect(Collectors.toList());
        }
        return new ArrayList<>();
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
