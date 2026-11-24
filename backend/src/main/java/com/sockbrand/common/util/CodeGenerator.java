package com.sockbrand.common.util;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class CodeGenerator {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private final AtomicLong seq = new AtomicLong(System.currentTimeMillis() % 100000);

    public String spuNo() {
        return "SP" + LocalDateTime.now().format(DATE) + String.format("%04d", seq.incrementAndGet() % 10000);
    }

    public String skuCode(String spuNo, String colorCode, String sizeCode) {
        return spuNo + "-" + colorCode + "-" + sizeCode;
    }

    public String barcode(long skuId) {
        String base = "69" + String.format("%010d", skuId % 10_000_000_000L);
        return base + ean13Check(base);
    }

    private String ean13Check(String base12) {
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            int d = base12.charAt(i) - '0';
            sum += (i % 2 == 0) ? d : d * 3;
        }
        return String.valueOf((10 - sum % 10) % 10);
    }

    public String orderNo(String prefix) {
        return prefix + LocalDateTime.now().format(FULL) + String.format("%04d", seq.incrementAndGet() % 10000);
    }

    public String refundNo() {
        return orderNo("RF");
    }

    public String batchNo(String colorCode) {
        return "B" + LocalDateTime.now().format(DATE) + colorCode;
    }

    public String billNo() {
        return "BL" + LocalDateTime.now().format(DATE) + String.format("%04d", seq.incrementAndGet() % 10000);
    }

    public String settlementNo(String prefix) {
        return prefix + LocalDateTime.now().format(DATE) + String.format("%04d", seq.incrementAndGet() % 10000);
    }
}
