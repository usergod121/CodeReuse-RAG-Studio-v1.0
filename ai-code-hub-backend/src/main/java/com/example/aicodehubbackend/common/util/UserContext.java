package com.example.aicodehubbackend.common.util;

public final class UserContext {

    private static final ThreadLocal<LoginUser> USER_THREAD_LOCAL = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser loginUser) {
        USER_THREAD_LOCAL.set(loginUser);
    }

    public static LoginUser get() {
        return USER_THREAD_LOCAL.get();
    }

    public static Long getUserId() {
        LoginUser loginUser = USER_THREAD_LOCAL.get();
        return loginUser == null ? null : loginUser.getUserId();
    }

    public static void clear() {
        USER_THREAD_LOCAL.remove();
    }

    public static class LoginUser {
        private final Long userId;
        private final String username;

        public LoginUser(Long userId, String username) {
            this.userId = userId;
            this.username = username;
        }

        public Long getUserId() {
            return userId;
        }

        public String getUsername() {
            return username;
        }
    }
}
