package com.zhuofeng.ai_consult_backend.controller;

import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.repository.ChatSessionRepository;
import com.zhuofeng.ai_consult_backend.repository.TransferRecordRepository;
import com.zhuofeng.ai_consult_backend.service.JwtService;
import com.zhuofeng.ai_consult_backend.service.UserService;
import com.zhuofeng.ai_consult_backend.vo.ApiResponse;
import com.zhuofeng.ai_consult_backend.vo.PageResult;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final UserService userService;
    private final JwtService jwtService;
    private final ChatSessionRepository chatSessionRepository;
    private final TransferRecordRepository transferRecordRepository;

    public UserController(UserService userService, JwtService jwtService,
            ChatSessionRepository chatSessionRepository,
            TransferRecordRepository transferRecordRepository) {
        this.userService = userService;
        this.jwtService = jwtService;
        this.chatSessionRepository = chatSessionRepository;
        this.transferRecordRepository = transferRecordRepository;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<PageResult<User>>> getUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        PageResult<User> result = userService.searchUsersPaged(keyword, status, page, size);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<User>> getUser(@PathVariable Long id) {
        User user = userService.findById(id)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
        return ResponseEntity.ok(ApiResponse.success(user));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<User>> createUser(@RequestBody Map<String, Object> requestBody) {
        User user = new User();
        user.setUsername((String) requestBody.get("username"));
        user.setEmail((String) requestBody.get("email"));
        user.setPhone((String) requestBody.get("phone"));
        user.setPassword((String) requestBody.get("password"));
        user.setStatus(1);

        if (userService.findByUsername(user.getUsername()).isPresent()) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("用户名已存在"));
        }

        Set<Long> roleIds = null;
        if (requestBody.get("roleIds") != null) {
            @SuppressWarnings("unchecked")
            List<Integer> ids = (List<Integer>) requestBody.get("roleIds");
            roleIds = ids.stream().map(Long::valueOf).collect(Collectors.toSet());
        }

        User savedUser = userService.createUser(user, roleIds);
        return ResponseEntity.ok(ApiResponse.success(savedUser));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<User>> updateUser(@PathVariable Long id,
            @RequestBody Map<String, Object> requestBody) {
        User user = new User();
        user.setUsername((String) requestBody.get("username"));
        user.setEmail((String) requestBody.get("email"));
        user.setPhone((String) requestBody.get("phone"));
        user.setAvatar((String) requestBody.get("avatar"));

        String password = (String) requestBody.get("password");
        if (password != null && !password.isEmpty()) {
            user.setPassword(password);
        }

        Set<Long> roleIds = null;
        if (requestBody.get("roleIds") != null) {
            @SuppressWarnings("unchecked")
            List<Integer> ids = (List<Integer>) requestBody.get("roleIds");
            roleIds = ids.stream().map(Long::valueOf).collect(Collectors.toSet());
        }

        User updatedUser = userService.updateUser(id, user, roleIds);
        return ResponseEntity.ok(ApiResponse.success(updatedUser));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable Long id) {
        userService.deleteById(id);
        return ResponseEntity.ok(ApiResponse.success("用户删除成功", null));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<User>> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Object> requestBody) {
        Integer status = (Integer) requestBody.get("status");
        User user = userService.updateStatus(id, status);
        return ResponseEntity.ok(ApiResponse.success(user));
    }

    @PostMapping("/{id}/roles")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<User>> assignRoles(
            @PathVariable Long id,
            @RequestBody Map<String, Object> requestBody) {
        @SuppressWarnings("unchecked")
        List<Integer> roleIds = (List<Integer>) requestBody.get("roleIds");
        Set<Long> roleIdsLong = roleIds.stream().map(Long::valueOf).collect(Collectors.toSet());

        User user = userService.assignRoles(id, roleIdsLong);
        return ResponseEntity.ok(ApiResponse.success(user));
    }

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getCurrentUserProfile() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() ||
                "anonymousUser".equals(authentication.getPrincipal())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.unauthorized("未登录"));
        }

        String username;
        Object principal = authentication.getPrincipal();

        if (principal instanceof User) {
            User user = (User) principal;
            username = user.getUsername();
        } else if (principal instanceof org.springframework.security.core.userdetails.User) {
            username = ((org.springframework.security.core.userdetails.User) principal).getUsername();
        } else {
            username = principal.toString();
        }

        User user = userService.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        Map<String, Object> data = new HashMap<>();
        data.put("profile", user.getProfile());
        return ResponseEntity.ok(ApiResponse.success(data));
    }

    @PutMapping("/{id}/profile")
    public ResponseEntity<ApiResponse<Void>> updateUserProfile(
            @PathVariable Long id,
            @RequestBody Map<String, Object> requestBody) {
        String profile = (String) requestBody.get("profile");
        userService.updateProfile(id, profile);
        return ResponseEntity.ok(ApiResponse.success("更新成功", null));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> searchUsers(
            @RequestParam(required = false) String keyword) {
        List<User> users = userService.searchUsers(keyword);
        List<Map<String, Object>> userList = users.stream()
                .map(user -> {
                    Map<String, Object> userMap = new HashMap<>();
                    userMap.put("id", user.getId());
                    userMap.put("username", user.getUsername());
                    userMap.put("email", user.getEmail());
                    userMap.put("phone", user.getPhone());
                    return userMap;
                })
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success(userList));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getUserStats() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() ||
                "anonymousUser".equals(authentication.getPrincipal())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.unauthorized("未登录"));
        }

        String username;
        Object principal = authentication.getPrincipal();

        if (principal instanceof User) {
            User user = (User) principal;
            username = user.getUsername();
        } else if (principal instanceof org.springframework.security.core.userdetails.User) {
            username = ((org.springframework.security.core.userdetails.User) principal).getUsername();
        } else {
            username = principal.toString();
        }

        User user = userService.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        long conversations = chatSessionRepository.countByUserId(user.getId());
        long transfers = transferRecordRepository.countByUserId(user.getId());

        long hours = Math.max(1, conversations / 3);

        Map<String, Object> stats = new HashMap<>();
        stats.put("conversations", conversations);
        stats.put("hours", hours);
        stats.put("transfers", transfers);

        return ResponseEntity.ok(ApiResponse.success(stats));
    }
}
