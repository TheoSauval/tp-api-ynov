package fr.ynov.catalogue.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.net.URI;

/**
 * Lecture du catalogue publique, tout le reste (ecriture, vue admin, statistiques) reserve au role ADMIN.
 * Identifiants : spring.security.user.* (voir application.properties).
 * Les refus 401 / 403 sont renvoyes au meme format problem+json que les autres erreurs.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectMapper json) throws Exception {
        AuthenticationEntryPoint nonAuthentifie = (requete, reponse, e) -> {
            reponse.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"catalogue\"");
            ecrire(json, requete, reponse, HttpStatus.UNAUTHORIZED, "Authentification requise");
        };
        AccessDeniedHandler interdit = (requete, reponse, e) ->
                ecrire(json, requete, reponse, HttpStatus.FORBIDDEN, "Acces reserve aux administrateurs");

        return http
                // API sans session ni cookie : pas de risque CSRF
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/produits/statistiques").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/produits", "/api/produits/*").permitAll()
                        .anyRequest().hasRole("ADMIN"))
                .httpBasic(basic -> basic.authenticationEntryPoint(nonAuthentifie))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(nonAuthentifie).accessDeniedHandler(interdit))
                .build();
    }

    private static void ecrire(ObjectMapper json, HttpServletRequest requete, HttpServletResponse reponse,
                               HttpStatus statut, String detail) throws IOException {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(statut, detail);
        probleme.setInstance(URI.create(requete.getRequestURI()));
        reponse.setStatus(statut.value());
        reponse.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        json.writeValue(reponse.getOutputStream(), probleme);
    }
}
