package com.strawberry.detection.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

public class AuthDtos {

    @Data
    @Schema(description = "ユーザー登録リクエスト / Register request payload")
    public static class RegisterRequest {
        @NotBlank
        @Size(min = 3, max = 50)
        @Schema(description = "ユーザー名 (3-50 文字) / Username", example = "yamada_taro")
        private String username;

        @Email
        @Schema(description = "メールアドレス (任意) / Email (optional)", example = "yamada@example.com")
        private String email;

        @NotBlank
        @Size(min = 6, max = 100)
        @Schema(description = "パスワード (6 文字以上) / Password (min 6 chars)", example = "secret123")
        private String password;
    }

    @Data
    @Schema(description = "ログインリクエスト / Login request payload")
    public static class LoginRequest {
        @NotBlank
        @Schema(description = "ユーザー名 / Username", example = "yamada_taro")
        private String username;

        @NotBlank
        @Schema(description = "パスワード / Password", example = "secret123")
        private String password;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "認証成功レスポンス (JWT 含む) / Authentication response containing JWT")
    public static class AuthResponse {
        @Schema(description = "JWT トークン / JWT token", example = "eyJhbGciOiJIUzI1NiJ9...")
        private String token;

        @Schema(description = "トークン種別 / Token type", example = "Bearer")
        private String tokenType;

        @Schema(description = "有効期間 (秒) / Expiration in seconds", example = "604800")
        private Long expiresInSec;

        @Schema(description = "ユーザー情報 / User info")
        private UserInfo user;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "ユーザー情報 / User information")
    public static class UserInfo {
        @Schema(description = "ユーザー ID / User ID", example = "1")
        private Long id;

        @Schema(description = "ユーザー名 / Username", example = "yamada_taro")
        private String username;

        @Schema(description = "メールアドレス / Email", example = "yamada@example.com")
        private String email;

        @Schema(description = "ロール / Role", example = "USER", allowableValues = {"USER", "ADMIN"})
        private String role;

        @Schema(description = "アカウント有効 / Account enabled", example = "true")
        private Boolean enabled;

        @Schema(description = "作成日時 / Created at")
        private LocalDateTime createdAt;

        @Schema(description = "最終ログイン日時 / Last login at")
        private LocalDateTime lastLoginAt;
    }
}
