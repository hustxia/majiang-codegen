package com.codegen.service.impl;

import com.codegen.common.context.UserContext;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.GenDdlExecuteDTO;
import com.codegen.dto.SysUserSaveDTO;
import com.codegen.service.PermissionService;
import com.codegen.service.SysUserRoleService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/**
 * Issue #10 服务层纵深防御回归测试：即使绕过 HTTP 权限拦截器直接调 Service，
 * 普通用户也不能提权/改他人密码，DDL 执行器也不能执行 DML 或触碰平台 sys_* 表。
 */
@ExtendWith(MockitoExtension.class)
class AccessControlServiceTest {

    @InjectMocks SysUserServiceImpl userService;
    @InjectMocks GenDdlServiceImpl ddlService;

    @Mock PermissionService permissionService;
    @Mock SysUserRoleService userRoleService;
    @Mock JdbcTemplate jdbcTemplate;
    @Mock BCryptPasswordEncoder passwordEncoder;

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    private void loginAs(Long userId, boolean superAdmin) {
        UserContext.setUserId(userId);
        UserContext.setRoles(superAdmin ? List.of("admin") : List.of("user"));
        lenient().when(permissionService.isSuperAdmin(userId)).thenReturn(superAdmin);
    }

    private void platformSchemaIs(String schema) {
        lenient().when(jdbcTemplate.execute(any(ConnectionCallback.class))).thenReturn(schema);
    }

    private GenDdlExecuteDTO ddl(String schema, String sql) {
        GenDdlExecuteDTO dto = new GenDdlExecuteDTO();
        dto.setSchema(schema);
        dto.setDdl(sql);
        return dto;
    }

    @Test
    @DisplayName("普通用户直接调 assignRoles → 403")
    void normalUserCannotAssignRolesAtServiceLayer() {
        loginAs(2L, false);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> userService.assignRoles(2L, List.of(1L)));
        assertEquals(403, ex.getCode());
    }

    @Test
    @DisplayName("普通用户直接调 updateUser / deleteUser → 403")
    void normalUserCannotUpdateOrDeleteAtServiceLayer() {
        loginAs(2L, false);
        SysUserSaveDTO dto = new SysUserSaveDTO();
        dto.setId(1L);
        dto.setPassword("hacked");
        assertEquals(403, assertThrows(BusinessException.class,
                () -> userService.updateUser(dto)).getCode());
        assertEquals(403, assertThrows(BusinessException.class,
                () -> userService.deleteUser(1L)).getCode());
    }

    @Test
    @DisplayName("超管不得修改自己的角色（防止父账号自降权或被锁死）")
    void superAdminCannotModifyOwnRoles() {
        loginAs(1L, true);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> userService.assignRoles(1L, List.of(1L)));
        assertEquals(403, ex.getCode());
    }

    @Test
    @DisplayName("普通用户直接调 DDL 执行器 → 403")
    void normalUserCannotExecuteDdlAtServiceLayer() {
        loginAs(2L, false);
        platformSchemaIs("gen_platform");
        BusinessException ex = assertThrows(BusinessException.class,
                () -> ddlService.execute(ddl("gen_demo", "UPDATE sys_user SET password='x' WHERE id=1")));
        assertEquals(403, ex.getCode());
    }

    @Test
    @DisplayName("超管也不能借 DDL 入口执行 DML / GRANT / 系统表操作")
    void ddlEntryRefusesDmlAndPlatformTablesEvenForSuperAdmin() {
        loginAs(1L, true);
        platformSchemaIs("gen_platform");
        assertEquals(403, assertThrows(BusinessException.class,
                () -> ddlService.execute(ddl("gen_demo",
                        "UPDATE sys_user SET password='x' WHERE id=1"))).getCode());
        assertEquals(403, assertThrows(BusinessException.class,
                () -> ddlService.execute(ddl("gen_demo",
                        "GRANT ALL PRIVILEGES ON *.* TO 'evil'@'%'"))).getCode());
        assertEquals(403, assertThrows(BusinessException.class,
                () -> ddlService.execute(ddl("gen_demo",
                        "CREATE TABLE sys_evil (id bigint)"))).getCode());
    }

    @Test
    @DisplayName("DDL 入口不得把平台库作为目标库")
    void ddlEntryRefusesPlatformSchema() {
        loginAs(1L, true);
        platformSchemaIs("gen_platform");
        BusinessException ex = assertThrows(BusinessException.class,
                () -> ddlService.execute(ddl("gen_platform", "CREATE TABLE t (id bigint)")));
        assertEquals(403, ex.getCode());
    }

    @Test
    @DisplayName("普通用户不得绕过 MVC 拦截器通过 MCP 触发构建工具")
    void normalUserCannotCallMcpTools() {
        loginAs(2L, false);
        GenMcpServiceImpl mcp = new GenMcpServiceImpl(null, null, null, null, null);
        ReflectionTestUtils.setField(mcp, "permissionService", permissionService);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> mcp.call("codegen_pipeline_run", Map.of("pipelineId", 1)));
        assertEquals(403, ex.getCode());
    }
}
