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
                "Register at POST /api/v1/users and sign in at POST /api/v1/tokens. "
                + "Paste only the token in Authorize. Each operation checks authorization for the child.");
        return new OpenAPI()
                .info(new Info().title("Kinemo API").version(version)
                        .description("BC01 Identity and access; BC02 Child profile and care network; "
                                + "BC03 Crisis alerts; BC04 Clinical guidance and routines; BC05 Episode history. "
                                + "Swagger and OpenAPI are public. New accounts start without patients. "
                                + "Wristband alerts are simulated and notifications are internal to the application.")
                        .contact(new Contact().name("Equipo NeuroSync")
                                .url("https://github.com/Open-SourceHelper/Backend-Application"))
                        .license(new License().name("MIT").url("https://opensource.org/licenses/MIT")))
                .externalDocs(new ExternalDocumentation().description("Kinemo execution and documentation")
                        .url("https://github.com/Open-SourceHelper/Backend-Application#readme"))
                .servers(List.of(new Server().url("/").description("API in the same environment as Swagger")))
                .addSecurityItem(new SecurityRequirement().addList(securityName))
                .components(new Components().addSecuritySchemes(securityName, scheme));
    }
}
