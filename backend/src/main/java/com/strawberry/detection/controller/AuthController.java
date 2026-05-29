package com.strawberry.detection.controller;

import com.strawberry.detection.dto.AuthDtos;
import com.strawberry.detection.entity.User;
import com.strawberry.detection.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/auth")
@RequiredArgsConstructor
@Tag(name = "認証", description = "ユーザー認証と JWT 発行 / User authentication and JWT issuance")
public class AuthController {

    private final AuthService authService;

    @Operation(
            summary = "ユーザー登録 / Register a new user",
            description = """
                    新しいユーザーアカウントを作成し、JWT トークンを返却します。
                    Creates a new user account and returns a JWT token.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "登録成功 / Successfully registered"),
            @ApiResponse(responseCode = "400", description = "入力検証エラー / Validation error"),
            @ApiResponse(responseCode = "409", description = "ユーザー名重複 / Username already taken")
    })
    @PostMapping("/register")
    public ResponseEntity<AuthDtos.AuthResponse> register(
            @Valid @RequestBody AuthDtos.RegisterRequest req
    ) {
        return ResponseEntity.ok(authService.register(req));
    }

    @Operation(
            summary = "ログイン / Login",
            description = """
                    ユーザー名とパスワードで認証し、JWT トークンを返します。
                    Authenticates with username/password and returns a JWT token.
                    Use this token on protected endpoints via the "Authorize" button (Bearer).
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "ログイン成功 / Login successful"),
            @ApiResponse(responseCode = "401", description = "認証失敗 / Invalid credentials")
    })
    @PostMapping("/login")
    public ResponseEntity<AuthDtos.AuthResponse> login(
            @Valid @RequestBody AuthDtos.LoginRequest req
    ) {
        return ResponseEntity.ok(authService.login(req));
    }

    @Operation(
            summary = "現在のユーザー情報 / Current user info",
            description = """
                    JWT トークンから現在ログイン中のユーザー情報を取得します。
                    Returns information about the currently authenticated user.
                    """,
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "成功 / Success"),
            @ApiResponse(responseCode = "401", description = "未認証 / Not authenticated")
    })
    @GetMapping("/me")
    public ResponseEntity<AuthDtos.UserInfo> me(Authentication auth) {
        if (auth == null || !(auth.getPrincipal() instanceof User u)) {
            return ResponseEntity.status(401).build();
        }
        return ResponseEntity.ok(authService.toUserInfo(u));
    }
}
