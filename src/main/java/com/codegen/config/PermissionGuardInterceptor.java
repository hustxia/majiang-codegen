package com.codegen.config;

import com.codegen.common.auth.PermitAuthenticated;
import com.codegen.common.auth.RequirePermission;
import com.codegen.common.auth.RequireSuperAdmin;
import com.codegen.common.context.UserContext;
import com.codegen.common.result.Result;
import com.codegen.common.result.ResultCode;
import com.codegen.service.PermissionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

/**
 * 服务端权限守卫：默认拒绝，显式授权。
 *
 * <p>修复 Issue #10：此前 {@link AuthContextFilter} 只验 JWT 是否有效，
 * 角色与权限码虽已加载到 {@link UserContext}，却没有任何地方强制校验，
 * 导致任意普通登录用户都能调用用户管理、角色分配、任意 DDL 等管理接口。
 * 前端 {@code v-hasPermi} 只隐藏按钮，不构成服务端防护。
 *
 * <p>判定顺序：
 * <ol>
 *   <li>非 Spring MVC 控制器（静态资源、独立 Servlet）放行，由各自入口负责；</li>
 *   <li>无登录上下文（{@code userId == null}）放行：401 由 {@link AuthContextFilter} 统一负责，
 *       同时兼容 {@code @AutoConfigureMockMvc(addFilters = false)} 的契约测试；</li>
 *   <li>超级管理员（{@link PermissionService#isSuperAdmin(Long)} 或 {@link UserContext#isSuper()}）直通；</li>
 *   <li>方法/类上的鉴权注解优先（方法覆盖类）：
 *       {@link PermitAuthenticated} 放行、{@link RequireSuperAdmin} 拒绝、
 *       {@link RequirePermission} 按权限码判定；</li>
 *   <li>无注解时按 {@link #AUTHENTICATED_PREFIXES} 显式授权清单判定，
 *       <b>未列入清单的一律 403（默认拒绝）</b>。</li>
 * </ol>
 *
 * <p>授权清单刻意只包含「普通登录用户可用的核心代码生成与自身资料」接口；
 * 用户/角色/菜单/操作日志管理、DDL 执行、模板编辑、流水线构建等高危接口均不在其中，
 * 必须由超管身份或显式权限码授权。
 */
