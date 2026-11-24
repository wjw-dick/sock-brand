package com.sockbrand.modules.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.cache.CacheService;
import com.sockbrand.common.context.LoginUser;
import com.sockbrand.common.context.TenantContext;
import com.sockbrand.common.context.UserContext;
import com.sockbrand.common.security.JwtUtil;
import com.sockbrand.modules.auth.dto.LoginRequest;
import com.sockbrand.modules.auth.dto.LoginResponse;
import com.sockbrand.modules.auth.dto.MemberLoginRequest;
import com.sockbrand.modules.member.entity.MemMember;
import com.sockbrand.modules.member.mapper.MemMemberMapper;
import com.sockbrand.modules.platform.entity.PlatformTenant;
import com.sockbrand.modules.platform.entity.PlatformUser;
import com.sockbrand.modules.platform.mapper.PlatformTenantMapper;
import com.sockbrand.modules.platform.mapper.PlatformUserMapper;
import com.sockbrand.modules.system.entity.SysMenu;
import com.sockbrand.modules.system.entity.SysRole;
import com.sockbrand.modules.system.entity.SysUser;
import com.sockbrand.modules.system.entity.SysUserRole;
import com.sockbrand.modules.system.mapper.SysMenuMapper;
import com.sockbrand.modules.system.mapper.SysRoleMapper;
import com.sockbrand.modules.system.mapper.SysUserMapper;
import com.sockbrand.modules.system.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final PlatformTenantMapper tenantMapper;
    private final PlatformUserMapper platformUserMapper;
    private final SysUserMapper sysUserMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final MemMemberMapper memberMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final CacheService cacheService;

    private static final Map<String, Set<String>> ROLE_ROOT_MENUS = Map.of(
            "OPS", Set.of("工作台", "商品中心", "交易中心", "会员营销", "内容运营", "公众号", "报表中心"),
            "PRODUCT", Set.of("工作台", "商品中心", "库存中心", "报表中心"),
            "WAREHOUSE", Set.of("工作台", "交易中心", "库存中心", "报表中心"),
            "FINANCE", Set.of("工作台", "交易中心", "渠道与供应", "报表中心"),
            "SERVICE", Set.of("工作台", "交易中心", "会员营销", "报表中心"),
            "DIST_MGR", Set.of("工作台", "商品中心", "渠道与供应", "会员营销", "报表中心"),
            "CHANNEL", Set.of("工作台", "商品中心", "渠道与供应", "报表中心"),
            "SUPPLIER", Set.of("工作台", "渠道与供应", "报表中心"),
            "PICKER", Set.of("工作台", "交易中心"),
            "PACKER", Set.of("工作台", "交易中心")
    );

    public LoginResponse login(LoginRequest req) {
        String failKey = "login:fail:" + req.getUserType() + ":" + req.getAccount();
        long fails = parseLong(cacheService.get(failKey));
        if (fails >= 5) {
            throw new BizException(ErrorCode.LOGIN_LOCKED);
        }
        LoginResponse resp = "PLATFORM".equalsIgnoreCase(req.getUserType())
                ? platformLogin(req) : tenantLogin(req);
        cacheService.delete(failKey);
        return resp;
    }

    private LoginResponse platformLogin(LoginRequest req) {
        PlatformUser user = platformUserMapper.selectOne(new LambdaQueryWrapper<PlatformUser>()
                .eq(PlatformUser::getUsername, req.getAccount()).last("limit 1"));
        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            recordFail(req);
            throw new BizException(ErrorCode.AUTH_FAILED);
        }
        if (!"active".equals(user.getStatus())) {
            throw new BizException(ErrorCode.FORBIDDEN, "平台账号已停用");
        }
        LoginUser lu = new LoginUser();
        lu.setUserId(user.getId());
        lu.setUsername(user.getUsername());
        lu.setNickname(user.getNickname());
        lu.setUserType("PLATFORM");
        lu.setTenantId(0L);
        lu.setRoles(new HashSet<>(List.of(user.getRoleCode())));
        user.setLastLoginAt(LocalDateTime.now());
        platformUserMapper.updateById(user);

        LoginResponse resp = baseResponse(lu);
        resp.setToken(jwtUtil.createToken(lu));
        resp.setMenus(platformMenus(user.getRoleCode()));
        return resp;
    }

    private LoginResponse tenantLogin(LoginRequest req) {
        String code = req.getTenantCode() == null || req.getTenantCode().isBlank() ? "demo" : req.getTenantCode();
        PlatformTenant tenant = tenantMapper.selectOne(new LambdaQueryWrapper<PlatformTenant>()
                .eq(PlatformTenant::getTenantCode, code).last("limit 1"));
        if (tenant == null) {
            throw new BizException(ErrorCode.PLATFORM_TENANT_NOT_FOUND);
        }
        if ("suspended".equals(tenant.getStatus()) || "expired".equals(tenant.getStatus())) {
            throw new BizException(ErrorCode.PLATFORM_TENANT_DISABLED, "租户已停用或到期");
        }
        TenantContext.set(tenant.getId(), tenant.getTenantCode());
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, req.getAccount()).last("limit 1"));
        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            recordFail(req);
            throw new BizException(ErrorCode.AUTH_FAILED);
        }
        if (!"active".equals(user.getStatus())) {
            throw new BizException(ErrorCode.FORBIDDEN, "账号已停用");
        }
        Set<String> roles = loadRoles(user.getId());
        LoginUser lu = new LoginUser();
        lu.setUserId(user.getId());
        lu.setUsername(user.getUsername());
        lu.setNickname(user.getNickname());
        lu.setUserType("TENANT");
        lu.setTenantId(tenant.getId());
        lu.setRoles(roles);
        user.setLastLoginAt(LocalDateTime.now());
        sysUserMapper.updateById(user);

        LoginResponse resp = baseResponse(lu);
        resp.setTenantCode(tenant.getTenantCode());
        resp.setTenantName(tenant.getTenantName());
        resp.setToken(jwtUtil.createToken(lu));
        resp.setMenus(tenantMenus(roles));
        return resp;
    }

    public LoginResponse memberLogin(MemberLoginRequest req) {
        String code = req.getTenantCode() == null || req.getTenantCode().isBlank() ? "demo" : req.getTenantCode();
        PlatformTenant tenant = tenantMapper.selectOne(new LambdaQueryWrapper<PlatformTenant>()
                .eq(PlatformTenant::getTenantCode, code).last("limit 1"));
        if (tenant == null) {
            throw new BizException(ErrorCode.PLATFORM_TENANT_NOT_FOUND);
        }
        if ("suspended".equals(tenant.getStatus()) || "expired".equals(tenant.getStatus())) {
            throw new BizException(ErrorCode.PLATFORM_TENANT_DISABLED);
        }
        TenantContext.set(tenant.getId(), tenant.getTenantCode());
        if (req.getCode() != null && !req.getCode().isBlank() && !"123456".equals(req.getCode())
                && !"demo".equals(req.getCode())) {
            throw new BizException(ErrorCode.AUTH_FAILED, "验证码错误（演示环境请输入 123456）");
        }
        MemMember member = null;
        if (req.getUnionId() != null && !req.getUnionId().isBlank()) {
            member = memberMapper.selectOne(new LambdaQueryWrapper<MemMember>()
                    .eq(MemMember::getUnionId, req.getUnionId()).last("limit 1"));
        }
        if (member == null && req.getPhone() != null && !req.getPhone().isBlank()) {
            String hash = sha256(req.getPhone());
            member = memberMapper.selectOne(new LambdaQueryWrapper<MemMember>()
                    .eq(MemMember::getPhoneHash, hash).last("limit 1"));
        }
        if (member == null) {
            member = new MemMember();
            member.setUnionId(req.getUnionId() == null || req.getUnionId().isBlank()
                    ? "mock-union-" + System.currentTimeMillis() : req.getUnionId());
            member.setOpenId(req.getOpenId());
            member.setPhone(req.getPhone());
            member.setPhoneHash(req.getPhone() == null ? null : sha256(req.getPhone()));
            member.setNickname(req.getNickname() == null ? "袜粉" + (System.currentTimeMillis() % 10000) : req.getNickname());
            member.setAvatar(req.getAvatar());
            member.setLevel("NORMAL");
            member.setPoints(0);
            member.setSource("MINI");
            member.setStatus("active");
            member.setLastLoginAt(LocalDateTime.now());
            memberMapper.insert(member);
        } else {
            member.setLastLoginAt(LocalDateTime.now());
            if (req.getNickname() != null) {
                member.setNickname(req.getNickname());
            }
            if (req.getAvatar() != null) {
                member.setAvatar(req.getAvatar());
            }
            memberMapper.updateById(member);
        }
        LoginUser lu = new LoginUser();
        lu.setUserId(member.getId());
        lu.setMemberId(member.getId());
        lu.setUsername(member.getNickname());
        lu.setNickname(member.getNickname());
        lu.setUserType("MEMBER");
        lu.setTenantId(tenant.getId());
        lu.setRoles(new HashSet<>(List.of("MEMBER")));
        LoginResponse resp = baseResponse(lu);
        resp.setTenantCode(tenant.getTenantCode());
        resp.setTenantName(tenant.getTenantName());
        resp.setToken(jwtUtil.createToken(lu));
        return resp;
    }

    public LoginResponse current() {
        LoginUser u = UserContext.get();
        if (u == null) {
            throw new BizException(ErrorCode.AUTH_REQUIRED);
        }
        LoginResponse resp = baseResponse(u);
        if ("TENANT".equals(u.getUserType())) {
            PlatformTenant tenant = tenantMapper.selectById(u.getTenantId());
            resp.setTenantCode(tenant == null ? null : tenant.getTenantCode());
            resp.setTenantName(tenant == null ? null : tenant.getTenantName());
            resp.setMenus(tenantMenus(u.getRoles()));
        } else if ("PLATFORM".equals(u.getUserType())) {
            resp.setMenus(platformMenus(u.getRoles().stream().findFirst().orElse("PLATFORM_OPS")));
        }
        resp.setToken(null);
        return resp;
    }

    private LoginResponse baseResponse(LoginUser u) {
        LoginResponse resp = new LoginResponse();
        resp.setUserId(u.getUserId());
        resp.setMemberId(u.getMemberId());
        resp.setUsername(u.getUsername());
        resp.setNickname(u.getNickname());
        resp.setUserType(u.getUserType());
        resp.setTenantId(u.getTenantId());
        resp.setRoles(u.getRoles());
        return resp;
    }

    private Set<String> loadRoles(Long userId) {
        List<SysUserRole> urs = userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, userId));
        if (urs.isEmpty()) {
            return new HashSet<>();
        }
        List<Long> roleIds = urs.stream().map(SysUserRole::getRoleId).toList();
        return roleMapper.selectBatchIds(roleIds).stream().map(SysRole::getRoleCode).collect(Collectors.toSet());
    }

    private List<Map<String, Object>> tenantMenus(Set<String> roles) {
        List<SysMenu> menus = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getEndType, "PC_ADMIN")
                .eq(SysMenu::getVisible, 1)
                .orderByAsc(SysMenu::getSort));
        Set<String> allowedRoots = allowedRootMenus(roles);
        if (allowedRoots != null) {
            Set<Long> allowedIds = menus.stream()
                    .filter(m -> allowedRoots.contains(m.getMenuName()))
                    .map(SysMenu::getId)
                    .collect(Collectors.toSet());
            menus = menus.stream()
                    .filter(m -> allowedIds.contains(m.getId())
                            || (m.getParentId() != null && allowedIds.contains(m.getParentId())))
                    .toList();
        }
        return toTree(menus);
    }

    private Set<String> allowedRootMenus(Set<String> roles) {
        if (roles != null && roles.contains("TENANT_ADMIN")) {
            return null;
        }
        Set<String> allowed = new HashSet<>();
        if (roles != null) {
            for (String role : roles) {
                Set<String> roots = ROLE_ROOT_MENUS.get(role);
                if (roots != null) {
                    allowed.addAll(roots);
                }
            }
        }
        if (allowed.isEmpty()) {
            allowed.add("工作台");
        }
        return allowed;
    }

    private List<Map<String, Object>> toTree(List<SysMenu> menus) {
        Map<Long, Map<String, Object>> nodes = new LinkedHashMap<>();
        for (SysMenu m : menus) {
            Map<String, Object> n = new HashMap<>();
            n.put("id", m.getId());
            n.put("name", m.getMenuName());
            n.put("nameEn", m.getMenuNameEn());
            n.put("path", m.getPath());
            n.put("icon", m.getIcon());
            n.put("sort", m.getSort());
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

    private List<Map<String, Object>> platformMenus(String roleCode) {
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(menu("/platform/dashboard", "平台看板", "DataBoard"));
        list.add(menu("/platform/tenant", "租户管理", "OfficeBuilding"));
        list.add(menu("/platform/plan", "套餐与配额", "Box"));
        list.add(menu("/platform/bill", "账单与计费", "Wallet"));
        list.add(menu("/platform/announcement", "平台公告", "Bell"));
        list.add(menu("/platform/audit", "平台审计", "Document"));
        if (!"PLATFORM_FINANCE".equals(roleCode)) {
            list.add(menu("/platform/user", "平台账号", "User"));
        }
        return list;
    }

    private Map<String, Object> menu(String path, String name, String icon) {
        Map<String, Object> m = new HashMap<>();
        m.put("path", path);
        m.put("name", name);
        m.put("icon", icon);
        return m;
    }

    private void recordFail(LoginRequest req) {
        String key = "login:fail:" + req.getUserType() + ":" + req.getAccount();
        cacheService.increment(key, 600);
    }

    private long parseLong(String v) {
        try {
            return v == null ? 0 : Long.parseLong(v);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(value.hashCode());
        }
    }
}
