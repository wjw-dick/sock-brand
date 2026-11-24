package com.sockbrand.modules.order.controller;

import com.sockbrand.common.api.Result;
import com.sockbrand.modules.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/open/pay")
@RequiredArgsConstructor
public class PayCallbackController {

    private final OrderService orderService;

    @PostMapping("/callback")
    public Result<Map<String, Object>> callback(@RequestBody Map<String, Object> body) {
        String orderNo = String.valueOf(body.get("orderNo"));
        String tradeNo = String.valueOf(body.get("tradeNo"));
        BigDecimal amount = new BigDecimal(String.valueOf(body.getOrDefault("amount", "0")));
        return Result.ok(orderService.payCallback(orderNo, tradeNo, amount));
    }
}
