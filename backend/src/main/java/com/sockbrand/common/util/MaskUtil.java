package com.sockbrand.common.util;

public final class MaskUtil {
    private MaskUtil() {
    }

    public static String phone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    public static String idCard(String id) {
        if (id == null || id.length() < 8) {
            return id;
        }
        return id.substring(0, 4) + "**********" + id.substring(id.length() - 4);
    }

    public static String address(String address) {
        if (address == null || address.length() <= 8) {
            return address;
        }
        return address.substring(0, 6) + "******" + address.substring(address.length() - 4);
    }

    public static String secret(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        if (value.length() <= 8) {
            return "********";
        }
        return value.substring(0, 4) + "****" + value.substring(value.length() - 4);
    }
}
