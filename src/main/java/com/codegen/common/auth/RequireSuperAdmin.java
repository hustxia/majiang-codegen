package com.codegen.common.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 仅超级管理员可访问（角色 code 为 admin/super_admin，或 role id = 1）。
 *
 * <p>用于用户/角色/菜单管理、任意 SQL 执行、模板与构建配置等高危接口；
 * 非超管的已登录用户一律返回 HTTP 403。方法上的注解覆盖类上的注解。
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireSuperAdmin {
}
