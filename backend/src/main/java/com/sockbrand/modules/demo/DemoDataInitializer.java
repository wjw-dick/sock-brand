package com.sockbrand.modules.demo;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sockbrand.common.context.LoginUser;
import com.sockbrand.common.context.TenantContext;
import com.sockbrand.common.context.UserContext;
import com.sockbrand.common.util.TenantScope;
import com.sockbrand.modules.cms.entity.CmsAsset;
import com.sockbrand.modules.cms.entity.CmsBanner;
import com.sockbrand.modules.cms.mapper.CmsAssetMapper;
import com.sockbrand.modules.cms.mapper.CmsBannerMapper;
import com.sockbrand.modules.cms.service.CmsService;
import com.sockbrand.modules.distribution.entity.DistLevel;
import com.sockbrand.modules.distribution.mapper.DistLevelMapper;
import com.sockbrand.modules.distribution.service.DistributionService;
import com.sockbrand.modules.fulfill.service.FulfillService;
import com.sockbrand.modules.inventory.entity.InvWarehouse;
import com.sockbrand.modules.inventory.mapper.InvWarehouseMapper;
import com.sockbrand.modules.inventory.service.InventoryService;
import com.sockbrand.modules.member.entity.MemMember;
import com.sockbrand.modules.member.entity.MemReview;
import com.sockbrand.modules.member.mapper.MemMemberMapper;
import com.sockbrand.modules.member.mapper.MemReviewMapper;
import com.sockbrand.modules.member.service.MemberService;
import com.sockbrand.modules.mp.entity.MpMaterial;
import com.sockbrand.modules.mp.entity.MpTemplate;
import com.sockbrand.modules.mp.mapper.MpFanMapper;
import com.sockbrand.modules.mp.mapper.MpMaterialMapper;
import com.sockbrand.modules.mp.mapper.MpTemplateMapper;
import com.sockbrand.modules.mp.service.MpService;
import com.sockbrand.modules.order.service.OrderService;
import com.sockbrand.modules.platform.entity.PlatformBill;
import com.sockbrand.modules.platform.entity.PlatformPlan;
import com.sockbrand.modules.platform.entity.PlatformTenant;
import com.sockbrand.modules.platform.mapper.PlatformBillMapper;
import com.sockbrand.modules.platform.mapper.PlatformPlanMapper;
import com.sockbrand.modules.platform.mapper.PlatformTenantMapper;
import com.sockbrand.modules.platform.service.PlatformAdminService;
import com.sockbrand.modules.platform.service.PlatformOpsService;
import com.sockbrand.modules.product.entity.PdCategory;
import com.sockbrand.modules.product.entity.PdColor;
import com.sockbrand.modules.product.entity.PdSize;
import com.sockbrand.modules.product.entity.PdSku;
import com.sockbrand.modules.product.entity.PdSpu;
import com.sockbrand.modules.product.mapper.PdCategoryMapper;
import com.sockbrand.modules.product.mapper.PdColorMapper;
import com.sockbrand.modules.product.mapper.PdSizeMapper;
import com.sockbrand.modules.product.mapper.PdSkuMapper;
import com.sockbrand.modules.product.mapper.PdSpuMapper;
import com.sockbrand.modules.product.service.ProductService;
import com.sockbrand.modules.supply.entity.SupPurchaseOrder;
import com.sockbrand.modules.supply.entity.SupSupplier;
import com.sockbrand.modules.supply.mapper.SupPurchaseOrderMapper;
import com.sockbrand.modules.supply.mapper.SupSupplierMapper;
import com.sockbrand.modules.supply.service.SupplyService;
import com.sockbrand.modules.system.entity.SysAuditLog;
import com.sockbrand.modules.system.entity.SysMsgTemplate;
import com.sockbrand.modules.system.entity.SysParam;
import com.sockbrand.modules.system.entity.SysRole;
import com.sockbrand.modules.system.entity.SysUser;
import com.sockbrand.modules.system.entity.SysUserRole;
import com.sockbrand.modules.system.mapper.SysAuditLogMapper;
import com.sockbrand.modules.system.mapper.SysMsgTemplateMapper;
import com.sockbrand.modules.system.mapper.SysParamMapper;
import com.sockbrand.modules.system.mapper.SysRoleMapper;
import com.sockbrand.modules.system.mapper.SysUserMapper;
import com.sockbrand.modules.system.mapper.SysUserRoleMapper;
import com.sockbrand.modules.system.service.SystemAdminService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Supplier;

@Slf4j
@Component
@Order(5)
@RequiredArgsConstructor
public class DemoDataInitializer implements ApplicationRunner {

    private final PlatformTenantMapper tenantMapper;
    private final PlatformPlanMapper planMapper;
    private final PlatformBillMapper billMapper;
    private final PlatformAdminService adminService;
    private final PlatformOpsService opsService;
    private final ProductService productService;
    private final PdSpuMapper spuMapper;
    private final PdSkuMapper skuMapper;
    private final PdColorMapper colorMapper;
    private final PdSizeMapper sizeMapper;
    private final PdCategoryMapper categoryMapper;
    private final InventoryService inventoryService;
    private final InvWarehouseMapper warehouseMapper;
    private final MemberService memberService;
    private final MemMemberMapper memberMapper;
    private final MemReviewMapper reviewMapper;
    private final DistributionService distributionService;
    private final DistLevelMapper levelMapper;
    private final SupplyService supplyService;
    private final SupSupplierMapper supplierMapper;
    private final SupPurchaseOrderMapper poMapper;
    private final CmsService cmsService;
    private final CmsAssetMapper assetMapper;
    private final CmsBannerMapper bannerMapper;
    private final MpService mpService;
    private final MpTemplateMapper mpTemplateMapper;
    private final MpMaterialMapper mpMaterialMapper;
    private final MpFanMapper mpFanMapper;
    private final OrderService orderService;
    private final FulfillService fulfillService;
    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysParamMapper paramMapper;
    private final SysAuditLogMapper auditLogMapper;
    private final SysMsgTemplateMapper msgTemplateMapper;
    private final SystemAdminService systemAdminService;
    private final BCryptPasswordEncoder encoder;