@Component
public class PermissionGuardInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(PermissionGuardInterceptor.class);

    /**
     * 非超管默认可访问的接口前缀（显式白名单，其余一律拒绝）。
     * 前缀按「路径等于前缀或以 前缀 + / 开头」匹配，不会误伤同前缀下的其他端点，
     * 例如 /gen/db/schemas 不会放开 /gen/db/execute-ddl。
     */
    private static final List<String> AUTHENTICATED_PREFIXES = List.of(
            "/auth",
            "/language",
            "/user/theme",
            "/i18n/locales",
            "/i18n/keys",
            "/i18n/catalog",
            "/gen/table",
            "/gen/parseDdl",
            "/gen/preview",
            "/gen/download",
            "/gen/write",
            "/gen/db/schemas",
            "/gen/db/tables",
            "/gen/db/import",
            "/gen/diff",
            "/gen/self-check",
            "/gen/api-catalog",
            "/gen/relation",
            "/gen/dict",
            "/gen/ref",
            "/gen/output",
            "/gen/output-config",
            "/gen/history",
            "/gen/ledger",
            "/gen/drift",
            "/gen/verify",
            "/gen/scaffold",
            "/gen/ddl/import",
            "/gen/ai-recommend",
            "/gen/menu",
            "/gen/apply"
    );

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private PermissionService permissionService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        Long userId = UserContext.getUserId();
        if (userId == null) {
            // 未登录请求已被 AuthContextFilter 拦成 401，不会走到这里
            return true;
        }

        // 角色从库里实时加载：改完角色无需等 token 过期
        if (UserContext.isSuper() || permissionService.isSuperAdmin(userId)) {
            return true;
        }

        // 方法注解覆盖类注解，确保「类级 @RequireSuperAdmin + 方法级 @PermitAuthenticated」生效
        GuardRule rule = resolve(handlerMethod);
        switch (rule.decision()) {
            case ALLOW:
                return true;
            case SUPER_ONLY:
                deny(response, request, "仅超级管理员可执行该操作");
                return false;
            case PERMISSION:
                if (hasAnyPermission(userId, rule.perms())) {
                    return true;
                }
                deny(response, request, "缺少所需权限：" + String.join(", ", rule.perms()));
                return false;
            default:
                // 默认拒绝：只有显式列入授权清单的接口才对普通登录用户开放
                if (isAuthenticatedAllowed(request)) {
                    return true;
                }
                deny(response, request, "无权限执行该操作");
                return false;
        }
    }

    private enum Decision { ALLOW, SUPER_ONLY, PERMISSION, DEFAULT }

    private record GuardRule(Decision decision, String[] perms) {
    }

    private GuardRule resolve(HandlerMethod hm) {
        // 方法上有任一鉴权注解时只看方法，不再回退到类注解
        if (hasAuthAnnotation(hm.getMethod())) {
            return ruleOf(hm.getMethod());
        }
        return ruleOf(hm.getBeanType());
    }

    private boolean hasAuthAnnotation(java.lang.reflect.AnnotatedElement element) {
        return AnnotatedElementUtils.hasAnnotation(element, RequirePermission.class)
                || AnnotatedElementUtils.hasAnnotation(element, RequireSuperAdmin.class)
                || AnnotatedElementUtils.hasAnnotation(element, PermitAuthenticated.class);
    }

    private GuardRule ruleOf(java.lang.reflect.AnnotatedElement element) {
        if (AnnotatedElementUtils.hasAnnotation(element, PermitAuthenticated.class)) {
            return new GuardRule(Decision.ALLOW, null);
        }
        if (AnnotatedElementUtils.hasAnnotation(element, RequireSuperAdmin.class)) {
            return new GuardRule(Decision.SUPER_ONLY, null);
        }
        RequirePermission rp = AnnotatedElementUtils.findMergedAnnotation(element, RequirePermission.class);
        if (rp != null) {
            return new GuardRule(Decision.PERMISSION, rp.value());
        }
        return new GuardRule(Decision.DEFAULT, null);
    }

    private boolean hasAnyPermission(Long userId, String[] required) {
        Set<String> owned;
        try {
            owned = permissionService.permissionsOf(userId);
        } catch (Exception e) {
            log.warn("校验用户 {} 权限码失败，按最小权限拒绝：{}", userId, e.getMessage());
            return false;
        }
        if (owned == null || owned.isEmpty()) {
            return false;
        }
        if (owned.contains(PermissionService.WILDCARD)) {
            return true;
        }
        for (String perm : required) {
            if (owned.contains(perm)) {
                return true;
            }
        }
        return false;
    }

    private boolean isAuthenticatedAllowed(HttpServletRequest request) {
        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (StringUtils.hasText(contextPath) && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }
        for (String prefix : AUTHENTICATED_PREFIXES) {
            if (path.equals(prefix) || path.startsWith(prefix + "/")) {
                return true;
            }
        }
        return false;
    }

    private void deny(HttpServletResponse response, HttpServletRequest request, String msg) throws IOException {
        log.warn("拒绝越权访问：userId={}, method={}, uri={}", UserContext.getUserId(),
                request.getMethod(), request.getRequestURI());
        writeStatus(response, HttpServletResponse.SC_FORBIDDEN, msg);
    }

    private void writeStatus(HttpServletResponse response, int status, String msg) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        int code = status == HttpServletResponse.SC_UNAUTHORIZED
                ? ResultCode.UNAUTHORIZED.getCode() : ResultCode.FORBIDDEN.getCode();
        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(code, msg)));
    }
}
