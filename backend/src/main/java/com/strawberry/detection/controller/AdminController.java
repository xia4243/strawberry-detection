package com.strawberry.detection.controller;

import com.strawberry.detection.dto.AuthDtos;
import com.strawberry.detection.entity.User;
import com.strawberry.detection.repository.DetectionRecordRepository;
import com.strawberry.detection.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/v1/admin")
@RequiredArgsConstructor
@Tag(name = "管理", description = "システム管理者向けエンドポイント / Admin-only endpoints (role = ADMIN required)")
public class AdminController {

    private final UserRepository userRepository;
    private final DetectionRecordRepository recordRepository;

    private boolean isAdmin(Authentication auth) {
        if (auth == null || !(auth.getPrincipal() instanceof User u)) return false;
        return u.getRole() == User.Role.ADMIN;
    }

    private Long currentUserId(Authentication auth) {
        if (auth != null && auth.getPrincipal() instanceof User u) return u.getId();
        return null;
    }

    private AuthDtos.UserInfo toUserInfo(User u) {
        return AuthDtos.UserInfo.builder()
                .id(u.getId())
                .username(u.getUsername())
                .email(u.getEmail())
                .role(u.getRole().name())
                .enabled(u.getEnabled())
                .createdAt(u.getCreatedAt())
                .lastLoginAt(u.getLastLoginAt())
                .build();
    }

