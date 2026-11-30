package br.com.saborja.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Contrato OpenAPI 3 da API (RNF13). Swagger UI em /swagger-ui.html.
 * Para chamar endpoints protegidos: POST /api/v1/auth/login, copie o token e clique em "Authorize".
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "SaborJá API",
                version = "v1",
                description = "API REST de pedidos e entregas para restaurantes locais. "
                        + "Autentique-se em POST /api/v1/auth/login e use o botão Authorize com o token JWT.",
                contact = @Contact(name = "Equipe SaborJá — Católica SC")),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
