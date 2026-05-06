package com.zhuofeng.ai_consult_backend.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.model.Role;
import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.repository.RoleRepository;
import com.zhuofeng.ai_consult_backend.repository.UserRepository;
import com.zhuofeng.ai_consult_backend.service.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Collections;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class BaseControllerTest extends BaseTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected JwtService jwtService;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected RoleRepository roleRepository;

    @Override
    public void init() {
    }

    protected ResultActions performGet(String url) throws Exception {
        return mockMvc.perform(get(url));
    }

    protected ResultActions performGet(String url, String token) throws Exception {
        return mockMvc.perform(get(url).header("Authorization", "Bearer " + token));
    }

    protected ResultActions performPost(String url, Object body) throws Exception {
        return mockMvc.perform(post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    protected ResultActions performPost(String url, Object body, String token) throws Exception {
        return mockMvc.perform(post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body))
                .header("Authorization", "Bearer " + token));
    }

    protected ResultActions performPut(String url, Object body, String token) throws Exception {
        return mockMvc.perform(put(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body))
                .header("Authorization", "Bearer " + token));
    }

    protected ResultActions performDelete(String url, String token) throws Exception {
        return mockMvc.perform(delete(url)
                .header("Authorization", "Bearer " + token));
    }

    protected String generateToken(User user) {
        return jwtService.generateToken(user);
    }

    protected String generateAdminToken() throws Exception {
        Role adminRole = roleRepository.findByRoleCode("ADMIN")
                .orElseGet(() -> {
                    Role role = TestDataFactory.createAdminRole();
                    role.setRoleCode("ADMIN");
                    return roleRepository.save(role);
                });

        User adminUser = TestDataFactory.createAdminUser();
        adminUser.setPassword(TestUtils.getPasswordEncoder().encode("password123"));
        adminUser.setRoles(Collections.singleton(adminRole));
        adminUser = userRepository.save(adminUser);

        return jwtService.generateToken(adminUser);
    }

    protected String generateUserToken() throws Exception {
        User user = TestDataFactory.createUser();
        user.setPassword(TestUtils.getPasswordEncoder().encode("password123"));
        user = userRepository.save(user);
        return jwtService.generateToken(user);
    }

    protected String generateTokenForRole(String roleCode) throws Exception {
        Role role = TestDataFactory.createRole("Test Role", roleCode);
        role = roleRepository.save(role);

        User user = TestDataFactory.createUser("testuser_" + roleCode, "test_" + roleCode + "@example.com");
        user.setPassword(TestUtils.getPasswordEncoder().encode("password123"));
        user.setRoles(Collections.singleton(role));
        user = userRepository.save(user);

        return jwtService.generateToken(user);
    }

    protected void cleanupDatabase() {
        userRepository.deleteAll();
        roleRepository.deleteAll();
    }
}
