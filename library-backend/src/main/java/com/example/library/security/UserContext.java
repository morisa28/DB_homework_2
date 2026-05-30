package com.example.library.security;

import com.example.library.exception.BusinessException;

public final class UserContext {
    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        LoginUser user = HOLDER.get();
        if (user == null) {
            throw new BusinessException(401, "请先登录");
        }
        return user;
    }

    public static Long userId() {
        return get().getId();
    }

    public static void clear() {
        HOLDER.remove();
    }
}

