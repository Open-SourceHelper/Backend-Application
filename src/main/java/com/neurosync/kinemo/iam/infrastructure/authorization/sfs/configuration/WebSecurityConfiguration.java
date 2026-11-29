package com.neurosync.kinemo.iam.infrastructure.authorization.sfs.configuration;
import com.neurosync.kinemo.iam.application.internal.outboundservices.tokens.TokenService;
import com.neurosync.kinemo.iam.domain.repositories.UserRepository;
import com.neurosync.kinemo.iam.infrastructure.authorization.sfs.pipeline.BearerAuthorizationRequestFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
import java.util.List;
@Configuration @Profile("!public-demo & !legacy-demo")
public class WebSecurityConfiguration {
    @Bean SecurityFilterChain iamSecurity(HttpSecurity http, TokenService tokens, UserRepository users,
            @Value("${iam.frontend-origin:http://localhost:4200}") String origin) throws Exception {
        var cors = new CorsConfiguration(); cors.setAllowedOrigins(List.of(origin));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        var source = new UrlBasedCorsConfigurationSource(); source.registerCorsConfiguration("/api/**", cors);
        return http.csrf(c -> c.disable()).cors(c -> c.configurationSource(source))
            .sessionManagement(c -> c.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(c -> c.authenticationEntryPoint((req, res, e) -> res.sendError(401))
                .accessDeniedHandler((req, res, e) -> res.sendError(403)))
            .authorizeHttpRequests(c -> c
                .requestMatchers(HttpMethod.GET, "/health", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/users", "/api/v1/tokens").permitAll()
                .requestMatchers("/api/v1/local-demo/**", "/api/v1/public-demo/**").denyAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/children").hasRole("PARENT")
                .requestMatchers(HttpMethod.POST, "/api/v1/children/*/care-network/invitations/*/accept").hasRole("CAREGIVER")
                .requestMatchers(HttpMethod.POST, "/api/v1/children/*/care-network/**").hasRole("PARENT")
                .requestMatchers(HttpMethod.PUT, "/api/v1/children/*", "/api/v1/children/*/clinical-profile", "/api/v1/children/*/care-network/**").hasRole("PARENT")
                .requestMatchers(HttpMethod.DELETE, "/api/v1/children/*/care-network/**").hasRole("PARENT")
                .requestMatchers("/api/v1/**").authenticated().anyRequest().denyAll())
            .addFilterBefore(new BearerAuthorizationRequestFilter(tokens, users), UsernamePasswordAuthenticationFilter.class).build();
    }
}
