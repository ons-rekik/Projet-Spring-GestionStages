package com.iit.gestion_stages.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;

/**
 * Chaîne 2 : sécurité des pages Thymeleaf (SSR), AVEC ÉTAT (session HTTP).
 * Formulaire de connexion + session, accès limité selon le rôle.
 * Les utilisateurs sont chargés par UtilisateurDetailsService, partagé avec l'API REST.
 */
@Configuration
public class WebSecurityConfig {

    @Bean
    @Order(2)
    public SecurityFilterChain webChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/login", "/acces-refuse", "/error",
                                "/css/**", "/js/**", "/favicon.ico").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/enseignant/**").hasRole("ENSEIGNANT")
                        .requestMatchers("/etudiant/**").hasRole("ETUDIANT")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("email")
                        .passwordParameter("motDePasse")
                        .successHandler(succesConnexion())
                        .failureUrl("/login?erreur")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/deconnexion")
                        .logoutSuccessUrl("/login?deconnecte")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID"))
                .exceptionHandling(e -> e.accessDeniedPage("/acces-refuse"));
        return http.build();
    }

    /** Après connexion : retour à la page demandée, sinon page d'accueil du rôle. */
    private AuthenticationSuccessHandler succesConnexion() {
        RequestCache cache = new HttpSessionRequestCache();
        return (request, response, authentication) -> {
            SavedRequest demandee = cache.getRequest(request, response);
            if (demandee != null) {
                cache.removeRequest(request, response);
                response.sendRedirect(demandee.getRedirectUrl());
                return;
            }
            response.sendRedirect(request.getContextPath() + accueilDuRole(authentication));
        };
    }

    private String accueilDuRole(Authentication authentication) {
        boolean admin = a(authentication, "ROLE_ADMIN");
        boolean enseignant = a(authentication, "ROLE_ENSEIGNANT");
        if (admin) {
            return "/admin/stages";
        }
        if (enseignant) {
            return "/enseignant/etudiants";
        }
        return "/etudiant/stage";
    }

    private boolean a(Authentication authentication, String role) {
        return authentication.getAuthorities().stream().anyMatch(g -> g.getAuthority().equals(role));
    }
}