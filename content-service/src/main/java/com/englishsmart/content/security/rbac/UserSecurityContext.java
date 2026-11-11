package com.englishsmart.content.security.rbac;

/**
 * Ngữ cảnh bảo mật ThreadLocal lưu trữ thông tin User, Role và DataScope cho request hiện tại.
 */
public final class UserSecurityContext {

    private static final ThreadLocal<SecurityUser> CURRENT_USER = new ThreadLocal<>();

    private UserSecurityContext() {
    }

    public static void set(SecurityUser user) {
        CURRENT_USER.set(user);
    }

    public static SecurityUser get() {
        return CURRENT_USER.get();
    }

    public static Long getCurrentUserId() {
        SecurityUser user = CURRENT_USER.get();
        return user != null ? user.getUserId() : null;
    }

    public static UserRole getCurrentRole() {
        SecurityUser user = CURRENT_USER.get();
        return user != null ? user.getRole() : UserRole.GUEST;
    }

    public static DataScope getCurrentDataScope() {
        SecurityUser user = CURRENT_USER.get();
        return user != null ? user.getDataScope() : DataScope.PUBLIC;
    }

    public static void clear() {
        CURRENT_USER.remove();
    }
}