    @Operation(
            summary = "全体統計 / Global statistics",
            description = """
                    ユーザー数、検出履歴総数、最新 10 件のレコードを返します。
                    Returns total users, total records, and the 10 most recent records.
                    """,
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "成功 / Success"),
            @ApiResponse(responseCode = "403", description = "管理者権限なし / Not an admin")
    })
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> globalStats(Authentication auth) {
        if (!isAdmin(auth)) return ResponseEntity.status(403).build();

        long totalUsers = userRepository.count();
        long totalRecords = recordRepository.count();

        Map<String, Object> result = new HashMap<>();
        result.put("totalUsers", totalUsers);
        result.put("totalRecords", totalRecords);
        result.put("recentRecords",
                recordRepository.findAllByOrderByCreatedAtDesc(
                        org.springframework.data.domain.PageRequest.of(0, 10)).getContent()
        );
        return ResponseEntity.ok(result);
    }

    @Operation(
            summary = "ユーザー一覧 / List all users",
            description = "すべての登録ユーザーを返します (管理者のみ)。 / Returns all registered users (admin only).",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "成功 / Success"),
            @ApiResponse(responseCode = "403", description = "管理者権限なし / Not an admin")
    })
    @GetMapping("/users")
    public ResponseEntity<List<AuthDtos.UserInfo>> listUsers(Authentication auth) {
        if (!isAdmin(auth)) return ResponseEntity.status(403).build();
        // 用 UserInfo DTO 隐藏 passwordHash 等敏感字段
        List<AuthDtos.UserInfo> dtos = userRepository.findAll().stream()
                .map(this::toUserInfo)
                .toList();
        return ResponseEntity.ok(dtos);
    }

    // ==================================================================
    //                    NEW: User-management endpoints
    // ==================================================================

    @Operation(
            summary = "ユーザーを有効化 / Enable a user account",
            description = """
                    指定 ID のユーザーアカウントを有効化します (`enabled = true`)。
                    Enables a user account by id so the user can log in again.
                    管理者のみ実行可能。 / Admin only.
                    """,
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "成功 / Success — updated UserInfo returned"),
            @ApiResponse(responseCode = "403", description = "管理者権限なし / Not an admin"),
            @ApiResponse(responseCode = "404", description = "ユーザーが見つかりません / User not found")
    })
    @PostMapping("/users/{id}/enable")
    public ResponseEntity<AuthDtos.UserInfo> enableUser(
            @Parameter(description = "対象ユーザー ID / Target user id") @PathVariable Long id,
            Authentication auth
    ) {
        if (!isAdmin(auth)) return ResponseEntity.status(403).build();

        Optional<User> opt = userRepository.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        User u = opt.get();
        u.setEnabled(true);
        userRepository.save(u);
        return ResponseEntity.ok(toUserInfo(u));
    }

    @Operation(
            summary = "ユーザーを無効化 / Disable a user account",
            description = """
                    指定 ID のユーザーアカウントを無効化します (`enabled = false`)。
                    無効化後はログインできません。 / Disables a user account; the user can no longer log in.

                    安全弁 / Safety guards:
                    - 自分自身は無効化できません (自爆防止) / cannot disable yourself.
                    - 最後の管理者は無効化できません / cannot disable the last remaining ADMIN.
                    """,
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "成功 / Success — updated UserInfo returned"),
            @ApiResponse(responseCode = "400", description = "自分自身または最後の管理者を無効化しようとした / cannot disable self or last admin"),
            @ApiResponse(responseCode = "403", description = "管理者権限なし / Not an admin"),
            @ApiResponse(responseCode = "404", description = "ユーザーが見つかりません / User not found")
    })
    @PostMapping("/users/{id}/disable")
    public ResponseEntity<?> disableUser(
            @Parameter(description = "対象ユーザー ID / Target user id") @PathVariable Long id,
            Authentication auth
    ) {
        if (!isAdmin(auth)) return ResponseEntity.status(403).build();

        Long me = currentUserId(auth);
        if (me != null && me.equals(id)) {
            return ResponseEntity.badRequest().body(error("cannot_disable_self",
                    "You cannot disable your own account / 自分自身を無効化できません"));
        }

        Optional<User> opt = userRepository.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        User u = opt.get();
        if (u.getRole() == User.Role.ADMIN && countActiveAdmins() <= 1 && Boolean.TRUE.equals(u.getEnabled())) {
            return ResponseEntity.badRequest().body(error("last_admin",
                    "Cannot disable the last active admin / 最後の管理者は無効化できません"));
        }

        u.setEnabled(false);
        userRepository.save(u);
        return ResponseEntity.ok(toUserInfo(u));
    }

    @Operation(
            summary = "ユーザー権限を変更 / Change a user's role",
            description = """
                    指定 ID のユーザーのロールを `USER` または `ADMIN` に変更します。
                    Updates a user's role to USER or ADMIN.

                    安全弁 / Safety guards:
                    - 自分自身のロールは変更できません (自爆防止) / cannot change your own role.
                    - 最後の管理者を USER に降格することはできません / cannot demote the last remaining ADMIN.
                    """,
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "成功 / Success — updated UserInfo returned"),
            @ApiResponse(responseCode = "400", description = "不正なロール / 自分自身 / 最後の管理者 / invalid role, self-demote, or last-admin demote"),
            @ApiResponse(responseCode = "403", description = "管理者権限なし / Not an admin"),
            @ApiResponse(responseCode = "404", description = "ユーザーが見つかりません / User not found")
    })
    @PostMapping("/users/{id}/role")
    public ResponseEntity<?> changeRole(
            @Parameter(description = "対象ユーザー ID / Target user id") @PathVariable Long id,
            @org.springframework.web.bind.annotation.RequestBody RoleChangeRequest body,
            Authentication auth
    ) {
        if (!isAdmin(auth)) return ResponseEntity.status(403).build();

        if (body == null || body.getRole() == null || body.getRole().isBlank()) {
            return ResponseEntity.badRequest().body(error("missing_role",
                    "Field 'role' is required / 'role' フィールドは必須です"));
        }
        User.Role newRole;
        try {
            newRole = User.Role.valueOf(body.getRole().trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(error("invalid_role",
                    "Role must be USER or ADMIN / ロールは USER または ADMIN"));
        }

        Long me = currentUserId(auth);
        if (me != null && me.equals(id)) {
            return ResponseEntity.badRequest().body(error("cannot_change_own_role",
                    "You cannot change your own role / 自分自身のロールは変更できません"));
        }

        Optional<User> opt = userRepository.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        User u = opt.get();
        // Demoting last admin?
        if (u.getRole() == User.Role.ADMIN && newRole == User.Role.USER && countActiveAdmins() <= 1) {
            return ResponseEntity.badRequest().body(error("last_admin",
                    "Cannot demote the last active admin / 最後の管理者を降格できません"));
        }

        u.setRole(newRole);
        userRepository.save(u);
        return ResponseEntity.ok(toUserInfo(u));
    }

    /**
     * Count active (enabled) admins. Used to guard against disabling/demoting the last one.
     * Uses a single fetch (small table) to avoid adding a custom repository method.
     */
    private long countActiveAdmins() {
        return userRepository.findAll().stream()
                .filter(u -> u.getRole() == User.Role.ADMIN)
                .filter(u -> Boolean.TRUE.equals(u.getEnabled()))
                .count();
    }

    private Map<String, String> error(String code, String message) {
        Map<String, String> m = new HashMap<>();
        m.put("error", code);
        m.put("message", message);
        return m;
    }

    @Data
    @Schema(description = "ロール変更リクエスト / Role-change request body")
    public static class RoleChangeRequest {
        @NotBlank
        @Schema(description = "新しいロール / New role", example = "ADMIN", allowableValues = {"USER", "ADMIN"})
        private String role;
    }
}
