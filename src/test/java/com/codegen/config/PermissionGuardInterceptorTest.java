package com.codegen.config;

import com.codegen.common.context.UserContext;
import com.codegen.common.exception.GlobalExceptionHandler;
import com.codegen.controller.GenController;
import com.codegen.controller.SysMenuController;
import com.codegen.controller.SysOperLogController;
import com.codegen.controller.SysRoleController;
import com.codegen.controller.SysRoleMenuController;
import com.codegen.controller.SysUserController;
import com.codegen.controller.SysUserRoleController;
import com.codegen.service.GenDdlService;
import com.codegen.service.PermissionService;
import com.codegen.service.SysUserService;
import com.codegen.vo.GenDdlExecuteVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Issue #10 回归测试：普通登录用户 token 调用管理接口必须返回真实 HTTP 403。
 *
 * <p>用 standalone MockMvc 挂载真实的 {@link PermissionGuardInterceptor} 与控制器注解，
 * 覆盖「自助提权」「重置 admin 密码」「任意 SQL」三条可利用路径，同时验证
 * 普通用户的正常代码生成能力不被误伤、超管不受影响。
 */
@ExtendWith(MockitoExtension.class)
class PermissionGuardInterceptorTest {

    private static final Long NORMAL_USER_ID = 2L;
    private static final Long ADMIN_USER_ID = 1L;

    @Mock SysUserService userService;
    @Mock GenDdlService genDdlService;
    @Mock PermissionService permissionService;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        PermissionGuardInterceptor guard = new PermissionGuardInterceptor();
        ReflectionTestUtils.setField(guard, "permissionService", permissionService);

        SysUserController userController = new SysUserController();
        ReflectionTestUtils.setField(userController, "userService", userService);
        GenController genController = new GenController();
        ReflectionTestUtils.setField(genController, "genDdlService", genDdlService);

        mvc = MockMvcBuilders.standaloneSetup(
                        userController, genController,
                        new SysRoleController(), new SysRoleMenuController(),
                        new SysUserRoleController(), new SysMenuController(),
                        new SysOperLogController())
                .addInterceptors(guard)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        loginAsNormalUser();
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    private void loginAsNormalUser() {
        UserContext.setUserId(NORMAL_USER_ID);
        UserContext.setUsername("normal");
        UserContext.setRoles(List.of("user"));
        lenient().when(permissionService.isSuperAdmin(NORMAL_USER_ID)).thenReturn(false);
        lenient().when(permissionService.permissionsOf(NORMAL_USER_ID)).thenReturn(Set.of());
    }

    private void loginAsAdmin() {
        UserContext.clear();
        UserContext.setUserId(ADMIN_USER_ID);
        UserContext.setUsername("admin");
        UserContext.setRoles(List.of("admin"));
        lenient().when(permissionService.isSuperAdmin(ADMIN_USER_ID)).thenReturn(true);
    }

    @Test
    @DisplayName("路径1：普通用户自助赋予 admin 角色 → 403")
    void normalUserCannotAssignRolesToSelf() throws Exception {
        mvc.perform(post("/user/{userId}/roles", NORMAL_USER_ID)
                        .contentType("application/json")
                        .content("[1]"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
        verify(userService, never()).assignRoles(any(), any());
    }

    @Test
    @DisplayName("路径2：普通用户重置 admin 密码 / 增删改查用户 → 403")
    void normalUserCannotResetAdminPasswordOrManageUsers() throws Exception {
        String body = "{\"id\":1,\"password\":\"hacked\"}";
        mvc.perform(put("/user").contentType("application/json").content(body))
                .andExpect(status().isForbidden());
        mvc.perform(post("/user").contentType("application/json").content(body))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/user/1"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/user/page").contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/user/1"))
                .andExpect(status().isForbidden());
        verify(userService, never()).updateUser(any());
        verify(userService, never()).saveUser(any());
        verify(userService, never()).deleteUser(any());
    }

    @Test
    @DisplayName("路径3：普通用户对平台库执行任意 SQL → 403")
    void normalUserCannotExecuteArbitrarySql() throws Exception {
        String body = "{\"schema\":\"gen_platform\",\"allowDestructive\":false,"
                + "\"ddl\":\"UPDATE sys_user SET password='x' WHERE id=1\"}";
        mvc.perform(post("/gen/db/execute-ddl").contentType("application/json").content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
        verify(genDdlService, never()).execute(any());
    }

    @Test
    @DisplayName("角色/菜单/关联/操作日志等管理接口对普通用户默认拒绝")
    void adminEndpointsDeniedByDefault() throws Exception {
        mvc.perform(post("/role").contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/role-menu").contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/user-role").contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/menu").contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/oper-log/page").contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("普通用户仍可访问自己的主题/改密入口与核心代码生成接口")
    void normalUserKeepsLegitimateAccess() throws Exception {
        when(userService.saveTheme(NORMAL_USER_ID, "blue-light-rounded")).thenReturn("blue-light-rounded");
        mvc.perform(put("/user/theme").contentType("application/json")
                        .content("{\"themeId\":\"blue-light-rounded\"}"))
                .andExpect(status().isOk());
        mvc.perform(put("/user/password").contentType("application/json")
                        .content("{\"oldPassword\":\"old\",\"newPassword\":\"new\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/gen/table/page").contentType("application/json").content("{}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("超级管理员可正常调用管理接口与 DDL 执行")
    void superAdminStillAllowed() throws Exception {
        loginAsAdmin();
        when(genDdlService.execute(any())).thenReturn(new GenDdlExecuteVO());

        mvc.perform(post("/user/{userId}/roles", NORMAL_USER_ID)
                        .contentType("application/json").content("[2]"))
                .andExpect(status().isOk());
        mvc.perform(post("/gen/db/execute-ddl").contentType("application/json")
                        .content("{\"schema\":\"gen_demo\",\"ddl\":\"CREATE TABLE t (id bigint)\"}"))
                .andExpect(status().isOk());
        verify(userService).assignRoles(NORMAL_USER_ID, List.of(2L));
    }
}
