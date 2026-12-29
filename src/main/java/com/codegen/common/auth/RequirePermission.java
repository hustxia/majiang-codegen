package com.codegen.common.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 服务端权限码校验（默认拒绝）。
 *
 * <p>超级管理员直通；其余登录用户必须持有 {@link #value()} 中任一权限码，
 * 或拥有通配权限码 {@code *:*:*}。多个码之间为「任一命中」语义。
 *
 * <p>标注在 Controller 类上时作用于全部方法；方法上的注解覆盖类上的注解。
 * 未标注任何鉴权注解的接口由 {@code PermissionGuardInterceptor} 按默认拒绝策略处理。
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {

    /**
     * 允许访问的权限码，与 sys_menu.perms 一致。
     */
    String[] value();
}
