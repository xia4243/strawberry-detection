package com.strawberry.detection.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * Springdoc OpenAPI 全局配置。
 *
 * <p>访问入口：<code>http://localhost:8080/api/swagger-ui/index.html</code></p>
 *
 * <p>JP: SwaggerUI のエントリポイント。
 * 「Authorize」ボタンから JWT トークン (Bearer) を貼り付けることで、
 * 認証が必要なエンドポイントもブラウザ上でテストできます。</p>
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Strawberry Detection API",
                version = "0.1.0",
                description = """
                        YOLOv8-based 4-stage strawberry ripeness detection REST API.

                        【日本語】
                        YOLOv8 をベースとした、イチゴの 4 段階成熟度検出 REST API です。
                        - MS (Mature Strawberry / 成熟期)
                        - FDS (Fully Developed Strawberry / 完熟期)
                        - FS (Flowering Strawberry / 開花期)
                        - TS (Turning Strawberry / 転色期)

                        【認証 / Authentication】
                        ほとんどのエンドポイントは JWT Bearer トークンによる認証が必要です。
                        Most endpoints require a JWT Bearer token. Use `/v1/auth/login` first,
                        then click the green `Authorize` button at the top right and paste the
                        token (without the `Bearer ` prefix).

                        【ベース URL / Base URL】
                        `http://localhost:8080/api`
                        """,
                contact = @Contact(
                        name = "Strawberry Detection Team",
                        email = "xeawachholtzbt9@mail.com"
                ),
                license = @License(
                        name = "MIT License",
                        url = "https://opensource.org/licenses/MIT"
                )
        ),
        servers = {
                @Server(url = "http://localhost:8080/api", description = "Local development / ローカル開発環境"),
                @Server(url = "/api", description = "Same-origin / 同一オリジン (本番想定)")
        }
)
@SecurityScheme(
        name = "bearerAuth",
        description = """
                JWT 認証 (Bearer)。
                `/v1/auth/login` で取得した token を貼り付けてください。
                "Bearer " プレフィックスは不要 (Swagger UI が自動で付与します)。
                """,
        scheme = "bearer",
        type = SecuritySchemeType.HTTP,
        bearerFormat = "JWT",
        in = SecuritySchemeIn.HEADER
)
public class OpenApiConfig {
}
