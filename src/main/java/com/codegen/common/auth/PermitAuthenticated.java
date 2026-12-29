package com.codegen.common.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 显式放行任意已登录用户（仅要求认证，不要求特定权限码）。
 *
 * <p>用于「当前登录用户自己的资料」等本就只作用于本人的接口，
 * 以及默认拒绝策略下确认对普通用户开放的业务接口。
 * 注意：注解不绕过登录校验，未登录仍由 AuthContextFilter 返回 401。
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface PermitAuthenticated {
}
