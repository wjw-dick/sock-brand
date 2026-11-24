package com.sockbrand.modules.member.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.context.UserContext;
import com.sockbrand.common.util.MaskUtil;
import com.sockbrand.modules.member.entity.*;
import com.sockbrand.modules.member.mapper.*;
import com.sockbrand.modules.inventory.service.InventoryService;
import com.sockbrand.modules.order.mapper.OrdCartMapper;
import com.sockbrand.modules.product.entity.PdSku;
import com.sockbrand.modules.product.entity.PdSpu;
import com.sockbrand.modules.product.mapper.PdSkuMapper;
import com.sockbrand.modules.product.mapper.PdSpuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemMemberMapper memberMapper;
    private final MemAddressMapper addressMapper;
    private final MemCouponTemplateMapper couponTemplateMapper;
    private final MemCouponMapper couponMapper;
    private final MemPointsLogMapper pointsLogMapper;
    private final MemFavoriteMapper favoriteMapper;
    private final MktActivityMapper activityMapper;
    private final MemReviewMapper reviewMapper;
    private final PdSpuMapper spuMapper;
    private final PdSkuMapper skuMapper;
    private final OrdCartMapper cartMapper;
    private final InventoryService inventoryService;
    private final ObjectMapper objectMapper;

    // ------------------------- 会员管理 -------------------------
    public PageResult<Map<String, Object>> memberPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<MemMember> w = new LambdaQueryWrapper<>();
        if (str(p.get("keyword")) != null) {
            w.and(q -> q.like(MemMember::getNickname, p.get("keyword"))
                    .or().like(MemMember::getUnionId, p.get("keyword")));
        }
        if (str(p.get("level")) != null) {
            w.eq(MemMember::getLevel, p.get("level"));
        }
        w.orderByDesc(MemMember::getId);
        Page<MemMember> page = memberMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> list = page.getRecords().stream().map(this::memberRow).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    private Map<String, Object> memberRow(MemMember m) {
        Map<String, Object> row = toMap(m);
        row.put("phone", MaskUtil.phone(m.getPhone()));
        row.put("couponCount", couponMapper.selectCount(new LambdaQueryWrapper<MemCoupon>()
                .eq(MemCoupon::getMemberId, m.getId()).eq(MemCoupon::getStatus, "UNUSED")));
        return row;
    }

    public MemMember requireMember(Long id) {
        MemMember member = memberMapper.selectById(id);
        if (member == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "会员不存在");
        }
        return member;
    }

    public void adjustPoints(Long memberId, int points, String remark) {
        MemMember member = requireMember(memberId);
        member.setPoints((member.getPoints() == null ? 0 : member.getPoints()) + points);
        memberMapper.updateById(member);
        MemPointsLog logRow = new MemPointsLog();
        logRow.setMemberId(memberId);
        logRow.setPoints(points);
        logRow.setType(points >= 0 ? "EARN" : "USE");
        logRow.setRemark(remark);
        pointsLogMapper.insert(logRow);
    }

    public void toggleStatus(Long memberId, String status) {
        MemMember member = requireMember(memberId);
        member.setStatus(status);
        memberMapper.updateById(member);
    }

    public Map<String, Object> profile(Long memberId) {
        MemMember member = requireMember(memberId);
        Map<String, Object> m = toMap(member);
        m.put("phone", MaskUtil.phone(member.getPhone()));
        m.put("couponCount", couponMapper.selectCount(new LambdaQueryWrapper<MemCoupon>()
                .eq(MemCoupon::getMemberId, memberId).eq(MemCoupon::getStatus, "UNUSED")));
        m.put("favoriteCount", favoriteMapper.selectCount(new LambdaQueryWrapper<MemFavorite>()
                .eq(MemFavorite::getMemberId, memberId)));
        return m;
    }

    public void updateProfile(Map<String, Object> req) {
        Long memberId = UserContext.getMemberId();
        MemMember member = requireMember(memberId);
        if (req.get("nickname") != null) {
            member.setNickname(str(req.get("nickname")));
        }
        if (req.get("avatar") != null) {
            member.setAvatar(str(req.get("avatar")));
        }
        if (req.get("birthday") != null && !String.valueOf(req.get("birthday")).isBlank()) {
            member.setBirthday(LocalDate.parse(String.valueOf(req.get("birthday"))));
        }
        if (req.get("footLength") != null && !String.valueOf(req.get("footLength")).isBlank()) {
            member.setFootLength(new BigDecimal(String.valueOf(req.get("footLength"))));
        }
        if (req.get("shoeSize") != null && !String.valueOf(req.get("shoeSize")).isBlank()) {
            member.setShoeSize(Integer.parseInt(String.valueOf(req.get("shoeSize"))));
        }
        memberMapper.updateById(member);
    }

    public List<MemPointsLog> pointsLogs(Long memberId) {
        return pointsLogMapper.selectList(new LambdaQueryWrapper<MemPointsLog>()
                .eq(MemPointsLog::getMemberId, memberId).orderByDesc(MemPointsLog::getId).last("limit 50"));
    }

    // ------------------------- 优惠券 -------------------------
    public List<MemCouponTemplate> couponTemplates() {
        return couponTemplateMapper.selectList(new LambdaQueryWrapper<MemCouponTemplate>()
                .orderByDesc(MemCouponTemplate::getId));
    }

    public MemCouponTemplate saveCouponTemplate(Map<String, Object> req) {
        Long id = lng(req.get("id"));
        MemCouponTemplate t = id == null ? new MemCouponTemplate() : couponTemplateMapper.selectById(id);
        if (t == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        t.setName(str(req.get("name")));
        t.setType(str(req.get("type")) == null ? "FULL_REDUCTION" : str(req.get("type")));
        t.setThresholdAmount(dec(req.get("thresholdAmount"), BigDecimal.ZERO));
        t.setDiscountAmount(dec(req.get("discountAmount"), BigDecimal.ZERO));
        if (req.get("discountRate") != null) {
            t.setDiscountRate(dec(req.get("discountRate"), BigDecimal.ONE));
        }
        t.setScope(str(req.get("scope")) == null ? "ALL" : str(req.get("scope")));
        t.setTotal((int) num(req.get("total"), 0));
        if (req.get("startAt") != null) {
            t.setStartAt(LocalDateTime.parse(String.valueOf(req.get("startAt")).replace(" ", "T")));
        }
        if (req.get("endAt") != null) {
            t.setEndAt(LocalDateTime.parse(String.valueOf(req.get("endAt")).replace(" ", "T")));
        }
        t.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (t.getId() == null) {
            t.setReceived(0);
            couponTemplateMapper.insert(t);
        } else {
            couponTemplateMapper.updateById(t);
        }
        return t;
    }

    @Transactional
    public int issueCoupons(Long templateId, List<Long> memberIds) {
        MemCouponTemplate t = couponTemplateMapper.selectById(templateId);
        if (t == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "优惠券模板不存在");
        }
        List<MemMember> members = memberIds == null || memberIds.isEmpty()
                ? memberMapper.selectList(null) : memberMapper.selectBatchIds(memberIds);
        int issued = 0;
        for (MemMember member : members) {
            if (t.getTotal() != null && t.getTotal() > 0 && t.getReceived() != null
                    && t.getReceived() >= t.getTotal()) {
                break;
            }
            MemCoupon coupon = new MemCoupon();
            coupon.setTemplateId(templateId);
            coupon.setMemberId(member.getId());
            coupon.setStatus("UNUSED");
            coupon.setReceivedAt(LocalDateTime.now());
            couponMapper.insert(coupon);
            t.setReceived((t.getReceived() == null ? 0 : t.getReceived()) + 1);
            issued++;
        }
        couponTemplateMapper.updateById(t);
        return issued;
    }

    public List<Map<String, Object>> memberCoupons(Long memberId) {
        List<MemCoupon> coupons = couponMapper.selectList(new LambdaQueryWrapper<MemCoupon>()
                .eq(MemCoupon::getMemberId, memberId).orderByDesc(MemCoupon::getId));
        List<Map<String, Object>> list = new ArrayList<>();
        for (MemCoupon coupon : coupons) {
            MemCouponTemplate t = couponTemplateMapper.selectById(coupon.getTemplateId());
            Map<String, Object> m = toMap(coupon);
            m.put("template", t);
            list.add(m);
        }
        return list;
    }

    // ------------------------- 活动 -------------------------
    public List<MktActivity> activities(boolean onlyActive) {
        LambdaQueryWrapper<MktActivity> w = new LambdaQueryWrapper<>();
        if (onlyActive) {
            LocalDateTime now = LocalDateTime.now();
            w.eq(MktActivity::getStatus, "active")
                    .and(q -> q.isNull(MktActivity::getStartAt).or().le(MktActivity::getStartAt, now))
                    .and(q -> q.isNull(MktActivity::getEndAt).or().ge(MktActivity::getEndAt, now));
        }
        w.orderByDesc(MktActivity::getId);
        return activityMapper.selectList(w);
    }

    public MktActivity saveActivity(Map<String, Object> req) {
        Long id = lng(req.get("id"));
        MktActivity a = id == null ? new MktActivity() : activityMapper.selectById(id);
        if (a == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        a.setName(str(req.get("name")));
        a.setType(str(req.get("type")) == null ? "DISCOUNT" : str(req.get("type")));
        a.setRules(str(req.get("rules")));
        if (req.get("startAt") != null) {
            a.setStartAt(LocalDateTime.parse(String.valueOf(req.get("startAt")).replace(" ", "T")));
        }
        if (req.get("endAt") != null) {
            a.setEndAt(LocalDateTime.parse(String.valueOf(req.get("endAt")).replace(" ", "T")));
        }
        a.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (a.getId() == null) {
            activityMapper.insert(a);
        } else {
            activityMapper.updateById(a);
        }
        return a;
    }

    public void deleteActivity(Long id) {
        activityMapper.deleteById(id);
    }

    // ------------------------- 评价 -------------------------
    public PageResult<Map<String, Object>> reviewPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<MemReview> w = new LambdaQueryWrapper<>();
        if (str(p.get("status")) != null) {
            w.eq(MemReview::getStatus, p.get("status"));
        }
        w.orderByDesc(MemReview::getId);
        Page<MemReview> page = reviewMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> list = page.getRecords().stream().map(r -> {
            Map<String, Object> m = toMap(r);
            PdSpu spu = spuMapper.selectById(r.getSpuId());
            m.put("spuName", spu == null ? "-" : spu.getName());
            MemMember member = r.getMemberId() == null ? null : memberMapper.selectById(r.getMemberId());
            m.put("memberNickname", member == null ? "匿名" : member.getNickname());
            return m;
        }).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    public void auditReview(Long id, String status) {
        MemReview review = reviewMapper.selectById(id);
        if (review == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        review.setStatus(status);
        reviewMapper.updateById(review);
    }

    public void replyReview(Long id, String reply) {
        MemReview review = reviewMapper.selectById(id);
        if (review == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        review.setReply(reply);
        reviewMapper.updateById(review);
    }

    public List<MemReview> productReviews(Long spuId) {
        return reviewMapper.selectList(new LambdaQueryWrapper<MemReview>()
                .eq(MemReview::getSpuId, spuId).eq(MemReview::getStatus, "SHOW")
                .orderByDesc(MemReview::getId).last("limit 50"));
    }

    public MemReview submitReview(Map<String, Object> req) {
        Long memberId = UserContext.getMemberId();
        MemReview review = new MemReview();
        review.setSpuId(lng(req.get("spuId")));
        review.setSkuId(lng(req.get("skuId")));
        review.setOrderId(lng(req.get("orderId")));
        review.setMemberId(memberId);
        review.setRating(req.get("rating") == null ? 5 : Integer.parseInt(String.valueOf(req.get("rating"))));
        review.setContent(str(req.get("content")));
        review.setImages(str(req.get("images")));
        review.setStatus("PENDING");
        reviewMapper.insert(review);
        return review;
    }

    // ------------------------- 地址 / 收藏 / 购物车 -------------------------
    public List<MemAddress> addresses(Long memberId) {
        return addressMapper.selectList(new LambdaQueryWrapper<MemAddress>()
                .eq(MemAddress::getMemberId, memberId).orderByDesc(MemAddress::getIsDefault)
                .orderByDesc(MemAddress::getId));
    }

    @Transactional
    public MemAddress saveAddress(Map<String, Object> req) {
        Long memberId = UserContext.getMemberId();
        Long id = lng(req.get("id"));
        MemAddress address = id == null ? new MemAddress() : addressMapper.selectById(id);
        if (address == null || (address.getMemberId() != null && !address.getMemberId().equals(memberId))) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        address.setMemberId(memberId);
        address.setReceiver(str(req.get("receiver")));
        address.setPhone(str(req.get("phone")));
        address.setProvince(str(req.get("province")));
        address.setCity(str(req.get("city")));
        address.setDistrict(str(req.get("district")));
        address.setDetail(str(req.get("detail")));
        boolean isDefault = Boolean.parseBoolean(String.valueOf(req.getOrDefault("isDefault", false)));
        address.setIsDefault(isDefault ? 1 : 0);
        if (address.getId() == null) {
            addressMapper.insert(address);
        } else {
            addressMapper.updateById(address);
        }
        if (isDefault) {
            for (MemAddress other : addresses(memberId)) {
                if (!other.getId().equals(address.getId()) && other.getIsDefault() != null && other.getIsDefault() == 1) {
                    other.setIsDefault(0);
                    addressMapper.updateById(other);
                }
            }
        }
        return address;
    }

    public void deleteAddress(Long id) {
        MemAddress address = addressMapper.selectById(id);
        if (address != null && UserContext.getMemberId().equals(address.getMemberId())) {
            addressMapper.deleteById(id);
        }
    }

    public List<Map<String, Object>> favorites(Long memberId) {
        List<MemFavorite> list = favoriteMapper.selectList(new LambdaQueryWrapper<MemFavorite>()
                .eq(MemFavorite::getMemberId, memberId).orderByDesc(MemFavorite::getId));
        List<Map<String, Object>> result = new ArrayList<>();
        for (MemFavorite f : list) {
            PdSpu spu = spuMapper.selectById(f.getSpuId());
            if (spu == null) {
                continue;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", f.getId());
            m.put("spuId", spu.getId());
            m.put("name", spu.getName());
            m.put("spuNo", spu.getSpuNo());
            m.put("priceLow", spu.getPriceLow());
            result.add(m);
        }
        return result;
    }

    public void addFavorite(Long spuId) {
        Long memberId = UserContext.getMemberId();
        Long exists = favoriteMapper.selectCount(new LambdaQueryWrapper<MemFavorite>()
                .eq(MemFavorite::getMemberId, memberId).eq(MemFavorite::getSpuId, spuId));
        if (exists == 0) {
            MemFavorite f = new MemFavorite();
            f.setMemberId(memberId);
            f.setSpuId(spuId);
            favoriteMapper.insert(f);
        }
    }

    public void removeFavorite(Long spuId) {
        favoriteMapper.delete(new LambdaQueryWrapper<MemFavorite>()
                .eq(MemFavorite::getMemberId, UserContext.getMemberId()).eq(MemFavorite::getSpuId, spuId));
    }

    public List<Map<String, Object>> cart(Long memberId) {
        List<com.sockbrand.modules.order.entity.OrdCart> carts = cartMapper.selectList(
                new LambdaQueryWrapper<com.sockbrand.modules.order.entity.OrdCart>()
                        .eq(com.sockbrand.modules.order.entity.OrdCart::getMemberId, memberId)
                        .orderByDesc(com.sockbrand.modules.order.entity.OrdCart::getId));
        List<Map<String, Object>> list = new ArrayList<>();
        for (com.sockbrand.modules.order.entity.OrdCart cart : carts) {
            PdSku sku = skuMapper.selectById(cart.getSkuId());
            if (sku == null) {
                continue;
            }
            PdSpu spu = spuMapper.selectById(sku.getSpuId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", cart.getId());
            m.put("skuId", sku.getId());
            m.put("spuId", sku.getSpuId());
            m.put("spuName", spu == null ? "-" : spu.getName());
            m.put("skuCode", sku.getSkuCode());
            m.put("imageUrl", sku.getImageUrl());
            m.put("retailPrice", sku.getRetailPrice());
            m.put("memberPrice", sku.getMemberPrice());
            m.put("qty", cart.getQty());
            m.put("available", inventoryService.availableForSaleSku(sku.getId(), "RETAIL"));
            list.add(m);
        }
        return list;
    }

    public void addCart(Long skuId, int qty) {
        Long memberId = UserContext.getMemberId();
        com.sockbrand.modules.order.entity.OrdCart cart = cartMapper.selectOne(
                new LambdaQueryWrapper<com.sockbrand.modules.order.entity.OrdCart>()
                        .eq(com.sockbrand.modules.order.entity.OrdCart::getMemberId, memberId)
                        .eq(com.sockbrand.modules.order.entity.OrdCart::getSkuId, skuId).last("limit 1"));
        if (cart == null) {
            cart = new com.sockbrand.modules.order.entity.OrdCart();
            cart.setMemberId(memberId);
            cart.setSkuId(skuId);
            cart.setQty(Math.max(1, qty));
            cartMapper.insert(cart);
        } else {
            cart.setQty(cart.getQty() + Math.max(1, qty));
            cartMapper.updateById(cart);
        }
    }

    public void updateCart(Long id, int qty) {
        com.sockbrand.modules.order.entity.OrdCart cart = cartMapper.selectById(id);
        if (cart == null || !UserContext.getMemberId().equals(cart.getMemberId())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        if (qty <= 0) {
            cartMapper.deleteById(id);
            return;
        }
        cart.setQty(qty);
        cartMapper.updateById(cart);
    }

    public void removeCart(Long id) {
        com.sockbrand.modules.order.entity.OrdCart cart = cartMapper.selectById(id);
        if (cart != null && UserContext.getMemberId().equals(cart.getMemberId())) {
            cartMapper.deleteById(id);
        }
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
