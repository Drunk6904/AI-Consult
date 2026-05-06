package com.zhuofeng.ai_consult_backend.controller;

import com.zhuofeng.ai_consult_backend.common.BaseControllerTest;
import com.zhuofeng.ai_consult_backend.common.TestDataFactory;
import com.zhuofeng.ai_consult_backend.model.Role;
import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.repository.UserRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;

import java.util.*;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("UserController 集成测试")
class UserControllerTest extends BaseControllerTest {

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        cleanupDatabase();
    }

    @Nested
    @DisplayName("GET /api/v1/users - 分页查询用户")
    class GetUsersTests {

        @Test
        @DisplayName("无权限访问 - 返回403")
        void getUsers_NoAuth_ShouldReturn403() throws Exception {
            performGet("/api/v1/users")
                .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("普通用户访问 - 返回500")
        void getUsers_UserRole_ShouldReturn500() throws Exception {
            String token = generateUserToken();

            performGet("/api/v1/users", token)
                .andExpect(status().is5xxServerError());
        }

        @Test
        @DisplayName("管理员访问 - 返回用户列表")
        void getUsers_AdminRole_ShouldReturnUserList() throws Exception {
            String token = generateAdminToken();

            performGet("/api/v1/users", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.content").isArray());
        }

        @Test
        @DisplayName("带关键词搜索 - 返回匹配用户")
        void getUsers_WithKeyword_ShouldReturnMatchingUsers() throws Exception {
            String token = generateAdminToken();

            Map<String, Object> userBody = new HashMap<>();
            userBody.put("username", "testsearch");
            userBody.put("email", "search@example.com");
            userBody.put("password", "password123");
            performPost("/api/v1/users", userBody, token);

            performGet("/api/v1/users?keyword=testsearch", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(1))));
        }

        @Test
        @DisplayName("带状态筛选 - 返回指定状态用户")
        void getUsers_WithStatus_ShouldReturnFilteredUsers() throws Exception {
            String token = generateAdminToken();

            performGet("/api/v1/users?status=1", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        }

        @Test
        @DisplayName("分页参数 - 返回正确分页信息")
        void getUsers_WithPaging_ShouldReturnPagedResult() throws Exception {
            String token = generateAdminToken();

            performGet("/api/v1/users?page=1&size=5", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(5));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/users/{id} - 获取单个用户")
    class GetUserTests {

        @Test
        @DisplayName("无权限访问 - 返回403")
        void getUser_NoAuth_ShouldReturn403() throws Exception {
            performGet("/api/v1/users/1")
                .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("管理员获取用户 - 返回用户信息")
        void getUser_AdminRole_ShouldReturnUser() throws Exception {
            String token = generateAdminToken();

            Map<String, Object> userBody = new HashMap<>();
            userBody.put("username", "testuser");
            userBody.put("email", "test@example.com");
            userBody.put("password", "password123");

            MvcResult result = performPost("/api/v1/users", userBody, token)
                .andExpect(status().isOk())
                .andReturn();
            
            String response = result.getResponse().getContentAsString();
            Long userId = extractUserIdFromResponse(response);

            performGet("/api/v1/users/" + userId, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("testuser"));
        }

        @Test
        @DisplayName("获取不存在用户 - 返回错误")
        void getUser_NonExistent_ShouldReturnError() throws Exception {
            String token = generateAdminToken();

            performGet("/api/v1/users/99999", token)
                .andExpect(status().is5xxServerError());
        }
    }

    @Nested
    @DisplayName("POST /api/v1/users - 创建用户")
    class CreateUserTests {

        @Test
        @DisplayName("无权限访问 - 返回403")
        void createUser_NoAuth_ShouldReturn403() throws Exception {
            Map<String, Object> userBody = new HashMap<>();
            userBody.put("username", "newuser");
            userBody.put("email", "new@example.com");
            userBody.put("password", "password123");

            performPost("/api/v1/users", userBody)
                .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("管理员创建用户 - 成功")
        void createUser_AdminRole_ShouldCreateUser() throws Exception {
            String token = generateAdminToken();

            Map<String, Object> userBody = new HashMap<>();
            userBody.put("username", "newuser");
            userBody.put("email", "new@example.com");
            userBody.put("password", "password123");

            performPost("/api/v1/users", userBody, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("newuser"));
        }

        @Test
        @DisplayName("创建重复用户名 - 返回错误")
        void createUser_DuplicateUsername_ShouldReturnError() throws Exception {
            String token = generateAdminToken();

            Map<String, Object> userBody = new HashMap<>();
            userBody.put("username", "duplicateuser");
            userBody.put("email", "dup1@example.com");
            userBody.put("password", "password123");

            performPost("/api/v1/users", userBody, token)
                .andExpect(status().isOk());

            userBody.put("email", "dup2@example.com");
            performPost("/api/v1/users", userBody, token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
        }

        @Test
        @DisplayName("创建用户带角色 - 成功")
        void createUser_WithRoles_ShouldCreateUserWithRoles() throws Exception {
            String token = generateAdminToken();

            Role role = TestDataFactory.createUserRole();
            role = roleRepository.save(role);

            Map<String, Object> userBody = new HashMap<>();
            userBody.put("username", "userwithrole");
            userBody.put("email", "role@example.com");
            userBody.put("password", "password123");
            userBody.put("roleIds", Collections.singletonList(role.getId().intValue()));

            performPost("/api/v1/users", userBody, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/users/{id} - 更新用户")
    class UpdateUserTests {

        @Test
        @DisplayName("无权限访问 - 返回403")
        void updateUser_NoAuth_ShouldReturn403() throws Exception {
            Map<String, Object> userBody = new HashMap<>();
            userBody.put("username", "updateduser");

            performPut("/api/v1/users/1", userBody, null)
                .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("管理员更新用户 - 成功")
        void updateUser_AdminRole_ShouldUpdateUser() throws Exception {
            String token = generateAdminToken();

            Map<String, Object> createBody = new HashMap<>();
            createBody.put("username", "tobeupdated");
            createBody.put("email", "update@example.com");
            createBody.put("password", "password123");

            MvcResult result = performPost("/api/v1/users", createBody, token)
                .andExpect(status().isOk())
                .andReturn();
            
            Long userId = extractUserIdFromResponse(result.getResponse().getContentAsString());

            Map<String, Object> updateBody = new HashMap<>();
            updateBody.put("username", "updateduser");
            updateBody.put("email", "updated@example.com");

            performPut("/api/v1/users/" + userId, updateBody, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("updateduser"));
        }

        @Test
        @DisplayName("更新用户密码 - 成功")
        void updateUser_WithPassword_ShouldUpdatePassword() throws Exception {
            String token = generateAdminToken();

            Map<String, Object> createBody = new HashMap<>();
            createBody.put("username", "pwduser");
            createBody.put("email", "pwd@example.com");
            createBody.put("password", "password123");

            MvcResult result = performPost("/api/v1/users", createBody, token)
                .andExpect(status().isOk())
                .andReturn();
            
            Long userId = extractUserIdFromResponse(result.getResponse().getContentAsString());

            Map<String, Object> updateBody = new HashMap<>();
            updateBody.put("username", "pwduser");
            updateBody.put("email", "pwd@example.com");
            updateBody.put("password", "newpassword123");

            performPut("/api/v1/users/" + userId, updateBody, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/users/{id} - 删除用户")
    class DeleteUserTests {

        @Test
        @DisplayName("无权限访问 - 返回403")
        void deleteUser_NoAuth_ShouldReturn403() throws Exception {
            performDelete("/api/v1/users/1", null)
                .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("管理员删除用户 - 成功")
        void deleteUser_AdminRole_ShouldDeleteUser() throws Exception {
            String token = generateAdminToken();

            Map<String, Object> createBody = new HashMap<>();
            createBody.put("username", "tobedeleted");
            createBody.put("email", "delete@example.com");
            createBody.put("password", "password123");

            MvcResult result = performPost("/api/v1/users", createBody, token)
                .andExpect(status().isOk())
                .andReturn();
            
            Long userId = extractUserIdFromResponse(result.getResponse().getContentAsString());

            performDelete("/api/v1/users/" + userId, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/users/{id}/status - 更新用户状态")
    class UpdateStatusTests {

        @Test
        @DisplayName("无权限访问 - 返回403")
        void updateStatus_NoAuth_ShouldReturn403() throws Exception {
            Map<String, Object> body = new HashMap<>();
            body.put("status", 0);

            performPut("/api/v1/users/1/status", body, null)
                .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("管理员禁用用户 - 成功")
        void updateStatus_DisableUser_ShouldSucceed() throws Exception {
            String token = generateAdminToken();

            Map<String, Object> createBody = new HashMap<>();
            createBody.put("username", "statustest");
            createBody.put("email", "status@example.com");
            createBody.put("password", "password123");

            MvcResult result = performPost("/api/v1/users", createBody, token)
                .andExpect(status().isOk())
                .andReturn();
            
            Long userId = extractUserIdFromResponse(result.getResponse().getContentAsString());

            Map<String, Object> statusBody = new HashMap<>();
            statusBody.put("status", 0);

            performPut("/api/v1/users/" + userId + "/status", statusBody, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(0));
        }

        @Test
        @DisplayName("管理员启用用户 - 成功")
        void updateStatus_EnableUser_ShouldSucceed() throws Exception {
            String token = generateAdminToken();

            Map<String, Object> createBody = new HashMap<>();
            createBody.put("username", "enabletest");
            createBody.put("email", "enable@example.com");
            createBody.put("password", "password123");

            MvcResult result = performPost("/api/v1/users", createBody, token)
                .andExpect(status().isOk())
                .andReturn();
            
            Long userId = extractUserIdFromResponse(result.getResponse().getContentAsString());

            Map<String, Object> statusBody = new HashMap<>();
            statusBody.put("status", 1);

            performPut("/api/v1/users/" + userId + "/status", statusBody, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(1));
        }
    }

    @Nested
    @DisplayName("POST /api/v1/users/{id}/roles - 分配角色")
    class AssignRolesTests {

        @Test
        @DisplayName("无权限访问 - 返回403")
        void assignRoles_NoAuth_ShouldReturn403() throws Exception {
            Map<String, Object> body = new HashMap<>();
            body.put("roleIds", Collections.singletonList(1));

            performPost("/api/v1/users/1/roles", body, null)
                .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("管理员分配角色 - 成功")
        void assignRoles_AdminRole_ShouldSucceed() throws Exception {
            String token = generateAdminToken();

            Role role = TestDataFactory.createUserRole();
            role = roleRepository.save(role);

            Map<String, Object> createBody = new HashMap<>();
            createBody.put("username", "roletest");
            createBody.put("email", "role@example.com");
            createBody.put("password", "password123");

            MvcResult result = performPost("/api/v1/users", createBody, token)
                .andExpect(status().isOk())
                .andReturn();
            
            Long userId = extractUserIdFromResponse(result.getResponse().getContentAsString());

            Map<String, Object> rolesBody = new HashMap<>();
            rolesBody.put("roleIds", Collections.singletonList(role.getId().intValue()));

            performPost("/api/v1/users/" + userId + "/roles", rolesBody, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/users/profile - 获取当前用户信息")
    class GetCurrentUserProfileTests {

        @Test
        @DisplayName("无权限访问 - 返回403")
        void getCurrentUserProfile_NoAuth_ShouldReturn403() throws Exception {
            performGet("/api/v1/users/profile")
                .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("已登录用户获取信息 - 成功")
        void getCurrentUserProfile_WithAuth_ShouldReturnProfile() throws Exception {
            String token = generateUserToken();

            performGet("/api/v1/users/profile", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/users/{id}/profile - 更新用户画像")
    class UpdateUserProfileTests {

        @Test
        @DisplayName("更新用户画像 - 成功")
        void updateUserProfile_ShouldSucceed() throws Exception {
            String token = generateUserToken();
            User user = userRepository.findAll().get(0);

            Map<String, Object> body = new HashMap<>();
            body.put("profile", "{\"interests\":[\"技术\",\"编程\"]}");

            performPut("/api/v1/users/" + user.getId() + "/profile", body, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/users/search - 搜索用户")
    class SearchUsersTests {

        @Test
        @DisplayName("搜索用户 - 返回匹配结果")
        void searchUsers_ShouldReturnMatchingUsers() throws Exception {
            String token = generateAdminToken();

            Map<String, Object> createBody = new HashMap<>();
            createBody.put("username", "searchtest");
            createBody.put("email", "search@example.com");
            createBody.put("password", "password123");
            performPost("/api/v1/users", createBody, token);

            performGet("/api/v1/users/search?keyword=search", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))));
        }

        @Test
        @DisplayName("空关键词搜索 - 返回所有用户")
        void searchUsers_EmptyKeyword_ShouldReturnAllUsers() throws Exception {
            String token = generateUserToken();

            performGet("/api/v1/users/search", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        }
    }

    private Long extractUserIdFromResponse(String response) {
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
