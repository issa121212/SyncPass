package com.duoc.cursos.config;

import com.duoc.cursos.dto.ApiDtos.ErrorResponse;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenAPI syncPassOpenAPI() {
        return new OpenAPI().info(new Info().title("SyncPass API").version("1.6.0")
            .description("Proyectos, eventos, inscripciones, recepción QR y encuestas. " +
                "Cognito autentica; cada operación aplica sus permisos. La recepción web optativa no acredita ubicación física."))
            .addServersItem(new Server().url("/"))
            .components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
                .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                .description("Access token de Cognito vigente, no ID token. No publicar tokens en ejemplos.")))
            .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }

    @Bean
    OpenApiCustomizer publicOperationsAndErrors() {
        return api -> {
            var resolved = io.swagger.v3.core.converter.ModelConverters.getInstance().resolveAsResolvedSchema(
                new io.swagger.v3.core.converter.AnnotatedType(ErrorResponse.class));
            resolved.referencedSchemas.forEach(api.getComponents()::addSchemas);
            api.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, operation) -> {
                boolean publicOperation = path.equals("/api/health") || path.equals("/api/auth/login") ||
                    path.equals("/api/auth/registro") || path.startsWith("/api/auth/olvide-contrasena/");
                if (publicOperation) operation.setSecurity(java.util.List.of());
                if (path.equals("/api/eventos/{id}/asistencias/me") &&
                        method == io.swagger.v3.oas.models.PathItem.HttpMethod.PUT) {
                    operation.setDeprecated(true);
                    operation.setDescription("Autorreporte de asistencia deshabilitado. Usar recepción QR autorizada.");
                    operation.getResponses().clear();
                }

                operation.getResponses().putIfAbsent("400", error("Datos de entrada inválidos"));
                operation.getResponses().putIfAbsent("500", error("Error interno del servidor"));
                if (!publicOperation) {
                    operation.getResponses().putIfAbsent("401", error("Autenticación no aceptada"));
                    operation.getResponses().putIfAbsent("403", error("Permiso o propiedad insuficiente"));
                }
                if (method != io.swagger.v3.oas.models.PathItem.HttpMethod.GET) {
                    operation.getResponses().putIfAbsent("409", error("Conflicto según el recurso o historial"));
                    operation.getResponses().putIfAbsent("422", error("Regla de negocio rechazada según operación"));
                }
            }));
        };
    }

    private ApiResponse error(String description) {
        return new ApiResponse().description(description).content(new Content().addMediaType("application/json",
            new MediaType().schema(new Schema<>().$ref("#/components/schemas/ErrorResponse"))));
    }
}
