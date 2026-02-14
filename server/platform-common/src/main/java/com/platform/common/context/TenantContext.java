package com.platform.common.context;

import com.platform.common.constants.TenantConstants;

public final class TenantContext {

    private TenantContext() {}

    private static final ThreadLocal<Long> TENANT_ID = new ThreadLocal<>();
    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> SYSTEM_EXECUTION = new ThreadLocal<>();

    public static void setTenantId(Long tenantId) {
        TENANT_ID.set(tenantId);
    }

    public static Long getTenantId() {
        return TENANT_ID.get();
    }

    public static void setUserId(Long userId) {
        USER_ID.set(userId);
    }

    public static Long getUserId() {
        return USER_ID.get();
    }

    public static void setSystemExecution(boolean value) {
        SYSTEM_EXECUTION.set(value);
    }

    public static boolean isSystemExecution() {
        return Boolean.TRUE.equals(SYSTEM_EXECUTION.get());
    }

    public static void clear() {
        TENANT_ID.remove();
        USER_ID.remove();
        SYSTEM_EXECUTION.remove();
    }

    public static Long getTenantIdOrDefault() {
        Long tenantId = TENANT_ID.get();
        return tenantId != null ? tenantId : TenantConstants.DEFAULT_TENANT_ID;
    }
}
