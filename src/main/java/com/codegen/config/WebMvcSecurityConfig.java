package com.codegen.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 注册服务端权限守卫。
 *
 * <p>排除路径必须与 {@link AuthContextFilter#WHITE_LIST} 保持同步：
 * 这些端点无需 token，因此不会有 UserContext，不能被权限守卫误拦成 401。
 */
@Configuration
public class WebMvcSecurityConfig implements WebMvcConfigurer {

    /** 匿名可访问端点（与 AuthContextFilter 白名单一致） */
    public static final String[] ANONYMOUS_PATHS = {
            "/auth/login",
            "/actuator/**",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-resources/**",
            "/error"
    };

    @Autowired
    private PermissionGuardInterceptor permissionGuardInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(permissionGuardInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(ANONYMOUS_PATHS);
    }
}
