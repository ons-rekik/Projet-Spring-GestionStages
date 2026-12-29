package com.iit.gestion_stages.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    private SecretKey cle(String secret) {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(@Value("${app.jwt.secret}") String secret) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(cle(secret)));
    }

    @Bean
    public JwtDecoder jwtDecoder(@Value("${app.jwt.secret}") String secret) {
        return NimbusJwtDecoder.withSecretKey(cle(secret)).macAlgorithm(MacAlgorithm.HS256).build();
    }

    /** Chaîne 1, SANS ÉTAT : l'API REST (CSR), protégée par jeton JWT et par rôle. */
    @Bean
    @Order(1)
    public SecurityFilterChain apiChain(HttpSecurity http) throws Exception {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("role");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();
        convertisseur.setJwtGrantedAuthoritiesConverter(roles);

        http
                .securityMatcher("/api/**")
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS)).exceptionHandling(e -> e
                        .authenticationEntryPoint(this::nonAuthentifie)
                        .accessDeniedHandler(this::interdit))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/connexion").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/moi").authenticated()
                        .requestMatchers("/api/statistiques", "/api/statistiques/**", "/api/export/**", "/api/import/**", "/api/journal", "/api/journal/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/etudiants/**", "/api/enseignants/**", "/api/entreprises/**")
                        .hasAnyRole("ADMIN", "ENSEIGNANT")
                        .requestMatchers("/api/etudiants/**", "/api/enseignants/**", "/api/entreprises/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/stages/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/stages/*/reunions", "/api/stages/*/observations",
                                "/api/stages/*/etapes").hasAnyRole("ADMIN", "ENSEIGNANT")
                        .requestMatchers(HttpMethod.POST, "/api/stages/*/livrables",
                                "/api/stages/*/etapes/*/terminer").hasAnyRole("ADMIN", "ETUDIANT")
                        .requestMatchers(HttpMethod.PUT, "/api/stages/*/pret-soutenance", "/api/stages/*/soutenu")
                        .hasAnyRole("ADMIN", "ENSEIGNANT")
                        .requestMatchers(HttpMethod.POST, "/api/stages/*/messages").hasAnyRole("ETUDIANT", "ENSEIGNANT")
                        .requestMatchers(HttpMethod.PUT, "/api/stages/*/messages/lus").hasAnyRole("ETUDIANT", "ENSEIGNANT")
                        .requestMatchers("/api/stages/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/reunions/**", "/api/observations/**",
                                "/api/etapes/**", "/api/livrables/**").authenticated()
                        .requestMatchers("/api/reunions/**", "/api/observations/**").hasAnyRole("ADMIN", "ENSEIGNANT")
                        .requestMatchers(HttpMethod.PUT, "/api/etapes/*/avancement").hasAnyRole("ADMIN", "ETUDIANT")
                        .requestMatchers(HttpMethod.PUT, "/api/etapes/*/validation").hasAnyRole("ADMIN", "ENSEIGNANT")
                        .requestMatchers("/api/etapes/**").hasAnyRole("ADMIN", "ENSEIGNANT")
                        .requestMatchers("/api/livrables/**").hasAnyRole("ADMIN", "ETUDIANT")
                        .requestMatchers(HttpMethod.PUT, "/api/demandes-encadrement/*/accepter",
                                "/api/demandes-encadrement/*/refuser").hasRole("ENSEIGNANT")
                        .requestMatchers(HttpMethod.GET, "/api/demandes-encadrement/**", "/api/soutenances/**")
                        .authenticated()
                        .requestMatchers("/api/soutenances/**").hasRole("ADMIN")
                        .requestMatchers("/api/notifications/**").authenticated()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(convertisseur))
                        .authenticationEntryPoint(this::nonAuthentifie)
                        .accessDeniedHandler(this::interdit));
        return http.build();
    }

    private void nonAuthentifie(HttpServletRequest request, HttpServletResponse response,
                                AuthenticationException ex) throws IOException {
        ecrireErreur(response, HttpStatus.UNAUTHORIZED, "Authentification requise ou jeton invalide");
    }

    private void interdit(HttpServletRequest request, HttpServletResponse response,
                          AccessDeniedException ex) throws IOException {
        ecrireErreur(response, HttpStatus.FORBIDDEN, "Accès refusé : droits insuffisants pour cette action");
    }

    private void ecrireErreur(HttpServletResponse response, HttpStatus statut, String message) throws IOException {
        response.setStatus(statut.value());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"timestamp\":\"" + LocalDateTime.now() + "\",\"status\":" + statut.value()
                + ",\"error\":\"" + statut.getReasonPhrase() + "\",\"message\":\"" + message + "\"}");
    }
}