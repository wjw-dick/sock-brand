package com.sockbrand.common.context;

import java.util.Collections;
import java.util.Set;

public class UserContext {
    private static final ThreadLocal<LoginUser> USER = new ThreadLocal<>();

    public static void set(LoginUser user) {
        USER.set(user);
    }

    public static LoginUser get() {
        return USER.get();
    }

    public static Long getUserId() {
        LoginUser u = USER.get();
        return u == null ? null : u.getUserId();
    }

    public static Long getMemberId() {
        LoginUser u = USER.get();
        return u == null ? null : u.getMemberId();
    }

    public static String getUsername() {
        LoginUser u = USER.get();
        return u == null ? "anonymous" : u.getUsername();
    }

    public static boolean isPlatform() {
        LoginUser u = USER.get();
        return u != null && "PLATFORM".equals(u.getUserType());
    }

    public static Set<String> getRoles() {
        LoginUser u = USER.get();
        return u == null || u.getRoles() == null ? Collections.emptySet() : u.getRoles();
    }

    public static void clear() {
        USER.remove();
    }
}
