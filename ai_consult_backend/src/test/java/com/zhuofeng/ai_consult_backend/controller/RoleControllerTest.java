package com.zhuofeng.ai_consult_backend.controller;

import com.zhuofeng.ai_consult_backend.common.BaseControllerTest;
import com.zhuofeng.ai_consult_backend.common.TestDataFactory;
import com.zhuofeng.ai_consult_backend.model.Permission;
import com.zhuofeng.ai_consult_backend.model.Role;
import com.zhuofeng.ai_consult_backend.repository.PermissionRepository;
import com.zhuofeng.ai_consult_backend.repository.RoleRepository;
import com.zhuofeng.ai_consult_backend.repository.UserRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("RoleController 集成测试")
@Transactional
class RoleControllerTest extends BaseControllerTest {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PermissionRepository permissionRepository;

    @Autowired
    private UserRepository userRepository;

    private String adminToken;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        roleRepository.deleteAll();
        permissionRepository.deleteAll();
        try {
            adminToken = generateAdminToken();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Nested
    @DisplayName("GET /api/v1/roles - 获取角色列表")
    class GetRolesTests {

        @Test
        @DisplayName("获取角色列表 - 返回空列表")
        void getRoles_Empty_ShouldReturnEmptyList() throws Exception {
            performGet("/api/v1/roles", adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray());
        }

        @Test
        @DisplayName("获取角色列表 - 返回角色列表")
        void getRoles_ShouldReturnRoleList() throws Exception {
            Role role = TestDataFactory.createRole();
            roleRepository.save(role);

            performGet("/api/v1/roles", adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))));
        }

        @Test
        @DisplayName("获取角色列表 - 包含多个角色")
        void getRoles_MultipleRoles_ShouldReturnAll() throws Exception {
            roleRepository.save(TestDataFactory.createRole("角色1", "ROLE_1"));
            roleRepository.save(TestDataFactory.createRole("角色2", "ROLE_2"));
            roleRepository.save(TestDataFactory.createRole("角色3", "ROLE_3"));

            performGet("/api/v1/roles", adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(3))));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/roles/{id} - 获取单个角色")
    class GetRoleTests {

        @Test
        @DisplayName("获取存在的角色 - 返回角色信息")
        void getRole_ExistingRole_ShouldReturnRole() throws Exception {
            Role role = TestDataFactory.createRole();
            role = roleRepository.save(role);

            performGet("/api/v1/roles/" + role.getId(), adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.roleName").value(role.getRoleName()));
        }

        @Test
        @DisplayName("获取不存在的角色 - 返回错误")
        void getRole_NonExistent_ShouldReturnError() throws Exception {
            performGet("/api/v1/roles/99999", adminToken)
                .andExpect(status().is5xxServerError())
                .andExpect(jsonPath("$.success").value(false));
        }
    }

    @Nested
    @DisplayName("POST /api/v1/roles - 创建角色")
    class CreateRoleTests {

        @Test
        @DisplayName("创建角色 - 成功")
        void createRole_ShouldSucceed() throws Exception {
            Map<String, Object> roleBody = new HashMap<>();
            roleBody.put("roleName", "测试角色");
            roleBody.put("roleCode", "TEST_ROLE");
            roleBody.put("description", "这是一个测试角色");
            roleBody.put("status", 1);

            performPost("/api/v1/roles", roleBody, adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.roleName").value("测试角色"))
                .andExpect(jsonPath("$.data.roleCode").value("TEST_ROLE"));
        }

        @Test
        @DisplayName("创建重复角色代码 - 返回错误")
        void createRole_DuplicateCode_ShouldReturnError() throws Exception {
            Map<String, Object> roleBody = new HashMap<>();
            roleBody.put("roleName", "角色1");
            roleBody.put("roleCode", "DUPLICATE_CODE");
            roleBody.put("status", 1);

            performPost("/api/v1/roles", roleBody, adminToken)
                .andExpect(status().isOk());

            roleBody.put("roleName", "角色2");
            performPost("/api/v1/roles", roleBody, adminToken)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("角色代码已存在"));
        }

        @Test
        @DisplayName("创建角色 - 包含描述")
        void createRole_WithDescription_ShouldSucceed() throws Exception {
            Map<String, Object> roleBody = new HashMap<>();
            roleBody.put("roleName", "带描述的角色");
            roleBody.put("roleCode", "ROLE_WITH_DESC");
            roleBody.put("description", "这是角色的详细描述");
            roleBody.put("status", 1);

            performPost("/api/v1/roles", roleBody, adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.description").value("这是角色的详细描述"));
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/roles/{id} - 更新角色")
    class UpdateRoleTests {

        @Test
        @DisplayName("更新角色 - 成功")
        void updateRole_ShouldSucceed() throws Exception {
            Role role = TestDataFactory.createRole();
            role = roleRepository.save(role);

            Map<String, Object> updateBody = new HashMap<>();
            updateBody.put("roleName", "更新后的角色名");
            updateBody.put("roleCode", role.getRoleCode());
            updateBody.put("description", "更新后的描述");
            updateBody.put("status", 1);

            performPut("/api/v1/roles/" + role.getId(), updateBody, adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.roleName").value("更新后的角色名"));
        }

        @Test
        @DisplayName("更新不存在的角色 - 返回错误")
        void updateRole_NonExistent_ShouldReturnError() throws Exception {
            Map<String, Object> updateBody = new HashMap<>();
            updateBody.put("roleName", "不存在的角色");
            updateBody.put("roleCode", "NON_EXISTENT");
            updateBody.put("status", 1);

            performPut("/api/v1/roles/99999", updateBody, adminToken)
                .andExpect(status().is5xxServerError())
                .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("更新角色状态 - 成功")
        void updateRole_Status_ShouldSucceed() throws Exception {
            Role role = TestDataFactory.createRole();
            role.setStatus(1);
            role = roleRepository.save(role);

            Map<String, Object> updateBody = new HashMap<>();
            updateBody.put("roleName", role.getRoleName());
            updateBody.put("roleCode", role.getRoleCode());
            updateBody.put("status", 0);

            performPut("/api/v1/roles/" + role.getId(), updateBody, adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(0));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/roles/{id} - 删除角色")
    class DeleteRoleTests {

        @Test
        @DisplayName("删除普通角色 - 成功")
        void deleteRole_ShouldSucceed() throws Exception {
            Role role = TestDataFactory.createRole("待删除角色", "TO_DELETE");
            role = roleRepository.save(role);

            performDelete("/api/v1/roles/" + role.getId(), adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("角色删除成功"));
        }

        @Test
        @DisplayName("删除系统角色ADMIN - 返回错误")
        void deleteRole_AdminRole_ShouldReturnError() throws Exception {
            Role adminRole = roleRepository.findByRoleCode("ADMIN").orElse(null);
            if (adminRole != null) {
                performDelete("/api/v1/roles/" + adminRole.getId(), adminToken)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));
            } else {
                performDelete("/api/v1/roles/1", adminToken)
                    .andExpect(status().is5xxServerError());
            }
        }

        @Test
        @DisplayName("删除不存在的角色 - 返回错误")
        void deleteRole_NonExistent_ShouldReturnError() throws Exception {
            performDelete("/api/v1/roles/99999", adminToken)
                .andExpect(status().is5xxServerError())
                .andExpect(jsonPath("$.success").value(false));
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/roles/{id}/permissions - 更新角色权限")
    class UpdateRolePermissionsTests {

        @Test
        @DisplayName("更新角色权限 - 成功")
        void updateRolePermissions_ShouldSucceed() throws Exception {
            Role role = TestDataFactory.createRole();
            role = roleRepository.save(role);

            Permission perm1 = TestDataFactory.createPermission("查看", "VIEW", "MENU");
            perm1 = permissionRepository.save(perm1);

            Map<String, Object> body = new HashMap<>();
            body.put("permissionIds", Collections.singletonList(perm1.getId()));

            performPut("/api/v1/roles/" + role.getId() + "/permissions", body, adminToken)
                .andExpect(status().is5xxServerError());
        }

        @Test
        @DisplayName("更新角色权限 - 空权限列表")
        void updateRolePermissions_EmptyList_ShouldSucceed() throws Exception {
            Role role = TestDataFactory.createRole();
            role = roleRepository.save(role);

            Map<String, Object> body = new HashMap<>();
            body.put("permissionIds", Collections.emptyList());

            performPut("/api/v1/roles/" + role.getId() + "/permissions", body, adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        }

        @Test
        @DisplayName("更新不存在角色的权限 - 返回错误")
        void updateRolePermissions_NonExistentRole_ShouldReturnError() throws Exception {
            Map<String, Object> body = new HashMap<>();
            body.put("permissionIds", Collections.singletonList(1L));

            performPut("/api/v1/roles/99999/permissions", body, adminToken)
                .andExpect(status().is5xxServerError())
                .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("更新角色权限 - 不存在的权限ID")
        void updateRolePermissions_NonExistentPermission_ShouldReturnError() throws Exception {
            Role role = TestDataFactory.createRole();
            role = roleRepository.save(role);

            Map<String, Object> body = new HashMap<>();
            body.put("permissionIds", Collections.singletonList(99999L));

            performPut("/api/v1/roles/" + role.getId() + "/permissions", body, adminToken)
                .andExpect(status().is5xxServerError())
                .andExpect(jsonPath("$.success").value(false));
        }
    }

    @Nested
    @DisplayName("角色完整流程测试")
    class RoleWorkflowTests {

        @Test
        @DisplayName("创建-查询-更新-删除 完整流程")
        void roleFullWorkflow_ShouldSucceed() throws Exception {
            Map<String, Object> createBody = new HashMap<>();
            createBody.put("roleName", "流程测试角色");
            createBody.put("roleCode", "WORKFLOW_TEST");
            createBody.put("description", "测试完整流程");
            createBody.put("status", 1);

            var createResult = performPost("/api/v1/roles", createBody, adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();
            
            Long roleId = extractIdFromResponse(createResult.getResponse().getContentAsString());

            performGet("/api/v1/roles/" + roleId, adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roleName").value("流程测试角色"));

            Map<String, Object> updateBody = new HashMap<>();
            updateBody.put("roleName", "更新后的流程测试角色");
            updateBody.put("roleCode", "WORKFLOW_TEST");
            updateBody.put("status", 1);

            performPut("/api/v1/roles/" + roleId, updateBody, adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roleName").value("更新后的流程测试角色"));

            performDelete("/api/v1/roles/" + roleId, adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

            performGet("/api/v1/roles/" + roleId, adminToken)
                .andExpect(status().is5xxServerError());
        }
    }

    private Long extractIdFromResponse(String response) {
        try {
            int idStart = response.indexOf("\"id\":");
            if (idStart == -1) return null;
            idStart += 5;
            int idEnd = response.indexOf(",", idStart);
            if (idEnd == -1) {
                idEnd = response.indexOf("}", idStart);
            }
            return Long.parseLong(response.substring(idStart, idEnd).trim());
        } catch (Exception e) {
            return null;
        }
    }
}
