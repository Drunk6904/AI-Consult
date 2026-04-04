package com.zhuofeng.ai_consult_backend.controller;

import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.service.AuthService;
import com.zhuofeng.ai_consult_backend.service.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    private final JwtService jwtService;

    public AuthController(AuthService authService, JwtService jwtService) {
        this.authService = authService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> request) {
        try {
            String username = request.get("username");
            String email = request.get("email");
            String password = request.get("password");

            if (username == null || email == null || password == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Missing required fields"));
            }

            User user = authService.register(username, email, password);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "id", user.getId(),
                    "username", user.getUsername(),
                    "email", user.getEmail()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> request) {
        try {
            String username = request.get("username");
            String password = request.get("password");

            if (username == null || password == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Missing required fields"));
            }

            User user = authService.login(username, password);
            String token = jwtService.generateToken(user);

            // 提取角色和权限
            java.util.List<String> roles = jwtService.extractRoles(token);
            java.util.Set<String> permissions = jwtService.extractPermissions(token);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "token", token,
                    "user", Map.of(
                            "id", user.getId(),
                            "username", user.getUsername(),
                            "email", user.getEmail(),
                            "roles", roles,
                            "permissions", permissions)));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated() ||
                    "anonymousUser".equals(authentication.getPrincipal())) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "未登录"));
            }

            // 从认证对象中获取用户名
            String username;
            Object principal = authentication.getPrincipal();

            if (principal instanceof User) {
                // 如果是 User 实体
                User user = (User) principal;
                username = user.getUsername();
            } else if (principal instanceof org.springframework.security.core.userdetails.User) {
                // 如果是 Spring Security 的 UserDetails
                username = ((org.springframework.security.core.userdetails.User) principal).getUsername();
            } else {
                username = principal.toString();
            }

            // 从数据库重新加载用户信息
            com.zhuofeng.ai_consult_backend.model.User user = authService.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("User not found: " + username));

            // 提取角色和权限（添加 null 检查）
            java.util.List<Map<String, String>> roles = new java.util.ArrayList<>();
            java.util.List<Map<String, String>> permissions = new java.util.ArrayList<>();

            if (user.getRoles() != null) {
                roles = user.getRoles().stream()
                        .map(role -> Map.of("code", role.getRoleCode(), "name", role.getRoleName()))
                        .toList();

                permissions = user.getRoles().stream()
                        .flatMap(role -> role.getPermissions().stream())
                        .map(permission -> Map.of("code", permission.getPermissionCode(), "name",
                                permission.getPermissionName()))
                        .distinct()
                        .toList();
            }

            return ResponseEntity.ok(Map.of(
                    "id", user.getId(),
                    "username", user.getUsername(),
                    "email", user.getEmail(),
                    "phone", user.getPhone() != null ? user.getPhone() : "",
                    "avatar", user.getAvatar() != null ? user.getAvatar() : "",
                    "roles", roles,
                    "permissions", permissions));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout() {
        // JWT 是无状态的，只需要前端清除 token 即可
        return ResponseEntity.ok(Map.of("success", true, "message", "退出登录成功"));
    }
}
