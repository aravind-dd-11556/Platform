package com.platform.dbfirewall.cache;

import com.platform.common.context.TenantContext;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.StringJoiner;

@Component("tenantAwareKeyGenerator")
public class CacheKeyGenerator implements KeyGenerator {

    @Override
    public Object generate(Object target, Method method, Object... params) {
        StringJoiner joiner = new StringJoiner(":");
        joiner.add(String.valueOf(TenantContext.getTenantIdOrDefault()));
        for (Object param : params) {
            joiner.add(param == null ? "null" : param.toString());
        }
        return joiner.toString();
    }
}
