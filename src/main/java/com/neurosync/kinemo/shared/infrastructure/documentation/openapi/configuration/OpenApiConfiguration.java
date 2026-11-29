package com.neurosync.kinemo.shared.infrastructure.documentation.openapi.configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import java.util.List;

/** Public documentation; care operations still require an authorized account. */
@Configuration
public class OpenApiConfiguration {
    @Bean
    public OpenAPI kinemoOpenApi(Environment environment,
            @Value("${documentation.application.version}") String version) {
        boolean legacy = environment.matchesProfiles("legacy-demo");
        String securityName = legacy ? "basicAuth" : "bearerAuth";
        var scheme = new SecurityScheme().type(SecurityScheme.Type.HTTP)
                .scheme(legacy ? "basic" : "bearer");
        if (legacy) scheme.description("Fixture exclusiva de pruebas; no disponible en el despliegue IAM.");
        else scheme.bearerFormat("JWT").description(
                "Registra tu cuenta en POST /api/v1/users e inicia sesión en POST /api/v1/tokens. "
                + "En Authorize pega solamente el token. Cada operación comprueba los permisos sobre el niño.");
        return new OpenAPI()
                .info(new Info().title("Kinemo API").version(version)
                        .description("BC01 Identidad y acceso; BC02 Perfil infantil y red de cuidado; "
                                + "BC03 Alertas de crisis; BC04 Orientaciones clínicas y rutinas; BC05 Historial de episodios. "
                                + "Swagger y OpenAPI son públicos. Las cuentas nuevas empiezan sin pacientes. "
                                + "Las alertas de pulsera son simuladas y las notificaciones son internas a la aplicación.")
                        .contact(new Contact().name("Equipo NeuroSync")
                                .url("https://github.com/Open-SourceHelper/Backend-Application"))
                        .license(new License().name("MIT").url("https://opensource.org/licenses/MIT")))
                .externalDocs(new ExternalDocumentation().description("Ejecución y documentación de Kinemo")
                        .url("https://github.com/Open-SourceHelper/Backend-Application#readme"))
                .servers(List.of(new Server().url("/").description("API del mismo entorno que Swagger")))
                .addSecurityItem(new SecurityRequirement().addList(securityName))
                .components(new Components().addSecuritySchemes(securityName, scheme));
    }
}
