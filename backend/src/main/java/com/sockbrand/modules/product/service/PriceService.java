package com.sockbrand.modules.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.modules.product.entity.PdSku;
import com.sockbrand.modules.product.entity.PdSpu;
import com.sockbrand.modules.product.entity.PdWholesalePrice;
import com.sockbrand.modules.product.mapper.PdSkuMapper;
import com.sockbrand.modules.product.mapper.PdSpuMapper;
import com.sockbrand.modules.product.mapper.PdWholesalePriceMapper;
import com.sockbrand.modules.system.service.ParamService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PriceService {

    private final PdSkuMapper skuMapper;
    private final PdSpuMapper spuMapper;
    private final PdWholesalePriceMapper wholesaleMapper;
    private final ParamService paramService;

    public PdSku requireSku(Long skuId) {
        PdSku sku = skuMapper.selectById(skuId);
        if (sku == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND, "SKU 不存在");
        }
        return sku;
    }

    /**
     * 渠道取价：RETAIL 会员价、WHOLESALE 阶梯价、AGENT/CHANNEL 代发价。
     */
    public BigDecimal unitPrice(PdSku sku, String channel, int qty, boolean member) {
        if ("WHOLESALE".equals(channel)) {
            List<PdWholesalePrice> tiers = wholesaleMapper.selectList(new LambdaQueryWrapper<PdWholesalePrice>()
                    .eq(PdWholesalePrice::getSpuId, sku.getSpuId()).orderByDesc(PdWholesalePrice::getMinQty));
            for (PdWholesalePrice tier : tiers) {
                if (qty >= tier.getMinQty() && (tier.getMaxQty() == null || qty <= tier.getMaxQty())) {
                    return tier.getPrice();
                }
            }
            return sku.getRetailPrice() == null ? BigDecimal.ZERO : sku.getRetailPrice();
        }
        if ("AGENT".equals(channel) || "CHANNEL".equals(channel)) {
            return sku.getAgentPrice() != null && sku.getAgentPrice().compareTo(BigDecimal.ZERO) > 0
                    ? sku.getAgentPrice()
                    : sku.getRetailPrice() == null ? BigDecimal.ZERO : sku.getRetailPrice();
        }
        if (member && sku.getMemberPrice() != null && sku.getMemberPrice().compareTo(BigDecimal.ZERO) > 0) {
            return sku.getMemberPrice();
        }
        return sku.getRetailPrice() == null ? BigDecimal.ZERO : sku.getRetailPrice();
    }

    public void assertWholesaleMoq(Long spuId, int totalQty) {
        int moq = paramService.getInt("wholesale.moq", 100);
        if (totalQty < moq) {
            String name = spuMapper.selectById(spuId) == null ? "" : spuMapper.selectById(spuId).getName();
            throw new BizException(ErrorCode.PARAM_ERROR,
                    "批发订单起订量为 " + moq + " 双，" + name + " 当前 " + totalQty + " 双");
        }
    }

    public BigDecimal agentServiceFee() {
        return paramService.getDecimal("price.agent_service_fee", new BigDecimal("3"));
    }

    public BigDecimal commissionRate() {
        return paramService.getDecimal("price.commission_rate", new BigDecimal("8"));
    }

    public MapPrice quote(Long skuId, String channel, int qty, boolean member) {
        PdSku sku = requireSku(skuId);
        PdSpu spu = spuMapper.selectById(sku.getSpuId());
        BigDecimal unit = unitPrice(sku, channel, qty, member);
        MapPrice price = new MapPrice();
        price.sku = sku;
        price.spu = spu;
        price.unitPrice = unit;
        price.qty = qty;
        price.amount = unit.multiply(BigDecimal.valueOf(qty));
        return price;
    }

    public static class MapPrice {
        public PdSku sku;
        public PdSpu spu;
        public BigDecimal unitPrice;
        public int qty;
        public BigDecimal amount;
    }
}