    @Override
    public void run(ApplicationArguments args) {
        try {
            PlatformTenant demo = tenantMapper.selectOne(new LambdaQueryWrapper<PlatformTenant>()
                    .eq(PlatformTenant::getTenantCode, "demo").last("limit 1"));
            if (demo == null) {
                PlatformPlan plan = planMapper.selectOne(new LambdaQueryWrapper<PlatformPlan>()
                        .eq(PlatformPlan::getPlanName, "专业版").last("limit 1"));
                Map<String, Object> req = new LinkedHashMap<>();
                req.put("tenantCode", "demo");
                req.put("tenantName", "孔雀鸟袜业");
                req.put("industry", "纺织服装/袜业");
                req.put("contactName", "周暖");
                req.put("contactPhone", "13800138000");
                req.put("planId", plan == null ? null : plan.getId());
                req.put("trialDays", 0);
                req.put("adminAccount", "admin");
                req.put("adminPassword", "admin123");
                adminService.openTenant(req);
                demo = tenantMapper.selectOne(new LambdaQueryWrapper<PlatformTenant>()
                        .eq(PlatformTenant::getTenantCode, "demo").last("limit 1"));
                log.info("已创建演示租户 demo / 孔雀鸟袜业");
            }
            PlatformTenant finalDemo = demo;
            TenantScope.run(demo.getId(), () -> {
                seed(finalDemo);
                return null;
            });
            try {
                opsService.generateBills(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM")));
                List<PlatformBill> bills = billMapper.selectList(new LambdaQueryWrapper<PlatformBill>()
                        .eq(PlatformBill::getTenantId, finalDemo.getId()).orderByAsc(PlatformBill::getId));
                if (!bills.isEmpty() && !"PAID".equals(bills.get(0).getStatus())) {
                    opsService.markPaid(bills.get(0).getId());
                }
            } catch (Exception e) {
                log.warn("演示账单生成失败: {}", e.getMessage());
            }
        } catch (Exception e) {
            log.error("演示数据初始化失败，可继续使用空库手工录入", e);
        }
    }

    private void seed(PlatformTenant tenant) {
        Long spuCount = spuMapper.selectCount(null);
        if (spuCount != null && spuCount > 0) {
            log.info("演示商品已存在，跳过业务数据初始化");
            return;
        }
        log.info("开始初始化演示业务数据...");
        seedStaff();
        Map<String, Long> colors = colorIds();
        Map<String, Long> sizes = sizeIds();
        Map<String, Long> categories = categoryIds();

        List<SeedProduct> products = new ArrayList<>();
        products.add(createProduct("云感精梳棉中筒袜", "Cloud Combed Cotton Crew Socks",
                categories.get("女袜"), "200", "无骨缝头 / 手工对目", "精梳棉 78% / 锦纶 18% / 氨纶 4%",
                "春秋", "日常通勤", "浙江诸暨", "FZ/T 73001-2016", "B", null,
                List.of("C01", "C02", "C03", "C04", "C05", "C06"), List.of("S", "M", "L", "XL"),
                new BigDecimal("39"), new BigDecimal("35"), new BigDecimal("25"), new BigDecimal("12"),
                List.of("精梳棉 78", "锦纶 18", "氨纶 4"),
                "premium combed cotton crew socks, ivory black oat and navy colors, neatly folded on warm linen, soft natural daylight, minimal product photography",
                colors, sizes));
        products.add(createProduct("暖冬美利奴羊毛长筒袜", "Merino Wool Knee-high Socks",
                categories.get("女袜"), "168", "毛圈加厚 / 无骨缝", "美利奴羊毛 60% / 精梳棉 25% / 锦纶 12% / 氨纶 3%",
                "秋冬", "保暖通勤", "浙江诸暨", "FZ/T 73001-2016", "B", null,
                List.of("C01", "C03", "C06", "C02"), List.of("S", "M", "L", "XL"),
                new BigDecimal("89"), new BigDecimal("79"), new BigDecimal("58"), new BigDecimal("32"),
                List.of("美利奴羊毛 60", "精梳棉 25", "锦纶 12", "氨纶 3"),
                "merino wool knee high socks in oatmeal caramel and ivory, cozy autumn flat lay on wooden table, warm natural light, product photography",
                colors, sizes));
        products.add(createProduct("轻运动毛巾底船袜", "Cushioned Athletic Ankle Socks",
                categories.get("运动袜"), "200", "毛圈加厚 / 点胶防滑", "精梳棉 70% / 涤纶 25% / 氨纶 5%",
                "四季", "跑步健身", "浙江诸暨", "FZ/T 73001-2016", "B", null,
                List.of("C02", "C04", "C05", "C01", "C03", "C06"), List.of("S", "M", "L", "XL"),
                new BigDecimal("49"), new BigDecimal("45"), new BigDecimal("32"), new BigDecimal("16"),
                List.of("精梳棉 70", "涤纶 25", "氨纶 5"),
                "athletic cushioned ankle socks navy grey and mist blue, dynamic studio lighting, clean sport product photography",
                colors, sizes));
        products.add(createProduct("婴童无骨缝精梳棉袜", "Baby Seamless Combed Cotton Socks",
                categories.get("儿童袜"), "168", "无骨缝头 / 手工对目", "精梳棉 95% / 氨纶 5%",
                "四季", "婴童日常", "浙江诸暨", "GB 31701-2015", "A", 24,
                List.of("C01", "C03", "C05", "C06"), List.of("B0-6", "B6-12", "B12-24"),
                new BigDecimal("29"), new BigDecimal("26"), new BigDecimal("18"), new BigDecimal("9"),
                List.of("精梳棉 95", "氨纶 5"),
                "baby cotton socks in soft pastel colors, gentle flat lay, natural light, cozy and clean, product photography",
                colors, sizes));

        seedInventory(products);
        List<MemMember> members = seedMembers();
        seedCoupons(members);
        seedActivities();
        seedReviews(products);
        Long distributorId = seedDistribution(products);
        seedSupply();
        seedCms();
        seedMp();
        seedMsgTemplates();
        seedEntries();
        seedOrders(members, products, distributorId);
        seedAudit();
        log.info("演示业务数据初始化完成：{} 个 SPU、{} 个 SKU、{} 位会员", products.size(),
                products.stream().mapToInt(p -> p.skuIds.size()).sum(), members.size());
    }

    // ------------------------- 人员 -------------------------
    private void seedStaff() {
        seedStaffUser("product", "商品专员", "PRODUCT");
        seedStaffUser("warehouse", "仓管员", "WAREHOUSE");
        seedStaffUser("finance", "财务", "FINANCE");
        seedStaffUser("service", "客服", "SERVICE");
        seedStaffUser("ops", "运营", "OPS");
    }

    private void seedStaffUser(String username, String nickname, String roleCode) {
        SysUser exists = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username).last("limit 1"));
        if (exists != null) {
            return;
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(encoder.encode("123456"));
        user.setNickname(nickname);
        user.setUserType("TENANT");
        user.setStatus("active");
        sysUserMapper.insert(user);
        SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, roleCode).last("limit 1"));
        if (role != null) {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(user.getId());
            ur.setRoleId(role.getId());
            sysUserRoleMapper.insert(ur);
        }
    }

    // ------------------------- 商品 -------------------------
    private SeedProduct createProduct(String name, String nameEn, Long categoryId, String needle, String craft,
                                      String material, String season, String scene, String origin,
                                      String execStandard, String safety, Integer babyMonths,
                                      List<String> colorCodes, List<String> sizeCodes,
                                      BigDecimal retail, BigDecimal member, BigDecimal agent, BigDecimal cost,
                                      List<String> fibers, String imagePrompt,
                                      Map<String, Long> colors, Map<String, Long> sizes) {
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("name", name);
        req.put("nameEn", nameEn);
        req.put("categoryId", categoryId);
        req.put("needleCount", needle);
        req.put("craft", craft);
        req.put("material", material);
        req.put("thickness", "常规");
        req.put("season", season);
        req.put("scene", scene);
        req.put("origin", origin);
        req.put("manufacturer", "孔雀鸟袜业有限公司");
        req.put("manufacturerAddr", "浙江省诸暨市大唐街道袜业产业园 8 号");
        req.put("brand", "孔雀鸟");
        req.put("spec", "S-XL / 多色可选");
        req.put("description", name + "，自有袜机车间生产，" + craft + "，" + material
                + "。所有批次按缸号管理，详情页已标注色差说明与实测尺码表。");
        req.put("descriptionEn", nameEn + ", knitted in our own workshop with " + craft + ".");
        req.put("safetyCategory", safety);
        req.put("execStandard", execStandard);
        req.put("qualityGrade", "一等品");
        req.put("careMethod", "30℃以下手洗，不可漂白，阴凉平铺晾干");
        req.put("hasCertReport", false);
        if (babyMonths != null) {
            req.put("babyMonths", babyMonths);
        }
        List<Map<String, Object>> fiberList = new ArrayList<>();
        for (String fiber : fibers) {
            String[] parts = fiber.split(" ");
            fiberList.add(Map.of("fiberName", parts[0], "percent", new BigDecimal(parts[1])));
        }
        req.put("fibers", fiberList);
        List<Map<String, Object>> imageList = new ArrayList<>();
        imageList.add(Map.of("imageType", "MAIN", "url", img(imagePrompt)));
        imageList.add(Map.of("imageType", "DETAIL", "url", img(imagePrompt + ", close up detail of cuff and heel")));
        imageList.add(Map.of("imageType", "SCENE", "url", img(imagePrompt + ", lifestyle scene, person wearing socks at home")));
        req.put("images", imageList);
        List<Map<String, Object>> tiers = new ArrayList<>();
        if (retail.compareTo(new BigDecimal("30")) > 0) {
            tiers.add(Map.of("minQty", 100, "maxQty", 499, "price", cost.add(new BigDecimal("6"))));
            tiers.add(Map.of("minQty", 500, "maxQty", 999, "price", cost.add(new BigDecimal("4"))));
            tiers.add(Map.of("minQty", 1000, "price", cost.add(new BigDecimal("3"))));
        }
        req.put("wholesalePrices", tiers);
        Map<String, Object> detail = productService.saveSpu(req);
        Long spuId = ((Number) detail.get("id")).longValue();
        List<Long> colorIds = colorCodes.stream().map(colors::get).filter(Objects::nonNull).toList();
        List<Long> sizeIds = sizeCodes.stream().map(sizes::get).filter(Objects::nonNull).toList();
        Map<String, Object> matrix = productService.generateMatrix(spuId, colorIds, sizeIds, retail, member, agent, cost);
        @SuppressWarnings("unchecked")
        Map<String, Object> matrixDetail = (Map<String, Object>) matrix.get("detail");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> skuViews = (List<Map<String, Object>>) matrixDetail.get("skus");
        List<Long> skuIds = skuViews.stream().map(s -> ((Number) s.get("id")).longValue()).toList();
        for (String colorCode : colorCodes) {
            Long colorId = colors.get(colorCode);
            if (colorId != null) {
                productService.bindColorImage(spuId, colorId,
                        img("sock color card, " + colorCode + " color, flat fabric swatch, clean studio, product photography"));
            }
        }
        productService.publish(spuId);
        SeedProduct sp = new SeedProduct();
        sp.spuId = spuId;
        sp.name = name;
        sp.skuIds = skuIds;
        sp.colors = colorCodes;
        sp.sizes = sizeCodes;
        return sp;
    }

    private void seedInventory(List<SeedProduct> products) {
        InvWarehouse finished = warehouseMapper.selectOne(new LambdaQueryWrapper<InvWarehouse>()
                .eq(InvWarehouse::getCode, "W001").last("limit 1"));
        InvWarehouse stall = warehouseMapper.selectOne(new LambdaQueryWrapper<InvWarehouse>()
                .eq(InvWarehouse::getCode, "W002").last("limit 1"));
        if (finished == null) {
            return;
        }
        for (SeedProduct product : products) {
            for (Long skuId : product.skuIds) {
                inventoryService.inbound(skuId, finished.getId(), "B202611A", 1200, "SEED", "PROD_IN", "期初入库");
                if (stall != null) {
                    inventoryService.inbound(skuId, stall.getId(), "B202611B", 400, "SEED", "PROD_IN", "档口期初");
                }
                inventoryService.saveChannelAlloc(skuId, List.of(
                        Map.of("channel", "RETAIL", "ratio", 60),
                        Map.of("channel", "WHOLESALE", "ratio", 25),
                        Map.of("channel", "AGENT", "ratio", 15)));
            }
        }
    }

    // ------------------------- 会员 / 营销 -------------------------
    private List<MemMember> seedMembers() {
        List<MemMember> members = new ArrayList<>();
        members.add(createMember("雀粉小织", "13800138000", 520, 23.0, 37, "mock-union-1001"));
        members.add(createMember("林小满", "13800138001", 120, 22.5, 36, "mock-union-1002"));
        members.add(createMember("陈默", "13800138002", 60, 25.5, 41, "mock-union-1003"));
        return members;
    }

    private MemMember createMember(String nickname, String phone, int points, double foot, int shoe, String unionId) {
        MemMember member = new MemMember();
        member.setUnionId(unionId);
        member.setOpenId("mock-openid-" + unionId);
        member.setPhone(phone);
        member.setPhoneHash(sha256(phone));
        member.setNickname(nickname);
        member.setAvatar(img("portrait of a friendly young chinese person, soft natural light, clean background, square crop"));
        member.setGender(nickname.contains("小织") || nickname.contains("小满") ? 2 : 1);
        member.setCity("杭州");
        member.setLevel("NORMAL");
        member.setPoints(points);
        member.setBirthday(LocalDate.of(1995, 6, 18));
        member.setFootLength(BigDecimal.valueOf(foot));
        member.setShoeSize(shoe);
        member.setSource("MINI");
        member.setStatus("active");
        member.setLastLoginAt(LocalDateTime.now());
        memberMapper.insert(member);
        return member;
    }

    private void seedCoupons(List<MemMember> members) {
        Map<String, Object> newcomer = new LinkedHashMap<>();
        newcomer.put("name", "新人 10 元券");
        newcomer.put("type", "NEWCOMER");
        newcomer.put("thresholdAmount", 59);
        newcomer.put("discountAmount", 10);
        newcomer.put("total", 1000);
        newcomer.put("startAt", LocalDateTime.now().minusDays(1).toString());
        newcomer.put("endAt", LocalDateTime.now().plusMonths(3).toString());
        Long t1 = memberService.saveCouponTemplate(newcomer).getId();

        Map<String, Object> discount = new LinkedHashMap<>();
        discount.put("name", "会员 9 折券");
        discount.put("type", "DISCOUNT");
        discount.put("thresholdAmount", 99);
        discount.put("discountRate", 0.9);
        discount.put("total", 500);
        discount.put("startAt", LocalDateTime.now().minusDays(1).toString());
        discount.put("endAt", LocalDateTime.now().plusMonths(2).toString());
        Long t2 = memberService.saveCouponTemplate(discount).getId();

        Map<String, Object> freight = new LinkedHashMap<>();
        freight.put("name", "全场包邮券");
        freight.put("type", "FREIGHT");
        freight.put("thresholdAmount", 0);
        freight.put("total", 500);
        freight.put("startAt", LocalDateTime.now().minusDays(1).toString());
        freight.put("endAt", LocalDateTime.now().plusMonths(1).toString());
        memberService.saveCouponTemplate(freight);

        List<Long> ids = members.stream().map(MemMember::getId).toList();
        memberService.issueCoupons(t1, ids);
        memberService.issueCoupons(t2, ids);
    }

    private void seedActivities() {
        Map<String, Object> a1 = new LinkedHashMap<>();
        a1.put("name", "双十一限时 9 折");
        a1.put("type", "DISCOUNT");
        a1.put("rules", "{\"discountRate\":0.9,\"scope\":\"ALL\"}");
        a1.put("startAt", LocalDateTime.now().minusDays(3).toString());
        a1.put("endAt", LocalDateTime.now().plusDays(30).toString());
        memberService.saveActivity(a1);

        Map<String, Object> a2 = new LinkedHashMap<>();
        a2.put("name", "第二件半价");
        a2.put("type", "SECOND_HALF");
        a2.put("rules", "{\"buy\":2,\"halfIndex\":2}");
        a2.put("startAt", LocalDateTime.now().minusDays(1).toString());
        a2.put("endAt", LocalDateTime.now().plusDays(20).toString());
        memberService.saveActivity(a2);

        Map<String, Object> a3 = new LinkedHashMap<>();
        a3.put("name", "满 199 赠袜袋");
        a3.put("type", "GIFT");
        a3.put("rules", "{\"threshold\":199,\"gift\":\"限定袜袋\"}");
        a3.put("startAt", LocalDateTime.now().minusDays(1).toString());
        a3.put("endAt", LocalDateTime.now().plusDays(15).toString());
        memberService.saveActivity(a3);
    }

    private void seedReviews(List<SeedProduct> products) {
        SeedProduct first = products.get(0);
        for (int i = 0; i < 2; i++) {
            MemReview review = new MemReview();
            review.setSpuId(first.spuId);
            review.setSkuId(first.skuIds.get(i));
            review.setRating(5 - i);
            review.setContent(i == 0 ? "棉感很软，袜口不勒脚，洗了两次没有变形。" : "尺码按脚长选很准，颜色和详情页一致。");
            review.setImages(img("socks flat lay customer photo, warm home lighting, casual phone photography"));
            review.setReply("感谢喜欢，色差已按缸号标注，欢迎复购。");
            review.setStatus("SHOW");
            reviewMapper.insert(review);
        }
    }

    // ------------------------- 分销 / 供应商 -------------------------
    private Long seedDistribution(List<SeedProduct> products) {
        DistLevel gold = new DistLevel();
        gold.setLevelName("金袜伙伴");
        gold.setDiscount(new BigDecimal("88"));
        gold.setCommissionRate(new BigDecimal("12"));
        gold.setStatus("active");
        levelMapper.insert(gold);
        DistLevel silver = new DistLevel();
        silver.setLevelName("银牌分销");
        silver.setDiscount(new BigDecimal("95"));
        silver.setCommissionRate(new BigDecimal("8"));
        silver.setStatus("active");
        levelMapper.insert(silver);

        Map<String, Object> d1 = new LinkedHashMap<>();
        d1.put("name", "杭州织袜优选");
        d1.put("levelId", gold.getId());
        d1.put("phone", "13900139000");
        d1.put("creditLimit", 50000);
        d1.put("settleType", "MONTH");
        d1.put("account", "channel");
        d1.put("password", "123456");
        Map<String, Object> distributor = distributionService.saveDistributor(d1);
        Long distributorId = ((Number) distributor.get("id")).longValue();

        Map<String, Object> d2 = new LinkedHashMap<>();
        d2.put("name", "袜铺小二");
        d2.put("levelId", silver.getId());
        d2.put("parentId", distributorId);
        d2.put("phone", "13900139001");
        d2.put("creditLimit", 10000);
        distributionService.saveDistributor(d2);

        Map<String, Object> rule = new LinkedHashMap<>();
        rule.put("scope", "STORE");
        rule.put("rate", 8);
        rule.put("fixedAmount", 0);
        distributionService.saveRule(rule);

        for (SeedProduct product : products) {
            Map<String, Object> material = new LinkedHashMap<>();
            material.put("spuId", product.spuId);
            material.put("materialType", "COPY");
            material.put("title", product.name + " - 推广文案包");
            material.put("content", "自有袜机工厂直发，" + product.name + "，支持一件代发与批量批发。");
            material.put("url", "/h5/product?spuId=" + product.spuId);
            distributionService.saveMaterial(material);
        }
        return distributorId;
    }

    private void seedSupply() {
        Map<String, Object> s1 = new LinkedHashMap<>();
        s1.put("name", "绍兴纺源纱线有限公司");
        s1.put("type", "YARN");
        s1.put("contact", "王工");
        s1.put("phone", "13700137000");
        s1.put("accountPeriod", 30);
        s1.put("licenseExpire", LocalDate.now().plusYears(2).toString());
        s1.put("reportExpire", LocalDate.now().plusYears(1).toString());
        s1.put("account", "supplier");
        s1.put("password", "123456");
        Map<String, Object> supplier = supplyService.saveSupplier(s1);
        Long supplierId = ((Number) supplier.get("id")).longValue();

        Map<String, Object> s2 = new LinkedHashMap<>();
        s2.put("name", "义乌恒织辅料厂");
        s2.put("type", "AUX");
        s2.put("contact", "李经理");
        s2.put("phone", "13700137001");
        s2.put("accountPeriod", 45);
        s2.put("licenseExpire", LocalDate.now().plusYears(3).toString());
        s2.put("reportExpire", LocalDate.now().plusYears(2).toString());
        supplyService.saveSupplier(s2);

        Map<String, Object> po = new LinkedHashMap<>();
        po.put("supplierId", supplierId);
        po.put("poType", "PURCHASE");
        po.put("deliveryDate", LocalDate.now().plusDays(10).toString());
        po.put("items", List.of(
                Map.of("itemName", "精梳棉纱 32S", "spec", "25kg/包", "qty", 40, "unitPrice", 680),
                Map.of("itemName", "氨纶包覆纱", "spec", "20D", "qty", 20, "unitPrice", 920)));
        Map<String, Object> created = supplyService.savePo(po);
        Long poId = ((Number) created.get("id")).longValue();
        supplyService.acceptPo(poId);
        supplyService.shipPo(poId);
        supplyService.receivePo(poId);

        Map<String, Object> rc = new LinkedHashMap<>();
        rc.put("supplierId", supplierId);
        rc.put("period", LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM")));
        rc.put("amount", 48000);
        var reconciliation = supplyService.createReconciliation(rc);
        supplyService.confirmReconciliation(reconciliation.getId());

        Map<String, Object> st = new LinkedHashMap<>();
        st.put("supplierId", supplierId);
        st.put("reconciliationId", reconciliation.getId());
        st.put("amount", 48000);
        var settlement = supplyService.createSettlement(st);
        supplyService.requestInvoice(settlement.getId());
        supplyService.issueInvoice(settlement.getId());
    }

    // ------------------------- CMS -------------------------
    private void seedCms() {
        Map<String, Object> factory = new LinkedHashMap<>();
        factory.put("name", "孔雀鸟袜业智造工厂");
        factory.put("areaSqm", 12000);
        factory.put("machineCount", 128);
        factory.put("needleTypes", "168 针 / 200 针 / 144 针，单双针可切换");
        factory.put("monthlyCapacity", "月产能 120 万双，旺季可扩至 160 万双");
        factory.put("finishing", "定型、染色、印花、点胶、无骨缝头、手工对目");
        factory.put("qcProcess", "原料检验 → 织造首件确认 → 半成品巡检 → 定型后全检 → 包装抽检 → 出货复核");
        factory.put("certifications", "ISO9001 质量管理体系（示例）；BSCI 验厂（示例）；纺织品检测报告按款维护");
        factory.put("cases", "为多个电商品牌提供船袜、运动袜与羊毛袜代工；支持小单快反与大批量交期锁定。");
        factory.put("videoUrl", img("factory workshop video cover, circular knitting machines, clean modern textile factory, wide shot"));
        factory.put("intro", "从纱线到成袜的一体化工厂，自有袜机车间与后整能力，支持品牌零售、批发一件代发与 OEM/ODM 贴牌定制。");
        factory.put("introEn", "An integrated sock factory from yarn to finished product. Supporting retail, wholesale dropship and OEM/ODM.");
        cmsService.saveFactory(factory);

        String[][] assets = {
                {"WORKSHOP", "袜机车间实拍", "modern circular sock knitting machines in a clean bright factory, wide angle"},
                {"EQUIPMENT", "200 针袜机特写", "close up of circular knitting machine needles and yarn, industrial detail"},
                {"QC", "质检环节", "quality inspection of knitted socks on a white table, gloved hands, factory"},
                {"SHOWROOM", "样品间", "sock sample showroom with colorful socks displayed on wooden shelves"},
                {"VIDEO", "车间视频封面", "factory video cover with knitting machines and warm lighting"}
        };
        int sort = 0;
        for (String[] a : assets) {
            CmsAsset asset = new CmsAsset();
            asset.setAssetType(a[0]);
            asset.setTitle(a[1]);
            asset.setUrl(img(a[2]));
            asset.setTarget("BOTH");
            asset.setSort(sort++);
            asset.setStatus("active");
            assetMapper.insert(asset);
        }

        CmsBanner b1 = new CmsBanner();
        b1.setName("首页主视觉 - 自有工厂");
        b1.setImageUrl(img("premium sock brand hero image, minimalist studio, folded cotton socks in neutral tones, soft shadows, wide banner"));
        b1.setLinkUrl("/factory");
        b1.setEndType("PORTAL");
        b1.setSort(1);
        b1.setStatus("active");
        bannerMapper.insert(b1);
        CmsBanner b2 = new CmsBanner();
        b2.setName("首页主视觉 - 秋冬羊毛");
        b2.setImageUrl(img("autumn merino wool socks hero banner, warm caramel and oatmeal tones, cozy styling, wide banner"));
        b2.setLinkUrl("/products");
        b2.setEndType("PORTAL");
        b2.setSort(2);
        b2.setStatus("active");
        bannerMapper.insert(b2);

        String[][] articles = {
                {"STORY", "从一台袜机到一座工厂：孔雀鸟的十年", "From One Machine to a Factory: Ten Years of Peacock", "十年自有工厂的坚持：纱线检测、缸号管理、柔性供应。",
                        "<p>2014 年，我们在诸暨大唐租下第一间厂房，从 8 台袜机开始。十年间，车间扩展到 128 台袜机，但我们仍然坚持一件事：每一批纱线进厂先做检测，每一缸染色先做色卡对比。</p><p>自有工厂意味着交期可控、品质可追溯，也意味着我们能为每一个品牌客户提供真正的柔性供应。</p>"},
                {"CRAFT", "168 针与 200 针，差别到底在哪里", "168 vs 200 Needles: What Really Changes", "针数决定袜面细腻度与密度，需与纱线支数和后整工艺匹配。",
                        "<p>针数决定袜面的细腻程度与密度。168 针适合日常厚度的中筒袜，200 针更细密，适合商务与轻薄款。针数不是越高越好，还要匹配纱线支数与后整工艺。</p><p>我们会在商品详情标注实际针数、工艺与纤维含量，帮助消费者按场景选择。</p>"},
                {"SIZE_GUIDE", "袜子尺码怎么选：量脚长比看鞋码更准", "How to Choose Sock Size: Measure Your Foot", "量脚长、看实测袜口围与袜筒高，婴童按年龄与脚长双维度推荐。",
                        "<p>赤脚站立，测量脚跟到最长脚趾的距离。脚长介于两码之间时，日常穿着建议选大一码。婴童袜按年龄与脚长双维度推荐，36 个月及以下执行 GB 31701 A 类。</p><p>详情页提供实测袜口围、袜筒高与适穿鞋码，减小尺码不合导致的退换。</p>"}
        };
        for (String[] a : articles) {
            Map<String, Object> req = new LinkedHashMap<>();
            req.put("articleType", a[0]);
            req.put("title", a[1]);
            req.put("titleEn", a[2]);
            req.put("summary", a[3]);
            req.put("content", a[4]);
            req.put("cover", img("editorial photo for sock brand article, " + a[1] + ", natural light, minimal"));
            req.put("author", "孔雀鸟编辑部");
            req.put("status", "PUBLISHED");
            cmsService.saveArticle(req);
        }

        Map<String, Object> inquiry = new LinkedHashMap<>();
        inquiry.put("type", "OEM");
        inquiry.put("contactName", "赵先生");
        inquiry.put("phone", "13600136000");
        inquiry.put("company", "上海某生活方式品牌");
        inquiry.put("email", "oem@example.com");
        inquiry.put("requirement", "200 针精梳棉中筒袜，6 色，定制罗纹袜口与环保包装，首单 3000 双，交期 35 天。");
        var created = cmsService.submitInquiry(inquiry);
        Map<String, Object> quote = new LinkedHashMap<>();
        quote.put("amount", 78000);
        quote.put("detail", "含打样费 2000 元（大货返还），FOB 上海，35 天交期。");
        cmsService.createQuote(created.getId(), quote);
        Map<String, Object> sample = new LinkedHashMap<>();
        sample.put("status", "SENT");
        sample.put("feedback", "已寄出 3 色样袜，等待客户确认手感与色卡。");
        cmsService.createSample(created.getId(), sample);
    }

    // ------------------------- 公众号 -------------------------
    private void seedMp() {
        Map<String, Object> mp = new LinkedHashMap<>();
        mp.put("appId", "wx-demo-mp-2026");
        mp.put("name", "孔雀鸟袜业服务号");
        mp.put("accountType", "MP");
        mp.put("appSecret", "demo-app-secret");
        mp.put("token", "demo-token");
        mp.put("aesKey", "demo-aes-key-1234567890abcdef12345678");
        mp.put("webAuthDomain", "demo.sockbrand.com");
        mp.put("jsDomain", "demo.sockbrand.com");
        mpService.saveAccount(mp);

        String[][] minis = {
                {"wx-demo-user-2026", "小程序·用户端"},
                {"wx-demo-warehouse-2026", "小程序·仓库发货端"},
                {"wx-demo-channel-2026", "小程序·渠道商端"},
                {"wx-demo-supplier-2026", "小程序·供应商端"}
        };
        for (String[] mini : minis) {
            Map<String, Object> req = new LinkedHashMap<>();
            req.put("appId", mini[0]);
            req.put("name", mini[1]);
            req.put("accountType", "MINI");
            req.put("requestDomain", "https://api.demo.sockbrand.com");
            req.put("uploadDomain", "https://api.demo.sockbrand.com");
            req.put("downloadDomain", "https://api.demo.sockbrand.com");
            mpService.saveAccount(req);
        }
        mpService.syncFans("wx-demo-mp-2026");
        Long tag1 = mpService.saveTag(Map.of("appId", "wx-demo-mp-2026", "name", "高复购")) .getId();
        Long tag2 = mpService.saveTag(Map.of("appId", "wx-demo-mp-2026", "name", "羊毛袜偏好")).getId();
        mpService.saveTag(Map.of("appId", "wx-demo-mp-2026", "name", "批发意向"));
        List<Long> fanIds = mpFanMapper.selectList(new LambdaQueryWrapper<com.sockbrand.modules.mp.entity.MpFan>()
                .eq(com.sockbrand.modules.mp.entity.MpFan::getAppId, "wx-demo-mp-2026"))
                .stream().map(f -> f.getId()).limit(3).toList();
        if (!fanIds.isEmpty()) {
            mpService.tagFan(fanIds.get(0), tag1);
            if (fanIds.size() > 1) {
                mpService.tagFan(fanIds.get(1), tag2);
            }
        }
        MpTemplate template = new MpTemplate();
        template.setAppId("wx-demo-mp-2026");
        template.setTemplateId("tpl-order-shipped-001");
        template.setTitle("订单发货通知");
        template.setContent("订单号 {{character_string1}} 已发货，快递 {{character_string2}}。");
        template.setExample("订单号 R202611210001 已发货，快递 SF1234567890。");
        template.setIndustry("电商/零售");
        mpTemplateMapper.insert(template);
        MpTemplate template2 = new MpTemplate();
        template2.setAppId("wx-demo-mp-2026");
        template2.setTemplateId("tpl-coupon-expire-002");
        template2.setTitle("优惠券到期提醒");
        template2.setContent("您的 {{thing1}} 将于 {{time2}} 到期。");
        template2.setIndustry("电商/零售");
        mpTemplateMapper.insert(template2);

        mpService.saveAutoReply(Map.of("appId", "wx-demo-mp-2026", "scene", "SUBSCRIBE",
                "replyType", "TEXT", "content", "欢迎关注孔雀鸟袜业！回复「尺码」获取选码指南，回复「批发」了解一件代发。"));
        mpService.saveAutoReply(Map.of("appId", "wx-demo-mp-2026", "scene", "KEYWORD",
                "matchType", "HALF", "keyword", "尺码", "replyType", "TEXT",
                "content", "量脚长：脚跟到最长脚趾。脚长介于两码之间建议选大一码。详情页有实测尺码表。"));
        mpService.saveAutoReply(Map.of("appId", "wx-demo-mp-2026", "scene", "KEYWORD",
                "matchType", "HALF", "keyword", "批发", "replyType", "TEXT",
                "content", "批发 100 双起订，支持一件代发。回复「合作」留下联系方式，或直接进入渠道商端报单。"));
        mpService.saveAutoReply(Map.of("appId", "wx-demo-mp-2026", "scene", "MESSAGE",
                "replyType", "TEXT", "content", "已收到您的消息，客服会在 9:00-18:00 尽快回复。"));

        String menuJson = "{\"button\":[{\"type\":\"view\",\"name\":\"品牌官网\",\"url\":\"https://demo.sockbrand.com\"},"
                + "{\"name\":\"选购袜子\",\"sub_button\":[{\"type\":\"view\",\"name\":\"新品推荐\",\"url\":\"https://demo.sockbrand.com/products\"},"
                + "{\"type\":\"miniprogram\",\"name\":\"小程序商城\",\"appid\":\"wx-demo-user-2026\",\"pagepath\":\"pages/index/index\"},"
                + "{\"type\":\"view\",\"name\":\"尺码指南\",\"url\":\"https://demo.sockbrand.com/size\"}]},"
                + "{\"type\":\"click\",\"name\":\"合作咨询\",\"key\":\"contact\"}]}";
        mpService.saveMenu(Map.of("appId", "wx-demo-mp-2026", "menuJson", menuJson));
        mpService.publishMenu("wx-demo-mp-2026");

        String[][] materials = {
                {"IMAGE", "秋冬羊毛袜主图", "autumn merino wool socks product image, warm tones"},
                {"IMAGE", "工厂车间素材", "sock factory workshop image, knitting machines"},
                {"VIDEO", "品牌短片封面", "brand video cover, socks and knitting yarn, warm light"}
        };
        for (String[] m : materials) {
            MpMaterial material = new MpMaterial();
            material.setAppId("wx-demo-mp-2026");
            material.setMaterialType(m[0]);
            material.setName(m[1]);
            material.setMediaId("mock-media-" + Math.abs(m[1].hashCode()));
            material.setUrl(img(m[2]));
            material.setThumbUrl("VIDEO".equals(m[0]) ? img(m[2] + ", thumbnail") : null);
            material.setPermanent(1);
            material.setSizeBytes(204800L);
            mpMaterialMapper.insert(material);
        }

        String articles = "[{\"title\":\"秋冬羊毛袜上新：从纱线到脚感的 5 个细节\","
                + "\"author\":\"孔雀鸟编辑部\",\"digest\":\"美利奴羊毛混纺，毛圈加厚，无骨缝头。\","
                + "\"content\":\"<p>本季羊毛袜选用 60% 美利奴羊毛混纺，保暖但不闷脚。袜口采用弹性罗纹，久穿不勒。</p>\","
                + "\"cover\":\"" + img("merino wool socks editorial cover, warm autumn tones") + "\"}]";
        var draft = mpService.saveDraft(Map.of("appId", "wx-demo-mp-2026", "articles", articles));
        mpService.publishDraft(draft.getId());
    }

    private void seedMsgTemplates() {
        SysMsgTemplate shipped = new SysMsgTemplate();
        shipped.setNode("ORDER_SHIPPED");
        shipped.setChannel("MP_TEMPLATE");
        shipped.setTemplateId("tpl-order-shipped-001");
        shipped.setFieldMapping("thing1=订单号,character_string2=快递单号,time3=发货时间");
        shipped.setTitle("订单发货通知");
        shipped.setStatus("active");
        msgTemplateMapper.insert(shipped);

        SysMsgTemplate paid = new SysMsgTemplate();
        paid.setNode("ORDER_PAID");
        paid.setChannel("MINI_SUBSCRIBE");
        paid.setTemplateId("tpl-order-paid-001");
        paid.setFieldMapping("character_string1=订单号,amount2=支付金额");
        paid.setTitle("支付成功通知");
        paid.setStatus("active");
        msgTemplateMapper.insert(paid);
    }

    private void seedEntries() {
        Map<String, Object> e1 = new LinkedHashMap<>();
        e1.put("entryType", "MINI_CODE");
        e1.put("name", "小程序·用户端");
        e1.put("url", "/pages/index/index");
        e1.put("qrUrl", img("minimal qr code placeholder, black and white, clean"));
        systemAdminService.saveEntry(e1);
        Map<String, Object> e2 = new LinkedHashMap<>();
        e2.put("entryType", "H5_LINK");
        e2.put("name", "H5 分享页");
        e2.put("url", "/h5/");
        systemAdminService.saveEntry(e2);
        Map<String, Object> e3 = new LinkedHashMap<>();
        e3.put("entryType", "DIST_RECRUIT");
        e3.put("name", "分销招募码");
        e3.put("url", "/h5/partner");
        systemAdminService.saveEntry(e3);
    }

    // ------------------------- 订单 -------------------------
    private void seedOrders(List<MemMember> members, List<SeedProduct> products, Long distributorId) {
        SeedProduct p1 = products.get(0);
        SeedProduct p2 = products.get(1);
        SeedProduct p3 = products.get(2);
        SeedProduct p4 = products.get(3);

        Long skuA1 = findSku(p1.spuId, "C01", "M");
        Long skuA2 = findSku(p1.spuId, "C02", "L");
        Long skuA3 = findSku(p1.spuId, "C03", "M");
        Long skuB1 = findSku(p2.spuId, "C06", "M");
        Long skuC1 = findSku(p3.spuId, "C04", "L");
        Long skuC2 = findSku(p3.spuId, "C05", "M");
        Long skuD1 = findSku(p4.spuId, "C01", "B6-12");

        // 已完成零售单
        createOrder(members.get(0).getId(), "RETAIL", null,
                List.of(Map.of("skuId", skuA1, "qty", 2)),
                members.get(0).getNickname(), "13800138000", "浙江省杭州市西湖区文三路 100 号",
                "浙江省", "杭州市", "西湖区", true, "FULL", true, true);
        // 待发货零售单
        createOrder(members.get(1).getId(), "RETAIL", null,
                List.of(Map.of("skuId", skuB1, "qty", 1), Map.of("skuId", skuC1, "qty", 1)),
                members.get(1).getNickname(), "13800138001", "浙江省杭州市滨江区江南大道 200 号",
                "浙江省", "杭州市", "滨江区", true, "FULL", false, false);
        // 待支付零售单
        createOrder(members.get(2).getId(), "RETAIL", null,
                List.of(Map.of("skuId", skuA2, "qty", 1)),
                members.get(2).getNickname(), "13800138002", "上海市徐汇区漕溪北路 300 号",
                "上海市", "上海市", "徐汇区", false, "FULL", false, false);
        // 已发货零售单
        createOrder(members.get(0).getId(), "RETAIL", null,
                List.of(Map.of("skuId", skuD1, "qty", 2)),
                members.get(0).getNickname(), "13800138000", "浙江省杭州市西湖区文三路 100 号",
                "浙江省", "杭州市", "西湖区", true, "FULL", true, false);
        // 代发单：已结算
        createOrder(members.get(0).getId(), "AGENT", distributorId,
                List.of(Map.of("skuId", skuA3, "qty", 5)),
                "王女士", "13500135000", "江苏省南京市鼓楼区中山北路 8 号",
                "江苏省", "南京市", "鼓楼区", true, "FULL", true, true);
        // 代发单：已支付待发货
        createOrder(members.get(1).getId(), "AGENT", distributorId,
                List.of(Map.of("skuId", skuC2, "qty", 3)),
                "李先生", "13500135001", "广东省深圳市南山区科技园 18 号",
                "广东省", "深圳市", "南山区", true, "FULL", false, false);
        // 批发单：已付定金
        createOrder(null, "WHOLESALE", null,
                List.of(Map.of("skuId", skuA1, "qty", 120)),
                "杭州档口张老板", "13400134000", "浙江省杭州市四季青服装市场 A 区 18 号",
                "浙江省", "杭州市", "上城区", true, "DEPOSIT", false, false);
        // 批发单：全款已发
        createOrder(null, "WHOLESALE", null,
                List.of(Map.of("skuId", skuC1, "qty", 200)),
                "广州批发客户", "13400134001", "广东省广州市白云区批发市场 6 街",
                "广东省", "广州市", "白云区", true, "FULL", true, true);

        // 一条售后申请
        var orders = orderService.page(Map.of("page", 1, "size", 20, "status", "PAID")).getList();
        if (!orders.isEmpty()) {
            Long orderId = ((Number) orders.get(0).get("id")).longValue();
            Map<String, Object> refund = new LinkedHashMap<>();
            refund.put("type", "REFUND_ONLY");
            refund.put("reasonCategory", "SIZE");
            refund.put("reason", "尺码偏小，申请仅退款");
            refund.put("amount", 35);
            orderService.applyRefund(orderId, refund);
        }
    }

    private void createOrder(Long memberId, String type, Long distributorId, List<Map<String, Object>> items,
                             String receiver, String phone, String address, String province, String city,
                             String district, boolean pay, String payType, boolean ship, boolean confirm) {
        LoginUser previous = UserContext.get();
        LoginUser actor = new LoginUser();
        if ("RETAIL".equals(type) && memberId != null) {
            actor.setUserId(memberId);
            actor.setMemberId(memberId);
            actor.setUsername("member-" + memberId);
            actor.setUserType("MEMBER");
            actor.setTenantId(TenantContext.getTenantId());
        } else {
            SysUser admin = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getUsername, "admin").last("limit 1"));
            actor.setUserId(admin == null ? 1L : admin.getId());
            actor.setUsername("admin");
            actor.setNickname("租户管理员");
            actor.setUserType("TENANT");
            actor.setTenantId(TenantContext.getTenantId());
            actor.setRoles(new HashSet<>(List.of("TENANT_ADMIN")));
        }
        UserContext.set(actor);
        try {
            Map<String, Object> req = new LinkedHashMap<>();
            req.put("orderType", type);
            req.put("memberId", memberId);
            if (distributorId != null) {
                req.put("distributorId", distributorId);
            }
            req.put("source", "RETAIL".equals(type) ? "MINI" : "ADMIN");
            req.put("items", items);
            req.put("receiverName", receiver);
            req.put("receiverPhone", phone);
            req.put("receiverAddress", address);
            req.put("province", province);
            req.put("city", city);
            req.put("district", district);
            req.put("idempotencyKey", "seed-" + UUID.randomUUID());
            Map<String, Object> detail = orderService.create(req);
            Long orderId = ((Number) detail.get("id")).longValue();
            if (pay) {
                orderService.mockPay(orderId, payType);
            }
            if (ship) {
                fulfillService.ship(orderId, "顺丰", "SF" + System.currentTimeMillis());
            }
            if (confirm) {
                orderService.confirm(orderId);
            }
        } finally {
            if (previous == null) {
                UserContext.clear();
            } else {
                UserContext.set(previous);
            }
        }
    }

    private void seedAudit() {
        String[][] logs = {
                {"商品中心", "上架商品", "云感精梳棉中筒袜通过标识合规校验并上架"},
                {"对象存储", "保存配置", "对象存储驱动设置为本地存储"},
                {"公众号", "发布菜单", "服务号菜单发布成功（演示环境模拟）"},
                {"分销渠道", "生成结算单", "佣金进入待结算"}
        };
        for (String[] l : logs) {
            SysAuditLog logRow = new SysAuditLog();
            logRow.setUserId(1L);
            logRow.setUsername("admin");
            logRow.setModule(l[0]);
            logRow.setAction(l[1]);
            logRow.setTarget(l[2]);
            logRow.setResult("SUCCESS");
            logRow.setIp("127.0.0.1");
            logRow.setCostMs(12L);
            auditLogMapper.insert(logRow);
        }
    }

    private Long findSku(Long spuId, String colorCode, String sizeCode) {
        PdColor color = colorMapper.selectOne(new LambdaQueryWrapper<PdColor>()
                .eq(PdColor::getColorCode, colorCode).last("limit 1"));
        PdSize size = sizeMapper.selectOne(new LambdaQueryWrapper<PdSize>()
                .eq(PdSize::getSizeCode, sizeCode).last("limit 1"));
        if (color == null || size == null) {
            return null;
        }
        PdSku sku = skuMapper.selectOne(new LambdaQueryWrapper<PdSku>()
                .eq(PdSku::getSpuId, spuId).eq(PdSku::getColorId, color.getId())
                .eq(PdSku::getSizeId, size.getId()).last("limit 1"));
        return sku == null ? null : sku.getId();
    }

    private Map<String, Long> colorIds() {
        Map<String, Long> map = new HashMap<>();
        for (PdColor c : colorMapper.selectList(null)) {
            map.put(c.getColorCode(), c.getId());
        }
        return map;
    }

    private Map<String, Long> sizeIds() {
        Map<String, Long> map = new HashMap<>();
        for (PdSize s : sizeMapper.selectList(null)) {
            map.put(s.getSizeCode(), s.getId());
        }
        return map;
    }

    private Map<String, Long> categoryIds() {
        Map<String, Long> map = new HashMap<>();
        for (PdCategory c : categoryMapper.selectList(null)) {
            map.put(c.getName(), c.getId());
        }
        return map;
    }

    /**
     * Resolve seed visuals to the real local photography shipped with the app.
     * Keeping this local means a fresh database can never reintroduce the
     * external "The image is generating" placeholder.
     */
    private String img(String prompt) {
        String p = prompt == null ? "" : prompt.toLowerCase();
        if (p.contains("qr")) return "/uploads/content/entry-qr.png";
        if (p.contains("baby") || p.contains("kids") || p.contains("child")) return "/uploads/content/product-baby.jpg";
        if (p.contains("athletic") || p.contains("sport")) return "/uploads/content/product-sport.jpg";
        if (p.contains("merino") || p.contains("wool") || p.contains("autumn")) return "/uploads/content/product-merino.jpg";
        if (p.contains("portrait") || p.contains("avatar")) return "/uploads/content/avatar-1.png";
        if (p.contains("customer photo") || p.contains("flat lay customer")) return "/uploads/content/socks-flatlay.jpg";
        if (p.contains("video cover")) return "/uploads/content/factory-video-cover.jpg";
        if (p.contains("workshop") || p.contains("knitting") || p.contains("factory")) return "/uploads/content/factory-workshop.jpg";
        if (p.contains("showroom") || p.contains("display")) return "/uploads/content/showroom.jpg";
        if (p.contains("quality") || p.contains("inspection")) return "/uploads/content/factory-qc.jpg";
        if (p.contains("needles") || p.contains("close up") || p.contains("industrial")) return "/uploads/content/factory-needles.jpg";
        if (p.contains("warehouse") || p.contains("carton")) return "/uploads/content/warehouse-socks.jpg";
        if (p.contains("hero")) return "/uploads/content/hero-socks.jpg";
        if (p.contains("editorial") || p.contains("article") || p.contains("cover")) return "/uploads/content/journal-socks.jpg";
        if (p.contains("combed cotton") || p.contains("cotton")) return "/uploads/content/product-cotton.jpg";
        return "/uploads/content/product-cotton.jpg";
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

    private static class SeedProduct {
        Long spuId;
        String name;
        List<Long> skuIds = new ArrayList<>();
        List<String> colors = new ArrayList<>();
        List<String> sizes = new ArrayList<>();
    }
}
