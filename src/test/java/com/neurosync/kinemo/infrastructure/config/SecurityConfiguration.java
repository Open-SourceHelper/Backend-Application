package com.neurosync.kinemo.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@Profile("legacy-demo")
public class SecurityConfiguration {
    /** Demonstration-only HTTP Basic; never activate in public deployments. */
    @Bean
    @Profile("local & !public-demo & !evaluation")
    SecurityFilterChain localSecurity(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**")
                        .permitAll().anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    /** Fail closed: production authentication is owned by BC01 and not yet integrated. */
    @Bean
    @Profile("!local & !public-demo & !evaluation")
    SecurityFilterChain lockedSecurity(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth.anyRequest().denyAll());
        return http.build();
    }

    @Bean
    @Profile("local & !public-demo & !evaluation")
    UserDetailsService localDemoUsers() {
        PasswordEncoder encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
        return new InMemoryUserDetailsManager(
                User.withUsername("caregiver-alert-001").password(encoder.encode("demo123"))
                        .roles("CAREGIVER").build(),
                User.withUsername("caregiver-alert-002").password(encoder.encode("demo123"))
                        .roles("CAREGIVER").build(),
                User.withUsername("parent-demo-001").password(encoder.encode("demo123"))
                        .roles("PARENT").build(),
                User.withUsername("psychologist-guide-001").password(encoder.encode("demo123"))
                        .roles("PSYCHOLOGIST").build(),
                User.withUsername(Long.toString(LocalIntegrationDemo.FAMILY))
                        .password(encoder.encode("demo123")).roles("PARENT").build(),
                User.withUsername(Long.toString(LocalIntegrationDemo.CAREGIVER))
                        .password(encoder.encode("demo123")).roles("CAREGIVER").build(),
                User.withUsername(Long.toString(LocalIntegrationDemo.PSYCHOLOGIST))
                        .password(encoder.encode("demo123")).roles("PSYCHOLOGIST").build()
        );
    }

    @Bean
    @Profile("local & !public-demo & !evaluation")
    CorsConfigurationSource localCorsConfigurationSource() {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOriginPatterns(List.of("http://localhost:*", "http://127.0.0.1:*"));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }
}

